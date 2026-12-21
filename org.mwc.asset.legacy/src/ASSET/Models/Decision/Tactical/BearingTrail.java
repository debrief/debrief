
package ASSET.Models.Decision.Tactical;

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

import ASSET.Models.Decision.TargetType;
import ASSET.Models.Decision.Movement.Trail;
import ASSET.Models.Movement.SimpleDemandedStatus;
import ASSET.Participants.DemandedStatus;
import ASSET.Participants.Status;
import ASSET.Scenario.ScenarioActivityMonitor;
import MWC.GUI.Editable;
import MWC.GenericData.WorldDistance;
import MWC.GenericData.WorldLocation;
import MWC.GenericData.WorldVector;

public class BearingTrail extends Trail {

	// ////////////////////////////////////////////////////////////////////
	// Member Variables
	// ////////////////////////////////////////////////////////////////////

	// ////////////////////////////////////////////////
	// editable properties
	// ////////////////////////////////////////////////
	static public class BearingTrailInfo extends MWC.GUI.Editable.EditorType {

		/**
		 * constructor for editable details of a set of Layers
		 *
		 * @param data the Layers themselves
		 */
		public BearingTrailInfo(final BearingTrail data) {
			super(data, data.getName(), "Edit");
		}

		/**
		 * editable GUI properties for our participant
		 *
		 * @return property descriptions
		 */
		@Override
		public java.beans.PropertyDescriptor[] getPropertyDescriptors() {
			try {
				final java.beans.PropertyDescriptor[] res = { prop("TargetType", "the type of vessel we are trailing"),
						prop("TrailBearing", "the bearing (ATB) at which we trail"),
						prop("TrailRange", "the range at which we trail"),
						prop("AllowableError", "the envelope allowed around the trail range"),
						prop("Name", "the name of this bearing trail model"), };
				// res[0].setPropertyEditorClass(ASSET.GUI.Editors.TargetTypeEditor.class);
				return res;
			} catch (final java.beans.IntrospectionException e) {
				e.printStackTrace();
				return super.getPropertyDescriptors();
			}
		}
	}

	// ////////////////////////////////////////////////////////////////////
	// Constructor
	// ////////////////////////////////////////////////////////////////////

	/**
	 *
	 */
	private static final long serialVersionUID = 1L;

	// ////////////////////////////////////////////////////////////////////
	// Member methods
	// ////////////////////////////////////////////////////////////////////

	/**
	 * the bearing to trail at (degrees)
	 */
	private double _trailBearing;

	public BearingTrail(final WorldDistance trailRange) {
		super(trailRange);

		super.setName("Bearing Trail");
	}

	/**
	 * get the course and speed we need to get back on track - in this case, produce
	 * a demanded status which will make us trail the target at an indicated range
	 * from him, at an indicated ATB
	 */
	@Override
	protected DemandedStatus getDemanded(final long time, final ASSET.Participants.Status status,
			final ASSET.Models.Detection.DetectionEvent detection, final ScenarioActivityMonitor monitor) {
		final SimpleDemandedStatus res = new SimpleDemandedStatus(time, status);

		final Float Brg = detection.getBearing();
		// check we have a value
		if (Brg != null) {
			// get the bearing to the target
			final double brg = this.courseToTarget(status.getId(), status.getLocation(), detection);

			// now work out the range to the target
			final WorldDistance Rng = detection.getRange();
			if (Rng != null) {

				// find the range to the target
				final WorldDistance rngToTarget = rangeToTarget(status.getId(), status.getLocation(), detection);

				// store this range
				final double rng_degs = rngToTarget.getValueIn(WorldDistance.DEGS);

				// work out where we should be
				final Float Crse = detection.getCourse();

				// check we have his course
				if (Crse != null) {
					// what's the vector to the target
					final MWC.GenericData.WorldVector toHim = new MWC.GenericData.WorldVector(
							MWC.Algorithms.Conversions.Degs2Rads(brg), rng_degs, 0);

					// so what's the target location?
					final MWC.GenericData.WorldLocation hisLoc = detection.getSensorLocation().add(toHim);

					// what's his course
					double crse = Crse.doubleValue();

					// so what bearing do we want to be on, relative to it
					crse += _trailBearing;

					final double rngDegs = super.getTrailRange().getValueIn(WorldDistance.DEGS);

					// so we've got our course. work out where we should be relative to it
					final MWC.GenericData.WorldVector vec = new MWC.GenericData.WorldVector(
							MWC.Algorithms.Conversions.Degs2Rads(crse), rngDegs, 0);

					// work out where want to be
					final MWC.GenericData.WorldLocation ourDestination = hisLoc.add(vec);

					// what's our bearing to this
					MWC.GenericData.WorldVector demandedVec = ourDestination.subtract(status.getLocation());

					// work out the change in speed we should make
					final double spdChange = Math.max(0.4, res.getSpeed() * 0.05);

					// are we very far from our required location?
					final double distError = MWC.Algorithms.Conversions.Degs2Yds(demandedVec.getRange());

					// is this outside our allowable error
					if (distError > _allowable_error.getValueIn(WorldDistance.YARDS)) {
						// we are further away than allowed, so speed up
						res.setSpeed(res.getSpeed() + spdChange);
					} else {
						// within the envelope, so slow down

						// let's try to match his state
						// now, what is his statea?
						final Status hisStat = monitor.getThisParticipant(detection.getTarget()).getStatus();
						res.setSpeed(hisStat.getSpeed());

						// put the course into the demandedDev
						demandedVec = new WorldVector(MWC.Algorithms.Conversions.Degs2Rads(hisStat.getCourse()), 0, 0);

						//
						// // do we know his speed?
						// final Float Spd = detection.getSpeed();
						//
						// if (Spd != null)
						// {
						// // copy his speed
						// res.setSpeed(Spd.doubleValue());
						// }
						// else
						// {
						// // just slow down a little
						// res.setSpeed(res.getSpeed() - spdChange);
						// }

					}

					// make a decision on our course
					res.setCourse(MWC.Algorithms.Conversions.Rads2Degs(demandedVec.getBearing()));
				} // if we know the course
			} // if we know the range
		}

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
			_myEditor = new BearingTrailInfo(this);

		return _myEditor;
	}

	public double getTrailBearing() {
		return _trailBearing;
	}

	// //////////////////////////////////////////////////////////
	// model support
	// //////////////////////////////////////////////////////////

	/**
	 * get the version details for this model.
	 */
	@Override
	public String getVersion() {
		return "$Date$";
	}

	/**
	 * reset this decision model
	 */
	@Override
	public void restart() {
		//
	}

	public void setTrailBearing(final double val) {
		_trailBearing = val;
	}

}