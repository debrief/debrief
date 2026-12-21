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

package Debrief.ReaderWriter.Replay;

import java.text.ParseException;
import java.util.Iterator;
import java.util.StringTokenizer;
import java.util.Vector;

import Debrief.Wrappers.PolygonWrapper;
import Debrief.Wrappers.ShapeWrapper;
import MWC.GUI.Shapes.PlainShape;
import MWC.GUI.Shapes.PolygonShape;
import MWC.GUI.Shapes.PolygonShape.PolygonNode;
import MWC.GenericData.HiResDate;
import MWC.GenericData.WorldLocation;
import MWC.Utilities.ReaderWriter.AbstractPlainLineImporter;
import MWC.Utilities.ReaderWriter.XML.MWCXMLReader;
import MWC.Utilities.TextFormatting.DebriefFormatDateTime;

/**
 * class that is able to export a polygon - note the Replay file format doesn't
 * include polygons, so we only export it.
 */
public class ImportPolygon extends AbstractPlainLineImporter {

	private static boolean hasDate(final String line, final int skip) {
		final StringTokenizer st = new StringTokenizer(line);
		for (int i = 0; i < skip; i++) {
			if (!st.hasMoreTokens())
				return false;
			st.nextToken();
		}
		final char longHem = st.nextToken().charAt(0);
		return 'N' == longHem || 'S' == longHem;
	}

	private static boolean hasStartDateOnly(final String line) {
		return hasDate(line, 7);
	}

	private static boolean hasStartEndDates(final String line) {
		return hasDate(line, 9);
	}

	static boolean isNameLabel(final String token) {
		return (token.matches("^[a-zA-Z0-9_-]*$") && !(token.matches("\\d+") || token.matches("\\d+\\.\\d+")));
	}

	/**
	 * the type for this string
	 */
	private final String _myType = ";POLY:";

	protected boolean canExport(final PolygonShape ps) {
		return ps.getClosed();
	}

	@Override
	public final boolean canExportThis(final Object val) {
		if (val instanceof ShapeWrapper) {
			final ShapeWrapper sw = (ShapeWrapper) val;
			final PlainShape ps = sw.getShape();
			if (ps instanceof PolygonShape)
				return canExport((PolygonShape) ps);
		}

		return false;

	}

	protected PolygonShape createShape(final Vector<PolygonNode> nodes) {
		return new PolygonShape(nodes);
	}

	@Override
	public final String exportThis(final MWC.GUI.Plottable theWrapper) {
		final ShapeWrapper theShape = (ShapeWrapper) theWrapper;

		final PolygonShape polygon = (PolygonShape) theShape.getShape();

		String line = getYourType();
		line += " " + ImportReplay.replaySymbolFor(polygon.getColor(), null);

		// ok, start looping through them:
		final Iterator<PolygonNode> pts = polygon.getPoints().iterator();
		while (pts.hasNext()) {
			final PolygonShape.PolygonNode node = pts.next();
			// get the loc
			final WorldLocation loc = node.getLocation();

			// convert to a string
			final String str = MWC.Utilities.TextFormatting.DebriefFormatLocation.toString(loc);

			// now our line
			line += " " + str;

		}

		return line + " " + polygon.getName();

	}

	@Override
	public String getYourType() {
		return _myType;
	}

	@Override
	public final Object readThisLine(final String theLine) throws ParseException {
		String line = theLine;
		// get a stream from the string
		StringTokenizer st = new StringTokenizer(line);

		// declare local variables
		double latDeg, longDeg, latMin, longMin;
		char latHem, longHem;
		double latSec, longSec;
		HiResDate startDate = null, endDate = null;
		String theText = null;

		// skip the comment identifier
		st.nextToken();

		// start with the symbology
		symbology = st.nextToken();

		String dateToken = st.nextToken();
		String timeToken = st.nextToken();
		if (hasStartDateOnly(line)) {
			startDate = DebriefFormatDateTime.parseThis(dateToken, timeToken);
		} else if (hasStartEndDates(line)) {
			startDate = DebriefFormatDateTime.parseThis(dateToken, timeToken);

			dateToken = st.nextToken();
			timeToken = st.nextToken();
			endDate = DebriefFormatDateTime.parseThis(dateToken, timeToken);
		} else {
			line = line.substring(line.indexOf(symbology));
			st = new StringTokenizer(line);
			st.nextToken(); // skip the simbology
		}

		final Vector<PolygonNode> nodes = new Vector<PolygonNode>();
		Integer counter = 1;
		// create the Polygon object
		final PolygonShape sp = createShape(nodes);
		while (st.hasMoreTokens()) {
			// meet the label
			final String sts = st.nextToken();
			if (Character.isDigit(sts.charAt(0)) && !isNameLabel(sts)) {
				try {
					// now the location
					latDeg = MWCXMLReader.readThisDouble(sts);
					latMin = MWCXMLReader.readThisDouble(st.nextToken());
					latSec = MWCXMLReader.readThisDouble(st.nextToken());

					/**
					 * now, we may have trouble here, since there may not be a space between the
					 * hemisphere character and a 3-digit latitude value - so BE CAREFUL
					 */
					final String vDiff = st.nextToken();
					if (vDiff.length() > 3) {
						// hmm, they are combined
						latHem = vDiff.charAt(0);
						final String secondPart = vDiff.substring(1, vDiff.length());
						longDeg = MWCXMLReader.readThisDouble(secondPart);
					} else {
						// they are separate, so only the hem is in this one
						latHem = vDiff.charAt(0);
						longDeg = MWCXMLReader.readThisDouble(st.nextToken());
					}
					longMin = MWCXMLReader.readThisDouble(st.nextToken());
					longSec = MWCXMLReader.readThisDouble(st.nextToken());
					longHem = st.nextToken().charAt(0);

					// we have our first location, create it
					final WorldLocation theLoc = new WorldLocation(latDeg, latMin, latSec, latHem, longDeg, longMin,
							longSec, longHem, 0);
					final PolygonNode newNode = new PolygonNode(counter.toString(), theLoc, sp);
					sp.add(newNode);
				} catch (final ParseException pe) {
					MWC.Utilities.Errors.Trace.trace(pe, "Whilst import Polygon");
					return null;
				}

				counter += 1;
			} else {
				theText = sts;
				if (st.hasMoreTokens()) {
					// and lastly read in the message
					theText += st.nextToken("\r");
				}
			}
		}
		// and put Polygon into a shape
		final PolygonWrapper sw = new PolygonWrapper(theText, sp, ImportReplay.replayColorFor(symbology), startDate,
				endDate);

		// switch off the labels if it's coming from REP - since
		// the user is probably confident in the locations
		sp.setShowNodeLabels(false);

		return sw;
	}

}
