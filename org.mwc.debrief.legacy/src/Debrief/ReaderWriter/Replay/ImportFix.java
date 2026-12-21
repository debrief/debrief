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

import Debrief.Wrappers.FixWrapper;
import MWC.Algorithms.Conversions;
import MWC.GenericData.HiResDate;
import MWC.GenericData.WorldLocation;
import MWC.TacticalData.Fix;
import MWC.Utilities.ReaderWriter.AbstractPlainLineImporter;
import MWC.Utilities.ReaderWriter.XML.MWCXMLReader;
import MWC.Utilities.TextFormatting.DebriefFormatDateTime;

/**
 * import a fix from a line of text (in Replay format)
 */
public final class ImportFix extends AbstractPlainLineImporter {

	// ////////////////////////////////////////////////
	// member methods
	// ////////////////////////////////////////////////

	/**
	 * export this (possibly multi-word) name to the line of text, wrapping in
	 * double quotes if we have ot.
	 *
	 * @param trackName the name we are exporting
	 * @param line      the line to append the data to
	 * @return the extended line
	 */
	public static String exportTrackName(final String trackName, final String line) {
		String theTrackName = trackName;
		String theLine = line;
		// right, we may need to quote the track name
		theTrackName = wrapTrackName(theTrackName);

		theLine += " " + theTrackName;
		return theLine;
	}

	// ////////////////////////////////////////////////
	// testing code
	// ////////////////////////////////////////////////
	public static void main(final String[] args) {
		final String test = "NaN";
		final double val = Double.valueOf(test).doubleValue();

		System.out.println("res is:" + val);

		try {
			System.out.println("utility res is: " + MWCXMLReader.readThisDouble(test));
		} catch (final ParseException e) {
			e.printStackTrace();
		}
	}

	public static String wrapTrackName(final String trackName) {
		String theTrackName = trackName;
		if (theTrackName.indexOf(" ") >= 0) {
			theTrackName = "\"" + theTrackName + "\"";
		}
		return theTrackName;
	}

	/**
	 * the type for this string
	 */
	private final String _myType = " ";

	// ////////////////////////////////////////////////
	// multi-word import/export utilities
	// ////////////////////////////////////////////////

	/**
	 * indicate if you can export this type of object
	 *
	 * @param val the object to test
	 * @return boolean saying whether you can do it
	 */
	@Override
	public final boolean canExportThis(final Object val) {
		boolean res = false;

		if (val instanceof FixWrapper) {
			res = true;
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
		final FixWrapper theFix = (FixWrapper) theWrapper;
		final Fix fix = theFix.getFix();

		// result value
		String line;

		// ;VLFix: @F CARPET 951212 113200.000 180 1000 145 5000 nb 1
		// 990408 133322.000 stingr @B 24 22 16.73 N 77 34 9.20 W 52.0 24.8 20

		// export the origin
		line = "" + MWC.Utilities.TextFormatting.DebriefFormatDateTime.toStringHiRes(fix.getTime());

		// the track name may contain spaces - wrap in quotes if we have to
		line = exportTrackName(theFix.getTrackWrapper().getName(), line);

		line += " " + ImportReplay.replaySymbolFor(theFix.getColor(), null);
		line += " " + MWC.Utilities.TextFormatting.DebriefFormatLocation.toString(fix.getLocation());
		line += " " + MWC.Utilities.TextFormatting.GeneralFormat
				.formatOneDecimalPlace(Conversions.Rads2Degs(fix.getCourse()));
		final double theSpeedYPS = fix.getSpeed();
		final double theSpeedKts = Conversions.Yps2Kts(theSpeedYPS);
		line += " " + MWC.Utilities.TextFormatting.GeneralFormat.formatOneDecimalPlace(theSpeedKts);

		// special handling. check if we're actually storing a duff (NaN) depth
		String depthText;
		if (Double.isNaN(fix.getLocation().getDepth())) {
			depthText = "NaN";
		} else {
			depthText = MWC.Utilities.TextFormatting.GeneralFormat.formatOneDecimalPlace(fix.getLocation().getDepth());
		}
		line += " " + depthText;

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
	 * @throws ParseException on malformed date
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
		HiResDate theDate = null;
		double theCourse;
		double theSpeed;
		double theDepth;

		String theTrackName;

		// dateStr = new StringBuffer(100);

		// parse the line
		// 951212 050000.000 CARPET @C 12 11 10.63 N 11 41 52.37 W 269.7 2.0 0

		// first the date

		// combine the date, a space, and the time
		final String dateToken = st.nextToken();
		final String timeToken = st.nextToken();

		// and extract the date
		theDate = DebriefFormatDateTime.parseThis(dateToken, timeToken);

		// trouble - the track name may have been quoted, in which case we will
		// pull
		// in the remaining fields aswell
		theTrackName = checkForQuotedName(st).trim();

		symbology = st.nextToken(normalDelimiters);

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

			// parse (and convert) the vessel status parameters
			theCourse = MWC.Algorithms.Conversions.Degs2Rads(MWCXMLReader.readThisDouble(st.nextToken()));
			theSpeed = MWC.Algorithms.Conversions.Kts2Yps(Double.valueOf(st.nextToken()).doubleValue());

			// get the depth value
			final String depthStr = st.nextToken();

			// we know that the Depth str may be NaN, but Java can interpret this
			// directly
			if (depthStr.equals("NaN"))
				theDepth = Double.NaN;
			else
				theDepth = MWCXMLReader.readThisDouble(depthStr);

			// NEW FEATURE: we take any remaining text, and use it as a label
			String txtLabel = null;
			if (st.hasMoreTokens())
				txtLabel = st.nextToken("\r");
			if (txtLabel != null)
				txtLabel = txtLabel.trim();

			// create the tactical data
			theLoc = new WorldLocation(latDeg, latMin, latSec, latHem, longDeg, longMin, longSec, longHem, theDepth);

			// create the fix ready to store it
			final Fix res = new Fix(theDate, theLoc, theCourse, theSpeed);
			final ReplayFix rf = new ReplayFix();
			rf.theFix = res;
			rf.theTrackName = theTrackName;
			rf.theSymbology = symbology;
			if ((txtLabel != null) && (txtLabel.length() > 0)) {
				rf.label = ImportReplay.getLabel(txtLabel);
				rf.comment = ImportReplay.getComment(txtLabel);
			}

			return rf;
		} catch (final ParseException pe) {
			MWC.Utilities.Errors.Trace.trace(pe, "Whilst import Fix");
			return null;
		}
	}

}
