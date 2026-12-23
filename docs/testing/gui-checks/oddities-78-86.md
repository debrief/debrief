# Cross Section follows its line, KML and BRT imports can be undone, and XY plots follow hidden tracks

**PR:** #5479. **Files:** `section.rep`, `19951212050000.kml` and `cuts.brt` from this folder's `files/`, and `boat1.rep` from `sample_data`. `boat2.rep` from `sample_data` too, for part C. **Time:** about 15 minutes.

Copy the three files into the project folder, then right-click the project in *Project Explorer* and choose *Refresh*.

`section.rep` holds four tracks with depths (`ALONG` dives from 10 m to 40 m along the line) and two lines: `section` (about 20.6 km long, east-west) and `second`.

## A. Cross Section follows the line

1. Double-click `section.rep`. Answer *Select track mode* if it asks. Open *Window → Show View → Other… → CMAP → Cross Section*.
   - **Expect:** the view says *Waiting for line*. Set its *Time period* (top right of the view) to *30 minutes*: with the default, *0 (current position)*, each track is a single point, not a line.
2. In *Outline*, open *Annotations* and click `Line:section`. In *Time Controller*, drag the time slider to about the middle.
   - **Expect:** a blue `ALONG` line falling from about -10 m to -40 m, with a distance axis to about 21 km.
3. With `Line:section` still selected, in *Properties* open *Line end* and change *6. Long Minutes* from 30 to 36. Press *Enter*.
   - **Expect:** without selecting anything else, the distance axis now ends at about 11 km.
4. Click another plot's tab (open `boat1.rep` if there is none), then click back on `section.rep`.
   - **Expect:** the view shows the same graph as in step 3, not *Waiting for line*.
5. Save the plot as `gui_section.dpf`, then quit Debrief (*Debrief NG → Quit* on a Mac, *File → Exit* elsewhere) and start it again. Click `gui_section.dpf`'s tab and move the time slider.
   - **Expect:** the graph comes back without selecting the line again.

## B. Imports can be undone

Leave *Cross Section* open from part A. Until the fix that followed the first run of this check, an import made while it was open lost its *Undo* entry.

1. Double-click `boat1.rep`. Answer *Select track mode*. Save it as `gui_undo.dpf`.
2. Drag `19951212050000.kml` onto the plot.
   - **Expect:** a track `19951212050000` appears in *Outline*. Click the plot, then open the *Edit* menu: it shows *Undo Import 19951212050000.kml*.
3. Choose that *Undo*.
   - **Expect:** the track leaves *Outline*. *Edit → Redo* brings it back. Undo again.
4. Drag `cuts.brt` onto the plot and press *Finish* in the wizard. If it asks which track, choose `NELSON`.
   - **Expect:** a sensor appears under `NELSON`. *Edit* shows *Undo Import BRT* followed by the sensor's name.
5. Choose that *Undo*.
   - **Expect:** the sensor is gone from `NELSON`.
6. Close both plots without saving, and delete `gui_section.dpf` and `gui_undo.dpf`.

## C. XY plot dialogs and hidden tracks

1. Double-click `boat1.rep`, then drag `boat2.rep` onto the plot. Answer *Select track mode* each time.
2. In *Outline*, select both tracks, right-click > *View XY plot*. Choose *Range* in the list and press **Enter** (not *OK*).
   - **Expect:** the *Select primary* page opens. Press **Enter** again.
   - **Expect:** a *Range vs Time* graph opens.
3. In *Outline*, select the track that is not the primary, and press *Hide selected items* in the Outline toolbar.
   - **Expect:** its line leaves the graph, which is now empty. *Reveal selected items* brings it back.
4. Close the plot without saving.

**Pass:** every **Expect** above holds.

**Fail looks like:** in A, the axis keeps 21 km until another item is clicked and then the line again, or the view says *Waiting for line* after switching back or restarting (the old behaviour). In B, the *Undo* entry names something else, or the track or sensor stays. In C, Enter closes a dialog with no graph, or the hidden track's line stays.

VPF colours and points, ETOPO settings and *Load Chart* for a missing file need chart data that isn't on the Mac. They were checked on Linux (see the PR).
