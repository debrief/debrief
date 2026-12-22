# Debrief NG UI map: import, tracks and time

How to reach each part of the interface, what it should do, and **what evidence shows that it did**. Use it to choose a check for a change without having to rediscover the application.

Mapped on the Linux build of `develop` commit 516e107 (22 December 2026), on a virtual screen. Not yet compared with macOS or Windows. TMA, sensors in depth, drawing, chart backdrops and exports are not mapped yet.

## Choosing evidence

Prefer the first that fits:

1. **Text from Debrief**, compared before and after (table below).
2. **The saved plot.** A `.dpf` is XML: save, then `xmllint --format plot.dpf` and `diff`. Ignore two differences: `Created` always changes, and the name of a `TrackSegment` can.
3. **The Edit menu.** Its Undo entry names the last operation, such as *Undo Drag NELSON:176° 2091 m*. If it doesn't change, the operation didn't happen.
4. **The error log**, `<workspace>/.metadata/.log`. It shows failures. It doesn't prove success: loaders write "Successfully loaded" even after *Cancel*.
5. **A screenshot**, only for what is purely visual.

| Text source | How to get it | What it holds |
|---|---|---|
| Grid Editor | Select a track's *Positions* in *Outline*, then *Export data to clipboard* | Every position: time, label, depth, visible, location, course, speed |
| XY plot | Its toolbar: *Copies the graph as a text matrix to the clipboard* | Time and value for each track plotted |
| Track length | Right-click a track > *Calculate track length* > *Copy to clipboard* | One length, visible positions only |
| Time Controller | View menu > *Export calculated data to clipboard* | Tote values for each time step in the period |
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
| Time stepping, period | the same | Step, or set a period and *Filter to period* | Tote time. Rows in the calculated-data export |
| Track properties | `boat1.rep` saved as DPF | Change it in *Properties*, save, diff | Only that attribute differs. Undo and save removes the difference |
| Resample | `boat1.rep` | Right-click > *Resample position data* > *At 5 Mins interval* | 81 rows in the Grid Editor. Undo gives the original 402 exactly |
| Split | `boat1.rep` | Right-click a position > *Split track before...* | *Positions (2 legs)*. Undo gives one |
| Dragging | `boat1.rep` | Close *Grid Editor*. *View > Drag Whole Feature*, drag the track | Undo entry gives direction and distance. Grid Editor locations move |
| Measuring | any | *View > Measure range bearing*, drag | Range and bearing drawn by the line, only while the button is down |
| Cut, copy, paste | `boat1.rep` | See [the paste check](../gui-checks/paste-tracks.md) | *Copy of...* in *Outline* |

## Import

Three routes: double-click in *Project Explorer* (new editor), drag onto the map (adds to that plot), or paste REP text. Dropping a REP or sensor file can't be undone.

| Files | What Debrief asks | Tried |
|---|---|---|
| `.rep` | *Select track mode* (DR or OTG, resample frequency) for a new track, unless *Automatically use this mode next time* was ticked. For a track already in the plot, only the sampling frequency | Yes |
| `.dsf` | Wizard: name, colour, default range, show once loaded (**off** by default, so nothing appears on the map), rainbow shades | Yes |
| `.dpf`, `.xml` | Nothing | Yes |
| `.gpx` | Nothing | 1.0 and 1.1 |
| `.log` (NMEA) | Frequency for ownship and AIS, split into legs | Yes |
| `.txt` | The contents choose the importer. Nisida and AIS ask nothing. Antares asks name, month and year. C-Log asks the track name. OTH-Gold asks about ellipses | All but NMEA radar |
| `.csv` | Nothing | UK exchange format only |
| `.docx`, `.doc`, `.pdf` | Which narrative types to import, and whether to trim to the tracks' period. Nothing is ticked at first | Word loaded. The others as far as the dialog |
| `.kml`, `.kmz`, `.gz`, `.tif`, `.shp`, `.brt` | | No |

*File > New > Debrief Plot* asks for a name, then offers Natural Earth, scale, coastline and grid. On the scale and grid pages, choose a value in every list or untick *Include*. Otherwise *Next* and *Finish* stay grey.

*File > Save* on a plot opened from REP shows a notice, then *Save As* with no folder chosen. Afterwards the editor is the new DPF.

## Tracks

**Outline** is the list of what is in the plot. Toolbar: follow selection, collapse, make primary (1), make secondary (2), add secondary (+2), hide, reveal. The view menu adds *Expand all*, *Create new layer* and sorting for sensors.

**Right-click a track:** make primary or secondary; every property as a submenu under the track's name; cut, copy, delete; convert to lightweight track; split on gaps or on distance; generate a TUA ellipse; add a sensor or sensor arc; trim to time period; resample; view XY plot; export to GPX; smooth jumps; track length; select all children.

**Right-click a position:** reset colour or label, split the track before or after it, cut, copy, delete.

**Properties:** a text value such as *Name* opens a small editor with its own *OK*. *Return* adds a line and doesn't finish the edit.

**No undo:** trimming a track (it warns only afterwards), generating a TUA ellipse.

**View** holds the mouse modes, one at a time: *Drag TMA Segment*, *Drag Component*, *Drag Whole Feature*, *Measure*, *Pan*, *Zoom In* (Alt+1 to Alt+6). *Fit to window* and *Pan* are undoable, so an extra undo moves the map.

## Time

**Time Controller:** start, back (large, small), play, record, forward (small, large), end; a slider; markers for the period. Toolbar: normal or snail display, filter to period, properties, *Time Bar*. The view menu has display mode, time format, slider step, bookmarks and the exports. The steps are 1 and 10 minutes until changed in its properties.

**Track Tote:** range, bearing, relative bearing, bearing rate, ATB, speed, course, depth, time. It needs a primary track, and relative values need a secondary.

**Bookmarks:** double-click one to return to its time. **Time Bar:** a bar for each track and its contents, with zoom, fit and collapse.

Not tried: play, record, bookmarks that hold the viewport.

## Traps

- **Only the active part responds.** Object drags do nothing unless the plot is the active editor. With *Grid Editor* open, the plot can't stay active.
- **A dialog can hide behind the main window**, which then ignores every click. List the windows when nothing responds.
- **A hidden track saves as hidden.** The reopened plot looks empty.
- **The name under a track varies.** The same positions show as *Positions* or as their start time.
- **Sensors arrive hidden** unless the wizard was told otherwise.
- **Coastline needs the right starting folder.** Start Debrief from its own folder, or the coastline is empty.
- **After swapping a plugin in a build, start with `-clean`**, or Debrief runs its cached copy of the old one.

## Coverage

| | Listed in the code | Used here |
|---|---|---|
| Views | 18 | 6: Time Controller, Track Tote, Grid Editor, XY Plot, Time Bar, Narrative Viewer |
| File loaders | 21 | 13, two of them only as far as their dialog |
| Mouse modes | 6 | 3: whole feature, measure, pan |
| Chart Features and Drawing commands | 28 | Listed only |
| Preference pages | 14 | Listed only |

## Driving it by script

[`contribs/ui-driver`](../../../contribs/ui-driver) runs a build on a virtual screen (Linux). It reads the interface as text from inside Debrief and uses real mouse and key events. `ng` with no arguments lists the commands.

```bash
contribs/ui-driver/build.sh /path/to/DebriefNG
export NG_APP=/path/to/DebriefNG NG_WS=/tmp/ng-ws
contribs/ui-driver/ng start
contribs/ui-driver/ng view Outline
```

It needs Xvfb, openbox, xdotool, xclip and wmctrl. Some message boxes are GTK's own and don't show in `ng tree`. `ng wins` lists them.
