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

package Debrief.ReaderWriter.PCArgos;

import java.text.ParseException;
import java.util.Hashtable;
import java.util.StringTokenizer;

import Debrief.ReaderWriter.Replay.ReplayFix;
import MWC.GenericData.HiResDate;
import MWC.GenericData.WorldLocation;
import MWC.GenericData.WorldVector;
import MWC.TacticalData.Fix;
import MWC.Utilities.ReaderWriter.AbstractPlainLineImporter;
import MWC.Utilities.ReaderWriter.XML.MWCXMLReader;

/**
 * import a fix from a line of text (in PCArgos format)
 */
final class ImportArgosFix extends AbstractPlainLineImporter {

	private WorldLocation _origin = null;
	private long _dtg = 0;
	private Hashtable<String, Fix> _lastPoints = null;
	private long _freq = 0;

	/**
	 * indicate if you can export this type of object
	 *
	 * @param val the object to test
	 * @return boolean saying whether you can do it
	 */
	@Override
	public final boolean canExportThis(final Object val) {
		return false;
	}

	/**
	 * export the specified shape as a string
	 *
	 * @return the shape in String form
	 * @param theWrapper the Shape we are exporting
	 */
	@Override
	public final String exportThis(final MWC.GUI.Plottable theWrapper) {
		return null;
	}

	@Override
	public final String getYourType() {
		return null;
	}

	/**
	   */
	@Override
	public final Object readThisLine(final String theLine) {

		// declare local variables
		WorldLocation theLoc;
		double x;
		double y;
		double z;
		HiResDate dtg;

		// parse the line
		// ?? A01210000 -164.20 36235.19 -113.40 3.58 -1.15 0.15 -0.04 0.08 0.04

		// first the trackname
		final String trk = theLine.substring(2, 6);
		final String theDTG = theLine.substring(6, 12);

		// sort out this time as elapsed seconds
		final int hrs = Integer.parseInt(theDTG.substring(0, 2));
		final int mins = Integer.parseInt(theDTG.substring(2, 4));
		final int secs = Integer.parseInt(theDTG.substring(4, 6));
		long val = (hrs * 60 * 60) + (mins * 60) + (secs);

		// convert it to millis
		val *= 1000;

		// and add it to our date origin
		val += _dtg;

		// what is the last dtg for this track?
		final Fix fx = _lastPoints.get(trk);
		if (fx != null) {
			// get the time
			final HiResDate lastDTG = fx.getTime();

			// see if we have passed through midnight,
			if (val < lastDTG.getDate().getTime()) {
				// ooh, we must have stepped back in time. No, let's assume
				// that this new DTG is for the next day, by adding
				// 24 hours (as millis) to the dtg
				val += 1 * 24 * 60 * 60 * 1000;
			}

			// are we too soon?
			if (val < lastDTG.getDate().getTime() + _freq) {
				// yes, return
				return null;
			}
			// no, continue
		} else {
			// this is the first item we have found for this track, use it
		}

		final String location_details = theLine.substring(12, theLine.length());
		final StringTokenizer st = new StringTokenizer(location_details);

		final String theX = st.nextToken();
		final String theY = st.nextToken();
		final String theZ = st.nextToken();

		try {
			x = MWCXMLReader.readThisDouble(theX);
			y = MWCXMLReader.readThisDouble(theY);
			z = MWCXMLReader.readThisDouble(theZ);

			// calc the bearing
			final double brg = Math.atan2(y, x);
			final double rng = Math.sqrt(x * x + y * y);
			final WorldVector offset = new WorldVector(brg, MWC.Algorithms.Conversions.Yds2Degs(rng), z);
			theLoc = _origin.add(offset);

			dtg = new HiResDate(val, 0);

			// create the fix ready to store it
			final Fix res = new Fix(dtg, theLoc, 0.0, 0.0);

			final ReplayFix rf = new ReplayFix();
			rf.theFix = res;
			rf.theTrackName = trk;
			rf.theSymbology = "@@";

			return rf;
		} catch (final ParseException pe) {
			MWC.Utilities.Errors.Trace.trace(pe, "Whilst reading ArgosFix coordinates");
			return null;
		}
	}

	public final void setParameters(final WorldLocation origin, final long DTG, final Hashtable<String, Fix> lastPoints,
			final long freq) {
		_origin = origin;
		_dtg = DTG;
		_lastPoints = lastPoints;
		_freq = freq;
	}

}
