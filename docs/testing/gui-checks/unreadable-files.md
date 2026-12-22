# Debrief says why it can't load a file

**PR:** #5425 (issues #5225, #2863). **Files:** `boat1t.dpf`, and `wecdis.L24` and `hidden_suffix.rep.txt` from [files/](files/). **Time:** about 3 minutes.

1. In *Project Explorer*, double-click `sample_data/boat1t.dpf`.
   - **Expect:** the plot opens, and *Outline* lists the track `NELSON`. Note the items in *Outline*.
2. Drag `wecdis.L24` onto the plot.
   - **Expect:** an error dialog titled *File not loaded*. It says "wecdis.L24 is a binary WECDIS recording, which Debrief can't read", and suggests exporting a `.log` file.
3. Press *OK*.
   - **Expect:** the dialog closes and doesn't come back. *Outline* lists the same items as in step 1.
4. Drag `hidden_suffix.rep.txt` onto the plot.
   - **Expect:** a *File not loaded* dialog. It says "hidden_suffix.rep.txt looks like a .rep file saved with an extra .txt suffix", and "Rename it to hidden_suffix.rep and load it again."
5. Press *OK*, then close the plot without saving.
   - **Expect:** *Outline* still listed the same items before closing.

**Pass:** one dialog per file, with the right reason, and nothing added to the plot.

**Fail looks like:** no dialog at all (the old behaviour), two dialogs for one file, or a new layer in *Outline*.
