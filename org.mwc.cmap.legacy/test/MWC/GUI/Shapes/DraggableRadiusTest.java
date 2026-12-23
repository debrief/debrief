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

package MWC.GUI.Shapes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.awt.Point;

import org.junit.jupiter.api.Test;

import MWC.GUI.Shapes.HasDraggableComponents.ComponentConstruct;
import MWC.GenericData.WorldDistance;
import MWC.GenericData.WorldLocation;
import MWC.GenericData.WorldVector;

/**
 * dragging the edge of a circle or ellipse, then undoing it
 */
public class DraggableRadiusTest {

	private static final WorldLocation CENTRE = new WorldLocation(50, -5, 0);

	/**
	 * pick up the edge near this point
	 */
	private static WorldLocation pickUp(final HasDraggableComponents shape, final double bearingDegs,
			final double yards) {
		final WorldLocation cursor = at(bearingDegs, yards);
		final ComponentConstruct nearest = new ComponentConstruct();
		shape.findNearestHotSpotIn(new Point(0, 0), cursor, nearest, null);
		assertNotNull(nearest._draggableComponent);
		return nearest._draggableComponent;
	}

	private static WorldLocation at(final double bearingDegs, final double yards) {
		return CENTRE.add(new WorldVector(Math.toRadians(bearingDegs), new WorldDistance(yards, WorldDistance.YARDS),
				new WorldDistance(0, WorldDistance.METRES)));
	}

	@Test
	public void circleRestored() {
		for (int brg = 0; brg < 360; brg += 15) {
			final CircleShape circle = new CircleShape(CENTRE, 2000);
			final WorldDistance original = circle.getRadius();

			// grab it a little outside the edge
			final WorldLocation edge = pickUp(circle, brg, 2060);
			final WorldVector drag = at(brg + 10, 5060).subtract(at(brg, 2060));
			circle.shift(edge, drag);
			assertEquals(5000, circle.getRadius().getValueIn(WorldDistance.YARDS), 5, "follows the cursor " + brg);

			// undo, redo, undo
			circle.shift(edge, drag.generateInverse());
			assertEquals(original, circle.getRadius(), "undone " + brg);
			circle.shift(edge, drag);
			circle.shift(edge, drag.generateInverse());
			assertEquals(original, circle.getRadius(), "undone again " + brg);
		}
	}

	@Test
	public void circleUnchangedByClickOnEdge() {
		final CircleShape circle = new CircleShape(CENTRE, 2000);
		final WorldDistance original = circle.getRadius();
		circle.shift(pickUp(circle, 90, 1950), new WorldVector(0, 0, 0));
		assertEquals(original, circle.getRadius());
	}

	@Test
	public void ellipseRestored() {
		final EllipseShape ellipse = new EllipseShape(CENTRE, 0, new WorldDistance(4000, WorldDistance.YARDS),
				new WorldDistance(2000, WorldDistance.YARDS));
		final WorldDistance maxima = ellipse.getMaxima();
		final WorldDistance minima = ellipse.getMinima();

		for (final double start : new double[] { 2040, 3960 }) {
			final boolean isMinima = start < 3000;
			final WorldLocation edge = pickUp(ellipse, 60, start);
			final WorldVector drag = at(60, start + 500).subtract(at(60, start));
			ellipse.shift(edge, drag);
			assertEquals(isMinima ? 2500 : 4500,
					(isMinima ? ellipse.getMinima() : ellipse.getMaxima()).getValueIn(WorldDistance.YARDS), 2);
			ellipse.shift(edge, drag.generateInverse());
			assertEquals(maxima, ellipse.getMaxima());
			assertEquals(minima, ellipse.getMinima());
		}
	}
}
