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
package org.mwc.debrief.core.editors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Color;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.mwc.cmap.core.PlotPreferences;
import org.mwc.cmap.core.DataTypes.Temporal.TimeControlProperties;
import org.mwc.cmap.core.DataTypes.TrackData.TrackManager;
import org.mwc.debrief.core.editors.painters.LayerPainterManager;
import org.mwc.debrief.core.editors.painters.SnailHighlighter;
import org.mwc.debrief.core.editors.painters.highlighters.SWTPlotHighlighter.RectangleHighlight;
import org.mwc.debrief.core.editors.painters.highlighters.SWTSymbolHighlighter;
import org.mwc.debrief.core.loaders.xml_handlers.StepperHandler;

import Debrief.ReaderWriter.Replay.ImportReplay;
import Debrief.ReaderWriter.Replay.RepSettings;
import Debrief.ReaderWriter.XML.GUIHandler.ComponentDetails;
import MWC.GUI.Layers;
import MWC.GenericData.Duration;
import MWC.TacticalData.temporal.TimeManager;

/**
 * the settings in a REP file reach the plot, and are kept in its DPF file (#5467)
 */
public class RepSettingsApplierTest {

	private static final String ALL = "display_mode snail\n" //
			+ "highlight_mode symbol\n" //
			+ "time_format HHmm.ss\n" //
			+ "small_step 2 seconds\n" //
			+ "large_step 3 hours\n" //
			+ "auto_step 500 millis\n" //
			+ "snail_trail_length 7 minutes\n" //
			+ "snail_link_positions false\n" //
			+ "snail_track_name true\n" //
			+ "snail_fade_points false\n" //
			+ "snail_point_size 11\n" //
			+ "snail_vector_stretch 2.5\n" //
			+ "default_highlight_color 1,2,3\n" //
			+ "default_highlight_size 13\n" //
			+ "symbol_highlight_scale huge\n" //
			+ "range_units km\n" //
			+ "narrative_time_format mm:ss.SSS\n";

	private static RepSettings read(final String settings) {
		final ImportReplay importer = new ImportReplay(runnable -> {
		});
		importer.setPlotSettings(new RepSettings());
		final String text = settings.replaceAll("(?m)^(?=.)", ";;DEBRIEF_SETTING: ");
		importer.importThis("test.rep", new ByteArrayInputStream(text.getBytes(StandardCharsets.UTF_8)),
				new Layers());
		assertTrue(importer.getImportProblems().isEmpty(), importer.getImportProblems().getProblems().toString());
		return importer.takeLoadedSettings();
	}

	/** everything that the settings can change */
	private static String describe(final LayerPainterManager painters, final TimeControlProperties time) {
		final List<Object> res = new ArrayList<>();
		res.add(painters.getCurrentPainter().getName());
		res.add(painters.getCurrentHighlighter().getName());
		final SnailHighlighter snail = snail(painters);
		res.add(snail.getSnailProperties().getTrailLength());
		res.add(snail.getSnailProperties().getLinkPositions());
		res.add(snail.getSnailProperties().getPlotTrackName());
		res.add(snail.getSnailProperties().getFadePoints());
		res.add(snail.getSnailProperties().getPointSize().getCurrent());
		res.add(snail.getSnailProperties().getVectorStretch());
		res.add(snail.getVectorStretch());
		res.add(rectangle(painters).getColor());
		res.add(rectangle(painters).getSize().getCurrent());
		res.add(symbol(painters).getScale());
		res.add(time.getDTGFormat());
		res.add(time.getSmallStep());
		res.add(time.getLargeStep());
		res.add(time.getAutoInterval());
		return res.toString();
	}

	private static SnailHighlighter snail(final LayerPainterManager painters) {
		return (SnailHighlighter) painters.getPainterList()[1];
	}

	private static RectangleHighlight rectangle(final LayerPainterManager painters) {
		return (RectangleHighlight) painters.getHighlighterList()[0];
	}

	private static SWTSymbolHighlighter symbol(final LayerPainterManager painters) {
		return (SWTSymbolHighlighter) painters.getHighlighterList()[1];
	}

	private final LayerPainterManager _painters = new LayerPainterManager(new TrackManager(new Layers()));
	private final TimeControlProperties _time = new TimeControlProperties();
	private final PlotPreferences _preferences = new PlotPreferences();

