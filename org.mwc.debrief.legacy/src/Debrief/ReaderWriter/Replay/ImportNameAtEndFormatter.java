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

import java.util.ArrayList;
import java.util.List;
import java.util.StringTokenizer;

import Debrief.Wrappers.LabelWrapper;
import Debrief.Wrappers.Formatters.TrackNameAtEndFormatListener;
import MWC.GUI.PlainWrapper;
import MWC.Utilities.ReaderWriter.AbstractPlainLineImporter;

/**
 * class to parse a label from a line of text
 */
final class ImportNameAtEndFormatter extends AbstractPlainLineImporter {

	/**
	 * the type for this string
	 */
	private final String _myType = ";FORMAT_TRACK_NAME_AT_END:";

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
			if ((lw.getStartDTG() != null) && (lw.getEndDTG() == null)) {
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
	 * @return the shape in String form
	 * @param theWrapper the Shape we are exporting
	 */
	@Override
	public final String exportThis(final MWC.GUI.Plottable theWrapper) {
		final LabelWrapper theLabel = (LabelWrapper) theWrapper;

		String line = null;

		line = _myType + " BB ";
		line = line + MWC.Utilities.TextFormatting.DebriefFormatLocation.toString(theLabel.getLocation());

		line = line + theLabel.getLabel();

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
		String formatName;
		final List<String> trackNames = new ArrayList<String>();

		// skip the comment identifier
		st.nextToken();

		formatName = checkForQuotedName(st).trim();

		while (st.hasMoreElements()) {
			final String nextItem = checkForQuotedName(st).trim();
			if (nextItem != null && nextItem.length() > 0) {
				trackNames.add(nextItem);
			}
		}

		final String[] names = trackNames.toArray(new String[] {});

		final PlainWrapper cif = new TrackNameAtEndFormatListener(formatName, names);

		return cif;
	}

}
