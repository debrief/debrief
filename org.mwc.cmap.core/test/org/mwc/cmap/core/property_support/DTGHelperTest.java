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

package org.mwc.cmap.core.property_support;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.mwc.cmap.core.property_support.DTGHelper.DTGPropertySource;

import MWC.GenericData.HiResDate;

/**
 * #1788: start and end times of a label added from the GUI couldn't be set
 */
public class DTGHelperTest {

	@Test
	public void testUnsetDateCanBeEntered() {
		for (final HiResDate unset : new HiResDate[] { null, HiResDate.NULL_DATE }) {
			final DTGPropertySource src = new DTGPropertySource(unset);
			assertEquals("dd/MMM/yyyy", src.getPropertyValue(DTGPropertySource.ID_DATE), "shows format hint");
			assertEquals("HH:mm:ss", src.getPropertyValue(DTGPropertySource.ID_TIME), "shows format hint");
			assertEquals(HiResDate.NULL_DATE, src.getValue(), "still unset");

			src.setPropertyValue(DTGPropertySource.ID_DATE, "04/Dec/2026");
			src.setPropertyValue(DTGPropertySource.ID_TIME, "12:34:56");
			assertEquals("04/Dec/2026", src.getPropertyValue(DTGPropertySource.ID_DATE), "shows the entered date");
			assertEquals("12:34:56", src.getPropertyValue(DTGPropertySource.ID_TIME), "shows the entered time");

			final HiResDate res = src.getValue();
			assertEquals(1796387696000L, res.getDate().getTime(), "date and time combined");
		}
	}

	@Test
	public void testDateOnlyGivesMidnight() {
		final DTGPropertySource src = new DTGPropertySource(HiResDate.NULL_DATE);
		src.setPropertyValue(DTGPropertySource.ID_DATE, "04/Dec/2026");
		// the format hint coming back from the cell is not a value
		src.setPropertyValue(DTGPropertySource.ID_TIME, "HH:mm:ss");
		assertEquals(1796342400000L, src.getValue().getDate().getTime(), "midnight");
		assertTrue(src.getValue().getMicros() > 0);
	}

	@Test
	public void testSetDateIsShown() {
		final DTGPropertySource src = new DTGPropertySource(new HiResDate(1796387696000L));
		assertEquals("04/Dec/2026", src.getPropertyValue(DTGPropertySource.ID_DATE));
		assertEquals("12:34:56", src.getPropertyValue(DTGPropertySource.ID_TIME));
	}
}
