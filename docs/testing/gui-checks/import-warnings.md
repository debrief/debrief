# REP import reports dropped lines and gaps

**PR:** #5426 (issues #3562, #1362). **Files:** `boat1.rep`, `boat2.rep`, `boat_1_2_arcs.rep` and `sparse_track.rep`, all in `sample_data`. **Time:** about 6 minutes.

The expected messages come from running the PR's import code on these files, so the numbers and times should match exactly. The dialog is titled *Import REP file*, and the file name in it may include its folder.

## A. Shapes whose tracks aren't loaded

1. In *Project Explorer*, double-click `boat_1_2_arcs.rep`.
   - **Expect:** a dialog that says "2 problems found reading …", then these two lines, in either order:
     - `43 dynamic shape lines not loaded: track "NELSON" isn't in the plot. Load that track first, then this file.`
     - `3 dynamic shape lines not loaded: track "COLLINGWOOD" isn't in the plot. Load that track first, then this file.`
2. Press *OK*, and close the plot without saving.

## B. The same shapes, once the tracks are there

1. Double-click `boat1.rep`, and answer *Select track mode*.
   - **Expect:** the track `NELSON` loads, with no problems dialog.
2. Drag `boat2.rep` onto the plot, and answer *Select track mode* if it asks.
   - **Expect:** `COLLINGWOOD` is added to *Outline*, with no problems dialog.
3. Drag `boat_1_2_arcs.rep` onto the plot.
   - **Expect:** no problems dialog.
4. Close the plot without saving.

## C. Gaps in positions

1. Double-click `sparse_track.rep`, and answer *Select track mode*.
   - **Expect:** a dialog that says "6 problems found reading …", then:
     - `NELSON: no positions for 13 min, from 951212 05:25:00 to 951212 05:38:00`
     - `NELSON: no positions for 21 min, from 951212 05:38:00 to 951212 05:59:00`
     - `NELSON: no positions for 20 min, from 951212 05:59:00 to 951212 06:19:00`
     - `NELSON: no positions for 86 min, from 951212 06:19:00 to 951212 07:45:00`
     - `NELSON: no positions for 59 min, from 951212 07:45:00 to 951212 08:44:00`
     - `NELSON: 4 more gaps`
2. Press *OK*.
   - **Expect:** the track `NELSON` is drawn on the plot: a gap is a warning, not a refusal.
3. Close the plot without saving.

**Pass:** the dialogs in A and C match, and B shows none.

**Fail looks like:** no dialog in A or C (the old behaviour), different counts or times, or a dialog in B.

**Known, not a failure:** the dialog's opening line says items "were skipped or left at their default value", which doesn't suit gaps.
