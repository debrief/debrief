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
 * ASSET from PlanetMayo Ltd
 * User: Ian.Mayo
 * Date: $Date$
 * Time: $Time:$
 */

import ASSET.Models.Decision.CoreDecision;
import ASSET.Models.Decision.Movement.TransitWaypoint;
import ASSET.Models.Detection.DetectionList;
import ASSET.Models.Movement.MovementCharacteristics;
import ASSET.Models.Movement.OnTopWaypoint;
import ASSET.Participants.DemandedStatus;
import ASSET.Participants.Status;
import ASSET.Scenario.ScenarioActivityMonitor;
import MWC.GenericData.WorldDistance;
import MWC.GenericData.WorldLocation;
import MWC.GenericData.WorldPath;
import MWC.GenericData.WorldSpeed;
import MWC.GenericData.WorldVector;

/**
 * Class implementing a square-shaped search pattern around an initial datum
 */
public final class ExpandingSquareSearch extends CoreDecision implements Serializable {

	//////////////////////////////////////////////////
	// member variables
	//////////////////////////////////////////////////

	//////////////////////////////////////////////////
	// editable properties
	//////////////////////////////////////////////////
	static public class ExpandingSquareSearchInfo extends EditorType {

		/**
		 * constructor for editable details of a set of Layers
		 *
		 * @param data the Layers themselves
		 */
		public ExpandingSquareSearchInfo(final ExpandingSquareSearch data) {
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
				final PropertyDescriptor[] res = { prop("Name", "the name of this bearing trail model"),
						prop("Clockwise", "whether to search clockwise or not"),
						prop("InitialTrack", "the initial heading for the search"),
						prop("MaxLegs", "the maximum number of legs to conduct"),
						prop("TrackSpacing", "the spacing to use between legs"),
						prop("Origin", "the start point of the search"), };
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
	 * the default number of legs to produce
	 */
	private static final int DEFAULT_ROUTE_LENGTH = 1000;

	private static final String EXP_SQUARE_SEARCH = "Performing expanding square search";

	/**
	 * create the area search path as a route
	 *
	 * @param maxLegs      the maximum number of legs to fly
	 * @param flyClockwise whether to fly clockwise
	 * @param origin       the start datum
	 * @param trackSpacing the spacing between loops of the spiral
	 * @param initialTrack the initial course to steer
	 * @return a path containing the route to fly
	 */
	protected static WorldPath createSearchRoute(final Integer maxLegs, final MovementCharacteristics chars,
			final boolean flyClockwise, final WorldLocation origin, final WorldDistance trackSpacing,
			final double initialTrack, final double currentSpeed) {
		// no - we'd better do it then.
		final WorldPath route = new WorldPath();

		// and now fill in the positions
		int routeLen = 0;

		if (maxLegs != null)
			routeLen = maxLegs.intValue();
		else
			routeLen = DEFAULT_ROUTE_LENGTH;

		// what's the turning circle
		final double turn_circle_rad_degs = MWC.Algorithms.Conversions
				.m2Degs(chars.getTurningCircleDiameter(currentSpeed)) / 1.5;

		// remember the 90 deg turn in rads
		double turn90 = MWC.Algorithms.Conversions.Degs2Rads(90);

		// and turn us left if needed
		if (!flyClockwise)
			turn90 = -turn90;

		// remember the last location
		WorldLocation currentLocation = origin;

		// and the previous location
		WorldLocation lastLocation = currentLocation;

		// remember the last heading
		double lastHeading = MWC.Algorithms.Conversions.Degs2Rads(initialTrack);

		// insert the start datum
		route.addPoint(currentLocation);

		final WorldVector thisLeg = new WorldVector(0, 0, 0);

		// so, let's get going
		for (int i = 1; i <= routeLen; i++) {
			// create the vector
			thisLeg.setValues(lastHeading, ((i + 1) / 2) * trackSpacing.getValueIn(WorldDistance.DEGS), 0);

			// create the new position
			currentLocation = currentLocation.add(thisLeg);

			// what's the range from the previous location?
			if (lastLocation != null) {
				final double rngToLast = currentLocation.rangeFrom(lastLocation);
				if (rngToLast > turn_circle_rad_degs) {
					route.addPoint(currentLocation);
					lastLocation = currentLocation;
				}
			} else {
				// first pass through, just add it
				route.addPoint(currentLocation);
				lastLocation = currentLocation;
			}

			// and turn us to the right
			lastHeading += turn90;
		}
		return route;
	}

	/**
	 * the start point for the search
	 */
	private WorldLocation _myOrigin;

	/**
	 * the initial heading for the manoeuvre
	 */
	private double _initialTrack;

	/**
	 * the track spacing
	 */
	private WorldDistance _trackSpacing;
	/**
	 * which way around we're going
	 */
	private boolean _flyClockwise;

	//////////////////////////////////////////////////
	// constructor
	//////////////////////////////////////////////////

	/**
	 * the max num of legs we're flying
	 */
	private Integer _maxLegs = null;

	//////////////////////////////////////////////////
	// decision options
	//////////////////////////////////////////////////

	/**
	 * whether we've finished yet or not.
	 */
	private boolean _finished = false;

	/**
	 * the route of points to pass through
	 */
	protected TransitWaypoint _myRoute;

	private EditorType _myEditor;

	public ExpandingSquareSearch(final boolean flyClockwise, final double initialTrack, final Integer maxLegs,
			final WorldLocation myOrigin, final WorldDistance worldDistance, final String name) {
		super(name);
		this._flyClockwise = flyClockwise;
		this._initialTrack = initialTrack;
		this._maxLegs = maxLegs;
		this._myOrigin = myOrigin;
		this._trackSpacing = worldDistance;
		_finished = false;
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
	public final DemandedStatus decide(final Status status, final ASSET.Models.Movement.MovementCharacteristics chars,
			final DemandedStatus demStatus, final DetectionList detections, final ScenarioActivityMonitor monitor,
			final long newTime) {
		DemandedStatus res = null;

		String activity = null;

		// have we finished yet?
		if (!_finished) {
			// no, have we defined our route yet?
			if (_myRoute == null) {
				// what's our current speed
				final double curSpeed = status.getSpeed().getValueIn(WorldSpeed.M_sec);

				// create the path to follow
				final WorldPath route = createSearchRoute(_maxLegs, chars, _flyClockwise, _myOrigin, _trackSpacing,
						_initialTrack, curSpeed);

				// and put it into a route
				_myRoute = new TransitWaypoint(route, null, false, new OnTopWaypoint());
			}

			// so, we now have our route. Has it finished yet?
			if (_myRoute.isFinished()) {
				// done
				res = null;

				// and reset our list of points
				_myRoute.getDestinations().getPoints().clear();
				_myRoute = null;

				// remember the fact that we've now finished
				_finished = true;

				activity = null;

			} else {
				// ok - still going, ask the transitter what it wants to do
				res = _myRoute.decide(status, chars, demStatus, detections, monitor, newTime);

				// just double-check if we have now finished.
				if (res == null) {
					activity = _myRoute.getActivity();
					_finished = true;
				} else
					activity = EXP_SQUARE_SEARCH + ":" + _myRoute.getCurrentDestinationIndex();
			}
		}

		super.setLastActivity(activity);

		return res;
	}

	public boolean getClockwise() {
		return _flyClockwise;
	}

	public final boolean getFinished() {
		return _finished;
	}

	/**
	 * get the editor for this item
	 *
	 * @return the BeanInfo data for this editable object
	 */
	@Override
	public EditorType getInfo() {
		if (_myEditor == null)
			_myEditor = new ExpandingSquareSearchInfo(this);

		return _myEditor;
	}

	public final double getInitialTrack() {
		return _initialTrack;
	}

	public final Integer getMaxLegs() {
		return _maxLegs;
	}

	public final WorldLocation getOrigin() {
		return _myOrigin;
	}

	public final WorldDistance getTrackSpacing() {
		return _trackSpacing;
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

	public final boolean isflyClockwise() {
		return _flyClockwise;
	}

	/**
	 * reset this decision model
	 */
	@Override
	public final void restart() {
	}

	////////////////////////////////////////////////////////////
	// model support
	////////////////////////////////////////////////////////////

	public void setClockwise(final boolean flyClockwise) {
		this._flyClockwise = flyClockwise;
	}

	//////////////////////////////////////////////////
	// property editing
	//////////////////////////////////////////////////

	public final void setflyClockwise(final boolean _flyClockwise) {
		this._flyClockwise = _flyClockwise;
	}

	public final void setInitialTrack(final double _initialTrack) {
		this._initialTrack = _initialTrack;
	}

	public final void setMaxLegs(final Integer _maxLegs) {
		this._maxLegs = _maxLegs;
	}

	public final void setOrigin(final WorldLocation _myOrigin) {
		this._myOrigin = _myOrigin;
	}

	public final void setTrackSpacing(final WorldDistance _trackSpacing) {
		this._trackSpacing = _trackSpacing;
	}

}
