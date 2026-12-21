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

import java.beans.IntrospectionException;
import java.beans.PropertyDescriptor;

import MWC.GUI.CanvasType;
import MWC.GUI.Defaults;
import MWC.GUI.Editable;
import MWC.GUI.Shapes.Symbols.PlainSymbol;
import MWC.GenericData.WorldLocation;

public class ReferenceSym extends PlainSymbol {

	////////////////////////////////
	// member objects
	////////////////////////////////

	//////////////////////////////////////////////////////
	// bean info for this class
	/////////////////////////////////////////////////////
	public class referenceInfo extends Editable.EditorType {

		public referenceInfo(final ReferenceSym data, final String theName) {
			super(data, theName, "");
		}

		@Override
		public PropertyDescriptor[] getPropertyDescriptors() {
			try {
				final PropertyDescriptor[] res = {
						displayProp("ReferenceLeftLabel", "Reference left label",
								"the left-hand label for reference position"),
						displayProp("ReferenceRightLabel", "Reference right label",
								"the right-hand label for reference position"), };

				return res;

			} catch (final IntrospectionException e) {
				return super.getPropertyDescriptors();
			}
		}

	}

	/**
	 *
	 */
	private static final long serialVersionUID = 1L;

	private static java.awt.Font _myFont = Defaults.getFont();
	private String _leftLabel = "A";

	private String _rightLabel = "A";

	/**
	 * our editor
	 */
	transient private Editable.EditorType _myEditor = null;

	@Override
	public PlainSymbol create() {
		return new ReferenceSym();
	}

	@Override
	public java.awt.Dimension getBounds() {
		// sort out the size of the symbol at the current scale factor
		final java.awt.Dimension res = new java.awt.Dimension((int) (6 * getScaleVal()), (int) (6 * getScaleVal()));
		return res;
	}

	@Override
	public Editable.EditorType getInfo() {
		if (_myEditor == null)
			_myEditor = new referenceInfo(this, this.getName());

		return _myEditor;
	}

	public String getReferenceLeftLabel() {
		return _leftLabel;
	}

	public String getReferenceRightLabel() {
		return _rightLabel;
	}

	@Override
	public String getType() {
		return "Reference Position";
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

		final int wid = (int) (6 * getScaleVal());
		final int wid_2 = (int) (wid / 2d);
		final int wid_4 = (int) (wid / 4d);
		final int wid_8 = (int) (wid / 8d);

		// start with the centre object
		dest.drawLine(centre.x - wid_2, centre.y, centre.x + wid_2, centre.y);
		dest.drawLine(centre.x, centre.y - wid_4, centre.x, centre.y + wid_4);

		if (showSimplifiedSymbol()) {
			// ignore the letter
		} else {
			// now the letters
			final int charWid = dest.getStringWidth(_myFont, _leftLabel);
			dest.drawText(_myFont, _leftLabel, centre.x - wid_8 - charWid, centre.y - wid_8);
			dest.drawText(_myFont, _rightLabel, centre.x + wid_8, centre.y - wid_8);
		}

	}

	public void setReferenceLeftLabel(final String val) {
		_leftLabel = val;
	}

	public void setReferenceRightLabel(final String val) {
		_rightLabel = val;
	}
}
