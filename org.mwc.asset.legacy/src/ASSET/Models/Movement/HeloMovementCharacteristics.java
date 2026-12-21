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
 *  $Log: HeloMovementCharacteristics.java,v $
 *  Revision 1.1  2006/08/08 14:21:48  Ian.Mayo
 *  Second import
 *
 *  Revision 1.1  2006/08/07 12:25:56  Ian.Mayo
 *  First versions
 *
 *  Revision 1.15  2004/08/31 09:36:43  Ian.Mayo
 *  Rename inner static tests to match signature **Test to make automated testing more consistent
 *
 *  Revision 1.14  2004/08/26 16:27:17  Ian.Mayo
 *  Implement editable properties
 *
 *  Revision 1.13  2004/08/25 11:20:58  Ian.Mayo
 *  Remove main methods which just run junit tests
 *
 *  Revision 1.12  2004/05/24 15:09:04  Ian.Mayo
 *  Commit changes conducted at home
 *
 *  Revision 1.1.1.1  2004/03/04 20:30:53  ian
 *  no message
 *
 *  Revision 1.11  2004/02/16 13:40:27  Ian.Mayo
 *  General improvements
 *
 *  Revision 1.10  2003/09/19 13:38:17  Ian.Mayo
 *  Switch to Speed and Distance objects instead of just doubles
 *
 *  Revision 1.9  2003/09/19 07:39:40  Ian.Mayo
 *  New manoeuvering characteristics
 *
 *  Revision 1.8  2003/09/12 07:33:56  Ian.Mayo
 *  Correct name of get turn rate accessor, switch
 *  to implementation of ClimbRateCharacteristics class
 *
 *  Revision 1.7  2003/09/03 14:06:08  Ian.Mayo
 *  correct tests, refine error message display
 *
 *
 */

/**
 * the maneuvering characteristics particular to a helo
 */
public class HeloMovementCharacteristics extends TurnRateMovementCharacteristics {

	/**
	 *
	 */
	private static final long serialVersionUID = 1L;

	/**
	 * utility generator - used for tests
	 */
	public static HeloMovementCharacteristics generateDebug(final String myName, final double accelRate,
			final double decelRate, final double fuel_usage_rate, final double maxSpeed, final double minSpeed,
			final double defaultClimbRate, final double defaultDiveRate, final double maxHeight, final double minHeight,
			final double myTurnRate, final double defaultClimbSpeed, final double defaultDiveSpeed) {
		return new HeloMovementCharacteristics(myName, new WorldAcceleration(accelRate, WorldAcceleration.M_sec_sec),
				new WorldAcceleration(decelRate, WorldAcceleration.M_sec_sec), fuel_usage_rate,
				new WorldSpeed(maxSpeed, WorldSpeed.M_sec), new WorldSpeed(minSpeed, WorldSpeed.M_sec),
				new WorldSpeed(defaultClimbRate, WorldSpeed.M_sec), new WorldSpeed(defaultDiveRate, WorldSpeed.M_sec),
				new WorldDistance(maxHeight, WorldDistance.METRES), new WorldDistance(minHeight, WorldDistance.METRES),
				myTurnRate, new WorldSpeed(defaultClimbSpeed, WorldSpeed.M_sec),
				new WorldSpeed(defaultDiveSpeed, WorldSpeed.M_sec));
	}

	//////////////////////////////////////////////////
	// constructor
	//////////////////////////////////////////////////

	public static MovementCharacteristics getSampleChars() {
		final MovementCharacteristics moves = new ASSET.Models.Movement.HeloMovementCharacteristics("merlin",
				new WorldAcceleration(Math.PI / 40, WorldAcceleration.M_sec_sec),
				new WorldAcceleration(Math.PI / 40, WorldAcceleration.M_sec_sec), 0,
				new WorldSpeed(200, WorldSpeed.Kts), new WorldSpeed(20, WorldSpeed.Kts),
				new WorldSpeed(20, WorldSpeed.Kts), new WorldSpeed(20, WorldSpeed.Kts),
				new WorldDistance(3000, WorldDistance.YARDS), new WorldDistance(30, WorldDistance.YARDS), 3,
				new WorldSpeed(20, WorldSpeed.Kts), new WorldSpeed(60, WorldSpeed.Kts));
		return moves;

	}

	public HeloMovementCharacteristics(final String myName, final WorldAcceleration accelRate,
			final WorldAcceleration decelRate, final double fuel_usage_rate, final WorldSpeed maxSpeed,
			final WorldSpeed minSpeed, final WorldSpeed defaultClimbRate, final WorldSpeed defaultDiveRate,
			final WorldDistance maxHeight, final WorldDistance minHeight, final double myTurnRate,
			final WorldSpeed defaultClimbSpeed, final WorldSpeed defaultDiveSpeed) {
		super(myName, accelRate, decelRate, fuel_usage_rate, maxSpeed, minSpeed, defaultClimbRate, defaultDiveRate,
				maxHeight, minHeight, myTurnRate, defaultClimbSpeed, defaultDiveSpeed);
	}

}
