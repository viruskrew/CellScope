<h1 align="center"><img src="docs/images/cellscope-icon.svg" width="54" height="54" align="absmiddle" alt="CellScope app icon"> CellScope</h1>

![CellScope RF Analyzer • Android + HackRF One](docs/images/cellscope.png)

<p align="center"><kbd>CELLSCOPE 4.1</kbd>　<kbd>BUILD 41</kbd>　<kbd>ANDROID 9+</kbd>　<kbd>HACKRF ONE</kbd>　<kbd>RX ONLY</kbd></p>

[**Download APK**](https://github.com/viruskrew/CellScope/releases/latest) · [Report a bug](https://github.com/viruskrew/CellScope/issues/new/choose)

**CellScope** turns an Android phone and a HackRF One into a portable RF analyzer. Scan selected bands, follow intermittent transmissions and compare readings from different positions. All signal processing runs on the phone.

[Quick start](#quick-start) · [Gallery](#gallery) · [Field guide](#field-guide) · [Auto gain](#auto-gain) · [Controls](#controls) · [Captures](#captures) · [Themes](#theme-studio) · [Settings](#settings) · [Updates](#software-update) · [Build](#build) · [More projects](#more-projects)

## New in 4.1

A transmitter can go quiet while you move. **Burst Finder** keeps its recent peaks visible between transmissions. **Precision Finder** shows how those peaks change from one position to the next.

<p align="center">
  <a href="docs/images/41-live.png"><img src="docs/images/41-live.png" width="265" alt="Live RF meter with trend, spectrum and waterfall"></a>
  <a href="docs/images/41-finder.png"><img src="docs/images/41-finder.png" width="265" alt="Precision Finder with a tracked peak and full-span burst history"></a>
  <a href="docs/images/41-spectrum.png"><img src="docs/images/41-spectrum.png" width="265" alt="Spectrum Pro comparing two marked frequencies"></a>
</p>

## Quick start

1. Install the signed APK from [Releases](https://github.com/viruskrew/CellScope/releases) or [build it locally](#build). Use Android 9 or newer with USB host support.
2. Fit an antenna suited to your band. Connect the HackRF One with a USB data cable and an OTG adapter if needed. Allow USB access when Android asks.
3. Open **Tune**, choose a preset or enter a center frequency, start with **Standard** gain and tap **Apply**.
4. Tap **Start** for a single center. If you are still looking for activity, open **Tune → Bands**, enable a few bands, apply and tap **Hunt**.

> **What you can tell from a reading** · CellScope measures received energy. It cannot identify a phone, read messages, determine direction or give a distance in meters. A quiet device gives you nothing to follow. The receiving phone's own radios may also appear in the scan.

## Gallery

**Hunt → Home → Dual** · The scanner ranks the selected bands. Home keeps the top three in view. In **Dual → From Hunt**, select two results to see which receiver mode will be used. Here, 890 and 905 MHz require alternating visits (HOP).

<p align="center">
  <a href="docs/images/41-hunt.png"><img src="docs/images/41-hunt.png" width="265" alt="Hunt sorting eleven bands by burst activity"></a>
  <a href="docs/images/41-top.png"><img src="docs/images/41-top.png" width="265" alt="Live dashboard with the top three Hunt results"></a>
  <a href="docs/images/41-pair.png"><img src="docs/images/41-pair.png" width="265" alt="From Hunt with two frequencies selected for HOP"></a>
</p>

## Field guide

- **Burst Finder** learns the local background. Set a trigger of +4, +6, +9 or +12 dB. The log holds the latest 100 events per channel in memory. Clipped frames are excluded. Changing the trigger clears the log.
- **Precision Finder** compares the last two clean event peaks. A change of at least 2 dB shows Stronger or Weaker. The newest of twelve bars sits on the right. The dial can follow a selected peak while the bars cover the whole span.
- **Spectrum Pro** supports pinch zoom, markers, peak tracking and persistence. Clear Peaks resets the held overlays and meter maximum. Reception immediately starts collecting new peaks.

### Looking for a phone on silent

Ask someone to call your missing phone from another room. Check whether bursts repeatedly coincide with those calls. Other devices can share the same band.

1. **Hunt** → Choose Bursts, wait for several passes and tap Stop Hunt. Open a promising row in Live and choose a fixed gain that avoids clipping.
2. **Mark** → Set a reference at the doorway. Walk a few steps and pause for several bursts. Keep the antenna pointed the same way.
3. **Finder** → Compare the recent peaks. Repeat from a different angle to check whether reflections changed the result.
4. **Capture** → Save two positions under memorable names such as *Hallway* and *Desk*. Compare them before deciding where to look.

### Field tools

| Tool | When to use it |
| --- | --- |
| Smart Baseline | Learn the background for 60 seconds with the receiver in one position. Switch an accessory on and look for new activity. |
| RF History | Review up to 120 seconds of display data after a brief event. Export CSV for further analysis. |
| Room Map | Load a floor plan, place measurements manually and compare locations. Export the marked plan as PNG or PDF. |
| RF Lab | Compare two antenna trials at fixed gain. Keep the antenna position, frequency and span consistent. |

## Auto gain

Use **Auto** when signal levels vary widely. The filled button indicates automatic control. The outlined preset shows the active gain. Tap High, Medium, Standard or Low to take manual control.

<p align="center">
  <a href="docs/images/41-auto.png"><img src="docs/images/41-auto.png" width="304" alt="Auto running at Medium with a reference mark and trend"></a>
  <a href="docs/images/41-meter.png"><img src="docs/images/41-meter.png" width="304" alt="Expanded RF level with the change since Mark"></a>
</p>

- **Live and Zoom** share the Auto setting. Turn it off in Tune to adjust the preamp, LNA and VGA separately.
- **Overload protection** steps down on clipping or a peak at or above −7 dBFS. CellScope discards settling buffers before measuring again. Low is the minimum preset. If it still clips, move farther from the source.
- **Recovery** waits for sustained weak input and enough headroom for the next step. Hunt and Dual use the strongest reading across complete passes, so a quiet channel alone cannot raise the gain.
- **≈dBFS** estimates what the level would be at Standard gain. The estimate uses nominal gain differences. It can shift near the noise floor. Use fixed gain, span and antenna orientation for repeatable comparisons. USB diagnostics shows the uncompensated input peak and the number of changes.
- **Marks and trends** · An automatic gain change preserves your mark, starts a new trend and refreshes scan rankings. Switching to manual starts a fresh measurement.
- **Settings → Signal & display → Startup gain** lets you choose Remember, Auto or a fixed preset for the next launch. Remember follows saved tuning when Auto-save is enabled.

## Controls

<p align="center">
  <a href="docs/images/41-tune.png"><img src="docs/images/41-tune.png" width="265" alt="Tune with frequency, span and receiver gain"></a>
  <a href="docs/images/41-bands.png"><img src="docs/images/41-bands.png" width="265" alt="Band manager with eleven bands selected"></a>
  <a href="docs/images/41-bursts.png"><img src="docs/images/41-bursts.png" width="265" alt="Dual Burst Finder with Smart HOP and trigger controls"></a>
</p>

### Live • Dial, trend, spectrum and waterfall

| Display | How to read it |
|---|---|
| dBFS | Closer to zero means stronger. −35 dBFS is 10 dB above −45 dBFS. The scale is relative to digital full scale. |
| Dial / bar | The dial shows a short peak. The horizontal bar smooths recent peaks for easier tracking. |
| AVG / PK | Average power over the window / highest reading since Start or Reset. |
| Mark | Tap to set or replace the white reference line. Hold to clear it. |
| Trend | Newest readings appear on the right. Arrows indicate a change over 1 dB in a second. Variable indicates over 4 dB in two seconds. |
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
- **Bursts** ranks the strongest clean rise for each band after three background visits per gain. It keeps hits across AUTO changes. Stop Hunt holds the list for inspection or Capture. Home shows the top rises and fills remaining positions with recent levels.
- **Pin** takes priority in other sorting modes. **★** fills Dual slots A and B in selection order. A third star asks which to replace. Stars, pins, sorting and speed survive restart.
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

Use the large meter, change gain and check phone status as you walk. **Sound** toggles beeps. **Vib** offers Off, Light, Medium and Strong. Stronger signals speed up feedback. The More options menu includes sensitivity and a test pulse. Lock blocks accidental taps. Hold Unlock to release. Exit returns to Home.

Drag a lower corner to resize a card. Hold a chart to move it. **Edit** lets you move any card, hide it with × or bring it back. Finish with **Done**. Home and Zoom have separate layouts. Reset layout restores the current one.

## Captures

**Capture** saves a preview, readings and the measurement setup in **Library**. **Resume** starts a new measurement with that setup. Captures do not contain a continuous I/Q recording.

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

### Theme Studio

Open **Theme** and select a design to preview it. Tap **Apply** to use it across the app. Choose **Cancel** to leave your current theme in place.

<p align="center">
  <a href="docs/images/41-studio.png"><img src="docs/images/41-studio.png" width="265" alt="Orbit preview with all ten themes and Custom"></a>
  <a href="docs/images/41-custom.png"><img src="docs/images/41-custom.png" width="265" alt="Custom selected with independent text and instrument sizing"></a>
  <a href="docs/images/41-editor.png"><img src="docs/images/41-editor.png" width="265" alt="Custom color fields, corner radius and ten avatar choices"></a>
</p>

- **Built-in themes** · Vector, Orbit, Ember, Crimson, Ghost, Amber, Arctic, Stealth, Matrix and Daylight.
- **Custom** · Scroll to **Edit custom colors & avatar**. Enter six hex digits for each color, adjust the corner radius and pick a symbol. The preview shows the meter and text against your new colors.
- **Readability** · Set text and instrument sizes independently. For example, keep the controls compact and enlarge the readings.

### Performance and battery

Search **Settings** by name. Under **Performance & audio**, choose an FFT size and a Live interval. Turbo targets 40 ms and Extreme targets 20 ms. Hunt and Dual use separate timing.

<p align="center">
  <a href="docs/images/41-settings.png"><img src="docs/images/41-settings.png" width="265" alt="CellScope 4.1 settings with search"></a>
  <a href="docs/images/41-performance.png"><img src="docs/images/41-performance.png" width="265" alt="Live interval and FFT size"></a>
  <a href="docs/images/41-saver.png"><img src="docs/images/41-saver.png" width="265" alt="Battery Saver on with Eco timing"></a>
</p>

- **Phone** shows charge, battery temperature and recent average net current. + means charging and ≈ marks an estimate. The reading includes the screen, other apps and USB hardware.
- **Battery saver** (switch right, then Apply) hides Waterfall and stops generating its rows. Eco and RF only both target 200 ms Live updates. Switch left and Apply to restore your earlier Live speed and layout. If Waterfall was hidden separately, use Edit → Show Waterfall → Done. **RF only** also hides Trend and Spectrum while retaining trend data for captures. **Pause vibration** suppresses automatic pulses. Brightness stays unchanged. Savings depend on the device and workload.

### Appearance, profiles and reset

- **Appearance & layout** · Layout lock prevents accidental rearrangement. Night mode dims the app. Tap the CellScope icon to open the guide.
- **Auto-save** remembers tuning, gain, scale and layouts. Switch it off for temporary changes. Bands and settings have separate Apply buttons.
- **Profiles** · Save named setups. Export the current configuration as JSON. Loading or importing replaces the active setup after confirmation.
- **Reset settings** removes local profiles, custom bands, layouts and preferences after confirmation. Captures and exports stay. The event recording preference survives reset.

### Hunt & tools, Dual, alerts and timers

- **Hunt & tools** controls sorting, stars, pins, trend, peaks, scan speed and Capture. Hidden pins stop affecting order. Hidden speed retains its value. Compare, Rename and CSV can be hidden independently.
- **Dual** has its own visibility, speed, remembered pair, Auto Switch, TOP, mini trend, AVG/PK, gain controls, phone information, timer, Focus, marks, sound, vibration and Capture options.
- **Signal alert** triggers once per frequency at the chosen dBFS threshold. It rearms 3 dB below it. **Session timer** shows elapsed time. **Auto Stop** ends reception after 30 seconds to 30 minutes, including time spent in Freeze. Save a capture yourself before the limit.

### USB diagnostics and privacy

- **USB diagnostics** opens from the USB status on Home. Check connection, throughput, errors and waterfall rows. If disconnected, check the data cable, OTG support and Android permission, reconnect and restart reception.
- **App log** stores up to 100 local events, newest first, with date, time and UTC offset. The next event replaces the oldest. Disable **Record events** to pause logging. Export TXT or confirm **Clear log** independently. Review frequencies before sharing.

RF measurements work offline. Use the receiver only where you have permission to measure.

## Software update

Open **Software update** from Settings or About. Tap **What’s new** for release notes. The update mode saves independently of RF Auto-save. Last checked shows the most recent successful request.

| Mode | When CellScope contacts GitHub | What happens next |
|---|---|---|
| **Manual** (default) | When you tap Check for updates | Choose Download update to continue. |
| **Check only** | On launch, once a day after a successful check | A notice tells you when a new release is available. You choose when to download. |
| **Auto update** | On launch on the same daily schedule | While idle, CellScope downloads the update over Wi-Fi or mobile data and opens the Android installer. |

1. Stop reception before updating. Keep CellScope in the foreground during download.
2. CellScope verifies the APK size, SHA-256 digest, package name, newer build number and signing certificate.
3. Android may ask you to allow installations from CellScope. Return and confirm **Update**. You can revoke the permission afterwards.
4. Reopen CellScope and check the version under About. Installing over the existing app keeps settings, profiles and the Library.

### If the update pauses

- **Android asks which app to use** — Choose the system Package Installer. Selecting Just once leaves your defaults unchanged.
- **Play Protect offers a scan** — Let the scan finish before continuing. Keep device protection enabled.
- **The release page shows a newer version** — GitHub can briefly cache the previous result. Wait a minute, then tap Check for updates again.
- **Verification failed** — Stop and check the installation source. Keep your existing installation and export important data before making changes.

Update requests go to GitHub and its download servers. They contain no RF readings, saved captures or app logs. No background service runs while the app is closed.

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
**Signal path** · HackRF One → USB I/Q → FFT (512, 1024, 2048 or 4096 points) → 192 display bins

## More projects

| | From the same workbench |
|:---:|:---|
| [<img src="docs/images/airscanner.png" width="88" alt="AirScanner">](https://github.com/viruskrew/AirScanner) | **[AirScanner](https://github.com/viruskrew/AirScanner)** · Android + XIAO ESP32-C3<br>Looking for a Bluetooth Low Energy device? Pick a nearby advertiser and follow its RSSI on a live meter and trace as you move the external antenna. |
| [<img src="docs/images/kat-mobile.svg" width="88" alt="KAT-Mobile">](https://github.com/KaraZajac/KAT-Mobile) | **[KAT-Mobile](https://github.com/KaraZajac/KAT-Mobile)** · Android + HackRF<br>Save radio captures from your own remotes, search the signal library and compare waveforms side by side. [My Android contribution](https://github.com/KaraZajac/KAT-Mobile/pull/3) |

**A big shout-out to Kara [@KaraZajac](https://github.com/KaraZajac)** 👋 Your [KAT](https://github.com/KaraZajac/KAT) toolkit is what I brought to Android with KAT-Mobile. Thanks for giving me a reason to keep the HackRF plugged in long after midnight.

---

<p align="center"><a href="https://github.com/viruskrew"><img src="docs/images/acidcookie.jpg" width="84" alt="AcidCooKie"></a><br><b>Coded by <a href="https://github.com/viruskrew">AcidCooKie</a></b><br><i>See you on the spectrum.</i></p>
