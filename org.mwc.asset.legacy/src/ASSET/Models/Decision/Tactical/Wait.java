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
import java.io.Serializable;

import ASSET.Models.Decision.CoreDecision;
import ASSET.Models.Detection.DetectionList;
import ASSET.Models.Movement.SimpleDemandedStatus;
import ASSET.Participants.DemandedStatus;
import ASSET.Participants.Status;
import ASSET.Scenario.ScenarioActivityMonitor;
import MWC.GenericData.Duration;
import MWC.GenericData.WorldSpeed;

/**
 * PlanetMayo Ltd.  2003
 * User: Ian.Mayo
 * Date: 03-Sep-2003
 * Time: 09:55:35
 */

/**
 * Just hang around for the designated period
 */
public class Wait extends CoreDecision implements Serializable {

	//////////////////////////////////////////////////
	// editable properties
	//////////////////////////////////////////////////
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
	 * the time to wait for
	 */
	private Duration _myDuration;

	//////////////////////////////////////////////////
	// constructor
	//////////////////////////////////////////////////

	/**
	 * the time at which we finish waiting
	 */
	protected long _expiryTime = -1;

	//////////////////////////////////////////////////
	// member methods
	//////////////////////////////////////////////////

	/**
	 * the previous status for this platform (so we can return to it on completion)
	 *
	 */
	private DemandedStatus _originalStatus;

	private EditorType _myEditor;

	/**
	 * simple constructor to define essential items
	 *
	 * @param myDuration how long to wait for
	 * @param myName     our name
	 */
	public Wait(final Duration myDuration, final String myName) {
		super(myName);
		this._myDuration = myDuration;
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

		// have we been called yet
		if (_expiryTime == -1) {
			// no, initialise ourseves
			_expiryTime = newTime + _myDuration.getMillis();
			_originalStatus = demStatus;
		}

		// now check whether we have any remaining wait
		if (newTime >= _expiryTime) {
			// all done!
			// restore the prior status
			res = _originalStatus;
			_originalStatus = null;
		} else {

			// are we working towards a demanded status?
			if (demStatus instanceof SimpleDemandedStatus) {
				// keep us heading towards the current dem status
				// res = new SimpleDemandedStatus(newTime, (SimpleDemandedStatus) demStatus);
				// CHANGE: we're introducing stationery change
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

	public Duration getDuration() {
		return _myDuration;
	}

	//////////////////////////////////////////////////
	// property editing
	//////////////////////////////////////////////////

	/**
	 * get the editor for this item
	 *
	 * @return the BeanInfo data for this editable object
	 */
	@Override
	public EditorType getInfo() {
		if (_myEditor == null)
			_myEditor = new WaitInfo(this);

		return _myEditor;
	}

	/**
	 * get the version details for this model.
	 */
	@Override
	public String getVersion() {
		return "$Date$";
	}

	/**
	 * whether there is any edit information for this item this is a convenience
	 * function to save creating the EditorType data first
	 *
	 * @return yes/no
	 */
	@Override
	public boolean hasEditor() {
		return true;
	}

	/**
	 * indicate to this model that its execution has been interrupted by another
	 * (prob higher priority) model
	 *
	 * @param currentStatus
	 */
	@Override
	public void interrupted(final Status currentStatus) {
		// ignore.
	}

	////////////////////////////////////////////////////////////
	// model support
	////////////////////////////////////////////////////////////

	/**
	 * reset this decision model
	 */
	@Override
	public void restart() {
		_expiryTime = -1;
	}

	public void setDuration(final Duration myDuration) {
		this._myDuration = myDuration;
	}
}
