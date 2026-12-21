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

import static MWC.GUI.Properties.LabelLocationPropertyEditor.ALL;
import static MWC.GUI.Properties.LabelLocationPropertyEditor.BOTTOM;
import static MWC.GUI.Properties.LabelLocationPropertyEditor.LEFT;
import static MWC.GUI.Properties.LabelLocationPropertyEditor.RIGHT;
import static MWC.GUI.Properties.LabelLocationPropertyEditor.TOP;

import java.awt.Font;
import java.awt.Point;
import java.util.function.IntFunction;

import MWC.GUI.CanvasType;
import MWC.GenericData.WorldArea;
import MWC.GenericData.WorldDistance;
import MWC.GenericData.WorldLocation;
import MWC.GenericData.WorldVector;

/**
 * Geometry and painting shared by {@link RangeRingShape} and
 * {@link FurthestOnCircleShape}: a set of concentric, equally spaced, labelled
 * rings around a centre.
 */
final class RangeRings {

	/**
	 * draws one ring label at a screen position
	 */
	@FunctionalInterface
	interface LabelDrawer {
		void draw(CanvasType dest, String label, int x, int y);
	}

	/**
	 * the area covered by the outermost ring
	 *
	 * @param centre    centre of the rings
	 * @param ringWidth spacing between rings
	 * @param numRings  number of rings
	 */
	static WorldArea bounds(final WorldLocation centre, final WorldDistance ringWidth, final int numRings) {
		final WorldArea area = new WorldArea(centre, centre);
		final double outerDegs = ringWidth.getValueIn(WorldDistance.DEGS) * numRings;

		// create & extend to top left
		WorldLocation other = centre.add(new WorldVector(0, outerDegs, 0));
		other.addToMe(new WorldVector(MWC.Algorithms.Conversions.Degs2Rads(270), outerDegs, 0));
		area.extend(other);

		// create & extend to bottom right
		other = centre.add(new WorldVector(MWC.Algorithms.Conversions.Degs2Rads(180), outerDegs, 0));
		other.addToMe(new WorldVector(MWC.Algorithms.Conversions.Degs2Rads(90), outerDegs, 0));
		area.extend(other);
		return area;
	}

	/**
	 * paint the rings and their labels
	 *
	 * @param dest          the destination
	 * @param centre        centre of the rings
	 * @param ringWidth     spacing between rings
	 * @param numRings      number of rings
	 * @param labelLocation where to put labels (a LabelLocationPropertyEditor
	 *                      value)
	 * @param measureFont   font used to measure each label
	 * @param labelFor      label for ring i (counted from 0, innermost first)
	 * @param drawer        draws a label
	 */
	static void paint(final CanvasType dest, final WorldLocation centre, final WorldDistance ringWidth,
			final int numRings, final int labelLocation, final Font measureFont, final IntFunction<String> labelFor,
			final LabelDrawer drawer) {
		final MWC.Algorithms.PlainProjection proj = dest.getProjection();

		// sort out the centre in screen coords
		final Point screenCentre = new Point(proj.toScreen(centre));

		// sort out the range in screen coords
		final WorldLocation outerEdge = centre.add(new WorldVector(MWC.Algorithms.Conversions.Degs2Rads(0),
				ringWidth.getValueIn(WorldDistance.DEGS), 0));
		final Point screenOuterEdge = new Point(proj.toScreen(outerEdge));
		final int dx = screenOuterEdge.x - screenCentre.x;
		final int dy = screenOuterEdge.y - screenCentre.y;
		final int ringRadius = (int) Math.sqrt(dx * dx + dy * dy);

		int thisRadius = ringRadius;

		final Point origin = new Point();
		final int lLoc = labelLocation;

		for (int i = 0; i < numRings; i++) {
			origin.setLocation(screenCentre);

			// shift the centre point to the TL corner of the area
			origin.translate(-thisRadius, -thisRadius);

			// draw in the arc itself
			dest.drawOval(origin.x, origin.y, thisRadius * 2, thisRadius * 2);

			final String thisLabel = labelFor.apply(i);
			final int strWidth = dest.getStringWidth(measureFont, thisLabel);
			final int strHeight = dest.getStringHeight(measureFont);

			if ((lLoc == ALL) || (lLoc == TOP))
				drawer.draw(dest, thisLabel, (int) (screenCentre.x - strWidth / 2.3),
						(int) (screenCentre.y - thisRadius - strHeight * 0.4));
			if ((lLoc == ALL) || (lLoc == BOTTOM))
				drawer.draw(dest, thisLabel, (int) (screenCentre.x - strWidth / 2.3),
						(int) (screenCentre.y + thisRadius + strHeight * 1.2));
			if ((lLoc == ALL) || (lLoc == LEFT))
				drawer.draw(dest, thisLabel, screenCentre.x - strWidth - thisRadius, screenCentre.y + strHeight / 2);
			if ((lLoc == ALL) || (lLoc == RIGHT))
				drawer.draw(dest, thisLabel, (int) (screenCentre.x + thisRadius + strWidth / 15d),
						screenCentre.y + strHeight / 2);

			// move on to the next radius
			thisRadius += ringRadius;
		}
	}

	/**
	 * distance from a point to the nearest ring (or the centre), in degrees
	 */
	static double rangeFrom(final WorldLocation centre, final WorldDistance ringWidth, final int numRings,
			final WorldLocation point) {
		final double thisRes = centre.rangeFrom(point);
		double res = thisRes;

		// sort out the range from each radius
		final double ringWidthDegs = ringWidth.getValueIn(WorldDistance.DEGS);
		for (int i = 0; i <= numRings; i++) {
			final double thisR = i * ringWidthDegs;

			res = Math.min(Math.abs(thisR - thisRes), res);
		}

		return res;
	}

	private RangeRings() {
	}
}
