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

import java.util.ArrayList;
import java.util.List;

import org.jfree.data.general.AbstractSeriesDataset;

/**
 * The lines calculated for an XY plot, and what couldn't be drawn.
 *
 * @param dataset   the lines, or null if there aren't any
 * @param primary   the name of the primary track, or null if there isn't one
 * @param missing   the tracks that the plot doesn't hold
 * @param ambiguous the names that match more than one item
 * @param noData    the tracks that the plot holds, but that have no values in
 *                  the period
 * @param locked    whether the period was chosen by the user
 */
public record PlotResult(AbstractSeriesDataset dataset, String primary, List<String> missing, List<String> ambiguous,
		List<String> noData, boolean locked) {

	/**
	 * what the user needs to know about lines that aren't there
	 *
	 * @param plotName the plot that the data comes from
	 * @return the message, or an empty string if nothing is missing
	 */
	public String describeGaps(final String plotName) {
		final List<String> res = new ArrayList<>();
		if (!missing.isEmpty()) {
			res.add("No " + list(missing) + " in " + plotName);
		}
		if (!ambiguous.isEmpty()) {
			res.add("More than one item named " + list(ambiguous) + " in " + plotName);
		}
		final boolean primaryFound = primary == null || !missing.contains(primary) && !ambiguous.contains(primary);
		if (primaryFound && !noData.isEmpty()) {
			final String period = locked ? " in the locked period" : " in " + plotName;
			res.add(dataset == null ? "No data" + period : "No data for " + String.join(", ", noData) + period);
		}
		return String.join(". ", res);
	}

	private String list(final List<String> names) {
		final List<String> res = new ArrayList<>();
		for (final String name : names) {
			res.add(name.equals(primary) ? name + " (the primary track)" : name);
		}
		return String.join(", ", res);
	}
}
