
package ASSET.Models.Mediums;

import MWC.GUI.Editable;
import MWC.GenericData.WorldDistance;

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

public class Optic implements ASSET.Models.Vessels.Radiated.RadiatedCharacteristics.Medium, java.io.Serializable,
		MWC.GUI.Editable {
	//////////////////////////////////////////////////////////////////////
	// member variables
	//////////////////////////////////////////////////////////////////////

	/**
	 * ************************************************* editor info
	 * *************************************************
	 */

	static public class OpticInfo extends MWC.GUI.Editable.EditorType {

		/**
		 * constructor for editable details of a set of Layers
		 *
		 * @param data the Layers themselves
		 */
		public OpticInfo(final Optic data) {
			super(data, data.getName(), "Optic");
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
						prop("XSectArea", "the cross-sectional area of this participant (m2)"),
						prop("Height", "the height of this participant (m)"), };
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
	 * an invalid height object, for when we don't know
	 */
	public final static double INVALID_HEIGHT = -1;

	/**
	 * the default height to use
	 */
	private final static double DEFAULT_HEIGHT = 20;

	/**
	 * the cross-sectional area of the target (m squared)
	 */
	private double _xSectArea;

	//////////////////////////////////////////////////////////////////////
	// constructor
	//////////////////////////////////////////////////////////////////////

	/**
	 * the height of the target (not altitude, but how high is it?) (m)
	 */
	private WorldDistance _height;

	//////////////////////////////////////////////////////////////////////
	// member methods
	//////////////////////////////////////////////////////////////////////

	/**
	 * my editor
	 */
	private MWC.GUI.Editable.EditorType _myEditor;

	public Optic(final double baseNoiseLevel, final WorldDistance height) {
		_xSectArea = baseNoiseLevel;

		// handle a missing default height
		if (height.getValueIn(WorldDistance.METRES) != INVALID_HEIGHT) {
			_height = height;
		} else
			_height = new WorldDistance(DEFAULT_HEIGHT, WorldDistance.METRES);
	}

	public WorldDistance getHeight() {
		return _height;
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
			_myEditor = new OpticInfo(this);

		return _myEditor;
	}

	/**
	 * the name of this object
	 *
	 * @return the name of this editable object
	 */
	@Override
	public String getName() {
		return "Optic";
	}

	/**
	 * get the version details for this model.
	 */
	@Override
	public String getVersion() {
		return "$Date$";
	}

	public double getXSectArea() {
		return _xSectArea;
	}

	////////////////////////////////////////////////////////////
	// model support
	////////////////////////////////////////////////////////////

	private double getXSectAreaFor(final ASSET.Participants.Status status) {
		return _xSectArea;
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
		double res = 0;
		// are we too deep?
		if (status.getLocation().getDepth() > 20) {
			// todo: replace hard-coded 20m value above

			// yes, we not radiating this
			res = 0;
		} else {
			// we are shallow enough to be seen return our energy
			res = getXSectAreaFor(status);
		}

		return res;
	}

	@Override
	public double reflectedEnergyFor(final ASSET.Participants.Status status, final double absBearingDegs) {
		final double res = 0;
		return res;
	}

	public void setHeight(final WorldDistance height) {
		_height = height;
	}

	public void setXSectArea(final double val) {
		_xSectArea = val;
	}

	@Override
	public String toString() {
		return getName();
	}

}