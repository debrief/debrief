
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

import ASSET.Models.MovementType;
import ASSET.Participants.DemandedStatus;
import ASSET.Participants.Status;

/**
 * high level class which converts high level demanded statuses into the
 * detailed once necessary for the turn algorith, where applicable
 */
public class CoreMovement implements MovementType, java.io.Serializable {

	/**
	 *
	 */
	private static final long serialVersionUID = 1L;

	/**
	 * the turn algorithm we're using
	 */
	private static TurnAlgorithm _turner = new TurnAlgorithm();

	////////////////////////////////////////////////////////////
	// model support
	////////////////////////////////////////////////////////////

	/**
	 * get the version details for this model.
	 */
	@Override
	public String getVersion() {
		return "$Date$";
	}

	/**
	 * move platform forward one time step
	 *
	 * @param newTime        the current scenario time
	 * @param currentStatus  the current platform status
	 * @param demandedStatus the current demanded status of the platform
	 * @param moves          a set of movement characteristics for this particular
	 *                       platform
	 * @return the updated status
	 */

	@Override
	public Status step(final long newTime, final Status currentStatus, final DemandedStatus demandedStatus,
			final MovementCharacteristics moves) {

		Status res = null;

		SimpleDemandedStatus simpleDem = null;

		// see if we have a high level demanded status
		if (demandedStatus instanceof HighLevelDemandedStatus) {
			// switch us back to a high level dem status
			final HighLevelDemandedStatus hl = (HighLevelDemandedStatus) demandedStatus;

			// ok, see what the simple demanded status would be
			final WaypointVisitor visitType = hl.getVisitType();

			// and determine the path
			res = visitType.step(hl, currentStatus, newTime, moves, _turner);
		} else {
			// hey, it's just a simple one - go for it!
			simpleDem = (SimpleDemandedStatus) demandedStatus;

			// now pass the dem status to the turn algorithm
			res = _turner.doTurn(currentStatus, simpleDem, moves, newTime);
		}

		return res;
	}

}