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

package Debrief.Wrappers;

// Copyright MWC 1999, Debrief 3 Project

import MWC.GUI.CanvasType;
import MWC.GenericData.WorldArea;
import MWC.GenericData.WorldLocation;
import MWC.Utilities.Errors.Trace;

public final class LocationWrapper extends MWC.GUI.PlainWrapper {
	//////////////////////////////////////////////////
	// member variables
	//////////////////////////////////////////////////

	// keep track of versions
	static final long serialVersionUID = 1;

	private final MWC.GUI.Shapes.Symbols.PlainSymbol _theSymbol;
	private WorldLocation _theLocation;

	//////////////////////////////////////////////////
	// constructor
	//////////////////////////////////////////////////
	public LocationWrapper(final WorldLocation theLocation) {
		// create the symbol for this location
		_theLocation = theLocation;

		// get the symbol for this location
		_theSymbol = MWC.GUI.Shapes.Symbols.SymbolFactory.createSymbol("Square");

		// shrink the location, we want a small symbol, not a medium one
		_theSymbol.setScaleVal(MWC.GUI.Shapes.Symbols.SymbolScalePropertyEditor.SMALL);
	}

	//////////////////////////////////////////////////
	// member functions
	//////////////////////////////////////////////////

	@Override
	public final WorldArea getBounds() {
		// get the bounds from the data object (or its location object)
		return new WorldArea(_theLocation, _theLocation);
	}

	@Override
	public final String getName() {
		return "a location";
	}

	public final Double getSymbolScale() {
		return new Double(_theSymbol.getScaleVal());
	}

	/**
	 * does this item have an editor?
	 */
	@Override
	public final boolean hasEditor() {
		return false;
	}

	@Override
	public final void paint(final CanvasType dest) {
		// draw the symbol, based on the current location
		_theSymbol.setColor(getColor());

		// draw in our symbol
		_theSymbol.paint(dest, _theLocation);

	}

	public final void setFillSymbol(final boolean val) {

		_theSymbol.setFillSymbol(val);
	}

	public final void setLocation(final WorldLocation val) {
		_theLocation = val;
	}

	@Override
	public void setName(final String name) {
		Trace.trace("Should not be trying to rename Location wrapper");
		// ignore it
	}

	public final void setSymbolScale(final Double val) {
		_theSymbol.setScaleVal(val.doubleValue());
	}

}