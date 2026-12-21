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

package MWC.GUI.Properties;

// Copyright MWC 1999, Debrief 3 Project

import java.beans.PropertyEditorSupport;

public abstract class SteppingBoundedIntegerEditor extends PropertyEditorSupport {
	/////////////////////////////////////////////////////////////
	// member variables
	////////////////////////////////////////////////////////////
	/**
	 * the value we are editing
	 */
	protected SteppingBoundedInteger _myVal;

	/////////////////////////////////////////////////////////////
	// constructor
	////////////////////////////////////////////////////////////

	/////////////////////////////////////////////////////////////
	// member functions
	////////////////////////////////////////////////////////////

	/**
	 * build the editor
	 */
	@Override
	abstract public java.awt.Component getCustomEditor();

	/**
	 * extract the values currently stored in the text boxes
	 */
	@Override
	public Object getValue() {
		SteppingBoundedInteger res = null;
		res = _myVal;
		return res;
	}

	/**
	 * indicate that we can't just be painted, we've got to be edited
	 */
	@Override
	public boolean isPaintable() {
		return false;
	}

	/**
	 * put the data into the text fields, if they have been created yet
	 */
	abstract public void resetData();

	/**
	 * store the new value
	 */

	@Override
	public void setValue(final Object p1) {
		Object obj = p1;
		// try to catch if we are receiving a null (uninitialised) value
		if (obj == null)
			obj = new SteppingBoundedInteger(1, 1, 10, 1);

		if (obj instanceof SteppingBoundedInteger) {
			final SteppingBoundedInteger val = (SteppingBoundedInteger) obj;
			// take duplicate of bounded integer value - so that we are not editing
			// the original one
			_myVal = new SteppingBoundedInteger(val.getCurrent(), val.getMin(), val.getMax(), val.getStep());

			// also trigger a reset data - to update the GUI
			resetData();

		} else
			return;
	}

	/**
	 * return flag to say that we'd rather use our own (custom) editor
	 */
	@Override
	public boolean supportsCustomEditor() {
		return true;
	}

}
