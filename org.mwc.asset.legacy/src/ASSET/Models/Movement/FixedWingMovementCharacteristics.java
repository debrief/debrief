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

package ASSET.Models.Movement;

import MWC.GenericData.WorldAcceleration;
import MWC.GenericData.WorldDistance;
import MWC.GenericData.WorldSpeed;

/**
 * PlanetMayo Ltd.  2003
 * User: Ian.Mayo
 * Date: 03-Sep-2003
 * Time: 09:55:35
 * Log:
 *  $Log: FixedWingMovementCharacteristics.java,v $
 *  Revision 1.1  2006/08/08 14:21:47  Ian.Mayo
 *  Second import
 *
 *  Revision 1.1  2006/08/07 12:25:56  Ian.Mayo
 *  First versions
 *
 *  Revision 1.1  2004/11/09 09:27:44  Ian.Mayo
 *  Add fixed wing support
 *

 */

/**
 * the maneuvering characteristics particular to a fixed-wing aircraft
 */
public class FixedWingMovementCharacteristics extends TurnRateMovementCharacteristics {

	/**
	 *
	 */
	private static final long serialVersionUID = 1L;

	public static MovementCharacteristics getSampleChars() {
		final MovementCharacteristics moves = new FixedWingMovementCharacteristics("merlin",
				new WorldAcceleration(Math.PI / 40, WorldAcceleration.M_sec_sec),
				new WorldAcceleration(Math.PI / 40, WorldAcceleration.M_sec_sec), 0,
				new WorldSpeed(200, WorldSpeed.Kts), new WorldSpeed(20, WorldSpeed.Kts),
				new WorldSpeed(20, WorldSpeed.Kts), new WorldSpeed(20, WorldSpeed.Kts),
				new WorldDistance(3000, WorldDistance.YARDS), new WorldDistance(30, WorldDistance.YARDS), 3,
				new WorldSpeed(20, WorldSpeed.Kts), new WorldSpeed(60, WorldSpeed.Kts));
		return moves;

	}

	//////////////////////////////////////////////////
	// constructor
	//////////////////////////////////////////////////

	/**
	 * @deprecated
	 */
	@Deprecated
	public FixedWingMovementCharacteristics(final String myName, final double accelRate, final double decelRate,
			final double fuel_usage_rate, final double maxSpeed, final double minSpeed, final double defaultClimbRate,
			final double defaultDiveRate, final double maxHeight, final double minHeight, final double myTurnRate,
			final double defaultClimbSpeed, final double defaultDiveSpeed) {
		this(myName, new WorldAcceleration(accelRate, WorldAcceleration.M_sec_sec),
				new WorldAcceleration(decelRate, WorldAcceleration.M_sec_sec), fuel_usage_rate,
				new WorldSpeed(maxSpeed, WorldSpeed.M_sec), new WorldSpeed(minSpeed, WorldSpeed.M_sec),
				new WorldSpeed(defaultClimbRate, WorldSpeed.M_sec), new WorldSpeed(defaultDiveRate, WorldSpeed.M_sec),
				new WorldDistance(maxHeight, WorldDistance.METRES), new WorldDistance(minHeight, WorldDistance.METRES),
				myTurnRate, new WorldSpeed(defaultClimbSpeed, WorldSpeed.M_sec),
				new WorldSpeed(defaultDiveSpeed, WorldSpeed.M_sec));
	}

	public FixedWingMovementCharacteristics(final String myName, final WorldAcceleration accelRate,
			final WorldAcceleration decelRate, final double fuel_usage_rate, final WorldSpeed maxSpeed,
			final WorldSpeed minSpeed, final WorldSpeed defaultClimbRate, final WorldSpeed defaultDiveRate,
			final WorldDistance maxHeight, final WorldDistance minHeight, final double myTurnRate,
			final WorldSpeed defaultClimbSpeed, final WorldSpeed defaultDiveSpeed) {
		super(myName, accelRate, decelRate, fuel_usage_rate, maxSpeed, minSpeed, defaultClimbRate, defaultDiveRate,
				maxHeight, minHeight, myTurnRate, defaultClimbSpeed, defaultDiveSpeed);
	}

}
