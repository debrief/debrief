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
import MWC.GenericData.WorldLocation;
import MWC.Utilities.ReaderWriter.AbstractPlainLineImporter;

/**
 * class to parse a label from a line of text
 */
final class ImportLabel extends AbstractPlainLineImporter {

	/**
	 * the type for this string
	 */
	private final String _myType = ";TEXT:";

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
			res = true;

			// just check if it has time data
		}

		return res;
	}

	/**
	 * export the specified shape as a string
	 *
	 * @return the shape in String form
	 * @param shape the Shape we are exporting
	 */
	@Override
	public final String exportThis(final MWC.GUI.Plottable theWrapper) {
		final LabelWrapper theLabel = (LabelWrapper) theWrapper;

		String line = null;

		// no, just output it as a dumb text label
		line = _myType;

		line = line + " " + ImportReplay.replaySymbolFor(theLabel.getColor(), theLabel.getSymbolType()) + " ";

		line = line + MWC.Utilities.TextFormatting.DebriefFormatLocation.toString(theLabel.getLocation());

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
	 */
	@Override
	public final Object readThisLine(final String theLine) {

		// get a stream from the string
		final StringTokenizer st = new StringTokenizer(theLine);

		// declare local variables
		final WorldLocation theLoc;
		final String theText;

		// skip the comment identifier
		st.nextToken();

		// start with the symbology
		symbology = st.nextToken();

		try {
			// now the location
			theLoc = ReplayLocation.read(st);

			// and now read in the message, if there is one
			if (st.hasMoreElements()) {
				theText = st.nextToken("\r").trim();
			} else {
				theText = "";
			}

			// create the fix ready to store it
			final LabelWrapper lw = new LabelWrapper(theText, theLoc, ImportReplay.replayColorFor(symbology));

			// also get the symbol type
			final String symType = ImportReplay.replayTrackSymbolFor(symbology);
			lw.setSymbolType(symType);

			return lw;
		} catch (final ParseException pe) {
			MWC.Utilities.Errors.Trace.trace(pe, "Whilst import Label");
			return null;
		}
	}

}
