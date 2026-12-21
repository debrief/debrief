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

package MWC.TacticalData;

import MWC.GenericData.HiResDate;
import MWC.GenericData.WorldLocation;

/**
 * a composite structure containing a time stamp, a location, and a set of
 * vessel parameter
 */
public class Fix implements java.io.Serializable {

	// ////////////////////////////////////////////////
	// member variables
	// ////////////////////////////////////////////////
	static final long serialVersionUID = 5742516721502711888L;
	private double _theCourse; // in radians
	private double _theSpeed; // in yards per second
	private HiResDate _theTime; // (micros)
	private WorldLocation _theLocation;

	// ////////////////////////////////////////////////
	// constructor
	// ////////////////////////////////////////////////

	/**
	 * default constructor, used serialization
	 */
	public Fix() {
	}

	/**
	 * Constructor, normal parameters
	 *
	 * @param theTime     dtg of fix
	 * @param theLocation is the location for this fix
	 * @param theCourse   the current course (in Radians)
	 * @param theSpeed    the current speed (in yards per second)
	 */
	public Fix(final HiResDate theTime, final WorldLocation theLocation, final double theCourse,
			final double theSpeed) {
		_theTime = theTime;
		_theLocation = theLocation;
		_theCourse = theCourse;
		_theSpeed = theSpeed;
	}

	// ////////////////////////////////////////////////
	// member functions
	// ////////////////////////////////////////////////

	/**
	 * get the current vessel course (rads)
	 *
	 * @return vessel course in radians
	 */
	public double getCourse() {
		return _theCourse;
	}

	/**
	 * get the current vessel location
	 *
	 * @return vessel location
	 */
	public WorldLocation getLocation() {
		return _theLocation;
	}

	/**
	 * get the current vessel speed (yps)
	 *
	 * @return vessel speed in yards per second
	 */
	public double getSpeed() {
		return _theSpeed;
	}

	/**
	 * get the timestamp of this fix
	 *
	 * @return dtg of fix
	 */
	public HiResDate getTime() {
		return _theTime;
	}

	/**
	 * create deep clone of ourselves
	 *
	 */
	public Fix makeCopy() {
		final Fix newFix = new Fix();
		newFix._theCourse = _theCourse;
		newFix._theSpeed = _theSpeed;
		if (_theLocation != null)
			newFix._theLocation = new WorldLocation(_theLocation);
		if (_theTime != null)
			newFix._theTime = new HiResDate(_theTime.getDate().getTime());
		return newFix;
	}

	/**
	 * set the course of the fix (rads)
	 */
	public void setCourse(final double rads) {
		_theCourse = rads;
	}

	/**
	 * set the location of the fix
	 */
	public void setLocation(final WorldLocation val) {
		_theLocation = val;
	}

	/**
	 * set the speed of the fix (yards per sec)
	 */
	public void setSpeed(final double yps) {
		_theSpeed = yps;
	}

	/**
	 * set the time of the fix
	 */
	public void setTime(final HiResDate dtg) {
		_theTime = dtg;
	}

}
