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

public class AircraftCarrierSym extends PlainSymbol {

	/**
	 *
	 */
	private static final long serialVersionUID = 1L;

	@Override
	public PlainSymbol create() {
		return new AircraftCarrierSym();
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
		return "Carrier";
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

		final int wid = (int) (6 * getScaleVal());
		final int tinyWid = (int) getScaleVal();

		// start with the centre object
		dest.fillOval(centre.x - tinyWid / 2, centre.y - tinyWid / 2, tinyWid, tinyWid);

		// now the outer circle
		dest.drawOval(centre.x - wid / 2, centre.y - wid / 2, wid, wid);

		// now the slash
		final double theta = MWC.Algorithms.Conversions.Degs2Rads(45);
		final double dX = Math.sin(theta) * wid * 1.3;
		final double dY = Math.sin(theta) * wid * 1.3;

		dest.drawLine(centre.x - (int) dX, centre.y + (int) dY, centre.x + (int) dX, centre.y - (int) dY);

	}
}
