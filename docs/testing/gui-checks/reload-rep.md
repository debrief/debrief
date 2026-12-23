# Reload and watch a REP file

**PR:** #5482 (issue #1793). **Files:** a text editor, and a REP file you can change, such as a copy of `sample_data/boat1.rep`. **Time:** about 8 minutes.

Linux was checked by driving Debrief. What still needs a person is how watching copes with the way macOS editors save, and with network folders.

## A. Reload

1. Copy `boat1.rep` to `reload.rep` in the project folder, refresh *Project Explorer*, and double-click it. Answer *Select track mode* with OTG.
2. Right-click `NELSON` in *Outline*, change its colour to blue, and rename it `Flagship`.
3. In TextEdit (plain text), delete the last 20 lines of `reload.rep`, and save.
4. Right-click `Flagship`. **Expect:** the menu ends with *Reload reload.rep* and *Watch reload.rep*.
5. Choose *Reload reload.rep*, then *OK*.
   - **Expect:** no import questions. `Flagship` stays blue and keeps its name, and ends 20 positions earlier. The status line says "Reloaded reload.rep at …".

## B. Watch

1. Right-click `Flagship` and tick *Watch reload.rep*. **Expect:** the status line says it is watching.
2. In TextEdit, paste the 20 deleted lines back, and save. **Expect:** within about 3 seconds, with no dialog, the track grows back.
3. Save the file from a second editor that saves by replacing the file, such as BBEdit or VS Code. **Expect:** the plot reloads again.
4. If you can, put the file in a network folder (SMB share) and repeat step 2. **Expect:** it reloads, perhaps a few seconds later.

## C. The watch_file setting

1. Add `;;DEBRIEF_SETTING: watch_file true` as the first line of `reload.rep`, close the plot without saving, and open the file again.
   - **Expect:** the status line says it is watching, and *Watch reload.rep* is ticked.

**Pass:** A to C behave as expected. Note in the PR how long B.4 took, or that it couldn't be tried.
