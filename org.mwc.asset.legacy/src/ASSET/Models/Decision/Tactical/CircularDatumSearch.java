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

/**
 * PlanetMayo Ltd.  2003
 * User: Ian Mayo
 * Date: Spring 03
 * Time: ${TIME}
 */

import ASSET.Models.Decision.Composite;
import ASSET.Models.Decision.Sequence;
import ASSET.Models.Decision.TargetType;
import ASSET.Models.Decision.Waterfall;
import ASSET.Models.Decision.Conditions.ElapsedTime;
import ASSET.Models.Decision.Movement.Move;
import ASSET.Models.Decision.Movement.Trail;
import ASSET.Models.Decision.Movement.Transit;
import ASSET.Models.Decision.Movement.Wander;
import ASSET.Models.Detection.DetectionEvent;
import ASSET.Models.Detection.DetectionList;
import ASSET.Participants.DemandedStatus;
import ASSET.Participants.Status;
import ASSET.Scenario.ScenarioActivityMonitor;
import MWC.GenericData.Duration;
import MWC.GenericData.WorldDistance;
import MWC.GenericData.WorldLocation;
import MWC.GenericData.WorldPath;
import MWC.GenericData.WorldSpeed;
import MWC.GenericData.WorldVector;

/**
 * Behaviour representing a datum search of a particular detection. It is a
 * high-level behaviour which itself is a composite of other behaviours
 */
public class CircularDatumSearch extends Sequence {

	/**
	 *
	 */
	private static final long serialVersionUID = 1L;

	/**
	 * the number of buoys in the circle
	 */
	private final int _numBuoys;

	/**
	 * the type of target we're looking for
	 */
	protected TargetType _theTarget;

	/**
	 * the radius of the circle to drop
	 */
	private final WorldDistance _theRadius;

	/**
	 * the type of weapon to launch
	 */
	protected String _launchWeaponType;

	/**
	 * the filename of the weapon
	 */
	protected String _launchWeaponFileName;

	/**
	 * the type of buoy to launch
	 */
	protected String _launchBuoyType;

	/**
	 * the filename of the buoy
	 */
	protected String _launchBuoyFileName;

	//////////////////////////////////////////////////
	// member methods
	//////////////////////////////////////////////////

	//////////////////////////////////////////////////
	// constructor
	//////////////////////////////////////////////////
	public CircularDatumSearch(final TargetType theTarget, final WorldDistance theRadius, final int numBuoys,
			final String theLaunchWeaponType, final String theLaunchWeaponFileName, final String theLaunchBuoyType,
			final String theLaunchBuoFileName) {
		_theRadius = theRadius;
		_theTarget = theTarget;
		_numBuoys = numBuoys;

		// and store the create weapon/buoy information
		_launchWeaponType = theLaunchWeaponType;
		_launchWeaponFileName = theLaunchWeaponFileName;
		_launchBuoyType = theLaunchBuoyType;
		_launchBuoyFileName = theLaunchBuoFileName;
	}

	/**
	 * setup the list of behaviours for this datum search
	 *
	 * @param dest the datum of the target
	 */
	private void createBehaviours(final WorldLocation dest) {
		// setup the transit
		final Transit transit = new Transit();
		final WorldPath path = new WorldPath();
		path.addPoint(dest);
		transit.setDestinations(path);
		transit.setName("Travel to datum");
		transit.setLoop(false);
		transit.setReverse(false);
		transit.setSpeed(new WorldSpeed(40, WorldSpeed.M_sec));
		transit.setThreshold(new WorldDistance(1200, WorldDistance.YARDS));

		// lay the buoy field
		final Sequence createBuoys = createBuoyField(_launchBuoyFileName, _launchBuoyType);

		// create the launch behaviour
		final LaunchWeapon lw = new LaunchWeapon();
		lw.setLaunchFilename(_launchWeaponFileName);
		lw.setLaunchType(_launchWeaponType);
		lw.setTargetType(_theTarget);
		lw.setCoolOffTime(new Duration(30, Duration.MINUTES));
		lw.setLaunchRange(new WorldDistance(1, WorldDistance.NM));
		lw.setName("launch weapon");

		// and the trail behaviour
		final Trail trailIt = new Trail(new WorldDistance(1, WorldDistance.NM));
		trailIt.setTargetType(_theTarget);
		trailIt.setStayOnBearingTime(new Duration(5, Duration.MINUTES));
		trailIt.setName("trail target");
		trailIt.setAllowableError(new WorldDistance(0, WorldDistance.NM));

		// and the wander behaviour
		final WorldDistance wanderRadius = new WorldDistance(_theRadius.getValueIn(WorldDistance.METRES) * 2,
				WorldDistance.METRES);
		final Wander wander = new Wander(dest, wanderRadius);
		wander.setSpeed(new WorldSpeed(40, WorldSpeed.M_sec));

		// how long do we wander for?
		final ElapsedTime wanderPeriod = new ElapsedTime(new Duration(30, Duration.MINUTES));
		final Composite timedWander = new Composite(wanderPeriod, wander);
		timedWander.setName("Loiter on Datum");

		// now the prosecute behaviour
		final Waterfall prosecuteTarget = new Waterfall();
		prosecuteTarget.setName("Prosecute");

		prosecuteTarget.insertAtFoot(lw);
		prosecuteTarget.insertAtFoot(trailIt);
		prosecuteTarget.insertAtFoot(timedWander);

		// collate them all
		this.insertAtHead(transit);
		this.insertAtFoot(createBuoys);
		this.insertAtFoot(prosecuteTarget);
	}

