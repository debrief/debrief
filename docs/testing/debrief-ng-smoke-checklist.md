# Debrief NG: manual smoke-test checklist

A walkthrough of the Eclipse RCP product (Debrief NG), for acceptance checks such as a phase's manual walkthrough in [docs/dependencies/plan.md](../dependencies/plan.md).

It replaces the 22 RCPTT scripts in `org.mwc.debrief.ui_test`, which were retired in Phase E (see [phase-e-options.md](../dependencies/phase-e-options.md)). Each item below is one of those scripts, with the files it used and what it checked. The scripts had not run in CI and were no longer in the build. They remain in git history before this change.

Items marked **(automated)** are covered by the SWTBot tests in `org.mwc.debrief.ui.test` ([rcp-ui-suite-plan.md](rcp-ui-suite-plan.md)), which CI runs on every pull request. Check them by hand only for a release or a phase's acceptance walkthrough.

**Before you start:** do *File → New → Debrief Project* and tick *Add Debrief Samples*. That creates the `demo` project with `sample_data/`. When closing plots, choose *Don't Save*.

## Opening data

- [ ] **Open `sample.dpf`.** **(automated: `OpenPlotTest`)**
  - It opens in the plot editor.
  - *Outline* lists `Annotations (0 items)`, `Misc (5 items)`, `Track:COLLINGWOOD`, `Track:NELSON` and `Narratives (19 items)`.
- [ ] **New plot, then add data.**
  - *New → Debrief Plot* (`plot1.dpf`).
  - Drag `boat1.rep` onto it and answer the *Select track mode* dialog.
  - Then drag `sample.dpf` onto it.
  - *Outline* shows `Track:NELSON`, `Track:COLLINGWOOD` and *Natural Earth*, and the editor tab reads `*plot1.dpf`.
- [ ] **Create a new plot.**
  - *New → Debrief Plot*, through the wizard.
  - *Outline* has 3 items, including `Grid` and `Scale`.
  - Selecting the grid shows `Color (R:0 G:255 B:0)` in *Properties*.
  - *File → Save* works.

## Preferences

- [ ] **The Maritime Analysis preference page** is listed (4th) in the preferences tree.
- [ ] **Default track mode.**
  - On that page the choices are *DR Track*, *OTG Track* and *Ask user*, with *Ask user* selected by default.
  - Opening `boat1.rep` then asks *Select track mode*, offering Dead Reckoning or Over The Ground.

## Main toolbar

- [ ] **The toolbar items are present and enabled** with `boat1t.dpf` open:
  - Save; Open Prefs (gears icon);
  - Fit to window; Natural Earth;
  - Drag Component, Drag Track Segment and Drag Whole Feature;
  - Measure range bearing; Furthest On Circles; Manually select target layer.

## Chart and drawing features (`boat1t.dpf`)

- [ ] **Add a drawing feature.** Using the *Adding new drawing feature* dialog, the chart features layer goes from 1 item (`Scale`) to 2.
- [ ] **Hide a chart feature.** On *Time Display (Absolute)*, toggle *Visible* off and on in *Outline*; *Properties* follows.
- [ ] **Modify a chart feature.** Add *Chart Features → Local Grid*, zoom out, and check it is drawn.
- [ ] **Remove a chart feature.** Add a rectangle, then *Delete New rectangle*; the layer goes back to 1 item (`Scale`).

## Controlling what you view (`sample.dpf`)

- [ ] **Time formats.** In *Time Controller*, each *DTG Format* changes the time display at the start time:
  - `yy/MM/dd HH:mm` → `95/12/12 05:00`
  - `mm:ss.SSS` → `00:00.000`
  - `HHmm.ss` → `0500.00`
  - `HHmm` → `0500`
  - `ddHHmm` → `120500`
  - `ddHHmm:ss` → `120500:00`
- [ ] **Time Controller toolbar.**
  - The buttons are enabled: edit properties, filter to period, time bar, and the view menu.
  - The painter is *Normal* (selected), and *Snail* is available.
- [ ] **Step through time.** **(automated: `TimeStepTest`)**
  - The time display is green on black.
  - Start, end, small and large steps forward and backward, and auto-play all move the vessels.
