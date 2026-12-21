
package ASSET.Models.Mediums;

import MWC.GUI.Editable;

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

public class SSKBroadband extends BroadbandRadNoise {

	/**
	 * ************************************************* the editor info
	 * *************************************************
	 */

	static public class SSKBroadbandInfo extends MWC.GUI.Editable.EditorType {

		/**
		 * constructor for editable details of a set of Layers
		 *
		 * @param data the Layers themselves
		 */
		public SSKBroadbandInfo(final SSKBroadband data) {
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
						prop("BaseNoiseLevel", "the base level of broadband radiated noise (dB)"),
						prop("SnortNoiseLevel", "the broadband noise level during snort(dB)"), };
				return res;
			} catch (final java.beans.IntrospectionException e) {
				return super.getPropertyDescriptors();
			}
		}
	}

	//////////////////////////////////////////////////////////////////////
	// constructor
	//////////////////////////////////////////////////////////////////////

	/**
	 *
	 */
	private static final long serialVersionUID = 1L;

	//////////////////////////////////////////////////////////////////////
	// member variables
	//////////////////////////////////////////////////////////////////////
	private double _snortNoiseLevel;

	public SSKBroadband(final double baseNoiseLevel, final double snortNoiseLevel) {
		super(baseNoiseLevel);
		_snortNoiseLevel = snortNoiseLevel;
	}

	@Override
	public double getBaseNoiseLevelFor(final ASSET.Participants.Status status) {
		double res = 0;

		// has status been omitted?
		if (status == null) {
			// yes, this is the XML exporter interrogating us
			return super.getBaseNoiseLevelFor(null);
		}

		// are we snorting
		if (status.getLocation().getDepth() == ASSET.Models.Vessels.SSK.CHARGE_HEIGHT) {
			res = _snortNoiseLevel;
		} else
			res = super.getBaseNoiseLevelFor(status);

		return res;
	}

	/**
	 * get the editor for this item
	 *
	 * @return the BeanInfo data for this editable object
	 */
	@Override
	public Editable.EditorType getInfo() {
		if (_myEditor == null)
			_myEditor = new SSKBroadbandInfo(this);

		return _myEditor;
	}

	public double getSnortNoiseLevel() {
		return _snortNoiseLevel;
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

	public void setSnortNoiseLevel(final double val) {
		_snortNoiseLevel = val;
	}

}