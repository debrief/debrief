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

package Debrief.GUI.Tote;

import java.awt.Point;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

// Copyright MWC 1999, Debrief 3 Project

import Debrief.Wrappers.BuoyPatternWrapper;
import Debrief.Wrappers.FixWrapper;
import Debrief.Wrappers.LabelWrapper;
import MWC.GUI.Editable;
import MWC.GUI.Layer;
import MWC.GUI.Layers;
import MWC.GUI.Properties.PropertiesPanel;
import MWC.GUI.Tools.Chart.RightClickEdit;
import MWC.GenericData.WatchableList;

public final class RightClickEditToteAdaptor implements RightClickEdit.PlottableMenuCreator {
	static final class DoSetPrimary implements ActionListener {
		private AnalysisTote _myTote;
		private WatchableList _myList;

		public DoSetPrimary(final AnalysisTote tote, final WatchableList list) {
			_myTote = tote;
			_myList = list;
		}

		@Override
		public final void actionPerformed(final ActionEvent e) {
			_myTote.setPrimary(_myList);
			_myTote = null;
			_myList = null;
		}
	}

	static final class DoSetSecondary implements ActionListener {
		private AnalysisTote _myTote;
		private WatchableList _myList;

		public DoSetSecondary(final AnalysisTote tote, final WatchableList list) {
			_myTote = tote;
			_myList = list;
		}

		@Override
		public final void actionPerformed(final ActionEvent e) {
			_myTote.setSecondary(_myList);
			_myTote = null;
			_myList = null;
		}
	}

	/////////////////////////////////////////////////////////////
	// member functions
	////////////////////////////////////////////////////////////

	/////////////////////////////////////////////////////////////
	// member variables
	////////////////////////////////////////////////////////////
	private final AnalysisTote _theTote;

	/////////////////////////////////////////////////////////////
	// constructor
	////////////////////////////////////////////////////////////
	public RightClickEditToteAdaptor(final AnalysisTote theTote) {
		_theTote = theTote;
	}

	@Override
	public final void createMenu(final javax.swing.JPopupMenu menu, final Editable data, final Point thePoint,
			final PropertiesPanel thePanel, final Layer theParent, final Layers theData, final Layer updateLayer) {
		WatchableList wl = null;
		WatchableList buoy = null;
		WatchableList buoyF = null;

		boolean addedMenuItem = false;

		// see what kind of object has been clicked on
		if (data instanceof FixWrapper) {
			final FixWrapper fw = (FixWrapper) data;
			wl = fw.getTrackWrapper();
		} else if (data instanceof LabelWrapper) {
			// this may be a buoyfield, have a look at the parent
			final LabelWrapper lw = (LabelWrapper) data;
			final Editable ed = lw.getParent();
			if (ed == null) {
				// this is a plain symbol, without a parent
				wl = lw;
			} else {
				if (ed instanceof BuoyPatternWrapper) {
					// so, yes it is a buoyfield, better remember this!
					final BuoyPatternWrapper bw = (BuoyPatternWrapper) ed;
					buoyF = bw;
					buoy = lw;
				}
			}
		} else if (data instanceof BuoyPatternWrapper) {
			buoyF = (BuoyPatternWrapper) data;
		} else if (data instanceof WatchableList) {
			wl = (WatchableList) data;
		}

		// sort out the plain items first
		if (wl != null) {
			// and add our new wonder item
			final javax.swing.JMenuItem setPri = new javax.swing.JMenuItem("Set Primary Track");
			setPri.addActionListener(new DoSetPrimary(_theTote, wl));

			final javax.swing.JMenuItem setSec = new javax.swing.JMenuItem("Set Secondary Track");
			setSec.addActionListener(new DoSetSecondary(_theTote, wl));

			menu.add(setPri);
			menu.add(setSec);

			addedMenuItem = true;
		}

		// now sort out the buoyfield related items
		// first the individual buoy
		if (buoy != null) {
			// and add our new wonder item
			final javax.swing.JMenuItem setPri2 = new javax.swing.JMenuItem("Set Buoy as Primary Track");
			setPri2.addActionListener(new DoSetPrimary(_theTote, wl));

			final javax.swing.JMenuItem setSec2 = new javax.swing.JMenuItem("Set Buoy as Secondary Track");
			setSec2.addActionListener(new DoSetSecondary(_theTote, wl));

			menu.add(setPri2);
			menu.add(setSec2);

			addedMenuItem = true;
		}

		// now the field itself
		if (buoyF != null) {
			// and add our new wonder item
			final javax.swing.JMenuItem setPri3 = new javax.swing.JMenuItem("Set BuoyField as Primary Track");
			setPri3.addActionListener(new DoSetPrimary(_theTote, wl));

			final javax.swing.JMenuItem setSec3 = new javax.swing.JMenuItem("Set BuoyField as Secondary Track");
			setSec3.addActionListener(new DoSetSecondary(_theTote, wl));

			menu.add(setPri3);
			menu.add(setSec3);

			addedMenuItem = true;

		}

		// add a separator if we've added any items
		if (addedMenuItem)
			menu.addSeparator();

	}

}