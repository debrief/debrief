# GUI checks on the develop build

Some pull requests change what the analyst sees on screen in a way the automated tests can't confirm. They carry the **`needs-gui-check`** label, and Claude (or anyone else) works through them in batches, following a script for each.

## How it works

1. A PR that needs a look on screen gets the `needs-gui-check` label, and a script in this folder.
2. The PR merges to `develop` as usual, once CI is green. The label stays on.
3. The checks run against the macOS build of `develop`, one build for the whole batch.
4. **Pass:** comment on the PR with the build's commit and the result, and remove the label.
5. **Fail:** the label stays on, and a fix or a revert PR goes up straight away. The check is run again on the next `develop` build.

**No release is cut while a merged PR still has the label.** This lists what's outstanding:

```bash
gh api 'repos/debrief/debrief/issues?labels=needs-gui-check&state=closed&per_page=100' \
  --jq '.[] | select(.pull_request.merged_at) | "#\(.number) \(.title)"'
```

Prefer an automated test where one is practical (`org.mwc.debrief.ui.test`, see [rcp-ui-suite-plan.md](../rcp-ui-suite-plan.md)). A script here is for what that suite can't reach, such as dragging between views, or how macOS behaves.

## Getting the build

Every push to `develop` builds the products and keeps them for 7 days.

1. Open the [Debrief CI runs on develop](https://github.com/debrief/debrief/actions/workflows/main.yml?query=branch%3Adevelop+event%3Apush) and choose the newest run whose *Build and release Debrief* job passed, **and whose commit is at or after the last merge being checked**.
2. Under *Artifacts*, download `DebriefNG-macOS-arm64-<commit>.zip` (Apple Silicon) or `DebriefNG-macOS-x64-<commit>.zip` (Intel). GitHub needs you to be signed in.
3. Unzip into an empty folder, keep the name `DebriefNG.app`, then:

   ```bash
   xattr -dr com.apple.quarantine DebriefNG.app
   open DebriefNG.app --args -data ~/debrief-gui-check/workspace
   ```

   `-data` keeps the check away from your own `~/.DebriefNG` workspace.

If the build has expired, re-run that run's jobs, or use a newer one.

## Before the first check

- Use a new, empty workspace, so that nothing is left over from earlier work.
- Make a folder for the project, such as `~/debrief-gui-check/files`, and copy the contents of [files/](files/) into it.
- A new workspace opens on the *Welcome* page. Its *Workbench* button, the arrow on the right, leads to the normal window.
- Debrief also asks for a project, in a dialog headed *Create a project*. Press *Browse*, choose the folder you made, leave *Add Debrief Samples* ticked, and press *Finish*. The project takes the folder's name, and the samples go into its `sample_data` folder. If the dialog doesn't appear, right-click in *Project Explorer* and choose *New → Project… → General → Debrief Project*.
- *Project Explorer* and *Time Controller* are tabs in the top left, with *Properties* below them and *Outline* at the bottom left. To reopen a closed view, use *Window → Show View*.

The *Introduction to Debrief* tutorial covers the same steps with screenshots (sections 1.3 and 1.8, and 3.1.3 for time periods). It is older than this build: what it calls *Navigator* is now *Project Explorer*, and `Ctrl` shortcuts are usually `Cmd` on a Mac.

## Steps that every script uses

- **Track mode.** Loading a REP file with a new track asks *Select track mode*. Choose *Over The Ground* and press *OK*, unless the script says otherwise.
- **Dropping a file on a plot.** Drag it from *Project Explorer* onto the map area of the open plot. If that drag doesn't take, drag it from Finder and say so in the result.
- **Closing a plot.** Choose *File → Close All Editors*, then *Don't Save*, unless the script says otherwise.

## When Claude runs them by computer use

- **Someone has to be at the Mac for the setup.** macOS asks for *Accessibility* and *Screen Recording* permission, and Claude can't click in a native folder chooser. After that the checks run in the background, and the Mac stays free to use.
- **Dragging a file or a marker** works in the background as a drag through several points, with the first moves only a few pixels long. A straight two-point drag may not start.
- **Switching tabs** (*Project Explorer*, *Time Controller*): an ordinary click does nothing. A one-pixel drag on the tab works.
- **Dialogs are separate windows.** After each step, list Debrief's windows: a screenshot of the main window doesn't show them. *Save As* is a sheet on the main window, and it can be filled in.
- **When nothing happens, read the log** at `<workspace>/.metadata/.log` before judging. It shows whether the drop arrived, and any exception behind it.

## Rules for running a script

- Do the steps in order, and take a screenshot at each **Expect**.
- Judge only by what the script says to expect. Anything else that looks wrong goes in the result as a note, not as a failure.
- If a step can't be done as written (a menu has moved, a drag won't take), stop that check and mark it **blocked**, not failed. Then correct the script.
- After each batch, put what was learnt (wrong menu names, better ways to do a step) back into these scripts, in the same PR as any fixes.

## The scripts

| Script | PR | Status |
|---|---|---|
| [unreadable-files.md](unreadable-files.md) | #5425 | **failed** on `e635b98`, 22 Dec 2026: no dialog for either file. Run again once the fix is in |
| [import-warnings.md](import-warnings.md) | #5426 | passed on `e635b98`, 22 Dec 2026 |
| [filtered-period.md](filtered-period.md) | #5427 | passed on `e635b98`, 22 Dec 2026 |

## Template

```markdown
# <What the analyst should see>

**PR:** #nnnn. **Files:** <sample files used>. **Time:** about n minutes.

1. <one action, with the menu path>
   - **Expect:** <what appears, with the exact text>

**Pass:** <all of the above, in one line>
**Fail looks like:** <the old behaviour>
```
