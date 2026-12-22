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
package Debrief.ReaderWriter.Replay;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.FileInputStream;
import java.io.InputStream;
import java.util.Enumeration;

import org.junit.jupiter.api.Test;

import Debrief.ReaderWriter.XML.DebriefXMLReaderWriter;
import Debrief.Wrappers.FixWrapper;
import Debrief.Wrappers.TrackWrapper;
import MWC.GUI.Editable;
import MWC.GUI.Layer;
import MWC.GUI.Layers;

/**
 * #3804: "Export Shape" writes each fix's speed in knots, the unit REP files
 * use, and the same value Debrief plots and shows in the tote.
 */
public class ExportFixSpeedTest {
	private static final String DIR = "../org.mwc.cmap.combined.feature/root_installs/sample_data/";

	private static int check(final Layers layers) {
		int n = 0;
		final Enumeration<Editable> ls = layers.elements();
		while (ls.hasMoreElements()) {
			final Layer l = (Layer) ls.nextElement();
			if (l instanceof TrackWrapper) {
				final TrackWrapper t = (TrackWrapper) l;
				final Enumeration<Editable> fs = t.getPositionIterator();
				while (fs.hasMoreElements()) {
					final FixWrapper f = (FixWrapper) fs.nextElement();
					final String line = new ImportFix().exportThis(f);
					final String[] tok = line.trim().split("\\s+");
					final double spd = Double.parseDouble(tok[tok.length - 2]);
					// REP speeds are knots, to one decimal place
					assertEquals(f.getSpeed(), spd, 0.051, t.getName() + " " + line);
					n++;
				}
			}
		}
		return n;
	}

	@Test
	public void testRep() throws Exception {
		for (final String f : new String[] { "boat1.rep", "boat2.rep", "planning_tracks.rep" }) {
			ImportReplay.initialise(new ImportReplayTest.TestParent(ImportReplay.IMPORT_AS_OTG, 0L));
			final ImportReplay ir = new ImportReplay(r -> r.run());
			final Layers layers = new Layers();
			ir.setLayers(layers);
			try (InputStream is = new FileInputStream(DIR + f)) {
				ir.importThis(f, is);
			}
			assertTrue(check(layers) > 0, f + " has fixes");
		}
	}

	@Test
	public void testDpf() throws Exception {
		for (final String f : new String[] { "sample.dpf" }) {
			final Layers layers = new Layers();
			ImportReplay.initialise(new ImportReplayTest.TestParent(ImportReplay.IMPORT_AS_OTG, 0L));
			new ImportReplay();
			final String plot = new String(java.nio.file.Files.readAllBytes(java.nio.file.Paths.get(DIR + f)), "UTF-8");
			final String lx = plot.substring(plot.indexOf("<layers"), plot.indexOf("</layers>") + 9);
			new DebriefXMLReaderWriter(null).importThis(f, new java.io.ByteArrayInputStream(lx.getBytes("UTF-8")), layers);
			assertTrue(check(layers) > 0, f + " has fixes");
		}
	}
}
