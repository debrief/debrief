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
public final class ImportSensor2 extends AbstractPlainLineImporter {

	/**
	 * the type for this string
	 */
	private final String _myType = ";SENSOR2:";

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

	// ;SENSOR2: 20090722 041434.000 NONSUCH @B NULL 59.3 300.8 49.96 NULL
	// Contact_bearings 0414

	/**
	 * read in this string and return a Label
	 *
	 * @throws ParseException
	 */
	@Override
	public final Object readThisLine(final String theLine) throws ParseException {

		// ;SENSOR2: YYMMDD HHMMSS.SSS AAAAAA @@ DD MM SS.SS H DDD MM SS.SS H BBB.B
		// CCC.C FFF.F RRRR
		// yy..yy xx..xx
		// ;; date, ownship name, symbology, sensor lat/long (or the single word NULL),
		// bearing (degs),
		// ambigous bearing (degs)
		// [or the single word NULL], frequency(Hz), range(yds), sensor name, label (to
		// end of
		// line)</markup>

		// get a stream from the string
		final StringTokenizer st = new StringTokenizer(theLine);

		// declare local variables
		String theTrack;
		String sensorName;
		double latDeg, longDeg, latMin, longMin;
		char latHem, longHem;
		double latSec, longSec;
		WorldLocation origin = null;
		HiResDate theDtg = null;
		Double brg = null;
		WorldDistance rng = null;
		Double brg2 = null, freq = null;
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
				latDeg = MWCXMLReader.readThisDouble(next);

				// ok, this is valid data, persevere with it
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

				// create the origin
				origin = new WorldLocation(latDeg, latMin, latSec, latHem, longDeg, longMin, longSec, longHem, 0);
			} // whether the duff origin data was entered

			// get the bearing
			final String brgStr = st.nextToken();
			if (!brgStr.startsWith("N")) {
				// cool, we have data
				brg = new Double(MWCXMLReader.readThisDouble(brgStr));
			}

			// and now get the ambiguous bearing
			String tmp = st.nextToken();
			if (!tmp.startsWith("N")) {
				// cool, we have data
				brg2 = new Double(MWCXMLReader.readThisDouble(tmp));
			}

			// and the frequency
			tmp = st.nextToken();
			if (!tmp.startsWith("N")) {
				// cool, we have data
				freq = new Double(MWCXMLReader.readThisDouble(tmp));
			}

			// and the range
			tmp = st.nextToken();
			if (!tmp.startsWith("N")) {
				// cool, we have data
				rng = new WorldDistance(new Double(MWCXMLReader.readThisDouble(tmp)), WorldDistance.YARDS);
			}

			// get the (possibly multi-word) track name
			sensorName = AbstractPlainLineImporter.checkForQuotedName(st);

			// trim the sensor name
			sensorName = sensorName.trim();

			// and lastly read in the message (to the end of the line)
			final String labelTxt = st.nextToken("\r");

			theColor = ImportReplay.replayColorFor(symbology);

			final int theStyle = ImportReplay.replayLineStyleFor(symbology);

			// create the contact object
			final SensorContactWrapper data = new SensorContactWrapper(theTrack, theDtg, rng, brg, brg2, freq, origin,
					theColor, null, theStyle, sensorName);

			// sort out the (optional) comment
			data.setLabel(ImportReplay.getLabel(labelTxt));
			data.setComment(ImportReplay.getComment(labelTxt));

			return data;
		} catch (final ParseException pe) {
			MWC.Utilities.Errors.Trace.trace(pe, "Whilst import sensor2");
			return null;
		}
	}

}