- [ ] **Hide a shape.** **(automated: `HideUndoTest`)**
  - Select `NOGO DELTA` in *Outline*, then *Hide selected items*: *Properties* shows `Visible No`.
  - *Reveal selected items* sets it back to `Yes`.
- [ ] **Hide a whole layer.** As above, with several items selected (*Multiple items/Visible*).
- [ ] **Track Tote.** **(automated: `ToteTest`)**
  - Make NELSON primary and COLLINGWOOD secondary.
  - The tote has 3 columns (Attribute, NELSON, COLLINGWOOD) and shows Range.
  - *Remove this track* takes a track out.
  - *Stacked Charts* opens.
- [ ] **XY plot follows the open plot.** **(automated: `XYPlotFollowTest`)**
  - Open `samplescale.dpf` as well. Make a *Range* XY plot, and turn on *Follow open plot*: its title names each plot as you switch.
- [ ] **XY plot after a restart.** Leave that graph open, and restart Debrief: it reopens, still following.

## Editing data (`sample.dpf`)

- [ ] **Edit a property, then undo.**
  - Select `NOGO DELTA`, set *Label color* to red `(R:255 G:0 B:0)`.
  - *Edit → Undo NOGO DELTA Label color* restores it.
  - Zoom in, zoom out and *Fit to window* work.
- [ ] **Edit a position, then undo.** Change `Some label`'s *Location* in *Properties*, then *Edit → Undo Some label Location*.

## Sensor data (`sen_tracks.rep`)

For each item: open `sen_tracks.rep`, choose a track mode, then drag `sen_ssk_sensor.dsf` and `sen_frig_sensor.dsf` from *Navigator* onto the plot and step through the import wizard.

- [ ] **Add sensor data.** **(automated: `SensorImportTest`, apart from the import wizard and the colours)** *Outline* shows `Track:Frigate/Sensors (5 items)`. The sensors take their default colours: blue `(R:0 G:100 B:189)` and red `(R:224 G:28 B:62)`.
- [ ] **Format sensor data.** Change sensor colours in *Properties* (to red and to yellow); the plot follows.
- [ ] **Plot lock.** *Make Primary* on one track and *Make Secondary* on the other; *Track Tote* shows both, with the same time value (78937) for Frigate and New_SSK.

## Media Player (`sample.dpf`)

The Media Player decodes with FFmpeg through JavaCV (#5366). Check it on each platform build: Windows, macOS (Intel and Apple Silicon) and Linux.

- [ ] **Open from the plot.** **(automated: `MediaPlayerTest`)** Drop `other_formats/19951212_103415.avi` on the plot. *Media player: 19951212_103415.avi* opens, with no start-time dialog, and the Time Controller shows 10:34.
- [ ] **Sync both ways.** **(automated: `MediaPlayerTest`)** Drag the slider: the plot follows. Step the Time Controller: the video follows and pauses. Play the Time Controller: the video plays along, and the player's button shows *Pause*.
- [ ] **Play, pause, stop.** *Play* runs the video and the plot. *Stop* goes back to the video's start and moves the plot there too. At the end of the file the player rewinds and pauses.
- [ ] **Sound.** Open `other_formats/AirborneSound.mp3` from the view's *Open* button. You are asked for a start time, the panel stays blank, and you hear the sound while the time labels count.
- [ ] **Other ways to open.** Drop a file on the player view; right-click a video in *Navigator* and choose *View in media player*; and *Window → Show View → Media Player*. A new view opens empty.
- [ ] **Start time.** *Edit Start time* changes the start; reopening that file offers the same start again.
- [ ] **Display.** Untick *Stretch*: the picture keeps its shape, centred, and the panel repaints cleanly. Hover over the picture: the status line shows `(x,y)`, with y measured up from the bottom, and clears when the mouse leaves.
- [ ] **Restart.** Close Debrief with the player open and restart: the player reopens the file at the same start time, position and *Stretch* setting.
- [ ] **Unsupported file.** Open a text file renamed to `.avi`: a "This file format isn't supported." message appears.
- [ ] **Installed product.** On Windows, run the MSI install from *Program Files* as a normal user: the player still opens a video (the FFmpeg libraries unpack into the workspace's `.metadata`, not the install folder).
