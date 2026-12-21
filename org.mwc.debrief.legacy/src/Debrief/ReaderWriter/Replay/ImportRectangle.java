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
import java.text.ParseException;
import java.util.StringTokenizer;

import Debrief.Wrappers.ShapeWrapper;
import MWC.GUI.Shapes.PlainShape;
import MWC.GUI.Shapes.RectangleShape;
import MWC.GenericData.WorldArea;
import MWC.GenericData.WorldLocation;
import MWC.Utilities.ReaderWriter.AbstractPlainLineImporter;

/**
 * class to parse a label from a line of text
 */
public final class ImportRectangle extends AbstractPlainLineImporter {

	/**
	 * the type for this string
	 */
	private final String _myType = ";RECT:";

	/**
	 * indicate if you can export this type of object
	 *
	 * @param val the object to test
	 * @return boolean saying whether you can do it
	 */
	@Override
	public final boolean canExportThis(final Object val) {
		boolean res = false;

		if (val instanceof ShapeWrapper) {
			final ShapeWrapper sw = (ShapeWrapper) val;
			final PlainShape ps = sw.getShape();
			res = (ps instanceof RectangleShape);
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
		final ShapeWrapper theShape = (ShapeWrapper) theWrapper;

		final RectangleShape Rectangle = (RectangleShape) theShape.getShape();

		// result value
		String line;

		line = _myType + " BD ";

		line = line + " " + MWC.Utilities.TextFormatting.DebriefFormatLocation.toString(Rectangle.getCorner_TopLeft());

		line = line + " "
				+ MWC.Utilities.TextFormatting.DebriefFormatLocation.toString(Rectangle.getCornerBottomRight());

		line = line + " " + theWrapper.getName();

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
		WorldLocation TL, BR;
		String theText = null;

		// skip the comment identifier
		st.nextToken();

		// start with the symbology
		symbology = st.nextToken();

		try {
			// the top-left and bottom-right corners
			TL = ReplayLocation.read(st);
			BR = ReplayLocation.read(st);

			// and lastly read in the message
			if (st.hasMoreTokens()) {
				theText = st.nextToken("\r");
				if (theText != null)
					theText = theText.trim();
			}
			// create the Rectangle object
			final PlainShape sp = new RectangleShape(TL, BR);
			final Color c = ImportReplay.replayColorFor(symbology);
			sp.setColor(c);

			final WorldArea tmp = new WorldArea(TL, BR);
			tmp.normalise();

			// and put it into a shape
			final ShapeWrapper sw = new ShapeWrapper(theText, sp, c, null);

			return sw;
		} catch (final ParseException pe) {
			MWC.Utilities.Errors.Trace.trace(pe, "Whilst import Rectangle");
			return null;
		}
	}

}
