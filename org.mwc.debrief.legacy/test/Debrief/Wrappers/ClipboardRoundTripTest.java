/*******************************************************************************
 * Debrief - the Open Source Maritime Analysis Application
 * http://debrief.info
 *
 * (C) 2000-2026, Deep Blue C Technology Ltd
 *
 * This library is free software; you can redistribute it and/or
 * modify it under the terms of the Eclipse Public License v1.0
 * (http://www.eclipse.org/legal/epl-v10.html)
 *
 * This library is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.
 *******************************************************************************/

package Debrief.Wrappers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;

import org.junit.jupiter.api.Test;

import Debrief.ReaderWriter.Replay.ImportReplay;
import Debrief.ReaderWriter.Replay.ImportReplayTest;
import MWC.GUI.Editable;
import MWC.GUI.HasEditables;
import MWC.GUI.Layer;
import MWC.GUI.Layers;
import MWC.TacticalData.NarrativeEntry;
import MWC.TacticalData.NarrativeWrapper;
import MWC.Utilities.ReaderWriter.ClipboardInputFilter;

/**
 * Copy/paste moves items through the clipboard by Java serialisation. Check
 * that every item in the sample data survives that round trip (issue #5254:
 * reading back a single fix or track segment threw "out of order" from the
 * skip list that holds its parent's children).
 */
public class ClipboardRoundTripTest {

	private static final String SAMPLE_DATA = "../org.mwc.cmap.combined.feature/root_installs/sample_data/";

	private static final String[] REP_FILES = { "boat1.rep", "boat2.rep", "sen_tracks.rep", "split_sen_tracks.rep",
			"shapes.rep", "narrative.rep", "planning_tracks.rep", "sparse_track.rep", "uk_track.rep" };

	private static final String[] DSF_FILES = { "sen_frig_sensor.dsf", "sen_ssk_sensor.dsf" };

	/**
	 * serialise the item as the clipboard does (inside an Editable[]), then read
	 * it back through the clipboard filter
	 */
	private static Editable roundTrip(final Editable item) throws Exception {
		final ByteArrayOutputStream bos = new ByteArrayOutputStream();
		try (final ObjectOutputStream oos = new ObjectOutputStream(bos)) {
			oos.writeObject(new Editable[] { item });
		}
		try (final ObjectInputStream ois = ClipboardInputFilter
				.createStream(new ByteArrayInputStream(bos.toByteArray()), ClipboardRoundTripTest.class.getClassLoader())) {
			return ((Editable[]) ois.readObject())[0];
		}
	}

	private static void collect(final Editable item, final List<Editable> items, final int depth) {
		// narratives can't be serialised at all yet (their date listener isn't
		// Serializable), which is a separate problem from #5254
		if (item instanceof NarrativeWrapper || item instanceof NarrativeEntry) {
			return;
		}
		items.add(item);
		if (depth < 3 && item instanceof HasEditables) {
			final Enumeration<Editable> children = ((HasEditables) item).elements();
			while (children.hasMoreElements()) {
				collect(children.nextElement(), items, depth + 1);
			}
		}
	}

	private static Layers loadSampleData() throws Exception {
		final Layers layers = new Layers();
		ImportReplay.initialise(new ImportReplayTest.TestParent(ImportReplay.IMPORT_AS_OTG, 0L));
		for (final String name : REP_FILES) {
			importFile(SAMPLE_DATA + name, layers);
		}
		for (final String name : DSF_FILES) {
			importFile(SAMPLE_DATA + name, layers);
		}
		return layers;
	}

	private static void importFile(final String path, final Layers layers) throws Exception {
		assertTrue(new File(path).exists(), "sample file present: " + path);
		try (final InputStream is = new FileInputStream(path)) {
			new ImportReplay().importThis(path, is, layers);
		}
	}

	@Test
	public void testEverySampleItemSurvivesClipboard() throws Exception {
		final Layers layers = loadSampleData();
		final List<Editable> items = new ArrayList<>();
		for (int i = 0; i < layers.size(); i++) {
			final Layer layer = layers.elementAt(i);
			collect(layer, items, 0);
		}
		assertTrue(items.size() > 1000, "plenty of items to test: " + items.size());

		final List<String> failures = new ArrayList<>();
		for (final Editable item : items) {
			try {
				final Editable res = roundTrip(item);
				if (!item.getClass().equals(res.getClass()) || !String.valueOf(item.getName()).equals(res.getName())) {
					failures.add(item.getClass().getSimpleName() + " " + item.getName() + ": came back as " + res);
				} else if (item instanceof HasEditables) {
					final int before = count((HasEditables) item);
					final int after = count((HasEditables) res);
					if (before != after) {
						failures.add(item.getClass().getSimpleName() + " " + item.getName() + ": " + before
								+ " children became " + after);
					}
				}
			} catch (final Exception e) {
				failures.add(item.getClass().getSimpleName() + " " + item.getName() + ": " + e);
			}
		}
		assertEquals(0, failures.size(), failures.size() + " of " + items.size() + " items failed, e.g. "
				+ failures.subList(0, Math.min(5, failures.size())));
	}

	private static int count(final HasEditables parent) {
		int res = 0;
		final Enumeration<Editable> children = parent.elements();
		while (children.hasMoreElements()) {
			children.nextElement();
			res++;
		}
		return res;
	}
}