	/**
	 * lay the buoyfield itself
	 */
	protected Sequence createBuoyField(final String buoyName, final String buoyType) {
		final Sequence res = new Sequence();
		res.setName("Lay buoy field");

		// move to the first buoy
		Move move = new Move();
		move.setName("North to first point");
		move.setDistance(_theRadius);
		move.setCourse(new Double(0));
		move.setSpeed(new WorldSpeed(30, WorldSpeed.M_sec));
		res.insertAtFoot(move);

		// calculate the spread of buoys
		final double radMetres = _theRadius.getValueIn(WorldDistance.METRES);
		double internalAngle = 2 * Math.PI / _numBuoys;

		// and now half of the outside length
		final double len = Math.sin(internalAngle / 2) * radMetres;

		// double it to get the full length of the outer edge of the pit
		final double legSize = len * 2;
		final WorldDistance theLeg = new WorldDistance(legSize, WorldDistance.METRES);

		// convert the internal angle to degs
		internalAngle = MWC.Algorithms.Conversions.Rads2Degs(internalAngle);

		// find out how far around the circle we move at each step
		final double directionDelta = internalAngle;

		// and produce the starting vector (half-way through the first pie)
		double thisDirection = internalAngle / 2;

		// drop the first buoy
		LaunchSensor ls = new LaunchSensor();
		ls.setStayAlive(false);
		ls.setName("Launch buoy:" + 1);
		res.insertAtFoot(ls);

		// now step through the buoys
		for (int thisSlice = 0; thisSlice < _numBuoys - 1; thisSlice++) {
			// the course to the next buoy location
			final double thisCourse = thisDirection + 90;

			// create this transit
			move = new Move();
			move.setName("Move to drop buoy:" + (thisSlice + 2));
			move.setDistance(theLeg);
			move.setCourse(new Double(thisCourse));
			move.setSpeed(new WorldSpeed(30, WorldSpeed.M_sec));
			res.insertAtFoot(move);

			// drop the buoy here
			ls = new LaunchSensor();
			ls.setStayAlive(false);
			ls.setName("Launch buoy:" + (thisSlice + 1));
			res.insertAtFoot(ls);

			// what's the course for the next leg?
			thisDirection += directionDelta;
		}

		return res;
	}

	////////////////////////////////////////////////////////////
	// model support
	////////////////////////////////////////////////////////////

	/**
	 * performed the waterfalled decision, if a model does not return a demanded
	 * status, we move on to the next one
	 */
	@Override
	public DemandedStatus decide(final Status status, final ASSET.Models.Movement.MovementCharacteristics chars,
			final DemandedStatus demStatus, final DetectionList detections, final ScenarioActivityMonitor monitor,
			final long time) {

		DemandedStatus res;

		// are we already in a prosecution?
		if (super.getIsAlive()) {
			// let it continue
		} else {
			// ok, see if we have detected our new target
			if (detections != null) {
				// does it contain our target?
				final DetectionList theDets = detections.getDetectionsOf(_theTarget);

				if (theDets != null) {
					final DetectionEvent myDetection = theDets.getMostRecentDetection();

					// hey, valid detection, build up the behaviour!!!
					final double theRng = myDetection.getRange().getValueIn(WorldDistance.DEGS);
					final double theBrg = MWC.Algorithms.Conversions.Degs2Rads(myDetection.getBearing().doubleValue());
					final WorldLocation dest = status.getLocation().add(new WorldVector(theBrg, theRng, 0));

					// wake up our parent
					super.setIsAlive(true);

					// create the behaviours, and stick them into our parent
					createBehaviours(dest);
				}
			}
		}

		// and let the parent continue
		res = super.decide(status, chars, demStatus, detections, monitor, time);

		return res;
	}

	/**
	 * get the version details for this model.
	 */
	@Override
	public String getVersion() {
		return "$Date$";
	}
}
