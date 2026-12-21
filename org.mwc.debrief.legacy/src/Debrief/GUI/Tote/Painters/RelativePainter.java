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

package Debrief.GUI.Tote.Painters;

// Copyright MWC 2000, Debrief 3 Project

import Debrief.GUI.Tote.AnalysisTote;
import MWC.GUI.Layers;
import MWC.GUI.PlainChart;

public final class RelativePainter extends SnailPainter {

	///////////////////////////////////
	// constructorsna
	//////////////////////////////////
	public RelativePainter(final PlainChart theChart, final Layers theData, final AnalysisTote theTote) {
		super(theChart, theData, theTote, "Relative");
	}

	//
	@Override
	public final void steppingModeChanged(final boolean on) {
		// inform the parent
		super.steppingModeChanged(on);

		// are we now on?
		if (on) {
			// we have been switched on, set to relative
			super._theChart.getCanvas().getProjection().setPrimaryOriented(true);
		} else {
			// no, we have been switched off, reset the relative projection
			super._theChart.getCanvas().getProjection().setPrimaryOriented(false);
		}

	}

	@Override
	public final String toString() {
		return "Relative";
	}
}
