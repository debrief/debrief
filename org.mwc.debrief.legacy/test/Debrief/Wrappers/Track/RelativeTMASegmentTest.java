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
import java.util.Collection;
import java.util.Enumeration;
import java.util.Iterator;
import java.util.SortedSet;
import java.util.Vector;
import Debrief.GUI.Frames.Application;
import Debrief.Wrappers.FixWrapper;
import Debrief.Wrappers.SensorContactWrapper;
import Debrief.Wrappers.SensorWrapper;
import Debrief.Wrappers.TrackWrapper;
import MWC.GUI.Canvas.MockCanvasType;
import MWC.GUI.Editable;
import MWC.GUI.ErrorLogger;
import MWC.GUI.FireExtended;
import MWC.GUI.Layer;
import MWC.GUI.Layers;
import MWC.GUI.Layers.NeedsToKnowAboutLayers;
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
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.function.Consumer;

import org.junit.jupiter.api.Test;

public class RelativeTMASegmentTest {
	@Test
	public final void testMyParams() {
		RelativeTMASegment rs = new RelativeTMASegment(0, new WorldSpeed(12, WorldSpeed.Kts),
				new WorldVector(1d, 1d, 0d), null, null, null);
		editableTesterSupport.testParams(rs);
		rs = null;
	}

	/** a target leg 5nm from ownship, on this bearing */
	private static RelativeTMASegment legAt(final double bearingDegs) {
		final TrackWrapper host = new TrackWrapper();
		host.setName("host");
		final SensorWrapper sensor = new SensorWrapper("sensor");
		sensor.setVisible(true);
		host.add(sensor);

		final WorldLocation start = new WorldLocation(50, -5, 0);
		final SensorContactWrapper[] cuts = new SensorContactWrapper[10];
		for (int i = 0; i < cuts.length; i++) {
			final HiResDate time = new HiResDate(1000000L + i * 60000L);
			// ownship steams slowly across the line of sight
			final WorldLocation loc = start.add(new WorldVector(Math.toRadians(bearingDegs + 90),
					new WorldDistance(0.02 * i, WorldDistance.NM), new WorldDistance(0, WorldDistance.METRES)));
			host.addFix(new FixWrapper(new Fix(time, loc, Math.toRadians(bearingDegs + 90), 1)));
			cuts[i] = new SensorContactWrapper("host", time, null, bearingDegs, null, null,
					null, null, null, 0, "sensor");
			cuts[i].setVisible(true);
			sensor.add(cuts[i]);
		}

		final Layers layers = new Layers();
		layers.addThisLayer(host);
		final RelativeTMASegment leg = new RelativeTMASegment(cuts,
				new WorldVector(Math.toRadians(bearingDegs), new WorldDistance(5, WorldDistance.NM),
						new WorldDistance(0, WorldDistance.METRES)),
				new WorldSpeed(6, WorldSpeed.Kts), bearingDegs + 90, layers, Color.red);

		// drawing the leg is what puts its points in place
		leg.paint(new MockCanvasType());
		return leg;
	}

	/** drag a leg by 1nm, and see how much further away it is (nm) */
	private static double stretch(final double legBearing, final double dragBearing) {
		final RelativeTMASegment leg = legAt(legBearing);
		final double before = leg.getDetectionRange().getValueIn(WorldDistance.NM);
		// bearings of drags are in the range -180..180
		leg.fanStretch(new WorldVector(Math.toRadians(Math.IEEEremainder(dragBearing, 360)),
				new WorldDistance(1, WorldDistance.NM), new WorldDistance(0, WorldDistance.METRES)));
		return leg.getDetectionRange().getValueIn(WorldDistance.NM) - before;
	}

	/**
	 * dragging away from ownship moves the leg away, wherever it is on the compass
	 * and whichever side of its bearing the drag is
	 */
	@Test
	public final void testFanStretchDirection() {
		for (int bearing = 0; bearing < 360; bearing += 5) {
			for (final int side : new int[] { -20, -10, 10, 20 }) {
				final double drag = bearing + side;
				final String msg = "leg on " + bearing + " dragged on " + drag;
				assertEquals(1, stretch(bearing, drag), 0.01, msg + " outwards");
				assertEquals(-1, stretch(bearing, drag + 180), 0.01, msg + " inwards");
			}
		}
	}

