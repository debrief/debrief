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

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

import javax.xml.parsers.ParserConfigurationException;
import javax.xml.transform.Source;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamSource;
import javax.xml.validation.Schema;
import javax.xml.validation.SchemaFactory;
import javax.xml.validation.Validator;

import org.eclipse.core.runtime.IStatus;
import org.eclipse.swt.widgets.DirectoryDialog;
import org.eclipse.swt.widgets.Display;
import org.mwc.cmap.core.CorePlugin;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.SAXException;

import MWC.Utilities.ReaderWriter.XML.SafeXMLFactory;

public final class GpxUtil {

	private static final class DirectoryCollector implements Runnable {
		private String selectedFolder = null;

		public String getSelectedFolder() {
			return selectedFolder;
		}

		@Override
		public void run() {
			final DirectoryDialog dlg = new DirectoryDialog(Display.getDefault().getActiveShell());

			// Change the title bar text
			dlg.setText("Export to GPS");

			// Customizable message displayed in the dialog
			dlg.setMessage("Select a directory to save the exported GPS file");

			// Calling open() will open and run the dialog.
			// It will return the selected directory, or
			// null if user cancels
			selectedFolder = dlg.open();
		}
	}

	private static final SchemaFactory FACTORY = SafeXMLFactory.newSchemaFactory();
	private static Schema GPX_1_0_SCHEMA;

	private static Schema GPX_1_1_SCHEMA;

	static {
		try {
			GPX_1_0_SCHEMA = FACTORY.newSchema(new StreamSource(GpxUtil.class.getResourceAsStream("gpx_1.0.xsd")));
			GPX_1_1_SCHEMA = FACTORY.newSchema(new StreamSource(GpxUtil.class.getResourceAsStream("gpx_1.1.xsd")));
		} catch (final SAXException e) {
			throw new IllegalStateException(
					"Unable to load GPX schema. Cannot perform validation of imported documents", e);
		}
	}

	public static String collectDirecotryPath() {
		final DirectoryCollector collector = new DirectoryCollector();
		Display.getDefault().syncExec(collector);

		return collector.getSelectedFolder();
	}

	/**
	 * parse the GPX file into a DOM. The parser is hardened against XML External
	 * Entity attacks: DOCTYPE declarations are rejected and external entities are
	 * never resolved.
	 */
	public static DOMSource getDocumentSource(final InputStream gpxStream)
			throws SAXException, IOException, ParserConfigurationException {
		final Document document = SafeXMLFactory.newDocumentBuilder(true).parse(gpxStream);
		return new DOMSource(document);
	}

	/**
	 * Some GPX 1.1 files still give each track point GPX 1.0's {@code course}
	 * (degrees) and {@code speed} (m/s) elements, which GPX 1.1 dropped (#5046).
	 * Read them, one entry per {@code trkpt} in document order, holding
	 * {course, speed} with NaN where a value is missing, and remove them so that
	 * the document validates against the 1.1 schema.
	 *
	 * @return the values, or null if no track point has either element
	 */
	public static List<double[]> takeGpx10Motion(final Document document) {
		final NodeList points = document.getElementsByTagNameNS("*", "trkpt");
		final List<double[]> res = new ArrayList<>(points.getLength());
		boolean found = false;
		for (int i = 0; i < points.getLength(); i++) {
			final double[] motion = { Double.NaN, Double.NaN };
			final List<Node> toRemove = new ArrayList<>();
			for (Node child = points.item(i).getFirstChild(); child != null; child = child.getNextSibling()) {
				if (child instanceof Element) {
					final String name = child.getLocalName() != null ? child.getLocalName() : child.getNodeName();
					final int index = "course".equals(name) ? 0 : "speed".equals(name) ? 1 : -1;
					if (index >= 0) {
						motion[index] = parseOrNaN(child.getTextContent());
						toRemove.add(child);
						found = true;
					}
				}
			}
			for (final Node child : toRemove) {
				child.getParentNode().removeChild(child);
			}
			res.add(motion);
		}
		return found ? res : null;
	}

	private static double parseOrNaN(final String text) {
		try {
			return Double.parseDouble(text.trim());
		} catch (final NumberFormatException e) {
			return Double.NaN;
		}
	}

	public static boolean isGpx10(final Source source) {
		final Document document = (Document) ((DOMSource) source).getNode();
		if ("1.0".equals(document.getDocumentElement().getAttribute("version"))) {
			return true;
		}
		return false;
	}

	public static boolean isValid(final File f) throws SAXException, IOException {
		Validator validator;

		if (GPX_1_0_SCHEMA == null) {
			throw new IllegalStateException(
					"Unable to load GPX 1.0 schema. Cannot perform validation of imported documents");
		}
		validator = SafeXMLFactory.newValidator(GPX_1_0_SCHEMA);

		try {
			validator.validate(new StreamSource(f));
			return true;
		} catch (final SAXException ex) {
			CorePlugin.logError(IStatus.ERROR, "GPX failed validation. Reason: " + ex.getMessage(), ex);
			CorePlugin.errorDialog("Load GPS File", "GPX failed validation. Reason: " + ex.getMessage());
		}
		return false;
	}

	public static boolean isValid(final Source source, final boolean isGpx10) throws SAXException, IOException {
		Validator validator;

		if (isGpx10) {
			if (GPX_1_0_SCHEMA == null) {
				throw new IllegalStateException(
						"Unable to load GPX 1.0 schema. Cannot perform validation of imported documents");
			}
			validator = SafeXMLFactory.newValidator(GPX_1_0_SCHEMA);
		} else {
			if (GPX_1_1_SCHEMA == null) {
				throw new IllegalStateException(
						"Unable to load GPX 1.1 schema. Cannot perform validation of imported documents");
			}
			validator = SafeXMLFactory.newValidator(GPX_1_1_SCHEMA);
		}

		try {
			validator.validate(source);
			return true;
		} catch (final SAXException ex) {
			CorePlugin.logError(IStatus.ERROR, "GPX file trying to import is not valid because " + ex.getMessage(), ex);
			CorePlugin.errorDialog("Load GPS File", "GPX failed validation. Reason: " + ex.getMessage());
		}
		return false;
	}
}