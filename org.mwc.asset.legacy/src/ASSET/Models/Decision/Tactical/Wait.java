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

import ASSET.Models.Detection.DetectionList;
import ASSET.Models.Movement.SimpleDemandedStatus;
import ASSET.Participants.DemandedStatus;
import ASSET.Participants.Status;
import ASSET.Scenario.ScenarioActivityMonitor;
import MWC.GenericData.Duration;
import MWC.GenericData.WorldSpeed;

/**
 * Just hang around for the designated period
 */
public class Wait extends TimedDecision {

	// ////////////////////////////////////////////////
	// editable properties
	// ////////////////////////////////////////////////
	static public class WaitInfo extends EditorType {

		/**
		 * constructor for editable details of a set of Layers
		 *
		 * @param data the Layers themselves
		 */
		public WaitInfo(final Wait data) {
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

	/**
	 * simple constructor to define essential items
	 *
	 * @param myDuration how long to wait for
	 * @param myName     our name
	 */
	public Wait(final Duration myDuration, final String myName) {
		super(myDuration, myName);
	}

	@Override
	protected EditorType createEditor() {
		return new WaitInfo(this);
	}

	/**
	 * decide the course of action to take, or return null to no be used
	 *
	 * @param status     the current status of the participant
	 * @param detections the current list of detections for this participant
	 * @param monitor    the object which handles weapons release/detonation
	 * @param newTime    the time this decision is to be made
	 */
	@Override
	public DemandedStatus decide(final Status status, final ASSET.Models.Movement.MovementCharacteristics chars,
			final DemandedStatus demStatus, final DetectionList detections, final ScenarioActivityMonitor monitor,
			final long newTime) {
		DemandedStatus res = null;

		String activity = "";

		startTimer(newTime, demStatus);

		// now check whether we have any remaining wait
		if (hasExpired(newTime)) {
			// all done! restore the prior status
			res = takeOriginalStatus();
		} else {

			// are we working towards a demanded status?
			if (demStatus instanceof SimpleDemandedStatus) {
				// we're introducing stationery change
				final Status beStationery = new Status(status);
				beStationery.setSpeed(new WorldSpeed(0, WorldSpeed.Kts));
				res = new SimpleDemandedStatus(newTime, beStationery);
			} else {
				// no, still not at depth - make another request
				res = new SimpleDemandedStatus(newTime, status);
			}

			activity = "Still waiting";

		}

		super.setLastActivity(activity);

		return res;
	}
}
