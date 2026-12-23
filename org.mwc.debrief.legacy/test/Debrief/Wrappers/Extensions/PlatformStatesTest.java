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
package Debrief.Wrappers.Extensions;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.util.List;

import org.junit.jupiter.api.Test;

import Debrief.Wrappers.TrackWrapper;
import Debrief.Wrappers.Extensions.PlatformStates.Reading;
import Debrief.Wrappers.Extensions.PlatformStates.StateKey;
import Debrief.Wrappers.Track.LightweightTrackWrapper;

/** the rules for state values (#1415) */
public class PlatformStatesTest {

	private static final StateKey PITCH = new StateKey("pitch", "degs");

	private static PlatformStates pitch(final AdditionalProvider track) {
		final PlatformStates res = PlatformStates.of(track);
		assertTrue(res.merge(PITCH, List.of(new Reading(1000, -2.5), new Reading(61000, -3.0))));
		return res;
	}

	@Test
	public void testHoldAndInterpolate() {
		final PlatformStates states = pitch(new TrackWrapper());
		assertEquals(-2.5, states.valueAt(PITCH, 1000, false));
		assertEquals(-2.5, states.valueAt(PITCH, 31000, false), "held from the last reading");
		assertEquals(-2.75, states.valueAt(PITCH, 31000, true), 1e-9, "interpolated");
		assertEquals(-3.0, states.valueAt(PITCH, 61000, true));
		assertTrue(Double.isNaN(states.valueAt(PITCH, 999, false)), "nothing before the first reading");
		assertTrue(Double.isNaN(states.valueAt(PITCH, 61001, true)), "nothing after the last reading");
		assertTrue(Double.isNaN(states.valueAt(new StateKey("roll", "degs"), 1000, false)), "no such value");
		assertTrue(Double.isNaN(states.valueAt(new StateKey("pitch", "rads"), 1000, false)), "other units");
	}

	@Test
	public void testMergeSortsAndLaterWins() {
		final PlatformStates states = PlatformStates.of(new TrackWrapper());
		states.merge(PITCH, List.of(new Reading(3000, 3), new Reading(1000, 1), new Reading(1000, 11)));
		states.merge(PITCH, List.of(new Reading(2000, 2), new Reading(3000, 33)));
		final List<Reading> readings = states.readings(PITCH);
		assertEquals(3, readings.size());
		assertEquals(1000, readings.get(0).getTime());
		assertEquals(11, readings.get(0).getValue(), "the later line wins");
		assertEquals(2, readings.get(1).getValue());
		assertEquals(33, readings.get(2).getValue(), "the later load wins");
		assertEquals(1, states.folder(false).size(), "one series, not a second copy");
	}

	@Test
	public void testUnitsClash() {
		final PlatformStates states = pitch(new TrackWrapper());
		assertFalse(states.merge(new StateKey("pitch", "rads"), List.of(new Reading(5000, 0.1))));
		assertEquals(List.of(PITCH), states.keys());
		assertEquals("degs", states.unitsOf("pitch"));
		assertEquals(2, states.readings(PITCH).size());
	}

	@Test
	public void testKeysAndTitles() {
		final PlatformStates states = pitch(new LightweightTrackWrapper());
		states.merge(new StateKey("shaft rate", "rpm"), List.of(new Reading(0, 12.5)));
		states.merge(new StateKey("snorting", PlatformStates.NO_UNITS), List.of(new Reading(0, 1)));
		assertEquals(List.of("pitch (degs)", "shaft rate (rpm)", "snorting"),
				states.keys().stream().map(StateKey::title).toList());
	}

	@Test
	public void testIds() {
		final StateKey odd = new StateKey("shaft: rate %", "r/m (x:y)");
		assertTrue(StateKey.isId(odd.toId()));
		assertEquals(odd, StateKey.fromId(odd.toId()));
		assertFalse(StateKey.isId("depth"));
	}

	@Test
	public void testEmptyAndCleared() {
		final TrackWrapper track = new TrackWrapper();
		final PlatformStates states = PlatformStates.of(track);
		assertFalse(states.hasReadings());
		assertTrue(states.keys().isEmpty());
		pitch(track);
		assertTrue(states.hasReadings());
		states.remove(PITCH);
		assertFalse(states.hasReadings());
		pitch(track);
		states.clear();
		assertFalse(states.hasReadings());
	}

	@Test
	public void testMergedTracksKeepTheirValues() {
		final TrackWrapper first = new TrackWrapper();
		first.setName("FIRST");
		first.addFix(new Debrief.Wrappers.FixWrapper(new MWC.TacticalData.Fix(new MWC.GenericData.HiResDate(1000),
				new MWC.GenericData.WorldLocation(1, 1, 0), 1, 1)));
		final TrackWrapper second = new TrackWrapper();
		second.setName("SECOND");
		second.addFix(new Debrief.Wrappers.FixWrapper(new MWC.TacticalData.Fix(
				new MWC.GenericData.HiResDate(90000), new MWC.GenericData.WorldLocation(1, 1, 0), 1, 1)));
		pitch(first);
		PlatformStates.of(second).merge(PITCH, List.of(new Reading(90000, 4)));
		PlatformStates.of(second).merge(new StateKey("roll", "rads"), List.of(new Reading(90000, 0.1)));
		final TrackWrapper merged = new TrackWrapper();
		merged.setName("MERGED");
		TrackWrapper.mergeTracks(merged, new MWC.GUI.Layers(), new MWC.GUI.Editable[] { first, second }, null);
		final PlatformStates states = PlatformStates.of(merged);
		assertEquals(List.of(PITCH, new StateKey("roll", "rads")), states.keys());
		assertEquals(3, states.readings(PITCH).size());

		final TrackWrapper clash = new TrackWrapper();
		PlatformStates.of(clash).merge(new StateKey("roll", "degs"), List.of(new Reading(1, 1)));
		assertEquals(List.of(new StateKey("roll", "rads")), PlatformStates.of(second).copyInto(PlatformStates.of(clash)));
	}

	@Test
	public void testFormat() {
		assertEquals("-2.5", PlatformStates.format(-2.5));
		assertEquals("12.346", PlatformStates.format(12.34567));
		assertEquals("3", PlatformStates.format(3.0));
	}

	/** tracks are copied and pasted by serialising them */
	@Test
	public void testSerialised() throws Exception {
		final TrackWrapper track = new TrackWrapper();
		track.setName("NELSON");
		pitch(track);
		final ByteArrayOutputStream bos = new ByteArrayOutputStream();
		try (ObjectOutputStream os = new ObjectOutputStream(bos)) {
			os.writeObject(track);
		}
		final TrackWrapper copy;
		try (ObjectInputStream is = new ObjectInputStream(new ByteArrayInputStream(bos.toByteArray()))) {
			copy = (TrackWrapper) is.readObject();
		}
		final PlatformStates states = PlatformStates.of(copy);
		assertEquals(List.of(PITCH), states.keys());
		assertEquals(-2.75, states.valueAt(PITCH, 31000, true), 1e-9);
	}
}
