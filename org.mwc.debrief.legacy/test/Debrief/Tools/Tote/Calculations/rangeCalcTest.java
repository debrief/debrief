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
package Debrief.Tools.Tote.Calculations;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.function.Supplier;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import Debrief.ReaderWriter.Replay.ImportReplay;
import Debrief.ReaderWriter.Replay.ImportReplayTest;
import MWC.GUI.Properties.UnitsPropertyEditor;

/**
 * where the range calculation gets its units from
 */
public class rangeCalcTest {

	private static void useUnits(final Supplier<String> units) {
		rangeCalc.init(new ImportReplayTest.TestParent(ImportReplay.IMPORT_AS_OTG, 0L) {
			@Override
			public String getProperty(final String name) {
				return UnitsPropertyEditor.UNITS_PROPERTY.equals(name) ? units.get() : null;
			}
		});
	}

	@AfterEach
	void tearDown() {
		rangeCalc.init(null);
	}

	/** they may belong to the active plot, so they can change at any time (#5467) */
	@Test
	void unitsFollowThePreferenceAtOnce() {
		final String[] units = { "km" };
		useUnits(() -> units[0]);
		final rangeCalc calc = new rangeCalc();
		assertEquals("km", calc.getUnits());
		units[0] = "nm";
		assertEquals("nm", calc.getUnits());
	}

	@Test
	void unitsCanBeFixed() {
		useUnits(() -> "km");
		assertEquals("m", new rangeCalc("m").getUnits());
		assertEquals("km", new rangeCalc(null).getUnits());
	}

	@Test
	void yardsAreTheFallback() {
		useUnits(() -> "");
		assertEquals("yd", new rangeCalc().getUnits());
		useUnits(() -> null);
		assertEquals("yd", new rangeCalc().getUnits());
	}
}
