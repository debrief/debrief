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

package ASSET.Server.MonteCarlo.Components;

import java.util.Vector;

import ASSET.Util.RandomGenerator;

/**
 * PlanetMayo Ltd.  2003
 * User: Ian.Mayo
 * Date: 22-Sep-2003
 * Time: 14:58:51
 */

/**
 * class returning one of a number of choices
 */
public class Choice implements AttributeModifier {


	/////////////////////////////////////////////////
	// member methods
	//////////////////////////////////////////////////

	//////////////////////////////////////////////////
	// member variables
	//////////////////////////////////////////////////
	Vector<String> _myChoices;

	//////////////////////////////////////////////////
	// constructor
	//////////////////////////////////////////////////
	public Choice() {
		_myChoices = new Vector<String>(0, 1);
	}

	public void add(final String thisChoice) {
		_myChoices.add(thisChoice);
	}

	/////////////////////////////////////////////////
	// member methods
	//////////////////////////////////////////////////
	@Override
	public String getNewValue() {
		final int len = _myChoices.size();
		String res = null;

		if (len > 0) {
			final int index = (int) (RandomGenerator.nextRandom() * len);
			res = _myChoices.elementAt(index);
		}

		return res;
	}
	//////////////////////////////////////////////////
	// testing
	//////////////////////////////////////////////////

}
