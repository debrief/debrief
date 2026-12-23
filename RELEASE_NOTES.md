# Debrief 3.3.0 (unreleased)

**Debrief now needs Java 25** (was Java 21), ready for Eclipse 2026-12.
The Windows installer and zip bundle Temurin 25.0.5.1, and the macOS
products bundle Eclipse JustJ 25.0.5. On Linux, install a Java 25 runtime, for example
[Temurin 25](https://adoptium.net/temurin/releases/?version=25). Debrief Lite
also needs Java 25, and says so if started on an older Java.

### New features

- GPX 1.1 files whose track points carry GPX 1.0's `course` and `speed`
  elements (as some aircraft and vessel systems write) now import those
  values, instead of leaving every fix at course 0, speed 0 (#5046)
- The Time Controller menu has "Add DTG and viewport as bookmark": going to
  that bookmark restores the plot area as well as the time (#5148)
- A REP file can hold settings for the plot it's loaded into, such as
  `;;DEBRIEF_SETTING: display_mode snail`: the display and highlight modes and
  their properties, the time format and steps, the import mode and interval,
  the Narrative Viewer's time format, and the range units. They change only
  that plot, and are saved in its DPF file, apart from the two import settings.
  Earlier versions treat the lines as comments. See *Plot settings* in the user
  guide, and `display_settings.rep` in the sample data (#5467)
- An XY plot can follow the open plot. Turn on *Follow open plot* on its
  toolbar, and it shows the same calculation, for the tracks with the same
  names, from whichever plot you switch to. It says which plot it shows, and
  which tracks that plot doesn't have. *Lock time period* keeps the same time
  axis for every plot. See *Comparing plots with one time-variable plot* in the
  user guide (#4516)
- A REP file can record readings for a track, such as its pitch, battery
  charge or radiated noise, with `;STATE:` lines:
  `;STATE: 951212 050000.000 NELSON pitch -2.5 degs roll 1.0 degs`. Any name
  and units can be used. The values appear in the tote, as XY plot measures
  at the times of the readings, and in the Outline view, and are saved in the
  plot. **A plot that holds state values can't be opened in earlier versions
  of Debrief**; other plots are unaffected. Debrief Lite loads and saves them
  but doesn't show them. See *State Values* in the user guide, and
  `state_values_demo.rep` in the sample data, a made-up engagement (#1415)
- A REP file can be reloaded into the plot it was loaded into, keeping how
  everything looks. Right-click anything from the file and choose
  *Reload run.rep*: tracks, sensors and annotations take the new data and keep
  their formatting, new items are added, and items no longer in the file are
  removed and listed. Changes made in Debrief to the file's data are replaced,
  after a warning, and the undo history is cleared. *Watch run.rep* reloads the
  file each time it changes and settles, without asking, and
  `;;DEBRIEF_SETTING: watch_file true` turns that on from the file. Reload is
  offered until the plot is closed; a saved plot doesn't remember its REP
  files. See *Reloading a REP file* in the user guide (#1793)

### Behaviour changes

- XY plots that are open when Debrief closes open again when it restarts, with
  their lines and formatting. They used to be closed. One that wasn't following
  the open plot is a saved copy, and says so (#4516)
- DIS (Distributed Interactive Simulation) support is retired. It was added
  for a brief trial. The DIS Listener view, its preferences page, "Run In
  Simulator" for `.inp` files, and the sample sender scripts are gone
- About 25,000 lines of unused code are gone from the legacy modules, among them
  the PC Argos and PMRF range data importers, which no menu opened
- Two-digit REP years are now read as 1970–2069 (was 1950–2049), since no
  Debrief data predates 1970. A file holding a two-digit year from 1950–1969
  now loads as 2050–2069. XML plot files write four-digit years for dates
  outside the window (#5248)
- GeoPDF export leaves out hidden positions, and its time range covers only
  the visible positions of visible tracks, so hidden tracks and narratives no
  longer add empty time steps (#4992, #4996)

### Bug fixes

- Undoing a drag of the edge of a circle or ellipse restores its size. It used
  to come back a different size, and just clicking on the edge with Drag
  Component could change it
- GPS tracker recordings in KML files are timed from the date and time in the
  file name, such as `w20090802164801.kml`, as the user guide says, and the
  track is named after the file. They used to be timed from the moment of
  import. If the name has no time in it, a message says so
- Tracks from a KMZ file are named after the KMZ, not the file inside it, which
  is nearly always `doc.kml`. A file that isn't really a KMZ gives a message
- Importing BRT data asks which track to use whenever there are several. It used
  to pick the only blue one without saying so. A message now says if any cuts
  fall outside the track's period, or which line can't be read
- VPF charts draw all the feature types you turn on. One that wasn't in the data
  used to stop others, such as roads, from being drawn
- The chart library, ETOPO and VPF commands, and the NMEA radar import, say so if
  their data or settings are missing, and where to set them. They used to do
  nothing
- ETOPO's *Line thickness*, *Bathy resolution*, *Contour grid interval* and
  *Optimise grid interval* are saved with the plot. They went back to their
  defaults on reopening
- The ETOPO preferences page shows the transparency it draws with (solid) when
  none is set, instead of 0
- VPF feature types start in a colour for their theme (blue for hydrography,
  brown for elevation, red for transportation and so on). They all started
  white, which can't be seen on the default background
- VPF point features, such as spot heights, wells and buildings, are drawn as
  dots. They were never drawn
- *Load Chart* for a chart whose file is missing says which file it looked for.
  It used to add an empty *(Not found)* layer and only write to the log
- KML, BRT and NMEA radar imports can be undone and redone from the Edit menu,
  like other imports
- BRT ambiguous bearings are given between 0 and 360 degrees. They could be
  negative, such as -109 for 251
- The Cross Section view's distance axis follows the line when it is moved or
  resized. The view remembers the line chosen in each plot, so it shows it
  again on returning to that plot and after a restart. You used to have to
  select another item and then the line again, and choose the line after every
  restart. The view is now in the user guide
- Reopening a plot that has a TMA leg whose host track doesn't cover the leg
  says that the leg was removed, and how to keep it. Only the log used to say so
- A `.csv.gz` file that can't be read is no longer logged as "Successfully
  loaded"
- Hiding a whole track removes its line from an XY plot, as hiding a position
  removes that point. When nothing is left to draw, the graph is emptied instead
  of keeping its old lines
- In the XY plot's measure and primary track dialogs, Enter now means *OK*. It
  used to cancel
- The user guide's XY plot section names the right menu entry (*View XY plot*)
  and lists the properties the graph actually has
- Making the same XY plot again from a second plot ties it to that plot. Its
  time marker, and closing it, used to stay with the first (#4516)
- *Debrief tutorial* on the Welcome page opens the *Introduction to Debrief*
  tutorial. The link used to do nothing
- The *Advanced Analysis* tutorial supplied with Debrief is up to date. It adds
  capturing a moving plot, and setting plot options from a REP file, and leaves
  out scripting, which has been removed from Debrief
- The Narrative Viewer's *DTG Format* menu applies the format you choose. Every
  item used to give `HHmm.ss`. This menu, and the Time Controller's, now tick
  the format in use (#5467)
- The scale of the *Symbol Highlight* is saved with the plot (#5467)
- REP text with comments near its start can be pasted. Debrief used to refuse it
  if one of the first six lines was a comment (#5467)
- A range XY plot keeps the units on its axis if the *Default range units*
  preference is changed while it is open (#5467)
- Pasting a copied track or layer works again. In the 3.3.0 development builds,
  the fix for #5254 stopped Paste from appearing (Debrief NG), and stopped
  Debrief Lite from pasting them
- Dropping a file on a plot while the Bulk Sensor Manager is open loads all of
  it. A track used to arrive without its positions, with no message
- REP and DSF import now says when TMA solutions, dynamic shapes or
  planning legs were dropped because their track isn't in the plot, with a
  count per track (#3562). TMA solutions for tracks with names of under six
  characters no longer fail as unreadable lines
- Exporting calculated data to the clipboard now gives each track's own
  depth, speed, course and colour. Rows for the secondary track used to hold
  the primary's. The primary is listed too, before the secondary. The four
  rate columns now hold rates, where they repeated the speed or course, and
  turning through north no longer gives a huge course rate, there or in the
  time-variable plot
- If a plot can't be saved, Debrief now says so and why, keeps the plot marked
  as unsaved, and leaves any earlier file as it was. The only sign used to be in
  the error log, and *Save As* left an empty file. Two causes are fixed: a
  relative *Time Display* on a plot with no time, and lengthening a TMA leg
  whose track is hidden
- REP import warns about unusual gaps in a track's positions (more than
  five times its usual interval, and at least 2 minutes), listing when they
  start and end, so a missing period is noticed before DR analysis (#1362)
- Undo now puts the data back after *Resample data at* (it left the resampled
  data), after deleting a track's *Sensors*, *Solutions* or *Dynamic Shapes*
  folder (it came back empty), after *Keep port/starboard bearing* (it could
  swap the two bearings), and after changing *Label*, *Symbol* or *Arrow
  frequency* (it cleared any set one by one). Undoing a change made to several
  items at once gives each its own value back, not the first one's
- These can now be undone: *Calc Course & Speed*, *Delete positions not
  currently visible*, *Hide* and *Reveal All Children*, *Convert leg into
  standalone track*, auto-splitting a track's sensors, and a TMA leg's *Keep
  Port/Starboard bearings*, *Restore ambiguous bearings*, *Calculate ambiguous bearing* and *Change sensor
  cut color*
- *Trim track to Time Period* and *Merge all track segments* can now be undone
- Keeping the port or starboard bearings no longer stops at a cut whose track
  has no position at that time. Debrief does the rest, and says that some were
  left alone
- *Export Shape* says so when an item has no REP format (range rings and
  furthest-on circles, for example). It used to do nothing
- Undoing a drag of a TMA leg puts it back exactly. After a *Shear* or a drag of
  the middle in *Stretch* mode, its course, speed or position was left slightly
  different
- In time-variable (XY) plots:
  - the graph no longer goes blank with *Grow times* and *Centre Window* on but
    *Display fixed duration* off
  - *Grow times* ends the graph at the current time, not one time step before
    it, and takes effect as soon as it is pressed
  - the time and value shown for the crosshair are those of the point just
    clicked, not the one before
  - *Data line width* works, for every line
- An AIS ship that gives its name after its first positions now has one track.
  The early positions were left in a second track, named after its MMSI
- *Filter to period* is remembered for each open plot. Turning it off was
  forgotten on switching to another plot and back
- A copied position keeps its label, so *Paste* says which position it will
  paste
- Slicing target legs over the whole period no longer depends on where the
  bearings lie on the compass. The curve fit could stop early, so the same
  data gave different legs when rotated, and crossing north could end a leg
  in the wrong place. Legs after a gap of over 10 minutes in the bearings
  now get the right times (#2820)
- These settings are still there after a plot is saved and reopened:
  - dynamic shapes: hidden, end time, and the label's colour, position, font
    and visibility
  - arcs' *Filled* and *Semi transparent*, and fonts that are both bold and italic
  - hidden narrative entries, a hidden *Dynamic Shapes* folder, and TMA
    solutions' *Vector visible*
  - the names of a track's legs, the depth of planning legs, and the symbol size
    of a single position on one
  - a position's symbol size, a track's snail symbol size, and the line thickness
    of the *Sensors*, *Solutions* and *Dynamic Shapes* folders
  - the label, symbol and arrow frequency of planning tracks, a layer's
    *Buffered*, and a text label's end time when it has no start time
- A REP file whose fixes run newest first now loads all of them. Only the
  first fix used to load, because the import's resampling treated every
  earlier time as too close to the last one (#5095)
- Multipath analysis uses the right sound speed when both depths are in the
  same layer of the sound velocity profile. It averaged to the bottom of that
  layer, which changed the time delays by 4 to 14% in our checks
- A saved plot no longer opens marked as changed, so closing it doesn't ask
  you to save it
- A REP file opens with a margin round its tracks, and *Save As* starts in the
  file's own folder
- Charts missing from a plot are listed in one message, not one each, and
  saving the plot no longer adds "(Not found)" to their names
- *Unit Centric View* shows the tracks as soon as it opens, and when you assign
  a primary. It no longer opens a message box for each plot without one
- *Frequency Residuals* still shows the measured values when the secondary
  isn't a TMA track. Only the prediction needs one
- The map catches up after several quick changes. The last one could stay off
  the screen until the next redraw
- Creating a plot closes the Welcome page that hid it. Choosing an existing
  project unticks *Add Debrief Samples*, so they aren't copied in again
- Dragging tracks and other items on the map works while Grid Editor is
  open. It used to do nothing, as Grid Editor moved the focus to Outline
- A plot whose narrative holds text pasted from Word or other tools (line
  tabs, control characters, a stray `&`) now saves and reopens. Saving drops
  the characters XML forbids (a vertical tab or form feed becomes a line
  break), and opening an older plot that has them, or one re-saved in
  Windows-1252, repairs them and says how many were fixed (#5112, #5012, #442)
- TMA: dragging a leg with fan-stretch near due north or south no longer
  moves it the wrong way. Resolve Ambiguity now treats each sensor
  separately, so a second visible sensor can't affect the result, and
  undoing it restores the original bearings. The first leg generated for a
  target now starts 2nm from ownship on 135, as intended, rather than on 019
- Wording: the *View* menu says *Drag Track Segment*, as the toolbar and the
  help do. Furthest-on circles are no longer listed as range rings, undoing a
  new shape no longer calls it a grid, and several spelling mistakes are gone
- With two plots open, each keeps its own time period. Switching between them
  gave the plot you left the other's period, so *Move to end* could stop at the
  wrong time or jump years away, and *Filter plot to time period* could hide
  all of its data
- The built-in coastline is drawn whichever folder Debrief is started from.
  It used to be empty unless that was Debrief's own folder
- Exporting to a SAM flat file now writes the sensor type shown in the wizard.
  Until a type was clicked, the file had a blank type and an aft depth of 0
- Dropping or opening a file that Debrief has no importer for now says so,
  instead of silently loading nothing. For WECDIS `.L24` and `.L90` binary
  recordings it explains that Debrief reads WECDIS's text `.log` format
  instead (#5225). A REP or DSF file that Notepad saved as `.rep.txt` gets
  a prompt to rename it (#2863)
- Reopening a plot saved with a narrowed time period keeps that period,
  instead of expanding it to all the data a moment later. Dropping more data
  onto a plot also keeps the period the analyst chose (#5133)
- Bulk Sensor Manager's *Remove sensor data unrelated to Secondary Tracks* no
  longer removes sensors that do point at a secondary track to the west. It
  took 340 and -20 degrees to be 360 apart
- Exporting to SAM 1.00 writes the serial name (the file always said
  `MISSION_NAME`) and includes the last second of the period. The SAM wizard
  no longer asks for a speed of sound when one is given
- Doppler export needs a folder before *Finish* can be pressed. It and the SAM
  export now say so if the file can't be written
- Cancelling a C-Log import no longer adds an empty track called `<Pending>`
- An AIS ship that hasn't set its name is listed by its MMSI, not as a blank
- The error log no longer says "Successfully loaded" after an import that
  failed or was cancelled
- The questions Debrief asks during an import (OTH-Gold, sensor data, C-Log, BRT
  and Word narratives) stay in front of the main window. On Linux, the OTH-Gold
  and sensor ones could go behind it, and Debrief then seemed frozen
- Importing OTH-Gold no longer locks up Debrief if its question about
  ellipses isn't answered within about a second (seen on Linux)
- Narrative Viewer's Word export now holds just the entries that pass the
  filters, as listed. It used to export all visible entries. It doesn't replace
  an earlier export with the same name, and says where the file is, or why it
  couldn't be written
- ASSET Monte Carlo `LocationOffset` variances now read decimal offset
  distances, such as those Debrief writes itself ("2.5000000"). They used to
  fail with a number-format error unless the value was a whole number
- If a save fails part-way, such as on a full disk, the earlier version of the
  plot is put back. It used to be left cut short and impossible to open
- The Grid Editor's table, chart and export follow changes made outside it,
  such as dragging a track or undoing the drag. They used to keep showing the
  old positions
- Redoing *Keep port bearing*, *Keep starboard bearing* and similar menu
  actions marks the plot as changed, so the redo gets saved
- Export WMF saves to your home folder if no folder is set in Preferences. It
  used to write to the root of the disk, or fail. The files are now named by
  date and time, such as `d3_20261222_140312.wmf`, so an export can't
  overwrite an earlier one, as names of minutes and seconds could
- The New Debrief Plot wizard shows the default choices in the lists on its
  scale and grid pages. They used to be blank, which left Next and Finish
  greyed out with no explanation
- The Media Player's clock no longer jumps back to the start at the end of
  some sound-only files (seen with WMA): the last chunk of sound, which
  FFmpeg gives no timestamp, now carries on from the one before (#3400)
- Importing and exporting no longer depends on the machine's regional
  settings. On a PC set to a non-English language, dates with month names
  (OTH-Gold, C-Log CSV, Word narratives such as "220000Z JUL 09") failed to
  parse, and STRAND flat files and planning legs were written with comma
  decimals. Outside GMT, Word narrative imports could put a time-only entry on
  the wrong day (west of GMT) or the wrong hour (India and other half-hour
  zones) (#3133)

# Debrief 3.2.0

**Debrief now needs Java 21.** This release moves Debrief to a current Eclipse
and Java toolchain, brings back Debrief Lite as a download, and retires the
Scripting perspective. See **Before you upgrade** below.

### Before you upgrade

- **Java 21 is required** (was Java 11). Windows users get it bundled: the
  installer and zip now include Temurin 21.0.13. On **macOS and Linux**,
  install a Java 21 runtime, for example
  [Temurin 21](https://adoptium.net/temurin/releases/?version=21), and make
  sure it is the `java` on your PATH (#5268)
- **The Scripting perspective has been removed.** It ran on EASE, which is no
  longer maintained and does not support current Eclipse and Java releases.
  The JavaScript samples have gone from `sample_data` too (#5271)
- **Updating an existing install** through Help > Check for Updates has not
  been tested across the Java 11 to 21 change. A fresh install is the safe
  route.

### Features

- **Debrief Lite is back** as a release download, `debrief-lite-<version>.zip`.
  Unzip it and run `java -jar debrief_lite.jar` (Java 21) (#5269)
- Debrief is now built on **Eclipse 2026-09** (platform 4.41), up from
  2021-12 (#5268)
- In Debrief Lite the **mouse wheel steps time** on the map, and
  **Ctrl + wheel zooms** in and out around the cursor (#5280)
- Debrief Lite started on an older Java now says that it needs Java 21,
  rather than failing with a class-version error (#5279)

### Fixes

- Debrief Lite's Graph panel: the Show Symbols and crosshair toggles now
  work (#5283)
- Debrief Lite on zoomed (HiDPI) screens: the ribbon icons stay full size, and
  the splash screen is scaled up (#5284, #5281)
- Debrief Lite's time slider has a darker track and a thumb that is easy to
  see (#5282)
- Debrief Lite asks to save before discarding a plot that holds only shapes or
  labels; until now it asked only when there were tracks or narratives (#5273)
- Debrief Lite no longer marks a plot as saved, or fails with an error, when
  saving it fails (#5272)
- On Windows, Debrief no longer offers at first start to exclude itself from
  Microsoft Defender scanning; the prompt came with the newer Eclipse
  platform (#5277)
- The DebriefLegacy jar now identifies itself as "Debrief Legacy" in its
  manifest, not "Debrief Lite" (#5259)
- DIS multicast in the vendored NPS networking code now joins groups through
  the standard Java API; the old reflective workaround fails on Java 17 and
  later (#5268)

### Infrastructure

- CI builds with the Maven wrapper, pinned to Maven 3.9.11; the runner's
  Maven 3.10.1 fails to resolve parts of the build
- Build toolchain upgraded: Tycho 2.7.0 to 5.0.4, JDK 11 to 21, and the build
  now works on Maven 3.10 as well as 3.9 (#5260, #5259, #5264, #5265, #5266,
  #5267)
- Plugins' bundled library jars moved to each bundle's root, which Maven 3.10
  requires (#5266)
- The product is smaller: 56 plugins fewer, and the Linux zip drops from
  470 MB to 416 MB, with EASE and the bundles only it needed gone (#5271)
- Debrief Lite has 19 headless tests in the main build, covering file round
  trips, time stepping and the tote, plot state, and shape insertion, and its
  17 Swing UI tests run in their own CI job (#5269, #5272, #5273)
- The target platform's `eclipse-latest.tpd` source matches the 2026-09
  target (#5274)
