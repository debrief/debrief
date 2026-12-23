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

import java.awt.Color;
import java.util.List;

import org.jfree.data.time.TimeSeries;
import org.jfree.data.time.TimeSeriesCollection;
import org.junit.jupiter.api.Test;

import Debrief.Tools.FilterOperations.StateDataset;
import Debrief.Wrappers.FixWrapper;
import Debrief.Wrappers.TrackWrapper;
import Debrief.Wrappers.Extensions.PlatformStates;
import Debrief.Wrappers.Extensions.PlatformStates.Reading;
import Debrief.Wrappers.Extensions.PlatformStates.StateKey;
import Debrief.Wrappers.Track.LightweightTrackWrapper;
import MWC.GenericData.HiResDate;
import MWC.GenericData.Watchable;
import MWC.GenericData.WatchableList;
import MWC.GenericData.WorldLocation;
import MWC.TacticalData.Fix;

/** state values in the tote and in XY plots (#1415) */
public class StateCalcTest {

	private static final StateKey PITCH = new StateKey("pitch", "degs");
	private static final long T0 = 818744400000L;
	private static final long MIN = 60000L;

	private static FixWrapper fix(final long time) {
		return new FixWrapper(new Fix(new HiResDate(time), new WorldLocation(22, -21, 0), 1, 2));
	}

	/** positions every minute for 5 minutes, and pitch at 1 and 2 minutes */
	private static TrackWrapper nelson() {
		final TrackWrapper res = new TrackWrapper();
		res.setName("NELSON");
		res.setColor(Color.red);
		for (int i = 0; i <= 5; i++) {
			res.addFix(fix(T0 + i * MIN));
		}
		PlatformStates.of(res).merge(PITCH, List.of(new Reading(T0 + MIN, -2.5), new Reading(T0 + 2 * MIN, -3.0)));
		return res;
	}

	private static String toteValue(final WatchableList track, final long time) {
		final HiResDate dtg = new HiResDate(time);
		final Watchable[] near = track.getNearestTo(dtg);
		return new StateCalc(PITCH).update(near.length > 0 ? near[0] : null, null, dtg);
	}

	@Test
	public void testTote() {
		final TrackWrapper nelson = nelson();
		assertEquals("pitch (degs)", new StateCalc(PITCH).getTitle());
		assertEquals("degs", new StateCalc(PITCH).getUnits());
		assertEquals("-2.5", toteValue(nelson, T0 + MIN));
		assertEquals("-2.5", toteValue(nelson, T0 + MIN + 30000), "held");
		assertEquals(" ", toteValue(nelson, T0 + 30000), "before the first reading");
		assertEquals(" ", toteValue(nelson, T0 + 3 * MIN), "after the last reading");
		nelson.setInterpolatePoints(true);
		assertEquals("-2.75", toteValue(nelson, T0 + MIN + 30000), "interpolated");

		// a track with no pitch is blank
		final TrackWrapper other = new TrackWrapper();
		other.setName("OTHER");
		other.addFix(fix(T0));
		other.addFix(fix(T0 + 5 * MIN));
		assertEquals(" ", toteValue(other, T0 + MIN));
	}

	@Test
	public void testToteForATrackInALayer() {
		final LightweightTrackWrapper sub = new LightweightTrackWrapper("SUB1", true, true, Color.blue, 0);
		for (int i = 0; i <= 5; i++) {
			sub.add(fix(T0 + i * MIN));
		}
		PlatformStates.of(sub).merge(PITCH, List.of(new Reading(T0 + MIN, 1), new Reading(T0 + 3 * MIN, 3)));
		assertEquals("1", toteValue(sub, T0 + 2 * MIN), "tracks in layers hold");
	}

	/** the line uses the readings' own times, not those of the positions */
	@Test
	public void testXYPoints() {
		final TrackWrapper nelson = nelson();
		PlatformStates.of(nelson).merge(PITCH, List.of(new Reading(T0 + MIN + 15000, -2.6)));
		final TrackWrapper other = new TrackWrapper();
		other.setName("OTHER");
		other.addFix(fix(T0));
		final TimeSeriesCollection data = StateDataset.build(PITCH, List.of(nelson, other), new HiResDate(T0),
				new HiResDate(T0 + 10 * MIN));
		assertEquals(1, data.getSeriesCount(), "no line for a track without pitch");
		final TimeSeries series = data.getSeries(0);
		assertEquals("NELSON", series.getKey());
		assertEquals(3, series.getItemCount());
		assertEquals(T0 + MIN + 15000, series.getTimePeriod(1).getFirstMillisecond());
		assertEquals(-2.6, series.getValue(1).doubleValue());

		final TimeSeriesCollection part = StateDataset.build(PITCH, List.of(nelson), new HiResDate(T0),
				new HiResDate(T0 + MIN + 20000));
		assertEquals(2, part.getSeries(0).getItemCount(), "only the readings in the period");
		assertEquals(T0 + 2 * MIN, StateDataset.lastReading(PITCH, List.of(nelson, other)).getDate().getTime());
	}

}
