# Design: Reload a REP File

**Spec**: [spec.md](./spec.md) | **Issue**: [#1793](https://github.com/debrief/debrief/issues/1793) | **Date**: 2026-12-23

Code facts were read on `develop` at 58cd1b4c. Class and method names marked *new* are proposals.

## Strategy in brief

Reload runs in three stages: **read** the file into a scratch copy, **plan** the changes, then **apply** them. The plot isn't touched until the plan is complete, so any failure leaves it as it was. Applying the plan swaps data inside the existing track and sensor objects. The tote, XY plots and formatting therefore carry on working, because they still hold the same objects.

To know what belongs to a file, Debrief records it as the file is first loaded. That record lives in memory with the open plot, and isn't saved.

## How it works today

| Fact | Code | Consequence |
|---|---|---|
| Loading a file again adds to what is there | `processReplayFix()` finds the track by name and calls `addFix` | Reload can't be a second import into the plot |
| Nothing records which file an item came from | `ImportReplay`, `PlotEditor.loadThisStream()` | Needs a record at import |
| Import asks questions: mode, resampling, sensor host, name, range, offset, frequency | static `ToolParent` in `ImportReplay`; dialogs in `PlotEditor` | Answers must be kept, and supplied on reload |
| Import shows its own problems dialog | end of `importRep()` | Watch file needs a silent route |
| Line importers are static and shared, and some hold a `Layers` | `_coreImporters`, `_extensionImporters` | Two imports must never run at once |
| Sensor lines need their track to be present | `processSensorContactWrapper()` | A sensor-only file needs stand-in tracks in the scratch copy |
| Undo can restore a track's positions, sensors and solutions | `TrackWrapper.recordPositions()` | Can be reused to roll back if applying fails |

## Structure

```mermaid
classDiagram
    class RepSourceRegistry {
        <<new>>
        -List~RepSource~ sources
        +sourceFor(Editable) RepSource
        +record(RepSource, SourceLink)
    }
    class RepSource {
        <<new>>
        +Path path
        +ImportAnswers answers
        +boolean watched
        +List~SourceLink~ links
    }
    class SourceLink {
        <<new>>
        +Editable item
        +Kind kind
        +String nameInFile
        +String parentInFile
        +int order
    }
    class ImportAnswers {
        <<new>>
        +ImportSettings trackSettings
        +Map~String,SensorAnswers~ sensors
    }
    class ImportContext {
        <<new interface>>
        +settingsFor(track) ImportSettings
        +itemLoaded(SourceLink)
        +problemsFound(ImportProblems)
    }
    class DialogContext {
        <<new>>
    }
    class ReplayContext {
        <<new>>
    }
    class ImportReplay {
        -ImportContext context
        +importThis(name, stream, Layers)
    }
    class RepReloader {
        <<new>>
        +read(RepSource) ScratchImport
        +plan(RepSource, ScratchImport) ReloadPlan
        +apply(ReloadPlan) ReloadReport
    }
    class ReloadPlan {
        <<new>>
        +List~Change~ replace
        +List~Change~ add
        +List~Change~ remove
        +List~String~ refusals
    }
    class ReloadCommand {
        <<new>>
        +reload(RepSource, Mode)
    }
    class RepFileWatcher {
        <<new>>
        +watch(RepSource)
        +stop()
    }
    class PlotEditor

    PlotEditor *-- RepSourceRegistry
    PlotEditor *-- RepFileWatcher
    RepSourceRegistry *-- RepSource
    RepSource *-- SourceLink
    RepSource *-- ImportAnswers
    ImportReplay ..> ImportContext : asks and reports
    ImportContext <|.. DialogContext
    ImportContext <|.. ReplayContext
    ReplayContext ..> ImportAnswers : reuses
    ReloadCommand ..> RepReloader : runs
    RepFileWatcher ..> ReloadCommand : silent mode
    RepReloader ..> ImportReplay : scratch import
    RepReloader ..> ReloadPlan
```

| Class | Responsibility | Where |
|---|---|---|
| `RepSourceRegistry`, `RepSource`, `SourceLink` | Which item came from which file, under which name | `org.mwc.debrief.legacy` |
| `ImportContext` | One place where `ImportReplay` asks questions and reports. `DialogContext` behaves as today; `ReplayContext` answers from `ImportAnswers` and shows nothing | interface in legacy, `DialogContext` in core |
| `RepReloader` | Read, plan, apply. No Eclipse code, so it can be unit tested | legacy |
| `ReloadCommand` | Menu, confirmation, threads, undo history, messages | `org.mwc.debrief.core` |
| `RepFileWatcher` | Decides when a file has changed and settled | core |

## Behaviour

### First load: keeping a record

```mermaid
sequenceDiagram
    actor Analyst
    participant E as PlotEditor
    participant D as DialogContext
    participant I as ImportReplay
    participant R as RepSourceRegistry

    Analyst->>E: drops run.rep
    E->>R: new RepSource(run.rep)
    E->>I: importThis(file, plot Layers)
    I->>D: settingsFor(NELSON)
    D-->>Analyst: import mode dialog, if the preference is to ask
    D->>R: keep the answer
    loop each track, sensor or annotation
        I->>D: itemLoaded(link)
        D->>R: record(source, link)
    end
    E->>Analyst: sensor dialogs, as today
    E->>R: keep sensor answers and names in the file
```

### Reload

```mermaid
sequenceDiagram
    actor Analyst
    participant C as ReloadCommand
    participant X as RepReloader
    participant I as ImportReplay
    participant P as Plot Layers
    participant U as Undo history

    Analyst->>C: Reload run.rep
    C->>Analyst: Replaces edits, can't be undone. Continue?
    Analyst-->>C: yes
    rect rgb(235, 243, 250)
    Note over C,I: worker thread, plot not touched
    C->>X: read(source)
    X->>X: scratch Layers, stand-in tracks if needed
    X->>I: importThis(file, scratch) with ReplayContext
    I-->>X: items and problems
    end
    C->>X: plan(source, scratch)
    alt can't be read, no data, or refused
        X-->>C: reasons
        C-->>Analyst: error, plot unchanged
    else ready
        rect rgb(236, 247, 236)
        Note over C,P: UI thread
        C->>X: apply(plan)
        X->>P: suspend events, replace, add, remove
        X->>P: resume, fireExtended once
        Note over P: tote, XY plots, Outline and time period refresh
        X-->>C: report
        C->>U: clear this plot's history
        end
        C-->>Analyst: items removed, lines skipped
    end
```

### Menus

Right-click an item that came from a REP file, in the plot or in the Outline view. The menu has *Reload run.rep* and, below it, *Watch run.rep*, with a tick when it is on.

Watching belongs to the file, not to the item, so ticking it on one track turns it on for everything from that file. The status line says when watching starts and stops, and reports each reload. Watching stops if no items from the file are left in the plot, because there would be nothing to right-click to turn it off.

### Watch file (Phase 2)

```mermaid
stateDiagram-v2
    [*] --> Idle: Watch on
    Idle --> Settling: size or time changed
    Settling --> Settling: changed again, restart 2 s
    Settling --> Idle: file missing, keep watching
    Settling --> Ready: unchanged for 2 s
    Ready --> Ready: dialog open or drag in progress
    Ready --> Reloading: plot is free
    Reloading --> Idle: done or failed, status line updated
    Idle --> [*]: Watch off or plot closed
```

**Turning it on from the file.** If the settings lines from [006](../006-rep-display-settings/spec.md) are in Debrief by then, add a `watch_file` setting with the values `true` and `false`. `ImportReplay` hands it to `PlotEditor` with the other settings. The editor sets `watched` on the new `RepSource`, not on the plot, and starts the watcher. A reload ignores the line, as it ignores the display settings (FR-011 of 006). Earlier versions of Debrief skip `;;` lines without a warning.

Change events come from a `WatchService` on the folder, with a check of size and time every 2 seconds as a fallback for network drives. The settling logic is a plain class that is given a clock, so tests need no real files or waiting.

## Planning rules

| Item | Matched by | When applied |
|---|---|---|
| Track | Name in the file | Keep the `TrackWrapper` and its settings. Replace its segments with the new ones |
| Position | Time | Copy formatting from the old position. Otherwise use the track's intervals, then the import defaults |
| Sensor | Track, and sensor name in the file | Keep the `SensorWrapper` with its name, colour, offset and frequency. Replace its cuts |
| Solution, dynamic shapes, planning track | Parent and name | Keep the wrapper, replace the contents |
| Layer | Name | Keep it, and plan its contents |
| Annotation | Layer, type and name; by order if names repeat and the count is unchanged | Replace the object, copy its formatting |
| Narrative entry | Not matched | Replace the entries that came from this file |
| `;FORMAT_` lines | Not matched | Applied in the scratch copy, then replace this file's old formatters. They are never added twice |

**Refused, with nothing changed:** a track whose positions came from two files, or from this file and an opened DPF. The registry sees this when `itemLoaded` reports positions for a track that another source, or no source, created.

**Hand edits** need no detection. Moved positions, trims, splits and merged legs all sit in the segments that are replaced. A track the analyst deleted comes back, because the file still holds it.

**Order of applying:** tracks, then sensors and solutions, then layers and annotations, so hosts exist before what hangs from them. `sortOutRelativePositions()` then runs once per track, because TMA legs take their position from a host track.

## Threads and failure

- Read runs under a progress dialog on a worker thread, as loading does now (`busyCursorWhile`), or as a background job for Watch file. Plan and apply run on the UI thread.
- A single lock covers every REP import, because the line importers are shared.
- Before applying, take restorers (`recordPositions()` for tracks, plus the list of layers). If applying throws, run them in reverse, and report the failure. This is a safety net and isn't offered as Undo.

## Alternatives considered

| Option | Why not |
|---|---|
| Delete the old items, and import again into the plot | New objects break the tote, XY plots and TMA references, and a bad file loses the data |
| Save and restore formatting around a fresh import | Needs a list of every property. Any that is forgotten is lost silently |
| Put a "source" property on every item | Tracks, layers and annotations share no suitable base class, and the link would find its way into saved files and copies |

## Risks

| Risk | Answer |
|---|---|
| A property is held on segments, so is lost when they are replaced | Unit test: format everything, reload an unchanged file, compare the DPF output |
| Changing `ImportReplay`, the most used importer | Add `ImportContext` in its own pull request, with today's behaviour and existing tests unchanged |
| Copies and pastes of loaded items | They are new objects with no link, so they count as hand-added and stay |
| Memory for very large files, held twice during a reload | Drop the scratch copy as soon as the plan is applied |

## Build plan

| Step | Delivers | Proof |
|---|---|---|
| 1 | `ImportContext`, no visible change | Existing import tests |
| 2 | Registry and answers recorded at import | Unit test for each kind of item |
| 3 | `RepReloader` | Unit tests from the spec, most of the work |
| 4 | Menu, confirmation, messages. **Phase 1 complete** | SWTBot with the tote and an XY plot open |
| 5 | Watch file. **Phase 2** | Unit test with a fake clock, and a GUI check on Windows |

Each step is one pull request.

## As built

Built in PR #5482, on `develop` at 2056e4a4. It differs from the design above in these ways:

| Design | As built | Why |
|---|---|---|
| `ImportContext`, with `DialogContext` and `ReplayContext`, records each item as `ImportReplay` loads it | `LoadRecorder` notes the plot before a load and compares it after. `ImportReplay` gained only `setFixedImportSettings` (answers in place of questions), `getImportSettings`, a lock round each import, and the `watch_file` setting | The comparison needs no change to the most used importer, and finds items however they were added |
| Stand-in tracks only for a sensor-only file | A stand-in for every plot track the file didn't create, and for each host name the file used | Positions for a stand-in show that two sources feed one track, which is refused |
| `ReloadCommand` and `RepFileWatcher` | `ReloadSupport` in `org.mwc.debrief.core.reload`, one per plot editor, and `ReloadRepFile` for the menu. The settling rule is `FileSettler`, in legacy, tested with a fake clock | Fewer classes |
| `WatchService`, with a 2-second check as a fallback | Only a check of size and time, every 0.5 s | The check alone covers network drives and files that are deleted and written again |
| Restorers taken before applying, to roll back if applying throws | No rollback. Reading and planning, which hold every check, run before the plot is touched | Applying runs simple steps on objects already checked |
| Registry held by the plot editor | Held in a weak map keyed by the plot's `Layers` (`RepSourceRegistry.of`), released when the editor closes | Right-click generators are given the layers, not the editor |
| `;FORMAT_` lines replace the file's old formatters | Formatters from the first load stay; the reload applies the file's ones only to its scratch copy | Matched items keep their own formatting anyway |
| An item deleted by hand stops watching once nothing from the file is left | Checked when the file next changes, and the status line says watching stopped | There is no change event for the plot to hang it on |

Annotations matched by name copy their formatting through a fixed list of properties (`FormatCopier`); lightweight tracks inside layers are replaced as annotations, so the tote and XY plots don't follow them. Positions keep the segment names and looks when the file has as many legs as before.

## With the other two features

- [005](../005-platform-state-data/design.md) stores state values on the track. `RepReloader` replaces them along with positions, matched by name and units.
- [003](../003-xy-plot-follow/design.md) needs nothing from this feature.
