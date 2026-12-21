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
import java.text.NumberFormat;

import Debrief.GUI.Frames.Application;
import MWC.Algorithms.Conversions;
import MWC.GenericData.HiResDate;
import MWC.GenericData.Watchable;

/**
 * Calculate the bearing from the primary vessel to the secondary (for use in
 * the tote)
 */
public class relBearingCalc extends plainCalc {
	/**
	 * string to use to represent UK bearing format
	 */
	public static final String UK_REL_BEARING_FORMAT = "UK";

	/**
	 * string to use to represent US bearing format
	 */
	public static final String US_REL_BEARING_FORMAT = "US";

	/**
	 * name of the string indicating bearing format
	 */
	public static final String REL_BEARING_FORMAT = "REL_BEARING_FORMAT";

	/**
	 * the bearing format to use
	 */
	private static Boolean UK_FORMAT = null;

	/**
	 * accessor class to find out if we want to use the US format for showing
	 * relative data (0..360 versus R180-G180)
	 *
	 * @return yes/no
	 */
	public static boolean useUKFormat() {
		final String theVal = Application.getThisProperty(REL_BEARING_FORMAT);

		if (theVal != null) {
			if (theVal.equals(UK_REL_BEARING_FORMAT)) {
				UK_FORMAT = new Boolean(true);
			} else {
				UK_FORMAT = new Boolean(false);
			}
		} else {
			UK_FORMAT = new Boolean(true);
		}

		return UK_FORMAT.booleanValue();
	}

	// ///////////////////////////////////////////////////////////
	// constructor
	// //////////////////////////////////////////////////////////
	/**
	 * constructor, initialise formatter
	 */
	public relBearingCalc() {
		super(new DecimalFormat("000.0"), "Rel Brg", "degs");
	}

	// ///////////////////////////////////////////////////////////
	// member functions
	// //////////////////////////////////////////////////////////

	public relBearingCalc(final NumberFormat pattern, final String myTitle, final String myUnits) {
		super(pattern, myTitle, myUnits);
	}

	@Override
	public double calculate(final Watchable primary, final Watchable secondary, final HiResDate thisTime) {
		double res = 0.0;
		if ((secondary != null) && (primary != null) && (secondary != primary)) {
			// find
			double brg = secondary.getLocation().bearingFrom(primary.getLocation());
			brg = Conversions.clipRadians(brg);
			brg = Conversions.Rads2Degs(brg);
			double course = primary.getCourse();

			// find the course
			course = Conversions.Rads2Degs(course);

			// find the relative bearing
			course = brg - course;

			// do we trim the value to -180 to +180?
			if (useUKFormat()) {
				if (course > 180)
					course -= 360;
				if (course < -180)
					course += 360;
			} else {
				// hey, we're in US. Check we're always +ve
				if (course < 0)
					course += 360;
			}

			res = course;
		}
		return res;
	}

	/**
	 * does this calculation require special bearing handling (prevent wrapping
	 * through 360 degs)
	 */
	@Override
	public boolean isWrappableData() {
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
	public String update(final Watchable primary, final Watchable secondary, final HiResDate time) {
		String res = null;
		if ((primary != null) && (secondary != null) && (primary != secondary)) {

			// get the value
			final double theValue = calculate(primary, secondary, time);

			// and convert to string
			if (useUKFormat())
				res = MWC.Utilities.TextFormatting.FormatRelativeBearing.toString(theValue);
			else
				res = _myPattern.format(theValue);
		} else
			res = NOT_APPLICABLE;

		return res;
	}

}
