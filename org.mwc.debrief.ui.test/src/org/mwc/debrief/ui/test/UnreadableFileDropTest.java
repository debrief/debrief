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

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import org.eclipse.core.runtime.ILogListener;
import org.eclipse.core.runtime.IStatus;
import org.eclipse.core.runtime.Platform;
import org.eclipse.swtbot.eclipse.finder.widgets.SWTBotEditor;
import org.eclipse.swtbot.swt.finder.junit5.SWTBotJunit5Extension;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

/**
 * Dropping a file that Debrief can't read says why (#5225, #2863). This needs
 * the running product: the first version passed its unit tests but showed
 * nothing, because the plot editor couldn't see the class holding the message,
 * and because the Nisida loader claimed every .txt file.
 *
 * In a test run (-DbuildMode=true) CorePlugin.errorDialog logs the message
 * instead of opening a dialog, so that is what's checked.
 */
@ExtendWith(SWTBotJunit5Extension.class)
public class UnreadableFileDropTest {

	@BeforeAll
	static void prepareWorkbench() throws Exception {
		DebriefBot.prepareWorkbench();
	}

	@AfterEach
	void closeEditors() {
		DebriefBot.closeAllEditors();
	}

	@Test
	void saysWhyAFileWasNotLoaded() throws Exception {
		final SWTBotEditor editor = DebriefBot.openSample("boat1t.dpf");
		final List<String> before = DebriefBot.outlineLabels();

		assertReported(editor, "wecdis.L24", "not a real recording", "wecdis.L24 is a binary WECDIS recording");
		assertReported(editor, "track.rep.txt",
				"951212 050000.000 NELSON   @C   22 11 10.63 N 21 41 52.37 W 269.7   2.0      0\n",
				"track.rep.txt looks like a .rep file");

		assertEquals(before, DebriefBot.outlineLabels(), "nothing was added to the plot");
	}

	/** drop a file with this content, and check that Debrief reports it once */
	private void assertReported(final SWTBotEditor editor, final String name, final String content,
			final String expected) throws Exception {
		final Path file = Files.writeString(Files.createTempDirectory("unreadable").resolve(name), content);
		final List<String> reports = new CopyOnWriteArrayList<>();
		final ILogListener listener = (status, plugin) -> {
			if (status.getSeverity() == IStatus.ERROR && status.getMessage().startsWith("File not loaded: ")) {
				reports.add(status.getMessage());
			}
		};
		Platform.addLogListener(listener);
		try {
			DebriefBot.dropPathsOnPlot(editor, file.toString());
			DebriefBot.waitFor(() -> !reports.isEmpty(), "nothing was reported for " + name);
			DebriefBot.settle();
		} finally {
			Platform.removeLogListener(listener);
		}
		assertEquals(1, reports.size(), "one report for " + name + ": " + reports);
		assertEquals("File not loaded: " + expected, reports.get(0).substring(0, 17 + expected.length()));
	}
}
