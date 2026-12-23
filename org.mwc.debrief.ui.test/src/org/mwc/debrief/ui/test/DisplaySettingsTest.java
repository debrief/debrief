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
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.util.HashMap;
import java.util.Map;

import org.eclipse.jface.action.ActionContributionItem;
import org.eclipse.jface.action.IAction;
import org.eclipse.jface.action.IContributionItem;
import org.eclipse.jface.action.IMenuManager;
import org.eclipse.jface.action.MenuManager;
import org.eclipse.swtbot.eclipse.finder.widgets.SWTBotEditor;
import org.eclipse.swtbot.eclipse.finder.widgets.SWTBotView;
import org.eclipse.swtbot.swt.finder.finders.UIThreadRunnable;
import org.eclipse.swtbot.swt.finder.junit5.SWTBotJunit5Extension;
import org.eclipse.ui.IViewPart;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mwc.cmap.core.CorePlugin;

import Debrief.ReaderWriter.Replay.ImportReplay;
import MWC.GUI.Properties.UnitsPropertyEditor;

/**
 * Dropping display_settings.rep on a plot changes that plot, but not another
 * plot or the analyst's preferences, and the views follow the active plot
 * (#5467).
 */
@ExtendWith(SWTBotJunit5Extension.class)
public class DisplaySettingsTest {

	@BeforeAll
	static void prepareWorkbench() throws Exception {
		DebriefBot.prepareWorkbench();
	}

	/** the ticked item in one of a view's menus */
	private static String ticked(final SWTBotView view, final String menu) {
		return UIThreadRunnable.syncExec(() -> {
			for (final IContributionItem item : menu(view, menu).getItems()) {
				if (item instanceof ActionContributionItem && ((ActionContributionItem) item).getAction().isChecked()) {
					return ((ActionContributionItem) item).getAction().getText();
				}
			}
			return "nothing";
		});
	}

	/** choose an item from one of a view's menus, as a click on a radio item does */
	private static void choose(final SWTBotView view, final String menu, final String name) {
		UIThreadRunnable.syncExec(() -> {
			for (final IContributionItem item : menu(view, menu).getItems()) {
				final IAction action = ((ActionContributionItem) item).getAction();
				if (name.equals(action.getText())) {
					action.setChecked(true);
					action.run();
				}
			}
		});
	}

	private static IMenuManager menu(final SWTBotView view, final String menu) {
		final IViewPart part = (IViewPart) view.getReference().getPart(false);
		for (final IContributionItem item : part.getViewSite().getActionBars().getMenuManager().getItems()) {
			if (item instanceof MenuManager && menu.equals(((MenuManager) item).getMenuText())) {
				return (IMenuManager) item;
			}
		}
		throw new IllegalStateException("No menu: " + menu);
	}

	private static String rangeUnits() {
		return UIThreadRunnable
				.syncExec(() -> CorePlugin.getToolParent().getProperty(UnitsPropertyEditor.UNITS_PROPERTY));
	}

	/** the preferences that the settings take the place of */
	private static Map<String, String> preferences() {
		final Map<String, String> res = new HashMap<>();
		for (final String name : new String[] { UnitsPropertyEditor.UNITS_PROPERTY, ImportReplay.TRACK_IMPORT_MODE,
				ImportReplay.RESAMPLE_FREQUENCY }) {
			res.put(name, CorePlugin.getDefault().getPreferenceStore().getString(name));
		}
		return res;
	}

	private static void waitForTick(final SWTBotView view, final String menu, final String expected) {
		DebriefBot.waitFor(() -> expected.equals(ticked(view, menu)), expected + " wasn't ticked in " + menu);
	}

	/** make this plot the active one */
	private static void show(final SWTBotEditor editor) {
		editor.show();
		DebriefBot.settle();
	}

	@AfterEach
	void closeEditors() {
		DebriefBot.closeAllEditors();
	}

	@Test
	void settingsApplyToOnePlot() throws Exception {
		final Map<String, String> preferences = preferences();
		final String usualUnits = preferences.get(UnitsPropertyEditor.UNITS_PROPERTY);
		final SWTBotView time = DebriefBot.showView(CorePlugin.TIME_CONTROLLER);
		final SWTBotView narratives = DebriefBot.showView(CorePlugin.BULK_NARRATIVE_VIEWER);
		final SWTBotEditor other = DebriefBot.openSample("boat1t.dpf");
		final SWTBotEditor plot = DebriefBot.openSample("sample.dpf");
		final String usualFormat = ticked(narratives, "DTG Format");
		waitForTick(time, "Display Mode", "Normal");
		assertFalse("km".equals(rangeUnits()), "the settings will change the units");

		DebriefBot.dropOnPlot(plot, "display_settings.rep");
		waitForTick(time, "Display Mode", "Snail");
		waitForTick(time, "DTG Format", "yy/MM/dd HH:mm:ss");
		assertEquals("ddHHmm", ticked(narratives, "DTG Format"));
		assertEquals("km", rangeUnits());

		// the plot's own narrative format can be changed
		choose(narratives, "DTG Format", "mm:ss.SSS");
		assertEquals("mm:ss.SSS", ticked(narratives, "DTG Format"));

		show(other);
		waitForTick(time, "Display Mode", "Normal");
		assertEquals(usualFormat, ticked(narratives, "DTG Format"));
		assertEquals(usualUnits, rangeUnits());

		show(plot);
		waitForTick(time, "Display Mode", "Snail");
		assertEquals("mm:ss.SSS", ticked(narratives, "DTG Format"));
		assertEquals("km", rangeUnits());

		assertEquals(preferences, preferences(), "the preferences are as they were");
	}

	/** every item of the Narrative Viewer's menu used to give HHmm.ss */
	@Test
	void narrativeFormatIsTheOneChosen() throws Exception {
		DebriefBot.openSample("sample.dpf");
		final SWTBotView narratives = DebriefBot.showView(CorePlugin.BULK_NARRATIVE_VIEWER);
		final String usualFormat = ticked(narratives, "DTG Format");
		choose(narratives, "DTG Format", "HHmm");
		assertEquals("HHmm", ticked(narratives, "DTG Format"));
		choose(narratives, "DTG Format", usualFormat);
		assertEquals(usualFormat, ticked(narratives, "DTG Format"));
	}
}
