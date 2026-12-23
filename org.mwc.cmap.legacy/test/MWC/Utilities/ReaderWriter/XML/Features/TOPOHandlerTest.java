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

import java.lang.reflect.Proxy;

import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.SAXParserFactory;

import org.junit.jupiter.api.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NamedNodeMap;
import org.xml.sax.XMLReader;
import org.xml.sax.helpers.AttributesImpl;
import org.xml.sax.helpers.DefaultHandler;

import MWC.GUI.Layers;
import MWC.GUI.ToolParent;
import MWC.GUI.ETOPO.ETOPO_2_Minute;
import MWC.GUI.Properties.BoundedInteger;
import MWC.GUI.Tools.Palette.CreateTOPO;

/**
 * ETOPO settings must survive saving and reopening a plot
 */
public class TOPOHandlerTest {

	private static ToolParent parent() {
		return (ToolParent) Proxy.newProxyInstance(TOPOHandlerTest.class.getClassLoader(),
				new Class<?>[] { ToolParent.class }, (proxy, method, args) -> {
					if ("getProperty".equals(method.getName())) {
						return "etopo";
					}
					return method.getReturnType() == boolean.class ? Boolean.FALSE : null;
				});
	}

	@Test
	public void testSettingsSurviveReopening() throws Exception {
		CreateTOPO.initialise(parent());

		final ETOPO_2_Minute original = new ETOPO_2_Minute("etopo");
		original.setLineThickness(3);
		final BoundedInteger res = original.getBathyRes();
		res.setCurrent(7);
		original.setBathyRes(res);
		final BoundedInteger interval = original.getContourGridInterval();
		interval.setCurrent(4);
		original.setContourGridInterval(interval);
		original.setContourOptimiseGrid(!original.isContourOptimiseGrid());

		final Document doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().newDocument();
		final Element root = doc.createElement("plot");
		doc.appendChild(root);
		TOPOHandler.exportThisPlottable(original, root, doc);
		final Element saved = (Element) root.getFirstChild();

		final AttributesImpl attributes = new AttributesImpl();
		final NamedNodeMap map = saved.getAttributes();
		for (int i = 0; i < map.getLength(); i++) {
			attributes.addAttribute("", map.item(i).getNodeName(), map.item(i).getNodeName(), "CDATA",
					map.item(i).getNodeValue());
		}

		final Layers layers = new Layers();
		final TOPOHandler handler = new TOPOHandler(layers);
		final XMLReader parser = SAXParserFactory.newInstance().newSAXParser().getXMLReader();
		handler.handleThis(parser, new DefaultHandler());
		handler.startElement("", "topo", "topo", attributes);
		handler.endElement("", "topo", "topo");

		assertEquals(1, layers.size(), "reopened the layer");
		final ETOPO_2_Minute reopened = (ETOPO_2_Minute) layers.elementAt(0);
		assertEquals(3, reopened.getLineThickness(), "line thickness");
		assertEquals(7, reopened.getBathyRes().getCurrent(), "bathy resolution");
		assertEquals(4, reopened.getContourGridInterval().getCurrent(), "contour grid interval");
		assertEquals(original.isContourOptimiseGrid(), reopened.isContourOptimiseGrid(), "optimise grid");
		assertFalse(reopened.isContourOptimiseGrid() == new ETOPO_2_Minute("etopo").isContourOptimiseGrid(),
				"optimise grid differs from the default");
	}
}
