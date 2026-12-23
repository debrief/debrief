/*******************************************************************************
 * Debrief - the Open Source Maritime Analysis Application
 * http://debrief.info
 *
 * (C) 2000-2020, Deep Blue C Technology Ltd
 *
 * This library is free software; you can redistribute it and/or
 * modify it under the terms of the Eclipse Public License v1.0
 * (http://www.eclipse.org/legal/epl-v10.html)
 *
 * This library is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.
 *******************************************************************************/

package Debrief.ReaderWriter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import org.junit.jupiter.api.Test;

import Debrief.Wrappers.FixWrapper;
import Debrief.Wrappers.TrackWrapper;
import MWC.GUI.Layers;
import MWC.GenericData.HiResDate;
import MWC.GenericData.WorldLocation;
import MWC.TacticalData.Fix;

public class ImportedLayersActionTest {

	private static TrackWrapper track(final String name, final long... times) {
		final TrackWrapper res = new TrackWrapper();
		res.setName(name);
		for (final long t : times) {
			res.addFix(new FixWrapper(new Fix(new HiResDate(t), new WorldLocation(50, -5, 0), 0, 0)));
		}
		return res;
	}

	@Test
	public void undoRedo() {
		final Layers plot = new Layers();
		final TrackWrapper existing = track("A", 1000, 2000);
		plot.addThisLayer(existing);

		final Layers imported = new Layers();
		imported.addThisLayer(track("A", 3000));
		final TrackWrapper newTrack = track("B", 1000, 2000);
		imported.addThisLayer(newTrack);

		final ImportedLayersAction action = new ImportedLayersAction(imported, plot, "Import test.kml");
		assertEquals("Import test.kml", action.toString());

		for (int pass = 0; pass < 2; pass++) {
			action.execute();
			assertEquals(3, existing.numFixes(), "pass " + pass);
			assertSame(newTrack, plot.findLayer("B"));

			action.undo();
			assertEquals(2, existing.numFixes(), "pass " + pass);
			assertNull(plot.findLayer("B"));
			assertEquals(1, plot.size());
		}
	}
}
