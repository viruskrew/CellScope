package app.cookietools.cellscope;

final class Guide {
 static final String[] tabs={"Live","Tune","Hunt","Dual","Zoom","Library","Settings"};
 static final String[][][] pages={
  {
   {"First measurement","Connect HackRF One and allow USB access. Tap Tune, select a center and span, then Start. Stop holds the last frame. Start again for a fresh session."},
   {"Read the meters","The dial shows the highest short peak in each measurement window. The bar smooths recent peaks. AVG averages linear power in that window. PEAK holds the highest reading since Start or Reset."},
   {"Mark and compare","Tap Mark to place a white line at the current bar level. +5 dB means the signal rose 5 dB above that point. Tap again to replace the mark. Hold Mark to clear it."},
   {"Trend","The newest sample is on the right. The chart rescales the last 30 seconds. Arrows show changes over 1 dB in one second. Variable indicates a swing over 4 dB in two seconds."},
   {"Strong signal and clipping","Strong Signal means at least −20 dBFS for 0.6 seconds. Clipping means samples hit the input limit. Try lower gain. A strong signal cannot identify a source or measure distance."},
   {"Freeze and Reset","Freeze holds the Live display while reception continues. Resume shows new readings. Reset clears peaks, marks, charts and rankings without changing the frequency."}
  },{
   {"Center frequency","Tap a preset for its center and span, or enter 1–6000 MHz with up to three decimals. The buttons step by 1 MHz. Apply confirms. Cancel discards changes."},
   {"Span","Choose how much spectrum to measure around the center. The 16 MHz view extends beyond the 12 MHz filter. Keep gain and span constant for comparable readings."},
   {"Auto gain","Tap Auto on Home, Zoom or Dual. The filled button selects Auto and the outlined preset shows the hardware gain. Tap any preset to return to manual. Choose a launch mode in Settings › Signal & display."},
   {"Reading ≈dBFS","Auto estimates levels at Standard gain using nominal gain differences. Mark, trends, spectrum, alerts and comparisons follow this reference. Noise, clipping and real amplifier response can affect the estimate. USB diagnostics shows the raw peak. A gain change starts a new trend and refreshes rankings. Marks stay approximate, especially near the noise floor. Use fixed gain for repeatable comparisons."},
   {"Protection","Overload reduces gain immediately. Weak input must persist across complete passes before gain increases. Hunt and Dual share one gain. A clipped visit is retried at lower gain when possible. At Low, clipping can still occur."},
   {"Gain","High, Medium, Standard and Low set receiver sensitivity. Try Standard first. If samples clip, use Low. The preamp adds 14 dB. LNA and VGA control separate stages."},
   {"Scale","Use 0 dB for the default view, +10 or +20 for faint detail and −10 for high peaks. Only the chart and waterfall change."},
   {"Waterfall","Frequency runs left to right. New rows appear at the top. Color follows power. Compare colors using the same scale and theme. Hiding this card or starting Hunt pauses new rows. Check USB diagnostics for its status."}
  },{
   {"Choose bands","Open Tune › Bands or Settings › Band manager. Switch on only the centers you want. Tap Apply to save the selection, even if Auto-save is off."},
   {"Add or edit","Tap + Add or tap a band name. Enter a unique frequency, name and span. Choose Use in Hunt, then Save and Apply. Save only changes the draft."},
   {"Start and return","Hunt starts the scanner. Home keeps scanning and shows the three strongest recent readings. Tap Hunt Active to reopen the list. Stop Hunt ends the scan and restores your previous Live center."},
   {"Read each row","HackRF measures one center at a time. SCAN marks the current center. Seconds show the age of the last completed measurement. WAIT means no result yet. The meter shows dBFS. Values closer to zero are stronger."},
   {"Follow a band","Tap the name or meter in the scanner, or a Top 3 card on Home. Live uses that band's center and span. Resume Hunt starts a fresh pass with the previous selection. A new pass clears old peaks and mini trends."},
   {"Smart, Live or Fixed","In Settings › Hunt & tools, Smart starts after a full pass. A challenger must lead by at least 3 dB on two consecutive passes to move up. Live ranks recent levels. Fixed follows Band manager order. Frequency and Name override this setting."},
   {"Steady taps","Sorting pauses while you touch or scroll and for three seconds afterwards. Readings continue updating. Pin keeps a row above others. Home Top 3 always follows recent strength."},
   {"Favorites","Star up to two enabled bands. A and B fill Dual. Tap a third star to choose a replacement or cancel. Tap a star again to remove it. All / Favs filters the screen only. Stars, pins, sort and speed are remembered after a restart. The view reopens on All."},
   {"Hunt favorites only","Enable this in Settings › Hunt & tools to scan only starred centers also enabled in Bands. Turn it off to add your first star. Changing this setting stops an active Hunt. A resumed capture uses its own saved list."},
   {"Customize Hunt","Hide the sorting tabs, stars, pins, trend, peaks, speed or Capture under Hunt & tools. Hidden pins stop influencing rank. Hiding speed keeps its last value."},
   {"Mini trend and peaks","The line shows up to 24 recent readings for one band. The change in dB compares its last two visits. PK is its highest reading. Reset › Reset peaks keeps the trend and clears the maxima."},
   {"Clear Hunt results","Tap Reset › Clear results and confirm. Rankings, readings, mini trends and peaks start over immediately. Scanning continues. Favorites, pins, captures and the app log stay. If Reset is hidden, enable Peaks in Hunt & tools."},
   {"Scan speed","Tap the speed button to cycle through Fast (120 ms), Normal (220 ms) and Accurate (450 ms), plus tuning time per center. Longer windows can catch brief peaks but revisit other bands less often. Compare readings at the same speed, span and gain."},
   {"Send to Dual","Tap Dual beside Stop Hunt. Stars prefill A and B in the order you chose them. From Hunt lets you pick any two frequencies in this scan. Start Dual replaces Hunt with the chosen scan."},
   {"Capture a scan","Capture saves a screenshot and all selected bands, including rows outside the visible list. Open Library on Home to review readings and peaks. Resume Hunt uses the saved plan without replacing Band manager."},
   {"USB diagnostics","Tap the USB status on Home to check counts and spans. Rankings expire after at least 8 seconds, longer for large lists. Overlapping bands can show the same source."}
  },{
   {"Start tracking","Tap Dual beside Hunt. Dual follows two centers. Select the source, check the slots and tap Start Dual. HackRF visits one center at a time. The age shows when each level was measured. Faster visits reduce the chance of missing brief changes on the other center."},
   {"Favorites","Star two enabled bands in Hunt to fill A and B automatically. A third star asks which one to replace. The pair and its order survive a restart. Empty or incomplete Favorites cannot start. Switch to Band list or Custom for manual selection."},
   {"Choose slots","From Hunt lists the current scan. Band list includes all saved bands. Tap a selected row to free a slot. Custom accepts distinct centers from 1 to 6000 MHz with the current Tune span. Last session recalls the previous pair if Remember selection is enabled."},
   {"Strongest","Sweep the bands allowed by Hunt and keep the strongest two. Enable Auto Switch for another sweep after 30 seconds of tracking. Manual selections stay fixed. TOP highlights the highest recent reading."},
   {"Gain controls","High, Medium, Standard and Low apply to all slots. Use less gain when CLIP appears. Changing gain restarts the session, resets marks, peaks and the timer, and repeats Strongest selection. Hide the row in Settings › Dual."},
   {"Tap to Focus","Tap a meter to enlarge it. The other slot continues measuring. Tap again to return. Hold a meter to set or clear its mark. Mark all stores each latest reading. Hold Mark all to clear references."},
   {"Read the display","AVG averages power over up to 24 visits. PK is the highest level since Reset. The lower line shows a mini trend or a visit count. No waterfall is drawn. Compare similar gains and spans."},
   {"Controls","Lock prevents taps. Hold Unlock to release. Reset clears readings and marks. Stop and Exit both end reception. Dual uses separate sound and vibration switches. Battery saver can still pause vibration."},
   {"Capture and resume","Capture saves all slots even in Focus. Library › Resume Dual starts a new fixed scan with the saved centers and speed. Compare matches center and span. Export CSV saves one row per slot."},
   {"Preferences","Settings › Dual controls visibility, scan speed, saved slots, alerts by sound or vibration, timer, phone info, focus, marks, capture and meter details. The session limit in Hunt & tools also applies here."}
  },{
   {"Zoom controls","Tap Zoom for a larger meter and separate layout. Change gain directly. Battery information stays visible. Tap Exit to return to Home."},
   {"Sound and vibration","Tap Sound to toggle beeps. Tap Vib to choose Off, Light, Medium or Strong. More options opens sensitivity and a test pulse. Higher levels produce faster feedback."},
   {"Touch lock","Lock appears only in Zoom. Hold Unlock to regain control. Layout lock in Appearance prevents rearranging cards independently."},
   {"Customize cards","Drag the lower right corner to resize. Hold a chart and drag to move it. Edit lets you move any card, hide it with × or show it again. Done closes the editor."},
   {"Reset layout","Edit › Reset layout restores only the current dashboard. Hunt temporarily shows rankings during a scan. Auto-save remembers both layouts."}
  },{
   {"Capture","Tap Capture during Live or Hunt to save a picture, readings and RF settings. Freeze first for a specific Live frame. Library keeps records on this phone."},
   {"Review","Open Library and tap an entry. Tap its image to enlarge. Drag across Saved Trend to inspect a reading and its age. Hunt records show the selected centers and their last peaks."},
   {"Resume","Resume starts a new measurement with the saved tuning, gain and scale. A saved Hunt uses its own selection for that run. Your Band manager list stays intact."},
   {"What is stored","A capture is a snapshot, not a continuous IQ recording. It cannot replay radio samples. Open older PNG lets you view an image from a previous version. Those files have no RF setup to resume."},
   {"Rename and export","Open a record. Rename changes the Library title. A blank name restores the default. Export CSV saves Live readings and smoothed samples or one row per selected Hunt band. Choose the destination in Android."},
   {"Compare","Open A, tap Compare and choose B of the same type. Positive change means B is stronger. Hunt compares only measured rows with matching centers and spans. Bars run from −100 to 0 dBFS. Keep gains and speed equal."},
   {"Live overlays","Solid A and dashed B share one scale. Trend ends at each saved reading. Spectrum compares the last FFT frames at the same center and span. Older captures may only have Trend."},
   {"Dual records","Open a Dual record to see A and B with their own levels, averages, peaks and marks. Resume Dual uses the saved pair. To delete both slots as one record, tap Delete beside the pair and confirm the date and frequencies. Pictures and exports stay. Archived scans with more than two centers can be reviewed and exported."},
   {"Delete a capture","Tap Delete beside a Library entry or Remove from library in its preview. In Compare scroll down to Delete A or Delete B. Check the date and confirm. This permanently removes that measurement and its private preview. Compare uses the same records as Library."},
   {"Pictures and exports","Delete removes only the private Library record. To remove its PNG as well, go to Settings › Pictures & exports, select the matching date and time, then confirm Delete."},
   {"Storage","On Android 10 or newer a PNG copy goes to Pictures/CellScope. Removing a Library record leaves that copy. Uninstalling the app removes its private records."}
  },{
   {"Signal alert","Settings › Hunt & tools sets a visual threshold in dBFS. Each frequency triggers once at or above the threshold and rearms 3 dB below it. Sound and vibration follow their existing controls."},
   {"Auto Stop","Choose a session length from 30 seconds to 30 minutes. The timer runs during Freeze and while browsing the scanner. Switching from Hunt to Live starts a new session. Auto Stop does not save a capture."},
   {"Pictures & exports","Review PNG files from Pictures/CellScope and accessible exports saved with this version. Tap each row to select it, check the filenames and confirm Delete. Library records stay available."},
   {"Find export","Choose an older CSV, JSON, TXT or PNG with Android’s file picker. Verify the file before confirming. Cloud providers may remove synced copies or deny deletion."},
   {"App log","Settings › App log shows the latest 100 actions on this phone, newest first. Each entry includes local date, time and UTC offset. The list updates automatically. Event 101 replaces the oldest entry. It tracks sessions, USB changes, applied settings and capture actions."},
   {"Record events","Switch off to stop recording new events. The choice takes effect immediately and survives restart and Reset settings. Existing entries stay until cleared or replaced. The log can contain tuned frequencies. It is separate from saved measurements."},
   {"Export and clear","Export log saves a text file where you choose. Clear log asks for confirmation and removes only local events. Your captures, settings, pictures and exported files stay."},
   {"Dual settings","Enable Dual to show its shortcut on Home and in Hunt. Set the scan speed independently from Hunt. You can also hide Gain controls, Capture, mini trend, AVG and peak, phone information or the session timer."},
   {"Library controls","Use Hunt & tools to hide Compare, Rename or Export CSV without deleting any records."},
   {"Software update","Open Software update in Settings or About. Manual checks GitHub only on request. Check only looks on launch once a day. Auto update also downloads over Wi-Fi or mobile data and opens Android’s installer while idle. Your choice saves immediately."},
   {"Installing safely","Stop reception first. CellScope checks SHA-256, package, version and signature. Allow this source in Android if prompted, return and confirm Update. Never uninstall to update. Captures and profiles stay on the phone."},
   {"Saving changes","Apply returns to Settings when opened there. Auto-save remembers RF tuning, gain, scale and layouts. Turn it off for temporary tuning. Bands and settings use their own Apply."},
   {"Battery","Phone shows charge, battery temperature and net current averaged over recent readings. + indicates charging and ≈ indicates an estimate. Current includes the screen, apps and attached USB hardware."},
   {"Battery saver","Waterfall disappears and stops processing rows until you switch Battery saver off. Its size and position are kept. RF only also hides Trend and Spectrum. Tap RF only to change this preference. Recording the trend for Capture continues. Pause vibration silences automatic pulses until you leave Battery saver. Tap Vib paused in Zoom to allow vibration again. Brightness stays unchanged. Night mode dims the app separately. Session timer shows elapsed reception time beside Library."},
   {"USB diagnostics","Tap the connection status for permission, data rate, errors and Hunt counts. LOW indicates reduced throughput. Auto reconnect waits for the app to be active. Android may ask for permission again."},
   {"Profiles","Save a named configuration or export the active setup as JSON. Loading a profile or importing a file replaces the current configuration after confirmation. Captures are separate."},
   {"Reset settings","Confirm only to remove local profiles, custom bands, layouts and settings. Saved captures and exported files stay intact."},
   {"Appearance","Select Vector, Orbit, Ember, Crimson or Ghost and tap Apply. The CellScope logo opens this guide and stays the same across themes."}
  }
 };
}
