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
package Debrief.Tools.FilterOperations;

import java.util.List;

import org.jfree.data.time.FixedMillisecond;
import org.jfree.data.time.TimeSeries;
import org.jfree.data.time.TimeSeriesCollection;

import Debrief.Wrappers.Extensions.AdditionalProvider;
import Debrief.Wrappers.Extensions.PlatformStates;
import Debrief.Wrappers.Extensions.PlatformStates.Reading;
import Debrief.Wrappers.Extensions.PlatformStates.StateKey;
import MWC.GUI.JFreeChart.ColouredDataItem;
import MWC.GenericData.HiResDate;
import MWC.GenericData.WatchableList;

/**
 * The lines of an XY plot of a state value, such as pitch (#1415). Unlike the
 * other calculations, which are worked out at the times of a track's positions,
 * these use the times of the readings, and join them with straight lines.
 */
public final class StateDataset {

	/**
	 * one line for each track that has readings in the period
	 *
	 * @param key    the value to plot
	 * @param tracks the tracks
	 * @param start  the start of the period
	 * @param end    the end of the period
	 * @return the lines, named after their tracks
	 */
	public static TimeSeriesCollection build(final StateKey key, final List<WatchableList> tracks,
			final HiResDate start, final HiResDate end) {
		final TimeSeriesCollection res = new TimeSeriesCollection();
		final long from = start.getDate().getTime();
		final long to = end.getDate().getTime();
		for (final WatchableList track : tracks) {
			if (!(track instanceof AdditionalProvider)) {
				continue;
			}
			final TimeSeries series = new TimeSeries(track.getName());
			boolean first = true;
			for (final Reading reading : PlatformStates.of((AdditionalProvider) track).readings(key)) {
				if (reading.getTime() >= from && reading.getTime() <= to) {
					series.add(new ColouredDataItem(new FixedMillisecond(reading.getTime()), reading.getValue(),
							track.getColor(), !first, null, true, true));
					first = false;
				}
			}
			if (!series.isEmpty()) {
				res.addSeries(series);
			}
		}
		return res;
	}

	/**
	 * the time of the last reading of a value, among the tracks
	 *
	 * @return the time, or null if there are none
	 */
	public static HiResDate lastReading(final StateKey key, final List<WatchableList> tracks) {
		long last = Long.MIN_VALUE;
		for (final WatchableList track : tracks) {
			if (track instanceof AdditionalProvider) {
				final List<Reading> readings = PlatformStates.of((AdditionalProvider) track).readings(key);
				if (!readings.isEmpty()) {
					last = Math.max(last, readings.get(readings.size() - 1).getTime());
				}
			}
		}
		return last == Long.MIN_VALUE ? null : new HiResDate(last);
	}

	private StateDataset() {
	}
}
