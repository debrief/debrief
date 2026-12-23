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

package org.mwc.debrief.core.creators.chartFeatures;

import org.mwc.cmap.core.CorePlugin;

import MWC.GUI.Layer;
import MWC.GUI.PlainChart;
import MWC.GUI.Plottable;
import MWC.GUI.Tools.Palette.CreateTOPO;

/**
 * @author ian.mayo
 *
 */
public class InsertETOPO extends CoreInsertChartFeature {

	public InsertETOPO() {
		// tell our parent that we want to be inserted as a top-level layer
		super(true);
	}

	/**
	 * @return
	 */
	@Override
	protected Plottable getPlottable(final PlainChart theChart) {
		final Layer res = CreateTOPO.load2MinBathyData();
		if (res == null) {
			CorePlugin.showMessage("ETOPO",
					"The ETOPO data file, ETOPO2.raw, was not found.\n\nSet the folder that holds it in\n"
							+ "Window > Preferences > Maritime Analysis > ETOPO");
		}
		return res;
	}

}
