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

import ASSET.Models.Decision.CoreDecision;
import ASSET.Models.Decision.TargetType;
import ASSET.Models.Detection.DetectionEvent;
import ASSET.Participants.Status;
import ASSET.Scenario.ScenarioActivityMonitor;
import MWC.GUI.Editable;
import MWC.GenericData.WorldDistance;

/**
 * Our implementation of detonation. A weapon (or vessel) may detonate at an
 * indicate range from an indicated type of target
 */

public class Detonate extends CoreDecision implements java.io.Serializable {
	static public class DetonateInfo extends MWC.GUI.Editable.EditorType {

		/**
		 * constructor for editable details of a set of Layers
		 *
		 * @param data the Layers themselves
		 */
		public DetonateInfo(final Detonate data) {
			super(data, data.getName(), "Detonate");
		}

		/**
		 * editable GUI properties for our participant
		 *
		 * @return property descriptions
		 */
		@Override
		public java.beans.PropertyDescriptor[] getPropertyDescriptors() {
			try {
				final java.beans.PropertyDescriptor[] res = {
						prop("TargetType", "the type of vessel this model is evading"),
						prop("DetonationRange", "the range at which we detonate(yds)"),
						prop("Name", "the name of this detonation model"),
						prop("Power", "the power of this detonation"), };
				// res[0].setPropertyEditorClass(ASSET.GUI.Editors.TargetTypeEditor.class);
				return res;
			} catch (final java.beans.IntrospectionException e) {
				return super.getPropertyDescriptors();
			}
		}
	}

	/**
	 *
	 */
	private static final long serialVersionUID = 1L;

	/**
	 * the range at which we detonate (yds)
	 */
	private WorldDistance _myRange;

	/**
	 * the power of the detonation
	 */
	private double _myPower;

	/****************************************************
	 * constructor
	 ***************************************************/

	/**
	 * the type of target detonate next to
	 */
	private TargetType _myTarget = new TargetType();

	/**
	 * a local copy of our editable object
	 */
	private MWC.GUI.Editable.EditorType _myEditor = null;

	/**
	 * <init>
	 *
	 * @param myTarget      the type of target we detonate next to
	 * @param detonateRange the range at which we detonate (yds)
	 * @param thePower      the strength of explosive in the detonation
	 */
	public Detonate(final TargetType myTarget, final WorldDistance detonateRange, final double thePower) {
		super("Detonate");
		_myTarget = myTarget;
		_myRange = detonateRange;
		_myPower = thePower;
	}

	/**
	 * decide
	 *
	 * @param status parameter for decide
	 * @param time   parameter for decide
	 * @return the returned ASSET.Participants.DemandedStatus
	 */
	@Override
	public ASSET.Participants.DemandedStatus decide(final ASSET.Participants.Status status,
			final ASSET.Models.Movement.MovementCharacteristics chars,
			final ASSET.Participants.DemandedStatus demStatus, final ASSET.Models.Detection.DetectionList detections,
			final ScenarioActivityMonitor monitor, final long time) {

		final ASSET.Participants.DemandedStatus res = null;

		DetectionEvent theTarget = null;

		String activity = "";

		// do we have any detections?
		if (detections != null) {
			// get bearing to first detection
			final int len = detections.size();
			if (len > 0) {
				THROUGH_DETECTIONS: for (int i = 0; i < len; i++) {

					final ASSET.Models.Detection.DetectionEvent de = detections.getDetection(i);
					// do we know the range
					final WorldDistance rng = de.getRange();
					if (rng != null) {
						// is this of our target type
						final ASSET.Participants.Category thisTarget = de.getTargetType();
						if (_myTarget.matches(thisTarget)) {
							// ok, is it close enough
							final double theRng = rng.getValueIn(WorldDistance.YARDS);
							final double myRngYds = _myRange.getValueIn(WorldDistance.YARDS);
							if (theRng < myRngYds) {
								// ok, detonate
								// remember the details of the detection
								activity = "Detonation following:" + de.toString();

								// and calculate what we need to do
								theTarget = de;

								// drop out of this loop, now that we have a target
								break;
							}
						} else {
							// drop out to the next detections
							continue THROUGH_DETECTIONS;
						}

					} // if we know the bearing
				} // looping through the detections
			} // if we have any detections
		} // if the detections object was received

		// did we find a target?
		if (theTarget != null) {
			// do the detonation!!!
			if (monitor != null) {
				monitor.detonationAt(status.getId(), status.getLocation(), _myPower);
			}
		}

		super.setLastActivity(activity);

		return res;
	}

	/**
	 * the range at which to explode
	 */
	public WorldDistance getDetonationRange() {
		return _myRange;
	}

	/**
	 * get the editor for this item
	 *
	 * @return the BeanInfo data for this editable object
	 */
	@Override
	public MWC.GUI.Editable.EditorType getInfo() {
		if (_myEditor == null)
			_myEditor = new DetonateInfo(this);

		return _myEditor;
	}

	/**
	 * the range at which to explode
	 */
	public double getPower() {
		return _myPower;
	}

	/**
	 * getTargetToEvade
	 *
	 * @return the returned TargetType
	 */
	public TargetType getTargetType() {
		return _myTarget;
	}

	/**
	 * get the version details for this model.
	 */
	@Override
	public String getVersion() {
		return "$Date$";
	}

	//////////////////////////////////////////////////////////////////////
	// editable data
	//////////////////////////////////////////////////////////////////////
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

	/**
	 * reset this decision model
	 */
	@Override
	public void restart() {
		// no detections, reset our variables
	}

	////////////////////////////////////////////////////////////
	// model support
	////////////////////////////////////////////////////////////

	/**
	 * the range at which to explode
	 */
	public void setDetonationRange(final WorldDistance newRange) {
		_myRange = newRange;
	}

	/**
	 * the range at which to explode
	 */
	public void setPower(final double newPower) {
		_myPower = newPower;
	}

	/**
	 * setTargetToEvade
	 *
	 * @param target parameter for setTargetToEvade
	 */
	public void setTargetType(final TargetType target) {
		_myTarget = target;
	}
}