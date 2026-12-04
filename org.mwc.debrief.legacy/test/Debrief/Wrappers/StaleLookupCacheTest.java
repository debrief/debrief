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

package Debrief.Wrappers;

import static org.junit.jupiter.api.Assertions.*;

import java.awt.Color;
import java.util.Enumeration;

import MWC.GUI.Editable;
import MWC.GenericData.HiResDate;
import MWC.GenericData.Watchable;
import MWC.GenericData.WorldLocation;
import MWC.TacticalData.Fix;
import org.junit.jupiter.api.Test;

/**
 * getNearestTo() caches its last answer. These tests check that the caches
 * are cleared when the items behind them change, so that a lookup never
 * returns a fix or cut that has been removed, or fails to find one that is
 * there.
 */
public final class StaleLookupCacheTest {

	private static final long T0 = 1_000_000_000L;

	private static boolean contains(final Enumeration<Editable> items, final Object item) {
		while (items.hasMoreElements()) {
			if (items.nextElement() == item) {
				return true;
			}
		}
		return false;
	}

	private static TrackWrapper createOwnship() {
		final TrackWrapper track = new TrackWrapper();
		track.setName("ownship");
		// fixes at an irregular interval, so a resample replaces them all
		for (int i = 0; i < 30; i++) {
			track.addFix(new FixWrapper(
					new Fix(new HiResDate(T0 + i * 8370L), new WorldLocation(1 + i * 0.001, 1, 0), 0.5, 3)));
		}
		return track;
	}

	private static SensorWrapper createSensor(final TrackWrapper host) {
		final SensorWrapper sensor = new SensorWrapper("sensor");
		sensor.setHost(host);
		for (int i = 0; i < 5; i++) {
			sensor.add(new SensorContactWrapper(host.getName(), new HiResDate(T0 + i * 60000L), null, 200d + i,
					null, null, null, Color.RED, "cut " + i, 0, sensor.getName()));
		}
		host.add(sensor);
		return sensor;
	}

	@Test
	public void testTrackLookupAfterResample() {
		final TrackWrapper track = createOwnship();

		// a lookup part way along caches an iterator over the current fixes
		assertEquals(1, track.getNearestTo(new HiResDate(T0 + 7000)).length, "found fix before resample");

		// resampling replaces every fix
		track.setResampleDataAt(new HiResDate(5000));

		final Watchable[] res = track.getNearestTo(new HiResDate(T0 + 20000));
		assertEquals(1, res.length, "found fix after resample");
		assertTrue(contains(track.getPositionIterator(), res[0]), "fix is one of the resampled fixes");
	}

	@Test
	public void testSensorLookupAfterResample() {
		final TrackWrapper track = createOwnship();
		final SensorWrapper sensor = createSensor(track);
		final HiResDate dtg = new HiResDate(T0 + 120000);

		final Watchable before = sensor.getNearestTo(dtg)[0];

		// resampling the track also replaces the sensor cuts
		track.setResampleDataAt(new HiResDate(5000));

		final Watchable after = sensor.getNearestTo(dtg)[0];
		assertNotSame(before, after, "old cut not returned");
		assertTrue(contains(sensor.elements(), after), "cut is one of the resampled cuts");
	}

	@Test
	public void testSensorLookupAfterDeletingCut() {
		final TrackWrapper track = createOwnship();
		final SensorWrapper sensor = createSensor(track);
		final HiResDate dtg = new HiResDate(T0 + 120000);

		final Watchable cut = sensor.getNearestTo(dtg)[0];
		sensor.removeElement((Editable) cut);

		final Watchable[] res = sensor.getNearestTo(dtg);
		assertEquals(1, res.length, "found the next cut");
		assertNotSame(cut, res[0], "deleted cut not returned");
		assertTrue(contains(sensor.elements(), res[0]), "cut is still in the sensor");
	}
}
