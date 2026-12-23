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

import java.awt.Color;
import java.util.Arrays;

import org.mwc.cmap.core.PlotPreferences;
import org.mwc.cmap.core.DataTypes.Temporal.TimeControlProperties;
import org.mwc.debrief.core.editors.painters.LayerPainterManager;
import org.mwc.debrief.core.editors.painters.SnailHighlighter;
import org.mwc.debrief.core.editors.painters.TemporalLayerPainter;
import org.mwc.debrief.core.editors.painters.highlighters.SWTPlotHighlighter;
import org.mwc.debrief.core.editors.painters.highlighters.SWTPlotHighlighter.RectangleHighlight;
import org.mwc.debrief.core.editors.painters.highlighters.SWTSymbolHighlighter;
import org.mwc.debrief.core.editors.painters.snail.SnailDrawSWTFix;

import Debrief.ReaderWriter.Replay.RepSettings;
import Debrief.ReaderWriter.Replay.RepSettings.Setting;
import MWC.GUI.Properties.DateFormatPropertyEditor;
import MWC.GenericData.Duration;

/**
 * applies the display settings from a REP file to a plot (#5467). Settings that
 * aren't in the file are left as they are.
 */
final class RepSettingsApplier {

	private static void applyDisplayMode(final String mode, final LayerPainterManager painters) {
		for (final TemporalLayerPainter painter : painters.getPainterList()) {
			if (painter.getName().equalsIgnoreCase(mode)) {
				painters.setCurrentPainter(painter);
			}
		}
	}

	private static void applyHighlighters(final RepSettings settings, final LayerPainterManager painters) {
		// these are in the order that LayerPainterManager gives them
		final int mode = Arrays.asList("default", "symbol", "range_rings", "off")
				.indexOf(settings.get(Setting.HIGHLIGHT_MODE));
		final SWTPlotHighlighter[] highlighters = painters.getHighlighterList();
		if (mode >= 0) {
			painters.setCurrentHighlighter(highlighters[mode]);
		}

		for (final SWTPlotHighlighter highlighter : highlighters) {
			if (highlighter instanceof RectangleHighlight) {
				final RectangleHighlight rectangle = (RectangleHighlight) highlighter;
				final Color color = (Color) settings.get(Setting.DEFAULT_HIGHLIGHT_COLOR);
				if (color != null) {
					rectangle.setColor(color);
				}
				final Integer size = (Integer) settings.get(Setting.DEFAULT_HIGHLIGHT_SIZE);
				if (size != null) {
					rectangle.setRawSize(size);
				}
			} else if (highlighter instanceof SWTSymbolHighlighter) {
				final Double scale = (Double) settings.get(Setting.SYMBOL_HIGHLIGHT_SCALE);
				if (scale != null) {
					((SWTSymbolHighlighter) highlighter).setScale(scale);
				}
			}
		}
	}

	private static void applySnail(final RepSettings settings, final SnailHighlighter painter) {
		final SnailDrawSWTFix snail = painter.getSnailProperties();
		final Duration trail = (Duration) settings.get(Setting.SNAIL_TRAIL_LENGTH);
		if (trail != null) {
			snail.setTrailLength(trail);
		}
		final Boolean link = (Boolean) settings.get(Setting.SNAIL_LINK_POSITIONS);
		if (link != null) {
			snail.setLinkPositions(link);
		}
		final Boolean name = (Boolean) settings.get(Setting.SNAIL_TRACK_NAME);
		if (name != null) {
			snail.setPlotTrackName(name);
		}
		final Boolean fade = (Boolean) settings.get(Setting.SNAIL_FADE_POINTS);
		if (fade != null) {
			snail.setFadePoints(fade);
		}
		final Integer size = (Integer) settings.get(Setting.SNAIL_POINT_SIZE);
		if (size != null) {
			snail.setPointSize(size);
		}
		final Double stretch = (Double) settings.get(Setting.SNAIL_VECTOR_STRETCH);
		if (stretch != null) {
			painter.setVectorStretch(stretch);
			snail.setVectorStretch(stretch);
		}
	}

	private static void applyTime(final RepSettings settings, final TimeControlProperties time) {
		// use setPropertyValue, since the plain setters don't tell the Time Controller
		final Object format = settings.get(Setting.TIME_FORMAT);
		if (format != null) {
			time.setPropertyValue(TimeControlProperties.DTG_FORMAT_ID,
					Arrays.asList(DateFormatPropertyEditor.getTagList()).indexOf(format));
		}
		setStep(settings, Setting.SMALL_STEP, time, TimeControlProperties.SMALL_STEP_ID);
		setStep(settings, Setting.LARGE_STEP, time, TimeControlProperties.LARGE_STEP_ID);
		setStep(settings, Setting.AUTO_STEP, time, TimeControlProperties.STEP_INTERVAL_ID);
	}

	private static void setStep(final RepSettings settings, final Setting setting, final TimeControlProperties time,
			final String property) {
		final Object step = settings.get(setting);
		if (step != null) {
			time.setPropertyValue(property, step);
		}
	}

	/**
	 * put the settings into effect. Call it from the UI thread, since the Time
	 * Controller hears about the changes
	 */
	static void apply(final RepSettings settings, final LayerPainterManager painters, final TimeControlProperties time,
			final PlotPreferences preferences) {
		applyDisplayMode((String) settings.get(Setting.DISPLAY_MODE), painters);
		applyHighlighters(settings, painters);
		for (final TemporalLayerPainter painter : painters.getPainterList()) {
			if (painter instanceof SnailHighlighter) {
				applySnail(settings, (SnailHighlighter) painter);
			}
		}
		applyTime(settings, time);

		final String units = (String) settings.get(Setting.RANGE_UNITS);
		if (units != null) {
			preferences.setRangeUnits(units);
		}
		final String narrativeFormat = (String) settings.get(Setting.NARRATIVE_TIME_FORMAT);
		if (narrativeFormat != null) {
			preferences.setNarrativeFormat(narrativeFormat);
		}
	}

	private RepSettingsApplier() {
	}
}
