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

package Debrief.Wrappers.Track;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Point;
import java.util.Enumeration;
import java.util.List;

import org.junit.jupiter.api.Test;

import Debrief.Wrappers.CompositeTrackWrapper;
import Debrief.Wrappers.CompositeTrackWrapper.PlanningEndpointLocation;
import Debrief.Wrappers.FixWrapper;
import Debrief.Wrappers.TrackWrapper;
import MWC.GUI.BaseLayer;
import MWC.GUI.Editable;
import MWC.GUI.Layers;
import MWC.GUI.Shapes.FindNearest;
import MWC.GUI.Shapes.HasDraggableComponents.ComponentConstruct;
import MWC.GenericData.HiResDate;
import MWC.GenericData.WorldDistance;
import MWC.GenericData.WorldLocation;
import MWC.GenericData.WorldSpeed;
import MWC.GenericData.WorldVector;
import MWC.TacticalData.Fix;

/**
 * the planning-leg ends that the Drag Component tool marks with a handle must
 * be exactly the ones its hit test can drag
 */
public class CompositeTrackWrapperDragEndpointTest {

	/** 12 Dec 1995 05:00:00 */
	private static final long START = 818744400000L;

	private static CompositeTrackWrapper createPlan(final String name) {
		final CompositeTrackWrapper track = new CompositeTrackWrapper(new HiResDate(START),
				new WorldLocation(50, -4, 0));
		track.setName(name);
		// 2nm at 12kts = 10 mins each
		track.add(new PlanningSegment("leg 1", 0, new WorldSpeed(12, WorldSpeed.Kts),
				new WorldDistance(2, WorldDistance.NM)));
		track.add(new PlanningSegment("leg 2", 90, new WorldSpeed(12, WorldSpeed.Kts),
				new WorldDistance(2, WorldDistance.NM)));
		track.addClosingLeg();
		return track;
	}

	private static TrackWrapper createOrdinaryTrack() {
		final TrackWrapper track = new TrackWrapper();
		track.setName("ORDINARY");
		for (int i = 0; i < 3; i++) {
			final WorldLocation loc = new WorldLocation(50.1 + i * 0.01, -4, 0);
			track.addFix(new FixWrapper(new Fix(new HiResDate(START + i * 60000L), loc, 0, 1)));
		}
		return track;
	}

	/**
	 * run the Drag Component hit test with the cursor right on this location
	 */
	private static ComponentConstruct hitTest(final Layers layers, final WorldLocation cursor) {
		final ComponentConstruct nearest = new ComponentConstruct();
		for (int i = 0; i < layers.size(); i++) {
			if (layers.elementAt(i).getVisible()) {
				FindNearest.findNearest(layers.elementAt(i), cursor, new Point(0, 0), nearest, null);
			}
		}
		return nearest;
	}

	private static PlanningSegment segment(final CompositeTrackWrapper track, final int index) {
		final Enumeration<Editable> segs = track.getSegments().elements();
		for (int i = 0; i < index; i++) {
			segs.nextElement();
		}
		return (PlanningSegment) segs.nextElement();
	}

	@Test
	public void testDraggingEndStillSnapsCourse() {
		final CompositeTrackWrapper plan = createPlan("PLAN");
		final Layers layers = new Layers();
		layers.addThisLayer(plan);

		final PlanningSegment leg1 = segment(plan, 0);
		final WorldLocation end = CompositeTrackWrapper.getDraggableEndFix(leg1).getLocation();
		final ComponentConstruct hit = hitTest(layers, end);

		// swing the end of the north-going leg round towards the east
		plan.shift(hit._draggableComponent, new WorldVector(Math.toRadians(100), 0.02, 0));

		final double course = leg1.getCourse();
		assertTrue(course > 0 && course < 90, "leg has turned towards the drag: " + course);
		assertEquals(0d, course % 5d, 1e-6, "course snapped to 5 degrees");
	}

