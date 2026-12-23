# Copied tracks and layers can be pasted

**PR:** #5440 (regression from #5392, issue #5254). **Files:** `sample.dpf`, in `sample_data`. **Time:** about 3 minutes.

1. Double-click `sample.dpf`. In *Outline*, right-click `Track:NELSON` and choose *Copy NELSON*.
2. Right-click in the empty space below the list in *Outline*.
   - **Expect:** the menu has *Paste NELSON*. Choose it.
   - **Expect:** a new entry, `Track:Copy of NELSON`.
3. Right-click `Misc (5 items)` and choose *Copy Misc*. Right-click in the empty space again, and choose *Paste Misc*.
   - **Expect:** a new entry, `Copy of Misc (5 items)`.
4. Right-click `Track:Copy of NELSON`, and choose *Calculate track length (visible positions)*.
   - **Expect:** `Length of track Copy of NELSON is 136494.6034 yd`, the same as for `NELSON`.
5. Expand `Track:Copy of NELSON`, then its *Positions*. Right-click `0502` and choose *Copy 0502*, then right-click *Positions* and choose *Paste 0502*.
   - **Expect:** the entry is renamed `120500.00`, and its count goes from 402 to 403 positions.
6. Look in the error log, `<workspace>/.metadata/.log`.
   - **Expect:** no "Whilst converting from native to java", and no "out of order".
7. Close the plot without saving.

**Pass:** both copies appear, complete, and the log is clean.

**Fail looks like:** no *Paste* in the menu in step 2, though the copy itself seemed to work.
