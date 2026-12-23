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

package org.mwc.cmap.xyplot.recipe;

import java.util.Objects;
import java.util.function.Supplier;

import org.eclipse.ui.IEditorPart;

import MWC.GUI.Layers;
import MWC.GenericData.TimePeriod;
import MWC.TacticalData.temporal.TimeControlPreferences;
import MWC.TacticalData.temporal.TimeProvider;

/**
 * What an XY plot needs from the plot it is showing.
 *
 * @param part        the editor, used to recognise the plot
 * @param title       the name on its tab. It changes if the plot is saved as
 *                    another file
 * @param layers      its data
 * @param time        its current time, or null if it doesn't have one
 * @param preferences its time settings, or null if it doesn't have them
 */
public record PlotSource(Object part, Supplier<String> title, Layers layers, TimeProvider time,
		TimeControlPreferences preferences) {

	/**
	 * @return the source, or null if this editor isn't a plot
	 */
	public static PlotSource fromEditor(final IEditorPart editor) {
		if (editor == null) {
			return null;
		}
		final Layers layers = editor.getAdapter(Layers.class);
		final PlotSource res = of(editor, layers);
		return res.layers() == null || res.time() == null ? null : res;
	}

	/**
	 * @param layers the data that the graph is drawn from, or null if it isn't
	 *               going to be drawn again
	 */
	public static PlotSource of(final IEditorPart editor, final Layers layers) {
		return new PlotSource(editor, editor::getTitle, layers,
				editor.getAdapter(TimeProvider.class), editor.getAdapter(TimeControlPreferences.class));
	}

	/** the present name of the plot */
	public String name() {
		return Objects.toString(title.get(), "");
	}

	/**
	 * the period that the Time Controller shows when this plot is activated. It
	 * comes from the plot, because the Time Controller may hear about the
	 * activation after we do
	 *
	 * @return the period, or null if the plot has no dated data
	 */
	public TimePeriod period() {
		if (preferences != null && preferences.getSliderStartTime() != null
				&& preferences.getSliderEndTime() != null) {
			return new TimePeriod.BaseTimePeriod(preferences.getSliderStartTime(), preferences.getSliderEndTime());
		}
		return time == null ? null : time.getPeriod();
	}
}
