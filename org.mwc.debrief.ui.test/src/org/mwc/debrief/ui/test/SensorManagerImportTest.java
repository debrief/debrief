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

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Collections;

import org.eclipse.swtbot.eclipse.finder.widgets.SWTBotEditor;
import org.eclipse.swtbot.eclipse.finder.widgets.SWTBotView;
import org.eclipse.swtbot.swt.finder.junit5.SWTBotJunit5Extension;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import Debrief.Wrappers.TrackWrapper;

/**
 * Dropping a REP file on a plot loads all of it while the Bulk Sensor Manager is
 * open. That view used to redraw from the thread loading the file, which stopped
 * the load: the track arrived without its positions.
 */
@ExtendWith(SWTBotJunit5Extension.class)
public class SensorManagerImportTest {

	private static final String SENSOR_MANAGER = "org.mwc.debrief.SensorFusion";

	@BeforeAll
	static void prepareWorkbench() throws Exception {
		DebriefBot.prepareWorkbench();
	}

	@AfterEach
	void closeEditors() {
		DebriefBot.closeAllEditors();
	}

	@Test
	void loadsAllPositions() throws Exception {
		final SWTBotView view = DebriefBot.showView(SENSOR_MANAGER);
		try {
			final SWTBotEditor editor = DebriefBot.openSample("boat1t.dpf");
			DebriefBot.settle();

			DebriefBot.dropOnPlot(editor, "boat2.rep");
			DebriefBot.answerTrackMode(true, 1);

			DebriefBot.waitFor(() -> positions(editor) > 0, "COLLINGWOOD has no positions");
			DebriefBot.settle();
			assertEquals(403, positions(editor), "positions in boat2.rep");
		} finally {
			view.close();
		}
	}

	private static int positions(final SWTBotEditor editor) {
		final TrackWrapper track = (TrackWrapper) DebriefBot.layers(editor).findLayer("COLLINGWOOD");
		return track == null ? 0 : Collections.list(track.getPositionIterator()).size();
	}
}
