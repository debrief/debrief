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

package ASSET.Models.Environment;

import MWC.GenericData.WorldLocation;

/**
 * Created by IntelliJ IDEA. User: Ian Date: 06-Feb-2004 Time: 12:46:27 To
 * change this template use File | Settings | File Templates.
 */
public class SimpleEnvironment extends CoreEnvironment {
	////////////////////////////////////////////////////////////
	// member variables
	////////////////////////////////////////////////////////////

	/**
	 *
	 */
	private static final long serialVersionUID = 1L;

	/**
	 * our atmospheric attenuation
	 */
	private final int _atmosAtten;

	/**
	 * the sea state
	 */
	private final int _seaState;

	/**
	 * the light level
	 */
	private final int _lightLevel;

	////////////////////////////////////////////////////////////
	// constructor
	////////////////////////////////////////////////////////////

	/**
	 * constructor - setting hardcoded atmospheric settings
	 *
	 * @param atmosAtten the current atmospheric attenuation
	 * @param seaState   the current sea state
	 */
	public SimpleEnvironment(final int atmosAtten, final int seaState, final int lightLevel) {
		this._atmosAtten = atmosAtten;
		this._seaState = seaState;
		this._lightLevel = lightLevel;
	}

	////////////////////////////////////////////////////////////
	// member methods
	////////////////////////////////////////////////////////////

	/**
	 * get the atmospheric attenuation
	 *
	 * @param time     current time
	 * @param location place to get data for
	 * @return one of the atmospheric attenuation factors
	 */
	@Override
	public int getAtmosphericAttentuationFor(final long time, final WorldLocation location) {
		return _atmosAtten;
	}

	/**
	 * get the light level
	 *
	 * @param time     current time
	 * @param location place to get data for
	 * @return one of the atmospheric attenuation factors
	 */
	@Override
	public int getLightLevelFor(final long time, final WorldLocation location) {
		return _lightLevel;
	}

	/**
	 * get the sea state
	 *
	 * @param time     current time
	 * @param location place to get data for
	 * @return sea state, from 0 to 10
	 */
	@Override
	public int getSeaStateFor(final long time, final WorldLocation location) {
		return _seaState;
	}

	/**
	 * get the version details for this model.
	 */
	@Override
	public String getVersion() {
		return "$Date$";
	}

}
