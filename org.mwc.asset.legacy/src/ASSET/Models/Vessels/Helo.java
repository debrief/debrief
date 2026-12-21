
package ASSET.Models.Vessels;

import ASSET.Models.MovementType;
import ASSET.Models.Environment.EnvironmentType;
import ASSET.Models.Movement.MovementCharacteristics;
import ASSET.Participants.DemandedStatus;
import ASSET.Participants.Status;
import MWC.GenericData.WorldDistance;
import MWC.GenericData.WorldSpeed;

/*******************************************************************************
 * Debrief - the Open Source Maritime Analysis Application http://debrief.info
 *
 * (C) 2000-2020, Deep Blue C Technology Ltd
 *
 * This library is free software; you can redistribute it and/or modify it under
 * the terms of the Eclipse Public License v1.0
 * (http://www.eclipse.org/legal/epl-v10.html)
 *
 * This library is distributed in the hope that it will be useful, but WITHOUT
 * ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS
 * FOR A PARTICULAR PURPOSE.
 *******************************************************************************/

public class Helo extends ASSET.Participants.CoreParticipant {

	public static class HoverStates implements MovementType {
		public final static String IN_HOVER = "In_Hover";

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
		 * @param millis         the current scenario time
		 * @param currentStatus  the current platform status
		 * @param demandedStatus the current demanded status of the platform
		 * @param moves          a set of movement characteristics for this particular
		 *                       platform
		 * @return the updated status
		 */
		@Override
		public Status step(final long millis, final Status currentStatus, final DemandedStatus demandedStatus,
				final MovementCharacteristics moves) {
			return null;
		}
		////////////////////////////////////////////////////////////
		// model support
		////////////////////////////////////////////////////////////

	}

	/**
	 *
	 */
	private static final long serialVersionUID = 1L;

	public Helo(final int id) {
		this(id, null, null, null);

		// give it a dummy name
		this.setName("Helo");

		// over-ride the radiated noise levels
		_radiatedChars.add(EnvironmentType.VISUAL,
				new ASSET.Models.Mediums.Optic(15, new WorldDistance(3, WorldDistance.METRES)));
	}

	private Helo(final int id, final ASSET.Participants.Status status,
			final ASSET.Participants.DemandedStatus demStatus, final String name) {
		super(id, status, demStatus, name);
	}

	/**
	 * use our state models to update the current set of vessel states
	 *
	 * @param newTime the time we are stepping to
	 */
	@Override
	protected void updateStates(final long newTime) {
		super.updateStates(newTime);

		// there's a chance that we've arrived here without a demanded state - have a
		// check and see
		if (this.getDemandedStatus() == null) {
			// don't bother, we can't have a demanded state
			System.out.println("null dem status for:" + this + " act:" + this.getActivity());
		} else {
			// and now look after our hover deployment states

			// is anybody requesting that we go into hover?
			if (this.getDemandedStatus().is(HoverStates.IN_HOVER)) {
				// yes, are we stationary?
				if (this.getStatus().getSpeed().getValueIn(WorldSpeed.M_sec) == 0) {
					// yes, set us in hover
					this.getStatus().set(HoverStates.IN_HOVER);

					// and clear the demanded status
					this.getDemandedStatus().unset(HoverStates.IN_HOVER);
				}
			}
		}
	}

}