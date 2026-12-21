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

package Debrief.Tools.Tote.Calculations;

// Copyright MWC 1999, Debrief 3 Project

import java.text.DecimalFormat;

import MWC.GenericData.HiResDate;
import MWC.GenericData.Watchable;
import MWC.GenericData.WorldVector;

/**
 * Calculate the bearing from the primary vessel to the secondary (for use in
 * the tote)
 */
public final class bearingRateCalc extends plainCalc {

	//////////////////////////////////////////////////
	// member variables
	//////////////////////////////////////////////////

	/**
	 * our own copy of a world vector, to reduce object creation
	 *
	 */
	private static final WorldVector _myWorldVector = new WorldVector(0, 0, 0);

	/////////////////////////////////////////////////////////////
	// constructor
	////////////////////////////////////////////////////////////
	/**
	 * constructor, initialise formatter
	 */
	public bearingRateCalc() {
		super(new DecimalFormat("0.000"), "Brg Rate", "deg/min");
	}
	/////////////////////////////////////////////////////////////
	// member functions
	////////////////////////////////////////////////////////////

	@Override
	public final double calculate(final Watchable primary, final Watchable secondary, final HiResDate thisTime) {
		double res = 0.0;
		if ((primary != null) && (secondary != null) && (primary != secondary)) {
			final WorldVector wv = primary.getLocation().subtract(secondary.getLocation(), _myWorldVector);

			final double brg = wv.getBearing();
			double rng = wv.getRange();

			// convert to yards
			rng = MWC.Algorithms.Conversions.Degs2Yds(rng);

			// get the vessel course and speeds (in knots and radians)
			final double oCrse = secondary.getCourse();
			final double oSpd = secondary.getSpeed();
			final double tCrse = primary.getCourse();
			final double tSpd = primary.getSpeed();

			final double relBrg = brg - oCrse;
			final double ATB = brg - Math.PI - tCrse;
			final double TSA = tSpd * Math.sin(ATB);
			final double OSA = oSpd * Math.sin(relBrg);
			final double RSA = TSA + OSA;

			// RSA = Conversions.clipRadians(RSA);

			final double bDot = 6080 / Math.PI * RSA / rng;

			res = bDot;

		}
		return res;
	}

	/**
	 * does this calculation require special bearing handling (prevent wrapping
	 * through 360 degs)
	 *
	 */
	@Override
	public final boolean isWrappableData() {
		return false;
	}

	@Override
	public final String toString() {
		return "Bearing rate calculation";
	}

	/**
	 * produce our calculation from the Watchables
	 *
	 * @param primary   primary watchable
	 * @param secondary secondary watchable
	 * @return string representation of calculated value
	 */
	@Override
	public final String update(final Watchable primary, final Watchable secondary, final HiResDate time) {
		String res = null;
		if (((primary != null) && (secondary != null)) && (primary != secondary)) {
			final double bDot = calculate(primary, secondary, time);

			// make a copy of the original val absolute, we rely on the sign of the
			final double formattedbDot = Math.abs(bDot);
			res = _myPattern.format(formattedbDot);

			if (bDot < 0)
				res += "L";
			else
				res += "R";

		} else
			res = NOT_APPLICABLE;

		return res;
	}

}
