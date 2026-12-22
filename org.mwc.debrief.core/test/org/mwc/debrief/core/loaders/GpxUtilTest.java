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

package org.mwc.debrief.core.loaders;

import static org.junit.jupiter.api.Assertions.*;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mwc.debrief.core.loaders.GpxUtil.*;
import org.mwc.debrief.core.loaders.GpxUtil.*;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.InputStream;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import javax.xml.parsers.ParserConfigurationException;
import javax.xml.transform.Source;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import javax.xml.transform.stream.StreamSource;
import javax.xml.validation.Schema;
import javax.xml.validation.SchemaFactory;
import javax.xml.validation.Validator;
import org.eclipse.core.runtime.IStatus;
import org.eclipse.swt.widgets.DirectoryDialog;
import org.eclipse.swt.widgets.Display;
import org.mwc.cmap.core.CorePlugin;
import org.junit.jupiter.api.Test;
import org.w3c.dom.Document;
import org.xml.sax.SAXException;
import MWC.Utilities.ReaderWriter.XML.SafeXMLFactory;

public class GpxUtilTest {

	private static String asString(final Source source) throws Exception {
		final StringWriter out = new StringWriter();
		TransformerFactory.newInstance().newTransformer().transform(source, new StreamResult(out));
		return out.toString();
	}

	@Test
	public void testExternalEntityNotResolved() throws Exception {
		final File secret = File.createTempFile("gpx_secret", ".txt");
		try {
			try (FileWriter fw = new FileWriter(secret)) {
				fw.write("TOP_SECRET");
			}
			final String gpx = "<?xml version=\"1.0\"?>\n<!DOCTYPE gpx [<!ENTITY xxe SYSTEM \"" + secret.toURI()
					+ "\">]>\n<gpx version=\"1.1\" creator=\"x\" xmlns=\"http://www.topografix.com/GPX/1/1\">"
					+ "<trk><name>&xxe;</name></trk></gpx>";
			String parsed = "";
			try {
				parsed = asString(
						getDocumentSource(new ByteArrayInputStream(gpx.getBytes(StandardCharsets.UTF_8))));
			} catch (final Exception e) {
				// fine, DOCTYPE rejected
			}
			assertFalse(parsed.contains("TOP_SECRET"), "external entity must not be resolved: " + parsed);
		} finally {
			secret.delete();
		}
	}

	@Test
	public void testValidGpxStillParses() throws Exception {
		final Source source = getDocumentSource(GpxUtil.class.getResourceAsStream("gpx-1.1-data.xml"));
		assertFalse(isGpx10(source));
		assertTrue(isValid(source, false));
	}

	/** #5046: GPX 1.0 course and speed are read from a 1.1 file and removed */
	@Test
	public void takeGpx10MotionFromGpx11() throws Exception {
		final String xml = "<gpx version=\"1.1\" creator=\"t\" xmlns=\"http://www.topografix.com/GPX/1/1\"><trk><trkseg>"
				+ "<trkpt lat=\"1\" lon=\"2\"><ele>3</ele><course>226.0</course><speed>286.0</speed></trkpt>"
				+ "<trkpt lat=\"1\" lon=\"2\"><speed>junk</speed></trkpt>"
				+ "<trkpt lat=\"1\" lon=\"2\"/></trkseg></trk></gpx>";
		final DOMSource source = getDocumentSource(new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8)));
		final java.util.List<double[]> motion = takeGpx10Motion((Document) source.getNode());
		assertEquals(3, motion.size());
		assertArrayEquals(new double[] { 226d, 286d }, motion.get(0));
		assertTrue(Double.isNaN(motion.get(1)[0]) && Double.isNaN(motion.get(1)[1]));
		assertTrue(Double.isNaN(motion.get(2)[0]));
		final String left = asString(source);
		assertFalse(left.contains("course") || left.contains("speed"), left);
		assertTrue(isValid(source, false), "valid GPX 1.1 once they are removed");

		final DOMSource plain = getDocumentSource(
				new ByteArrayInputStream("<gpx version=\"1.1\"><trk><trkseg><trkpt lat=\"1\" lon=\"2\"/></trkseg></trk></gpx>"
						.getBytes(StandardCharsets.UTF_8)));
		assertNull(takeGpx10Motion((Document) plain.getNode()));
	}
}
