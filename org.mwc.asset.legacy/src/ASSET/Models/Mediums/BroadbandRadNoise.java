
package ASSET.Models.Mediums;

import MWC.GUI.Editable;
import MWC.GenericData.WorldSpeed;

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

public class BroadbandRadNoise implements ASSET.Models.Vessels.Radiated.RadiatedCharacteristics.Medium,
		java.io.Serializable, MWC.GUI.Editable {

	//////////////////////////////////////////////////
	// editable info
	//////////////////////////////////////////////////
	static public class BroadbandInfo extends MWC.GUI.Editable.EditorType {

		/**
		 * constructor for editable details of a set of Layers
		 *
		 * @param data the Layers themselves
		 */
		public BroadbandInfo(final BroadbandRadNoise data) {
			super(data, data.getName(), "BroadbandSensor");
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
						prop("BaseNoiseLevel", "the base level of broadband radiated noise (dB)"), };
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

	//////////////////////////////////////////////////////////////////////
	// constructor
	//////////////////////////////////////////////////////////////////////

	//////////////////////////////////////////////////////////////////////
	// member variables
	//////////////////////////////////////////////////////////////////////
	private double _baseNoiseLevel;

	//////////////////////////////////////////////////////////////////////
	// member methods
	//////////////////////////////////////////////////////////////////////

	/**
	 * my editor
	 */
	MWC.GUI.Editable.EditorType _myEditor;

	public BroadbandRadNoise(final double baseNoiseLevel) {
		_baseNoiseLevel = baseNoiseLevel;
	}

	public double getBaseNoiseLevel() {
		return _baseNoiseLevel;
	}

	double getBaseNoiseLevelFor(final ASSET.Participants.Status status) {
		return _baseNoiseLevel;
	}

	/****************************************************
	 * editor support
	 ***************************************************/
	/**
	 * get the editor for this item
	 *
	 * @return the BeanInfo data for this editable object
	 */
	@Override
	public Editable.EditorType getInfo() {
		if (_myEditor == null)
			_myEditor = new BroadbandInfo(this);

		return _myEditor;
	}

	////////////////////////////////////////////////////////////
	// model support
	////////////////////////////////////////////////////////////

	/**
	 * the name of this object
	 *
	 * @return the name of this editable object
	 */
	@Override
	public String getName() {
		return "BroadbandSensor";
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

	@Override
	public double radiatedEnergyFor(final ASSET.Participants.Status status, final double absBearingDegs) {
		final double Speed = status.getSpeed().getValueIn(WorldSpeed.M_sec);
		final double res = 0.0000252 * Math.pow(Speed, 5) - 0.001456 * Math.pow(Speed, 4) + 0.02165 * Math.pow(Speed, 3)
				+ 0.04 * Math.pow(Speed, 2) - 0.66 * Speed + getBaseNoiseLevelFor(status);
		return res;
	}

	@Override
	public double reflectedEnergyFor(final ASSET.Participants.Status status, final double absBearingDegs) {
		final double res = 0;
		return res;
	}

	public void setBaseNoiseLevel(final double val) {
		_baseNoiseLevel = val;
	}

	@Override
	public String toString() {
		return getName();
	}

}