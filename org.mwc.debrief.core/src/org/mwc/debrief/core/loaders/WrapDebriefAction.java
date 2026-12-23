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
package org.mwc.debrief.core.loaders;

import org.mwc.cmap.core.operations.DebriefActionWrapper;

import MWC.GUI.Layers;
import MWC.GUI.Tools.Action;

/**
 * wrapper class, so we can put legacy Debrief actions onto the Eclipse undo
 * buffer. It joins the plot's undo history, so the Edit menu can undo the
 * import.
 *
 * @author ian
 *
 */
class WrapDebriefAction extends DebriefActionWrapper {

	public WrapDebriefAction(final Action action) {
		this(action, null);
	}

	/**
	 * @param layers the plot's layers, told about the change on undo and redo
	 */
	public WrapDebriefAction(final Action action, final Layers layers) {
		super(action, layers, null);
	}
}
