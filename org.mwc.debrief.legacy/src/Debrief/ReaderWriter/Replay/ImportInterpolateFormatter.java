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

import Debrief.Wrappers.Formatters.InterpolateTrackFormatListener;
import MWC.GUI.PlainWrapper;
import MWC.Utilities.ReaderWriter.AbstractPlainLineImporter;

/**
 * read a ;FORMAT_INTERPOLATE: line, which switches on interpolation for the
 * named tracks (or all tracks) (#4679)
 */
final class ImportInterpolateFormatter extends AbstractPlainLineImporter {

	/**
	 * the type for this string
	 */
	private final String _myType = ";FORMAT_INTERPOLATE:";

	/**
	 * formatters aren't exported to REP files
	 */
	@Override
	public final boolean canExportThis(final Object val) {
		return false;
	}

	@Override
	public final String exportThis(final MWC.GUI.Plottable theWrapper) {
		return null;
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

		final PlainWrapper cif = new InterpolateTrackFormatListener(formatName, names);

		return cif;
	}

}
