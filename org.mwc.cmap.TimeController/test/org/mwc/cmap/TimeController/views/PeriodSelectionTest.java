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
package org.mwc.cmap.TimeController.views;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import MWC.GenericData.HiResDate;
import MWC.GenericData.TimePeriod;

public class PeriodSelectionTest {

	/** #5133: a narrowed (e.g. restored) selection survives more data arriving */
	@Test
	public void testSelectionAfterPeriodChange() {
		final TimePeriod all = period(0, 100);
		final TimePeriod chosen = period(20, 40);

		// nothing set yet, or everything selected: follow the data
		assertEquals(period(0, 200), PeriodSelection.afterPeriodChange(null, null, period(0, 200)));
		assertEquals(period(0, 200), PeriodSelection.afterPeriodChange(all, period(0, 100), period(0, 200)));

		// narrowed: keep it
		assertEquals(chosen, PeriodSelection.afterPeriodChange(all, chosen, period(0, 200)));
		// trimmed to the new data
		assertEquals(period(30, 40), PeriodSelection.afterPeriodChange(all, chosen, period(30, 200)));
		// no overlap left: follow the data
		assertEquals(period(50, 200), PeriodSelection.afterPeriodChange(all, chosen, period(50, 200)));
	}

	private static TimePeriod period(final long startSecs, final long endSecs) {
		return new TimePeriod.BaseTimePeriod(new HiResDate(startSecs * 1000), new HiResDate(endSecs * 1000));
	}
}
