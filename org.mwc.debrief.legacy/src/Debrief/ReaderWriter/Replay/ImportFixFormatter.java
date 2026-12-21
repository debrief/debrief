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

import java.util.StringTokenizer;

import Debrief.Wrappers.LabelWrapper;
import Debrief.Wrappers.Formatters.CoreFormatItemListener;
import MWC.GUI.Properties.AttributeTypePropertyEditor;
import MWC.Utilities.ReaderWriter.AbstractPlainLineImporter;

/**
 * class to parse a label from a line of text
 */
final class ImportFixFormatter extends AbstractPlainLineImporter {

	/**
	 * the type for this string
	 */
	private final String _myType = ";FORMAT_FIX:";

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
		String trackName;
		String symbology;
		boolean regularTimes;
		int interval;
		String attributeType;

		// skip the comment identifier
		st.nextToken();

		formatName = checkForQuotedName(st).trim();
		attributeType = st.nextToken();

		// do processing for track name in quotes
		// trouble - the track name may have been quoted, in which case we will
		// pull in the remaining fields aswell
		trackName = checkForQuotedName(st).trim();

		// bit of tidying
		if (trackName.equals("NULL")) {
			trackName = null;
		}

		symbology = st.nextToken();

		// bit of tidying
		if (symbology.equals("NULL")) {
			symbology = null;
		}
		regularTimes = Boolean.parseBoolean(st.nextToken());
		interval = Integer.parseInt(st.nextToken());

		final AttributeTypePropertyEditor pe = new AttributeTypePropertyEditor();
		pe.setAsText(attributeType);
		final int attType = (int) pe.getValue();

		final CoreFormatItemListener cif = new CoreFormatItemListener(formatName, trackName, symbology, interval,
				regularTimes, attType, true);

		return cif;
	}

}
