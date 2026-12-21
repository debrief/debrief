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

import java.util.Vector;

import MWC.GUI.CanvasType;
import MWC.GUI.Shapes.Symbols.PlainSymbol;
import MWC.GenericData.WorldLocation;

public class FishingVesselSym extends ScreenScaledSym {

	/**
	 *
	 */
	private static final long serialVersionUID = 1L;

	@Override
	public PlainSymbol create() {
		return new FishingVesselSym();
	}

	@Override
	protected Vector<double[][]> getCoords() {
		final Vector<double[][]> hullLines = new Vector<double[][]>();

		hullLines.add(
				new double[][] { { -9, -4 }, { 9, -4 }, { 8.9, -1.45 }, { 7.91, 0.3 }, { 6.74, 1.1 }, { 4.08, 3.41 },
						{ 0, 4.02 }, { -4.08, 3.41 }, { -6.74, 1.1 }, { -7.91, 0.3 }, { -8.9, -1.45 }, { -9, -4 } });

		return hullLines;

	}

	@Override
	public String getType() {
		return "Fishing_Vessel";
	}

	@Override
	public void paint(final CanvasType dest, final WorldLocation theLocation, final double direction) {
		// override the scale values
		super.setScaleVal(1);
		super.paint(dest, theLocation, direction);
	}

}
