# Design: XY Plot Follows the Open Plot

**Spec**: [spec.md](./spec.md) | **Issue**: [#4516](https://github.com/debrief/debrief/issues/4516) | **Date**: 2026-12-23

Code facts were read on `develop` at 58cd1b4c. Class and method names marked *new* are proposals.

## Strategy in brief

Today an XY plot is built from **objects**: the tracks the analyst selected, their `Layers`, and a fixed period. The design describes it by **names** instead, in a small "recipe". Following another plot is then the same operation as making a new graph: bind the recipe to that plot's data. New plots, followed plots and restored plots all go through one path.

## How it works today

| Step | Code | Why it blocks following |
|---|---|---|
| Analyst picks tracks and a calculation | `XYPlotGeneratorButtons.generate()` | The `DatasetProvider` it makes captures `Layers`, `WatchableList` objects, start and end |
| View draws the graph | `XYPlotView.showPlot()`, `fillThePlot()` | Builds a whole new chart, so any formatting is lost if it is called again |
| Time marker follows the plot | `setupFiringChangesToChart()` | Attaches to whichever editor is active. The listener is never removed |
| View regains focus | `setFocus()` | Calls the method above again if there is no time listener, so simply detaching one would let it re-attach to the wrong plot |
| Plot closes | `editorListener.partClosed()` | Hides the view |
| Same graph made from a second plot | `showView` with the same secondary ID | Reuses the view and swaps the data, but the marker and closing stay with the first plot |
| Restart | `plugin.xml`, `restorable="false"` | It doesn't: the view isn't reopened, and its save and restore code never runs |

## Structure

```mermaid
classDiagram
    class XYPlotView {
        -PlotFollower follower
        -Action followOpenPlot
        -Action lockTimePeriod
        +showPlot(title, recipe, source)
        +showResult(PlotResult)
        +saveState(IMemento)
    }
    class PlotFollower {
        <<new>>
        -XYPlotRecipe recipe
        -PlotSource source
        -boolean following
        -TimePeriod lockedPeriod
        +attach(PlotSource)
        +detach()
        +partActivated(IWorkbenchPart)
        +partClosed(IWorkbenchPart)
    }
    class PlotSource {
        <<new>>
        +String plotName
        +Layers layers
        +TimeProvider time
        +TimePeriod period
        +fromEditor(IEditorPart) PlotSource
    }
    class XYPlotRecipe {
        <<new record>>
        +String calcKey
        +Map~String,String~ calcParams
        +String primaryName
        +List~String~ secondaryNames
        +toMemento(IMemento)
        +fromMemento(IMemento) XYPlotRecipe
    }
    class RecipeBinder {
        <<new>>
        +bind(recipe, layers, period) PlotResult
    }
    class PlotResult {
        <<new record>>
        +AbstractSeriesDataset dataset
        +List~String~ missing
        +List~String~ ambiguous
    }
    class CalculationCatalogue {
        <<new>>
        +all() List~CalculationHolder~
        +find(calcKey, calcParams) CalculationHolder
    }
    class XYPlotGeneratorButtons
    class ShowTimeVariablePlot3 {
        +getDataSeries(...) AbstractSeriesDataset
    }

    XYPlotView *-- PlotFollower
    PlotFollower o-- XYPlotRecipe
    PlotFollower o-- PlotSource
    PlotFollower ..> RecipeBinder : rebuilds with
    RecipeBinder ..> CalculationCatalogue : looks up calculation
    RecipeBinder ..> ShowTimeVariablePlot3 : calculates with
    RecipeBinder ..> PlotResult : returns
    XYPlotGeneratorButtons ..> XYPlotRecipe : creates
    XYPlotGeneratorButtons ..> CalculationCatalogue : offers choices from
```

| Class | Responsibility | Where |
|---|---|---|
| `XYPlotRecipe` | What to draw, as names and strings only | `org.mwc.cmap.xyplot`, no SWT |
| `CalculationCatalogue` | The one list of calculations, each with a stable key such as `range`. Takes over the list in the `XYPlotGeneratorButtons` constructor | same |
| `RecipeBinder` | Finds tracks by exact name, works out the period, calls the existing calculation | same |
| `PlotSource` | What the view needs from one plot editor | same, thin SWT-free holder |
| `PlotFollower` | Owns **every** listener on the source plot, and moves them together | same |
| `XYPlotView` | Draws, and owns the toolbar | existing |

`DatasetProvider` is gone: `RecipeBinder` replaced its only implementation, and `regenerateData()` calls it directly.

## Behaviour

### Switching tabs

```mermaid
sequenceDiagram
    actor Analyst
    participant WB as Eclipse part service
    participant F as PlotFollower
    participant S as PlotSource
    participant B as RecipeBinder
    participant V as XYPlotView

    Analyst->>WB: activates run_02.rep
    WB->>F: partActivated(editor)
    alt not following, not a plot, or already the source
        F-->>WB: ignore
    else a different plot
        F->>S: fromEditor(editor)
        S-->>F: layers, time, period
        F->>F: detach() from run_01.rep
        F->>F: attach(source): time, data and close
        F->>B: bind(recipe, layers, locked or source period)
        B->>B: match names, note missing and ambiguous
        B-->>F: PlotResult
        F->>V: showResult(result)
        V->>V: swap dataset, series colours, legend
        V->>V: restore or fit the time axis
        V->>V: set title and subtitle
    end
```

### What the view is tied to

```mermaid
stateDiagram-v2
    [*] --> Tied: graph created
    [*] --> Static: restored, not following
    [*] --> Waiting: restored while following
    Tied --> Following: Follow on
    Following --> Tied: Follow off, plot still open
    Following --> Following: another plot activated
    Following --> Waiting: followed plot closes
    Waiting --> Following: a plot is activated
    Waiting --> Static: Follow off
    Tied --> Tied: same graph made from another plot
    Tied --> [*]: its plot closes, view hides
    Static --> Following: Follow on
    Static --> [*]: closed by the analyst
```

`Static` keeps the last graph and has no listeners.

### Rules worth stating

- **Name matching.** Search the top level first, then inside layers, comparing with `equals`. One match binds. More than one at the same level is ambiguous. `Layers.findLayer` isn't used: it ignores case at the top level, returns the first match, and skips layers of more than 1,000 items.
- **Period.** Unlocked: the editor's `TimeControlPreferences` slider range if set, otherwise its `TimeProvider.getPeriod()`. The slider range is empty until the analyst first moves the slider. The existing trimming to the primary track then applies, moved from `XYPlotGeneratorButtons.run()` into `RecipeBinder`. Locked: the window of the time axis at the moment of locking, for both the axis and the calculation.
- **Redraw without a new chart.** `showResult` calls `setDataset` on the existing plot, which keeps formatting. Two things that `fillThePlot` sets once must be redone: the colour of each series, and the legend, which is only created if there is more than one series.
- **Crosshair.** Clear it in `showResult`. Its text is drawn late today, so it would otherwise show a value from the last run.
- **Making a graph in a view that is already open.** `showPlot` calls `attach` with the new source, so the data, marker and closing move together.
- **Unlocked axis.** Call `setAutoRange(true)`, because zooming by hand turns it off.
- **Title.** The part name and chart title gain the plot name. The secondary view ID stays as it is.

## Saving and restoring

Remove `restorable="false"` from the view in `plugin.xml`. Eclipse then calls the existing `saveState` and `init`, and `createPartControl` calls `restorePreviousPlot`. Building it showed that more was needed:

- `CorePlugin` closed every XY plot as Debrief shut down. That listener is gone.
- The bundle had no `Bundle-ActivationPolicy: lazy`, so its activator never ran and it had no state location.
- A graph that isn't following must not close with its plot while Debrief shuts down.
- **The lines can't go in the workbench's memento.** Eclipse keeps a view's memento as one XML attribute, and Java 25 refuses to read one of more than 100,000 escaped characters. A graph with a few hundred points is bigger. Eclipse then starts with its default layout, and the user loses every open plot and view. So `XYPlotStateFiles` writes the settings and the lines to two files in the plugin's state location, and the memento holds only their ID. The files are deleted when the graph is closed.

```mermaid
sequenceDiagram
    participant E as Eclipse
    participant V as XYPlotView
    participant R as XYPlotRecipe
    participant F as PlotFollower

    Note over E,V: Closing Debrief
    E->>V: saveState(memento)
    V->>V: write lines, formatting, toggles, locked period to files
    V->>R: toMemento(settings)
    V->>E: only the files' ID in the memento
    Note over E,V: Starting Debrief
    E->>V: init(memento), createPartControl()
    V->>V: read lines and formatting
    alt can't be read
        V->>E: log, and hide the view
    else was following
        V->>R: fromMemento(settings)
        V->>F: start in Waiting
        F->>E: is a plot already active?
        E-->>F: its editor, if so
        F->>V: rebuild from it
    else was not following
        V->>V: stay Static, subtitle says saved copy
    end
```

- **New values in the settings file**: `FollowOpenPlot`, `LockTimePeriod`, `LockedStart`, `LockedEnd`, `CalcKey`, one child per calculation parameter, `PrimaryName`, and one child per secondary name. A graph with no `CalcKey` is a sensor range plot, so both toggles are disabled.
- **Ask for the active plot as well as listening.** Eclipse may activate the plot before it creates this view, so waiting for the next `partActivated` could miss it.
- **Don't let `setFocus` attach.** Today it attaches to whichever plot is active, which would tie a saved copy to the wrong plot.
- **Existing formatting code.** Check each saved property against FR-011. `saveState` doesn't store the legend or *Grow times* today.

## Alternatives considered

| Option | Why not |
|---|---|
| Swap the track objects inside the present provider | Still needs name matching, and leaves the provider holding objects from a plot that may close |
| Tie a restored graph to its old plot again | The plot may not be open, or its file may have changed, and the lines would change with nothing to say so. Follow open plot does this openly |
| Call `showPlot` again on each switch | Loses formatting and leaks listeners |
| Take the period from the Time Controller view | It hears of the switch in an undefined order, so could still hold the last plot's period |

## Risks

| Risk | Answer |
|---|---|
| The shared `toteCalculation` objects hold state (Doppler frequency and speed of sound) | The catalogue returns a new calculation for each recipe, set from `calcParams` |
| Slow redraw while tabbing quickly through large plots | Queue the rebuild with `asyncExec`, and drop it if the source has changed since |
| The restore code hasn't run since at least 2014 | Its own step, with a restart checked in the running app |
| Large graphs make the saved workbench state large, and startup slow | Each graph has its own compressed file. Two lines of 10,000 points take 0.3 s to write and 0.4 s to read |
| Changing how new plots are made breaks them | Step 1 below has no visible change, and compares new and old datasets in a test |

## Build plan

| Step | Delivers | Proof |
|---|---|---|
| 1 | Recipe, catalogue and binder. New plots use them | Unit test: the same dataset as the present code for each calculation |
| 2 | `PlotFollower` takes over the time, data and close listeners. Follow still off | SWTBot: close behaviour as before. Unit test: no listeners after detach |
| 3 | Follow toggle, titles, missing-track text | SWTBot: two plots. Driven check: copied graph values |
| 4 | Lock toggle | SWTBot, or a driven check: axis limits |
| 5 | Restoring after a restart, manual | Unit test: memento round trip. Driven check: restart, and formatting |

All five steps are in one pull request, because steps 2 to 5 change the same parts of `XYPlotView`.

## With the other two features

- [005](../005-platform-state-data/design.md) adds its values to `CalculationCatalogue`, with keys such as `state:pitch|degs`, so they can be followed with no extra work.
- [004](../004-reload-rep-file/design.md) keeps track objects alive, so a graph refreshes through its data listener whether or not it is following.
