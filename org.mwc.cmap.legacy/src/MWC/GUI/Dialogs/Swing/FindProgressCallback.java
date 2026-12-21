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

interface FindProgressCallback {
	/**
	 * Should be called by all time-consuming search filters at a reasonable
	 * interval. Allows the search controller to report progress and to abort the
	 * search in a clean and timely way.
	 *
	 * @param filter  FindFilter reporting the progress
	 * @param file    the file being searched
	 * @param current current "location" of search
	 * @param total   maximum value
	 * @return true if search should continue, false to abort
	 */
	public boolean reportProgress(FindFilter filter, File file, long current, long total);
}
