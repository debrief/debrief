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

import MWC.GenericData.HiResDate;
import MWC.TacticalData.NarrativeEntry;
import MWC.Utilities.ReaderWriter.AbstractPlainLineImporter;
import MWC.Utilities.TextFormatting.DebriefFormatDateTime;

/**
 * class to parse a label from a line of text
 */
public final class ImportNarrative extends AbstractPlainLineImporter {


	/**
	 * the type for this string
	 */
	private final String _myType = ";NARRATIVE:";

	/**
	 * indicate if you can export this type of object
	 *
	 * @param val the object to test
	 * @return boolean saying whether you can do it
	 */
	@Override
	public final boolean canExportThis(final Object val) {
		boolean res = false;

		if (val instanceof NarrativeEntry) {
			// right, we have our narrative.
			final NarrativeEntry ne = (NarrativeEntry) val;

			// does it have a type? if it does, it should be the type-2 narrative exporter
			// that's used
			if (ne.getType() == null)
				res = true;
		}

		return res;

	}

	/**
	 * export the specified shape as a string
	 *
	 * @return the shape in String form
	 * @param theWrapper the Shape we are exporting
	 */
	@Override
	public final String exportThis(final MWC.GUI.Plottable theWrapper) {
		final NarrativeEntry theEntry = (NarrativeEntry) theWrapper;

		String line = null;

		line = _myType;
		line = line + " " + DebriefFormatDateTime.toStringHiRes(theEntry.getDTG());

		// careful how we export it, in case it's a multi-word track name
		line = ImportFix.exportTrackName(theEntry.getTrackName(), line);

		line = line + " " + theEntry.getEntry();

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
		HiResDate DTG = null;
		String theTrack = null;
		String theEntry = null;

		// skip the comment identifier
		st.nextToken();

		// combine the date, a space, and the time
		final String dateToken = st.nextToken();
		final String timeToken = st.nextToken();

		// and extract the date
		DTG = DebriefFormatDateTime.parseThis(dateToken, timeToken);

		// now the track name
		theTrack = AbstractPlainLineImporter.checkForQuotedName(st);

		// and now read in the message
		theEntry = st.nextToken("\r").trim();

		// can we trim any leading whitespace?
		theEntry = theEntry.trim();

		final NarrativeEntry entry = new NarrativeEntry(theTrack, DTG, theEntry);

		return entry;
	}

}
