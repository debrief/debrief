
package MWC.Algorithms.EarthModels;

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

// Copyright MWC 1999

import MWC.Algorithms.EarthModel;
import MWC.GenericData.WorldLocation;
import MWC.GenericData.WorldVector;

public class CompletelyFlatEarth implements EarthModel {

	//////////////////////////////////////////////////
	// constructor
	//////////////////////////////////////////////////

	//////////////////////////////////////////////////
	// member variables
	//////////////////////////////////////////////////
	/**
	 * working world location, used to reduce amount of object creation
	 */
	private final WorldLocation _workingLocation = new WorldLocation(0, 0, 0);

	/**
	 * add a vector to a location: note that the value returned is the same instance
	 * of an object each time
	 */
	@Override
	public WorldLocation add(final WorldLocation start, final WorldVector delta) {
		if ((delta.getRange()) == 0 && (delta.getDepth() == 0))
			return start;

		final double dLat = delta.getRange() * Math.cos(delta.getBearing());
		final double dLong = delta.getRange() * Math.sin(delta.getBearing());
		final double dDepth = delta.getDepth();

		// use our internal object for calculation, to reduce object creation
		_workingLocation.setLat(start.getLat() + dLat);
		_workingLocation.setLong(FlatEarth.wrapLongitude(start.getLong() + dLong));
		_workingLocation.setDepth(start.getDepth() + dDepth);

		// 6. Hooray, now produce the result
		return _workingLocation;
	}

	/**
	 * bearingBetween
	 *
	 * @param from parameter for bearingBetween
	 * @return the returned double
	 */
	@Override
	public double bearingBetween(final WorldLocation from, final WorldLocation to) {
		final WorldVector res = from.subtract(to);

		return res.getBearing();
	}

	/**
	 * rangeBetween
	 *
	 * @param from parameter for rangeBetween
	 * @return the returned double
	 */
	@Override
	public double rangeBetween(final WorldLocation from, final WorldLocation to) {
		final WorldVector res = subtract(from, to);
		return res.getRange();
	}

	@Override
	public WorldVector subtract(final WorldLocation from, final WorldLocation to) {
		WorldVector res = new WorldVector(0, 0, 0);
		res = subtract(from, to, res);
		return res;
	}

	//////////////////////////////////////////////////
	// member functions
	//////////////////////////////////////////////////

	/**
	 * subtract
	 *
	 * @param from parameter for subtract
	 * @return the returned WorldVector
	 */
	@Override
	public WorldVector subtract(final WorldLocation from, final WorldLocation to, final WorldVector res) {

		// the algorithm used here is from Short Sailing Calculations in the
		// admiralty manual of navigation

		// WorldVector res;

		// perform brief check to ensure that the positions are not identical
		if (from.equals(to))
			return new WorldVector(0, 0, 0);

		// calculate the deltas
		final double dLat = to.getLat() - from.getLat();
		// take the short way round, across the antimeridian if necessary
		final double dLong = MWC.Algorithms.Conversions.signedDegs(to.getLong() - from.getLong());
		final double dDepth = to.getDepth() - from.getDepth();
		WorldVector result = res;

		// produce range and bearing from the deltas
		final double bearing = Math.atan2(dLong, dLat); // it's ok to keep this value in radians
		final double range = Math.sqrt(dLat * dLat + dLong * dLong);

		result = new WorldVector(bearing, range, dDepth);

		return result;
	}

}