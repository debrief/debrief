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

package Debrief.ReaderWriter.XML;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;

import org.junit.jupiter.api.Test;

import Debrief.GUI.Frames.Session;
import MWC.GUI.Editable;
import MWC.GUI.Layers;
import MWC.GUI.ToolParent;
import MWC.GenericData.HiResDate;
import MWC.TacticalData.NarrativeEntry;
import MWC.TacticalData.NarrativeWrapper;

/**
 * A plot whose narrative holds text pasted from other tools saves and reopens
 * (#5112, #5012).
 */
public class NarrativeXmlCharsTest {

	private static class MockSession extends Session {
		private static final long serialVersionUID = 1L;

		MockSession(final Layers layers) {
			super(null, layers);
		}

		@Override
		public void closeGUI() {
		}

		@Override
		public void initialiseForm(final ToolParent theParent) {
		}

		@Override
		public void repaint() {
		}

		@Override
		protected boolean wantsToClose() {
			return false;
		}
	}

	private static List<String> entries(final Layers layers) {
		final NarrativeWrapper narr = (NarrativeWrapper) layers.findLayer("Narrative");
		assertNotNull(narr, "narrative loaded");
		final List<String> res = new ArrayList<>();
		final Enumeration<Editable> en = narr.elements();
		while (en.hasMoreElements()) {
			res.add(((NarrativeEntry) en.nextElement()).getEntry());
		}
		return res;
	}

	/** importing into layers reads the layers element, as GenerateGeoJSONTest does */
	private static Layers load(final String plot) {
		final String layersXml = plot.substring(plot.indexOf("<layers"), plot.indexOf("</layers>") + "</layers>".length());
		final Layers res = new Layers();
		new DebriefXMLReaderWriter(null).importThis("test.dpf",
				new ByteArrayInputStream(layersXml.getBytes(StandardCharsets.UTF_8)), res);
		return res;
	}

	@Test
	public void testSaveAndReopen() throws Exception {
		final Layers layers = new Layers();
		final NarrativeWrapper narr = new NarrativeWrapper("Narrative");
		narr.add(new NarrativeEntry("NELSON", "Comms", new HiResDate(818744400000L),
				"Pasted from Word:\u000Bnew line \u2019quoted\u2019 & done"));
		narr.add(new NarrativeEntry("NELSON", "Comms", new HiResDate(818744460000L), "bell\u0007 null\u0000 end"));
		layers.addThisLayer(narr);

		final ByteArrayOutputStream os = new ByteArrayOutputStream();
		DebriefXMLReaderWriter.exportThis(new MockSession(layers), os);
		final String plot = os.toString(StandardCharsets.UTF_8);
		assertFalse(plot.contains("&#11;"), "no illegal character reference saved");
		assertFalse(plot.contains("&#7;"), "no illegal character reference saved");

		assertEquals(List.of("Pasted from Word:\nnew line \u2019quoted\u2019 & done", "bell null end"),
				entries(load(plot)));
	}

	/** a plot saved by an older Debrief, with the "&#11;" that broke reopening */
	@Test
	public void testOpenOldFile() {
		final String plot = "<?xml version=\"1.0\" encoding=\"UTF-8\"?><plot><session><layers>"
				+ "<narrative Name=\"Narrative\"><narrative_entry Track=\"NELSON\" Dtg=\"951212 050000.000\" Type=\"Comms\""
				+ " Entry=\"one&#11;two\"/></narrative></layers></session></plot>";
		assertEquals(List.of("one\ntwo"), entries(load(plot)));
	}
}
