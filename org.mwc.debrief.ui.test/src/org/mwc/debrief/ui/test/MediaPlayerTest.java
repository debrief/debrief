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
import static org.junit.jupiter.api.Assertions.fail;

import java.util.ArrayList;
import java.util.List;

import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swtbot.eclipse.finder.widgets.SWTBotEditor;
import org.eclipse.swtbot.eclipse.finder.widgets.SWTBotView;
import org.eclipse.swtbot.swt.finder.finders.UIThreadRunnable;
import org.eclipse.swtbot.swt.finder.junit5.SWTBotJunit5Extension;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotScale;
import org.eclipse.ui.IViewReference;
import org.eclipse.ui.IWorkbenchPart;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

/**
 * The Media Player (#5366): drop the tutorial's AVI on sample.dpf, then check
 * the video and the plot follow each other.
 */
@ExtendWith(SWTBotJunit5Extension.class)
public class MediaPlayerTest {

	private static final String VIDEO = "other_formats/19951212_103415.avi";

	private static final String TITLE = "Media player: 19951212_103415.avi";

	/** "This file format isn't supported." boxes the player showed */
	private static List<String> errorShells() {
		final List<String> res = new ArrayList<>();
		for (final Shell shell : Display.getDefault().getShells()) {
			if (shell.isVisible() && TITLE.equals(shell.getText())) {
				res.add(shell.getText());
			}
		}
		return res;
	}

	private static final String VIEW_ID = "org.mwc.cmap.media.views.VideoPlayerView";

	/** the part's own name: the reference's can lag behind it */
	private static String partTitle(final IViewReference ref) {
		final IWorkbenchPart part = ref.getPart(false);
		return part == null ? null : part.getTitle();
	}

	private static String viewNames() {
		final StringBuilder res = new StringBuilder();
		for (final IViewReference ref : DebriefBot.window().getActivePage().getViewReferences()) {
			res.append(" [").append(ref.getId()).append(": ").append(ref.getPartName()).append(" / ")
					.append(partTitle(ref)).append(']');
		}
		return res.toString();
	}

	private static boolean playerOrError() {
		return UIThreadRunnable.syncExec(() -> {
			if (!errorShells().isEmpty()) {
				return true;
			}
			for (final IViewReference ref : DebriefBot.window().getActivePage().getViewReferences()) {
				if (TITLE.equals(partTitle(ref))) {
					return true;
				}
			}
			return false;
		});
	}

	@BeforeAll
	static void prepareWorkbench() throws Exception {
		DebriefBot.prepareWorkbench();
	}

	/** the elapsed time label: the player's first label */
	private static String elapsed(final SWTBotView player) {
		return player.bot().label(0).getText();
	}

	@AfterEach
	void closeEditors() {
		UIThreadRunnable.syncExec(() -> {
			for (final Shell shell : Display.getDefault().getShells()) {
				if (TITLE.equals(shell.getText())) {
					shell.close();
				}
			}
			for (final IViewReference ref : DebriefBot.window().getActivePage().getViewReferences()) {
				if (VIEW_ID.equals(ref.getId())) {
					DebriefBot.window().getActivePage().hideView(ref);
				}
			}
		});
		DebriefBot.closeAllEditors();
	}

	@Test
	void videoAndPlotFollowEachOther() throws Exception {
		final SWTBotEditor editor = DebriefBot.openSample("sample.dpf");
		final SWTBotView time = DebriefBot.showView(TimeStepTest.VIEW_ID);
		editor.show();
		editor.setFocus();

		// the file name gives the start time, so no dialog
		DebriefBot.dropOnPlot(editor, VIDEO);
		try {
			DebriefBot.waitFor(MediaPlayerTest::playerOrError, "no Media Player opened");
		} catch (final RuntimeException e) {
			fail("no Media Player opened. Views: " + UIThreadRunnable.syncExec(MediaPlayerTest::viewNames) + "\n"
					+ DebriefBot.describeWorkbench(), e);
		}
		final List<String> errors = UIThreadRunnable.syncExec(MediaPlayerTest::errorShells);
		assertTrue(errors.isEmpty(), "the player couldn't open the video: " + errors);
		final SWTBotView player = DebriefBot.BOT.viewById(VIEW_ID);
		DebriefBot.waitFor(() -> "95/12/12 10:34".equals(TimeStepTest.timeShown(time)),
				"the plot moves to the video's start: " + TimeStepTest.timeShown(time));
		DebriefBot.waitFor(() -> "10:34:15".equals(elapsed(player)), "the video shows its start: " + elapsed(player));

		// video -> plot: drag the slider a minute on
		player.show();
		final SWTBotScale slider = player.bot().scale();
		assertEquals(3601, slider.getMaximum(), "the slider spans the video, in seconds");
		slider.setValue(60);
		DebriefBot.waitFor(() -> "10:35:15".equals(elapsed(player)), "the video moves on: " + elapsed(player));
		DebriefBot.waitFor(() -> "95/12/12 10:35".equals(TimeStepTest.timeShown(time)),
				"the plot follows the video: " + TimeStepTest.timeShown(time));

		// plot -> video: a small step forward on the Time Controller
		editor.show();
		time.show();
		TimeStepTest.press(time.bot().buttonWithTooltip("Move forward small step (hold to repeat)"));
		DebriefBot.waitFor(() -> "95/12/12 10:36".equals(TimeStepTest.timeShown(time)),
				"the plot steps on: " + TimeStepTest.timeShown(time));
		DebriefBot.waitFor(() -> elapsed(player).startsWith("10:36"),
				"the video follows the plot: " + elapsed(player));
		final int seconds = UIThreadRunnable.syncExec(() -> slider.widget.getSelection());
		assertTrue(seconds >= 105 && seconds <= 121, "slider at " + seconds + " s");
	}
}
