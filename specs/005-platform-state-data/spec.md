# Feature Specification: Pitch and Other Platform State Values

**Issue**: [#1415](https://github.com/debrief/debrief/issues/1415)
**Created**: 2026-12-23
**Status**: Requirements endorsed by AEUK (December 2026); built December 2026
**Input**: "One of my next studies involves torpedo on sub, which will ultimately involve pitch on both platforms. Currently this is not a part of Debrief, could it be, i.e. addition or new REP input?"

R-numbers in brackets are the requirements in the issue that AEUK endorsed. Requirements marked *(added)* come from checking the code, and fill a gap the issue left.

## REP Format

```
;STATE: YYMMDD HHMMSS.SSS TRACKNAME NAME VALUE UNITS [NAME VALUE UNITS ...]
;STATE: 951212 050000.000 NELSON pitch -2.5 degs roll 1.0 degs
;STATE: 951212 050100.000 NELSON pitch -3.0 degs
;STATE: 951212 050100.000 "HMS NELSON" "shaft rate" 12.5 rpm
```

- Fields are separated by spaces or tabs. A track name, value name or unit that contains a space goes in double quotes, as in other REP lines.
- Units are required. Use `-` for a value with no units.
- `NULL` as a value means no reading at that time, and is not an error.
- Values use a decimal point, whatever the machine's language settings.

## User Scenarios & Testing

### User Story 1 - Load pitch and plot it (Priority: P1)

As an analyst, I load a REP file that holds pitch for two platforms, and plot pitch against time for both.

**Why this priority**: It is the original request.

**Independent Test**: Load a file with `;STATE:` lines for two tracks, select both, and choose View XY plot.

**Acceptance Scenarios**:

1. **Given** the example above is loaded, **When** the analyst asks for an XY plot of NELSON, **Then** "pitch (degs)" and "roll (degs)" are in the list of values.
2. **Given** pitch is chosen, **Then** the graph has a point at each reading's own time, with the value from the file.
3. **Given** two tracks with pitch are selected, **Then** the graph has a named series for each.

### User Story 2 - See pitch in the tote (Priority: P1)

As an analyst stepping through an engagement, I see each platform's current pitch in the tote.

**Independent Test**: Put NELSON on the tote and step from 05:00:00 to 05:01:00.

**Acceptance Scenarios**:

1. **Given** NELSON is on the tote and isn't set to interpolate, **When** the time is 05:00:30, **Then** pitch reads -2.5.
2. **Given** NELSON is set to interpolate, **When** the time is 05:00:30, **Then** pitch reads -2.75.
3. **Given** the time is before the first reading or after the last, **Then** no value is shown.
4. **Given** a second track with no pitch, **Then** its cell is blank.

### User Story 3 - Keep the values in a saved plot (Priority: P2)

As an analyst, I save the plot, and the values are there when I reopen it.

**Independent Test**: Save as DPF, reopen, and compare.

**Acceptance Scenarios**:

1. **Given** a plot with state values, **When** it is saved and reopened, **Then** every name, unit, time and value is the same.
2. **Given** a track with state values, **When** it is expanded in the Outline view, **Then** each series is listed with its name and number of readings.

### User Story 4 - Find out what didn't load (Priority: P2)

As an analyst, I am told which `;STATE:` lines were not used, and why.

**Independent Test**: Load a file with an unknown track, a value that isn't a number, and a change of units.

**Acceptance Scenarios**:

1. **Given** those three faults, **When** the file is loaded, **Then** the import problems list names each one, and all good readings are loaded.

### Edge Cases

- **`;STATE:` lines before the track's first position**: these are valid. Tracks are looked up after the whole file is read.
- **Readings out of time order** are sorted.
- **Two readings of one name at the same time**: the later line wins.
- **A line with a bad triple**: the good triples on the line are kept, and the bad one is reported. An incomplete final triple is reported.
- **The same file loaded twice**, or a second file with the same series: readings are merged into the series, and the later load wins where times match.
- **Units clash with a series already in the plot**: treated like a clash within the file.
- **Same name with different units on two tracks**: allowed. They are separate rows and separate XY choices.
- **Readings outside the track's own time span**: stored and plotted, but the tote shows a value only while the track has a position.
- **Angles that wrap**, such as a heading from 359 to 1: interpolated as plain numbers. Units are free text, so Debrief can't tell that they wrap. The manual says so.
- **A plot with state values opened in an earlier Debrief** fails to load, because earlier versions reject unknown elements in a DPF file. The release notes and manual must say so. Plots without state values are unaffected, because nothing extra is written for them (FR-007).
- **Copying, renaming or deleting a track** takes its state values with it.

## Requirements

### Functional Requirements

- **FR-001** [R1]: Each `;STATE:` line MUST add one reading per name, value and units triple to the named track. Track names match as they do for other REP lines.
- **FR-002** [R2]: Names and units MUST be kept as written, and are case-sensitive. There is no fixed list, conversion or range check. If a name appears on one track with different units, the first units are kept, and later clashing readings are skipped and reported.
- **FR-003** [R3]: The tote MUST show a row for each distinct name and units among the tracks on it, titled for example "pitch (degs)", with each track's value at the current time.
- **FR-004** [R4]: The XY plot's list of values MUST include each distinct name and units on the selected tracks. The graph MUST use the times of the readings, not of the positions.
- **FR-005** [R5]: Between readings, the value MUST be interpolated in a straight line if the track is set to interpolate, and otherwise held from the last reading. Outside the first and last reading, no value MUST be shown.
- **FR-006** *(added)*: XY lines MUST join readings with straight lines whatever the track's setting, as XY plots do now.
- **FR-007** [R6]: Series MUST be saved in DPF files and listed under the track in the Outline view. A track with no state values MUST look the same in the Outline, and be saved the same, as today. The new DPF element MUST be written only for a track that has at least one reading, so that other plots still open in earlier versions.
- **FR-008** [R7]: An unknown track, a value that isn't a number (including `NaN` and infinity) and an incomplete triple MUST be reported in the import problems list, with the line number or a count per missing track.
- **FR-009** [R8]: All of this MUST work for full tracks and for tracks inside layers.
- **FR-010** *(added)*: Debrief Lite MUST load `;STATE:` lines without an error, and MUST NOT lose the values when it opens and saves a DPF file. Showing them in Lite is out of scope.
- **FR-011** *(added)*: An XY plot of a state value MUST follow the open plot ([003](../003-xy-plot-follow/spec.md)), and a REP reload ([004](../004-reload-rep-file/spec.md)) MUST replace the values, where those features exist.
- **FR-012** [R-doc]: The user manual MUST describe `;STATE:` in the REP reference, with examples, and how the values appear in the tote and XY plots.

### Key Entities

- **State series**: a name, units, and readings in time order, belonging to one track. Reading times are kept to the millisecond.

### Out of Scope

- Drawing pitch on the map, or using it in any calculation such as range or bearing.
- Adding pitch to the position line, and values on single sensor cuts.
- Editing readings in Debrief, and exporting them to REP.

## Success Criteria

- **SC-001**: An analyst can go from a REP file with pitch for two platforms to a graph of both without leaving Debrief or editing the file.
- **SC-002**: Every reading in a 10,000-line file matches the file exactly after a DPF save and reopen.
- **SC-003**: Every line that isn't loaded is accounted for in the import problems list.
- **SC-004**: All existing REP and DPF files in the sample data load and save exactly as before.

## Implementation Notes

The full design, with diagrams, is in [design.md](./design.md).

Checked against `develop` at 58cd1b4c. **VERIFIED** means read in the code; **PROPOSED** is a design suggestion.

- **VERIFIED, corrects the issue** Tracks can't hold measured data today. `AdditionalProvider` is implemented only by `SensorWrapper`, and only `SensorHandler` saves it. The storage, DPF and Outline work for tracks is new, although the `DataFolder` and `TimeSeriesDatasetDouble` classes can be reused.
- **VERIFIED, corrects the issue** XY plotting isn't reused either. `XYPlotGeneratorButtons` offers a fixed list of calculations, evaluated at each position's time, so readings between positions would be lost. FR-004 needs its own dataset provider.
- **VERIFIED** `ToteView` loads its rows once, from the `ToteCalculation` extension point. FR-003 needs rows that change with the tracks on the tote.
- **VERIFIED** `ViewContentProvider` adds a measured-data node to every `AdditionalProvider`, even an empty one. If tracks implement that interface, the node must be left out when empty (FR-007).
- **VERIFIED** Lines handled through the `RepReader` extension point, and the DPF writer for measured data, are registered only by `DebriefPlugin`, so Lite has neither. This is the risk behind FR-010.
- **VERIFIED** `Core_TA_Handler` is the closest existing importer, but don't copy it as it stands. It reports a missing track only to the console, doesn't sort by time, and adds a second dataset when a file is loaded twice.
- **VERIFIED** `TimeSeriesDatasetCore.getIndexNearestTo` returns the reading at or *after* a time, so it can't be used for "hold the last reading".
- **VERIFIED** `AbstractPlainLineImporter.checkForQuotedName` handles quoted names. `LightweightTrackWrapper`, used for tracks in layers, has no interpolate setting, so those tracks hold.
- **PROPOSED** Put the store on `LightweightTrackWrapper`, which `TrackWrapper` extends, in a `DataFolder` named "State". Save it from both `TrackHandler` and `LightweightTrackHandler` by calling `DataFolderHandler` directly, not through the plugin's export helper. This covers Lite.
- **PROPOSED** Add `ImportState` as a core importer in `ImportReplay`, so Lite has it too. It returns the values on a line, and the `ImportReplay` instance keeps them until the last line is read. The importer must hold nothing itself, because importers are shared static objects.
- **PROPOSED** One "value at time" method implements FR-005, and the tote uses it.

### Suggested order

1. Store on tracks, with DPF saving and the Outline.
2. `ImportState`, with its problem reports.
3. XY plot.
4. Tote rows, then the manual.

## Verification

| What | How | Covers |
|---|---|---|
| The format examples, quotes, `NULL`, two names on a line, state before positions, each fault | Unit test, `org.mwc.debrief.legacy/test` | FR-001, FR-002, FR-008 |
| Interpolate, hold, and before and after the readings | Unit test | FR-005 |
| Same file twice; out-of-order readings; copied track | Unit test | Edge cases |
| DPF round trip for a track and a track in a layer; sample files unchanged; no new element for a track with no readings, or whose readings were all deleted | Unit test, and existing round-trip tests | FR-007, FR-009, SC-002, SC-004 |
| Lite loads the REP file, and saves the DPF with the values | Lite headless test | FR-010 |
| XY data points against the readings | Unit test, `org.mwc.cmap.xyplot/test` | FR-004, FR-006 |
| Tote rows while stepping | SWTBot, extend `ToteTest`, or a driven check | FR-003 |
| The import is run in the `zone-locale-tests` job | CI | FR-001 |

A driven check is explained in [003](../003-xy-plot-follow/spec.md#verification).

**Size**: L (the issue said M to L, on the basis that tracks could already hold measured data)
