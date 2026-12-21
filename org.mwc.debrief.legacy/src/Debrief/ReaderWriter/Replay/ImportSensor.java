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
import java.util.StringTokenizer;

import Debrief.Wrappers.SensorContactWrapper;
import Debrief.Wrappers.SensorWrapper;
import MWC.GenericData.HiResDate;
import MWC.GenericData.WorldDistance;
import MWC.GenericData.WorldLocation;
import MWC.Utilities.ReaderWriter.AbstractPlainLineImporter;
import MWC.Utilities.ReaderWriter.XML.MWCXMLReader;
import MWC.Utilities.TextFormatting.DebriefFormatDateTime;

/**
 * class to parse a label from a line of text
 */
final class ImportSensor extends AbstractPlainLineImporter {

	/**
	 * the type for this string
	 */
	private final String _myType = ";SENSOR:";

	/**
	 * indicate if you can export this type of object
	 *
	 * @param val the object to test
	 * @return boolean saying whether you can do it
	 */
	@Override
	public final boolean canExportThis(final Object val) {
		boolean res = false;

		if (val instanceof SensorWrapper) {
			res = true;
		}

		return res;

	}

	/**
	 * export the specified shape as a string
	 *
	 * @param theWrapper the thing we are going to export
	 * @return the shape in String form
	 */
	@Override
	public final String exportThis(final MWC.GUI.Plottable theWrapper) {
		// result value
		final String line = ";; Export of sensor data not implemented";
		return line;

	}

	/**
	 * determine the identifier returning this type of annotation
	 */
	@Override
	public final String getYourType() {
		return _myType;
	}

	/**
	 * read in this string and return a Label
	 *
	 * @throws ParseException
	 */
	@Override
	public final Object readThisLine(final String theLine) throws ParseException {

		// ;SENSOR: YYMMDD HHMMSS.SSS AAAAAA @@ DD MM SS.SS H DDD MM SS.SS H BBB.B RRR
		// XXX YYY.....YYY

		// get a stream from the string
		final StringTokenizer st = new StringTokenizer(theLine);

		// declare local variables
		String theTrack;
		String sensorName;
		WorldLocation origin = null;
		HiResDate theDtg = null;
		final Double brg;
		final double rng;
		java.awt.Color theColor;

		// skip the comment identifier
		st.nextToken();

		// combine the date, a space, and the time
		final String dateToken = st.nextToken();
		final String timeToken = st.nextToken();

		// and extract the date
		theDtg = DebriefFormatDateTime.parseThis(dateToken, timeToken);

		// get the (possibly multi-word) track name
		theTrack = AbstractPlainLineImporter.checkForQuotedName(st);

		// start with the symbology
		symbology = st.nextToken(normalDelimiters);

		// now the sensor offsets
		final String next = st.nextToken().trim();

		try {
			// find out if it's our null value
			if (!next.startsWith("N")) {
				// get the deg out of this value
				final double latDeg = MWCXMLReader.readThisDouble(next);

				// ok, this is valid data, persevere with it
				final double latMin = MWCXMLReader.readThisDouble(st.nextToken());
				final double latSec = MWCXMLReader.readThisDouble(st.nextToken());

				/**
				 * now, we may have trouble here, since there may not be a space between the
				 * hemisphere character and a 3-digit latitude value - so BE CAREFUL
				 */
				final String vDiff = st.nextToken();
				final double longDeg;
				final char latHem;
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

				final double longMin = MWCXMLReader.readThisDouble(st.nextToken());
				final double longSec = MWCXMLReader.readThisDouble(st.nextToken());
				final char longHem = st.nextToken().charAt(0);

				// create the origin
				origin = new WorldLocation(latDeg, latMin, latSec, latHem, longDeg, longMin, longSec, longHem, 0);
			} // whether the duff origin data was entered

			final String brgStr = st.nextToken();
			if (brgStr.startsWith("N")) {
				brg = null;
			} else {
				brg = MWCXMLReader.readThisDouble(brgStr);
			}

			final String rangeStr = st.nextToken();
			if (rangeStr.startsWith("N")) {
				rng = 0;
			} else {
				rng = MWCXMLReader.readThisDouble(rangeStr);
			}

			// only store a sensor range if a legitimate one was passed in
			final WorldDistance sensorRng;
			if (rng != 0)
				sensorRng = new WorldDistance(rng, WorldDistance.YARDS);
			else
				sensorRng = null;

			// get the (possibly multi-word) track name
			sensorName = AbstractPlainLineImporter.checkForQuotedName(st);

			// and ditch some whitespace
			sensorName = sensorName.trim();

			// and lastly read in the message (to the end of the line)
			final String labelTxt;
			if (st.hasMoreTokens()) {
				labelTxt = st.nextToken("\r");
			} else {
				labelTxt = null;
			}

			theColor = ImportReplay.replayColorFor(symbology);

			final int theStyle = ImportReplay.replayLineStyleFor(symbology);

			// create the contact object
			final SensorContactWrapper data = new SensorContactWrapper(theTrack, theDtg, sensorRng, brg, origin,
					theColor, null, theStyle, sensorName);

			// sort out the (optional) comment
			data.setLabel(ImportReplay.getLabel(labelTxt));
			data.setComment(ImportReplay.getComment(labelTxt));

			return data;
		} catch (final ParseException pe) {
			MWC.Utilities.Errors.Trace.trace(pe, "Whilst import sensor");
			return null;
		}
	}

}
