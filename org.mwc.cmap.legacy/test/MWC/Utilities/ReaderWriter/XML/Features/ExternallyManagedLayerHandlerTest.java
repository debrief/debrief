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
package MWC.Utilities.ReaderWriter.XML.Features;

import static org.junit.jupiter.api.Assertions.assertEquals;

import javax.xml.parsers.DocumentBuilderFactory;

import org.junit.jupiter.api.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

import MWC.GUI.ExternallyManagedDataLayer;

public class ExternallyManagedLayerHandlerTest {

	/** a layer that shows more than its name, as one with a missing file does */
	private static class MissingFileLayer extends ExternallyManagedDataLayer {
		private static final long serialVersionUID = 1L;

		MissingFileLayer() {
			super("GeoTiff", "Solent", "solent.tif");
		}

		@Override
		public String getName() {
			return super.getName() + " (Not found)";
		}
	}

	@Test
	public void testSavesTheRealName() throws Exception {
		final Document doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().newDocument();
		final Element parent = doc.createElement("layers");
		final MissingFileLayer layer = new MissingFileLayer();
		layer.setVisible(true);

		ExternallyManagedLayerHandler.exportThisPlottable(layer, parent, doc);

		final Element saved = (Element) parent.getFirstChild();
		assertEquals("Solent", saved.getAttribute("LayerName"), "saved without the suffix");
		assertEquals("solent.tif", saved.getAttribute("LayerPath"), "file kept");
		assertEquals("true", saved.getAttribute("Visible"), "still visible");
	}
}
