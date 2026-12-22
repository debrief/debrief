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
 * an item with settings that replace other data, such as resampling. Setting
 * the old value again doesn't undo these.
 */
public interface RestorableSettings {

	/**
	 * record what a setter is about to change. Call this just before the setter.
	 *
	 * @param setter the setter
	 * @return an action that puts things back as they are now, or null if setting
	 *         the old value again will do that
	 */
	Runnable recordForUndo(Method setter);
}
