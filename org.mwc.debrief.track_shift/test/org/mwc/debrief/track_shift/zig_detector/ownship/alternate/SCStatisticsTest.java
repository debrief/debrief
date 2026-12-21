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

package org.mwc.debrief.track_shift.zig_detector.ownship.alternate;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

/**
 * Pins the array and tote helpers of {@link SCStatistics}, including the
 * messages of the range checks.
 */
public class SCStatisticsTest {

	private static final double[] DATA = { 3, -1.5, 7, 2, 2 };

	private static List<Tote> totes() {
		final List<Tote> res = new ArrayList<>();
		for (int i = 0; i < 4; i++) {
			final Tote t = new Tote();
			t.dheading = 10 * i;
			t.dspeed = 5 + i;
			t.dabsolute_time = 1000 + 60 * i;
			res.add(t);
		}
		return res;
	}

	@Test
	public void testArrayStatistics() {
		assertEquals(7, SCStatistics.max(DATA));
		assertEquals(-1.5, SCStatistics.min(DATA));
		assertEquals(2.5, SCStatistics.mean(DATA), 1e-12);
		assertEquals(Math.sqrt(37.0 / 4), SCStatistics.stdev(DATA), 1e-12);
		assertEquals(SCStatistics.stdev(DATA, 0, DATA.length), SCStatistics.stdev(DATA));

		assertEquals(7, SCStatistics.max(DATA, 1, 3));
		assertEquals(-1.5, SCStatistics.min(DATA, 0, 2));
		assertEquals(2, SCStatistics.mean(DATA, 3, 5));
		assertEquals(0, SCStatistics.stdev(DATA, 3, 5));

		// empty input
		assertEquals(-Double.MAX_VALUE, SCStatistics.max(new double[0]));
		assertEquals(Double.MAX_VALUE, SCStatistics.min(new double[0]));
		assertEquals(Double.NaN, SCStatistics.mean(new double[0]));
	}

	@Test
	public void testToteExtraction() {
		final List<Tote> t = totes();
		assertArrayEquals(new double[] { 0, 10, 20, 30 }, SCStatistics.getHeadings(t));
		assertArrayEquals(new double[] { 5, 6, 7, 8 }, SCStatistics.getSpeeds(t));
		assertArrayEquals(new double[] { 1000, 1060, 1120, 1180 }, SCStatistics.getTimes(t));
		assertArrayEquals(new double[] { 0, 60, 120, 180 }, SCStatistics.getRelativeTimes(t));
		assertArrayEquals(new double[] { 10, 20 }, SCStatistics.getHeadings(t, 1, 3));
		assertArrayEquals(new double[] { 8 }, SCStatistics.getSpeeds(t, 3, 4));
		assertArrayEquals(new double[] { 0, 60 }, SCStatistics.getRelativeTimes(t, 2, 4));
		assertArrayEquals(new double[0], SCStatistics.getHeadings(new ArrayList<>()));
	}

	@Test
	public void testRangeCheckMessages() {
		assertEquals("Calling ScStatistics.mean - 'istart' index (-1) is less than 0.",
				assertThrows(IndexOutOfBoundsException.class, () -> SCStatistics.mean(DATA, -1, 2)).getMessage());
		assertEquals("Calling ScStatistics.stdev - 'iend' index (6) is greater than array length.",
				assertThrows(IndexOutOfBoundsException.class, () -> SCStatistics.stdev(DATA, 0, 6)).getMessage());
		assertEquals("Calling ScStatistics.getSpeeds - 'iend' index (5) is greater than array length.",
				assertThrows(IndexOutOfBoundsException.class, () -> SCStatistics.getSpeeds(totes(), 0, 5))
						.getMessage());
		assertEquals("Calling ScStatistics.getTimes - 'istart' (3) is less than 'iend' (1).",
				assertThrows(NegativeArraySizeException.class, () -> SCStatistics.getTimes(totes(), 3, 1))
						.getMessage());
		assertEquals("Calling ScStatistics.getHeadings - 'istart' index (-2) is less than 0.",
				assertThrows(IndexOutOfBoundsException.class, () -> SCStatistics.getHeadings(totes(), -2, 1))
						.getMessage());
		assertEquals("Calling ScStatistics.getRelativeTimes - 'istart' (2) is less than 'iend' (0).",
				assertThrows(NegativeArraySizeException.class, () -> SCStatistics.getRelativeTimes(totes(), 2, 0))
						.getMessage());
		// a reversed range on an array is not checked: the loop just doesn't run
		assertEquals(-Double.MAX_VALUE, SCStatistics.max(DATA, 3, 1));
	}
}
