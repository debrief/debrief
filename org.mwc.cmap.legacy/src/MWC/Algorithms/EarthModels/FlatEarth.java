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

package MWC.Algorithms.EarthModels;

// Copyright MWC 1999

import MWC.Algorithms.Conversions;
import MWC.Algorithms.EarthModel;
import MWC.GenericData.WorldLocation;
import MWC.GenericData.WorldVector;

public class FlatEarth implements EarthModel {

	//////////////////////////////////////////////////
	// member variables
	//////////////////////////////////////////////////
	/**
	 * working world location, used to reduce amount of object creation
	 */
	private final WorldLocation _workingLocation = new WorldLocation(0, 0, 0);

	//////////////////////////////////////////////////
	// constructor
	//////////////////////////////////////////////////

	/**
	 * add a vector to a location: note that the value returned is the same instance
	 * of an object each time
	 *
	 */
	@Override
	public WorldLocation add(final WorldLocation start, final WorldVector delta) {
		if ((delta.getRange() == 0) && (delta.getDepth() == 0))
			return start;

		// the algorithm used here is from Short Sailing Calculations in the
		// admiralty manual of navigation

		// 0. convert our position, course and distance values in degrees to radians
		final double LAT = Conversions.Degs2Rads(start.getLat());
		final double LONG = Conversions.Degs2Rads(start.getLong());
		final double COURSE = delta.getBearing();

		// produce a range in radians
		final double DISTANCE = Conversions.Degs2Rads(delta.getRange());

		// 1. find the departure
		final double DEPARTURE = DISTANCE * Math.sin(COURSE);

		// 2. find the delta.lat
		final double DELTA_LAT = DISTANCE * Math.cos(COURSE);

		// 3. find the mean latitude
		final double MEAN_LAT = LAT + (DELTA_LAT / 2.0);

		// 4. find the delta.long
		final double DELTA_LONG = DEPARTURE / Math.cos(MEAN_LAT);

		// 5. produce the new position
		final double NEW_LAT = LAT + DELTA_LAT;
		final double NEW_LONG = LONG + DELTA_LONG;

		// use our internal object for calculation, to reduce object creation
		_workingLocation.setLat(Conversions.Rads2Degs(NEW_LAT));
		_workingLocation.setLong(wrapLongitude(Conversions.Rads2Degs(NEW_LONG)));
		_workingLocation.setDepth(start.getDepth() + delta.getDepth());

		// 6. Hooray, now produce the result
		return _workingLocation;
	}

	/**
	 * bearingBetween
	 *
	 * @param from parameter for bearingBetween
	 *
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
	 *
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

	/**
	 * subtract
	 *
	 * @param from parameter for subtract
	 *
	 * @return the returned WorldVector
	 */
	@Override
	public WorldVector subtract(final WorldLocation from, final WorldLocation to, final WorldVector res) {

		// the algorithm used here is from Short Sailing Calculations in the
		// admiralty manual of navigation

		// perform brief check to ensure that the positions are not identical
		if (from == null || from.equals(to))
			return new WorldVector(0, 0, 0);

		// 0. convert our position, course and distance values in degrees to radians
		final double LAT2 = Conversions.Degs2Rads(to.getLat());
		final double LONG2 = Conversions.Degs2Rads(to.getLong());
		final double LAT1 = Conversions.Degs2Rads(from.getLat());
		final double LONG1 = Conversions.Degs2Rads(from.getLong());

		// 1. find the deltas (taking the short way round, across the antimeridian
		// if necessary)
		final double DELTA_LONG = Conversions.signedRads(LONG2 - LONG1);
		final double DELTA_LAT = LAT2 - LAT1;

		// 2. find the mean latitude
		final double MEAN_LAT = LAT1 + (DELTA_LAT) / 2.0;

		// 3. find the departure
		final double DEPARTURE = DELTA_LONG * Math.cos(MEAN_LAT);

		// 4. find the course
		final double COURSE = Math.atan2(DEPARTURE, DELTA_LAT);

		// 5. find the distance. There is a check here in case the delta_lat is zero,
		// if this is the case then the dir is either e or w, so just use the delta_lat
		double DISTANCE;
		if (DELTA_LAT == 0)
			DISTANCE = DELTA_LONG * Math.cos(MEAN_LAT);
		else
			DISTANCE = DELTA_LAT / Math.cos(COURSE);

		// 6. Hooray, now produce the result from our course and distance
		// measurements
		final double dist = Conversions.Rads2Degs(Math.abs(DISTANCE));

		// put the results back into the parameter supplied
		res.setValues(COURSE, dist, to.getDepth() - from.getDepth());

		return res;
	}

	//////////////////////////////////////////////////
	// member functions
	//////////////////////////////////////////////////

	/**
	 * wrap a longitude that has passed through the antimeridian back into the
	 * range [-180, 180]. Values already in that range are returned unchanged.
	 *
	 * @param longDegs longitude (degrees)
	 * @return equivalent longitude in [-180, 180]
	 */
	static double wrapLongitude(final double longDegs) {
		if (longDegs > 180d || longDegs < -180d) {
			return Conversions.signedDegs(longDegs);
		}
		return longDegs;
	}

}
