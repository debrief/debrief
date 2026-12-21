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

package Debrief.ReaderWriter.Replay;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.text.ParseException;
import java.util.StringTokenizer;

import org.junit.jupiter.api.Test;

import MWC.GenericData.WorldLocation;

public class ReplayLocationTest {

	private static final double TOL = 1e-9;

	private static WorldLocation read(final String text, final String rest) throws ParseException {
		final StringTokenizer st = new StringTokenizer(text);
		final WorldLocation res = ReplayLocation.read(st);
		assertEquals(rest, st.hasMoreTokens() ? st.nextToken("\r").trim() : "", "tokens left over");
		return res;
	}

	@Test
	public void readsSeparateHemisphere() throws ParseException {
		final WorldLocation loc = read("21 53 52.1 N 021 53 52.1 W 12 hello", "12 hello");
		assertEquals(21 + 53 / 60d + 52.1 / 3600d, loc.getLat(), TOL);
		assertEquals(-(21 + 53 / 60d + 52.1 / 3600d), loc.getLong(), TOL);
		assertEquals(0, loc.getDepth(), TOL);
	}

	@Test
	public void readsHemisphereJoinedToLongitude() throws ParseException {
		final WorldLocation loc = read("00 03 38.21 S030 00 33.79 E", "");
		assertEquals(-(3 / 60d + 38.21 / 3600d), loc.getLat(), TOL);
		assertEquals(30 + 33.79 / 3600d, loc.getLong(), TOL);
	}

	@Test
	public void threeCharacterHemisphereTokenIsTheHemisphereOnly() throws ParseException {
		// a token of 3 characters or fewer is taken as the hemisphere alone: the "12" is dropped
		final WorldLocation loc = read("10 0 0 N12 5 0 0 E", "");
		assertEquals(10, loc.getLat(), TOL);
		assertEquals(5, loc.getLong(), TOL);
	}

	@Test
	public void rejectsBadNumbers() {
		assertThrows(ParseException.class, () -> read("ab 0 0 N 0 0 0 E", ""));
	}
}
