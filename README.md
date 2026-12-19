<h1 align="center"><img src="docs/images/cellscope-icon.svg" width="54" height="54" align="absmiddle" alt="CellScope app icon"> CellScope</h1>

![CellScope RF Analyzer • Android + HackRF One](docs/images/cellscope.png)

<p align="center"><kbd>CELLSCOPE 4.1</kbd>　<kbd>BUILD 41</kbd>　<kbd>ANDROID 9+</kbd>　<kbd>HACKRF ONE</kbd>　<kbd>RX ONLY</kbd></p>

[**Download APK**](https://github.com/viruskrew/CellScope/releases/latest) · [Report a bug](https://github.com/viruskrew/CellScope/issues/new/choose)

# Find the signal. Narrow the search.

Your phone is on silent. You've checked the sofa twice. If the phone is still transmitting, a burst of radio energy might give you a clue about which room to search next.

**CellScope turns an Android phone and a HackRF One into a portable RF analyzer.** Scan the bands you choose, follow two frequencies as you walk, then save what you saw and compare it with a second pass. Everything runs on the phone.

[Gallery](#gallery) · [Quick start](#quick-start) · [Field guide](#field-guide) · [Auto gain](#auto-gain) · [Controls](#controls) · [Captures](#captures) · [Settings](#settings) · [Updates](#software-update) · [Build](#build) · [More projects](#more-projects)

## New in 4.1

**Follow short transmissions while you walk.** Start with Hunt → Bursts, let several sweeps finish and tap Stop Hunt. Select a result to open Live, choose a fixed gain that avoids clipping, then open Finder. Pause for several bursts at each position and keep the antenna pointed the same way.

<p align="center">
  <img src="docs/images/41-live.png" width="265" alt="Live RF meter with trend, spectrum and waterfall">
  <img src="docs/images/41-finder.png" width="265" alt="Precision Finder with a tracked peak and full-span burst history">
  <img src="docs/images/41-spectrum.png" width="265" alt="Spectrum Pro comparing two marked frequencies">
</p>

- **Burst Finder** learns the local background. Set a trigger of +4, +6, +9 or +12 dB. The log holds the latest 100 events per channel in memory. Clipped frames are excluded. Changing the trigger clears the log.
- **Precision Finder** compares the last two clean event peaks. A change of at least 2 dB shows Stronger or Weaker. The newest of twelve bars sits on the right. The dial can follow a selected peak while the bars cover the whole span.
- **Spectrum Pro** supports pinch zoom, markers, peak tracking and persistence. Clear Peaks resets the held overlays and meter maximum. Reception immediately starts collecting new peaks.
- **Smart Baseline** learns one fixed setup for 60 seconds. **RF History** replays up to 120 seconds of display data and exports CSV. **Room Map** supports a local plan image, manual points, comparison rings and PNG or PDF export. **RF Lab** compares two antenna trials at fixed gain.
- **Live speed** now includes Turbo (40 ms) and Extreme (20 ms). These are target window intervals. Check throughput in USB diagnostics. Hunt and Dual use separate timing.

<p align="center">
  <img src="docs/images/41-themes.png" width="265" alt="Theme Studio with ten themes and a custom editor">
  <img src="docs/images/41-performance.png" width="265" alt="FFT size and Live measurement intervals">
  <img src="docs/images/41-saver.png" width="265" alt="Battery saver switched on with Eco selected">
</p>

## Gallery

Six live views from a Galaxy S24 Ultra connected to a HackRF One. Open any screenshot for the full view.

| **Live • 1725 MHz** | **Hunt • 11 bands** | **Home • Top 3** |
| :---: | :---: | :---: |
| [<img src="docs/images/live.png" width="272" alt="Live • 1725 MHz">](docs/images/live.png) | [<img src="docs/images/hunt.png" width="272" alt="Hunt • 11 bands">](docs/images/hunt.png) | [<img src="docs/images/top-three.png" width="272" alt="Home • Top 3">](docs/images/top-three.png) |

| **Dual • A + B** | **Focus • B +5.6 dB** | **Zoom • RF level** |
| :---: | :---: | :---: |
| [<img src="docs/images/dual.png" width="272" alt="Dual • A + B">](docs/images/dual.png) | [<img src="docs/images/focus.png" width="272" alt="Focus • B +5.6 dB">](docs/images/focus.png) | [<img src="docs/images/zoom.png" width="272" alt="Zoom • RF level">](docs/images/zoom.png) |

## Quick start

1. Install the signed APK from [Releases](https://github.com/viruskrew/CellScope/releases) or [build it locally](#build). Use Android 9 or newer with USB host support.
2. Fit an antenna suited to your band. Connect the HackRF One with a USB data cable and an OTG adapter if needed. Allow USB access when Android asks.
3. Open **Tune**, choose a preset or enter a center frequency, start with **Standard** gain and tap **Apply**.
4. Tap **Start** for a single center. If you are still looking for activity, open **Tune → Bands**, enable a few bands, apply and tap **Hunt**.

> **What you can tell from a reading** · CellScope measures received energy. It cannot identify a phone, read messages, determine direction or give a distance in meters. A quiet device gives you nothing to follow. The receiving phone's own radios may also appear in the scan.

## Field guide

### A phone on silent

If you can call your own missing phone, have someone call it from another room. Watch for activity that repeatedly starts and stops with the calls. Busy bands contain many unrelated signals, so check the timing several times before following a peak.

1. **Hunt** → Tap a promising row to follow it in Live. Keep the antenna orientation, span and gain steady.
2. **Mark** → Stand in the doorway and save a reference. Walk a few steps, stop and wait for the next burst.
3. **Zoom** → Follow the bar or listen for faster beeps. Return to the doorway and repeat from another angle. Walls, reflections and your body can move the apparent peak.
4. **Capture** → Save two positions under memorable names such as *Hallway* and *Desk*. Compare them before deciding where to look.

**Reading the gallery** · In Focus, B at 1770 MHz reads **+5.6 dB** relative to its own mark. That tells you how much the reading changed at B. The difference between A and B is a separate measurement.

### Two more reasons to take a walk

- **Find interference.** Take a baseline near your desk. Switch one of your own accessories on and off. Look for a stripe in Waterfall that comes and goes with it.
- **Check a workspace you manage.** Save a normal scan, repeat it after equipment changes and investigate new peaks. A new peak alone cannot establish that a device is unauthorized.

## Auto gain

**Turn on Auto, then walk from a quiet room toward a stronger signal.** The filled Auto button shows who controls the receiver. The outlined preset shows the gain currently in use. Tap High, Medium, Standard or Low to take manual control.

| **Live · Mark** | **Hunt · shared gain** | **Dual · shared gain** |
|:---:|:---:|:---:|
| [<img src="docs/images/auto-live.png" width="272" alt="Auto in Live with a reference mark">](docs/images/auto-live.png) | [<img src="docs/images/auto-hunt.png" width="272" alt="Hunt with Auto enabled">](docs/images/auto-hunt.png) | [<img src="docs/images/auto-dual.png" width="272" alt="Dual with Auto enabled">](docs/images/auto-dual.png) |

- **Live and Zoom** use the same Auto button. You can also enable it under Tune. Disable it there to adjust the preamp, LNA and VGA separately.
- **Overload protection** steps down on clipping or a peak at or above −7 dBFS. CellScope discards settling buffers before measuring again. Low is the minimum preset. If it still clips, move farther from the source.
- **Recovery** waits for sustained weak input and enough headroom for the next step. Hunt and Dual use the strongest reading across complete passes, so a quiet channel alone cannot raise the gain.
- **≈dBFS** estimates what the level would be at Standard gain. The estimate uses nominal gain differences. It can shift near the noise floor. Use fixed gain, span and antenna orientation for repeatable comparisons. USB diagnostics shows the uncompensated input peak and the number of changes.
- **Marks and trends** keep your reference through automatic steps. A new trend starts and scan rankings refresh when the gain changes. Switching to a manual preset starts a fresh measurement.
- **Settings → Signal & display → Startup gain** lets you choose Remember, Auto or a fixed preset for the next launch. Remember follows saved tuning when Auto-save is enabled.

## Controls

**Start** · **Hunt** · **Dual** · **Mark** · **Reset** · **Zoom**

| **Tune** | **Band manager** | **Dual • From Hunt** |
| :---: | :---: | :---: |
| [<img src="docs/images/tune.png" width="272" alt="Tune">](docs/images/tune.png) | [<img src="docs/images/bands.png" width="272" alt="Band manager">](docs/images/bands.png) | [<img src="docs/images/select.png" width="272" alt="Dual • From Hunt">](docs/images/select.png) |

### Live • Dial, trend, spectrum and waterfall

| Display | How to read it |
|---|---|
| dBFS | Closer to zero means stronger. −35 dBFS is 10 dB above −45 dBFS. The scale is relative to digital full scale. |
| Dial / bar | The dial shows a short peak. The horizontal bar smooths recent peaks for easier tracking. |
| AVG / PK | Average power over the window / highest reading since Start or Reset. |
| Mark | Tap to set or replace the white reference line. Hold to clear it. |
| Trend | Last 30 seconds, newest on the right. Arrows indicate over 1 dB in a second. Variable means over 4 dB in two seconds. |
| Spectrum / Waterfall | Frequency increases to the right. The waterfall adds the newest row at the top. Compare colors with the same theme and scale. |

**Strong Signal** appears after 0.6 seconds at or above −20 dBFS. **CLIP** means samples hit the input limit. Reduce gain and set a new mark.

**Freeze** holds the view while USB reception continues. **Stop** ends reception and holds the frame. **Reset** clears measurements, marks, charts and rankings while keeping the frequency.


### Tune • Frequency, span, gain and display scale

Enter **1–6000 MHz** with up to three decimal places. The step buttons move 1 MHz. Choose **Apply** to confirm or **Cancel** to discard.

**Span** · 0.25 / 0.5 / 1 / 2 / 4 / 6 / 8 / 10 / 12 / 16 MHz. The 16 MHz view extends past the nominal 12 MHz filter.

| Gain | Preamp | LNA | VGA |
|---|---:|---:|---:|
| High | +14 dB | 32 dB | 32 dB |
| Medium | — | 24 dB | 20 dB |
| **Standard** | — | 16 dB | 16 dB |
| Low | — | 8 dB | 10 dB |

**Spectrum scale** · Use 0 dB as a starting point, +10 or +20 for faint detail and −10 for strong peaks. This affects Spectrum and Waterfall colors and levels only. Receiver gain stays the same.


### Hunt • Band manager, sorting, pins and favorites

- **Band manager** · Add, edit or delete presets with a unique center and span. Set **Use in Hunt**, save the row and apply the list. All, None and Restore simplify bulk changes. The selection survives restart even with Auto-save off.
- **SCAN / WAIT** · One center is active at a time. WAIT means the first reading is pending. Age shows how long ago the last measurement finished. Each mini trend holds up to 24 visits. Overlapping spans may show the same signal.
- **Smart** · After the first pass, a challenger needs a 3 dB lead for two consecutive passes to move up. **Live** follows recent strength. **Fixed** uses the band list order. Name and Frequency override these choices. Touching the list pauses sorting until three seconds after release. Readings continue.
- **Bursts** ranks the strongest clean rise for each band after three background visits per gain. It keeps hits across AUTO changes. Stop Hunt holds the list for inspection or Capture. Home shows the top rises and fills remaining positions with recent levels. **Pin** takes priority in other sorting modes. **★** fills Dual slots A and B in selection order. A third star asks which to replace. Stars, pins, sorting and speed survive restart.
- **All / Favs** filters the visible list. It reopens on All. To limit actual scanning, enable **Settings → Hunt & tools → Hunt favorites only**. Only enabled, starred bands qualify. Turn it off to pick your first star. Changing it stops the current scan.
- **Fast / Normal / Accurate** · 120 / 220 / 450 ms per center plus tuning time. Longer visits give each band more observation time and increase the wait before the next pass.
- **Back** keeps Hunt running on Home. Tap a row to enter Live. **Resume Hunt** begins a fresh pass. **Reset peaks** keeps trends. **Clear results** clears readings and rankings while scanning continues.


### Dual • Choose A and B, follow both, focus on one

**Dual Auto** processes both channels in parallel when both complete spans fit within a shared 12 MHz window. Wider pairs and Strongest use HOP. Turn on Smart HOP in Bursts for up to three consecutive visits to the more active band before revisiting the other. Turn it off for equal visits. Check the age on each meter. Very short bursts can fall between visits. Dual skips the waterfall.

| Source | What happens when you start |
|---|---|
| Favorites | Uses two enabled stars. With fewer than two, use Band list or Custom. |
| From Hunt | Pick any two rows from the current scan. Start Dual replaces Hunt. |
| Strongest | Sweeps eligible bands and holds the top two. Auto Switch repeats the sweep after 30 seconds of tracking. |
| Band list / Custom | Choose two saved bands or enter distinct centers using the current Tune span. Manual pairs stay fixed. |
| Last session | Recalls the previous pair when Remember selection is enabled. |

**Tap to Focus** enlarges a meter while the other continues updating. Tap again to return. Hold one meter to toggle its mark. Tap **Mark all** for both references or hold to clear both. **TOP** highlights the strongest recent result. AVG covers up to 24 visits.

Manually changing gain affects both slots, restarts the timer and clears marks and peaks. Strongest repeats its sweep. Hold **Unlock** to release the touch lock. **Stop** and **Exit** end Dual reception.


### Zoom • Hands-free feedback and layout

Use the large meter, change gain and check phone status as you walk. **Sound** toggles beeps. **Vib** offers Off, Light, Medium and Strong. Stronger signals speed up feedback. More options includes sensitivity and a test pulse. Lock blocks accidental taps. Hold Unlock to release. Exit returns to Home.

Drag a lower corner to resize a card. Hold a chart to move it. **Edit** lets you move any card, hide it with × or bring it back. Finish with **Done**. Home and Zoom have separate layouts. Reset layout restores the current one.


## Captures

**Capture → Library → Compare or Resume**

A capture stores a preview, readings and the measurement setup. Resume starts fresh reception using the saved plan. The snapshot contains no continuous I/Q stream for playback.

| Mode | Saved data | Compare and export |
|---|---|---|
| Live | Levels, trend and last spectrum frame | Solid A and dashed B. Match center and span for spectrum. CSV includes smoothed samples. |
| Hunt | Entire selected list, including rows off screen | Compare measured bands with matching center and span. One CSV row per band. |
| Dual | Both slots, even in Focus | Match by center and span. One CSV row per slot. Resume restores the fixed pair and speed. |

### Reading a comparison and deleting files safely

Open A and select **Compare** to choose B of the same type. **B − A** is positive when the second capture is stronger. Keep gain, span and scan speed consistent. Live trends align at their endpoints. Resume Hunt uses the saved list without replacing Band manager. Older PNGs open as images only.

- **Rename** changes the Library title. An empty name restores the default. **Delete A/B** permanently removes that Library record and private preview after confirmation. A and B here refer to whole captures.
- **Settings → Pictures & exports** manages separate PNG copies and exports. Android 10+ stores images in `Pictures/CellScope`. Match the timestamp before deleting. **Find export** lets you select an older PNG, CSV, TXT or JSON. Cloud deletion can propagate to synced devices.
- Uninstalling removes private records. Keep external copies of important results.


## Settings

| **Settings** | **Themes** |
| :---: | :---: |
| [<img src="docs/images/settings.png" width="310" alt="Settings">](docs/images/settings.png) | [<img src="docs/images/themes.png" width="310" alt="Themes">](docs/images/themes.png) |

### Appearance, profiles and reset

- **Theme** → choose one of ten themes or Custom → **Apply**. The CellScope icon always opens the built-in guide. Layout lock prevents rearranging cards. Night mode dims the app.
- **Auto-save** remembers tuning, gain, scale and layouts. Switch it off for temporary changes. Bands and settings have separate Apply buttons.
- **Profiles** saves named setups. Export the current configuration as JSON. Loading or importing replaces the active setup after confirmation.
- **Reset settings** removes local profiles, custom bands, layouts and preferences after confirmation. Captures and exports stay. The event recording preference survives reset.


### Hunt & tools, Dual, alerts and timers

- **Hunt & tools** controls sorting, stars, pins, trend, peaks, scan speed and Capture. Hidden pins stop affecting order. Hidden speed retains its value. Compare, Rename and CSV can be hidden independently.
- **Dual** has its own visibility, speed, remembered pair, Auto Switch, TOP, mini trend, AVG/PK, gain controls, phone information, timer, Focus, marks, sound, vibration and Capture options.
- **Signal alert** triggers once per frequency at the chosen dBFS threshold. It rearms 3 dB below it. **Session timer** shows elapsed time. **Auto Stop** ends reception after 30 seconds to 30 minutes, including time spent in Freeze. Save a capture yourself before the limit.


### Battery, USB diagnostics and privacy

- **Phone** shows charge, battery temperature and recent average net current. + means charging and ≈ marks an estimate. The reading includes the screen, other apps and USB hardware.
- **Battery saver** (switch right, then Apply) hides Waterfall and stops generating its rows. Eco and RF only both target 200 ms Live updates. Switch left and Apply to restore your earlier Live speed and layout. If Waterfall was hidden separately, use Edit → Show Waterfall → Done. **RF only** also hides Trend and Spectrum while retaining trend data for captures. **Pause vibration** suppresses automatic pulses. Brightness stays unchanged. Savings depend on the device and workload.
- **USB diagnostics** opens from the USB status on Home. Check connection, throughput, errors and waterfall rows. If disconnected, check the data cable, OTG support and Android permission, reconnect and restart reception.
- **App log** stores up to 100 local events, newest first, with date, time and UTC offset. The next event replaces the oldest. Disable **Record events** to pause logging. Export TXT or confirm **Clear log** independently. Review frequencies before sharing.

RF measurements work offline. Software update connects to GitHub for release metadata and APK downloads. Use the receiver only where you have permission to measure.


## Software update

| **Check for updates** | **What’s new** |
|:---:|:---:|
| [<img src="docs/images/software-update.png" width="306" alt="CellScope 3.5.2 update modes, version and last check">](docs/images/software-update.png) | [<img src="docs/images/release-notes.png" width="306" alt="Themed release notes with numbered cards">](docs/images/release-notes.png) |

**Coming from 3.5?** Download the signed APK from [GitHub Releases](https://github.com/viruskrew/CellScope/releases/latest) and install it over your existing app. The built-in updater is available starting with 3.5.1.

Open **Settings → Software update** or tap **Software update** in **About**. The selection saves immediately, independently of the RF Auto-save switch. Last checked shows the local time of the most recent successful request. Tap What’s new to read every item in your current theme.

| Mode | When CellScope contacts GitHub | What happens next |
|---|---|---|
| **Manual** (default) | When you tap Check for updates | Tap the release notes for the full text. Tap Download update to continue. |
| **Check only** | On launch, once a day after a successful check | A notice tells you when a new release is available. You choose when to download. |
| **Auto update** | On launch on the same daily schedule | While idle, CellScope downloads the update over Wi-Fi or mobile data and opens the Android installer. |

1. Stop reception before updating. Keep CellScope in the foreground during download.
2. CellScope verifies the APK size, SHA-256 digest, package name, newer build number and signing certificate.
3. Android may ask you to allow installations from CellScope. Return and confirm **Update**. You can revoke the permission afterwards.
4. Reopen CellScope and check the version under About. Installing over the existing app keeps your settings, profiles and Library. Uninstalling removes private data.

### If the update pauses

- **Android asks which app to use** — Choose the system Package Installer. Selecting Just once leaves your defaults unchanged.
- **Play Protect offers a scan** — Let the scan finish before continuing. Keep device protection enabled.
- **The release page shows a newer version** — GitHub can briefly cache the previous result. Wait a minute, then tap Check for updates again.
- **Verification failed** — Stop and check the installation source. A development build uses a different signing key. Keep your existing installation and export important data before considering any changes.

Update requests go to GitHub and its download servers. They contain no RF readings, saved captures or app logs. No background service runs while the app is closed. Development builds use a different signing key and reject the official APK.

## Build

### Windows • Build and install from source

Install JDK 17 on PATH, Android SDK Platform 35 and Build Tools 35.0.0 under `%LOCALAPPDATA%\Android\Sdk`. For native FFT support use NDK 27.2.12479018 or set `ANDROID_NDK_HOME`. The Java FFT is available as a fallback.

```powershell
.\Build.cmd --quiet
```

The build writes `CellScope.apk`. With ADB available and a phone authorized for debugging, install it with the following command.

```powershell
adb install -r .\CellScope.apk
```

Local builds use a development key and cannot update the official APK. Keep the same key for subsequent local builds. Keep signing keys private. ADB is optional for everyday reception.

**Package** · `app.cookietools.cellscope2`  
**Signal path** · HackRF One → USB I/Q → 512-point FFT → 192 display bins


## More projects

| | From the same workbench |
|:---:|:---|
| [<img src="docs/images/airscanner.png" width="88" alt="AirScanner">](https://github.com/viruskrew/AirScanner) | **[AirScanner](https://github.com/viruskrew/AirScanner)** · Android + XIAO ESP32-C3<br>Looking for a Bluetooth Low Energy device? Pick a nearby advertiser and follow its RSSI on a live meter and trace as you move the external antenna. |
| [<img src="docs/images/kat-mobile.svg" width="88" alt="KAT-Mobile">](https://github.com/KaraZajac/KAT-Mobile) | **[KAT-Mobile](https://github.com/KaraZajac/KAT-Mobile)** · Android + HackRF<br>Save radio captures from your own remotes, search the signal library and compare waveforms side by side. [My Android contribution](https://github.com/KaraZajac/KAT-Mobile/pull/3) |

**A big shout-out to Kara [@KaraZajac](https://github.com/KaraZajac)** 👋 Your [KAT](https://github.com/KaraZajac/KAT) toolkit is what I brought to Android with KAT-Mobile. Thanks for giving me a reason to keep the HackRF plugged in long after midnight.

---

<p align="center"><a href="https://github.com/viruskrew"><img src="docs/images/acidcookie.jpg" width="84" alt="AcidCooKie"></a><br><b>Coded by <a href="https://github.com/viruskrew">AcidCooKie</a></b><br><i>See you on the spectrum.</i></p>
