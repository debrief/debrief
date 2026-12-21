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

import java.beans.PropertyEditorSupport;

public class IntegerEditor extends PropertyEditorSupport {
	/////////////////////////////////////////////////////////////
	// member variables
	////////////////////////////////////////////////////////////

	/////////////////////////////////////////////////////////////
	// constructor
	////////////////////////////////////////////////////////////
	public IntegerEditor() {
		super();
	}

	@Override
	public String getAsText() {
		String res = null;
		final Integer val = (Integer) super.getValue();
		if (val != null)
			res = "" + val.intValue();

		return res;
	}

	@Override
	public Object getValue() {
		return super.getValue();
	}

	/////////////////////////////////////////////////////////////
	// member functions
	////////////////////////////////////////////////////////////
	@Override
	public void setValue(final Object p1) {
		// check we are receiving a string
		if (p1 instanceof String) {
			// check we can produce an integer
			try {
				final Integer val = new Integer((String) p1);
				super.setValue(val);
			} catch (final java.lang.NumberFormatException e) {
				// don't really worry, let's not update
			}
		} else {
			if (p1 instanceof Integer) {
				super.setValue(p1);
			}
		}
	}
}
