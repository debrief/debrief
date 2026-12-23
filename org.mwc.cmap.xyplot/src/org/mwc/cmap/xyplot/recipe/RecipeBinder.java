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
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.Vector;

import org.jfree.data.general.AbstractSeriesDataset;

import Debrief.Tools.FilterOperations.ShowTimeVariablePlot3;
import Debrief.Tools.FilterOperations.ShowTimeVariablePlot3.CalculationHolder;
import Debrief.Tools.FilterOperations.StateDataset;
import Debrief.Tools.Tote.Calculations.StateCalc;
import Debrief.Wrappers.Track.LightweightTrackWrapper;
import MWC.GUI.Layers;
import MWC.GenericData.HiResDate;
import MWC.GenericData.TimePeriod;
import MWC.GenericData.WatchableList;

/**
 * Calculates the lines of one XY plot, from the tracks of whichever plot it is
 * showing.
 */
public final class RecipeBinder {

	private final XYPlotRecipe _recipe;

	private final CalculationHolder _holder;

	/**
	 * @param recipe what to draw
	 * @param holder the calculation of that recipe. The user can change its
	 *               settings while the graph is open
	 */
	public RecipeBinder(final XYPlotRecipe recipe, final CalculationHolder holder) {
		_recipe = recipe;
		_holder = holder;
	}

	/**
	 * @throws IllegalArgumentException if the recipe's calculation isn't known
	 */
	public RecipeBinder(final XYPlotRecipe recipe) {
		this(recipe, CalculationCatalogue.create(recipe.calcKey(), recipe.calcParams()));
	}

	/**
	 * calculate the lines
	 *
	 * @param tracks the tracks to use
	 * @param period the period to cover, or null if the plot doesn't have one
	 * @param locked whether to cover just that period. If not, it is trimmed to the
	 *               primary track, and extended to the end of the tracks so that
	 *               new data is shown as it arrives
	 */
	public PlotResult calculate(final TrackBinding tracks, final TimePeriod period, final boolean locked) {
		final String primaryName = _holder.isARelativeCalculation() ? _recipe.primaryName() : null;
		final WatchableList primary = tracks.primary();

		AbstractSeriesDataset dataset = null;
		if (period != null && !tracks.tracks().isEmpty() && (primaryName == null || primary != null)) {
			final TimePeriod toUse = locked ? period : periodFor(primary, tracks.tracks(), period);
			if (toUse.getStartDTG() != null && toUse.getEndDTG() != null) {
				if (_holder._theCalc instanceof StateCalc) {
					// state values are drawn at the times of their readings (#1415)
					dataset = stateLines((StateCalc) _holder._theCalc, tracks.tracks(), toUse, locked);
				} else {
					dataset = ShowTimeVariablePlot3.getDataSeries(primary, _holder, new Vector<>(tracks.tracks()),
							toUse.getStartDTG(), toUse.getEndDTG(), null);
				}
			}
		}

		// which ones didn't get a line?
		final Set<Object> drawn = new HashSet<>();
		if (dataset != null) {
			for (int i = 0; i < dataset.getSeriesCount(); i++) {
				drawn.add(dataset.getSeriesKey(i));
			}
		}
		final List<String> noData = new ArrayList<>();
		for (final WatchableList track : tracks.tracks()) {
			if (!(primaryName != null && track == primary) && !drawn.contains(track.getName())) {
				noData.add(track.getName());
			}
		}

		return new PlotResult(dataset, primaryName, tracks.missing(), tracks.ambiguous(), noData, locked);
	}

	/**
	 * the lines of a state value, at the times of its readings (#1415)
	 *
	 * @return the lines, or null if there are none
	 */
	private static AbstractSeriesDataset stateLines(final StateCalc state, final List<WatchableList> tracks,
			final TimePeriod period, final boolean locked) {
		HiResDate end = period.getEndDTG();
		if (!locked) {
			// readings after the last position are shown too
			final HiResDate last = StateDataset.lastReading(state.getKey(), tracks);
			if (last != null && last.greaterThan(end)) {
				end = last;
			}
		}
		final AbstractSeriesDataset lines = StateDataset.build(state.getKey(), tracks, period.getStartDTG(), end);
		// as for the other calculations, no lines is no dataset
		return lines.getSeriesCount() > 0 ? lines : null;
	}

	/** find the recipe's tracks in a plot */
	public TrackBinding findTracks(final Layers layers) {
		return TrackBinding.byName(_recipe, layers);
	}

	public CalculationHolder getCalculation() {
		return _holder;
	}

	/** what to draw, with the present settings of the calculation */
	public XYPlotRecipe getRecipe() {
		return new XYPlotRecipe(_recipe.calcKey(), CalculationCatalogue.paramsOf(_holder._theCalc),
				_recipe.primaryName(), _recipe.secondaryNames());
	}

	/**
	 * the period to draw, when the user hasn't locked it
	 */
	static TimePeriod periodFor(final WatchableList primary, final List<WatchableList> tracks,
			final TimePeriod period) {
		HiResDate start = period.getStartDTG();
		HiResDate end = period.getEndDTG();

		if (primary != null) {
			if (hasPeriod(primary)) {
				// the graph can't start before the primary track
				start = start.greaterThan(primary.getStartDTG()) ? start : primary.getStartDTG();
				end = primary.getEndDTG();
				return new TimePeriod.BaseTimePeriod(start, end);
			}
			// it's a singleton. Use the outer bounds of the other data
			final TimePeriod outer = outerPeriod(tracks);
			if (outer != null) {
				start = outer.getStartDTG();
				end = outer.getEndDTG();
			}
		}

		final HiResDate lastData = latestEnd(tracks);
		return new TimePeriod.BaseTimePeriod(start, lastData != null ? lastData : end);
	}

	private static boolean hasPeriod(final WatchableList track) {
		return track.getStartDTG() != null && track.getEndDTG() != null
				&& !track.getStartDTG().equals(track.getEndDTG());
	}

	private static HiResDate latestEnd(final List<WatchableList> tracks) {
		HiResDate res = null;
		for (final WatchableList track : tracks) {
			// ignore the time of a single point
			if (track instanceof LightweightTrackWrapper && ((LightweightTrackWrapper) track).isSinglePointTrack()) {
				continue;
			}
			final HiResDate end = track.getEndDTG();
			if (end != null && (res == null || res.lessThan(end))) {
				res = end;
			}
		}
		return res;
	}

	private static TimePeriod outerPeriod(final List<WatchableList> tracks) {
		TimePeriod res = null;
		for (final WatchableList track : tracks) {
			final HiResDate start = track.getStartDTG();
			final HiResDate end = track.getEndDTG();
			if (start != null && end != null) {
				if (res == null) {
					res = new TimePeriod.BaseTimePeriod(start, end);
				} else {
					res.extend(start);
					res.extend(end);
				}
			}
		}
		return res;
	}
}
