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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.StringWriter;
import java.util.List;
import java.util.Map;

import org.eclipse.swtbot.eclipse.finder.widgets.SWTBotEditor;
import org.eclipse.swtbot.eclipse.finder.widgets.SWTBotView;
import org.eclipse.swtbot.swt.finder.finders.UIThreadRunnable;
import org.eclipse.swtbot.swt.finder.junit5.SWTBotJunit5Extension;
import org.eclipse.ui.IViewReference;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.XMLMemento;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mwc.cmap.core.CorePlugin;
import org.mwc.cmap.plotViewer.editors.CorePlotEditor;
import org.mwc.cmap.xyplot.recipe.PlotSource;
import org.mwc.cmap.xyplot.recipe.RecipeBinder;
import org.mwc.cmap.xyplot.recipe.TrackBinding;
import org.mwc.cmap.xyplot.recipe.XYPlotRecipe;
import org.mwc.cmap.xyplot.views.XYPlotView;

/**
 * An XY plot that follows the open plot (specs/003-xy-plot-follow). sample.dpf
 * and samplescale.dpf have the same two tracks, and shapes.dpf has neither.
 */
@ExtendWith(SWTBotJunit5Extension.class)
public class XYPlotFollowTest {

	private static final String TITLE = "NELSON Range vs Time plot";

	private static final String FOLLOW = "Show the same tracks from whichever plot is open";

	@BeforeAll
	static void prepareWorkbench() throws Exception {
		DebriefBot.prepareWorkbench();
	}

	@AfterEach
	void closeEverything() {
		DebriefBot.closeAllEditors();
		UIThreadRunnable.syncExec(() -> {
			final IWorkbenchPage page = DebriefBot.window().getActivePage();
			for (final IViewReference view : page.getViewReferences()) {
				if (CorePlugin.XY_PLOT.equals(view.getId())) {
					page.hideView(view);
				}
			}
		});
	}

	@Test
	void followsTheOpenPlot() throws Exception {
		final SWTBotEditor scale = DebriefBot.openSample("samplescale.dpf");
		final SWTBotEditor shapes = DebriefBot.openSample("shapes.dpf");
		final SWTBotEditor sample = DebriefBot.openSample("sample.dpf");
		sample.show();
		final XYPlotView graph = showRange(sample);
		assertEquals(TITLE, title(graph), "no plot name until it follows");

		toggleFollow();
		waitForTitle(graph, TITLE + " (sample.dpf)");
		scale.show();
		waitForTitle(graph, TITLE + " (samplescale.dpf)");
		shapes.show();
		waitForTitle(graph, TITLE + " (shapes.dpf)");
		sample.show();
		waitForTitle(graph, TITLE + " (sample.dpf)");

		// closing the plot it shows leaves it open, for the next plot
		sample.close();
		scale.show();
		waitForTitle(graph, TITLE + " (samplescale.dpf)");

		toggleFollow();
		shapes.show();
		DebriefBot.settle();
		assertEquals(TITLE + " (samplescale.dpf)", title(graph), "it stays with its plot again");
		scale.close();
		DebriefBot.waitFor(() -> !isOpen(), "the graph should close with its plot");
	}

	/** what Eclipse does when Debrief closes. A graph used to be thrown away */
	@Test
	void isKeptForTheNextSession() throws Exception {
		final SWTBotEditor sample = DebriefBot.openSample("sample.dpf");
		sample.show();
		final XYPlotView graph = showRange(sample);

		final XMLMemento memento = XMLMemento.createWriteRoot("view");
		UIThreadRunnable.syncExec(() -> graph.saveState(memento));
		assertNotNull(memento.getString("XYPlot_StateId"), "the graph was saved");
		final StringWriter saved = new StringWriter();
		memento.save(saved);
		assertTrue(saved.toString().length() < 1000, "its lines aren't in the workbench's own file");
	}

	private static boolean isOpen() {
		return UIThreadRunnable.syncExec(
				() -> DebriefBot.window().getActivePage().findViewReference(CorePlugin.XY_PLOT, TITLE) != null);
	}

	/** make a graph, as "View XY plot" does once its questions are answered */
	private static XYPlotView showRange(final SWTBotEditor editor) {
		final CorePlotEditor plot = DebriefBot.plotEditor(editor);
		return UIThreadRunnable.syncExec(() -> {
			try {
				final PlotSource source = PlotSource.fromEditor(plot);
				final XYPlotRecipe recipe = new XYPlotRecipe("range", Map.of(), "NELSON", List.of("COLLINGWOOD"));
				final XYPlotView res = (XYPlotView) DebriefBot.window().getActivePage().showView(CorePlugin.XY_PLOT,
						TITLE, IWorkbenchPage.VIEW_ACTIVATE);
				res.showPlot(TITLE, new RecipeBinder(recipe), TrackBinding.byName(recipe, source.layers()),
						source.period(), source);
				return res;
			} catch (final Exception e) {
				throw new IllegalStateException(e);
			}
		});
	}

	private static String title(final XYPlotView graph) {
		return UIThreadRunnable.syncExec(graph::getPartName);
	}

	private static void toggleFollow() {
		final SWTBotView view = DebriefBot.BOT.viewById(CorePlugin.XY_PLOT);
		view.show();
		view.toolbarToggleButton(FOLLOW).click();
	}

	private static void waitForTitle(final XYPlotView graph, final String expected) {
		DebriefBot.waitFor(() -> expected.equals(title(graph)), "the graph should be called " + expected);
	}
}
