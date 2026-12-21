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

import Debrief.Wrappers.LabelWrapper;
import MWC.GenericData.HiResDate;
import MWC.GenericData.TimePeriod;
import MWC.GenericData.WorldLocation;
import MWC.Utilities.ReaderWriter.AbstractPlainLineImporter;
import MWC.Utilities.ReaderWriter.XML.MWCXMLReader;
import MWC.Utilities.TextFormatting.DebriefFormatDateTime;
import MWC.Utilities.TextFormatting.DebriefFormatLocation;

/**
 * class to parse a label from a line of text
 */
final class ImportPeriodText extends AbstractPlainLineImporter {
	/**
	 * the type for this string
	 */
	private final String _myType = ";PERIODTEXT:";

	/**
	 * indicate if you can export this type of object
	 *
	 * @param val the object to test
	 * @return boolean saying whether you can do it
	 */
	@Override
	public final boolean canExportThis(final Object val) {
		boolean res = false;

		if (val instanceof LabelWrapper) {
			// also see if there is just the start time specified
			final LabelWrapper lw = (LabelWrapper) val;

			// does it have a time period?
			if ((lw.getTimePeriod() != null) && (lw.getTimePeriod().getStartDTG() != null)) {
				// yes, this is a label with only the start time specified,
				// we can export it
				res = true;
			}
		}

		return res;

	}

	/**
	 * export the specified shape as a string
	 *
	 * @param theWrapper the Shape we are exporting
	 * @return the shape in String form
	 */
	@Override
	public final String exportThis(final MWC.GUI.Plottable theWrapper) {
		final LabelWrapper theLabel = (LabelWrapper) theWrapper;

		String line = null;

		final TimePeriod theTime = theLabel.getTimePeriod();

		line = _myType + " " + ImportReplay.replaySymbolFor(theLabel.getColor(), theLabel.getSymbolType());
		line = line + " " + DebriefFormatDateTime.toStringHiRes(theTime.getStartDTG());
		line = line + " " + DebriefFormatDateTime.toStringHiRes(theTime.getEndDTG());
		line = line + " " + DebriefFormatLocation.toString(theLabel.getLocation());
		line = line + " " + theLabel.getLabel();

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

		// get a stream from the string
		final StringTokenizer st = new StringTokenizer(theLine);

		// declare local variables
		WorldLocation theLoc;
		double latDeg, longDeg, latMin, longMin;
		char latHem, longHem;
		double latSec, longSec;
		String theText = null;
		String dateStr;
		HiResDate theDate = null;
		HiResDate theOtherDate = null;
		double theDepth = 0d;

		// skip the comment identifier
		st.nextToken();

		// start with the symbology
		symbology = st.nextToken();

		// combine the date, a space, and the time
		final String dateToken = st.nextToken();
		final String timeToken = st.nextToken();

		// and extract the date
		theDate = DebriefFormatDateTime.parseThis(dateToken, timeToken);

		// combine the date, a space, and the time
		dateStr = st.nextToken() + " " + st.nextToken();

		// and extract the date
		theOtherDate = DebriefFormatDateTime.parseThis(dateStr);

		// now the location
		try {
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

			final String depthStr = st.nextToken();
			try {
				theDepth = MWCXMLReader.readThisDouble(depthStr);
			} catch (final ParseException e) {
				// hey, it didn't contain a double, just use it as a text string
				theText = depthStr;
			}

			if (st.hasMoreTokens()) {
				// if we haven't read in part of the message already, read in the remainder
				if (theText != null) {
					// and now read in the remainder of the line, and append to the message
					theText += " " + st.nextToken("\r").trim();
				} else {
					// and now read in the message, we have already read the depth
					theText = st.nextToken("\r").trim();
				}
			}

			// create the tactical data
			theLoc = new WorldLocation(latDeg, latMin, latSec, latHem, longDeg, longMin, longSec, longHem, theDepth);

			// create the fix ready to store it
			final LabelWrapper lw = new LabelWrapper(theText, theLoc, ImportReplay.replayColorFor(symbology), theDate,
					theOtherDate);

			final String symType = ImportReplay.replayTrackSymbolFor(symbology);
			lw.setSymbolType(symType);

			return lw;
		} catch (final ParseException pe) {
			MWC.Utilities.Errors.Trace.trace(pe, "Whilst import PeriodText");
			return null;
		}
	}

}
