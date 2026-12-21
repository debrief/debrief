
package ASSET.Models.Sensor.Initial;

import ASSET.NetworkParticipant;
import ASSET.Models.Environment.EnvironmentType;
import ASSET.Models.Mediums.Optic;
import MWC.GUI.Editable;
import MWC.GenericData.WorldDistance;
import MWC.GenericData.WorldLocation;
import MWC.GenericData.WorldVector;

/*******************************************************************************
 * Debrief - the Open Source Maritime Analysis Application http://debrief.info
 *
 * (C) 2000-2020, Deep Blue C Technology Ltd
 *
 * This library is free software; you can redistribute it and/or modify it under
 * the terms of the Eclipse Public License v1.0
 * (http://www.eclipse.org/legal/epl-v10.html)
 *
 * This library is distributed in the hope that it will be useful, but WITHOUT
 * ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS
 * FOR A PARTICULAR PURPOSE.
 *******************************************************************************/

public class OpticSensor extends ASSET.Models.Sensor.Initial.InitialSensor {

	////////////////////////////////////////////////////
	// member variables
	////////////////////////////////////////////////////

	////////////////////////////////////////////////////
	// the editor object
	////////////////////////////////////////////////////
	static public class OpticInfo extends BaseSensorInfo {
		/**
		 * constructor for editable details of a set of Layers
		 *
		 * @param data the Layers themselves
		 */
		public OpticInfo(final OpticSensor data) {
			super(data);
		}

