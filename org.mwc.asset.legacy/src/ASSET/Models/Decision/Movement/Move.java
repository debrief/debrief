
package ASSET.Models.Decision.Movement;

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

import ASSET.Models.Decision.CoreDecision;
import ASSET.Models.Movement.SimpleDemandedStatus;
import ASSET.Participants.DemandedStatus;
import ASSET.Participants.Status;
import MWC.GUI.Editable;
import MWC.GenericData.WorldDistance;
import MWC.GenericData.WorldLocation;
import MWC.GenericData.WorldSpeed;
import MWC.GenericData.WorldVector;

/**
 * behaviour to travel at an indicated speed and course for an indicated
 * distance. An optional depth value is available
 */
public class Move extends CoreDecision implements java.io.Serializable {

	//////////////////////////////////////////////////////////////////////
	// Member Variables
	//////////////////////////////////////////////////////////////////////

	static private class MoveInfo extends MWC.GUI.Editable.EditorType {

		/**
		 * constructor for editable details of a set of Layers
		 *
		 * @param data the Layers themselves
		 */
		public MoveInfo(final Move data) {
			super(data, data.getName(), "Move");
		}

		/**
		 * editable GUI properties for our participant
		 *
		 * @return property descriptions
		 */
		@Override
		public java.beans.PropertyDescriptor[] getPropertyDescriptors() {
			try {
				final java.beans.PropertyDescriptor[] res = { prop("Speed", "the speed we transit at (kts)"),
						prop("Course", "the course to travel at (degs)"), prop("Distance", "the distance we travel"),
						prop("Height", "the height to travel at (or -999 to ignore depth)"),
						prop("Name", "the name of this transit model"), };

				return res;
			} catch (final java.beans.IntrospectionException e) {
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
	 * the depth to use as INVALID_DEPTH
	 */
	public final static double INVALID_DEPTH = -999;

	/**
	 * our transit speed for this passage
	 */
	private WorldSpeed _mySpeed = null;

	/**
	 * the (optional) depth to travel at
	 */
	private WorldDistance _myHeight = null;

	/**
	 * the course to travel on (degs)
	 */
	private Double _myCourse = null;

	/**
	 * the distance to travel
	 */
	private WorldDistance _theDistance;

	/**
	 * the point we're heading for
	 */
	protected WorldLocation _theDestination = null;

	/**
	 * the threshold to use to decide if we are at our destination (yds)
	 */
	private double _threshold = 500;

	//////////////////////////////////////////////////////////////////////
	// Constructor
	//////////////////////////////////////////////////////////////////////

	/**
	 * a local copy of our editable object
	 */
	private MWC.GUI.Editable.EditorType _myEditor = null;

	//////////////////////////////////////////////////////////////////////
	// Member methods
	//////////////////////////////////////////////////////////////////////

	/**
	 * whether this represents a single transit, and is now complete
	 */
	private boolean _transit_complete = false;

	public Move() {
		super("Move");
	}

	@Override
	public DemandedStatus decide(final Status status, final ASSET.Models.Movement.MovementCharacteristics chars,
			final DemandedStatus demStatus, final ASSET.Models.Detection.DetectionList detections,
			final ASSET.Scenario.ScenarioActivityMonitor monitor, final long time) {
		// create the output object
		SimpleDemandedStatus res = null;

		String thisActivity = null;

		// have we completed this manoeuvre?
		if (_transit_complete) {
			res = null;
			return res;
		}

		// find out where we are
		final WorldLocation currentLoc = status.getLocation();

		// are we running towards a destination?
		if (_theDistance == null) {
			// ok, we're not heading towards a particular point, just put us onto the
			// correct course and
			// speed
			final double curSpeed = status.getSpeed().getValueIn(WorldSpeed.M_sec);
			final double curCourse = status.getCourse();
			final double curHeight = -status.getLocation().getDepth();

			thisActivity = "";

			// are we already working to a simple demanded course/speed/depth?
			if (demStatus instanceof SimpleDemandedStatus) {
				res = new SimpleDemandedStatus(time, (SimpleDemandedStatus) demStatus);
			} else {
				res = new SimpleDemandedStatus(time, status);
			}

			if (_mySpeed != null) {
				if (curSpeed != _mySpeed.getValueIn(WorldSpeed.M_sec)) {
					thisActivity += " speed to:" + (int) _mySpeed.getValueIn(WorldSpeed.Kts);
					res.setSpeed(_mySpeed.getValueIn(WorldSpeed.M_sec));
				}
			}

			if (_myCourse != null) {
				if (curCourse != _myCourse.doubleValue()) {
					thisActivity += " course to:" + _myCourse.doubleValue();
					res.setCourse(_myCourse.doubleValue());
				}
			}

			if (_myHeight != null) {
				if (curHeight != _myHeight.getValueIn(WorldDistance.METRES)) {
					thisActivity += " height to:" + _myHeight.getValueIn(WorldDistance.METRES);
					res.setHeight(_myHeight.getValueIn(WorldDistance.METRES));
				}
			}

			// did we update any?
			if (thisActivity == "") {
				// no - we must be ok,
				res = null;
			} else {
				// cool, the res is set already
			}

		} else {

			// do we have our destination?
			if (_theDestination == null) {
				// no, this is the first time we've been called. Calculate where we're going to
				final WorldVector vector = new WorldVector(
						MWC.Algorithms.Conversions.Degs2Rads(this._myCourse.doubleValue()),
						_theDistance.getValueIn(WorldDistance.DEGS), 0);

				_theDestination = new WorldLocation(currentLoc);
				_theDestination.addToMe(vector);
			} else {
				// ok, we're up and running, have we reached our destination

				// how far to the target
				final double rngDegs = currentLoc.subtract(_theDestination).getRange();

				// and in yards
				final double rngYds = MWC.Algorithms.Conversions.Degs2Yds(rngDegs);

				if (rngYds < _threshold) {
					// right, we've got there. Mark complete
					_transit_complete = true;

					super.setLastActivity(thisActivity);

					// and drop out
					return res;
				}

			}

			// ok, now steer to the destination
			final double brg_rads = _theDestination.subtract(currentLoc).getBearing();
			final double brgDegs = MWC.Algorithms.Conversions.Rads2Degs(brg_rads);

			// and set the course in degs
			res = new SimpleDemandedStatus(time, status);
			res.setCourse(brgDegs);

			// do we have depth?
			if (_myHeight != null)
				res.setHeight(_myHeight.getValueIn(WorldDistance.METRES));

			// and the speed
			if (_mySpeed != null)
				res.setSpeed(_mySpeed.getValueIn(WorldSpeed.M_sec));

			thisActivity = "Heading for target location";

		}

		super.setLastActivity(thisActivity);

		return res;

	}

	/**
	 * set the course to travel (degs)
	 *
	 * @return the course (degs)
	 */
	public Double getCourse() {
		return _myCourse;
	}

	/**
	 * get the distance to travel
	 *
	 * @return the Distance to travel
	 */
	public WorldDistance getDistance() {
		return _theDistance;
	}

	/**
	 * get the depth to travel at
	 *
	 * @return
	 */
	public WorldDistance getHeight() {
		return _myHeight;
	}

	/**
	 * get the editor for this item
	 *
	 * @return the BeanInfo data for this editable object
	 */
	@Override
	public MWC.GUI.Editable.EditorType getInfo() {
		if (_myEditor == null)
			_myEditor = new MoveInfo(this);

		return _myEditor;
	}

	/**
	 * the speed we transit at (m/sec)
	 */
	public WorldSpeed getSpeed() {
		return _mySpeed;
	}

	/**
	 * the threshold we use to decide if we are at our location (yds)
	 */
	public double getThreshold() {
		return _threshold;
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

	/**
	 * reset this decision model
	 */
	@Override
	public void restart() {
		_transit_complete = false;
	}

	/**
	 * set the course to travel (degs)
	 *
	 * @param theCourse the course (degs)
	 */
	public void setCourse(final Double theCourse) {
		this._myCourse = theCourse;
	}

	/**
	 * set the distance to travel
	 *
	 * @param theDistance
	 */
	public void setDistance(final WorldDistance theDistance) {
		this._theDistance = theDistance;
	}

	////////////////////////////////////////////////////////////
	// model support
	////////////////////////////////////////////////////////////

	/**
	 * set the depth to travel at (though -999 is treated as null value)
	 *
	 * @param theHeight
	 */
	public void setHeight(final WorldDistance theHeight) {
		// just see if it's an invalid depth
		if (theHeight.getValueIn(WorldDistance.METRES) == INVALID_DEPTH) {
			_myHeight = null;
		} else
			_myHeight = theHeight;
	}

	/**
	 * the speed we transit at (m/sec)
	 */
	public void setSpeed(final WorldSpeed newSpeed) {
		_mySpeed = newSpeed;
	}

	/**
	 * the threshold we use to decide if we are at our location (yds)
	 */
	public void setThreshold(final double val) {
		_threshold = val;
	}

}