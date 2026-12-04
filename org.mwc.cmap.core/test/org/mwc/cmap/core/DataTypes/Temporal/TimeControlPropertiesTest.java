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

package org.mwc.cmap.core.DataTypes.Temporal;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/**
 * #5226: analysts can choose the Time Controller's default DTG format
 */
public class TimeControlPropertiesTest {

	@Test
	public void testDefaultFormatIndex() {
		assertEquals(3, TimeControlProperties.defaultFormatIndex(null), "ddHHmm when no preference");
		assertEquals(3, TimeControlProperties.defaultFormatIndex("nonsense"), "ddHHmm when unknown");
		assertEquals(4, TimeControlProperties.defaultFormatIndex("ddHHmm:ss"), "with seconds");
		assertEquals(6, TimeControlProperties.defaultFormatIndex("yy/MM/dd HH:mm:ss"), "full date");
	}

	@Test
	public void testNewPropertiesUseDefault() {
		// outside Debrief there's no preference store, so we get ddHHmm
		final TimeControlProperties props = new TimeControlProperties();
		assertEquals("ddHHmm", props.getDTGFormat());
	}
}
