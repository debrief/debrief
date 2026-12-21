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

package MWC.Algorithms;

import MWC.GenericData.WorldLocation;
import MWC.GenericData.WorldVector;

public interface EarthModel {
	//////////////////////////////////////////////////
	// constructor
	//////////////////////////////////////////////////

	public WorldLocation add(WorldLocation base, WorldVector delta);

	public double bearingBetween(WorldLocation from, WorldLocation to);

	//////////////////////////////////////////////////
	// member functions
	//////////////////////////////////////////////////
	public double rangeBetween(WorldLocation from, WorldLocation to);

	public WorldVector subtract(WorldLocation from, WorldLocation to);

	public WorldVector subtract(WorldLocation from, WorldLocation to, WorldVector res);

}
