# A narrowed time period survives reopening and new data

**PR:** #5427 (issue #5133). **Files:** `boat1t.dpf` and `boat2.rep`, in `sample_data`. **Time:** about 6 minutes.

`boat1t.dpf` holds `NELSON` from 05:00 to 11:41 on 12 Dec 1995. `boat2.rep` holds `COLLINGWOOD` from 05:03 to 11:45, so dropping it makes the data's period 4 minutes longer, which is what triggers the old bug.

## A. Save and reopen

1. Double-click `boat1t.dpf`, then click the *Time Controller* tab.
   - **Expect:** the range slider at the bottom of *Time Controller* covers all the data, from about 05:00 to 11:41.
2. Check that the *Filter to period* button in the *Time Controller* toolbar is pressed in (its tooltip is "Filter plot data to selected time period"). Press it if it isn't. The same command is in the view's drop-down menu, as *Filter to period*.
3. Drag the range slider's start marker to about 07:00, and its end marker to about 09:00. Holding *Shift* snaps them to the hour. The exact times don't matter: **write down the two times it shows**.
   - **Expect:** the plot now draws only the part of the track between those times.
4. *File → Save As…*, and save as `gui_period.dpf` in the same project. Close the plot.
5. Double-click `gui_period.dpf`, click the *Time Controller* tab, and wait 5 seconds.
   - **Expect:** the range slider shows the two times from step 3, and still does after the 5 seconds. The plot draws only that part of the track.

## B. Drop more data

1. With `gui_period.dpf` still open, drag `boat2.rep` onto the plot. Answer *Select track mode* if it asks.
   - **Expect:** `COLLINGWOOD` is added to *Outline*. Its whole track is drawn, not just the chosen period; that isn't part of this check.
2. Look at *Time Controller* again.
   - **Expect:** the range slider's two markers still show the times from step 3 of part A, give or take a minute.
3. Close the plot without saving, and delete `gui_period.dpf`.

**Pass:** the two times are kept in both parts.

**Fail looks like:** the times are right for a moment after reopening, then jump out to all the data (the old behaviour), or they jump when `boat2.rep` is dropped.

**If the markers won't drag:** double-click its triangle, change the time in *Properties*, then click away from that field. If that doesn't work either, mark the check as blocked.
