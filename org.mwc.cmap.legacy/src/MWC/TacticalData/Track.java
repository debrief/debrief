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

import java.io.Serializable;
import java.util.Enumeration;
import java.util.Iterator;
import java.util.Vector;

import MWC.GenericData.HiResDate;
import MWC.GenericData.TimePeriod;
import MWC.GenericData.WorldArea;

public class Track implements Serializable {
	/**
	 *
	 */
	private static final long serialVersionUID = 1L;

	// ////////////////////////////////////////////////
	// member variables
	// ////////////////////////////////////////////////
	/**
	 * the list of fixes we are storing
	 */
	private final java.util.Vector<Fix> _theFixes;

	/**
	 * the vessel name
	 */
	private String VesselName;

	/**
	 * the name of the track
	 */
	private String _trackName;

	/**
	 * the area covered by the track
	 */
	private WorldArea _theArea;

	protected HiResDate _startDTG = null;
	protected HiResDate _endDTG = null;

	// ////////////////////////////////////////////////
	// constructor
	// ////////////////////////////////////////////////

	/**
	 * default constructor
	 */
	public Track() {
		_theFixes = new Vector<Fix>(0, 1);
	}

	/**
	 * constructor receives reference to list of fixes which make up the track
	 */
	public Track(final java.util.Vector<Fix> theFixesVal) {
		this();

		// hey, check we've received some fixes
		if (theFixesVal != null) {

			// ok - add the fixes incrementally, so we can sort out the time
			// limits
			for (final Iterator<Fix> iter = theFixesVal.iterator(); iter.hasNext();) {
				final Fix thisFix = iter.next();
				addFix(thisFix);
			}
		}
	}

	/**
	 * add the fix to our list, also extend our area
	 */
	public void addFix(final Fix theFix) {
		// add to vector
		_theFixes.addElement(theFix);

		// extend the area to include this
		if (_theArea == null) {
			_theArea = new WorldArea(theFix.getLocation(), theFix.getLocation());
		} else {
			_theArea.extend(theFix.getLocation());
		}

		// extend the time period
		final HiResDate thisTime = theFix.getTime();

		final long myTime = thisTime.getMicros();

		if (_startDTG == TimePeriod.INVALID_DATE) {
			_startDTG = _endDTG = thisTime;
		} else {
			if (myTime < _startDTG.getMicros()) {
				_startDTG = thisTime;
			}

			if (myTime > _endDTG.getMicros()) {
				_endDTG = thisTime;
			}
		}
	}

	// ////////////////////////////////////////////////
	// member functions
	// ////////////////////////////////////////////////

	public void closeMe() {
		// empty out the fixes
		_theFixes.removeAllElements();
	}

	/**
	 * Retrieve the area of the track
	 */
	public WorldArea getDataArea() {
		return _theArea;
	}

	public HiResDate getEndDTG() {
		return _endDTG;
	}

	/**
	 * get the last fix - convenience function called from ASSET
	 *
	 * @return the last fix
	 */
	public Fix getFinalFix() {
		return _theFixes.lastElement();
	}

	public Enumeration<Fix> getFixes() {
		return _theFixes.elements();
	}

	public String getName() {
		return _trackName;
	}

	public HiResDate getStartDTG() {
		return _startDTG;
	}

	/**
	 * Get
	 */
	public String getVesselName() {
		return VesselName;
	}

	/**
	 * do we have any data?
	 *
	 * @return yes/no
	 */
	public boolean hasFixes() {
		return !_theFixes.isEmpty();
	}

	public void setName(final String theName) {
		_trackName = theName;
	}

	/**
	 * Set
	 */
	public void setVesselName(final String VesselName) {
		this.VesselName = VesselName;
		setName(VesselName);
	}

	/**
	 * return this item as a string
	 */
	@Override
	public String toString() {
		return getName();
	}

}
