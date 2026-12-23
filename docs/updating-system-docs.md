# Updating the system documents

How and when to keep the documents about how Debrief works, and how to test it, up to date. They are for developers, testers and Claude, not for analysts. The guides that analysts read have their own rules, in [updating-user-docs.md](updating-user-docs.md). Keep this file current: if a rule here turns out to be wrong, fix it in the same pull request.

The rule that matters most: **a pull request that makes a document wrong corrects it.** A document that is fixed later, in a sweep, is wrong in between, and whoever relies on it then (often Claude, choosing a check or writing a spec) builds on the wrong fact.

## What there is

| Document | What it says | Goes stale when |
|---|---|---|
| [UI map](testing/ui-map/README.md) | How to reach each part of Debrief NG, what it should do, what evidence shows that it did, and the traps | A menu, dialog, view, export or behaviour changes, or a trap is fixed |
| [Oddities list](testing/ui-map/oddities.md) | Faults found while mapping, and what was decided for each | An item is fixed, logged as an issue, or left alone by decision |
| [GUI checks](testing/gui-checks/README.md) and their scripts | The steps for checking a `needs-gui-check` pull request on the macOS build | The steps or the expected result of a check change |
| [RCP UI suite plan](testing/rcp-ui-suite-plan.md) and the smoke checklists ([NG](testing/debrief-ng-smoke-checklist.md), [Lite](testing/debrief-lite-smoke-checklist.md)) | What the SWTBot suite covers, and the manual checks for what it doesn't | A SWTBot test is added, so a manual check is no longer needed, or a checked feature changes |
| Specs and designs, `specs/NNN-name/spec.md` and `design.md` | The requirements for a feature, and how it is to be built | A decision changes a requirement, the code differs from the design, or the feature is built |
| `CLAUDE.md`, [ARCHITECTURE.md](../ARCHITECTURE.md), [KEY_CLASSES.md](../KEY_CLASSES.md), [DOMAIN_GLOSSARY.md](../DOMAIN_GLOSSARY.md) and the plugin READMEs | How the code is organised and built | A class, package, plugin, build step or test rule is added, moved, renamed or removed |
| [DPF_FORMAT.md](../DPF_FORMAT.md), [SENSOR_DATA.md](../SENSOR_DATA.md), [SAMPLE_DATA.md](../SAMPLE_DATA.md) | File formats and sample files | An element, attribute or REP line is added or changed, or a sample file is added |
| [RELEASING.md](../RELEASING.md) and this folder's process documents | How to release, and how to keep the documents | A step turns out to be wrong |

## When to update

| Change | What to update, in the same pull request |
|---|---|
| A fix or feature that changes what the analyst sees or does | The UI map's section for it. If it fixes something in **Traps**, remove the trap. If it fixes an item in the oddities list, mark it fixed there with the PR's number |
| A new view, export, importer, mouse mode or preference page | The UI map, including the **Coverage** table |
| A new or changed GUI check | Its script in `testing/gui-checks/` |
| A new SWTBot test | The suite plan, and remove the manual check it replaces from the smoke checklist |
| A feature from a spec is built, in full or in part | The spec's **Status** line (for example "Phases 1 and 2 built"), and the design wherever the code differs from it. Say what differs and why; don't silently rewrite the design to match |
| A decision that changes a requirement, made during building or review | The spec: the requirement, and a line in its **Decisions** section giving the date and the decision (add the section if there isn't one) |
| A requirement or design found to rest on a wrong fact about the code | The spec and design, in a pull request of its own, before building goes on |
| A class, package or plugin added, moved, renamed or removed | `ARCHITECTURE.md`, `KEY_CLASSES.md`, the plugin README and `CLAUDE.md`, wherever they name it |
| A build, dependency or test-rule change | `CLAUDE.md` and any README that gives the old command |
| A DPF or REP format change | `DPF_FORMAT.md`, and `SAMPLE_DATA.md` if a sample file is added (the Reference Guide too: see [updating-user-docs.md](updating-user-docs.md)) |
| Refactoring that changes no name, path or behaviour | Nothing |

If a pull request can't update a document, for example because the right text needs a check in the app that hasn't been done, say so in the pull request description and open an issue for it.

## How to write the updates

- **Check the fact before writing it.** For the UI map, that means trying it in a build (see [Driving it by script](testing/ui-map/README.md#driving-it-by-script)). For a design, read the code at a named commit. A design says which commit its code facts were read on; keep that line when you change the design, and give the new commit.
- **Keep the UI map's opening line current.** It says which `develop` commit the map was made on, and which pull requests it has been updated for since. Add the pull request's number when you update the map.
- Fix the text where it is wrong. Don't add a note at the bottom saying that something earlier is out of date.
- Faults found while mapping go in the [oddities list](testing/ui-map/oddities.md) until the maintainer decides on each. They are not fixed, and not put in the map as faults, without that decision. A PR that fixes one, or logs it as an issue, says so in the list. The map's **Traps** list keeps only what a tester has to work round today.

## Checking that it happened

- **Pull request template.** Its *Documents* section asks which documents the change affects. Tick what was updated, or say why nothing needed to be.
- **Screenshots.** A pull request that changes anything on screen, or whose effect a picture can show, has before and after screenshots in its description. They are evidence for the reviewer, and the source for any picture the UI map or the Reference Guide needs later. Drag them into the description in the browser. Where that isn't possible, as for Claude working through the API, push them to the `pr-screenshots` branch, in a folder named after the PR's number, and link them as `https://github.com/debrief/debrief/raw/pr-screenshots/<number>/<file>.png`. That branch holds only pictures, is never merged, and is never force-pushed: see its README. The *Screenshot check* workflow warns, without failing, when a PR changes UI code (views, dialogs, wizards, editors, preferences, shapes, charts, icons, `plugin.xml`, Lite's Swing code) and its description has neither a picture nor a `No screenshots: <reason>` line. It goes by file paths and names, so it misses some visible changes and flags some that aren't.
- **Review.** A reviewer, or Claude reviewing a pull request, checks the table above against the diff. A change in a view, dialog, action or importer with no change to the UI map is the case most often missed.
- **Before a release.** [RELEASING.md](../RELEASING.md) asks for a check that the specs of the features in the release say *built*, and that the UI map has been updated for the pull requests in it.

No CI check looks for document updates. Whether a code change makes a document wrong can't be told from which files it touches, so a check would either miss most cases or complain about most pull requests. Screenshots are different: a UI file is a fair sign that there is something to show, so they have the warning described above.