	/** the numbers that define a leg, and where that puts its positions */
	private static String describe(final CoreTMASegment leg) {
		// drawing the leg puts its positions in place
		leg.paint(new MockCanvasType());
		final StringBuilder res = new StringBuilder();
		res.append(leg.getCourse()).append(" ").append(leg.getSpeed().getValueIn(WorldSpeed.Kts));
		if (leg instanceof RelativeTMASegment) {
			final WorldVector offset = ((RelativeTMASegment) leg).getOffset();
			res.append(" ").append(offset.getBearing()).append(" ").append(offset.getRange());
		}
		for (final Editable item : leg.getData()) {
			final FixWrapper fix = (FixWrapper) item;
			res.append("\n").append(fix.getLocation().getLat()).append(" ").append(fix.getLocation().getLong())
					.append(" ").append(fix.getCourse()).append(" ").append(fix.getSpeed());
		}
		return res.toString();
	}

	private static void checkUndo(final String name, final CoreTMASegment leg, final Consumer<CoreTMASegment> drag) {
		final String before = describe(leg);
		final Runnable undo = leg.recordSolution();
		// twice, since undo can follow redo
		for (int i = 0; i < 2; i++) {
			drag.accept(leg);
			assertNotEquals(before, describe(leg), name + " moves the leg");
			undo.run();
			assertEquals(before, describe(leg), name + " is undone");
		}
	}

	/** dragging a leg back again isn't exact, so undo restores what was recorded */
	@Test
	public final void testUndoDrag() {
		final AbsoluteTMASegment absolute = new AbsoluteTMASegment(135, new WorldSpeed(6, WorldSpeed.Kts),
				new WorldLocation(50, -5, 0), new HiResDate(1000000L), new HiResDate(1540000L));
		for (final CoreTMASegment leg : new CoreTMASegment[] { legAt(45), absolute }) {
			describe(leg);
			final WorldLocation start = new WorldLocation(((FixWrapper) leg.first()).getLocation());
			final WorldLocation end = new WorldLocation(((FixWrapper) leg.last()).getLocation());
			final WorldVector move = new WorldVector(1, 0.01, 0);
			final String type = leg.getClass().getSimpleName();
			checkUndo(type + " shear end", leg, l -> l.shear(end.add(move), start));
			checkUndo(type + " shear start", leg, l -> l.shear(start.add(move), end));
			checkUndo(type + " rotate end", leg, l -> l.rotate(0.2, start));
			checkUndo(type + " rotate start", leg, l -> l.rotate(0.2, end));
			checkUndo(type + " stretch end", leg, l -> l.stretch(0.03, start));
			checkUndo(type + " stretch start", leg, l -> l.stretch(0.03, end));
			checkUndo(type + " translate", leg, l -> l.shift(move));
		}
		checkUndo("fan stretch", legAt(45), l -> ((RelativeTMASegment) l).fanStretch(new WorldVector(0.8, 0.01, 0)));
	}

	/** a drag after resampling, then undoing both, leaves the leg as it started */
	@Test
	public final void testUndoResampleAfterDrag() {
		final RelativeTMASegment leg = legAt(45);
		final String before = describe(leg);
		final Runnable positions = leg.recordPositions();
		final Runnable solution = leg.recordSolution();
		leg.shear(((FixWrapper) leg.first()).getLocation().add(new WorldVector(1, 0.01, 0)),
				new WorldLocation(((FixWrapper) leg.last()).getLocation()));
		solution.run();
		positions.run();
		assertEquals(before, describe(leg));
	}

	/** every position has a location without waiting to be drawn, so the plot can be saved */
	@Test
	public final void testLengthenedLegHasLocations() {
		final RelativeTMASegment leg = legAt(45);
		// trim it at both ends, then put the positions back
		final HiResDate start = leg.getDTG_Start();
		final HiResDate end = leg.getDTG_End();
		leg.setDTG_Start(new HiResDate(start.getDate().getTime() + 180000L));
		leg.setDTG_End(new HiResDate(end.getDate().getTime() - 180000L));
		assertEquals(4, leg.getData().size());
		leg.setDTG_Start(start);
		leg.setDTG_End(end);

		assertTrue(leg.getData().size() >= 10, "positions are back");
		for (final Editable item : leg.getData()) {
			assertNotNull(((FixWrapper) item).getLocation(), item + " has no location");
		}
	}
}
