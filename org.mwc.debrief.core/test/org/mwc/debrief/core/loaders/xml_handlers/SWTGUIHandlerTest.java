/*******************************************************************************
 * Debrief - the Open Source Maritime Analysis Application
 * http://debrief.info
 *
 * (C) 2000-2026, Deep Blue C Technology Ltd
 *
 * This library is free software; you can redistribute it and/or
 * modify it under the terms of the Eclipse Public License v1.0
 * (http://www.eclipse.org/legal/epl-v10.html)
 *
 * This library is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.
 *******************************************************************************/
package org.mwc.debrief.core.loaders.xml_handlers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.mwc.cmap.core.PlotPreferences;

import Debrief.ReaderWriter.XML.GUIHandler.ComponentDetails;

/**
 * a plot's own preferences are kept in its DPF file (#5467)
 */
public class SWTGUIHandlerTest {

	private final PlotPreferences _preferences = new PlotPreferences();
	private final ComponentDetails _details = new ComponentDetails();

	@Test
	void preferencesAreKept() {
		_preferences.setRangeUnits("nm");
		_preferences.setNarrativeFormat("HHmm.ss");
		SWTGUIHandler.storePreferences(_preferences, _details);

		final PlotPreferences read = new PlotPreferences();
		SWTGUIHandler.readPreferences(_details, read);
		assertEquals("nm", read.getRangeUnits());
		assertEquals("HHmm.ss", read.getNarrativeFormat());
	}

	@Test
	void nothingIsStoredForOtherPlots() {
		SWTGUIHandler.storePreferences(_preferences, _details);
		assertTrue(_details.properties.isEmpty());
		SWTGUIHandler.readPreferences(_details, _preferences);
		assertNull(_preferences.getRangeUnits());
		assertNull(_preferences.getNarrativeFormat());
	}

	@Test
	void unknownValuesAreSkipped() {
		_details.addProperty("RangeUnits", "furlongs");
		_details.addProperty("NarrativeDateFormat", "QQQ");
		SWTGUIHandler.readPreferences(_details, _preferences);
		assertNull(_preferences.getRangeUnits());
		assertNull(_preferences.getNarrativeFormat());
	}
}
