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

package org.mwc.cmap.xyplot.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.io.StringReader;
import java.io.StringWriter;
import java.util.List;
import java.util.Map;

import org.eclipse.ui.XMLMemento;
import org.junit.jupiter.api.Test;

public final class XYPlotRecipeTest {

	/** write to the text that the workspace holds, and read it back */
	private static XYPlotRecipe roundTrip(final XYPlotRecipe recipe) throws Exception {
		final XMLMemento memento = XMLMemento.createWriteRoot("view");
		recipe.toMemento(memento);
		final StringWriter text = new StringWriter();
		memento.save(text);
		return XYPlotRecipe.fromMemento(XMLMemento.createReadRoot(new StringReader(text.toString())));
	}

	@Test
	public void testRoundTrip() throws Exception {
		final XYPlotRecipe relative = new XYPlotRecipe("doppler",
				Map.of("fNought", "150.25", "speedOfSoundKts", "2951.4"), "HMS <A> & \"B\"",
				List.of("COLLINGWOOD", "Агамемнон", "two  spaces"));
		assertEquals(relative, roundTrip(relative));

		final XYPlotRecipe absolute = new XYPlotRecipe("course", Map.of(), null, List.of("NELSON"));
		assertEquals(absolute, roundTrip(absolute));
	}

	/** such as for a sensor range plot */
	@Test
	public void testNoRecipe() {
		assertNull(XYPlotRecipe.fromMemento(XMLMemento.createWriteRoot("view")));
	}

	/** these are in saved workspaces, so they mustn't change */
	@Test
	public void testCalculationKeys() {
		assertEquals(List.of("depth", "course", "courseRate", "courseRateRate", "speed", "speedRate", "speedRateRate",
				"range", "bearing", "bearingRate", "doppler", "relBearing", "atb"), CalculationCatalogue.keys());
	}
}
