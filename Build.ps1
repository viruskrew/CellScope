param([switch]$Preview)
$ErrorActionPreference = 'Stop'
$project = $PSScriptRoot
$sdk = if ($env:ANDROID_HOME) { $env:ANDROID_HOME } else { Join-Path $env:LOCALAPPDATA 'Android\Sdk' }
$tools = Join-Path $sdk 'build-tools\35.0.0'
$platform = Join-Path $sdk 'platforms\android-35\android.jar'
$build = Join-Path $project '.buildFM'
$classes = Join-Path $build 'classes'
$dex = Join-Path $build 'dex'
$unsigned = Join-Path $build 'unsigned.apk'
$aligned = Join-Path $build 'aligned.apk'
$keystore = Join-Path $build 'debug.keystore'
$apk = Join-Path $project 'CellScope.apk'

function Invoke-BuildTool {
    param([string]$Program, [string[]]$Arguments)
    & $Program @Arguments
    if ($LASTEXITCODE -ne 0) { throw "$Program failed with exit code $LASTEXITCODE" }
}

$env:JAVA_HOME = Split-Path (Split-Path (Get-Command javac.exe).Source)
New-Item -ItemType Directory -Force -Path $classes,$dex | Out-Null
$sources = @(Get-ChildItem -LiteralPath (Join-Path $project 'src') -Filter '*.java' | ForEach-Object FullName)
Invoke-BuildTool javac.exe (@('--release','11','-encoding','UTF-8','-cp',$platform,'-d',$classes) + $sources)
$inputJar = Join-Path $build 'scope.jar'
Invoke-BuildTool jar.exe @('cf',$inputJar,'-C',$classes,'.')
Invoke-BuildTool "$tools\d8.bat" @('--lib',$platform,'--min-api','28','--output',$dex,$inputJar)
$compiled = Join-Path $build 'resources.zip'
Invoke-BuildTool "$tools\aapt2.exe" @('compile','--dir',(Join-Path $project 'res'),'-o',$compiled)
$manifest = Join-Path $project 'AndroidManifest.xml'
if ($Preview) {
    $apk = Join-Path $project 'CellScope-4.1-preview.apk'
    $content = (Get-Content -Raw $manifest).Replace('app.cookietools.cellscope2','app.cookietools.cellscope2.preview').Replace('android:label="CellScope"', 'android:label="CellScope 4 QA"')
    $manifest = Join-Path $build 'AndroidManifest.xml'
    [IO.File]::WriteAllText($manifest,$content)
}
Invoke-BuildTool "$tools\aapt2.exe" @('link','-o',$unsigned,'-I',$platform,'--manifest',
    $manifest,'--version-code','41','--version-name','4.1',$compiled)
Push-Location $dex
try { Invoke-BuildTool "$tools\aapt.exe" @('add',$unsigned,'classes.dex') } finally { Pop-Location }
$nativePaths = @()
$ndk = Join-Path $sdk 'ndk\27.2.12479018'
if ($env:ANDROID_NDK_HOME) { $ndk = $env:ANDROID_NDK_HOME }
$compiler = Join-Path $ndk 'toolchains\llvm\prebuilt\windows-x86_64\bin\clang++.exe'
if (Test-Path -LiteralPath $compiler) {
    $targets = [ordered]@{
        'arm64-v8a'='aarch64-linux-android28'
        'armeabi-v7a'='armv7a-linux-androideabi28'
        'x86'='i686-linux-android28'
        'x86_64'='x86_64-linux-android28'
    }
    foreach ($abi in $targets.Keys) {
        $relative = "lib/$abi/libscope.so"
        $output = Join-Path $build $relative
        New-Item -ItemType Directory -Force -Path (Split-Path $output) | Out-Null
        Invoke-BuildTool $compiler @("--target=$($targets[$abi])",'-fPIC','-O3','-ffp-contract=off',
            '-fno-exceptions','-fno-rtti','-nostdlib++','-Wl,-z,max-page-size=16384','-shared',
            '-o',$output,(Join-Path $project 'src\Spectrum.cpp'))
        $nativePaths += $relative
    }
    Push-Location $build
    try { Invoke-BuildTool "$tools\aapt.exe" (@('add',$unsigned) + $nativePaths) } finally { Pop-Location }
} else {
    Write-Warning 'NDK unavailable. Building the Java FFT only.'
}
Invoke-BuildTool "$tools\zipalign.exe" @('-f','4',$unsigned,$aligned)
if (-not (Test-Path -LiteralPath $keystore)) {
    Invoke-BuildTool keytool.exe @('-genkeypair','-keystore',$keystore,'-storepass','debug-only','-keypass','debug-only',
        '-alias','debug','-keyalg','RSA','-keysize','2048','-validity','3650','-dname','CN=CellScope Development')
}
Invoke-BuildTool "$tools\apksigner.bat" @('sign','--ks',$keystore,'--ks-pass','pass:debug-only',
    '--v4-signing-enabled','false','--out',$apk,$aligned)
Invoke-BuildTool "$tools\apksigner.bat" @('verify','--verbose',$apk)
Get-Item -LiteralPath $apk
