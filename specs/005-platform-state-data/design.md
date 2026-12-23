# Design: Pitch and Other Platform State Values

**Spec**: [spec.md](./spec.md) | **Issue**: [#1415](https://github.com/debrief/debrief/issues/1415) | **Date**: 2026-12-23

Code facts were read on `develop` at 58cd1b4c. Class and method names marked *new* are proposals.

## Strategy in brief

Give tracks the measured-data store that sensors already have, and put a small class, `PlatformStates`, in front of it. The importer, DPF handlers, tote and XY plot all go through that class, so the rules for merging, holding and interpolating exist once. The stored data and its DPF format are existing ones.

## How it works today

| Fact | Code | Consequence |
|---|---|---|
| Only sensors hold measured data | `SensorWrapper implements AdditionalProvider` | Tracks need it too |
| `DataFolder` and `TimeSeriesDatasetDouble` hold named, timed values with units, and have DPF handlers | `Extensions.Measurements`, `DataFolderHandler` | Reuse both |
| A dataset's arrays are fixed when it is made | `TimeSeriesDatasetDouble` constructor | Merging makes a new dataset |
| The Outline adds a measured-data node to every provider, even an empty one | `ViewContentProvider.getChildren()` | Needs a guard, or every track gains an empty node |
| Tote rows are loaded once, from an extension point | `ToteView.init()` | Rows for state values must be added as tracks change |
| XY values are worked out at the times of positions | `ShowTimeVariablePlot3.getDataSeries()` | Readings between positions would be missed |
| An unknown element stops a DPF file from loading | `MWCXMLReader` throws "handler not found" | See Compatibility |
| Lite never registers the measured-data handlers | `setExportHelper` is called only by `DebriefPlugin` | Track handlers must not depend on it |

## Structure

```mermaid
classDiagram
    class LightweightTrackWrapper {
        -AdditionalData additionalData
        +getAdditionalData() AdditionalData
    }
    class TrackWrapper {
        +getInterpolatePoints() boolean
    }
    class AdditionalProvider {
        <<interface>>
        +getAdditionalData() AdditionalData
    }
    class SensorWrapper
    class PlatformStates {
        <<new>>
        +of(AdditionalProvider) PlatformStates
        +keys() List~StateKey~
        +merge(StateKey, readings) MergeResult
        +valueAt(StateKey, time, interpolate) double
        +readings(StateKey, period) List~Reading~
    }
    class StateKey {
        <<new record>>
        +String name
        +String units
        +title() String
    }
    class DataFolder
    class TimeSeriesDatasetDouble {
        +getUnits() String
        +getIndices() Iterator
        +getValues() Iterator
    }
    class ImportState {
        <<new>>
        +getYourType() String
        +readThisLine(line) StateLine
    }
    class StateLine {
        <<new record>>
        +HiResDate time
        +String trackName
        +List~StateValue~ values
        +List~String~ faults
    }
    class ImportReplay {
        -PendingStates pending
    }
    class StateCalc {
        <<new>>
        -StateKey key
        +calculate(primary, secondary, time) double
        +update(primary, secondary, time) String
    }
    class StateDataset {
        <<new>>
        +build(key, tracks, period) TimeSeriesCollection
    }
    class ToteView
    class CalculationCatalogue

    AdditionalProvider <|.. LightweightTrackWrapper
    AdditionalProvider <|.. SensorWrapper
    LightweightTrackWrapper <|-- TrackWrapper
    PlatformStates ..> AdditionalProvider : reads and writes
    PlatformStates ..> DataFolder : folder "State"
    DataFolder o-- TimeSeriesDatasetDouble
    PlatformStates ..> StateKey
    ImportState ..> StateLine : returns
    ImportReplay ..> ImportState
    ImportReplay ..> PlatformStates : merges after last line
    StateCalc ..> PlatformStates : value now
    StateDataset ..> PlatformStates : all readings
    ToteView ..> StateCalc : one row per key
    CalculationCatalogue ..> StateCalc : one choice per key
```

| Class | Responsibility | Where |
|---|---|---|
| `PlatformStates` | All rules about readings: sort, merge, units clash, hold, interpolate | `org.mwc.debrief.legacy`, `Wrappers.Extensions` |
| `ImportState` | Turns one line into values and faults. Keeps nothing between lines | legacy, `ReaderWriter.Replay` |
| `StateCalc` | A `toteCalculation` for one name and units | legacy, `Tools.Tote.Calculations` |
| `StateDataset` | XY series at the readings' own times | legacy, beside `ShowTimeVariablePlot3` |

`PlatformStates` finds the `DataFolder` named "State" inside the track's `AdditionalData`. It mustn't subclass `DataFolder`, because `AdditionalData.getThisType` compares classes exactly.

## Behaviour

### Import

```mermaid
sequenceDiagram
    participant I as ImportReplay
    participant S as ImportState
    participant Q as PendingStates
    participant P as ImportProblems
    participant T as Track
    participant PS as PlatformStates

    loop each line
        I->>S: readThisLine(a STATE line)
        S-->>I: StateLine: values, faults
        I->>P: add each fault, with its line number
        I->>Q: keep values, with their line number
    end
    Note over I: all positions are now loaded
    loop each track name
        I->>T: getLayerFor(name)
        alt no such track
            I->>P: "12 state lines not loaded: track X isn't in the plot"
        else found, full or in a layer
            I->>PS: merge(key, readings)
            PS->>PS: sort, later line wins, drop unit clashes
            PS->>T: store new dataset in "State"
            PS-->>I: clashes
            I->>P: add each clash
        end
    end
```

The readings waiting to be stored belong to the `ImportReplay` instance and are cleared at the start of each import, as `_pendingSensors` and `_missingHosts` are now. The line importers themselves are static and shared, so they must not hold data. The missing-track message reuses `noteMissingHost`.

### Tote and XY plot

```mermaid
sequenceDiagram
    actor Analyst
    participant TV as ToteView
    participant C as StateCalc
    participant PS as PlatformStates
    participant XY as XY plot
    participant D as StateDataset

    Note over TV: tracks on the tote change
    TV->>PS: keys() for each track
    TV->>TV: rebuild state rows, one per distinct key
    Analyst->>TV: steps time
    TV->>C: update(fix, other, time)
    C->>C: fix.getTrackWrapper()
    C->>PS: valueAt(key, time, track interpolates?)
    PS-->>C: value, or NaN outside the readings
    C-->>TV: "-2.5", or blank

    Analyst->>XY: View XY plot, pitch (degs)
    XY->>D: build(key, tracks, period)
    D->>PS: readings(key, period)
    PS-->>D: times and values
    D-->>XY: one series per track
```

### Rules worth stating

- **Which track?** `toteCalculation` is given positions, not tracks, so `StateCalc` uses `FixWrapper.getTrackWrapper()`. This also works for interpolated positions, which are given their track when made. The tote already swaps primary and secondary, so the first argument is always the column's own track.
- **Value at a time.** A search for the last reading at or before the time. `getIndexNearestTo` isn't used, because it returns the reading at or *after* it.
- **Number format.** Show up to three decimals, with `DecimalFormatSymbols(Locale.UK)`. Parsing uses `Double.parseDouble`, then rejects `NaN` and infinity, which it would accept.
- **Tote rows.** `ToteView` keeps its fixed list and adds a second list of state rows, rebuilt in `tracksUpdated`. This must happen before `redoTableAfterTrackChanges`, which colours the rows. A file loaded later triggers it too, because `PlotEditor` fires a track change after new data.
- **Empty store.** `LightweightTrackWrapper.getAdditionalData()` is created when first needed, and `ViewContentProvider` skips the node for a **track** with no data. Sensors keep today's behaviour.
- **Copy, paste and delete** work through the track, since the store is part of it and is serialisable. Merging tracks into a new track needs one extra step, to carry the values over.

## Saved file

```xml
<track Name="NELSON" ...>
  <AdditionalData>
    <DataFolder Name="State">
      <TimeSeriesDouble Name="pitch" Units="degs">
        <Item Index="818744400000" Value="-2.5"/>
      </TimeSeriesDouble>
    </DataFolder>
  </AdditionalData>
  ...
```

This is the layout used under sensors. `TrackHandler` (and so `CompositeTrackHandler`) and `LightweightTrackHandler` read and write it by calling `DataFolderHandler` directly, so it works in Lite. `Index` is the time in milliseconds.

### Compatibility

| Case | Result |
|---|---|
| New Debrief opens an old plot | No change |
| Plot with no state values, opened in any version | No change, as nothing extra is written |
| Plot **with** state values, opened in an earlier Debrief | **The file fails to load**, because earlier versions reject an unknown element under a track. Tested on the released 3.2.0 and 3.1.46 code: the track is lost too |
| REP file with `;STATE:` lines, opened in an earlier Debrief | Loads. Each line is skipped, and reported by versions that list import problems |

**Decision (23 December 2026)**: write `<AdditionalData>` under a track only if that track has at least one state reading. An empty "State" folder, or a series with no readings, writes nothing. A plot shared with someone on an earlier version is therefore a problem only if it holds state values. The release notes and manual say so.

The handlers check `PlatformStates` for readings before creating the element. Tests save a track that never had readings, and one whose readings have all been deleted, and check that neither file contains `<AdditionalData>` under the track.

## Alternatives considered

| Option | Why not |
|---|---|
| Hold all readings as text in one attribute on the track. Earlier versions ignore unknown attributes, so the plot would open there | A second format to write and maintain, XML that is hard to read, and saving in the earlier version would drop the values without warning |
| Add pitch to the position line or to `FixWrapper` | Rejected in the issue: every new value would change the core format |
| A new store and DPF element, separate from measured data | Repeats code that exists, and has the same compatibility limit |
| Follow `Core_TA_Handler`, using the `RepReader` extension point | Absent from Lite, holds data in a shared static object, doesn't sort, and adds duplicates when a file is loaded twice |
| Work out XY values at position times, like other calculations | Misses readings between positions |

## Risks

| Risk | Answer |
|---|---|
| Making every track an `AdditionalProvider` affects code that checks for it | Only `ViewContentProvider` checks for the interface today. A test confirms that the Outline is unchanged for ordinary tracks |
| Many names make the tote long | Accept for now. Rows appear only for tracks on the tote |
| Large files | Merge once per series after loading, not once per line |

## Build plan

| Step | Delivers | Proof |
|---|---|---|
| 1 | Store, `PlatformStates`, DPF, Outline guard | Unit tests for the rules; round trip in legacy and Lite; sample files unchanged |
| 2 | `ImportState` and problem reports | Unit test for each example and fault |
| 3 | XY plot | Unit test: points equal readings |
| 4 | Tote rows, manual, release note | SWTBot, extending `ToteTest` |

Steps 1 and 2 can be one pull request, and steps 3 and 4 a second.

## With the other two features

- If [003](../003-xy-plot-follow/design.md) is built first, state values join its `CalculationCatalogue`, and `RecipeBinder` uses `StateDataset` for keys that start with `state:`. If not, `XYPlotGeneratorButtons` adds them to its own list, and the change is made when 003 is built.
- [004](../004-reload-rep-file/design.md) replaces the values that came from the reloaded file.

**Suggested order across the three: 003, then 005, then 004.** 003 is the smallest and gives 005 its place in the XY plot. 004 is the largest, and reloads whatever the track holds by then.
