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
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.eclipse.swtbot.eclipse.finder.widgets.SWTBotEditor;
import org.eclipse.swtbot.swt.finder.finders.UIThreadRunnable;
import org.eclipse.swtbot.swt.finder.junit5.SWTBotJunit5Extension;
import org.eclipse.swtbot.swt.finder.waits.Conditions;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotShell;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import MWC.GUI.Layers;

/**
 * Importing OTH-Gold asks a question first. If it wasn't answered within about a
 * second, the import's progress dialog opened over it, and neither responded.
 */
@ExtendWith(SWTBotJunit5Extension.class)
public class OthGoldImportTest {

	@BeforeAll
	static void prepareWorkbench() throws Exception {
		DebriefBot.prepareWorkbench();
	}

	@AfterEach
	void closeEditors() {
		DebriefBot.closeAllEditors();
	}

	/** longer than the progress service waits before it shows its dialog */
	private static final long SLOW_ANSWER = 3000;

	private static int answerSlowly(final String button) throws Exception {
		final SWTBotEditor editor = DebriefBot.openSample("sample.dpf");
		final Layers layers = DebriefBot.layers(editor);
		final int before = UIThreadRunnable.syncExec(layers::size);

		DebriefBot.dropOnPlot(editor, "other_formats/OTH_Gold.txt");
		final SWTBotShell question = DebriefBot.BOT.shell("Import OTH-Gold");
		Thread.sleep(SLOW_ANSWER);
		assertTrue(question.isActive(), "nothing has opened over the question");
		question.bot().button(button).click();
		DebriefBot.BOT.waitUntil(Conditions.shellCloses(question));
		DebriefBot.settle();
		return UIThreadRunnable.syncExec(layers::size) - before;
	}

	@Test
	void slowYesImports() throws Exception {
		assertTrue(answerSlowly("Yes") > 0, "the import added layers");
	}

	@Test
	void slowCancelImportsNothing() throws Exception {
		assertEquals(0, answerSlowly("Cancel"), "nothing was added");
	}
}
