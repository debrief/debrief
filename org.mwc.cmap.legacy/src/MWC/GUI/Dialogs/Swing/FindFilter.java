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

package MWC.GUI.Dialogs.Swing;

import java.io.File;

/**
 * Each search option tab that implements FindFilterFactory defines an inner
 * class that implements FindFilter. When a search is started the search panel
 * invokes createFindFilter() on each panel that implements FindFilterFactory,
 * thus causing the panel to create a FindFilter object that implements its
 * search settings.
 */
interface FindFilter {
	// public boolean accept (File f);
	public boolean accept(File f, FindProgressCallback monitor);
}
