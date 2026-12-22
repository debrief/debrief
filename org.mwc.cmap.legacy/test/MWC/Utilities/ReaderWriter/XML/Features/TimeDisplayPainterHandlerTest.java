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

package MWC.Utilities.ReaderWriter.XML.Features;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import javax.xml.parsers.DocumentBuilderFactory;

import org.junit.jupiter.api.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

import MWC.GUI.Plottable;
import MWC.GUI.Chart.Painters.TimeDisplayPainter;
import MWC.GenericData.HiResDate;

public class TimeDisplayPainterHandlerTest {

	private static Element export(final HiResDate origin) throws Exception {
		final TimeDisplayPainter painter = new TimeDisplayPainter();
		painter.setAbsolute(false);
		painter.setOrigin(origin);
		final Document doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().newDocument();
		final Element parent = doc.createElement("Parent");
		new TimeDisplayPainterHandler() {
			@Override
			public void addPlottable(final Plottable plottable) {
				// not needed to export
			}
		}.exportThisPlottable(painter, parent, doc);
		return (Element) parent.getFirstChild();
	}

	/** a relative display on a plot with no time has no origin: the plot must still save */
	@Test
	public void testRelativeDisplayWithoutOriginExports() throws Exception {
		assertFalse(export(null).hasAttribute("Origin"));
	}

	@Test
	public void testRelativeDisplayKeepsOrigin() throws Exception {
		assertEquals("951212 050000", export(new HiResDate(818744400000L)).getAttribute("Origin"));
	}
}
