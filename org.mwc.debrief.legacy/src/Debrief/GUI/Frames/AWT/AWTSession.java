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

package Debrief.GUI.Frames.AWT;

import java.awt.BorderLayout;
import java.awt.Panel;

import Debrief.GUI.Frames.Session;
import Debrief.GUI.Views.AWT.AWTAnalysisView;
import MWC.GUI.ToolParent;
import MWC.GenericData.WorldArea;

/** an AWT implementation of our session */
public final class AWTSession extends Session {

	/////////////////////////////////////////////////////////////
	// member variables
	////////////////////////////////////////////////////////////

	/**
	 *
	 */
	private static final long serialVersionUID = 1L;

	private transient ToolParent _theParent;

	transient private java.awt.Panel _thePanel;
	transient private AWTAnalysisView _theView;

	private final WorldArea _initialArea = null;

	/////////////////////////////////////////////////////////////
	// member variables
	////////////////////////////////////////////////////////////

	/** create the first AWT View, set to the view in the parent */
	public AWTSession(final ToolParent theParent, final java.awt.datatransfer.Clipboard theClipboard) {
		super(theClipboard);

		_theParent = theParent;

		initialiseForm(theParent);
	}

	/////////////////////////////////////////////////////////////
	// member functions
	////////////////////////////////////////////////////////////

	@Override
	public final void closeGUI() {
	}

	/**
	 * @return the Panel we are using for this session
	 */
	public final Panel getPanel() {
		return _thePanel;
	}

	@Override
	public final void initialiseForm(final ToolParent theParent) {
		_theParent = theParent;
		_thePanel = new Panel();
		_thePanel.setLayout(new BorderLayout());
		_thePanel.setSize(200, 200);
		_thePanel.setName(getName());

		_theView = new AWTAnalysisView(_theParent, this);

		// set the view in the parent
		addView(_theView);

		_thePanel.add("Center", _theView.getPanel());

		_thePanel.doLayout();

		if (_initialArea != null) {
			// restore the data area
			_theView.getChart().getCanvas().getProjection().setDataArea(_initialArea);
			_theView.getChart().getCanvas().getProjection().zoom(0.0);
		}

	}

	/**
	 * repaint the current view
	 */
	@Override
	public final void repaint() {
		_thePanel.repaint();
		super.getCurrentView().update();
	}

	/**
	 * @param theName is the string used to name this session
	 */
	@Override
	protected final void setName(final String theName) {
		super.setName(theName);

		// now give the panel the same name
		_thePanel.setName(getName());
	}

//  private void writeObject(java.io.ObjectOutputStream out)     throws IOException{
//    out.defaultWriteObject();
//
//    // also write out the projection details
//    WorldArea wa = _theView.getChart().getCanvas().getProjection().getDataArea();
//
//    out.writeObject(wa);
//  }
//
//  private void readObject(java.io.ObjectInputStream in)
//    throws IOException, ClassNotFoundException{
//
//    in.defaultReadObject();
//
//    // retrieve the previous size of the data
//    _initialArea = (WorldArea)in.readObject();
//  }

	@Override
	protected final boolean wantsToClose() {
		// try to do a file save - ask the user
		return true;
	}

}
