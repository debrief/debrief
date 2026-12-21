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

import ASSET.ScenarioType;
import ASSET.Models.Movement.SimpleDemandedStatus;
import ASSET.Participants.DemandedStatus;
import ASSET.Participants.Status;
import MWC.GUI.Editable;

/**
 * Terminate behaviour = used to stop a simulation
 */

public class Terminate extends CoreDecision implements java.io.Serializable {

	static public class UserControlInfo extends MWC.GUI.Editable.EditorType {

		/**
		 * constructor for editable details of a set of Layers
		 *
		 * @param data the Layers themselves
		 */
		public UserControlInfo(final Terminate data) {
			super(data, data.getName(), NAME);
		}

		/**
		 * return the custom editor for this object
		 */
		@Override
		public java.beans.BeanDescriptor getBeanDescriptor() {
			final java.beans.BeanDescriptor bp = new java.beans.BeanDescriptor(Terminate.class,
					ASSET.GUI.Editors.Decisions.UserControlEditor.class);
			bp.setDisplayName(super.getData().toString());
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
				final java.beans.PropertyDescriptor[] res = { prop("Active", "whether this control is active"), };
				return res;
			} catch (final java.beans.IntrospectionException e) {
				return super.getPropertyDescriptors();
			}
		}
	}

	public static final String NAME = "Terminate";

	/**
	 *
	 */
	private static final long serialVersionUID = 1L;

	/**
	 * a local copy of our editable object
	 */
	private MWC.GUI.Editable.EditorType _myEditor = null;

	/**
	 * handle my listeners
	 */
	private final java.beans.PropertyChangeSupport _pSupport = new java.beans.PropertyChangeSupport(this);

	/**
	 */
	public Terminate() {
		super(NAME);
	}

	/**
	 * somebody wants to know about us
	 */
	public void addListener(final String type, final java.beans.PropertyChangeListener listener) {
		_pSupport.addPropertyChangeListener(type, listener);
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

		final SimpleDemandedStatus res = null;

		String activity = "";

		if (isActive()) {
			// ALL YOUR BASE ARE MINE

			// get the scenario
			if (monitor instanceof ScenarioType) {
				final ScenarioType scen = (ScenarioType) monitor;
				scen.stop("Stopped by TERMINATE behaviour");
			}

			activity = "under control";
		}

		super.setLastActivity(activity);

		return res;
	}

	/**
	 * get the editor for this item
	 *
	 * @return the BeanInfo data for this editable object
	 */
	@Override
	public MWC.GUI.Editable.EditorType getInfo() {
		if (_myEditor == null)
			_myEditor = new UserControlInfo(this);

		return _myEditor;
	}

	/**
	 * get the version details for this model.
	 */
	@Override
	public String getVersion() {
		return "$Date: 2010-11-17 08:59:11 +0000 (Wed, 17 Nov 2010) $";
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

	////////////////////////////////////////////////////////////
	// model support
	////////////////////////////////////////////////////////////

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
	 * somebody wants to know about us
	 */
	public void removeListener(final String type, final java.beans.PropertyChangeListener listener) {
		_pSupport.removePropertyChangeListener(type, listener);
	}

	/**
	 * reset this decision model
	 */
	@Override
	public void restart() {
		// no detections, reset our variables
	}

}