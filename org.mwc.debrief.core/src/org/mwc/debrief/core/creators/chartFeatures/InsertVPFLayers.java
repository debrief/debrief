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

import MWC.GUI.PlainChart;
import MWC.GUI.Plottable;
import MWC.GUI.Tools.Palette.CreateVPFLayers;
import MWC.GUI.VPF.VPFDatabase;

/**
 * @author ian.mayo
 *
 */
public class InsertVPFLayers extends CoreInsertChartFeature {

	public InsertVPFLayers() {
		// tell our parent that we want to be inserted as a top-level layer
		super(false);
	}

	/**
	 * @return
	 */
	@Override
	protected Plottable getPlottable(final PlainChart theChart) {
		final VPFDatabase database = CreateVPFLayers.createMyLibrary(true);
		if (database == null || database.size() == 0) {
			CorePlugin.showMessage("VPF Layers",
					"No VPF data was found.\n\nSet the folder that holds it (the one with a \"lat\" file in it) in\n"
							+ "Window > Preferences > Maritime Analysis > VPF");
			return null;
		}
		return database;
	}

}
