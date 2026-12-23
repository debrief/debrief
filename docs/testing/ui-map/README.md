# Debrief NG UI map

How to reach each part of the interface, what it should do, and **what evidence shows that it did**. Use it to choose a check for a change without having to rediscover the application.

Mapped on the Linux build of `develop` commit 516e107 (22 December 2026), on a virtual screen, and updated for the fixes merged since, up to #5465. [XY plots](#xy-plots), the remaining importers, *Drag Component*, *Zoom In*, [Cross Section](#cross-section) and [chart backdrops](#chart-backdrops) were mapped on 23 December, and the fixes to the oddities found then are included, as is [reloading a REP file](#import) (#5482). Not yet compared with macOS or Windows, except where it says so.

| Section | What it covers |
|---|---|
| [Getting started](#getting-started) | First launch, creating a project, opening and saving a plot |
| [Import](#import), [Tracks](#tracks), [Time](#time) | Loading data, editing tracks, stepping through time |
| [XY plots](#xy-plots) | Graphs of range, bearing, course and other measures against time |
| [Repairing a track](#repairing-a-track) | Splitting, aligning and merging |
| [TMA](#tma) | Sensor cuts to target legs, residuals, infill |
| [Exports](#exports) | Every route out, and what each file holds |
| [Drawing and chart features](#drawing-and-chart-features) | Shapes, dynamic shapes, time displays |
| [Chart backdrops](#chart-backdrops) | Chart library, ETOPO and VPF, and the data each needs |
| [Sensors](#sensors) | Sensor and cut operations, the Bulk Sensor Manager |
| [Other views](#other-views) | Narrative Viewer, Cross Section, Multipath Analysis, Unit Centric View, images, audio and video |
| [Preferences](#preferences) | What each page sets |

Not mapped yet: recording to PowerPoint, and most of the ASSET plugins.

Faults found while mapping, and what was decided for each, are in the [oddities list](oddities.md).

## Choosing evidence

Prefer the first that fits:

1. **Text from Debrief**, compared before and after (table below).
2. **The saved plot.** A `.dpf` is XML: save, then `xmllint --format plot.dpf` and `diff`. Ignore two differences: `Created` always changes, and the name of a `TrackSegment` can.
3. **The Edit menu.** Its Undo entry names the last operation, such as *Undo Drag NELSON:176° 2091 m*. If it doesn't change, the operation didn't happen.
4. **The error log**, `<workspace>/.metadata/.log`. It shows failures, cancelled imports ("User cancelled loading") and most successful ones ("Successfully loaded"). A few loaders catch their own errors, so check the data too.
5. **A screenshot**, only for what is purely visual.

| Text source | How to get it | What it holds |
|---|---|---|
| Grid Editor | Select a track's *Positions* in *Outline*, then *Export data to clipboard* | Every position: time, label, depth, visible, location, course, speed |
| XY plot | Its toolbar: *Copies the graph as a text matrix to the clipboard* | Time and value for each track plotted |
| Track length | Right-click a track > *Calculate track length* > *Copy to clipboard* | One length, visible positions only |
| Time Controller | View menu > *Export calculated data to clipboard* | Tote values for each time step in the period |
| Flat file (SAM) | Time Controller's view menu > *Export to flat file (SAM Format)* | One row a second: ownship, sensor and target position, speed and heading, and the sensor bearing. The fullest text there is for TMA |
| Track Tote | Read from the view | Nine values at the current time |
| Hover on the map | Rest the pointer on a position | Track, time, course, speed, depth |

*Copy* in *Outline* puts nothing readable on the clipboard. It is Debrief's own format, for *Paste*.

REP text can go in as well: copy some REP lines, right-click a blank part of *Outline*, and choose *Paste REP from clipboard*. The entry appears only when the clipboard holds REP text. It can be undone, so it is the quickest way to set up a small test case.

## How to verify a change

Sample files are in the product's `sample_data` folder.

| Change to | Sample | Steps | Evidence |
|---|---|---|---|
| REP import | `boat1.rep` | Open it. Select *Positions*. Export from Grid Editor | 402 rows, each matching its line in the file |
| Import into an existing plot | `boat1.rep`, `boat2.rep` | Open one, drag the other from *Project Explorer* onto the map | Both tracks in *Outline* |
| Sensor import | `sen_tracks.rep`, `sen_ssk_sensor.dsf` | Drop the sensor file, step through the wizard, save as DPF | 15 `sensor_contact` elements under New_SSK |
| Sensor with an unknown track | `sen_tracks.rep`, `sen_missing_host_sensor.dsf` | Drop it. Pick a track in each *Sensor track not found* dialog | One dialog for each sensor. 47, 16, 16, 10 and 6 cuts in the DPF |
| Damaged files | `other_formats/BAD_boat2.rep`, `BAD_sample.dpf`, `150304_0854_bad.txt` | Drop each on a plot | A dialog that names the line, or says no importer knew the file |
| Narrative import | `narrative.rep`, `other_formats/FCS_narrative.docx` | Drop onto `boat1.rep` | 19 entries. 371 from Word with all types ticked |
| Tote calculations | `boat1.rep`, `boat2.rep` | NELSON primary, COLLINGWOOD secondary, go to a time | Tote against range and bearing worked out from the REP lines |
| XY plot values | `boat1.rep`, `boat2.rep` | Select both, *View XY plot* > *Bearing*, COLLINGWOOD primary, copy as text | At 05:30, 140.89. The NELSON column of the tote says 140.9. *Range* at 05:03 is 37,733 yds |
| XY plot follows the data | `boat1.rep` | Make a *Speed* graph, copy, resample to 5 minutes, copy, undo, copy | 402, 81 and 402 rows |
| XY plot follows the open plot | Two plots with the same track names | Make a *Range* graph from one, *Follow open plot*, switch, copy as text | The same text as a new graph made from the second plot |
| XY plot display settings | the same | Change it in *Properties* | A screenshot. Settings can't be saved, so there is no file to compare |
| Time stepping, period | the same | Step, or set a period and *Filter to period* | Tote time. Rows in the calculated-data export |
| Track properties | `boat1.rep` saved as DPF | Change it in *Properties*, save, diff | Only that attribute differs. Undo and save removes the difference |
| Resample | `boat1.rep` | Right-click > *Resample position data* > *At 5 Mins interval* | 81 rows in the Grid Editor. Undo gives the original 402 exactly |
| Split | `boat1.rep` | Right-click a position > *Split track before...* | *Positions (2 legs)*. Undo gives one |
| Dragging | `boat1.rep` | *View > Drag Whole Feature*, drag the track | Undo entry gives direction and distance. Grid Editor locations move |
| Generating a TMA leg | `S2R/nonsuch.rep`, `S2R/sensor.dsf` | [The TMA steps](#tma), as far as *Finish* | A new `Track:TMA_...` with one position for each cut selected, and both tracks on the tote |
| Bearing residuals | the same | Export calculated data to the clipboard, and take each bearing from the bearing in the `.dsf` | The differences match the dots in the *Error* plot |
| TMA drag modes | the same | Drag the end of the leg in each mode | Speed and course printed under the leg: *Rotate* keeps the speed, *Stretch* keeps the course, *Shear* changes both |
| Infill and merge | the same, with two legs | *Generate infill segment*, then *Merge track segments - into new track* | A third segment, dotted. 14 + 20 + 20 positions merge into 54 |
| Frequency residuals | `S2R/freq/MultiTonalFreqPlot.dpf` | *Window > Show View > Frequency Residuals* | Measured, predicted and base frequency, and an error plot |
| Exports | `sen_tracks.rep`, `sen_frig_sensor.dsf` | See [Exports](#exports) | Rows against the source file |
| Shapes | any plot | [Draw one](#drawing-and-chart-features), save, close, reopen, save again | The two files match. Right-click > *Export Shape* gives the same shape as a REP line |
| Any editable property | a plot holding that kind of item | Change it in *Properties*, save, close, reopen | The value in the reopened plot, not only in the file: a value can be written and never read back |
| Any undoable operation | any | Save, do it, undo, save, diff | No difference apart from `Created`. An enabled *Undo* doesn't prove that the data came back |
| Bulk Sensor Manager | `sample_lots_of_sensors.dpf` | Press a toolbar button, save, diff | Count `sensor` and `sensor_contact`: 13 and 13,310 at the start |
| Unit Centric View | `sample.dpf` | Go to 06:00 | COLLINGWOOD's 0600 point is 29 km to port and 18 km ahead of NELSON (the view is heading up) |
| Images and media | `sample.dpf`, `other_formats/TimedImages`, `AirborneSound.mp3` | [Open them](#other-views) and click an image or play | The Time Controller moves to the image's time |
| KML import | a file of `Placemark`s, each with a `TimeStamp` and a `MultiGeometry` | Drop it on a plot, save | One track for each id, with the file's positions, courses, speeds and times |
| BRT import | a file of `time, bearing` lines inside a track's period | Drop it, step through the wizard, save | Each bearing is the track's course plus the one in the file. For a towed array, the ambiguous bearing is the course minus it |
| Dragging a component | a plot with shapes | *View > Drag Component*, drag a corner or a circle's edge, save, undo, save, diff | Only that part differs, and nothing after the undo |
| A file that can't be loaded | a text file renamed `.kmz`, or a `.brt` with a header line | Drop it on a plot | A dialog that says why. No "Successfully loaded" in the log |
| Zoom In | any | Drag a box, then undo | *Undo Zoom in operation*. The map returns to where it was |
| Cross Section | tracks with depths, and a line | [Select the line](#cross-section), step the time | A screenshot, against distances worked out from the positions |
| Chart library | [a folio](#chart-backdrops) | *Chart Features > Chart Library*, then *Load Chart* | The chart's corners against the grid, and its layer after reopening |
| ETOPO | a file with known depths | *Chart Features > ETOPO*, show contours | Each contour on the longitude or latitude worked out from the file |
| VPF | [the sample](#chart-backdrops) | Reveal *Roads*, *Lakes* and *Spot Elevations*, set a colour | They fill 97.75 to 97.5W, 31 to 31.25N (40 spot heights), and are there after reopening |
| Measuring | any | *View > Measure range bearing*, drag | Range and bearing drawn by the line, only while the button is down |
| Cut, copy, paste | `boat1.rep` | See [the paste check](../gui-checks/paste-tracks.md) | *Copy of...* in *Outline* |

## Getting started

### First launch

Debrief opens on the *Welcome* page with the **Create Project** dialog over it. The dialog appears at start only while the workspace has no project.

1. Press *Browse* and choose a folder. The box can't be typed in, and *Finish* stays grey until a folder is chosen.
2. Leave *Add Debrief Samples* ticked to copy the sample files into `<folder>/sample_data`.
3. Press *Finish*. The project takes the folder's name.
4. Leave the *Welcome* page by its *Hide* icon (Linux) or the *Workbench* arrow (Mac). Its pages are *Overview*, *Tutorials*, *First Steps* and *What's New*. The status bar has icons to bring it back.

**Evidence:** the project in *Project Explorer*, and a `.project` file in the folder.

### Creating a project later

| Route | Notes |
|---|---|
| *File > New > Debrief Project* | The same dialog |
| Toolbar: *Create folders to contain your Debrief working files* | The same dialog |
| *File > Open Projects from File System...* | The folder path can be typed. Untick *Search for nested projects*, because `sample_data` has a project file of its own |

After *Cancel*, *Project Explorer* is empty and offers links to add a project.

**On a Mac, Claude can't use the folder chooser behind *Browse*.** Cancel the dialog and use the third route. The [GUI checks guide](../gui-checks/README.md#starting-debrief-without-help) has the full Mac steps.

**Choosing a folder that already has a project file** changes the dialog to *Import Project*, and unticks *Add Debrief Samples*, so the samples aren't copied in again.

### Workspace

The workspace holds settings, the window layout and the error log. It is `~/.DebriefNG` unless started with `-data <folder>`, or changed by *File > Switch Workspace*. Use a new one for each check. Debrief reopens the plots and layout it had when it closed.

### Opening and saving a plot

- **Open:** double-click a file in *Project Explorer*. *File > Open File...* opens one outside the project.
- **REP files** ask for *Select track mode* once for each new track. Tick *Automatically use this mode next time* to answer it once.
- **Fit the plot** with *View > Fit to window*. A REP file opens already fitted.
- **Save:** *File > Save* on a plot opened from REP shows a notice, then *Save As* in the REP file's own folder. Press *OK*. The editor is then the new `.dpf`, and later saves ask nothing.
- **New, empty plot:** *File > New > Debrief Plot* asks for a name, then offers Natural Earth, scale, coastline and grid. It closes the *Welcome* page, which would hide the plot.
- **Unsaved changes:** a saved plot opens unmarked, so an asterisk on its tab means that something has changed it.

## Import

Three routes: double-click in *Project Explorer* (new editor), drag onto the map (adds to that plot), or paste REP text. Dropping a REP or sensor file can't be undone.

| Files | What Debrief asks | Tried |
|---|---|---|
| `.rep` | *Select track mode* (DR or OTG, resample frequency) for a new track, unless *Automatically use this mode next time* was ticked. For a track already in the plot, only the sampling frequency | Yes |
| `.dsf` | Wizard: name, colour, default range, show once loaded (**off** by default, so nothing appears on the map), rainbow shades | Yes |
| `.dpf`, `.xml` | Nothing | Yes |
| `.gpx` | Nothing | 1.0 and 1.1 |
| `.log` (NMEA) | Frequency for ownship and AIS, split into legs | Yes |
| `.txt` | The contents choose the importer. Nisida and AIS ask nothing. Antares asks name, month and year. C-Log asks the track name. OTH-Gold asks about ellipses | Yes |
| `.csv` | Nothing. The contents choose between the UK exchange format and S2087 (a track named after the file, always blue) | Yes |
| `.docx`, `.doc`, `.pdf` | Which narrative types to import, and whether to trim to the tracks' period. Nothing is ticked at first | Yes. 368 entries from the PDF, 371 from `.doc` |
| `.csv.gz` (compressed C-Log) | Nothing. The name chooses what is read: `_OSD_` ownship, `_SystemTrack` other tracks, `SensorTrack` bearings. The part before the first `_` names the host track, which must already be there for bearings | All three samples in `other_formats/csv_gz` |
| `.shp`, `.tif` | Nothing. Each becomes a layer, and the plot stores only the file's full path | Yes |
| `.kml`, `.kmz` | Nothing | Yes. See below |
| `.brt` | Wizard: name, towed array or not, array offset, colour, default range, show once loaded. If the plot has several tracks it asks which, and suggests the only blue one if there is one | Yes |

**KML** comes in two forms. `Placemark`s holding a `MultiGeometry` and a `TimeStamp` become tracks named `<file>-<id>`. Any it can't read are listed in a dialog and the rest load. From a `.kmz`, the name is that of the `.kmz`, with the inner file's name added if it holds more than one. A `LineString`, as GPS loggers write, becomes one track named after the file, with positions a second apart from the time in the file's name, such as `w20090802164801.kml`. If the name has no such time, they start at the present moment and a message says so. Google's `gx:Track` isn't supported, and a message says so.

**BRT:** a range of 0 draws bearings of no fixed length. Cuts outside the track's period are left out, and a message says how many. A damaged line stops the import, and a message gives its number.

**NMEA radar** (`$RATTM` lines in a `.txt`) needs the radar's position first, in *Preferences > Debrief-specific settings*. If it's blank, nothing loads and a message says where to set it.

All three can be undone and redone from the Edit menu, as *Import <file>*, *Import BRT <sensor>* and *Import NMEA radar*. A saved plot after undo matches the one before exactly.

**Reloading a REP file** (#1793, PR #5482). Right-click anything that came from a `.rep`, `.dsf` or `.dtf` file in *Outline* or on the map: the menu ends with *Reload <file>* and a *Watch <file>* checkbox. Reload asks first (*Don't ask again* sets a preference), reads the file again with the answers given at load time, so no import questions, and reports what it removed. Names, colours, line styles and label settings the user changed are kept, and the undo history is cleared. A missing file says so and changes nothing. *Watch* reloads without asking about 2 seconds after the file stops changing; the status line says when. A file that starts with `;;DEBRIEF_SETTING: watch_file true` is watched from the moment it loads. Evidence: *Outline* item counts (`Sensor:S1 (5 cuts)`), the status line text, the Time Controller's slider range, a saved DPF. Neither the plot nor the watch survives closing it.

When Eclipse notices that a REP file the plot loaded has changed (for example after *F5* in *Project Explorer*), the plot reloads it in the same way, asking first unless it is watched. Other plots whose own file changes, such as a DPF, are still closed and reopened without saving.

## Tracks

**Outline** is the list of what is in the plot. Toolbar: follow selection, collapse, make primary (1), make secondary (2), add secondary (+2), hide, reveal. The view menu adds *Expand all*, *Create new layer* and sorting for sensors.

**Right-click a track:** make primary or secondary; every property as a submenu under the track's name; cut, copy, delete; convert to lightweight track; split on gaps or on distance; generate a TUA ellipse; add a sensor or sensor arc; trim to time period; resample; view XY plot; export to GPX; smooth jumps; track length; select all children.

**Right-click a position:** reset colour or label, split the track before or after it, cut, copy, delete.

**Properties:** a text value such as *Name* opens a small editor with its own *OK*. *Return* adds a line and doesn't finish the edit.

**No undo:** generating a TUA ellipse, grouping tracks.

**View** holds the mouse modes, one at a time: *Drag Track Segment*, *Drag Component*, *Drag Whole Feature*, *Measure*, *Pan*, *Zoom In* (Alt+1 to Alt+6). *Fit to window* and *Pan* are undoable, so an extra undo moves the map.

**Drag Component** moves one part of a feature: the end of a line or vector, a corner of a polyline, polygon or rectangle, the edge of a circle or ellipse, or a planning leg's handles. Dragging the middle of a rectangle moves all of it.

**Zoom In:** drag a box to fill the map with it. Dragging from bottom right to top left zooms **out** instead. A click does nothing.

## Time

**Time Controller:** start, back (large, small), play, record, forward (small, large), end; a slider; markers for the period. Toolbar: normal or snail display, filter to period, properties, *Time Bar*. The view menu has display mode, time format, slider step, bookmarks and the exports. The steps are 1 and 10 minutes until changed in its properties.

**Track Tote:** range, bearing, relative bearing, bearing rate, ATB, speed, course, depth, time. It needs a primary track, and relative values need a secondary.

**Bookmarks:** double-click one to return to its time. **Time Bar:** a bar for each track and its contents, with zoom, fit and collapse.

**To add a bookmark:** Time Controller's view menu > *Add DTG as bookmark*, or *Add DTG and viewport as bookmark*. It then shows in the *Bookmarks* view.

Not tried: record.

## XY plots

An XY plot (the manual says "time-variable plot") is a graph of one measure against time, for one or more items chosen in *Outline*. It opens as a view under the map. Checked on 23 December 2026 against `develop` 5cbf9d0. It records the behaviour, with the four display faults fixed in #5471, as a baseline for [#4516](https://github.com/debrief/debrief/issues/4516).

### Making one

1. Set the period in the *Time Controller*. The graph uses the period as it is now, and doesn't change when the period does.
2. In *Outline*, select one or more tracks (Ctrl+click for more). Labels and shapes count too: they have no times, so their absolute measures are two points, at the start and end of the period.
3. Right-click > *View XY plot*.
4. Choose the measure from the list and press *OK* (or Enter: *OK* is the default button, here and on the primary page).
5. For a relative measure, choose the primary track. For *Doppler*, two more pages ask for the transmitted frequency (f-nought) and the speed of sound.

If the graph has a primary track, its period is also cut to that track's own period.

| Measure | Units | Needs |
|---|---|---|
| Depth, Course, Speed | metres, degs, knots | One item or more |
| Absolute Course Rate, Delta Absolute Course Rate | degs/sec, degs/sec/sec | One or more. Averaged over *Window Size* |
| Average Speed Delta Rate (abs), Speed Delta Rate (abs) | knots/sec, knots/sec/sec | The same |
| Range, Bearing, Bearing rate | the preferred range units, degs, deg/min | Two or more, and a primary |
| Rel Brg, ATB | degs | The same |
| Doppler | Hz | The same. The primary transmits |

All 13 are always listed. With one track selected, a relative measure ends in "You must have more than one track selected for this operation".

**Which way round relative values are.** There is a line for each track except the primary. Its values are those **seen from the track that the line is named after**, not from the primary. With COLLINGWOOD as primary, the NELSON line of *COLLINGWOOD Bearing vs Time plot* is the bearing from NELSON to COLLINGWOOD. It matches the NELSON column of the *Track Tote*. To plot bearings from a track, choose the other one as primary. This is intended (confirmed 23 December 2026).

**Titles and tabs.** One track puts its name first (*NELSON Course vs Time plot*). A relative measure puts the primary first. Several tracks with an absolute measure give no name (*Course vs Time plot*).

**Sensors.** Select a track and another track's sensors for *View sensor range plot*. It draws a range line for each sensor in the same kind of view, but never follows changes to the data.

### Reading and moving round it

| To | Do | Notes |
|---|---|---|
| Zoom in | Drag down and to the right over the area | Or right-click > *Zoom In* > both, domain (time) or range (value) axis |
| Zoom out | Drag up or to the left, or *Scale the graph to show all data* | Both show everything. Right-click > *Zoom Out* goes one step |
| Read a value | Click near a line | The crosshair jumps to the nearest point. Its time and value are at the top left |
| Hide the crosshair | *Hide the crosshair from the graph* | Hides the text too |
| Turn it on its side | *Switch axes* (*Plot as waterfall* in the view menu) | Time runs upwards |
| See the points | *Show symbols* | |

**The time marker** is the thick grey line at the *Time Controller*'s time. It appears once the time has been moved, and works in both orientations.

**Grow times** (*Expand period covered in sync with scenario time*) ends the graph at the current time.

- It takes effect at once, and follows each time step.
- The marker is hidden, except when the time is centred.
- With *Display fixed duration* and *Centre Window* on, it shows that length of time around the current time. *Centre Window* does nothing by itself, because there is no length to centre.

**Listen for data changes** (tooltip *Auto-sync with calculated track data*) is on for a new graph. A resample, a new colour or a hidden position shows at once, and so does its undo. With it off the graph keeps its old data until it is turned on again. Hiding a whole track removes its line, and revealing it brings the line back. If nothing is left to draw, the graph is empty.

### Two plots open

A graph belongs to the plot that was active when it was made. Switching plots doesn't change it, and it closes with that plot. Making the *same* graph (same measure and names) from a second plot reuses the view, and ties it to the second plot.

**Follow open plot** (tooltip *Show the same tracks from whichever plot is open*) redraws the graph from each plot as it is activated, matching tracks by exact name.

- The plot's name is added to the title and tab. A title typed in *Properties* is kept, and the plot's name goes below it.
- A missing track is named below the title (*No NELSON in run_08.rep*). Without the primary, the graph is empty.
- The graph stays open when plots close.
- Turn it off, and the graph belongs to the plot it shows.

**Lock time period** (tooltip *Keep the time axis as it is now when the graph moves to another plot*) keeps the time axis, also through *Fit to window*.

Neither works for a sensor range plot.

### After a restart

Graphs reopen with their lines, formatting and toggles. One that wasn't following says *Saved copy of the graph from ...* below its title, is tied to no plot. *Follow open plot* updates it from the plot on screen. Each is kept in two files in the workspace, under `.metadata/.plugins/org.mwc.cmap.xyplot/plots`, which are deleted when the graph is closed. A graph whose files can't be read stays closed, and the log says why.

### Configuring it

*Change editable properties for this chart* shows them in *Properties*. They can't be undone.

| Property | Effect |
|---|---|
| Title text, X and Y axis title | Changes the graph, not the name on its tab. Press *OK* under the text box |
| Title, axis, tick and legend font | Separate fonts |
| Show legend | On by default with two lines or more |
| Show symbols, Symbol size | Small, medium or large. The first line has squares, the second circles |
| Label format | How times are written on the axis. Remembered for every later graph, also after a restart |
| Data line width | Applies to every line, and to the legend |
| Fixed duration, Display fixed duration, Centre Window | For [Grow times](#reading-and-moving-round-it) |
| Window Size | Course and speed rates only. Recalculates the graph |

**Colours** come from the data: each part of a line has the colour of its positions, and the legend has the colour of the first. Change them on the track. There is no colour property.

*Relative times* is listed only once a time zero has been set.

### What is kept

Nothing but *Label format*. A graph isn't saved in the plot file, and is **gone after a restart**, with its settings, even if it was open on exit. Graphs also close with their plot. Copy the data or export the picture first.

### Getting it out

| Command | Result |
|---|---|
| *Copies the graph as a text matrix to the clipboard* | A heading (`title, track`) for each line, then `12/Dec/1995 05:03:00, 160.14...` for each point |
| *Place a bitmap image of the graph on the clipboard* | PNG and other image types, at the size on screen |
| *Produce a WMF file of the graph* | `d3_<date>_<time>.wmf` in the WMF export folder (Preferences), or the temporary folder |
| Right-click > *Save as...* | A PNG file |

**Evidence:** use the text. It holds the full graph whatever the zoom. Course, bearing, relative bearing and ATB have a few more rows than the track has positions, because two points are added wherever the line wraps. The text doesn't show titles that were changed, the zoom, the marker, colours or symbols: take a screenshot for those.

## Repairing a track

`S2R/dodgy_track.rep` has a 9 minute gap, which the import reports, and three jumps near 0326 to 0337.

1. In *Outline*, right-click the position after a jump > *Split track before 0337*. The track now shows *Positions (2 legs)*.
2. *View > Drag Track Segment*. In *Bearing Residuals*, set *Mouse Drag Mode* to *Translate*.
3. Drag the later leg by its first position until it meets the earlier one. **Evidence:** *Undo Drag 030337.25:-42° 2802 m*.
4. Right-click *Positions (2 legs)* > *Merge all track segments*. All 156 positions are back in one segment.

To fill the gap from another source, as the tutorial does:

1. Drop `S2R/third_party_track.rep` on the plot (Over The Ground). *TP_Track* has 8 positions.
2. Split Frigate after 0143, and drag the new track into the gap with *Drag Whole Feature*.
3. Select both tracks > *Group tracks into Frigate*, then right-click *Positions (3 legs)* > *Merge all track segments*. **Evidence:** 164 positions.

*Undo* after the merge brings the legs back.

## TMA

Follows chapter 6 of the *Advanced Analysis with Debrief* tutorial (also supplied as *DebriefNG TMA Tutorial*). Its chapter 7, *Semi-Automatic TMA*, describes a feature that is no longer in Debrief.

### From cuts to a leg

1. Open `S2R/nonsuch.rep` (Dead Reckoning), drop `S2R/sensor.dsf` on it and press *Finish*. SENSOR_A arrives with 52 cuts, hidden. Select it and press *Reveal selected items*.
2. Right-click the sensor > *Select all Children*, then right-click a cut > *Keep starboard bearing*. The first cut keeps 300.8, not 59.3.
3. Select a steady run of cuts: 041522 to 044127 by shift-click. Right-click > *Generate TMA solution from selected cuts*.
4. Give the range (*Next* is grey while it is 0) and bearing, then course and speed, then a colour. *Finish* adds `Track:TMA_220415.22`, and puts both tracks on the tote.

The second leg uses 050326 to 052549, 220°, 6 kts.

### Grooming the cuts

Do this before generating a leg. Select the sensor with *Grid Editor* open: a row for each cut, but only while the sensor is visible.

- **Move one value:** click a column's heading, such as *Frequency*, for its graph. Drag a point on the graph.
- **Smooth a stretch of bearings:** click the *Bearing* heading, then the blank cell left of the last good row before the stretch, and Ctrl+click the first good row after it. Scroll the grid fully left first, or the click edits a value. Press *Interpolate Bearing*. **Evidence:** from 05:10:44 (294.3) to 05:21:30 (297.5), the eight rows between lie on a straight line in time. With more than two rows selected it fits a curve.
- **Undo** for grid edits works only from the Grid Editor, and is lost as soon as another item is shown in the grid.
- **Array offset:** the sensor's *Sensor offset* in *Properties*, negative for astern (-451 m in the tutorial). *Plot array centre* on the track marks the spot.
- **Thin the cuts:** right-click the sensor > *Visible Frequency* only hides them. *Resample data at* replaces them.

### Refining it

*View > Drag Track Segment* opens **Bearing Residuals**: measured and calculated bearings, the error, and target course and speed. *Mouse Drag Mode* sets what a drag does, and it must start on the leg's first or last position. A drag from the middle does nothing:

| Mode | Drag | Changes |
|---|---|---|
| Translate | either end | The whole leg moves |
| Rotate | an end | Course |
| Stretch | an end | Speed |
| Shear (default) | an end | Both |

The course and speed under the leg, the residuals and any infill all update. *Undo* reverses the drag.

### Joining legs

1. Select both tracks > *Group tracks into TMA_220415.22*. The other track goes, and so does the secondary on the tote. Set it again.
2. Select both segments > *Generate infill segment*. A dotted curve joins them, and refits when either leg is dragged.
3. *Merge track segments - into new track* keeps the original beside the merged copy. *In place* is offered only with several tracks or segments selected.

### Frequency

**Frequency Residuals** does the same for frequency. It predicts only for a **TMA** target. With an ordinary track as secondary, only the measured values are shown. *Calculate the base frequency* fits the visible cuts. *Acoustic Source* picks a transmitter for multistatics.

Neither residuals view exports text. Work the residuals out from the exports.

Not tried: slicing into legs, multistatics, *Resolve Bearing Ambiguity*, TMA from ownship positions, calculating the base frequency.

## Exports

*File > Export...* holds only Eclipse's own exports. Debrief's are elsewhere:

| Export | Where | What comes out | Watch for |
|---|---|---|---|
| Calculated data | Time Controller's view menu | Clipboard text: tote values for each step | |
| Flat file, SAM | the same | `<primary>_<ddHHmm>.txt`, a row a second. The final second of the period is included | Needs exactly one visible sensor on the primary and one secondary. Positions are in yards |
| Flat file, SAM twin sensor | the same | A row for each ownship position, with depths and Doppler | One or two visible sensors |
| Doppler shift | the same | `.csv` of measured and predicted frequency | `NaN` where the cuts have no frequency. No message on success |
| GPX | *File > Export GPX*, or right-click a track | `debrief_export.gpx`: 328 points for two tracks of 164 | Asks for a folder, not a name |
| UK exchange format | Right-click a track > *Export Track to CSV Text format* | `.csv`, a row for each position | First tick it in *Preferences > Maritime Analysis > CSV Export Wizard*, and give it a lists file such as `other_formats/ExportWizard.csv` |
| Bearings | Right-click the secondary > *Copy track to clipboard as offsets from...* | Debrief's own format, not text | Paste by right-clicking a track > *Create new track by adding clipboard bearings* |
| WMF | *File > Export WMF* | A vector picture of the plot | Goes to your home folder, as `d3_<date>_<time>.wmf`, unless *Preferences > Maritime Analysis > WMF Export directory* names another. No message on success |
| RTF | *File > Export image as WMF embedded in RTF* | The same picture on the clipboard, for Word | |
| GeoPDF | *File > Export to GeoPDF* | A PDF with map coordinates, a layer for each track and one for each time step | Warns above 100 steps. No message on success |
| Shapes | Right-click a shape or a whole layer > *Export Shape* | REP lines on the clipboard | Range rings and furthest-on circles have no REP form, so nothing is copied for them, and Debrief says so if that leaves nothing |
| Narrative to Word | *Narrative Viewer* toolbar | `<first entry's time>.docx` in the folder you choose | Holds the entries that the filter shows. Adds a number if the file exists, and says where the file is |

The flat file and Doppler exports overwrite a file of the same name without asking.

*File > Print...* is greyed out for a plot: use GeoPDF or WMF.

Not tried: recording to PowerPoint.

## Drawing and chart features

**Drawing** menu: ellipse, polygon, line, rectangle, wheel, circle, arc, label, furthest-on circles, range rings, vector, track segment, and *Dynamic Shapes*. Each new shape appears in the middle of the map with default sizes. Set the rest in *Properties*.

- Every command first asks which layer to use. Choose one, or *[Add new layer...]*. Turn off *Manually select target layer* to skip the question.
- **Track Segment** asks for a track, a name, a start time and a leg name.
- **Dynamic Shapes** open a wizard: *Timings*, then *Bounds*, then *Styling*. *Next* stays grey until there is a start or an end time. A *Sensor Arc* also needs a track. They show only when the plot's time is inside their period.

**Chart Features** menu: scale, grids, coastline and Natural Earth go to the *Chart Features* layer, and the two *Time Displays* to *Dynamic Features*. The rest are below.

## Chart backdrops

Three *Chart Features* need data that Debrief doesn't include. Set each folder in *Preferences > Maritime Analysis* first. With no data, each shows a message that names the page to set, and adds nothing.

| | Folder to set | What it must hold | Data for testing |
|---|---|---|---|
| Chart Library | *Chart backdrops* | One subfolder for each folio, holding `rasterExtents_ARCS_Export.shp` (the outlines, with the chart's file name as an attribute) and the GeoTIFFs | Made by script |
| ETOPO | *ETOPO* | `ETOPO2.raw`: 10800 by 5400 big-endian 16-bit heights in metres, by row from 90N 180W | Made by script. The real file is NOAA's ETOPO2, not tried here |
| VPF | *VPF* | A VMap or DCW library: the folder with `lat.` and `dht.` in it | VMap level 2 for part of Texas, 4 MB, in the [OGDI test suite](https://sourceforge.net/projects/ogdi/files/OGDI_Test_Suite/3.1/). Remove the stray last byte (a newline) of `texash/tileref/tileref.aft`, or Debrief draws none of it |

**Chart Library:** choose a folio, and a layer of red outlines appears, one for each chart. Right-click an outline > *Load Chart* to add that chart as its own layer and zoom to it. Both come back when the plot is reopened. If the chart's file is missing, a message names the file it looked for, and no layer is added.

**ETOPO:** depth shading, a key, and contours at the interval in *Properties*. It is opaque unless its transparency is set, so it can hide the chart outlines. Its settings, including *Line thickness*, *Bathy resolution*, *Contour grid interval* and *Optimise grid interval*, come back on reopening. Its preferences page shows 255 (solid) when no transparency is set.

**VPF:** adds *VPF* > library > coverage (*Hydrography*, *Transportation*...) > feature type (*Roads*, *Lakes and Reservoirs*...). All are hidden at first, so reveal each level. Types that aren't in the data draw nothing, and the log says so once. Then:

- Each type starts in a colour for its theme: blue for hydrography, brown for elevation and physiography, red for transportation, green for vegetation, magenta for boundaries, orange for population, industry and utilities, grey otherwise.
- Point features (wells, landmarks, spot heights) are drawn as dots in the feature's colour, as are lines, areas and text.

Colours and visibility come back on reopening. Adding any of the three can be undone.

## Sensors

**Right-click a sensor:** resample, cut, copy, delete, merge with others, and the array centre mode. **Right-click a cut:** keep the port or starboard bearing, restore both, delete. A cut with no host position at its time is left alone, with a message.

**Bulk Sensor Manager** (*Window > Show View*) plots the bearing of every cut on the primary track against time, with the bearing to each secondary as a thick line. It needs a primary track with sensors. Its toolbar:

| Button | What it does | Undo |
|---|---|---|
| Auto-split sensor segments | Breaks a sensor wherever there is a gap in time | Yes |
| Trim to track period | Removes sensors that lie wholly outside the track's period. It doesn't shorten one that overlaps | Yes |
| Remove sensor data unrelated to Secondary Tracks | Removes each sensor with no cut within 45 degrees of a secondary track | Yes |

## Other views

**Narrative Viewer:** new entry, search, highlight phrases, clip text, font size, export to Word. *Create new narrative entry* asks for track, time, type and text, one page each. Double-click an entry to go to its time.

### Cross Section

*Window > Show View > Other... > CMAP > Cross Section*. It shows the depth of each visible track against the distance along a line, at the current time.

1. Draw a line (*Drawing > Line*) or import one, and select it in *Outline*. Until then the view says *Waiting for line*.
2. Set a time. Each track is a point: kilometres from the start of the line, and height in metres, so depths are negative. A track beyond either end isn't shown.
3. For a trail, choose a period (up to 2 hours) in the view's list. *Fade* makes older points paler.

It follows the Time Controller, and the distance axis follows the line when it is moved or resized. It remembers the line chosen in each plot, so coming back to a plot shows it again, and a restart keeps both the period and the line (by its name). After a restart the plot has no time until the Time Controller is moved, so the view says *Waiting for time change*. Right-click gives *Save as...*, *Print...* and zoom. There is no text copy.

### The rest

**Multipath Analysis:** needs a primary and exactly one secondary. Drag a sound speed profile and an interval file (`.csv`) from *Project Explorer* onto its two labels. The slider sets the target's depth, and the wand finds the best one.

**Unit Centric View:** the secondaries as seen from the primary, heading up, with range rings, a grid and a snail mode. It draws as soon as it opens, and again when a primary track is assigned. Without one, the view says so.

**Image Viewer:** right-click a folder in *Project Explorer* > *Load in image viewer*. Files must be named by time, such as `19951212_093600.jpg`. Clicking an image moves the plot to its time, and stepping the plot picks the nearest image.

**Media Player:** drop a video or sound file on the plot. It takes the start time from the file's name, or asks for it.

**Chart overview:** the whole plot, with a box for the part on the map.

## Preferences

*Window > Preferences > Maritime Analysis*:

| Page | What it sets |
|---|---|
| Maritime Analysis | DR or OTG for new tracks, range units, relative bearing format, time format |
| Debrief-specific settings | Slant range in the tote, whether REP sensors open a wizard, reuse of the narrative trimming answer, default background, PowerPoint template, NMEA radar origin |
| Formatting | Location format, default font, sensor cut transparency |
| Resolve Bearing Ambiguity | The limits used to slice ownship and target legs |
| TMA operations | Speed of sound for Doppler, acceptable bearing and frequency errors, infill colours, the leg slicer |
| Narrative Viewer | Phrases to highlight, font |
| Standard array offsets | A file of named sensor offsets |
| CSV Export Wizard | Turns on the UK exchange export |
| Chart backdrops, Natural Earth, Coastline, ETOPO, VPF, WMF | Data and output folders, transparency |

## Traps

- **Only the active part responds.** Object drags do nothing unless the plot is the active editor.
- **Undo belongs to the active part.** In *Outline* or *Bearing Residuals*, the Edit menu can show it blank. Click the plot's tab first, then read it.
- **A dialog can hide behind the main window**, which then ignores every click. List the windows when nothing responds.
- **A hidden track saves as hidden.** The reopened plot looks empty.
- **The name under a track varies.** The same positions show as *Positions* or as their start time.
- **An XY plot's line is named after the track it is measured *from***, and its title after the primary. See [XY plots](#making-one).
- **Sensors arrive hidden** unless the wizard was told otherwise.
- **On Linux, the XY plot's clipboard commands need a full Java runtime** (`openjdk-25-jre`). With a headless one they do nothing, and only the log says so.
- **After swapping a plugin in a build, start with `-clean`**, or Debrief runs its cached copy of the old one.

- **A log entry of "Successfully loaded" doesn't prove that anything loaded.** A cancelled Word import leaves one.
- **Undo can report success and not restore the data exactly.** Compare saved files instead of trusting the menu.

## Coverage

| | Listed in the code | Used here |
|---|---|---|
| Views | 18 | 15. Not used: Path editor, Live Data, Data Feed |
| File loaders | 21 | All |
| Mouse modes | 6 | All |
| Chart Features and Drawing commands | 28 | All. The chart library and ETOPO with made-up data |
| Exports | 14 | 12 |
| Preference pages | 14 | All opened. 2 changed: CSV Export Wizard, WMF Export directory |

## Driving it by script

[`contribs/ui-driver`](../../../contribs/ui-driver) runs a build on a virtual screen (Linux). It reads the interface as text from inside Debrief and uses real mouse and key events. `ng` with no arguments lists the commands.

```bash
contribs/ui-driver/build.sh /path/to/DebriefNG
export NG_APP=/path/to/DebriefNG NG_WS=/tmp/ng-ws
contribs/ui-driver/ng start
contribs/ui-driver/ng view Outline
```

It needs Xvfb, openbox, xdotool, xclip and wmctrl. If a name appears twice, `ng click` can take the one behind a dialog, so give the kind too, such as `Item:` or `Button:`. Some message boxes are GTK's own and don't show in `ng tree`. `ng wins` lists them.
