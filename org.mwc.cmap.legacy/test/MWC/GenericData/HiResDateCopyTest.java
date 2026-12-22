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
package MWC.GenericData;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.TimeZone;

import org.junit.jupiter.api.Test;

import MWC.Utilities.TextFormatting.GMTDateFormat;

/** CR-092: copying the time or date part works in GMT, whatever the machine's zone */
public class HiResDateCopyTest {

	private static final GMTDateFormat DF = new GMTDateFormat("yyyy-MM-dd HH:mm:ss");

	private static HiResDate at(final String s) throws Exception {
		return new HiResDate(DF.parse(s));
	}

	@Test
	public void testCopyInAnyZone() throws Exception {
		final TimeZone before = TimeZone.getDefault();
		try {
			for (final String zone : new String[] { "GMT", "Europe/London", "America/New_York", "Asia/Kolkata" }) {
				TimeZone.setDefault(TimeZone.getTimeZone(zone));
				// a summer date, so London is on BST
				final HiResDate source = at("2024-07-01 23:30:00");
				final HiResDate target = at("2024-01-15 02:00:00");
				assertEquals("2024-01-15 23:30:00", DF.format(HiResDate.copyOnlyTime(source, target).getDate()), zone);
				assertEquals("2024-07-01 02:00:00", DF.format(HiResDate.copyOnlyDate(source, target).getDate()), zone);
			}
		} finally {
			TimeZone.setDefault(before);
		}
	}
}
