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

import MWC.GenericData.WorldDistance;
import MWC.GenericData.WorldLocation;
import MWC.GenericData.WorldVector;

/**
 * the point where the edge of a circle or ellipse was picked up. Moving it
 * changes the radius by as much as the point has moved towards or away from the
 * centre, so that moving it back again restores the original radius.
 */
abstract class DraggableRadius extends WorldLocation {

	private static final long serialVersionUID = 1L;

	/**
	 * the vector to a location and its inverse don't quite cancel out. If the
	 * radius comes back to within this proportion of where it started, use the
	 * original value.
	 */
	private static final double SNAP_PROPORTION = 1e-4;

	private final WorldLocation _centre;

	private final WorldDistance _startRadius;

	/**
	 * how far from the centre the edge was picked up. It's near the edge, but not
	 * exactly on it
	 */
	private final double _startSeparation;

	DraggableRadius(final WorldLocation pickedUpAt, final WorldLocation centre, final WorldDistance radius) {
		super(pickedUpAt);
		_centre = new WorldLocation(centre);
		_startRadius = radius;
		_startSeparation = separation();
	}

	@Override
	public void addToMe(final WorldVector delta) {
		super.addToMe(delta);

		final double start = _startRadius.getValueIn(WorldDistance.DEGS);
		final double change = separation() - _startSeparation;
		if (Math.abs(change) <= start * SNAP_PROPORTION) {
			setDraggedRadius(_startRadius);
		} else {
			setDraggedRadius(new WorldDistance(Math.max(0, start + change), WorldDistance.DEGS));
		}
	}

	private double separation() {
		return new WorldDistance(subtract(_centre)).getValueIn(WorldDistance.DEGS);
	}

	/**
	 * the radius has changed
	 */
	abstract void setDraggedRadius(WorldDistance radius);
}
