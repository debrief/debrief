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

package org.mwc.cmap.xyplot.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.beans.PropertyChangeListener;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import MWC.GUI.Layers;
import MWC.GenericData.HiResDate;
import MWC.GenericData.TimePeriod;
import MWC.TacticalData.temporal.TimeManager;

public final class PlotFollowerTest {

	/** counts its listeners */
	private static final class Clock extends TimeManager {
		private int _listeners;

		@Override
		public void addListener(final PropertyChangeListener listener, final String propertyType) {
			super.addListener(listener, propertyType);
			_listeners++;
		}

		@Override
		public void removeListener(final PropertyChangeListener listener, final String propertyType) {
			super.removeListener(listener, propertyType);
			_listeners--;
		}
	}

	private static final class Plot {
		private final Clock clock = new Clock();
		private final Layers layers = new Layers();
		private final PlotSource source;

		private Plot(final String name) {
			source = new PlotSource(this, () -> name, layers, clock, null);
		}

		/** everything that could tell an XY plot about a change */
		private void change() {
			clock.setTime(this, new HiResDate(clock.getTime() == null ? 1000 : clock.getTime().getDate().getTime() + 1),
					true);
			layers.fireExtended();
			layers.fireModified(null);
			layers.fireReformatted(null);
		}
	}

	private final List<String> _events = new ArrayList<>();

	private final PlotFollower _follower = new PlotFollower(new PlotFollower.Listener() {
		@Override
		public void dataChanged() {
			_events.add("data");
		}

		@Override
		public void periodAvailable() {
			_events.add("period");
		}

		@Override
		public void sourceChanged() {
			_events.add("source");
		}

		@Override
		public void sourceRenamed() {
			_events.add("renamed");
		}

		@Override
		public void sourceClosed() {
			_events.add("closed");
		}

		@Override
		public void timeChanged(final HiResDate time) {
			_events.add("time");
		}
	});

	private final Plot _run1 = new Plot("run_01.rep");
	private final Plot _run2 = new Plot("run_02.rep");

	private List<String> events() {
		final List<String> res = List.copyOf(_events);
		_events.clear();
		return res;
	}

	@Test
	public void testNotFollowing() {
		_follower.setListeningForData(true);
		_follower.attach(_run1.source);
		_run1.change();
		assertEquals(List.of("time", "data", "data", "data"), events());

		_follower.activated(_run2.source);
		_run2.change();
		assertEquals(List.of(), events(), "the other plot doesn't matter");
		_follower.closed(_run2);
		assertEquals(List.of(), events());

		_follower.closed(_run1);
		assertEquals(List.of("closed"), events());
		assertNull(_follower.getSource());
	}

	@Test
	public void testEverythingMovesTogether() {
		_follower.setListeningForData(true);
		_follower.attach(_run1.source);
		_follower.setFollowing(true);
		_follower.activated(_run1.source);
		assertEquals(List.of(), events(), "already there");
		_follower.activated(null);
		assertEquals(List.of(), events(), "not a plot");

		_follower.activated(_run2.source);
		assertEquals(List.of("source"), events());
		_run1.change();
		assertEquals(List.of(), events(), "nothing from the last plot");
		_run2.change();
		assertEquals(List.of("time", "data", "data", "data"), events());

		// it doesn't close with either
		_follower.closed(_run1);
		_follower.closed(_run2);
		assertEquals(List.of(), events());
		assertNull(_follower.getSource());
		_follower.activated(_run1.source);
		assertEquals(List.of("source"), events());

		// it's now tied to that one
		_follower.setFollowing(false);
		_follower.activated(_run2.source);
		assertSame(_run1.source, _follower.getSource());
		_follower.closed(_run1);
		assertEquals(List.of("closed"), events());
	}

	@Test
	public void testNoListenersLeftBehind() {
		_follower.setListeningForData(true);
		_follower.attach(_run1.source);
		_follower.setFollowing(true);
		final int each = _run1.clock._listeners;
		for (int i = 0; i < 25; i++) {
			_follower.activated(_run2.source);
			assertEquals(0, _run1.clock._listeners);
			assertEquals(each, _run2.clock._listeners);
			_follower.activated(_run1.source);
			assertEquals(0, _run2.clock._listeners);
			assertEquals(each, _run1.clock._listeners);
		}
		_follower.detach();
		events();
		_run1.change();
		_run2.change();
		assertEquals(List.of(), events());
		assertEquals(0, _run1.clock._listeners);
	}

	@Test
	public void testListeningForData() {
		_follower.attach(_run1.source);
		_run1.change();
		assertEquals(List.of("time"), events(), "off to start with");
		_follower.setListeningForData(true);
		_run1.change();
		assertEquals(List.of("time", "data", "data", "data"), events());
		_follower.setListeningForData(false);
		_run1.change();
		assertEquals(List.of("time"), events());
	}

	/** a plot has no period until its file has been read */
	@Test
	public void testPeriodOfNewPlot() {
		_follower.attach(_run1.source);
		_run1.clock.setPeriod(this, new TimePeriod.BaseTimePeriod(new HiResDate(1000), new HiResDate(2000)));
		assertEquals(List.of("period"), events());
		_run1.clock.setPeriod(this, new TimePeriod.BaseTimePeriod(new HiResDate(1000), new HiResDate(3000)));
		assertEquals(List.of(), events(), "it already had one");
	}
}
