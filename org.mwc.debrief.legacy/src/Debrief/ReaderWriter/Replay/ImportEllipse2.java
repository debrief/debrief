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
import MWC.Utilities.TextFormatting.DebriefFormatDateTime;

/**
 * class to parse a label from a line of text
 */
final class ImportEllipse2 extends ImportEllipse {

	/**
	 * our REP file type
	 *
	 */
	private final static String TYPE_STR = ";ELLIPSE2:";

	public ImportEllipse2() {
		super(TYPE_STR);
	}

	@Override
	protected HiResDate endDateFor(final StringTokenizer st) throws ParseException {
		// get date & time
		final String dateStr = st.nextToken() + " " + st.nextToken();

		// produce a date from this data
		final HiResDate date = DebriefFormatDateTime.parseThis(dateStr);

		return date;
	}

}
