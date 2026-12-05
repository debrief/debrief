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

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Point;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import org.eclipse.core.commands.ParameterizedCommand;

import org.eclipse.swtbot.eclipse.finder.widgets.SWTBotEditor;
import org.eclipse.swtbot.swt.finder.finders.UIThreadRunnable;
import org.eclipse.swtbot.swt.finder.junit5.SWTBotJunit5Extension;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.eclipse.ui.IWorkbenchWindow;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.commands.ICommandService;
import org.eclipse.ui.handlers.IHandlerService;
import org.mwc.cmap.plotViewer.editors.CorePlotEditor;

import Debrief.Wrappers.CompositeTrackWrapper;
import Debrief.Wrappers.FixWrapper;
import Debrief.Wrappers.Track.PlanningSegment;

/**
 * specs/002-drag-point-affordance: in Drag Component mode, the end of each
 * visible planning leg has a handle (a white square with a dark outline), and
 * the handles go when another tool is chosen.
 */
@ExtendWith(SWTBotJunit5Extension.class)
public class DragComponentHandlesTest {

	/** how far from the canvas edge an end must be for us to check it */
	private static final int MARGIN = 12;

	/** a few pixels may differ between two captures in the same mode */
	private static final int CHANNEL_TOLERANCE = 48;

	@BeforeAll
	static void prepareWorkbench() throws Exception {
		DebriefBot.prepareWorkbench();
	}

	private static boolean isDark(final int rgb) {
		return red(rgb) < 80 && green(rgb) < 80 && blue(rgb) < 80;
	}

	private static boolean isWhite(final int rgb) {
		return red(rgb) > 220 && green(rgb) > 220 && blue(rgb) > 220;
	}

	private static int red(final int rgb) {
		return (rgb >> 16) & 0xFF;
	}

	private static int green(final int rgb) {
		return (rgb >> 8) & 0xFF;
	}

	private static int blue(final int rgb) {
		return rgb & 0xFF;
	}

	private static boolean same(final int a, final int b) {
		return Math.abs(red(a) - red(b)) <= CHANNEL_TOLERANCE && Math.abs(green(a) - green(b)) <= CHANNEL_TOLERANCE
				&& Math.abs(blue(a) - blue(b)) <= CHANNEL_TOLERANCE;
	}

	/**
	 * the handle is a white square with a dark outline. Whether or not the cursor
	 * happens to be over it (when it's bigger, with a dark dot in the middle), the
	 * pixel 2 to the right of the centre is white (the outline starts at 3 on the
	 * small handle), and the outline is dark somewhere 4 to 8 pixels to the left.
	 */
	private static boolean hasHandle(final BufferedImage image, final Point p) {
		if (!isWhite(image.getRGB(p.x + 2, p.y))) {
			return false;
		}
		for (int dx = 4; dx <= 8; dx++) {
			if (isDark(image.getRGB(p.x - dx, p.y))) {
				return true;
			}
		}
		return false;
	}

	/** the screen positions of the ends Drag Component can drag */
	private static List<Point> legEnds(final SWTBotEditor editor) {
		final CorePlotEditor plot = DebriefBot.plotEditor(editor);
		return UIThreadRunnable.syncExec(() -> {
			final List<Point> res = new ArrayList<>();
			final org.eclipse.swt.graphics.Point size = plot.getChart().getCanvasControl().getSize();
			for (final PlanningSegment seg : CompositeTrackWrapper
					.findDraggableEndSegments(plot.getChart().getLayers())) {
				final FixWrapper end = CompositeTrackWrapper.getDraggableEndFix(seg);
				final Point p = plot.getChart().getCanvas().toScreen(end.getLocation());
				if (p != null && p.x > MARGIN && p.y > MARGIN && p.x < size.x - MARGIN && p.y < size.y - MARGIN) {
					res.add(new Point(p));
				}
			}
			return res;
		});
	}

	/** the pixels on the row through this point, for a failure message */
	private static String describeRow(final BufferedImage image, final Point p) {
		final StringBuilder res = new StringBuilder();
		for (int dx = -9; dx <= 9; dx++) {
			res.append(String.format("%06x ", image.getRGB(p.x + dx, p.y) & 0xFFFFFF));
		}
		return res.toString();
	}

	/** the class of the chart's current drag mode */
	private static String modeOf(final SWTBotEditor editor) {
		final CorePlotEditor plot = DebriefBot.plotEditor(editor);
		return UIThreadRunnable.syncExec(() -> plot.getChart().getDragMode().getClass().getSimpleName());
	}

	/**
	 * choose a tool through the command behind the toolbar's tool buttons, and
	 * wait for the chart to take it up. The command is used rather than the
	 * button, because once the editor is maximised the button can be out of
	 * SWTBot's reach.
	 */
	private static void chooseTool(final SWTBotEditor editor, final String radioState, final String modeClass) {
		editor.setFocus();
		final AtomicReference<Exception> failure = new AtomicReference<>();
		UIThreadRunnable.syncExec(() -> {
			try {
				final IWorkbenchWindow window = PlatformUI.getWorkbench().getActiveWorkbenchWindow();
				final ICommandService commands = window.getService(ICommandService.class);
				final IHandlerService handlers = window.getService(IHandlerService.class);
				final ParameterizedCommand command = commands.deserialize(
						"org.mwc.debrief.core.RadioHandler(org.eclipse.ui.commands.radioStateParameter=" + radioState + ")");
				handlers.executeCommand(command, null);
			} catch (final Exception e) {
				failure.set(e);
			}
		});
		if (failure.get() != null) {
			throw new IllegalStateException("couldn't choose " + radioState, failure.get());
		}
		DebriefBot.waitFor(() -> modeClass.equals(modeOf(editor)),
				radioState + " didn't switch the chart's mode, it is " + modeOf(editor));
	}

	/** whether the area around this point looks the same in both images */
	private static boolean unchanged(final BufferedImage a, final BufferedImage b, final Point p) {
		for (int dx = -8; dx <= 8; dx++) {
			for (int dy = -8; dy <= 8; dy++) {
				if (!same(a.getRGB(p.x + dx, p.y + dy), b.getRGB(p.x + dx, p.y + dy))) {
					return false;
				}
			}
		}
		return true;
	}

	@AfterEach
	void closeEditors() {
		DebriefBot.closeAllEditors();
	}

	@Test
	void handlesOnlyInDragComponentMode() throws Exception {
		final SWTBotEditor editor = DebriefBot.openSample("compositeTrack.dpf");

		chooseTool(editor, "Pan", "PanMode");
		final BufferedImage before = DebriefBot.captureChart(editor);

		chooseTool(editor, "DragComponent", "DragComponentMode");
		final BufferedImage active = DebriefBot.captureChart(editor);
		final List<Point> ends = legEnds(editor);
		assertFalse(ends.isEmpty(), "compositeTrack.dpf has planning legs on screen");
		for (final Point p : ends) {
			assertTrue(hasHandle(active, p), "handle on the leg end at " + p + ", mode " + modeOf(editor)
					+ ", row with handle: " + describeRow(active, p) + ", row before: " + describeRow(before, p));
		}

		chooseTool(editor, "Pan", "PanMode");
		final BufferedImage after = DebriefBot.captureChart(editor);
		for (final Point p : legEnds(editor)) {
			assertTrue(unchanged(before, after, p), "handle gone after leaving Drag Component, at " + p);
		}
	}
}
