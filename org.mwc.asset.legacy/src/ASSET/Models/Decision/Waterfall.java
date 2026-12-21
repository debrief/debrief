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

import java.util.Iterator;
import java.util.Vector;

import ASSET.Models.DecisionType;
import ASSET.Participants.Status;
import MWC.GUI.Editable;

/**
 * Represents a Waterfall of prioritised behaviours. If a higher priority
 * behaviour is not applicable, it will return a NULL demanded status object,
 * and processing will fall to the behaviour with next lower priority, and so on
 * until a "catch-all" behaviour is supplied which will always return a demanded
 * course, or not, in which case the Waterfall returns null. Company:
 *
 * @author Ian Mayo
 * @version 1.0
 */

public class Waterfall extends CoreDecision implements java.io.Serializable, BehaviourList {

	////////////////////////////////////////////////////////////
	// member variables
	////////////////////////////////////////////////////////////

	////////////////////////////////////////////////////////////////////////////
	// embedded class, used for editing the object
	////////////////////////////////////////////////////////////////////////////
	/**
	 * the definition of what is editable about this object
	 */
	public class WaterfallInfo extends CoreDecisionInfo {

		/**
		 * constructor for editable details of a set of Layers
		 *
		 * @param data the Layers themselves
		 */
		public WaterfallInfo(final Waterfall data) {
			super(data);
		}

		/**
		 * return a description of this bean, also specifies the custom editor we use
		 *
		 * @return the BeanDescriptor
		 */
		@Override
		public java.beans.BeanDescriptor getBeanDescriptor() {
			final java.beans.BeanDescriptor bp = new java.beans.BeanDescriptor(Waterfall.class,
					ASSET.GUI.Editors.Decisions.WaterfallEditor.class);
			bp.setDisplayName("Waterfall");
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
				final java.beans.PropertyDescriptor[] res = {
						prop("Name", "the current location of this participant"), };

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

	final static protected int INVALID_DECISION = Integer.MAX_VALUE;

	/**
	 * handle my listeners
	 */
	private final java.beans.PropertyChangeSupport _pSupport = new java.beans.PropertyChangeSupport(this);

	/**
	 * my list of decision models
	 */
	protected Vector<DecisionType> _myDecisions;

	/**
	 * an instance of our editor
	 */
	protected MWC.GUI.Editable.EditorType _myEditor = null;

	/**
	 * the index of the last decision model called. we keep track of the previous
	 * model so we can call it's interrupted method after a higher-priority
	 * behaviour interrupts it
	 *
	 * @see ASSET.Models.DecisionType#interrupted(ASSET.Participants.Status)
	 */
	protected int _lastDecision = INVALID_DECISION;

	////////////////////////////////////////////////////////////
	// member methods
	////////////////////////////////////////////////////////////

	////////////////////////////////////////////////////////////
	// constructor
	////////////////////////////////////////////////////////////
	public Waterfall() {
		this("Waterfall");
	}

	public Waterfall(final String name) {
		super(name);
		_myDecisions = new Vector<DecisionType>(0, 1);
	}

	/**
	 * somebody wants to know about us
	 */
	@Override
	public void addListener(final String type, final java.beans.PropertyChangeListener listener) {
		_pSupport.addPropertyChangeListener(type, listener);
	}

	/**
	 * performed the waterfalled decision, if a model does not return a demanded
	 * status, we move on to the next one
	 */
	@Override
	public ASSET.Participants.DemandedStatus decide(final ASSET.Participants.Status status,
			final ASSET.Models.Movement.MovementCharacteristics chars,
			final ASSET.Participants.DemandedStatus demStatus, final ASSET.Models.Detection.DetectionList detections,
			final ASSET.Scenario.ScenarioActivityMonitor monitor, final long time) {
		ASSET.Participants.DemandedStatus res = null;

		String activity = "";

		int thisIndex;

		for (thisIndex = 0; thisIndex < _myDecisions.size(); thisIndex++) {
			final ASSET.Models.DecisionType dt = _myDecisions.elementAt(thisIndex);

			// make a decision
			res = dt.decide(status, chars, demStatus, detections, monitor, time);

			// did this work?
			if (res != null) {
				activity = dt.getActivity();

				fireUpdate(UPDATED, dt);

				// yes, drop out
				break;
			}
		}

		// hey, have we previously made a decision
		if (_lastDecision != INVALID_DECISION) {
			// ok. have we change decision model?
			if (thisIndex != _lastDecision) {
				// yes. Is the new one of higher priority?
				if (thisIndex < _lastDecision) {
					// yes, fire the last model's interrupted method
					final ASSET.Models.DecisionType dt = _myDecisions.elementAt(_lastDecision);
					dt.interrupted(status);
				}
			}
		}

		// output the activity (even though it will include both the waterfall and
		// activity reports)
		super.setLastActivity(activity);

		// just check if none of our models fired. If not, we need to set this decision
		// as invalid
		if (thisIndex == _myDecisions.size())
			thisIndex = INVALID_DECISION;

		// ok, now remember the decision model
		_lastDecision = thisIndex;

		return res;
	}

	protected void fireUpdate(final String type, final ASSET.Models.DecisionType decider) {
		_pSupport.firePropertyChange(type, null, decider);
	}

	@Override
	public String getBehaviourName() {
		return "Waterfall";
	}

	/**
	 * get the editor for this item
	 *
	 * @return the BeanInfo data for this editable object
	 */
	@Override
	public MWC.GUI.Editable.EditorType getInfo() {
		if (_myEditor == null)
			_myEditor = new WaterfallInfo(this);

		return _myEditor;
	}

	@Override
	public Vector<DecisionType> getModels() {
		return _myDecisions;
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

	////////////////////////////////////////////////////////////
	// model support
	////////////////////////////////////////////////////////////

	/**
	 * put the indicated decision model at the head of our list
	 */
	@Override
	public void insertAtFoot(final ASSET.Models.DecisionType decision) {
		_myDecisions.addElement(decision);
	}

	/**
	 * put the indicated decision model at the head of our list
	 */
	@Override
	public void insertAtHead(final ASSET.Models.DecisionType decision) {
		_myDecisions.insertElementAt(decision, 0);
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
	 * somebody wants to know about us
	 */
	@Override
	public void removeListener(final String type, final java.beans.PropertyChangeListener listener) {
		_pSupport.removePropertyChangeListener(type, listener);
	}

	/**
	 * reset this decision model
	 */
	@Override
	public void restart() {
		// forget what the last decision made was
		_lastDecision = INVALID_DECISION;

		// pass the restart to the child events
		final Iterator<DecisionType> it = _myDecisions.iterator();
		while (it.hasNext()) {
			final DecisionType dm = it.next();
			dm.restart();
		}

	}

}