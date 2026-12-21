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

import java.awt.Color;
import java.text.ParseException;
import java.util.Date;
import java.util.StringTokenizer;

import Debrief.Wrappers.ShapeWrapper;
import MWC.Algorithms.Conversions;
import MWC.GUI.Shapes.EllipseShape;
import MWC.GUI.Shapes.PlainShape;
import MWC.GenericData.HiResDate;
import MWC.GenericData.WorldDistance;
import MWC.GenericData.WorldLocation;
import MWC.Utilities.ReaderWriter.AbstractPlainLineImporter;
import MWC.Utilities.ReaderWriter.XML.MWCXMLReader;
import MWC.Utilities.TextFormatting.DebriefFormatDateTime;

/**
 * class to parse a label from a line of text
 */
class ImportEllipse extends AbstractPlainLineImporter {

	private final static String TYPE_STR = ";ELLIPSE:";

	/**
	 * the type for this importer
	 */
	private final String _type;

	public ImportEllipse() {
		this(TYPE_STR);
	}

	public ImportEllipse(final String type) {
		_type = type;
	}

	/**
	 * indicate if you can export this type of object
	 *
	 * @param val the object to test
	 * @return boolean saying whether you can do it
	 */
	@Override
	public final boolean canExportThis(final Object val) {
		boolean res = false;

		if (val instanceof ShapeWrapper) {
			final ShapeWrapper sw = (ShapeWrapper) val;
			final PlainShape ps = sw.getShape();
			res = (ps instanceof EllipseShape);
		}

		return res;

	}

	protected HiResDate endDateFor(final StringTokenizer st) throws ParseException {
		return null;
	}

	/**
	 * export the specified shape as a string
	 *
	 * @return the shape in String form
	 * @param theWrapper the Shape we are exporting
	 */
	@Override
	public final String exportThis(final MWC.GUI.Plottable theWrapper) {
		final ShapeWrapper theShape = (ShapeWrapper) theWrapper;

		final EllipseShape ellipse = (EllipseShape) theShape.getShape();

		// result value
		String line;

		line = ";ELLIPSE: BD ";

		HiResDate tmpDate = theShape.getStartDTG();

		if (tmpDate == null) {
			tmpDate = new HiResDate(new Date());
		}

		line = line + " " + ImportReplay.formatThis(tmpDate);

		line = line + " " + MWC.Utilities.TextFormatting.DebriefFormatLocation.toString(ellipse.getCentre());

		line = line + " " + ellipse.getOrientation();

		line = line + " " + (long) (ellipse.getMaxima().getValueIn(WorldDistance.YARDS));

		line = line + " " + (long) (ellipse.getMinima().getValueIn(WorldDistance.YARDS));

		line = line + " " + theShape.getLabel();

		return line;

	}

	/**
	 * determine the identifier returning this type of annotation
	 */
	@Override
	public final String getYourType() {
		return _type;
	}

	/**
	 * read in this string and return a Label
	 *
	 * @throws ParseException
	 */
	@Override
	public Object readThisLine(final String theLine) throws ParseException {

		// get a stream from the string
		final StringTokenizer st = new StringTokenizer(theLine);

		// declare local variables
		WorldLocation theLoc;
		double latDeg, longDeg, latMin, longMin;
		char latHem, longHem;
		double latSec, longSec;
		double maxima, minima, orient;
		String theText;

		// skip the comment identifier
		st.nextToken();

		// start with the symbology
		symbology = st.nextToken();

		// now the date
		String dateStr = null;

		// get date
		dateStr = st.nextToken();

		// now get the time, and add it to the date
		dateStr = dateStr + " " + st.nextToken();

		// produce a date from this data
		final HiResDate startDate = DebriefFormatDateTime.parseThis(dateStr);

		final HiResDate endDate = endDateFor(st);

		try {
			// now the location
			latDeg = MWCXMLReader.readThisDouble(st.nextToken());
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

			// now the radius of the circle
			orient = MWCXMLReader.readThisDouble(st.nextToken());
			maxima = Conversions.Yds2Degs(MWCXMLReader.readThisDouble(st.nextToken()));
			minima = Conversions.Yds2Degs(MWCXMLReader.readThisDouble(st.nextToken()));

			// and now read in the message
			theText = st.nextToken("\r").trim();

			// create the tactical data
			theLoc = new WorldLocation(latDeg, latMin, latSec, latHem, longDeg, longMin, longSec, longHem, 0);

			// create the circle object
			final PlainShape sp = new EllipseShape(theLoc, orient, new WorldDistance(maxima, WorldDistance.DEGS),
					new WorldDistance(minima, WorldDistance.DEGS));
			final Color c = ImportReplay.replayColorFor(symbology);
			sp.setColor(c);

			// and put it into a shape
			final ShapeWrapper sw = new ShapeWrapper(theText, sp, c, startDate);

			// do we have end date?
			if (endDate != null) {
				sw.setEndDTG(endDate);
			}

			return sw;
		} catch (final ParseException pe) {
			MWC.Utilities.Errors.Trace.trace(pe, "Whilst import Ellipse");
			return null;
		}
	}

}
