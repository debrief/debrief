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

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.FocusEvent;
import java.awt.event.FocusListener;
import java.text.DecimalFormat;

import javax.swing.JComboBox;
import javax.swing.JPanel;
import javax.swing.JTextField;

import MWC.GenericData.WorldAcceleration;

public class SwingWorldAccelerationPropertyEditor extends MWC.GUI.Properties.WorldAccelerationPropertyEditor
		implements FocusListener, ActionListener {
	/////////////////////////////////////////////////////////////
	// member variables
	////////////////////////////////////////////////////////////

	/**
	 * field to edit the distance
	 */
	JTextField _theAcceleration;

	/**
	 * combo-box to select the units
	 */
	@SuppressWarnings("rawtypes")
	JComboBox _theUnits;

	/**
	 * panel to hold everything
	 */
	JPanel _theHolder;

	/**
	 * the former units used
	 */
	int _oldUnits = -1;

	/**
	 * the formatting object used to write to screen
	 */
	protected DecimalFormat _formatter1 = new DecimalFormat("0.######");

	/**
	 * property change support for objects which want to listen to us changing
	 */
	protected java.beans.PropertyChangeSupport _pSupport = new java.beans.PropertyChangeSupport(this);

	/////////////////////////////////////////////////////////////
	// constructor
	////////////////////////////////////////////////////////////

	/////////////////////////////////////////////////////////////
	// member functions
	////////////////////////////////////////////////////////////

	/**
	 * the combo box label has been changed
	 */
	@Override
	public void actionPerformed(final ActionEvent e) {
		// what are the new units?
		final int newUnits = this._theUnits.getSelectedIndex();

		try {

			// convert to a new distance
			final double newDist = WorldAcceleration.convert(_oldUnits, newUnits, getAcceleration());

			// and remember the units
			_oldUnits = newUnits;

			// and put the correct data in the distance
			setAcceleration(newDist);
		} catch (final java.text.ParseException pe) {
			MWC.Utilities.Errors.Trace.trace(pe, "Whilst trying to read Acceleration value");
		}

		// ok, now fire an update
		_pSupport.firePropertyChange("Combo", -1, newUnits);
	}

	////////////////////////////////////////////////////
	// property change support
	////////////////////////////////////////////////////
	@Override
	public void addPropertyChangeListener(final java.beans.PropertyChangeListener listener) {
		_pSupport.addPropertyChangeListener(listener);
	}

	/**
	 * Invoked when a component gains the keyboard focus.
	 */
	@Override
	public void focusGained(final FocusEvent e) {
		final Component c = e.getComponent();
		if (c instanceof JTextField) {
			final JTextField jt = (JTextField) c;
			jt.setSelectionStart(0);
			jt.setSelectionEnd(jt.getText().length());
		}
	}

	/**
	 * Invoked when a component loses the keyboard focus.
	 */
	@Override
	public void focusLost(final FocusEvent e) {
		final Component c = e.getComponent();
		if (c instanceof JTextField) {
			final JTextField jt = (JTextField) c;
			jt.setSelectionStart(0);
			jt.setSelectionEnd(jt.getText().length());
			_pSupport.firePropertyChange("Text", null, jt.getText());
		}
	}

	/**
	 * get the date text as a string
	 */
	@Override
	protected double getAcceleration() throws java.text.ParseException {
		final double val = _formatter1.parse(_theAcceleration.getText()).doubleValue();
		return val;
	}

	/**
	 * build the editor
	 */
	@Override
	@SuppressWarnings({ "unchecked", "rawtypes" })
	public Component getCustomEditor() {
		_theHolder = new JPanel();

		final BorderLayout bl1 = new BorderLayout();
		bl1.setVgap(0);
		bl1.setHgap(0);
		final BorderLayout bl2 = new BorderLayout();
		bl2.setVgap(0);
		bl2.setHgap(0);

		final JPanel lPanel = new JPanel();
		lPanel.setLayout(bl1);
		final JPanel rPanel = new JPanel();
		rPanel.setLayout(bl2);

		_theHolder.setLayout(new BorderLayout());
		_theAcceleration = new JTextField();
		_theAcceleration.setToolTipText("the acceleration");
		_theAcceleration.setColumns(_numColumns);
		_theUnits = new JComboBox(WorldAcceleration.UnitLabels);
		_theUnits.setToolTipText("the Units");
		_theHolder.add("Center", _theAcceleration);
		_theHolder.add("East", _theUnits);

		// get the fields to select the full text when they're selected
		_theAcceleration.addFocusListener(this);
		_theUnits.addActionListener(this);

		resetData();
		return _theHolder;
	}

	/////////////////////////////
	// focus listener support classes
	/////////////////////////////

	/**
	 * get the date text as a string
	 */
	@Override
	protected int getUnits() {
		return _theUnits.getSelectedIndex();
	}

	@Override
	public void removePropertyChangeListener(final java.beans.PropertyChangeListener listener) {
		_pSupport.removePropertyChangeListener(listener);
	}

	/**
	 * set the date text in string form
	 */
	@Override
	protected void setAcceleration(final double val) {
		if (_theHolder != null) {
			_theAcceleration.setText(_formatter1.format(val));
		}
	}

	/**
	 * set the time text in string form
	 */
	@Override
	protected void setUnits(final int val) {
		if (_theHolder != null) {
			// temporarily stop listening to the combo box
			_theUnits.removeActionListener(this);

			// select this item in the combo box
			_theUnits.setSelectedIndex(val);

			// continue listening to the combo box
			_theUnits.addActionListener(this);

			// remember the units
			_oldUnits = val;
		}
	}

	/**
	 * update the GUI, following a new value assignment
	 */
	@Override
	protected void updateGUI() {

	}

}
