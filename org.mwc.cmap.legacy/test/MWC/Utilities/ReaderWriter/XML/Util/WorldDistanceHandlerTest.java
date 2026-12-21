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

package MWC.Utilities.ReaderWriter.XML.Util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import javax.xml.parsers.DocumentBuilderFactory;

import org.junit.jupiter.api.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

import MWC.GenericData.WorldDistance;

public class WorldDistanceHandlerTest {

	private static Document newDocument() throws Exception {
		return DocumentBuilderFactory.newInstance().newDocumentBuilder().newDocument();
	}

	@Test
	public void testExportThenExtractRoundTrips() throws Exception {
		final Document doc = newDocument();
		final Element parent = doc.createElement("Parent");
		doc.appendChild(parent);
		WorldDistanceHandler.exportDistance("Offset", new WorldDistance(2.5, WorldDistance.NM), parent, doc);

		final WorldDistance res = WorldDistanceHandler.extractWorldDistance(parent, "Offset");
		assertEquals(2.5, res.getValue(), 1e-9);
		assertEquals(WorldDistance.NM, res.getUnits());
	}

	@Test
	public void testExtractWholeAndDecimalValues() throws Exception {
		final Document doc = newDocument();
		final Element parent = doc.createElement("Parent");
		final Element whole = doc.createElement("Whole");
		whole.setAttribute("Value", "3");
		whole.setAttribute("Units", "yds");
		parent.appendChild(whole);
		final Element decimal = doc.createElement("Decimal");
		decimal.setAttribute("Value", "1.25");
		decimal.setAttribute("Units", "m");
		parent.appendChild(decimal);

		assertEquals(3, WorldDistanceHandler.extractWorldDistance(parent, "Whole").getValueIn(WorldDistance.YARDS),
				1e-9);
		assertEquals(1.25,
				WorldDistanceHandler.extractWorldDistance(parent, "Decimal").getValueIn(WorldDistance.METRES), 1e-9);
		assertNull(WorldDistanceHandler.extractWorldDistance(parent, "Missing"));
	}
}
