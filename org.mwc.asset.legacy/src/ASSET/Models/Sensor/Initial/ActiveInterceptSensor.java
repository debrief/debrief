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

package ASSET.Models.Sensor.Initial;

import ASSET.ParticipantType;
import ASSET.Models.Environment.EnvironmentType;
import MWC.GUI.Editable;

public class ActiveInterceptSensor extends BroadbandSensor {

	////////////////////////////////////////////////////
	// the editor object
	////////////////////////////////////////////////////
	static public class InterceptInfo extends BaseSensorInfo {
		/**
		 * @param data the Layers themselves
		 */
		public InterceptInfo(final ActiveInterceptSensor data) {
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
				final java.beans.PropertyDescriptor[] res = { prop("Name", "the name of this broadband sensor"),
						prop("Working", "whether this sensor is in use"), };
				return res;
			} catch (final java.beans.IntrospectionException e) {
				return super.getPropertyDescriptors();
			}
		}
	}

	////////////////////////////////////////////////////
	// member methods
	////////////////////////////////////////////////////

	/**
	 *
	 */
	private static final long serialVersionUID = 1L;

	public ActiveInterceptSensor(final int id) {
		super(id, "BB Intercept");
		super.setDetectionAperture(180);
	}

	/**
	 * get the editor for this item
	 *
	 * @return the BeanInfo data for this editable object
	 */
	@Override
	public MWC.GUI.Editable.EditorType getInfo() {
		if (_myEditor == null)
			_myEditor = new InterceptInfo(this);

		return _myEditor;
	}

	////////////////////////////////////////////////////////////
	// model support
	////////////////////////////////////////////////////////////

	@Override
	public int getMedium() {
		return EnvironmentType.BROADBAND_ACTIVE;
	}

	/**
	 *
	 * @param ownship
	 * @param absBearingDegs
	 * @return
	 */
	@Override
	protected double getOSNoise(final ParticipantType ownship, final double absBearingDegs) {
		return 0;
	}

	/**
	 * get the version details for this model.
	 */
	@Override
	public String getVersion() {
		return "$Date$";
	}

}
