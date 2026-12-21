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

package MWC.GUI.Shapes.Symbols.Geog;

import java.beans.PropertyDescriptor;

import MWC.GUI.CanvasType;
import MWC.GUI.Editable;
import MWC.GUI.Shapes.Symbols.PlainSymbol;
import MWC.GenericData.WorldLocation;

public class WreckSym extends PlainSymbol {

	////////////////////////////////
	// member objects
	////////////////////////////////

	//////////////////////////////////////////////////////
	// bean info for this class
	/////////////////////////////////////////////////////
	public class WreckInfo extends Editable.EditorType {

		public WreckInfo(final WreckSym data, final String theName) {
			super(data, theName, "");
		}

		@Override
		public PropertyDescriptor[] getPropertyDescriptors() {
			final PropertyDescriptor[] res = {};
			return res;
		}

	}

	////////////////////////////////
	// member functions
	////////////////////////////////

	/**
	 *
	 */
	private static final long serialVersionUID = 1L;

	/**
	 * our editor
	 */
	transient private Editable.EditorType _myEditor = null;

	@Override
	public PlainSymbol create() {
		return new WreckSym();
	}

	@Override
	public java.awt.Dimension getBounds() {
		// sort out the size of the symbol at the current scale factor
		final java.awt.Dimension res = new java.awt.Dimension((int) (15 * getScaleVal() / 11 * 10),
				(int) (15 * getScaleVal() / 11 * 5));
		return res;
	}

	@Override
	public Editable.EditorType getInfo() {
		if (_myEditor == null)
			_myEditor = new WreckInfo(this, this.getName());

		return _myEditor;
	}

	@Override
	public String getType() {
		return "Wreck";
	}

	////////////////////////////////////////////
	// editable support
	////////////////////////////////////////////
	@Override
	public boolean hasEditor() {
		return true;
	}

	@Override
	public void paint(final CanvasType dest, final WorldLocation centre) {
		paint(dest, centre, 0.0);
	}

	@Override
	public void paint(final CanvasType dest, final WorldLocation theLocation, final double direction) {

		// set the colour
		dest.setColor(getColor());

		// create our centre point
		final java.awt.Point centre = dest.toScreen(theLocation);

		// handle unable to gen screen coords (if off visible area)
		if (centre == null)
			return;

		// calculate the dimensions
		final double unit = (15d * getScaleVal()) / 11d;
		final int unit_11_over_2 = (int) (unit * 10d / 2);
		final int unit_4_5_over_2 = (int) (unit * 5d / 2);
		final int unit_3_over_2 = (int) (unit * 3d / 2);
		final int unit_2_75 = (int) (unit * 2.75d);

		// start with the centre object
		dest.drawLine(centre.x - unit_11_over_2, centre.y, centre.x + unit_11_over_2, centre.y);
		dest.drawLine(centre.x, centre.y - unit_4_5_over_2, centre.x, centre.y + unit_4_5_over_2);
		dest.drawLine(centre.x - unit_2_75, centre.y - unit_3_over_2, centre.x - unit_2_75, centre.y + unit_3_over_2);
		dest.drawLine(centre.x + unit_2_75, centre.y - unit_3_over_2, centre.x + unit_2_75, centre.y + unit_3_over_2);
	}
}
