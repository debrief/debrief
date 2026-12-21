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

import java.awt.Point;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.beans.PropertyEditorSupport;

import MWC.GUI.PlainChart;
import MWC.GenericData.WorldLocation;

abstract public class WorldLocationPropertyEditor extends PropertyEditorSupport
		implements ActionListener, PlainChart.ChartDoubleClickListener {
	/////////////////////////////////////////////////////////////
	// member variables
	////////////////////////////////////////////////////////////
	/**
	 * the value we are editing
	 */
	protected WorldLocation _myVal;

	/**
	 * the chart object which we are letting the user select from
	 */
	protected PlainChart _theChart;

	/////////////////////////////////////////////////////////////
	// constructor
	////////////////////////////////////////////////////////////

	/////////////////////////////////////////////////////////////
	// member functions
	////////////////////////////////////////////////////////////

	@Override
	abstract public void actionPerformed(ActionEvent p1);

	@Override
	abstract public void cursorDblClicked(PlainChart theChart, WorldLocation theLocation, Point thePoint);

	@Override
	abstract public java.awt.Component getCustomEditor();

	@Override
	public Object getValue() {
		return _myVal;
	}

	/**
	 * indicate that we can't just be painted, we've got to be edited
	 */
	@Override
	public boolean isPaintable() {
		return false;
	}

	abstract protected void resetData();

	@Override
	public void setValue(final Object p1) {
		if (p1 instanceof WorldLocation) {
			_myVal = (WorldLocation) p1;
			resetData();
		} else
			return;
	}

	@Override
	public boolean supportsCustomEditor() {
		return true;
	}
}