	@Test
	public void testEveryVisibleLegEndIncludingClosingLeg() {
		final CompositeTrackWrapper plan = createPlan("PLAN");
		final Layers layers = new Layers();
		layers.addThisLayer(plan);

		final List<PlanningSegment> segs = CompositeTrackWrapper.findDraggableEndSegments(layers);
		assertEquals(3, segs.size(), "two legs and the closing leg");
		assertTrue(segs.get(2) instanceof PlanningSegment.ClosingSegment, "closing leg follows the same rule");
	}

	@Test
	public void testHandlesMatchHitTest() {
		final CompositeTrackWrapper plan = createPlan("PLAN");
		final Layers layers = new Layers();
		layers.addThisLayer(plan);

		for (final PlanningSegment seg : CompositeTrackWrapper.findDraggableEndSegments(layers)) {
			final FixWrapper end = CompositeTrackWrapper.getDraggableEndFix(seg);
			assertNotNull(end);

			final ComponentConstruct hit = hitTest(layers, end.getLocation());
			assertSame(plan, hit._object, "hit test finds the plan");
			assertTrue(hit._draggableComponent instanceof PlanningEndpointLocation, "it drags a leg end");
			assertSame(seg, ((PlanningEndpointLocation) hit._draggableComponent).getSegment(),
					"the handle is on the end the hit test drags");
			assertEquals(0d, hit._distance.getValueIn(WorldDistance.METRES), 1e-6);
		}
	}

	@Test
	public void testHiddenLegHasNoHandleAndCantBeHit() {
		final CompositeTrackWrapper plan = createPlan("PLAN");
		final Layers layers = new Layers();
		layers.addThisLayer(plan);

		final PlanningSegment leg2 = segment(plan, 1);
		final WorldLocation end = CompositeTrackWrapper.getDraggableEndFix(leg2).getLocation();
		leg2.setVisible(false);

		final List<PlanningSegment> segs = CompositeTrackWrapper.findDraggableEndSegments(layers);
		assertEquals(2, segs.size());
		assertFalse(segs.contains(leg2), "hidden leg has no handle");
		assertNull(CompositeTrackWrapper.getDraggableEndFix(leg2));

		final ComponentConstruct hit = hitTest(layers, end);
		assertTrue(hit.populated());
		assertFalse(((PlanningEndpointLocation) hit._draggableComponent).getSegment() == leg2,
				"hit test doesn't offer the hidden leg either");
	}

	@Test
	public void testHiddenTrackOrLayerHasNoHandles() {
		final CompositeTrackWrapper plan = createPlan("PLAN");
		final Layers layers = new Layers();
		layers.addThisLayer(plan);
		plan.setVisible(false);
		assertTrue(CompositeTrackWrapper.findDraggableEndSegments(layers).isEmpty(), "hidden plan");
		assertTrue(plan.getDraggableEndSegments().isEmpty(), "hidden plan");

		// a plan inside a layer is found, unless that layer is hidden
		final CompositeTrackWrapper nested = createPlan("NESTED");
		final BaseLayer holder = new BaseLayer();
		holder.setName("Holder");
		holder.add(nested);
		layers.addThisLayer(holder);
		assertEquals(3, CompositeTrackWrapper.findDraggableEndSegments(layers).size(), "nested plan");
		holder.setVisible(false);
		assertTrue(CompositeTrackWrapper.findDraggableEndSegments(layers).isEmpty(), "hidden holder");
	}

	@Test
	public void testNoPlanningTrackNoHandles() {
		final Layers layers = new Layers();
		assertTrue(CompositeTrackWrapper.findDraggableEndSegments(layers).isEmpty(), "empty plot");
		assertTrue(CompositeTrackWrapper.findDraggableEndSegments(null).isEmpty(), "no layers");

		layers.addThisLayer(createOrdinaryTrack());
		assertTrue(CompositeTrackWrapper.findDraggableEndSegments(layers).isEmpty(), "ordinary track");

		final CompositeTrackWrapper plan = createPlan("PLAN");
		layers.addThisLayer(plan);
		final List<PlanningSegment> segs = CompositeTrackWrapper.findDraggableEndSegments(layers);
		assertEquals(3, segs.size(), "only the plan's legs");
	}
}
