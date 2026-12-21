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

package MWC.GUI.Tools.Operations;

// Copyright MWC 1999

import java.io.File;

import MWC.GUI.ToolParent;
import MWC.GUI.Tools.Action;
import MWC.GUI.Tools.PlainTool;

abstract public class Save extends PlainTool {
	///////////////////////////////////////////////////////
	// store action information
	///////////////////////////////////////////////////////
	protected class SavePlotAction implements Action {
		/**
		 * store the name of the session we have saved
		 */
		protected String _theSessionName;

		public SavePlotAction(final String theName) {
			_theSessionName = theName;
		}

		@Override
		public void execute() {
		}

		@Override
		public boolean isRedoable() {
			return false;
		}

		@Override
		public boolean isUndoable() {
			return false;
		}

		@Override
		public String toString() {
			return "Save " + _theSessionName;
		}

		@Override
		public void undo() {
			// delete the plottables from the Application object
		}

	}

	/**
		 *
		 */
	private static final long serialVersionUID = 1L;

	/////////////////////////////////////////////////////////////
	// member variables
	////////////////////////////////////////////////////////////
	String _theSuffix;

	/**
	 * the last directory we opened from
	 */
	protected String _lastDirectory;

	/////////////////////////////////////////////////////////////
	// constructor
	////////////////////////////////////////////////////////////
	public Save(final ToolParent theParent, final String theName, final String theSuffix) {
		this(theParent, theName, theSuffix, "images/save.png");
	}

	public Save(final ToolParent theParent, final String theName, final String theSuffix, final String theImage) {
		super(theParent, theName, theImage);

		_theSuffix = theSuffix;
		_lastDirectory = "";
	}

	abstract protected Action doSave(String filename);

	/**
	 * collate the data ready to perform the operations
	 */
	@Override
	public Action getData() {
		Action res = null;

		// get the filename of the file to import
		final File theFile = getFile();

		if (theFile != null) {
			_lastDirectory = theFile.getParent();

			final String fn = theFile.getPath();
			res = doSave(fn);
		}

		return res;
	}

	/////////////////////////////////////////////////////////////
	// member functions
	////////////////////////////////////////////////////////////
	/**
	 * get a filename from the user
	 */
	private File getFile() {
		return MWC.GUI.Dialogs.DialogFactory.getNewFile(_theSuffix, "Debrief Plots", _lastDirectory);
	}

	@Override
	public String getImage() {
		return super.getImage();
	}

}
