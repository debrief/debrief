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

package MWC.Tools.Tote;

import java.text.NumberFormat;

// Copyright MWC 1999, Debrief 3 Project

import MWC.GenericData.HiResDate;
import MWC.GenericData.Watchable;

public interface toteCalculation {
	/////////////////////////////////////////////////////////////
	// member functions
	////////////////////////////////////////////////////////////

	/**
	 * produce the calculated value as a double
	 */
	public double calculate(Watchable primary, Watchable secondary, HiResDate thisTime);

	/**
	 * @return the title to show above the row
	 */
	public String getTitle();

	/**
	 * @return the units to show for the tow
	 */
	public String getUnits();

	/**
	 * does this calculation require special bearing handling (prevent wrapping
	 * through 180 or 360 degs)
	 *
	 */
	public boolean isWrappableData();

	/**
	 * @param format format (java.text.NumberFormat) we use to display the results
	 */
	public void setPattern(NumberFormat format);

	/**
	 * calculate a fresh set of results for this data, return as a string
	 */
	public String update(Watchable primary, Watchable secondary, HiResDate thisTime);

}
