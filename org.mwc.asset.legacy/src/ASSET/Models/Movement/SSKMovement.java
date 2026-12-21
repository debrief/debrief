
package ASSET.Models.Movement;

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
import ASSET.Participants.DemandedStatus;
import ASSET.Participants.Status;

public class SSKMovement extends CoreMovement {

	/**
	 *
	 */
	private static final long serialVersionUID = 1L;
	/**
	 * how quickly we recharge (per second)
	 *
	 */
	private double _chargeRate = 0.006;

	/**
	 * get the rate at which this SSK recharges (units per second)
	 *
	 */
	public double getChargeRate() {
		return _chargeRate;
	}

	/**
	 * get the version details for this model.
	 */
	@Override
	public String getVersion() {
		return "$Date$";
	}

	/**
	 * set the rate at which this SSK recharges (units per second)
	 *
	 */
	public void setChargeRate(final double val) {
		_chargeRate = val;
	}

	////////////////////////////////////////////////////////////
	// model support
	////////////////////////////////////////////////////////////

	/**
	 * step this movement model forward through the indicated period
	 *
	 */
	@Override
	public Status step(final long newTime, final Status currentStatus, final DemandedStatus demandedStatus,
			final MovementCharacteristics moves) {

		// what's the old time?
		final long oldTime = currentStatus.getTime();

		// get the actual movement
		final Status res = super.step(newTime, currentStatus, demandedStatus, moves);

		// if we are at or above charge depth, perform recharge
		if (-res.getLocation().getDepth() >= ASSET.Models.Vessels.SSK.CHARGE_HEIGHT) {

			// how long did we recharge for?
			final double secs = (newTime - oldTime) / 1000d;

			// how much can we recharge in this period?
			final double charged = secs * getChargeRate();

			// recharge us back up to our maximum
			res.setFuelLevel(Math.min(res.getFuelLevel() + charged, 100d));

		}

		return res;
	}

}