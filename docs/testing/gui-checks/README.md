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
   open DebriefNG.app
   ```

If the build has expired, re-run that run's jobs, or use a newer one.

## Before the first check

- Use a new, empty workspace, so that nothing is left over from earlier work.
- *File → New → Debrief Project*, with *Add Debrief Samples* ticked. The scripts call this project `demo`; its sample files are in `sample_data`.
- Copy the contents of [files/](files/) into the project's folder on disk, then select the project in *Project Explorer* and choose *File → Refresh*.
- *Project Explorer* and *Time Controller* are tabs in the top left; *Outline* is bottom left.

## Steps that every script uses

- **Track mode.** Loading a REP file with a new track asks *Select track mode*. Choose *Over The Ground* and press *OK*, unless the script says otherwise.
- **Dropping a file on a plot.** Drag it from *Project Explorer* onto the map area of the open plot. If that drag doesn't take, drag it from Finder and say so in the result.
- **Closing a plot.** Choose *Don't Save*, unless the script says otherwise.

## Rules for running a script

- Do the steps in order, and take a screenshot at each **Expect**.
- Judge only by what the script says to expect. Anything else that looks wrong goes in the result as a note, not as a failure.
- If a step can't be done as written (a menu has moved, a drag won't take), stop that check and mark it **blocked**, not failed. Then correct the script.
- After each batch, put what was learnt (wrong menu names, better ways to do a step) back into these scripts, in the same PR as any fixes.

## The scripts

| Script | PR | Status |
|---|---|---|
| [unreadable-files.md](unreadable-files.md) | #5425 | not run yet |
| [import-warnings.md](import-warnings.md) | #5426 | not run yet |
| [filtered-period.md](filtered-period.md) | #5427 | not run yet |

The scripts were written from the code, not from a run of the product, so expect the first batch to correct some of the steps.

## Template

```markdown
# <What the analyst should see>

**PR:** #nnnn. **Files:** <sample files used>. **Time:** about n minutes.

1. <one action, with the menu path>
   - **Expect:** <what appears, with the exact text>

**Pass:** <all of the above, in one line>
**Fail looks like:** <the old behaviour>
```
