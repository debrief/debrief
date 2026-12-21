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

package ASSET.Models.Decision;

import ASSET.Models.Decision.Conditions.Condition;
import ASSET.Models.Decision.Responses.Response;
import ASSET.Participants.DemandedStatus;
import ASSET.Participants.Status;
import MWC.GUI.Editable;

/**
 * Our implementation of evasion behaviour. Our vessel will attempt to evade any
 * contacts with the specified behaviour
 */

public class Composite extends CoreDecision implements java.io.Serializable {
	static public class CompositeInfo extends MWC.GUI.Editable.EditorType {

		/**
		 * constructor for editable details of a set of Layers
		 *
		 * @param data the Layers themselves
		 */
		public CompositeInfo(final Composite data) {
			super(data, data.getName(), "Edit");
		}

		/**
		 * return a description of this bean, also specifies the custom editor we use
		 *
		 * @return the BeanDescriptor
		 */
		@Override
		public java.beans.BeanDescriptor getBeanDescriptor() {
			final java.beans.BeanDescriptor bp = new java.beans.BeanDescriptor(Composite.class,
					ASSET.GUI.Editors.Decisions.CompositeEditor.class);
			bp.setDisplayName("Composite");
			return bp;
		}

		/**
		 * editable GUI properties for our participant
		 *
		 * @return property descriptions
		 */
		@Override
		public java.beans.PropertyDescriptor[] getPropertyDescriptors() {
			try {
				final java.beans.PropertyDescriptor[] res = { prop("Name", "the name of this composite behavior"), };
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
	 * the condition object we manage
	 */
	private Condition _myCondition = null;

	/**
	 * the response object we manage
	 */
	private Response _myResponse = null;

	/**
	 * a local copy of our editable object
	 */
	private MWC.GUI.Editable.EditorType _myEditor = null;

	public Composite(final Condition theCondition, final Response theResponse) {
		super("Composite Behaviour");
		_myCondition = theCondition;
		_myResponse = theResponse;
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
			final ASSET.Models.Movement.MovementCharacteristics chars, final DemandedStatus demStatus,
			final ASSET.Models.Detection.DetectionList detections, final ASSET.Scenario.ScenarioActivityMonitor monitor,
			final long time) {

		DemandedStatus res = null;

		Object test = null;

		// check we have a condition
		if (_myCondition != null) {
			test = _myCondition.test(status, detections, time, null);
		} else {
			// if we haven't got a condition just produce a Long containing the time
			test = new Boolean(true);
		}

		// ok, continue if everything was ok
		if (test != null) {
			res = _myResponse.direct(test, status, demStatus, detections, monitor, time);
		}

		super.setLastActivity(_myResponse.getActivity());

		return res;
	}

	public Condition getCondition() {
		return _myCondition;
	}

	/**
	 * get the editor for this item
	 *
	 * @return the BeanInfo data for this editable object
	 */
	@Override
	public MWC.GUI.Editable.EditorType getInfo() {
		if (_myEditor == null)
			_myEditor = new CompositeInfo(this);

		return _myEditor;
	}

	////////////////////////////////////////////////////////////
	// model support
	////////////////////////////////////////////////////////////

	public Response getResponse() {
		return _myResponse;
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

	////////////////////////////////////////////////////
	// editor info class
	////////////////////////////////////////////////////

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
		_myCondition.restart();
		_myResponse.restart();
	}

}