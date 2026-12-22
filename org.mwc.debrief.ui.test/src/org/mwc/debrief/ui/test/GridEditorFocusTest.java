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

import static org.junit.jupiter.api.Assertions.assertSame;

import org.eclipse.swtbot.eclipse.finder.widgets.SWTBotEditor;
import org.eclipse.swtbot.swt.finder.finders.UIThreadRunnable;
import org.eclipse.swtbot.swt.finder.junit5.SWTBotJunit5Extension;
import org.eclipse.ui.IWorkbenchPart;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mwc.cmap.plotViewer.editors.CorePlotEditor;

/**
 * With Grid Editor open, activating a plot used to move the focus on to
 * Outline. The drag modes ignore a plot that isn't the active part, so dragging
 * did nothing.
 */
@ExtendWith(SWTBotJunit5Extension.class)
public class GridEditorFocusTest {

	@BeforeAll
	static void prepareWorkbench() throws Exception {
		DebriefBot.prepareWorkbench();
	}

	@AfterEach
	void closeEditors() {
		DebriefBot.closeAllEditors();
	}

	@Test
	void plotStaysActive() throws Exception {
		final SWTBotEditor editor = DebriefBot.openSample("sample.dpf");
		final CorePlotEditor plot = DebriefBot.plotEditor(editor);
		DebriefBot.outlineLabels();
		DebriefBot.showView("com.pml.grid.editor");

		UIThreadRunnable.syncExec(() -> DebriefBot.window().getActivePage().activate(plot));
		DebriefBot.settle();

		final IWorkbenchPart active = UIThreadRunnable
				.syncExec(() -> DebriefBot.window().getActivePage().getActivePart());
		UIThreadRunnable.syncExec(() -> DebriefBot.window().getActivePage()
				.hideView(DebriefBot.window().getActivePage().findView("com.pml.grid.editor")));
		assertSame(plot, active, "the plot is still the active part");
	}
}
