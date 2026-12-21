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

/**
 * PlanetMayo Ltd.  2003
 * User: Ian Mayo
 * Date: August 2003
 */

import ASSET.Models.Decision.CoreDecision;
import ASSET.Models.Decision.Movement.Move;
import ASSET.Models.Detection.DetectionList;
import ASSET.Models.Environment.EnvironmentType;
import ASSET.Models.Movement.SimpleDemandedStatus;
import ASSET.Models.Sensor.Initial.DippingActiveBroadbandSensor;
import ASSET.Models.Vessels.Helo;
import ASSET.Participants.DemandedSensorStatus;
import ASSET.Participants.DemandedStatus;
import ASSET.Participants.Status;
import ASSET.Scenario.ScenarioActivityMonitor;
import MWC.GenericData.WorldDistance;

/**
 * If we are in the hover, and the dipping sensor is housed, deploy it.
 */
public class MarkDip extends CoreDecision implements Serializable {

	//////////////////////////////////////////////////
	// editable properties
	//////////////////////////////////////////////////
	static public class MarkDipInfo extends EditorType {

		/**
		 * constructor for editable details of a set of Layers
		 *
		 * @param data the Layers themselves
		 */
		public MarkDipInfo(final MarkDip data) {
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
						prop("BodyDepth", "the depth to lower the buoy to"), };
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
	 * the depth to lower the body to (metres)
	 */
	private double _bodyDepth = 0;

	private EditorType _myEditor;

	/**
	 * constructor
	 *
	 * @param bodyDepth
	 */
	public MarkDip(final WorldDistance bodyDepth) {
		super("Mark Dip");
		this._bodyDepth = bodyDepth.getValueIn(WorldDistance.METRES);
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

		// check we're in the hover
		if (status.is(Helo.HoverStates.IN_HOVER)) {
			// is the body deployed yet?
			if (!status.is(DippingActiveBroadbandSensor.ADS_AT_DEPTH)) {
				// no, still not at depth - make another request
				res = new SimpleDemandedStatus(newTime, status);
				res.set(DippingActiveBroadbandSensor.ADS_DEPLOYED);
				final DemandedSensorStatus dss = new DemandedSensorStatus(EnvironmentType.BROADBAND_ACTIVE, true);
				dss.setDeployDepth(new Double(_bodyDepth));
				res.add(dss);
				activity = "Still lowering";
			} else {
				// ok - we've finished - just let us return null

			}
		} else {
			// we're still not in hover - request that we do
			final SimpleDemandedStatus sds = new SimpleDemandedStatus(newTime, status);
			sds.setSpeed(0);
			res = sds;
			res.set(Helo.HoverStates.IN_HOVER);
			activity = "Move to hover";
		}

		super.setLastActivity(activity);

		return res;
	}

	public WorldDistance getBodyDepth() {
		return new WorldDistance(_bodyDepth, WorldDistance.METRES);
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
			_myEditor = new MarkDipInfo(this);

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
	}

	public void setBodyDepth(final WorldDistance bodyDepth) {
		this._bodyDepth = bodyDepth.getValueIn(WorldDistance.METRES);
	}
}
