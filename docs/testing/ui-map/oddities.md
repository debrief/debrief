# Odd behaviour found while mapping the interface

Faults and surprises found while mapping Debrief NG for the [UI map](README.md). Each waits here for the maintainer to decide: fix, log as an issue, or leave alone. Don't fix one without that decision. When a PR fixes an item, say so here in the same PR. See [updating-system-docs.md](../../updating-system-docs.md).

All were seen on the Linux build of 22 December 2026 (commit 516e107). "Certain" means it was reproduced with and without the cause, or confirmed it in the code.

## Where things stand (23 December 2026, 15:30)

86 items were found. 80 are fixed and merged, 2 are logged as issues and on hold, and 6 are left as they are. Every PR named in this file is merged.

### Fixed and merged

| Items | PR |
|---|---|
| 1 | [5442](https://github.com/debrief/debrief/pull/5442) |
| 2, 3 | [5441](https://github.com/debrief/debrief/pull/5441) |
| 4 | [5443](https://github.com/debrief/debrief/pull/5443) |
| 5 | [5444](https://github.com/debrief/debrief/pull/5444) |
| 6 | [5445](https://github.com/debrief/debrief/pull/5445) |
| 7, 11, 16, 24, 25, 27, 30 | [5459](https://github.com/debrief/debrief/pull/5459) import and export |
| 8, 10, 12, 13, 14, 21, 26, 44, 46, 47 | [5460](https://github.com/debrief/debrief/pull/5460) windows and plots |
| 9, 15, 22, 41, 42 | [5458](https://github.com/debrief/debrief/pull/5458) editing and undo |
| 18, 29, 48 | [5461](https://github.com/debrief/debrief/pull/5461) wording |
| 19, 20, 28 | the PRs titled *SAM flat file export writes the sensor type that is shown* and *Export WMF: use the home folder by default, and never overwrite* |
| 31 to 37 | [5450](https://github.com/debrief/debrief/pull/5450) to [5455](https://github.com/debrief/debrief/pull/5455) (33 and 36 together in 5452) |
| 38, 39, 40 | [5456](https://github.com/debrief/debrief/pull/5456) |
| 49 | [5457](https://github.com/debrief/debrief/pull/5457) |
| 51 to 54 | [5465](https://github.com/debrief/debrief/pull/5465) |
| 55 | [5469](https://github.com/debrief/debrief/pull/5469) |
| 58, 60, 61, 62 | [5471](https://github.com/debrief/debrief/pull/5471) |
| 59, 63 | [5476](https://github.com/debrief/debrief/pull/5476) (#4516) |
| 68 to 77 | [5475](https://github.com/debrief/debrief/pull/5475) |
| 56, 57, 65, 66, 67, 78 to 86 | [5479](https://github.com/debrief/debrief/pull/5479) |

[5462](https://github.com/debrief/debrief/pull/5462) also fixed three faults found while checking the fixes in the running app (failed saves, Grid Editor refresh, redo not saved). Pasting tracks and layers was fixed in [5440](https://github.com/debrief/debrief/pull/5440).

### Not fixed

| # | Why |
|---|---|
| 23 | SAM units. Logged as [5463](https://github.com/debrief/debrief/issues/5463), on hold until a SAM user confirms the units. |
| 45 | C-Log tracks. Logged as [5464](https://github.com/debrief/debrief/issues/5464), on hold until users say what they expect. |
| 17 | Not a fault: the two sample files really hold 18 and 15 entries. |
| 43 | Left alone: Linux only. |
| 50 | Left alone: inside Eclipse's own Properties view, with no effect seen. |
| 64 | Intended, confirmed by the maintainer. |

### Still to do

- **Mac GUI checks.** [5440](https://github.com/debrief/debrief/pull/5440) and [5479](https://github.com/debrief/debrief/pull/5479) still have the `needs-gui-check` label. Their scripts in [gui-checks](../gui-checks/README.md) are to be run on the macOS build of `develop`. No release can be cut until they pass.
- **Mac pass of the map.** The map was made on Linux. A short pass on a Mac is planned.
- **Not yet mapped:** *Record to PowerPoint*, left out because few use it.

## Items 50 to 67 (23 December 2026)

58 to 67 were found while mapping XY plots (develop 5cbf9d0).

| # | What happens | How sure |
|---|---|---|
| 50 | Selecting one item after several logs an `ArrayIndexOutOfBounds` from Eclipse's own Properties view. No effect seen. | Seen in the log |
| 51 | An AIS ship whose name arrives after its positions gets two tracks, one under its MMSI and one under its name. | Seen in the code |
| 52 | Turning off *Filter to period* is forgotten when switching between two plots. The same in 3.2.0. | Reported while checking the recent fixes |
| 53 | Undoing a TMA end or centre drag doesn't restore the leg exactly (speed 3.000 became 3.085, start bearing 0.70 became 1.13). | Reported in the same check |
| 54 | The symbol size of a single position on a planning leg is lost on reopening. | Test |
| 55 | The OTH-Gold question and the sensor import wizard can hide behind the main window on Linux: they use `getActiveShell()`, which can be null. `CLog_Loader` makes the same call. | Reported while checking PRs 5458 to 5461 |
| 56 | A `.csv.gz` file that isn't gzip shows the right message, but the log still says "Successfully loaded" (`Import_CSV_GZ.doZipImport` reports the failure without throwing). | Reported in the same check |
| 57 | Reopening a plot deletes a TMA leg whose host track has no positions at the leg's times. Only the log says so ("Deleting leg ..., host data not available"). | Reported in the same check |
| 58 | XY plot: *Centre Window* without *Display fixed duration* blanks the graph at the next step of *Grow times*. Turning either off doesn't bring it back; it must be closed and made again. | Certain. `NullPointerException` in `StepperXYPlot.draw` |
| 59 | XY plots never come back after a restart. The view has code to save and restore its data and settings, but `org.mwc.cmap.xyplot/plugin.xml` has marked it `restorable="false"` since 2014, so that code never runs. The spec for #4516 assumes that it does. | Certain, tried twice with saved plots |
| 60 | XY plot: *Data line width* has no effect. Lines stay 3 pixels. | Certain, measured in screenshots |
| 61 | XY plot: the time and value shown by the crosshair are those of the previous click until the graph is redrawn. | Certain |
| 62 | XY plot: *Grow times* ends one step behind the Time Controller (06:20 at 06:30). | Certain |
| 63 | Making the same XY plot from a second plot shows the second plot's data, but the time marker, and closing, still follow the first. The spec for #4516 covers the cause. | Certain |
| 64 | Relative *Bearing*, *Rel Brg* and *ATB* graphs are titled with the primary's name but give values as seen from the other track. They agree with the tote's column for that other track. | Intended: confirmed by the maintainer, 23 December |
| 65 | The manual describes *RelativeTimes* and *DateTickUnits* for XY plots, and calls the menu entry *Show XY Plot*. None of the three is in the app. | Certain |
| 66 | Hiding a whole track leaves its line on the XY plot, though hiding one position removes that point. May be intended. | Certain |
| 67 | *View time-variable plot* and *Select primary* have *Cancel* as the default button, so Enter cancels. | Certain |

## Found by the GUI checks of 5440 and 5479 (23 December 2026, develop 3a51034)

The check of 5479 found that a KML or BRT import made while *Cross Section* is open can't be undone: the view redraws on the importer's own thread, which fails, and the import never reaches the undo history. That is fixed in the PR that records the check. These two were seen as well, and wait for a decision:

| # | What happens | How sure |
|---|---|---|
| 87 | *Cross Section* says *Waiting for time change* after a restart, until the time slider moves, with an elevation axis running from 2147483646 to 2147483647. | Certain |
| 88 | After *Undo* of a BRT import, the track's *Sensors (1 items)* folder stays in *Outline*, though it is now empty and the saved plot has no sensor. | Seen once |

## Fourth pass: importers, mouse modes, Cross Section and chart backdrops (23 December 2026, develop 3a7e39c)

All are fixed: see the table at the top. 80 (VPF points) is fixed by reading the point tables directly, since the old OpenMap jar can't.

### Wrong or lost data

| # | What happens | How sure |
|---|---|---|
| 68 | *Drag Component* on the edge of a circle or ellipse: *Undo* doesn't bring the size back (a 2000 yd radius came back as about 2860 yds). Pressing and releasing on the edge without moving also changes the size. Undo sets the radius from where the edge was grabbed, not from the old radius. | Certain, from saved files |
| 69 | A KML `LineString` (GPS logger) gets times from now, a second apart. The start time in the file name is ignored, though the manual says to put it there. `ImportKML.readLineString` parses the full path instead of the name. | Certain |
| 70 | VPF: if one revealed feature type isn't in the data, it stops others in its coverage from drawing. Revealing four absent types (sheds among them) removed all the roads and railways. The only sign is "Error painting VPF for first time" in the log. | Certain, in the app and in a test program |
| 71 | BRT: with exactly one blue track among several, the cuts go to that one without asking or saying so. | Certain |
| 72 | KMZ tracks are named after the file inside (usually `doc`), so two KMZ files with the same ids would merge into one set of tracks. | Naming certain. The merge is from the code |

### Fails without a message

| # | What happens | How sure |
|---|---|---|
| 73 | *Chart Library* with no folder set, or no folio in it, does nothing: no message, no log entry. The code has a message for this but can't reach it. | Certain |
| 74 | VPF with no data adds an empty *VPF (0 items)* layer. ETOPO with no data shows nothing. | Certain |
| 75 | A `.kmz` that isn't a zip file loads nothing, and the log says "Successfully loaded". | Certain |
| 76 | BRT: cuts outside the track's period are dropped, leaving an empty sensor. A damaged file is reported only in the log. | Certain |
| 77 | NMEA radar with no origin set in *Preferences* loads nothing. Only the log says why. | Certain |

### Smaller

| # | What happens | How sure |
|---|---|---|
| 78 | ETOPO's *Line thickness* and *Bathy resolution* are lost on reopening. *Contour grid interval* and *Optimise grid interval* aren't saved either. | First two certain, last two from the code |
| 79 | Every VPF feature starts white, which can't be seen on the default white background, and white lakes blank out the tracks under them. | Certain |
| 80 | VPF point features (wells, landmarks, spot heights) are never drawn. The old OpenMap library in Debrief has no way to pass them on. | Certain |
| 81 | *Cross Section*: after the line is made longer, the distance axis keeps its old length until the line is selected again. The line is forgotten on switching plots and on restart. | Certain |
| 82 | *Cross Section* isn't in the user manual. | Certain (searched `ng_help.xml`) |
| 83 | *Load Chart* for a missing file adds a useless "(Not found)" layer, with only a log entry. | Certain |
| 84 | The ETOPO preference page shows transparency 0 when nothing is set, though the chart draws solid. | Certain |
| 85 | KML, BRT and NMEA radar imports can't be undone. BRT is written as if it could be. | Certain |
| 86 | BRT ambiguous bearings can be stored as negative numbers (-109 instead of 251). | Certain |

## Third pass: exploring more widely (22 December 2026, evening)

See the table at the top for what became of each. "Screen" means it was seen to happen in the running build. "Test" means a script changed the property, saved and reopened with Debrief's own code. The worst come first.

### Wrong or lost data

| # | What happens | How sure | Where |
|---|---|---|---|
| 31 | **A failed save shows nothing.** *Save* writes only to the error log. *Save As* leaves an empty file, even over an existing plot, and marks the plot as saved. Two ways to trigger it: *Time Display (Relative)* on a plot with no time, and changing the start time of a TMA leg whose track was hidden when the plot was opened. | Screen | `PlotEditor.doSaveTo`, `doSaveAs`; `TimeDisplayPainterHandler` |
| 32 | **Two plots open: one takes the other's time period.** With *Filter to period* on, switching tabs gives each plot the other's period. *Move to end* on `sample.dpf` (05:00 to 11:45) stopped at 05:26, the other plot's end. With a plot from 2019 open, it jumped to 2019, and that was saved. Turning the filter off and on hid everything after 05:26. | Screen | `TimeController`: the sliders are updated before `_controllablePeriod` is switched |
| 33 | **Undo doesn't bring the data back**, though it says it has: *Resample data at* (228 positions became 137, or 121 cuts became 49), *Delete Sensors* (all 121 cuts lost), *Delete Solutions*, *Keep port bearing* (swaps the two bearings), and *Label* or *Arrow frequency* (clears those set by hand). | Screen | `TrackWrapper.removeElement` empties the folder it removes |
| 34 | **Bulk Sensor Manager > Remove sensor data unrelated to Secondary Tracks removes related sensors.** It doesn't allow for 360 degrees. In `sample_lots_of_sensors.dpf` it removed *sensor 3:98*, whose cuts point 9 degrees from the track (334 against 343). It can be undone. | Screen, and worked out separately from the file | `DataSupport.trimToSensorNearSubjectTracks` |
| 35 | **Multipath Analysis** uses the wrong mean sound speed when both depths are in one layer of the profile. With a layer every 100 m, delays were 4 to 14% out (0.486 ms against 0.562). With the supplied sample the best depth is not affected. | Test | `SVP.getMeanSpeedBetween` |
| 36 | **Changes with no undo:** *Calc Course Speed* (overwrites recorded values), *Delete Positions*, *Hide All Children*, *Convert leg into standalone track*, *Change sensor cut color*, and the Bulk Sensor Manager's *Auto-split*. | Screen | |
| 37 | **Narrative Viewer's Word export ignores the text filter**: filtered to 1 entry of 6, it exported 6. It overwrites a file of the same name and hides write errors. | Screen | `NarrativeWriter` |

| 49 | **Dropping a REP file while the Bulk Sensor Manager is open loses its positions.** The track arrives with 0 positions, nothing is shown, and the log ends with "Successfully loaded". It happens even when the view is behind another tab. `boat2.rep` gave 0 positions with it open and 403 with it closed. | Screen, both ways | `SensorFusionView.recalculateData` redraws from the loading thread |

### Settings lost when a plot is reopened

| # | What is lost | How sure |
|---|---|---|
| 38 | Dynamic shapes: hidden ones come back visible. Label colour, position and visibility, and the end time, are lost too. | Screen for hidden, test for the rest |
| 39 | Arcs: *Filled* and *Semi transparent*. Fonts: bold italic comes back as italic. Planning legs: *Depth*. Relative TMA legs: *Name*. | Test |
| 40 | Narrative entries hidden, the *Dynamic Shapes* folder hidden, TMA contact vector visibility, position symbol size, snail symbol size, a label's end time without a start time, a layer's *Buffered*, line thickness of the Sensors and Solutions folders, frequencies on composite tracks, and the font of an ambiguous cut. | Test |

### Smaller

| # | What happens | How sure |
|---|---|---|
| 41 | *Keep port* or *starboard bearing* on a cut outside the host track's period does nothing. The reason is only in the log. | Screen |
| 42 | *Export Shape* on range rings or a furthest-on circle copies nothing, with no message. | Screen |
| 43 | Image Viewer: thumbnails are blank, and changing their size leaves the old labels behind. The large image is right. | Screen, on Linux only |
| 44 | Unit Centric View starts blank until zoomed, and opens a message box for every plot without a primary track. | Screen |
| 45 | Compressed C-Log: loading both the `_OSD_` and `_SystemTrack` files puts two sets of positions into the one ownship track. Question for you: is that intended? | Screen |
| 46 | A plot whose GeoTIFF charts are missing opens one dialog for each chart. Saving then renames those layers "(Not found)" and hides them. | Screen |
| 47 | A new plot opens behind the Welcome page. | Screen |
| 48 | Wording: a furthest-on circle is listed as "Range Ring"; drawing an ellipse gives the undo entry "New grid:New ellipse"; the dynamic polygon's tooltip mentions a rectangle; "Restore ambiguous bearing bearings". | Screen |

**Checked and working:** every drawing command saves and reopens; split, delete and cut of tracks, single sensors, cuts and legs undo correctly, as does *Resample position data*; time, period, snail mode and primary and secondary survive a save; the Unit Centric View's positions match my own sums; new narrative entries, bookmarks, timed images, sound, shapefile, GeoTIFF and compressed C-Log imports.

## Found in the second pass (getting started, TMA, exports)

See the table at the top for what became of each.

| # | What happens | Sure? | Where |
|---|---|---|---|
| 19 | **Flat file export (SAM)**: *Towed Array* (or *Towed-LF*) looks chosen, but until it is clicked the file has a blank sensor type, a different sensor status, and an aft depth of 0 instead of the value typed. | Certain: 249, blank and 0 before clicking; 505, TL and 30 after | `FlatFilenameWizardPage` |
| 20 | **Export WMF** with no folder set in Preferences writes to the root of the disk, or fails with "Cannot write to". It should use the home folder, but it checks for a missing setting, not a blank one. | Certain on Linux | `WriteMetafile.execute` |
| 21 | **Frequency Residuals** with an ordinary track as secondary: the measured curve vanishes too, with no message. Predictions exist only for TMA tracks. | Certain | `Doublet.getPredictedFrequency` returns NaN |
| 22 | **Undo after merging segments** reverses the drag made before the merge, so the jump just repaired comes back. The merge itself can't be undone. | Certain | `mergeAllSegments` isn't an undoable step |
| 23 | SAM twin sensor file says *Metric*, but its positions are in yards. The format note in the repository covers only version 1.00, which is in yards. | Question for you: is that what the format wants? | `FlatFileExporter.getHeader2` |
| 24 | SAM format insists on a *Serial name* and then ignores it: the file always says `MISSION_NAME`. | Certain | `FlatFileExporter` line 788 |
| 25 | SAM format leaves out the last second of the period, so a cut at that moment is lost. | Seen once (1 cut of 47) | |
| 26 | Choosing a folder that is already a project leaves *Add Debrief Samples* ticked, so the samples are copied in again. | Certain | Create Project dialog |
| 27 | Doppler export lets you press *Finish* with no folder chosen. | Seen, not pressed | `ExportDopplerShift` |
| 28 | WMF files are named by minute and second only, so a later export can overwrite an earlier one. | Certain | `MetafileCanvas.getFileName` |
| 30 | SAM twin sensor wizard says "Speed of sound must be specified" when one has been given. | Certain (the test is the wrong way round) | `FlatFilenameWizardPage.dialogChanged` |
| 29 | Wording: "You have to selected the directory to save the GPS file", "successfullly exported", "Auto slice to segements", "as descried in Debrief help", "Line tickness". | Certain | |

## First pass: real faults

| # | What happens | Sure? | Where |
|---|---|---|---|
| 1 | With **Grid Editor** open, dragging a track does nothing, with no message. The other two drag modes use the same check. Grid Editor moves the focus to Outline each time the plot is activated. Close it and dragging works. | Certain. The code isn't specific to Linux | `GridEditorView.java`, `activateOutlineView` |
| 2 | *Export calculated data to clipboard*: rows named for the **secondary** track hold the **primary's** depth, speed, course and colour. | Certain | `CopyTimeDataToClipboard` |
| 3 | Same export: the four rate columns repeat plain speed or course instead of a rate. | Certain | per-row `calculate` |
| 4 | Importing **OTH-Gold**: if its question isn't answered within about a second, a progress box covers it and neither responds. Debrief has to be killed. | Certain on Linux. Windows and Mac not checked | `OTH_Gold_Loader.java:78` |
| 5 | **New Debrief Plot** wizard: the scale and grid pages start with blank lists, and *Next* and *Finish* stay grey with no explanation. | Certain | `CoreEditableWizardPage`, `initialiseEditor` |
| 6 | **Coastline** is empty unless Debrief was started from its own folder. The default location points to a plugin that no longer exists. | Certain on Linux. Likely on a Mac | `CoastlineSourcePreferenceInitializer` |

## First pass: smaller

| # | What happens | Sure? |
|---|---|---|
| 7 | Pressing *Cancel* on the C-Log name prompt still adds an empty track called `<Pending>`. | Certain |
| 8 | Wizard pictures never show: the `images` folder of `org.mwc.cmap.core` isn't packed into the build. | Certain |
| 9 | *Trim track* can't be undone, and says so only after deleting the data. | Certain |
| 10 | *Convert to lightweight track* and *Sensor track not found* can open behind the main window, which then seems frozen. | Seen on Linux |
| 11 | The log says "Successfully loaded" after the user pressed *Cancel*. | Certain |
| 12 | A plot is marked unsaved as soon as it opens. | Certain |
| 13 | After opening a REP file, the track runs off the edge until *Fit to window*. | Certain for `boat1.rep` |
| 14 | *Save As* from a REP plot starts with no folder chosen. | Certain |
| 15 | Pasting a position: the menu and undo entries have no name ("Paste "), and the new position has a blank label. | Certain |
| 16 | An AIS file added a track with a blank name. | Seen once |
| 17 | The same narrative gives 18 FCS entries from Word and 15 from PDF. The two files may differ. | Not looked into |
| 18 | Wording: "Calc Course _Speed"; "must be have sensor data"; the toolbar says *Drag Track Segment* and the menu *Drag TMA Segment*. | Certain |
