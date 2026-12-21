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

package ASSET.Models.Decision.Tactical;

import java.beans.IntrospectionException;
import java.beans.PropertyDescriptor;

import ASSET.ParticipantType;
import ASSET.Models.Detection.DetectionList;
import ASSET.Participants.DemandedStatus;
import ASSET.Participants.Status;
import ASSET.Scenario.ScenarioActivityMonitor;
import MWC.GenericData.Duration;

/**
 * keep the participant asleep (not alive) for the designated period, then wake
 * it
 */
public class DeferredBirth extends TimedDecision {

	// ////////////////////////////////////////////////
	// editable properties
	// ////////////////////////////////////////////////
	static public class WaitInfo extends EditorType {

		/**
		 * constructor for editable details of a set of Layers
		 *
		 * @param data the Layers themselves
		 */
		public WaitInfo(final DeferredBirth data) {
			super(data, data.getName(), "Edit");
		}

		/**
		 * editable GUI properties for our participant
		 *
		 * @return property descriptions
		 */
		@Override
		public PropertyDescriptor[] getPropertyDescriptors() {
			try {
				final PropertyDescriptor[] res = { prop("Name", "the name of this decision model"),
						prop("Duration", "the period to wait for"), };
				return res;
			} catch (final IntrospectionException e) {
				e.printStackTrace();
				return super.getPropertyDescriptors();
			}
		}
	}

	/**
	 *
	 */
	private static final long serialVersionUID = 1L;

	public DeferredBirth(final Duration myDuration, final String myName) {
		super(myDuration, myName);
	}

	@Override
	protected EditorType createEditor() {
		return new WaitInfo(this);
	}

	@Override
	public DemandedStatus decide(final Status status, final ASSET.Models.Movement.MovementCharacteristics chars,
			final DemandedStatus demStatus, final DetectionList detections, final ScenarioActivityMonitor monitor,
			final long newTime) {
		DemandedStatus res = null;

		String activity = "";

		// get the participant
		final int platformId = status.getId();

		if (monitor != null) {
			final ParticipantType thisP = monitor.getThisParticipant(platformId);

			startTimer(newTime, demStatus);

			// now check whether we have any remaining wait
			if (hasExpired(newTime)) {
				// all done! restore the prior status
				res = takeOriginalStatus();

				if (!thisP.getAlive()) {
					// set the status as the current time - otherwise we jump forward
					// absolutely miles
					thisP.getStatus().setTime(newTime);

					// ok, wake it up
					thisP.setAlive(true);
				}
			} else {
				// just double check it's asleep
				thisP.setAlive(false);
				activity = "Still waiting";
			}

			super.setLastActivity(activity);
		}

		return res;
	}
}
