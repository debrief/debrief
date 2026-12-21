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

package MWC.GUI.Shapes.Symbols.Vessels;

import MWC.GUI.CanvasType;
import MWC.GUI.Shapes.Symbols.PlainSymbol;
import MWC.GenericData.WorldLocation;

public class HelicopterSym extends PlainSymbol {

	/**
	 *
	 */
	private static final long serialVersionUID = 1L;

	@Override
	public PlainSymbol create() {
		return new HelicopterSym();
	}

	@Override
	public java.awt.Dimension getBounds() {
		// sort out the size of the symbol at the current scale factor
		final java.awt.Dimension res = new java.awt.Dimension((int) (2 * 4 * getScaleVal()),
				(int) (2 * 4 * getScaleVal()));
		return res;
	}

	@Override
	public String getType() {
		return "Helicopter";
	}

	@Override
	public void paint(final CanvasType dest, final WorldLocation centre) {
		paint(dest, centre, 0.0);
	}

	@Override
	public void paint(final CanvasType dest, final WorldLocation theLocation, final double direction) {
		// set the colour
		dest.setColor(getColor());

		// create our centre point
		final java.awt.Point centre = dest.toScreen(theLocation);

		// handle unable to gen screen coords (if off visible area)
		if (centre == null)
			return;

		final int wid = (int) (4 * getScaleVal());

		// start with the centre object
		dest.drawOval(centre.x - wid / 2, centre.y - wid / 2, wid, wid);

		final double theta = MWC.Algorithms.Conversions.Degs2Rads(120.0);
		double thisAng = MWC.Algorithms.Conversions.Degs2Rads(180);

		// now for the arcs
		for (int i = 0; i < 3; i++) {
			// the inner end of the arc

			final int deltaX = (int) (Math.sin(thisAng) * wid / 2.0);
			final int deltaY = (int) (Math.cos(thisAng) * wid / 2.0);
			final int endX = (int) (Math.sin(thisAng) * wid * 1.5);
			final int endY = (int) (Math.cos(thisAng) * wid * 1.5);

			// step to the next angle
			thisAng += theta;

			// and the line
			dest.drawLine(centre.x + deltaX, centre.y - deltaY, centre.x + endX, centre.y - endY);

		}

	}

}
