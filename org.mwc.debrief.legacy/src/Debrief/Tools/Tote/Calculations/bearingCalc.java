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

import MWC.Algorithms.Conversions;
import MWC.GenericData.HiResDate;
import MWC.GenericData.Watchable;

/**
 * Calculate the bearing from the primary vessel to the secondary (for use in
 * the tote)
 */
public final class bearingCalc extends plainCalc {
	/////////////////////////////////////////////////////////////
	// constructor
	////////////////////////////////////////////////////////////
	/**
	 * constructor, initialise formatter
	 */
	public bearingCalc() {
		super(new DecimalFormat("000.0"), "Bearing", "degs");
	}
	/////////////////////////////////////////////////////////////
	// member functions
	////////////////////////////////////////////////////////////

	@Override
	public final double calculate(final Watchable primary, final Watchable secondary, final HiResDate thisTime) {
		double brg = 0.0;
		if ((primary != null) && (secondary != null) && (primary != secondary)) {
			brg = secondary.getLocation().bearingFrom(primary.getLocation());
			brg = Conversions.clipRadians(brg);
			brg = Conversions.Rads2Degs(brg);
		}

		return brg;
	}

	/**
	 * does this calculation require special bearing handling (prevent wrapping
	 * through 360 degs)
	 *
	 */
	@Override
	public final boolean isWrappableData() {
		return true;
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
		if ((primary != null) && (secondary != null) && (primary != secondary)) {
			final double brg = calculate(primary, secondary, time);
			res = _myPattern.format(brg);
		} else
			res = NOT_APPLICABLE;

		return res;
	}

}