	@Test
	void eachSettingIsApplied() {
		RepSettingsApplier.apply(read(ALL), _painters, _time, _preferences);

		assertEquals("Snail", _painters.getCurrentPainter().getName());
		assertEquals(symbol(_painters), _painters.getCurrentHighlighter());
		assertEquals("HHmm.ss", _time.getDTGFormat());
		assertEquals(new Duration(2, Duration.SECONDS), _time.getSmallStep());
		assertEquals(new Duration(3, Duration.HOURS), _time.getLargeStep());
		assertEquals(500, _time.getAutoInterval().getMillis());
		assertEquals(new Duration(7, Duration.MINUTES), snail(_painters).getSnailProperties().getTrailLength());
		assertFalse(snail(_painters).getSnailProperties().getLinkPositions());
		assertTrue(snail(_painters).getSnailProperties().getPlotTrackName());
		assertFalse(snail(_painters).getSnailProperties().getFadePoints());
		assertEquals(11, snail(_painters).getSnailProperties().getPointSize().getCurrent());
		assertEquals(2.5, snail(_painters).getVectorStretch());
		assertEquals(2.5, snail(_painters).getSnailProperties().getVectorStretch());
		assertEquals(new Color(1, 2, 3), rectangle(_painters).getColor());
		assertEquals(13, rectangle(_painters).getSize().getCurrent());
		assertEquals(4d, symbol(_painters).getScale());
		assertEquals("km", _preferences.getRangeUnits());
		assertEquals("mm:ss.SSS", _preferences.getNarrativeFormat());
	}

	@Test
	void theModesAreTheRightOnes() {
		final String[] modes = { "default", "symbol", "range_rings", "off" };
		final String[] names = { "Default Highlight", "Symbol Highlight", "Range Ring Highlight", "Highlight off" };
		for (int i = 0; i < modes.length; i++) {
			RepSettingsApplier.apply(read("highlight_mode " + modes[i]), _painters, _time, _preferences);
			assertEquals(names[i], _painters.getCurrentHighlighter().getName());
		}
		RepSettingsApplier.apply(read("display_mode snail"), _painters, _time, _preferences);
		RepSettingsApplier.apply(read("display_mode normal"), _painters, _time, _preferences);
		assertEquals("Normal", _painters.getCurrentPainter().getName());
	}

	@Test
	void othersAreLeftAlone() {
		RepSettingsApplier.apply(read(ALL), _painters, _time, _preferences);
		final String before = describe(_painters, _time);
		RepSettingsApplier.apply(read("import_mode DR"), _painters, _time, _preferences);
		assertEquals(before, describe(_painters, _time));
	}

	@Test
	void listenersHear() {
		final List<String> heard = new ArrayList<>();
		_painters.addPropertyChangeListener(evt -> heard.add(evt.getPropertyName()));
		_time.addPropertyChangeListener(evt -> heard.add(evt.getPropertyName()));
		_preferences.addPropertyChangeListener(evt -> heard.add(evt.getPropertyName()));
		RepSettingsApplier.apply(read("display_mode snail\ntime_format mm:ss.SSS\nrange_units m"), _painters, _time, _preferences);
		assertEquals(List.of("Changed", TimeControlProperties.DTG_FORMAT_ID, PlotPreferences.RANGE_UNITS), heard);
	}

	@Test
	void keptInTheDpfFile() {
		RepSettingsApplier.apply(read(ALL), _painters, _time, _preferences);
		final StepperHandler handler = new StepperHandler();
		final ComponentDetails details = handler.exportThis(_time, _painters, new TimeManager(), null);

		final LayerPainterManager painters = new LayerPainterManager(new TrackManager(new Layers()));
		final TimeControlProperties time = new TimeControlProperties();
		handler.makeThis(details, time, painters, new TimeManager());
		assertEquals(describe(_painters, _time), describe(painters, time));
	}

	@Test
	void olderDpfFilesHaveNoSymbolScale() {
		final StepperHandler handler = new StepperHandler();
		final ComponentDetails details = handler.exportThis(_time, _painters, new TimeManager(), null);
		assertEquals("2.5", details.properties.remove("SymbolHighlight_Scale").replaceAll("0+$", ""),
				"the default scale");
		symbol(_painters).setScale(1.25);
		handler.makeThis(details, _time, _painters, new TimeManager());
		assertEquals(1.25, symbol(_painters).getScale());
		assertNull(details.properties.get("SymbolHighlight_Scale"));
	}
}
