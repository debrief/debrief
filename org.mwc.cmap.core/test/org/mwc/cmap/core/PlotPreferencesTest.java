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
package org.mwc.cmap.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

/**
 * a plot can have preferences of its own (#5467). The active plot's are covered
 * by the UI tests, since they need a workbench
 */
public class PlotPreferencesTest {

	@Test
	void aPlotIsDrawnWithItsOwnUnits() {
		final PlotPreferences plot = new PlotPreferences();
		plot.setRangeUnits("km");
		final PlotPreferences other = new PlotPreferences();

		assertNull(PlotPreferences.currentRangeUnits(), "no plot");
		plot.draw(() -> {
			assertEquals("km", PlotPreferences.currentRangeUnits());
			other.draw(() -> assertNull(PlotPreferences.currentRangeUnits(), "uses the analyst's"));
			assertEquals("km", PlotPreferences.currentRangeUnits());
		});
		assertNull(PlotPreferences.currentRangeUnits());
	}

	@Test
	void unitsAreForgottenIfDrawingFails() {
		final PlotPreferences plot = new PlotPreferences();
		plot.setRangeUnits("km");
		assertThrows(IllegalStateException.class, () -> plot.draw(() -> {
			throw new IllegalStateException();
		}));
		assertNull(PlotPreferences.currentRangeUnits());
	}

	@Test
	void listenersHearRealChanges() {
		final PlotPreferences plot = new PlotPreferences();
		final List<String> heard = new ArrayList<>();
		plot.addPropertyChangeListener(evt -> heard.add(evt.getPropertyName() + "=" + evt.getNewValue()));
		plot.setRangeUnits(null);
		plot.setRangeUnits("m");
		plot.setRangeUnits("m");
		plot.setNarrativeFormat("HHmm");
		plot.setRangeUnits(null);
		assertEquals(List.of("RangeUnits=m", "NarrativeDateFormat=HHmm", "RangeUnits=null"), heard);
	}
}
