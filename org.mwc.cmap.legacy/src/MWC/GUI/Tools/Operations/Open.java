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

abstract public class Open extends PlainTool {
	protected class myFilter implements java.io.FilenameFilter {

		@Override
		public boolean accept(final File p1, final String p2) {

			for (final String string : _theSuffixs) {
				if (p2.endsWith(string))
					return true;
			}
			return false;
		}

	}

	/**
		 *
		 */
	private static final long serialVersionUID = 1L;

	/////////////////////////////////////////////////////////////
	// member variables
	////////////////////////////////////////////////////////////
	/**
	 * the type of file to open
	 */
	String[] _theSuffixs;

	/**
	 * the last directory we opened from
	 */
	protected String _lastDirectory;

	/**
	 * the type of file we are importing
	 */
	String _theDescription;

	/////////////////////////////////////////////////////////////
	// member functions
	////////////////////////////////////////////////////////////

	/////////////////////////////////////////////////////////////
	// constructor
	////////////////////////////////////////////////////////////
	/**
	 * open an existing data file
	 *
	 * @param theParent      parent application, where we can show the busy cursor
	 * @param theLabel       the label to put on the button
	 * @param theSuffixs     file suffix array for type of files we are importing
	 * @param theDescription textual description of file type
	 */
	public Open(final ToolParent theParent, final String theLabel, final String[] theSuffixs,
			final String theDescription) {
		super(theParent, theLabel, "images/24/open.png");

		_theSuffixs = theSuffixs;
		_lastDirectory = "";
		_theDescription = theDescription;
	}

	abstract public Action doOpen(String filename);

	/**
	 * collate the data ready to perform the operations
	 */
	@Override
	public Action getData() {

		Action res = null;

		// get the filename of the file to import
		final File[] fList = getFileName();

		// check the user didn't press cancel
		if (fList != null) {
			// get the first parameter
			final File fn = fList[0];

			// check user didn't press cancel
			if (fn != null) {

				// remember the directory of the file
				_lastDirectory = fn.getParent();

				if (fn.getName().equals("nullnull")) {
					res = null;
				} else {
					// data is collated, now create 'action' function
					res = doOpen(fn.getPath());
				}
			}
		}
		// return the product
		return res;
	}

	/**
	 * get a filename from the user
	 */
	private java.io.File[] getFileName() {
		final StringBuilder bSufix = new StringBuilder();
		for (int i = 0; i < _theSuffixs.length; i++) {
			if (i != 0) {
				bSufix.append(",");
			}
			bSufix.append(_theSuffixs[i]);

		}

		return MWC.GUI.Dialogs.DialogFactory.getOpenFileName(bSufix.toString(), _theDescription, _lastDirectory);
	}
}
