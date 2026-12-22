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

import java.lang.reflect.Method;

/**
 * an item with settings that replace other data, such as resampling, where
 * setting the old value again doesn't undo the change. Also for commands on an
 * item's right-click menu, which can only be undone if they're recorded here.
 */
public interface RestorableSettings {

	/**
	 * record what a setter or command is about to change. Call this just before it
	 * runs.
	 *
	 * @param method the setter or command
	 * @return an action that puts things back as they are now. Null if setting the
	 *         old value again will do that, or if the command can't be undone
	 */
	Runnable recordForUndo(Method method);
}
