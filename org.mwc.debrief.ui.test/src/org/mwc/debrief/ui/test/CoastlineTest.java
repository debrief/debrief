/*******************************************************************************
 * Debrief - the Open Source Maritime Analysis Application
 * http://debrief.info
 *
 * (C) 2000-2026, Deep Blue C Technology Ltd
 *
 * This library is free software; you can redistribute it and/or
 * modify it under the terms of the Eclipse Public License v1.0
 * (http://www.eclipse.org/legal/epl-v10.html)
 *
 * This library is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.
 *******************************************************************************/
package org.mwc.debrief.ui.test;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;

import org.eclipse.swtbot.swt.finder.junit5.SWTBotJunit5Extension;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mwc.cmap.core.CorePlugin;

import MWC.GUI.Chart.Painters.CoastPainter;

/**
 * The coastline's default location used to point at a plugin that is gone, so
 * the coast was only found if Debrief was started from its own folder.
 */
@ExtendWith(SWTBotJunit5Extension.class)
public class CoastlineTest {

	@Test
	void defaultCoastlineFileExists() {
		final String location = CorePlugin.getDefault().getPreferenceStore().getDefaultString(CoastPainter.PREF_NAME);
		final File file = new File(location);
		assertTrue(file.isAbsolute(), "doesn't depend on the working folder: " + location);
		assertTrue(file.isFile(), "the file is there: " + location);
	}
}
