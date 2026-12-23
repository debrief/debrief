# Feature Specification: Display Settings in a REP File

**Issue**: [#5467](https://github.com/debrief/debrief/issues/5467)
**Created**: 2026-12-23
**Status**: Phases 1 and 2 built
**Input**: "An analyst is frustrated that she has to go through the same plot formatting each time she loads a REP document. We should extend the REP format to include the ability to set these defaults." The issue adds that the format must be backwards compatible, and that the settings "might change between studies".

Requirements marked *(added)* aren't in the issue. They come from checking the code, and fill a gap.

## The new line

One setting per line, after a double semi-colon:

```
;;DEBRIEF_SETTING: display_mode snail
;;DEBRIEF_SETTING: highlight_mode symbol
;;DEBRIEF_SETTING: time_format HHmm.ss
;;DEBRIEF_SETTING: small_step 1 seconds
;;DEBRIEF_SETTING: large_step 10 seconds
;;DEBRIEF_SETTING: import_mode OTG
;;DEBRIEF_SETTING: narrative_time_format HHmm.ss
;;DEBRIEF_SETTING: range_units m
;FORMAT_INTERPOLATE: all_tracks
```

- The first word after the marker is the setting. The rest of the line is its value, so a value may contain spaces. Quotes round the value are optional.
- Setting names and values ignore case, except time formats, where `mm` and `MM` differ.
- To switch a line off, put another semi-colon in front: `;;;DEBRIEF_SETTING: ...`.

The last line of the example already works today. `;FORMAT_INTERPOLATE:` (#4679) covers "Interpolate points for all tracks", so this feature adds nothing for it.

### Settings

| Setting | Values | Issue item | Phase |
|---|---|---|---|
| `display_mode` | `normal`, `snail` | Display Mode | 1 |
| `highlight_mode` | `default`, `symbol`, `range_rings`, `off` | Highlight Mode | 1 |
| `time_format` | one of the 7 formats in the Time Controller's DTG Format menu | DTG Format | 1 |
| `small_step`, `large_step` | number and unit: `millis`, `seconds`, `minutes`, `hours` | Small Step, Large Step | 1 |
| `auto_step` | as above, but only the 15 intervals that the Step Interval property offers | Other Time Controller properties | 1 |
| `snail_trail_length` | number and unit, as above | Other Time Controller properties | 1 |
| `snail_link_positions`, `snail_track_name`, `snail_fade_points` | `true`, `false` | Asked for in review | 1 |
| `snail_point_size` | whole number of pixels, 1 to 20 | Asked for in review | 1 |
| `snail_vector_stretch` | pixels per knot, zero or more; decimals allowed | Asked for in review | 1 |
| `default_highlight_color` | red, green and blue, 0 to 255, such as `255,0,0` | Asked for in review | 1 |
| `default_highlight_size` | whole number of pixels, 0 to 20 | Asked for in review | 1 |
| `symbol_highlight_scale` | `small`, `medium`, `large`, `huge` | Asked for in review | 1 |
| `import_mode` | `OTG`, `DR` | OTG or DR mode on import | 1 |
| `import_interval` | `all`, or number and unit; OTG only | Goes with import mode | 1 |
| `narrative_time_format` | as `time_format` | Narrative Viewer DTG Format | 2 |
| `range_units` | `yd`, `kyd`, `nm`, `km`, `m` | Default range units | 2 |

The `snail_...` and `..._highlight_...` settings change how a mode looks. They don't switch it on: that takes `display_mode` or `highlight_mode`. They still apply if the analyst chooses the mode later.

### Considered and left out

| Property | Why |
|---|---|
| Slider limits, current time, Filter to period | They describe one data set, not a way of working |
| Primary-centred plotting mode | Needs a primary track, which may not be known when the file loads |
| Range ring properties (colour, radius, number of rings, arcs, spokes) | Offered in review and not chosen. Each is a small addition later |
| Relative bearing format, plot background colour | Not asked for. Bearing format could follow `range_units` later, by the same route |
| Label, symbol and arrow intervals, track name position, hidden layers | Already covered by the `;FORMAT_...` lines |

## User Scenarios & Testing

### User Story 1 - Open a file and start work (Priority: P1)

As an analyst, I open a REP file that carries my settings, and the plot is ready to step through without visiting any menu.

**Why this priority**: It is the original request, and it delivers the value on its own.

**Independent Test**: Add the Phase 1 lines to a sample REP file, open it, and check the Time Controller.

**Acceptance Scenarios**:

1. **Given** a file with the Phase 1 lines above, **When** it is opened, **Then** the plot is in Snail mode with symbol highlighting, the time shows as `HHmm.ss`, and the step buttons move by 1 and 10 seconds.
2. **Given** `import_mode OTG`, and "Ask user" in the analyst's preferences, **When** the file is opened, **Then** the *Select track mode* dialog doesn't appear and every position is loaded.
3. **Given** a file with no settings, **When** it is opened, **Then** Debrief behaves exactly as it does today.
4. **Given** the settings have been applied, **When** the analyst switches to Normal mode, **Then** the plot stays in Normal mode until another file is loaded.
5. **Given** the plot is saved as a DPF file and reopened, **Then** the settings are as they were when it was saved.

### User Story 2 - One settings file for a study (Priority: P1)

As an analyst, I keep a REP file that holds only my settings, and use it at the start of each piece of work in the study.

**Why this priority**: Model output is often regenerated, and hand-added lines would be lost each time. The user manual already recommends this approach for the `;FORMAT_...` lines.

**Independent Test**: Open a file that holds only settings, then drop a data file on the plot. Repeat in the other order.

**Acceptance Scenarios**:

1. **Given** a plot opened from a settings-only file, **When** a data file with no settings is dropped on it, **Then** the display settings still apply, and `import_mode` is used for the new tracks.
2. **Given** a plot with tracks loaded, **When** a settings-only file is dropped on it, **Then** the display settings change at once, and the tracks don't.
3. **Given** two files with different values, **When** both are loaded, **Then** the later one wins.

### User Story 3 - Find a mistake in a setting (Priority: P2)

As an analyst, I am told when a settings line has a mistake, so that I don't think a setting is on when it isn't.

**Why this priority**: Lines starting `;;` are comments, so a typing error would otherwise be ignored in silence.

**Independent Test**: Load a file with a wrong name, a wrong value and a wrong unit.

**Acceptance Scenarios**:

1. **Given** `display_mode snial`, **When** the file is loaded, **Then** the import-problems list gives the line number and the allowed values, and the display mode doesn't change.
2. **Given** one bad settings line, **When** the file is loaded, **Then** the other settings and all the data still load.

### User Story 4 - Units and narrative times for a study (Priority: P2, Phase 2)

As an analyst working on two studies, I have ranges in metres in one and yards in the other, without changing my preferences.

**Independent Test**: Open two plots, one with `range_units m`, and switch between their tabs.

**Acceptance Scenarios**:

1. **Given** a preference of yards and a plot with `range_units m`, **When** that plot is active, **Then** the tote and the range and bearing tool show metres.
2. **Given** the same setup, **When** the analyst switches to a plot with no setting, **Then** ranges are in yards, and the preference still says yards.
3. **Given** `narrative_time_format HHmm.ss`, **When** the plot is active, **Then** the Narrative Viewer shows times in that format.

### Edge Cases

- **Import settings after the first position**: positions above the line have already been read. The line is reported and ignored. Other settings may be anywhere in the file.
- **Same setting twice in a file**: the last valid line wins.
- **`import_mode DR` with `import_interval`**: DR import can't be resampled. DR is used, and the interval line is reported.
- **`import_mode OTG` with no interval**: every position is loaded.
- **Adding positions to a track already in the plot**: Debrief asks for a resample interval today. If `import_interval` is set, it is used instead.
- **Zero or negative step**: reported and ignored.
- **Size, scale or colour outside its range**: reported and ignored, not rounded to the nearest allowed value.
- **Snail settings without `display_mode snail`**: the plot stays in Normal mode, and Snail mode uses the settings when it is chosen.
- **A setting from a later version of Debrief**: reported as not recognised, and the rest loads.
- **Pasted REP text**: settings lines are ignored, but they don't stop the paste.
- **Several plots open**: only the plot that the file is loaded into changes.

## Requirements

### Functional Requirements: Phase 1

- **FR-001**: Debrief MUST read `;;DEBRIEF_SETTING:` lines from REP files, as described in [The new line](#the-new-line).
- **FR-002**: The new lines MUST NOT cause an error, a warning or a change in what loads, in earlier versions of Debrief. Every existing REP file MUST load as it does today.
- **FR-003**: Settings MUST apply to the plot that the file is loaded into, whether it is opened or added to an open plot. They MUST NOT change other plots or the analyst's preferences.
- **FR-004** *(added)*: The order of precedence, lowest first, is: Debrief's defaults, the analyst's preferences, settings in the file, changes made by hand after loading. When several files are loaded, the latest wins.
- **FR-005**: `import_mode` and `import_interval` MUST replace the matching preferences and questions for tracks in that file, and for files added later to the same plot while it is open.
- **FR-006** *(added)*: The Time Controller's display, menus and step buttons MUST show the new values at once if the plot is active.
- **FR-007** *(added)*: A settings line with an unknown name, value or unit MUST be listed in the import-problems report, with its line number and the allowed values. It MUST change nothing, and the rest of the file MUST load.
- **FR-008** *(added)*: A file that holds only settings MUST load without an error.
- **FR-009** *(added)*: Settings lines MUST NOT stop REP text from being pasted. On paste, they are ignored.
- **FR-010** *(added)*: Settings MUST NOT, by themselves, mark a newly opened plot as changed.
- **FR-011** *(added)*: Reload ([#1793](https://github.com/debrief/debrief/issues/1793), if built) MUST NOT apply the display settings again, because it keeps the analyst's current ones.
- **FR-012**: The user manual MUST describe the line, every setting and its values, and the settings-only file. The sample data MUST include an example.
- **FR-017** *(added)*: The symbol highlight's scale MUST be saved in the DPF file and restored from it, like the other Phase 1 settings. Today it is lost. A DPF file holding it MUST still open in earlier versions.

### Functional Requirements: Phase 2

- **FR-013**: `narrative_time_format` MUST set the Narrative Viewer's time format whenever the plot is active. A plot without the setting MUST show the viewer's normal format.
- **FR-014** *(added)*: The Narrative Viewer's DTG Format menu MUST apply the format that is chosen. Today every entry applies `HHmm.ss`.
- **FR-015** (see [Decisions](#decisions)): `range_units` MUST apply to range displays for that plot only: the tote, the range and bearing tool, line annotations that show their range, and new XY plots made from it.
- **FR-016** *(added)*: Both Phase 2 settings MUST be saved in the DPF file and restored from it. A DPF file holding them MUST still open in earlier versions.

### Key Entities

- **Plot setting**: a name, a checked value, and the file and line it came from.
- **Plot settings holder**: the import settings, range units and narrative format that belong to one open plot. The other settings already have a home in the plot editor.

### Out of Scope

- Writing the current settings out as REP lines. It would help analysts to make their first settings file, and is a sensible follow-up.
- Settings per track, which the `;FORMAT_...` lines cover.
- Files other than REP. Debrief Lite treats the new lines as comments.
- The "template plot" idea in #5226. A settings-only file meets much of the same need.

## Success Criteria

- **SC-001**: An analyst opens a REP file with settings and starts stepping with no visits to menus, properties or preferences, and no track mode question.
- **SC-002**: Loading a file with and without its settings lines gives identical tracks, sensors, narratives and annotations, when the import mode is the same.
- **SC-003**: After loading a file that uses every setting, the preference store is unchanged.
- **SC-004**: Every REP file in the sample data loads with the same result, and the same import-problems list, as before.
- **SC-005**: Each wrong settings line in a test file gives exactly one entry in the import-problems list.

## Decisions

- **2026-12-23, Ian Mayo**: `range_units` changes only the plot that the file is loaded into (FR-015). Changing the analyst's preference was considered and not chosen: it is less work, but opening a colleague's file would alter units in every plot, and they would stay changed.

- **2026-12-23, Ian Mayo**: all the snail, default highlight and symbol highlight properties are included. The range ring properties are not.

**Made in this draft; say if you disagree**

- **`;;` rather than a new `;FORMAT_...` line.** Debrief lists an unknown single-semi-colon line as an import problem, but ignores `;;` lines. Shared files would otherwise raise a warning for anyone who hasn't upgraded.
- **One setting per line**, so that one mistake loses one setting, and a line can be switched off alone.
- **A distinctive marker.** `;;DEBRIEF_SETTING:` is unlikely to appear in an existing comment. Adding `;` to an existing name, such as `;;FORMAT_FIX:`, would bring lines that analysts have commented out back to life.
- **Settings apply on every load, not only the first.** This lets a settings-only file be dropped on an open plot. The cost is that a data file carrying settings replaces changes made by hand.

**Made while building**

- **Changing the "Default range units" preference clears the range units of every open plot.** It is a change made by hand, so it wins (FR-004), and it is the only way to change a plot's units by hand.
- **Choosing a format in the Narrative Viewer's menu changes the plot's own format, if it has one.** Otherwise it changes the viewer's normal format, as before.
- **An XY plot keeps the range units it starts with**, because they are on its axis.

## Implementation Notes

Checked by reading `develop` at dffcf8fd; nothing was run. **VERIFIED** means read in the code; **PROPOSED** is a design suggestion.

- **VERIFIED** `ImportReplay.readLine` looks for an importer by the first word of the line before it checks for `;;`. A `;;` line with no importer is skipped in silence; an unknown `;` line goes to `ImportProblems`.
- **VERIFIED** `StepperHandler` already restores display mode, highlighter, snail properties, DTG format and the three steps from a DPF file, through `LayerPainterManager` and `TimeControlPreferences`. It doesn't store the symbol highlight's scale (FR-017); the other Phase 1 display settings need no new storage.
- **VERIFIED** Existing setters don't check values, so FR-007 needs its own checks. `DateFormatPropertyEditor.getIndexOf` turns an unknown format into `ddHHmm:ss`, `Duration.getUnitIndexFor` turns an unknown unit into microseconds, and `setCurrentPainter(String)` ignores an unknown name.
- **VERIFIED** `setDTGFormat`, `setSmallStep`, `setLargeStep` and `setAutoInterval` in `TimeControlProperties` don't notify anyone; `setPropertyValue` does. The Time Controller rebuilds its menu when a different plot is activated, but doesn't listen for a painter change made elsewhere. Both matter for FR-006.
- **VERIFIED** The limits on sizes come from the property editors: `SnailDrawSWTFix.getPointSize` (1 to 20) and `RectangleHighlight.getSize` (0 to 20). The integer setters don't enforce them. `SymbolScalePropertyEditor` offers only four scales, and can't show any other. `ColourHandler.fromString` already reads the colour format, but doesn't check it.
- **VERIFIED** The snail and highlighter setters don't trigger a repaint, so the plot needs one after they are applied.
- **VERIFIED** The Step Interval property shows any value outside its list as "60 Minutes", hence the limit on `auto_step`.
- **VERIFIED** The importer runs on a background thread (`CoreLoader.loadFile`, `busyCursorWhile`), so display settings must be applied afterwards, on the UI thread. `PlotEditor.loadThisStream` can return early when sensors have no host, so apply them before that point.
- **VERIFIED** For a new track, `ImportReplay.processReplayFix` reads import mode and interval from the static `ToolParent`, and asks if either is missing. `ImportSettings` throws a `RuntimeException` for DR with an interval, and the line loop doesn't catch that type, so the clash must be caught when the line is read.
- **VERIFIED** `ImportReplay.isContentImportable` rejects text with a `;;` line among its first six lines, so any REP text with a comment near the top can't be pasted today (FR-009).
- **VERIFIED** In `NATViewerView.addDateFormats`, `thisIndex` is fixed at 1, so every menu entry gives `HHmm.ss` (FR-014). The format belongs to the view, not the plot, and isn't saved.
- **VERIFIED** Range units are read from the global preference in at least `rangeCalc`, `LineShape` and `RangeBearing`, none of which knows its plot. `rangeCalc` also caches the units in a static for 500 ms, which would show the wrong units just after a tab switch.
- **PROPOSED** Read and check settings in `org.mwc.debrief.legacy`, in a class with no Eclipse dependency. `ImportReplay` uses the import settings itself, and hands the rest to its caller through a getter, cleared at the start of each import. `PlotEditor` applies them.
- **PROPOSED** Turn the new behaviour on from `ReplayLoader`, so that paste, Lite and the data feed ignore settings without extra code.
- **PROPOSED** For range units, let `DebriefToolParent.getProperty` ask the active plot for an override before it reads the preference, and clear the `rangeCalc` cache on activation. Check anything that paints or calculates for a plot that isn't active, such as an XY plot tied to another tab, because it would get the active plot's units.
- **PROPOSED** Save the Phase 2 settings as two more properties of the `Stepper` component. `StepperHandler` reads properties by name, so earlier versions ignore extra ones.

### Suggested order

1. Reading and checking the lines, with unit tests.
2. Display settings applied to the plot, with the Time Controller refresh.
3. Import mode and interval. This completes Phase 1, with the manual and a sample file.
4. The Narrative Viewer menu fix. It stands alone and could go first.
5. Narrative format, then range units, with DPF storage.

## Verification

| What | How | Covers |
|---|---|---|
| Every setting: good value, wrong value, wrong unit, wrong case, quoted, repeated, unknown name | Unit test, `org.mwc.debrief.legacy/test` | FR-001, FR-007, SC-005 |
| Import mode and interval: before and after the first position, DR with interval, existing track | Unit test beside `ImportReplayTest`, with a `ToolParent` that fails if asked | FR-005 |
| All sample REP files, before and after; one file with and without its settings | Unit test comparing tracks and problem lists | FR-002, SC-002, SC-004 |
| Paste text that starts with settings lines | Unit test on `isContentImportable`, and paste | FR-009 |
| Open a file with settings, check mode, time label and steps; drop a settings-only file; second plot and preferences unchanged | SWTBot, `org.mwc.debrief.ui.test` | FR-003, FR-004, FR-006, FR-008, FR-010, SC-001, SC-003 |
| Save and reopen as DPF, including the symbol scale | Unit test for the stepper properties, and SWTBot | User Story 1, FR-016, FR-017 |
| Snail and highlight settings as drawn | Unit test on the painters' values, and a plot screenshot (`rcp/*.png` golden image) | FR-001, FR-006 |
| Two plots with different units, switching tabs; narrative format and menu | SWTBot | FR-013 to FR-015 |
| New sample file opened in the last released version | Manual check, once | FR-002, FR-016, FR-017 |

**Size**: M for Phase 1. M for Phase 2, mostly range units.
