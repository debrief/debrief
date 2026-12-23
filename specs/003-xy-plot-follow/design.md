# Design: XY Plot Follows the Open Plot

**Spec**: [spec.md](./spec.md) | **Issue**: [#4516](https://github.com/debrief/debrief/issues/4516) | **Date**: 2026-12-23

Code facts were read on `develop` at 58cd1b4c. Class and method names marked *new* are proposals.

## Strategy in brief

Today an XY plot is built from **objects**: the tracks the analyst selected, their `Layers`, and a fixed period. The design describes it by **names** instead, in a small "recipe". Following another plot is then the same operation as making a new graph: bind the recipe to that plot's data. New plots and followed plots go through one path.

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

`DatasetProvider` stays. `RecipeBinder` sits behind an implementation of it, so `regenerateData()` and cross-section plots are unaffected.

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
    Tied --> Following: Follow on
    Following --> Tied: Follow off, plot still open
    Following --> Following: another plot activated
    Following --> Waiting: followed plot closes
    Waiting --> Following: a plot is activated
    Waiting --> Static: Follow off
    Tied --> Tied: same graph made from another plot
    Tied --> [*]: its plot closes, view hides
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

## After a restart

Nothing is saved, because XY plots aren't restored: `plugin.xml` marks the view `restorable="false"`. If the [open question](./spec.md#open-question) is answered the other way, `XYPlotRecipe` already holds only names and strings, so it can be written to the view's memento along with the two toggles and the locked period. A restored view would then start in `Waiting` if it was following, and in `Static` if not.

## Alternatives considered

| Option | Why not |
|---|---|
| Swap the track objects inside the present provider | Still needs name matching, and leaves the provider holding objects from a plot that may close |
| Call `showPlot` again on each switch | Loses formatting and leaks listeners |
| Take the period from the Time Controller view | It hears of the switch in an undefined order, so could still hold the last plot's period |

## Risks

| Risk | Answer |
|---|---|
| The shared `toteCalculation` objects hold state (Doppler frequency and speed of sound) | The catalogue returns a new calculation for each recipe, set from `calcParams` |
| Slow redraw while tabbing quickly through large plots | Queue the rebuild with `asyncExec`, and drop it if the source has changed since |
| Changing how new plots are made breaks them | Step 1 below has no visible change, and compares new and old datasets in a test |

## Build plan

| Step | Delivers | Proof |
|---|---|---|
| 1 | Recipe, catalogue and binder. New plots use them | Unit test: the same dataset as the present code for each calculation |
| 2 | `PlotFollower` takes over the time, data and close listeners. Follow still off | SWTBot: close behaviour as before. Unit test: no listeners after detach |
| 3 | Follow toggle, titles, missing-track text | SWTBot: two plots. Driven check: copied graph values |
| 4 | Lock toggle | SWTBot, or a driven check: axis limits |
| 5 | Manual | Driven check of formatting after a switch |

Steps 1 and 2 can be one pull request, and steps 3 to 5 a second.

## With the other two features

- [005](../005-platform-state-data/design.md) adds its values to `CalculationCatalogue`, with keys such as `state:pitch|degs`, so they can be followed with no extra work.
- [004](../004-reload-rep-file/design.md) keeps track objects alive, so a graph refreshes through its data listener whether or not it is following.
