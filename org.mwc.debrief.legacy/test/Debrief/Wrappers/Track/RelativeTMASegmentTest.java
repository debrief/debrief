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

package Debrief.Wrappers.Track;

import static Debrief.Wrappers.Track.RelativeTMASegment.*;
import Debrief.Wrappers.Track.RelativeTMASegment.*;
import java.awt.Color;
import java.beans.IntrospectionException;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.beans.PropertyDescriptor;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Enumeration;
import java.util.Iterator;
import java.util.List;
import java.util.SortedSet;
import java.util.Vector;
import Debrief.GUI.Frames.Application;
import Debrief.Wrappers.FixWrapper;
import Debrief.Wrappers.SensorContactWrapper;
import Debrief.Wrappers.SensorWrapper;
import Debrief.Wrappers.TrackWrapper;
import MWC.GUI.Editable;
import MWC.GUI.ErrorLogger;
import MWC.GUI.FireExtended;
import MWC.GUI.Layer;
import MWC.GUI.Layers;
import MWC.GUI.Layers.NeedsToKnowAboutLayers;
import MWC.GUI.Canvas.MockCanvasType;
import MWC.GUI.PlainWrapper;
import MWC.GUI.ToolParent;
import MWC.GenericData.HiResDate;
import MWC.GenericData.TimePeriod;
import MWC.GenericData.Watchable;
import MWC.GenericData.WatchableList;
import MWC.GenericData.WorldDistance;
import MWC.GenericData.WorldLocation;
import MWC.GenericData.WorldSpeed;
import MWC.GenericData.WorldVector;
import MWC.TacticalData.Fix;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

public class RelativeTMASegmentTest {
	@Test
	public final void testMyParams() {
		RelativeTMASegment rs = new RelativeTMASegment(0, new WorldSpeed(12, WorldSpeed.Kts),
				new WorldVector(1d, 1d, 0d), null, null, null);
		editableTesterSupport.testParams(rs);
		rs = null;
	}

	/**
	 * debrief/debrief#5357: a leg that starts at the host track's first position
	 * can't be placed once that position goes (here it's deleted; in the issue a
	 * resample dropped it). Repainting the host and dragging the leg must leave
	 * the leg where it was, not throw a NullPointerException.
	 */
	@Test
	public final void testHostLosesPositionAtLegStart() {
		final long start = 1240424640000L; // 22 Apr 2009 18:24:00
		final Layers layers = new Layers();
		final TrackWrapper ownship = new TrackWrapper();
		ownship.setName("OWNSHIP");
		for (int i = 0; i < 30; i++) {
			final WorldLocation loc = new WorldLocation(5.19, 30.84 - i * 0.0005, 0);
			ownship.addFix(new FixWrapper(new Fix(new HiResDate(start + i * 8000L), loc, 0, 2)));
		}
		layers.addThisLayer(ownship);

		final SensorWrapper sensor = new SensorWrapper("SENSOR");
		sensor.setHost(ownship);
		final Vector<SensorContactWrapper> cuts = new Vector<SensorContactWrapper>();
		for (int i = 0; i < 4; i++) {
			final SensorContactWrapper cut = new SensorContactWrapper("OWNSHIP", new HiResDate(start + i * 60000L),
					null, 260d, null, Color.red, "cut", 0, "SENSOR");
			sensor.add(cut);
			cuts.add(cut);
		}
		ownship.add(sensor);

		final RelativeTMASegment leg = new RelativeTMASegment(cuts.toArray(new SensorContactWrapper[0]),
				new WorldVector(Math.toRadians(270), new WorldDistance(5, WorldDistance.NM), null),
				new WorldSpeed(6, WorldSpeed.Kts), 90d, layers, null);
		final TrackWrapper tma = new TrackWrapper();
		tma.setName("TMA");
		tma.add(leg);
		layers.addThisLayer(tma);

		// the leg starts at the host's first position, and listens to the host
		assertNotNull(leg.getTrackStart(), "leg placed");
		final WorldVector offset = leg.getOffset();
		final List<WorldLocation> before = locationsOf(leg);

		// the host loses its position at the leg start
		ownship.removeElement(ownship.getPositionIterator().nextElement());
		for (final SensorContactWrapper cut : cuts) {
			cut.clearCalculatedOrigin();
		}
		assertNull(leg.getTrackStart(), "host has no position at the leg start");

		// repainting the host tells the leg it has moved
		assertDoesNotThrow(() -> ownship.firePropertyChange(PlainWrapper.LOCATION_CHANGED, null, 0L),
				"host repaint");
		assertEquals(before, locationsOf(leg), "leg left where it was");

		// and painting the leg itself
		assertDoesNotThrow(() -> leg.paint(new MockCanvasType()), "leg repaint");
		assertEquals(before, locationsOf(leg), "leg left where it was");

		// the drag operations that move the leg's start can't work without a host
		// position, so they leave the leg as it is
		final double course = leg.getCourse();
		final double speedKts = leg.getSpeed().getValueIn(WorldSpeed.Kts);
		final HiResDate legStart = leg.getDTG_Start();
		final WorldLocation first = before.get(0);
		final WorldLocation last = before.get(before.size() - 1);
		final WorldLocation cursor = new WorldLocation(first.getLat() + 0.01, first.getLong(), 0);

		assertDoesNotThrow(() -> leg.shift(new WorldVector(0, 0.01, 0)), "drag");
		assertDoesNotThrow(() -> leg.rotate(0.1, last), "rotate about the end");
		assertDoesNotThrow(() -> leg.stretch(0.01, last), "stretch about the end");
		assertDoesNotThrow(() -> leg.shear(cursor, last), "shear about the end");
		assertDoesNotThrow(() -> leg.fanStretch(new WorldVector(0, 0.01, 0)), "fan stretch");
		assertDoesNotThrow(() -> leg.setDTG_Start(new HiResDate(start + 30000L)), "change start time");

		assertEquals(offset, leg.getOffset(), "offset unchanged");
		assertEquals(course, leg.getCourse(), "course unchanged");
		assertEquals(speedKts, leg.getSpeed().getValueIn(WorldSpeed.Kts), "speed unchanged");
		assertEquals(legStart, leg.getDTG_Start(), "start time unchanged");
		assertEquals(before, locationsOf(leg), "leg left where it was");

		// rotating about the start only changes the course, so that still works
		assertDoesNotThrow(() -> leg.rotate(0.1, first), "rotate about the start");
		assertNotEquals(course, leg.getCourse(), "course changed");
	}

	private static List<WorldLocation> locationsOf(final TrackSegment seg) {
		final List<WorldLocation> res = new ArrayList<WorldLocation>();
		final Enumeration<Editable> fixes = seg.elements();
		while (fixes.hasMoreElements()) {
			res.add(new WorldLocation(((FixWrapper) fixes.nextElement()).getLocation()));
		}
		return res;
	}
}
