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

package MWC.GUI;

import java.awt.datatransfer.Clipboard;
import java.awt.datatransfer.ClipboardOwner;
import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.Transferable;
import java.awt.datatransfer.UnsupportedFlavorException;

/**
 * definition of class to handle copying via clipboard
 */
public class PlottableSelection implements Transferable, ClipboardOwner {
	////////////////////////////////////////////////////////////
	// member variables
	////////////////////////////////////////////////////////////
	public static DataFlavor PlottableFlavor;
	static {
		try {
			PlottableFlavor = new DataFlavor(Class.forName("MWC.GUI.Plottable"), "Plottable");
		} catch (final Exception e) {
			MWC.Utilities.Errors.Trace.trace(e);
		}
	}
	private final DataFlavor[] _flavors = { PlottableFlavor };
	private Editable _thePlottable = null;

	private final boolean _isCopy;

	////////////////////////////////////////////////////////////
	// constructor, receives a plottable
	////////////////////////////////////////////////////////////
	public PlottableSelection(final Editable val, final boolean isCopy) {
		_thePlottable = val;
		_isCopy = isCopy;
	}

	////////////////////////////////////////////////////////////
	// member functions
	////////////////////////////////////////////////////////////

	// retrieve the data
	@Override
	public Object getTransferData(final DataFlavor p1) throws UnsupportedFlavorException {
		if (p1.equals(PlottableFlavor)) {
			return _thePlottable;
		} else
			throw new UnsupportedFlavorException(p1);
	}

	// return the set of flavours supported by this selection
	@Override
	public DataFlavor[] getTransferDataFlavors() {
		return _flavors;
	}

	public boolean isACopy() {
		return _isCopy;
	}

	// check if this is supported
	@Override
	public boolean isDataFlavorSupported(final DataFlavor p1) {
		return p1.equals(PlottableFlavor);
	}

	// don't bother!
	@Override
	public void lostOwnership(final Clipboard p1, final Transferable p2) {
	}
}
