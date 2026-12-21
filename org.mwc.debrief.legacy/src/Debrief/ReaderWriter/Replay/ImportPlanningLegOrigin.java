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
import java.text.DecimalFormat;
import java.text.ParseException;
import java.util.Enumeration;
import java.util.StringTokenizer;

import Debrief.Wrappers.CompositeTrackWrapper;
import Debrief.Wrappers.Track.PlanningSegment;
import Debrief.Wrappers.Track.PlanningSegment.ClosingSegment;
import MWC.GUI.Editable;
import MWC.GUI.Properties.PlanningLegCalcModelPropertyEditor;
import MWC.GenericData.Duration;
import MWC.GenericData.HiResDate;
import MWC.GenericData.WorldDistance;
import MWC.GenericData.WorldLocation;
import MWC.GenericData.WorldSpeed;
import MWC.Utilities.ReaderWriter.AbstractPlainLineImporter;
import MWC.Utilities.ReaderWriter.XML.MWCXMLReader;
import MWC.Utilities.TextFormatting.DebriefFormatDateTime;

/**
 * class to parse a label from a line of text
 */
final public class ImportPlanningLegOrigin extends AbstractPlainLineImporter {

	public static final String CLOSING = "CLOSING";
	/**
	 * the type for this string
	 */
	private final String _myTypeOrigin = ";PLANNING_ORIGIN:";
	public final String _myTypePlanning_spd_time = ";PLANNING_SPEED_TIME:";
	public final String _myTypePlanning_rng_time = ";PLANNING_RANGE_TIME:";
	public final String _myTypePlanning_rng_spd = ";PLANNING_RANGE_SPEED:";

	/**
	 * indicate if you can export this type of object
	 *
	 * @param val the object to test
	 * @return boolean saying whether you can do it
	 */
	@Override
	public final boolean canExportThis(final Object val) {
		return val instanceof CompositeTrackWrapper;
	}

	/**
	 * export the specified shape as a string
	 *
	 * @param theWrapper the thing we are going to export
	 * @return the shape in String form
	 */
	@Override
	public final String exportThis(final MWC.GUI.Plottable theWrapper) {
		final CompositeTrackWrapper track = (CompositeTrackWrapper) theWrapper;

		final DecimalFormat sig6 = new DecimalFormat("0.######", new java.text.DecimalFormatSymbols(java.util.Locale.UK));

		// output the origin
		String line = _myTypeOrigin + " ";

		// export the origin
		line += DebriefFormatDateTime.toStringHiRes(track.getStartDate());

		// the track name may contain spaces - wrap in quotes if we have to
		line += " " + ImportFix.wrapTrackName(track.getName());

		line += " " + ImportReplay.replaySymbolFor(track.getColor(), null);

		line += " " + MWC.Utilities.TextFormatting.DebriefFormatLocation.toString(track.getOrigin());

		// finally the depth
		final WorldDistance depth = new WorldDistance(track.getOrigin().getDepth(), WorldDistance.METRES);
		line += " " + sig6.format(depth.getValueIn(WorldDistance.METRES));

		// retrieve the track name
		final String trackName = ImportFix.wrapTrackName(track.getName());

		final String NULL = "NULL";

		// now work through the legs
		final Enumeration<Editable> legs = track.elements();
		while (legs.hasMoreElements()) {
			// start on a new line
			line += System.lineSeparator();

			final Editable next = legs.nextElement();

			if (next instanceof PlanningSegment) {
				final PlanningSegment leg = (PlanningSegment) next;

				// ok, now output this leg
				line = outputThisLeg(sig6, line, trackName, NULL, leg);
			}
		}
		line += System.lineSeparator();

		return line;

	}

	/**
	 * determine the identifier returning this type of annotation
	 */
	@Override
	public final String getYourType() {
		return _myTypeOrigin;
	}

	public String outputThisLeg(final DecimalFormat sig6, final String lineIn, final String trackName,
			final String NULL, final PlanningSegment leg) {
		String line = lineIn;

		// is it the closing leg?
		final boolean closing = leg instanceof ClosingSegment;

		final String legName = ImportFix.wrapTrackName(leg.getName());

		final WorldDistance rng = leg.getDistance();
		final String rngStr = rng != null ? sig6.format(rng.getValueIn(WorldDistance.YARDS)) : NULL;
		final Duration len = leg.getDuration();
		final String durStr = len != null ? sig6.format(len.getValueIn(Duration.SECONDS)) : NULL;
		final WorldSpeed spd = leg.getSpeed();
		final String spdStr = spd != null ? sig6.format(spd.getValueIn(WorldSpeed.Kts)) : NULL;

		final String legType;
		final String fields;
		switch (leg.getCalculation()) {
		case PlanningLegCalcModelPropertyEditor.SPEED_TIME:
			legType = _myTypePlanning_spd_time;
			fields = spdStr + " " + durStr;
			break;
		case PlanningLegCalcModelPropertyEditor.RANGE_TIME:
			legType = _myTypePlanning_rng_time;
			fields = rngStr + " " + durStr;
			break;
		case PlanningLegCalcModelPropertyEditor.RANGE_SPEED:
			legType = _myTypePlanning_rng_spd;
			fields = rngStr + " " + spdStr;
			break;
		default:
			legType = null;
			fields = null;
			break;
		}

		line += legType + " " + trackName + " " + legName + " " + fields + " " + sig6.format(leg.getCourse());

		// append closing tag, if necessary
		line += " " + (closing ? CLOSING : "");
		return line;
	}

	/**
	 * read in this string and return a Label
	 *
	 * @throws ParseException
	 */
	@Override
	public final Object readThisLine(final String theLine) throws ParseException {

		// ;PLANNING_ORIGIN: YYMMDD HHMMSS AAAAAA @@ 22 12 10.28 N 21 32 40.33 W

		// get a stream from the string
		final StringTokenizer st = new StringTokenizer(theLine);

		// skip the comment identifier
		st.nextToken();

		// combine the date, a space, and the time
		final String dateToken = st.nextToken();
		final String timeToken = st.nextToken();

		// and extract the date
		final HiResDate theDtg = DebriefFormatDateTime.parseThis(dateToken, timeToken);

		// get the (possibly multi-word) track name
		final String theTrack = AbstractPlainLineImporter.checkForQuotedName(st);

		// start with the symbology
		symbology = st.nextToken(normalDelimiters);

		final double latDeg = MWCXMLReader.readThisDouble(st.nextToken());
		final double latMin = MWCXMLReader.readThisDouble(st.nextToken());
		final double latSec = MWCXMLReader.readThisDouble(st.nextToken());

		/**
		 * now, we may have trouble here, since there may not be a space between the
		 * hemisphere character and a 3-digit latitude value - so BE CAREFUL
		 */
		final String vDiff = st.nextToken();
		char latHem;
		double longDeg;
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

		final double theDepth = MWCXMLReader.readThisDouble(st.nextToken());

		final WorldLocation theLoc = new WorldLocation(latDeg, latMin, latSec, latHem, longDeg, longMin, longSec,
				longHem, theDepth);

		final Color theColor = ImportReplay.replayColorFor(symbology);

		final CompositeTrackWrapper data = new CompositeTrackWrapper(theDtg, theLoc);
		data.setColor(theColor);
		data.setName(theTrack);
		data.setNameVisible(false);

		return data;
	}

}
