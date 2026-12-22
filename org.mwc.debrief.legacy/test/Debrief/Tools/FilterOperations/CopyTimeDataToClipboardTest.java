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
package Debrief.Tools.FilterOperations;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.Vector;

import org.junit.jupiter.api.Test;

import Debrief.Wrappers.FixWrapper;
import Debrief.Wrappers.TrackWrapper;
import MWC.Algorithms.Conversions;
import MWC.GUI.Properties.DebriefColors;
import MWC.GenericData.HiResDate;
import MWC.GenericData.WatchableList;
import MWC.GenericData.WorldLocation;
import MWC.TacticalData.Fix;

/** The calculated data that is exported for each point of the selected tracks. */
public class CopyTimeDataToClipboardTest {

	private static final long STEP = 60000L;

	/** the columns, in the order they are written */
	private static final int TRACK = 0;
	private static final int TIME = 1;
	private static final int DEPTH = 3;
	private static final int SPEED = 4;
	private static final int SPEED_RATE = 5;
	private static final int SPEED_RATE_RATE = 6;
	private static final int COURSE = 7;
	private static final int COURSE_RATE = 8;
	private static final int COURSE_RATE_RATE = 9;
	private static final int RANGE = 10;
	private static final int BEARING = 11;
	private static final int COLOR = 15;
	private static final int PRIMARY_NAME = 17;

	/** a track heading north, with a point a minute */
	private static TrackWrapper track(final String name, final double lat, final double depth, final Color color,
			final double[] speeds, final double[] courses) {
		final TrackWrapper res = new TrackWrapper();
		res.setName(name);
		for (int i = 0; i < speeds.length; i++) {
			final WorldLocation loc = new WorldLocation(lat, 0, depth);
			final Fix fix = new Fix(new HiResDate(i * STEP), loc, Conversions.Degs2Rads(courses[i]),
					Conversions.Kts2Yps(speeds[i]));
			final FixWrapper wrapper = new FixWrapper(fix);
			wrapper.setColor(color);
			res.addFix(wrapper);
		}
		return res;
	}

	private static List<String[]> export(final TrackWrapper primary, final TrackWrapper... tracks) {
		final CopyTimeDataToClipboard exporter = new CopyTimeDataToClipboard() {
			@Override
			public WatchableList getPrimary() {
				return primary;
			}
		};
		exporter.setTracks(new Vector<WatchableList>(List.of(tracks)));
		exporter.setPeriod(new HiResDate(0), new HiResDate(10 * STEP));

		final String[] lines = exporter.createText(primary).split("\n");
		final List<String[]> res = new ArrayList<>();
		for (final String line : lines) {
			res.add(line.split("\t", -1));
		}
		return res;
	}

	private static double number(final String text) {
		return Double.parseDouble(text.replace(',', '.'));
	}

	private final TrackWrapper primary = track("PRIMARY", 0, 10, DebriefColors.RED, new double[] { 5, 5, 5, 5 },
			new double[] { 90, 90, 90, 90 });

	private final TrackWrapper secondary = track("SECONDARY", 1, 50, DebriefColors.BLUE, new double[] { 10, 16, 16, 16 },
			new double[] { 10, 40, 40, 40 });

	@Test
	void rowsHoldTheirOwnTracksData() {
		final List<String[]> rows = export(primary, primary, secondary);
		assertEquals("Depth(metres)", rows.get(0)[DEPTH]);
		assertEquals(9, rows.size(), "a header, and four points for each track");

		final String[] first = rows.get(1);
		assertEquals("PRIMARY", first[TRACK]);
		assertEquals(10, number(first[DEPTH]), 0.01);
		assertEquals(5, number(first[SPEED]), 0.01);
		assertEquals(90, number(first[COURSE]), 0.01);
		assertEquals("Red", first[COLOR]);
		assertTrue(first[RANGE].isBlank(), "no range from the primary to itself");

		final String[] other = rows.get(5);
		assertEquals("SECONDARY", other[TRACK]);
		assertEquals(50, number(other[DEPTH]), 0.01);
		assertEquals(10, number(other[SPEED]), 0.01);
		assertEquals(10, number(other[COURSE]), 0.01);
		assertEquals("Blue", other[COLOR]);
	}

	@Test
	void relativeDataIsStillFromThePrimary() {
		final String[] row = export(primary, secondary).get(1);
		assertEquals(0, number(row[BEARING]), 0.01, "the secondary is due north of the primary");
		assertTrue(number(row[RANGE]) > 100000, "one degree away, in yards: " + row[RANGE]);
		assertEquals(primary.getNearestTo(new HiResDate(0))[0].getName(), row[PRIMARY_NAME]);
	}

	@Test
	void ratesAreRates() {
		final List<String[]> rows = export(primary, secondary);
		// 6 knots and 30 degrees in the first minute, then steady
		assertEquals(6 / 60d, number(rows.get(2)[SPEED_RATE]), 0.00001);
		assertEquals(30 / 60d, number(rows.get(2)[COURSE_RATE]), 0.00001);
		assertEquals(0, number(rows.get(4)[SPEED_RATE]), 0.00001);
		assertEquals(0, number(rows.get(4)[COURSE_RATE]), 0.00001);
		// and that rate drops to zero over the next minute
		assertEquals(-0.1 / 60d, number(rows.get(3)[SPEED_RATE_RATE]), 0.00001);
		assertEquals(-0.5 / 60d, number(rows.get(3)[COURSE_RATE_RATE]), 0.00001);
	}

	@Test
	void turningThroughNorth() {
		final TrackWrapper turning = track("TURNING", 1, 50, DebriefColors.BLUE, new double[] { 5, 5, 5, 5 },
				new double[] { 357, 0, 3, 357 });
		final List<String[]> rows = export(primary, turning);
		assertEquals(3 / 60d, number(rows.get(2)[COURSE_RATE]), 0.00001);
		assertEquals(3 / 60d, number(rows.get(3)[COURSE_RATE]), 0.00001);
		assertEquals(6 / 60d, number(rows.get(4)[COURSE_RATE]), 0.00001, "and back again");
	}

	@Test
	void tooFewPointsForARate() {
		final TrackWrapper brief = track("BRIEF", 1, 50, DebriefColors.BLUE, new double[] { 10, 16 }, new double[] { 10, 40 });
		final String[] row = export(primary, brief).get(2);
		assertEquals(16, number(row[SPEED]), 0.01);
		assertTrue(row[SPEED_RATE].isBlank(), "no rate from two points");
		assertTrue(row[COURSE_RATE_RATE].isBlank(), "no rate from two points");
	}

	@Test
	void trackWithNoDataInThePeriod() {
		final TrackWrapper later = new TrackWrapper();
		later.setName("LATER");
		final FixWrapper fix = new FixWrapper(
				new Fix(new HiResDate(100 * STEP), new WorldLocation(0, 0, 0), 0, 0));
		later.addFix(fix);
		assertEquals(5, export(primary, later, secondary).size(), "the header and the secondary's points");
	}

	@Test
	void ownDataNeedsNoPrimaryPoint() {
		final String[] row = export(new TrackWrapper(), secondary).get(1);
		assertTrue(!row[TIME].isBlank(), "the time is shown");
		assertEquals(10, number(row[SPEED]), 0.01);
		assertTrue(row[RANGE].isBlank(), "nothing to measure the range from");
		assertEquals("n/a", row[PRIMARY_NAME]);
	}
}
