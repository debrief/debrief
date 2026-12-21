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
import MWC.GUI.Shapes.Symbols.SymbolFactory;
import MWC.GenericData.WorldLocation;

public class AircraftSym extends PlainSymbol {

	/**
	 *
	 */
	private static final long serialVersionUID = 1L;
	private final String _myType;

	public AircraftSym() {
		this(SymbolFactory.AIRCRAFT);
	}

	public AircraftSym(final String type) {
		_myType = type;
	}

	@Override
	public PlainSymbol create() {
		return new AircraftSym(_myType);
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
		return _myType;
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

		final int wid = (int) (3 * getScaleVal());

		// start with the centre object
		dest.drawOval(centre.x - (int) (wid / 2d), centre.y - (int) (wid / 2d), wid, wid);

		// draw in the legs
		dest.drawLine(centre.x + (int) (wid / 2d), centre.y, centre.x + (int) (wid * 2d), centre.y);
		dest.drawLine(centre.x - (int) (wid / 2d), centre.y, centre.x - (int) (wid * 2d), centre.y);
		dest.drawLine(centre.x, centre.y - (int) (wid / 2d), centre.x, centre.y - wid);

	}

}
