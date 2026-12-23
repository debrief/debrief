# Feature Specification: XY Plot Follows the Open Plot

**Issue**: [#4516](https://github.com/debrief/debrief/issues/4516)
**Created**: 2026-12-23
**Status**: Requirements endorsed by AEUK (December 2026); built, for Debrief 3.3.0
**Input**: "When I swap between REP file tabs it would be useful if the XY plot updated to show the new data." Each simulation run is open in its own tab, and each run holds the same named tracks.

R-numbers in brackets are the requirements in the issue that AEUK endorsed. Requirements marked *(added)* come from checking the code, and fill a gap the issue left.

## User Scenarios & Testing

### User Story 1 - Compare runs by switching tabs (Priority: P1)

As an analyst with several simulation runs open, I switch plot tabs and the XY plot redraws the same calculation, for the same named tracks, from the run I am looking at.

**Why this priority**: It is the original request. Without it, the analyst recreates the graph for every run.

**Independent Test**: Open two plots that hold the same track names, create a range plot from the first, turn on Follow open plot, and switch tabs.

**Acceptance Scenarios**:

1. **Given** a range plot of NELSON and COLLINGWOOD made from `run_01.rep`, with Follow open plot on, **When** the analyst activates `run_02.rep`, **Then** the graph shows range from the positions in `run_02.rep` and the title names `run_02.rep`.
2. **Given** the same graph with Follow open plot off, **When** the analyst activates `run_02.rep`, **Then** nothing in the graph changes.
3. **Given** Follow open plot is on, **When** the analyst moves the time slider in `run_02.rep`, **Then** the graph's time marker follows it, and the slider of `run_01.rep` no longer moves it.
4. **Given** Follow open plot is on, **When** the analyst closes `run_01.rep`, **Then** the XY plot stays open.

### User Story 2 - Know what is missing (Priority: P2)

As an analyst, I can see when the run on screen doesn't hold a track the graph needs, so I never read an old or partial graph as if it were complete.

**Why this priority**: A graph that silently omits a track, or keeps the last run's data, gives a wrong result.

**Independent Test**: Switch to a plot that lacks a secondary track, then to one that lacks the primary.

**Acceptance Scenarios**:

1. **Given** Follow open plot is on, **When** the new plot has no COLLINGWOOD, **Then** its series is left out and the subtitle reads "No COLLINGWOOD in run_07.rep".
2. **Given** a relative calculation, **When** the new plot lacks the primary track, **Then** the graph is cleared and the subtitle names the missing primary.
3. **Given** a cleared graph, **When** the analyst activates a plot that has the tracks, **Then** the full graph returns.

### User Story 3 - Compare over the same period (Priority: P2)

As an analyst, I lock the time axis, so that each run is drawn over the same period.

**Independent Test**: Zoom to a period, turn on Lock time period, switch tabs, and compare the axis limits.

**Acceptance Scenarios**:

1. **Given** Lock time period is on, **When** the graph is rebuilt from another plot, **Then** the time axis keeps the same start and end, to the millisecond.
2. **Given** Lock time period is off, **When** the graph is rebuilt, **Then** the time axis fits the new plot's data.

### User Story 4 - Carry on after a restart (Priority: P3)

As an analyst, I restart Debrief and find my XY plots where I left them, with the ones that were following still following.

**Independent Test**: Leave open one graph that follows and one that doesn't, change their formatting, restart, and switch tabs.

**Acceptance Scenarios**:

1. **Given** a graph with Follow open plot and Lock time period on at exit, **When** Debrief restarts with a plot open, **Then** both toggles are on, and the graph is rebuilt from that plot over the locked period.
2. **Given** a graph with Follow open plot off at exit, **When** Debrief restarts, **Then** it shows the same lines and formatting as before, and its subtitle says that it is a saved copy.
3. **Given** that saved copy, **When** the analyst turns on Follow open plot, **Then** it is rebuilt from the active plot.

### Edge Cases

- **Same name twice**: a plot can hold a track and a track in a layer with the same name. The top-level track is used. If the name still matches more than one item, the item is treated as missing, and the subtitle says the name is ambiguous.
- **Locked period outside the new run's data**: the axis stays locked, the graph is empty, and the subtitle says "No data in the locked period".
- **Hi-res time mode** gives a numeric time axis; locking applies to it too.
- **Rapid tab switching**: only the last activated plot is drawn.
- **Doppler plots**: the frequency and speed of sound entered in the wizard are reused. The wizard doesn't open again.
- **A plot with no time period**, for example one with no dated data, is treated as having no matching data.
- **A track that is hidden** still has its line drawn, as in XY plots today. Follow open plot doesn't change that.
- **The crosshair**: its text belongs to a point in the last run, so it is cleared on every rebuild.
- **The same graph made again from a second plot** reuses the open view. The view becomes tied to the second plot in full. Today it shows the second plot's data, but its time marker and closing still belong to the first.
- **Restart with no plot open**: a following graph shows its last lines until a plot is activated.
- **Saved graph can't be read**, for example after an upgrade: the view closes and the error is logged. Debrief starts normally, with no dialog.
- **XY plot closed by hand** before the restart: it stays closed.
- **Data edited in the followed plot** updates the graph if "listen for data changes" is on, as today.

## Requirements

### Functional Requirements

- **FR-001** [R1]: The XY plot toolbar MUST have a "Follow open plot" toggle, off by default. With it off, behaviour MUST be as today, apart from the reused view described under Edge Cases, including closing with the plot it was made from.
- **FR-002** [R2]: With it on, activating another plot editor MUST rebuild the graph with the same calculation, the same primary and the same secondary tracks. Names MUST match exactly, including case.
- **FR-003** [R3]: A secondary track that is missing MUST be left out and named in the subtitle. If the primary of a relative calculation is missing, the graph MUST be cleared and the subtitle MUST say why.
- **FR-004** [R4]: The title MUST name the plot the data came from, for example "Range vs Time plot (run_07.rep)". A title the analyst has typed MUST NOT be overwritten; the plot name then goes in the subtitle.
- **FR-005** [R5]: The toolbar MUST have a "Lock time period" toggle, off by default. When on, the time axis MUST keep its start and end on every rebuild, and data MUST be calculated for that window.
- **FR-006** *(added)*: When unlocked, the calculation period MUST come from the newly activated plot, by the same rules as a new XY plot (the Time Controller period, trimmed to the primary track).
- **FR-007** [R6]: With Follow open plot on, closing any plot MUST NOT close the XY plot. If the followed plot closes, the last graph stays until another plot is activated.
- **FR-008** *(added)*: If Follow open plot is turned off, the XY plot MUST become tied to the plot it currently shows. If that plot has closed, the graph stays as a static copy.
- **FR-009** [R7]: Activating a view, or an editor that isn't a plot, MUST change nothing.
- **FR-010** *(added)*: The time marker, the data-change listeners and the close behaviour MUST move to the followed plot together. No listener may remain on the previous plot.
- **FR-011** *(added)*: Fonts, titles, label format, axis orientation, symbol, legend, *Grow times* and fixed duration settings of the graph MUST survive a rebuild.
- **FR-012** [R8]: XY plots that are open when Debrief closes MUST reopen when it restarts, with their lines, the formatting listed in FR-011, both toggles, the locked period and what is needed to rebuild (calculation, its parameters, track names).
- **FR-013** *(added)*: The toggle MUST be disabled for sensor range plots, which can't be rebuilt. They reopen after a restart as saved copies.
- **FR-015** *(added)*: A restored graph that was following MUST rebuild from the active plot, or from the first one activated. One that wasn't MUST stay as a saved copy, say so in its subtitle, and not close with any plot.
- **FR-014** [R-doc]: The user manual MUST describe both toggles, and what happens to XY plots after a restart.

### Key Entities

- **Plot recipe**: the calculation and its parameters, whether it is relative, the primary name, the ordered secondary names, and the locked period if there is one. It holds names, never track objects.

### Out of Scope

- Overlaying several runs on one graph.
- Aligning runs that start at different times. Locking uses absolute time.
- Cross-section plots, and Debrief Lite.

## Success Criteria

- **SC-001**: With 10 runs of the same tracks open, the analyst sees the graph for every run by activating each tab once, with no menu or dialog.
- **SC-002**: For each run, the followed graph's data points are identical to those of an XY plot made afresh from that run over the same period.
- **SC-003**: After 50 tab switches, each plot that isn't followed has no listener left by the XY plot.
- **SC-004**: With both toggles off, all existing XY plot tests pass unchanged.

## Decisions

- **2026-12-23, Ian Mayo**: XY plots reopen after a restart (User Story 4, FR-012, FR-015). They don't today: the view has code to save and restore itself, but `org.mwc.cmap.xyplot/plugin.xml` has marked it `restorable="false"` since 2014. Leaving them as they are, and so dropping AEUK's R8, was considered and not chosen. This changes behaviour for every analyst who leaves an XY plot open, not only those who use Follow open plot.

**Made in this draft; say if you disagree**

- A restored graph that wasn't following is a copy of the last graph, not tied to its old plot (FR-015). That plot may not be open, or its file may have changed.

## Implementation Notes

The full design, with diagrams, is in [design.md](./design.md).

Checked against `develop` at 58cd1b4c. **VERIFIED** means read in the code; **PROPOSED** is a design suggestion.

- **VERIFIED** `XYPlotView.editorListener` has an empty `partActivated`, and `partClosed` hides the view. `XYPlotView.editor` is whichever editor was active when the chart was first set up.
- **VERIFIED** The `DatasetProvider` made in `XYPlotGeneratorButtons.createDatasetProvider` captures the `Layers`, the track objects and a fixed start and end time, so all three must be replaced.
- **VERIFIED** `setupFiringChangesToChart()` returns early once `_timeListener` is set, and nothing removes that listener, even in `dispose()`. FR-010 needs a detach step.
- **VERIFIED** XY plots aren't restored after a restart (`restorable="false"`). `XYPlotView.saveState` and `restorePreviousPlot` are never called. Seen in the running app too. `XYPlotStateXmlTest` covers reading and writing the lines, but the rest has not run since at least 2014, so treat it as untested.
- **VERIFIED in the running app** *Centre Window* without *Display fixed duration* blanks the graph for good at the next time step (`NullPointerException` in `StepperXYPlot.draw`). Following drives the same drawing code, so fix this first or leave that combination out of the checks.
- **VERIFIED in the running app** Three present faults can look like faults in this feature: *Data line width* has no effect, *Grow times* ends one step behind the Time Controller, and the crosshair's text is one click behind.
- **VERIFIED** `Layers.findLayer` ignores case at the top level, returns only the first match, and skips layers with more than 1,000 items, so it can't be used as it stands for FR-002.
- **VERIFIED** The view's secondary ID is the title without a file name (`page.showView(plotId, theTitle, ...)`). Making the same graph from a second plot therefore reuses the first view. Change the display name for FR-004, not the ID.
- **PROPOSED** Put the recipe and its name matching in a class with no SWT dependency, which builds a `DatasetProvider` from a recipe, a `Layers` and a period. `XYPlotGeneratorButtons` uses it for new plots too, which gives SC-002 by construction.
- **PROPOSED** Take the period from the activated editor's own `TimeControlPreferences` (slider start and end), not the Time Controller view: the order in which the two views hear of the activation isn't guaranteed.
- **PROPOSED** Identify the calculation by a stable key, not its display title. Store the recipe as plain memento strings and booleans, beside `DO_WATERFALL`, and leave the `XYPlotStateXml` allow-list alone.

### Suggested order

1. The recipe class, with new plots built through it (no visible change).
2. Follow open plot, with listener handover and missing-track messages.
3. Lock time period.
4. Restoring after a restart, then the manual.

## Verification

| What | How | Covers |
|---|---|---|
| Recipe rebuilt against a second `Layers`: all names, one missing, primary missing, wrong case, ambiguous name | Unit test, `org.mwc.cmap.xyplot/test` | FR-002, FR-003, SC-002 |
| Toggles disabled for sensor range plots | Unit test, or a driven check | FR-013 |
| Recipe, toggles and locked period through the memento; a memento that can't be read | Unit test beside `XYPlotStateXmlTest` | FR-012, FR-015 |
| Restart with a following graph, a graph that isn't following and a sensor range plot, all with changed formatting | Driven check, because a SWTBot test can't restart Debrief | FR-012, FR-013, FR-015 |
| Same graph made from a second plot: time marker and closing follow the second | Driven check | FR-001, FR-010 |
| Two plots, switch tabs, check title; close the first plot; toggle off | SWTBot, `org.mwc.debrief.ui.test` | FR-001, FR-004, FR-007 to FR-010 |
| Locked axis limits before and after a switch | SWTBot, or a driven check with screenshots | FR-005, FR-006 |
| Graph values after a switch match the newly active plot | Driven check: copy the graph as a text matrix, and compare it with a new graph made from that plot | FR-001, FR-002 |
| Formatting looks the same after a switch | Driven check: screenshots before and after | FR-011 |

**SWTBot or driven check.** Use SWTBot where the step is easy to script, because it then runs in CI on every later change. Where it isn't, Claude checks the running Linux build with the UI driver (`contribs/ui-driver/ng`), following the [UI map](../../docs/testing/ui-map/README.md), and records the steps and results in the pull request. A driven check proves the change once but doesn't guard against later breakage, so the rules behind it still need unit tests. For this feature, start with SWTBot for switching tabs, titles and closing, and don't spend long on it for axis limits.

**Size**: M, plus S for restoring after a restart