		/**
		 * editable GUI properties for our participant
		 *
		 * @return property descriptions
		 */
		@Override
		public java.beans.PropertyDescriptor[] getPropertyDescriptors() {
			try {
				final java.beans.PropertyDescriptor[] res = { prop("Name", "the name of this optic sensor"),
						prop("Working", "whether this sensor is in use"),
						prop("MinHeight", "the minimum Height at which this sensor is active"), };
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
	 * the loss we return when there's no line of sight
	 */
	static final double _LOSS_NOT_IN_LINE_OF_SIGHT = 6000d;

	/**
	 * the loss we return when there's line of sight
	 */
	static final double _LOSS_IN_LINE_OF_SIGHT = 5000d;

	/**
	 * the offset we apply to the loss to allow close, small things to be seen
	 */
	private static final double _CLOSE_OFFSET = 700d;

	///////////////////////////////////
	// member variables
	//////////////////////////////////

	/**
	 * the minimum Height at which optic sensors may be used (which may be
	 * overridden by specific vessels)
	 */
	private WorldDistance _minHeight = new WorldDistance(-20d, WorldDistance.METRES);

	/**
	 * the minimum Height at which target may be detected by an optic sensor (on the
	 * surface or at PD)
	 */
	final private WorldDistance _minDetectableHeight = new WorldDistance(-20d, WorldDistance.METRES);

	public OpticSensor(final int id) {
		super(id, "Optic");
	}

	// allow an 'overview' test, just to check if it is worth all of the above
	// processing
	@Override
	protected boolean canDetectThisType(final NetworkParticipant ownship, final ASSET.ParticipantType other,
			final EnvironmentType env) {
		boolean res = false;

		// are we on surface?
		final double ourHeight = -ownship.getStatus().getLocation().getDepth();

		// is he on the surface
		final double hisHeight = -other.getStatus().getLocation().getDepth();

		if ((ourHeight < _minHeight.getValueIn(WorldDistance.METRES))
				|| (hisHeight < _minDetectableHeight.getValueIn(WorldDistance.METRES))) {
			// no, we're too deep
			res = false;
		} else {
			// see if the target radiates this
			res = other.radiatesThisNoise(getMedium());
		}

		return res;
	}

	/**
	 * Whether this sensor cannot be used to positively identify a target
	 */
	@Override
	public boolean canIdentifyTarget() {
		return true;
	}

	@Override
	protected double getBkgndNoise(final ASSET.Models.Environment.EnvironmentType environment,
			final MWC.GenericData.WorldLocation host, final double absBearingDegs) {
		return 0;
	}

	@Override
	protected double getDI(final double courseDegs, final double absBearingDegs) {
		final double res = 300;

		return res;
	}

	/**
	 * the estimated range for a detection of this type (where applicable)
	 */
	@Override
	public WorldDistance getEstimatedRange() {
		return new WorldDistance(5, WorldDistance.NM);
	}

	/**
	 * get the editor for this item
	 *
	 * @return the BeanInfo data for this editable object
	 */
	@Override
	public MWC.GUI.Editable.EditorType getInfo() {
		if (_myEditor == null)
			_myEditor = new OpticInfo(this);

		return _myEditor;
	}

	/**
	 * over-ride the default get location method, since we return the actual
	 * altitude of the object, plus half of it's height value
	 *
	 * @param participant the object we're looking at
	 * @return it's height
	 */
	@Override
	protected WorldLocation getLocationFor(final ASSET.ParticipantType participant) {

		final ASSET.Models.Vessels.Radiated.RadiatedCharacteristics rads = participant.getRadiatedChars();
		final Optic opticNoise = (Optic) rads.getMedium(new Integer(EnvironmentType.VISUAL));

		double height;

		// introduce special handling for where a participant doesn't actually radiate
		// optic noise itself - so just return the height of the object
		if (opticNoise == null) {
			// no - this one doesn't rad optic - guess it's an SSN
			height = -participant.getStatus().getLocation().getDepth();
		} else {
			height = opticNoise.getHeight().getValueIn(WorldDistance.METRES);
		}

		// get it's actual location
		final WorldLocation theLoc = participant.getStatus().getLocation();
		final WorldLocation newLoc = theLoc.add(new WorldVector(0, 0, -height / 2));

		// done
		return newLoc;
	}

	@Override
	protected double getLoss(final ASSET.Models.Environment.EnvironmentType environment,
			final MWC.GenericData.WorldLocation target, final MWC.GenericData.WorldLocation host) {

		/*
		 * todo create optic medium, and get the loss from there
		 */

		double rng = target.subtract(host).getRange();
		rng = MWC.Algorithms.Conversions.Degs2m(rng);
		double res = 0;

		// get the depth of the sensor/participant, converting them to altitude
		double hostHt = host.getDepth() * -1d;
		double tgtHt = target.getDepth() * -1d;

		// trim either to 2m, if they are -ve (referring to periscope)
		hostHt = Math.max(2, hostHt);
		tgtHt = Math.max(2, tgtHt);

		// to meet requirements of equation
		// perform equation:
		// Range(nm) = 2.22790993470682 * (sqrt(hostHt) + sqrt(tgtHt)

		// calc range at these heights
		final double maxRangeMetres = Math.sqrt(2 * (hostHt + tgtHt) * 6371229);

		if (rng < maxRangeMetres) {
			// so, what's our proportion of the range?
			final double propRange = rng / maxRangeMetres;

			// calc our proportion of the max loss
			double ourLoss = propRange * _LOSS_IN_LINE_OF_SIGHT;

			// subtract the offset to allow close, small things to be seen
			ourLoss -= _CLOSE_OFFSET;

			// hey, just check we're not returning a -ve loss
			ourLoss = Math.max(ourLoss, 0);

			// ok, done
			res = ourLoss;
		} else {
			res = _LOSS_NOT_IN_LINE_OF_SIGHT;
		}

		return res;
	}

	@Override
	public int getMedium() {
		return EnvironmentType.VISUAL;
	}

	public WorldDistance getMinHeight() {
		return _minHeight;
	}

	@Override
	protected double getOSNoise(final ASSET.ParticipantType target, final double absBearingDegs) {
		// we don't consider ownship noise in optic detections, so always return zero
		// (it doesn't matter how large we are when we're looking for something else)
		return 0;
	}

	@Override
	protected double getRD(final NetworkParticipant host, final NetworkParticipant target) {
		return 2;
	}

	@Override
	protected double getTgtNoise(final ASSET.ParticipantType target, final double absBearingDegs) {
		return target.getRadiatedNoiseFor(getMedium(), absBearingDegs);
	}

	////////////////////////////////////////////////////////////
	// model support
	////////////////////////////////////////////////////////////

	/**
	 * get the version details for this model.
	 */
	@Override
	public String getVersion() {
		return "$Date$";
	}

	////////////////////////////////////////////////////
	// editor support
	////////////////////////////////////////////////////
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
	 * does this sensor return the course of the target?
	 */
	@Override
	public boolean hasTgtCourse() {
		return true;
	}

	/**
	 * does this sensor return the speed of the target?
	 */
	@Override
	public boolean hasTgtSpeed() {
		return true;
	}

	public void setMinHeight(final WorldDistance val) {
		_minHeight = val;
	}
}