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

package MWC.GUI.Properties.Swing;

// Copyright MWC 1999, Debrief 3 Project

import java.awt.event.ActionEvent;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;

import MWC.GUI.PlainChart;
import MWC.GUI.SupportedApps;
import MWC.GUI.Properties.WorldLocationPropertyEditor;
import MWC.GenericData.WorldLocation;

public class SwingWorldLocationPropertyEditor extends WorldLocationPropertyEditor {
	/////////////////////////////////////////////////////////////
	// member variables
	////////////////////////////////////////////////////////////
	JLabel _theLabel;
	JPanel _theHolder;
	JButton _selectBtn;
	JButton _editBtn;

	/////////////////////////////////////////////////////////////
	// constructor
	////////////////////////////////////////////////////////////

	/////////////////////////////////////////////////////////////
	// member functions
	////////////////////////////////////////////////////////////

	@Override
	public void actionPerformed(final ActionEvent p1) {
		if (p1.getSource() == _selectBtn) {
			_selectBtn.setText("Dbl-click chart");
			_theChart.addCursorDblClickedListener(this);
		} else if (p1.getSource() == _editBtn) {
			if (_myVal != null)
				_myVal = MWC.GUI.Properties.Swing.SwingWorldLocationEditorFrame.doEdit(_myVal);

			// and redisplay the results
			resetData();
		}
	}

	@Override
	public void cursorDblClicked(final PlainChart theChart, final WorldLocation theLocation,
			final java.awt.Point thePoint) {
		final double dp = _myVal.getDepth();
		_myVal = theLocation;
		_myVal.setDepth(dp);
		resetData();
		_theChart.removeCursorDblClickedListener(this);
		_selectBtn.setText("Select Point");
	}

	public void doClose() {
		_theChart.removeCursorDblClickedListener(this);
	}

	@Override
	public java.awt.Component getCustomEditor() {
		final JPanel btnHolder = new JPanel();

		_theHolder = new JPanel();
		_theHolder.setLayout(new java.awt.BorderLayout());
		_theLabel = new JLabel("        ");
		_theHolder.add("West", _theLabel);
		_theHolder.add(_theLabel);
		_editBtn = new JButton("Edit");
		_editBtn.setToolTipText("Open a window to type in a new lat/long/depth");
		_editBtn.setName("Edit");
		_editBtn.setMargin(new java.awt.Insets(0, 0, 0, 0));
		_editBtn.addActionListener(this);
		btnHolder.setLayout(new java.awt.BorderLayout());
		btnHolder.add("West", _editBtn);
		_selectBtn = new JButton("Select Point");
		if (!SupportedApps.DEBRIEF_LITE_APP.equals(System.getProperty(SupportedApps.APP_NAME_SYSTEM_PROPERTY))) {
			_selectBtn.setToolTipText("Choose to double-click on the chart to set the position");
			_selectBtn.setName("SelectPoint");
			_selectBtn.setMargin(new java.awt.Insets(0, 0, 0, 0));
			_selectBtn.addActionListener(this);
			btnHolder.add("East", _selectBtn);
		}
		_theHolder.add("East", btnHolder);
		resetData();

		// and make it the smallest size possible
		_theHolder.setPreferredSize(_theHolder.getMinimumSize());
		return _theHolder;
	}

	@Override
	protected void resetData() {
		if (_theLabel != null) {
			if (_myVal != null)
				_theLabel.setText(_myVal.toString());
			else
				_theLabel.setText("Blank");
		}
	}

}
