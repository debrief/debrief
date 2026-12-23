# Feature Specification: Reload a REP File

**Issue**: [#1793](https://github.com/debrief/debrief/issues/1793)
**Created**: 2026-12-23
**Status**: Requirements endorsed by AEUK (December 2026). Phases 1 and 2 built in PR #5482 (see [what differs from the design](./design.md#as-built))
**Input**: "It would be nice if I could 'refresh' a REP file. I rerun the same replication many times and currently have to reload the REP file each time, setting up the display each time."

R-numbers in brackets are the requirements in the issue that AEUK endorsed. Requirements marked *(added)* come from checking the code, and fill a gap the issue left.

## User Scenarios & Testing

### User Story 1 - Reload after a rerun (Priority: P1)

As an analyst who has rerun a model, I reload its REP file and see the new data with the display settings I had already made.

**Why this priority**: It is the original request, and it delivers the value on its own.

**Independent Test**: Load a REP file, format a track, change the file on disk, and choose Reload.

**Acceptance Scenarios**:

1. **Given** NELSON is loaded from `run.rep`, recoloured green and with labels shown, **When** `run.rep` changes and the analyst chooses "Reload run.rep", **Then** NELSON shows the new positions, still green and still labelled.
2. **Given** the new file has a new track and lacks an old one, **When** it is reloaded, **Then** the new track is added, the old one is removed, and a message lists the removal.
3. **Given** the analyst drew a rectangle by hand, **When** the file is reloaded, **Then** the rectangle is unchanged.
4. **Given** the tote and an XY plot use NELSON, **When** the file is reloaded, **Then** both show the new data without being set up again.
5. **Given** the file has been deleted, **When** the analyst chooses Reload, **Then** the error is shown and nothing in the plot changes.

### User Story 2 - Reload automatically (Priority: P2, Phase 2)

As an analyst running a model repeatedly, I turn on Watch file, and the plot updates each time the model finishes.

**Independent Test**: Turn on Watch file, and overwrite the REP file from another program.

**Acceptance Scenarios**:

1. **Given** Watch file is on, **When** the file changes and is then untouched for 2 seconds, **Then** it reloads once, with no dialog, and the status line says which file and when.
2. **Given** a model that writes the file in many small steps, **When** it is still writing, **Then** no reload happens.
3. **Given** the new file can't be loaded, **When** the watch fires, **Then** the plot is unchanged, the status line says so, and watching continues.

### Edge Cases

- **Sensor-only files**: a REP file may hold sensor data for tracks that came from another file. Reloading it must replace those sensors and leave the tracks alone.
- **Two files feed one track's positions**: Debrief can't tell the positions apart safely. Reload is refused for that track, with a message, and the plot is unchanged.
- **Sensor renamed on import**: the import dialog lets the analyst rename a sensor. Matching uses the name in the file, not the name on screen. The same applies to a track renamed in the plot.
- **Malformed lines**: as on import, bad lines are skipped and reported, and the rest loads. A file that yields no data at all counts as a failure.
- **Unnamed or same-named annotations** can't be matched by name. See FR-005.
- **Current time outside the new data**: the time moves to the start of the new data.
- **Primary or secondary track removed**: it leaves the tote, as it does when deleted by hand.
- **Plot reopened from a DPF file**: Reload isn't offered, because the DPF doesn't record its sources. Loading the REP file into it behaves as today.
- **Every item from a file deleted by hand**: there is nothing left to right-click, so watching that file stops, and the status line says so.
- **Plot saved while open**: Reload stays available until the plot is closed.

## Requirements

### Functional Requirements: Phase 1, Reload

- **FR-001** [R1, changed]: The analyst MUST be able to choose "Reload <file name>" from the right-click menu of an item that came from a REP file, in the plot and in the Outline view. See [Menus](./design.md#menus).
- **FR-002** [R2]: Debrief MUST re-read the whole file and match tracks, sensors, layers and annotations by the name they have in the file, exactly, within the same parent.
- **FR-003** [R3]: A matched item MUST take the new data and keep its name on screen, colour, symbol, labels, line style, visibility, interpolation and snail settings. Values in the file's symbology MUST NOT override them.
- **FR-004** *(added)*: Formatting on single positions (label, symbol, visibility, colour) MUST carry over to a position with the same time. Other new positions MUST follow the track's label and symbol intervals where they are known, and otherwise the import defaults.
- **FR-005** *(added)*: Annotations whose names repeat within a layer MUST be matched by type and order in the file, and only if the count is unchanged. Otherwise they are replaced, with the file's formatting.
- **FR-006** [R4]: New items MUST be added, and items no longer in the file MUST be removed. A message MUST list the removals.
- **FR-007** [R5]: Items that didn't come from this file MUST NOT change. This includes hand-drawn items, items from other files, and sensors or solutions added to a track from elsewhere.
- **FR-008** *(added, see [Decisions](#decisions))*: Edits made in Debrief to data from the file, such as moved positions, trimmed or split tracks, are replaced by the file's data. The confirmation MUST say so.
- **FR-009** [R6]: The current time MUST be kept if it is inside the plot's new time period; otherwise it moves to the start.
- **FR-010** [R7]: Open XY plots, the tote and the Outline view MUST refresh, and the tote's primary and secondary choices MUST be kept.
- **FR-011** *(added)*: Reload MUST reuse the answers given at first import (import mode, resampling interval, sensor host, name, range, offset and base frequency), and MUST NOT ask again.
- **FR-012** [R8, changed]: Reload MUST be available from loading the REP file until the plot is closed. The sources MUST NOT be saved in the DPF file, and Reload MUST NOT be offered for data that came from a DPF file.
- **FR-013** [R9]: Reload MUST be all or nothing. If the file is missing or can't be loaded, no plot data, setting or dirty flag may change.
- **FR-014**: Reload can't be undone. Debrief MUST ask for confirmation first, with "don't ask again". It MUST clear the plot's undo history, because older entries refer to data that has gone.
- **FR-015** *(added)*: Reload MUST mark the plot as changed, and MUST NOT save it.

### Functional Requirements: Phase 2, Watch file

- **FR-016** [R10]: Each source file MUST have a "Watch file" setting, off by default, shown as a ticked entry beside Reload in the right-click menu. It lasts until the plot is closed.
- **FR-017** [R11]: With it on, a change on disk MUST trigger a reload once the file's size and modified time have been unchanged for 2 seconds. No dialog may open, including the confirmation and the import-problems list.
- **FR-018** [R12]: The status line MUST say which file was reloaded, when, and whether lines were skipped or items removed. Details go to the log.
- **FR-019** *(added)*: Watching MUST stop when the plot closes, and MUST survive the file being deleted and recreated, which is how many programs write.
- **FR-021** *(added)*: If settings lines in REP files ([006](../006-rep-display-settings/spec.md)) are in Debrief when this is built, `;;DEBRIEF_SETTING: watch_file true` in a REP file MUST turn Watch file on for that file when it is loaded.
  - It applies only to the file that holds the line. In a file with no data, it does nothing and is listed as an import problem.
  - It is read when the file is first loaded, not on a reload. Turning Watch off by hand therefore lasts, and watching continues if a rerun writes the file without the line.
  - `false` is the same as leaving the line out.
- **FR-020** [R-doc]: The user manual MUST cover Reload and Watch file, including the settings line, and list what is kept and what is replaced.

### Key Entities

- **Source file**: a REP file loaded into a plot, with its path, import answers and Watch setting.
- **Source link**: ties an item to a source file and to the item's name in that file.

### Out of Scope

- Reloading after a plot has been saved and reopened as a DPF file.
- Files other than REP, and Debrief Lite.
- Comparing old and new data, or merging hand edits with the new file.

## Success Criteria

- **SC-001**: After a rerun, the analyst gets an updated, formatted plot in at most 3 clicks, against setting up the display again today.
- **SC-002**: Reloading an unchanged file leaves the saved DPF identical, apart from times of saving.
- **SC-003**: After 20 reloads of a file, the plot holds the same number of items as after the first.
- **SC-004**: 100 writes in quick succession cause exactly one automatic reload.
- **SC-005**: A failed reload leaves the saved DPF identical.

## Decisions

- **2026-12-23, Ian Mayo**: edits made in Debrief to imported data, such as dragged positions, a trimmed track or a track split into legs, are replaced by the file's data on reload, and the confirmation warns about it (FR-008). Refusing to reload edited tracks was considered and not chosen.

- **2026-12-23, Ian Mayo**: Reload doesn't carry over into a saved plot. Once a plot is a DPF file, analysts don't expect it to follow the REP file. This drops the part of AEUK's R8 that saved each item's source in the DPF file (FR-012).

- **2026-12-23, Ian Mayo**: Reload and Watch file go in the right-click menu only. This drops the plot menu in AEUK's R1 (FR-001). A REP file can also ask to be watched, through the settings lines in spec 006 (FR-021).

## Implementation Notes

The full design, with diagrams, is in [design.md](./design.md).

Checked against `develop` at 58cd1b4c. **VERIFIED** means read in the code; **PROPOSED** is a design suggestion.

- **VERIFIED** Loading a file again today appends to the existing tracks (`TrackWrapper.append`, `ImportReplay.processReplayFix`), so Reload can't be a plain re-import.
- **VERIFIED** `ImportReplay` finds host tracks through its `Layers`. Importing a sensor-only file into an empty `Layers` would find no hosts, so the scratch copy needs stand-in host tracks.
- **VERIFIED** `ImportReplay` asks for import mode and frequency through a static `ToolParent`, and `PlotEditor.loadThisStream` opens the sensor dialogs. Both need a route that supplies stored answers. `importRep` also shows the import-problems dialog itself, which FR-017 forbids.
- **VERIFIED** `ImportReplay` adds formatters (`INewItemListener`, from `;FORMAT_` lines) to the `Layers`. A reload must not add them a second time.
- **VERIFIED** `Layers.findLayer` ignores case at the top level, so FR-002 needs its own exact match.
- **VERIFIED** Label, symbol and arrow intervals are saved in DPF files only for planning tracks (`CompositeTrackHandler`), so a plot opened from a DPF file and then given a REP file may not have them (FR-004).
- **VERIFIED** The undo context belongs to the plot editor (`CorePlotEditor.getUndoContext`). Eclipse can clear a whole context, not entries for one item, hence FR-014. This replaces the issue's note about clearing the history "for the affected items".
- **PROPOSED** Three steps: import into a scratch `Layers`; work out a list of changes, with every check that can refuse the reload; then apply it on the UI thread inside one update. Steps one and two don't touch the plot, which gives FR-013.
- **PROPOSED** Keep the existing wrapper objects and swap their data, so that the tote and XY plots keep valid references. Fire one `fireExtended` at the end.
- **PROPOSED** Hold source links in one in-memory registry per plot editor, rather than a new property on `PlainWrapper`. `Layer` classes such as `BaseLayer` don't extend `PlainWrapper`, and no DPF handler needs to change.
- **PROPOSED** Keep the scratch import and merge in `org.mwc.debrief.legacy`, with no Eclipse dependency, so they can be unit tested. The menu, dialogs and `WatchService` go in `org.mwc.debrief.core`. Back the watch up with a check of size and time, because network drives don't always send change events.

### Suggested order

1. Source registry, in memory.
2. Import with stored answers and no dialogs.
3. Change list and merge, with unit tests.
4. Menu, confirmation, tote, XY plot and time handling. This completes Phase 1.
5. Watch file.

## Verification

| What | How | Covers |
|---|---|---|
| Moved positions, added and removed items, kept formatting | Unit test, `org.mwc.debrief.legacy/test` | FR-002 to FR-007 |
| Sensor-only file, renamed sensor, renamed track, two files feeding one track | Unit test | FR-002, FR-007, FR-011 |
| Unchanged file reloaded 20 times; missing, empty and unreadable files | Unit test comparing DPF output | FR-013, SC-002, SC-003, SC-005 |
| DPF saved after loading a REP file holds no source details; Reload isn't offered once it is reopened | Unit test, and SWTBot | FR-012 |
| Stable-file check with a fake clock | Unit test | FR-017, SC-004 |
| Reload from the menu with the tote and an XY plot open | SWTBot, `org.mwc.debrief.ui.test`, or a driven check | FR-001, FR-009, FR-010, FR-014 to FR-016 |
| `watch_file` line: true, false, wrong value, file with no data, line missing after a rerun, turned off by hand and then reloaded | Unit test | FR-021 |
| Watch file on Windows, local disk and network share | GUI check script, `docs/testing/gui-checks/` | FR-017 to FR-019 |

A driven check is explained in [003](../003-xy-plot-follow/spec.md#verification).

**Size**: M to L for Phase 1 (the issue said M, before the sensor, import-answer and multi-file cases were found), S to M for Phase 2
