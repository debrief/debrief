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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import org.junit.jupiter.api.Assertions;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.awt.Color;
import java.util.List;
import java.util.Map;
import java.util.Vector;

import org.jfree.data.general.AbstractSeriesDataset;
import org.jfree.data.time.TimeSeries;
import org.jfree.data.time.TimeSeriesCollection;
import org.junit.jupiter.api.Test;

import Debrief.Tools.FilterOperations.ShowTimeVariablePlot3;
import Debrief.Tools.FilterOperations.ShowTimeVariablePlot3.CalculationHolder;
import Debrief.Tools.Tote.Calculations.dopplerCalc;
import Debrief.Tools.Tote.Calculations.rangeCalc;
import Debrief.Wrappers.FixWrapper;
import Debrief.Wrappers.LabelWrapper;
import Debrief.Wrappers.TrackWrapper;
import Debrief.Wrappers.Extensions.PlatformStates;
import Debrief.Wrappers.Extensions.PlatformStates.Reading;
import Debrief.Wrappers.Extensions.PlatformStates.StateKey;
import MWC.GUI.BaseLayer;
import MWC.GUI.Layers;
import MWC.GenericData.HiResDate;
import MWC.GenericData.TimePeriod;
import MWC.GenericData.WatchableList;
import MWC.GenericData.WorldLocation;
import MWC.TacticalData.Fix;

public final class RecipeBinderTest {

	private static final long MINUTE = 60_000L;
	private static final long T0 = 818_744_400_000L;

	private static final TimePeriod WHOLE = period(0, 60);

	private static TimePeriod period(final int startMins, final int endMins) {
		return new TimePeriod.BaseTimePeriod(new HiResDate(T0 + startMins * MINUTE),
				new HiResDate(T0 + endMins * MINUTE));
	}

	/** a track with a turn, so that no measure stays the same */
	private static TrackWrapper track(final String name, final double lat, final double speedKts, final int startMins,
			final int endMins) {
		final TrackWrapper res = new TrackWrapper();
		res.setName(name);
		res.setColor(Color.red);
		for (int i = startMins; i <= endMins; i++) {
			final double course = Math.toRadians((lat * 100 + i * 7) % 360);
			res.addFix(new FixWrapper(new Fix(new HiResDate(T0 + i * MINUTE),
					new WorldLocation(lat + i * 0.001 * speedKts, i * 0.002, i), course, speedKts * (1 + i * 0.01))));
		}
		return res;
	}

	private static Layers plot(final MWC.GUI.Layer... items) {
		final Layers res = new Layers();
		for (final MWC.GUI.Layer item : items) {
			res.addThisLayer(item);
		}
		return res;
	}

	private static XYPlotRecipe range(final String primary, final String... others) {
		return new XYPlotRecipe("range", Map.of("units", "m"), primary, List.of(others));
	}

	private static PlotResult draw(final XYPlotRecipe recipe, final Layers plot, final TimePeriod period,
			final boolean locked) {
		final RecipeBinder binder = new RecipeBinder(recipe);
		return binder.calculate(binder.findTracks(plot), period, locked);
	}

	private static void assertSameLines(final AbstractSeriesDataset expected, final AbstractSeriesDataset actual,
			final String message) {
		final TimeSeriesCollection e = (TimeSeriesCollection) expected;
		final TimeSeriesCollection a = (TimeSeriesCollection) actual;
		assertEquals(e.getSeriesCount(), a.getSeriesCount(), message + ": lines");
		for (int i = 0; i < e.getSeriesCount(); i++) {
			final TimeSeries es = e.getSeries(i);
			final TimeSeries as = a.getSeries(i);
			assertEquals(es.getKey(), as.getKey(), message + ": name");
			assertEquals(es.getItemCount(), as.getItemCount(), message + ": points");
			for (int j = 0; j < es.getItemCount(); j++) {
				assertEquals(es.getTimePeriod(j), as.getTimePeriod(j), message + ": time");
				assertEquals(es.getValue(j).doubleValue(), as.getValue(j).doubleValue(), 0d, message + ": value");
			}
		}
	}

	/** for every calculation, going by name gives what the tracks themselves give */
	@Test
	public void testSameLinesAsFromTheTracks() {
		final TrackWrapper primary = track("NELSON", 1, 6, 5, 50);
		final TrackWrapper second = track("COLLINGWOOD", 2, 9, 0, 60);
		final TrackWrapper third = track("AGAMEMNON", 3, 4, 10, 55);
		final Layers run2 = plot(third, second, primary);

		for (final String key : CalculationCatalogue.keys()) {
			final CalculationHolder calc = CalculationCatalogue.create(key, Map.of());
			final boolean relative = calc.isARelativeCalculation();
			final XYPlotRecipe recipe = new XYPlotRecipe(key, CalculationCatalogue.paramsOf(calc._theCalc),
					relative ? "NELSON" : null,
					relative ? List.of("COLLINGWOOD", "AGAMEMNON") : List.of("NELSON", "COLLINGWOOD", "AGAMEMNON"));
			final Vector<WatchableList> tracks = new Vector<>(List.of(primary, second, third));

			// a graph starts with the period, and runs to the end of the data
			final AbstractSeriesDataset expected = ShowTimeVariablePlot3.getDataSeries(relative ? primary : null, calc,
					tracks, new HiResDate(T0 + 20 * MINUTE), new HiResDate(T0 + (relative ? 50 : 60) * MINUTE), null);
			assertNotNull(expected, key);
			final PlotResult result = draw(recipe, run2, period(20, 40), false);
			assertSameLines(expected, result.dataset(), key);
			assertEquals("", result.describeGaps("run_02.rep"), key);
		}
	}

	/** a hidden track is left out, as its hidden positions are */
	@Test
	public void testHiddenTrackIsLeftOut() {
		final TrackWrapper primary = track("NELSON", 1, 6, 0, 60);
		final TrackWrapper second = track("COLLINGWOOD", 2, 9, 0, 60);
		final CalculationHolder calc = CalculationCatalogue.create("range", Map.of());
		final Vector<WatchableList> tracks = new Vector<>(List.of(primary, second));
		final HiResDate start = new HiResDate(T0);
		final HiResDate end = new HiResDate(T0 + 60 * MINUTE);

		final TimeSeriesCollection shown = (TimeSeriesCollection) ShowTimeVariablePlot3.getDataSeries(primary, calc,
				tracks, start, end, null);
		assertEquals(1, shown.getSeriesCount(), "visible track drawn");

		second.setVisible(false);
		// no lines at all gives no dataset, as when every position is hidden
		assertNull(ShowTimeVariablePlot3.getDataSeries(primary, calc, tracks, start, end, null),
				"hidden track left out");
	}

	/** a state value is drawn at its readings' times, from a saved recipe (#1415) */
	@Test
	public void testStateValue() {
		final StateKey pitch = new StateKey("pitch", "degs");
		final TrackWrapper nelson = track("NELSON", 1, 6, 0, 60);
		// a reading between positions, and one after the last position
		PlatformStates.of(nelson).merge(pitch,
				List.of(new Reading(T0 + 10 * MINUTE + 30_000, -2.5), new Reading(T0 + 70 * MINUTE, 1.5)));
		final TrackWrapper other = track("COLLINGWOOD", 2, 9, 0, 60);
		final Layers plot = plot(nelson, other);

		final List<String> offered = CalculationCatalogue.stateKeys(List.of(nelson, other));
		assertEquals(List.of(pitch.toId()), offered);
		final XYPlotRecipe recipe = new XYPlotRecipe(offered.get(0), Map.of(), null, List.of("NELSON", "COLLINGWOOD"));
		final RecipeBinder binder = new RecipeBinder(recipe);
		assertEquals("pitch (degs)", binder.getCalculation().toString());
		assertFalse(binder.getCalculation().isARelativeCalculation());

		final PlotResult result = draw(recipe, plot, WHOLE, false);
		final TimeSeries line = ((TimeSeriesCollection) result.dataset()).getSeries(0);
		assertEquals("NELSON", line.getKey());
		assertEquals(2, line.getItemCount(), "both readings, the second after the last position");
		assertEquals(T0 + 10 * MINUTE + 30_000, line.getTimePeriod(0).getFirstMillisecond());
		assertEquals(-2.5, line.getValue(0).doubleValue());
		assertEquals(List.of("COLLINGWOOD"), result.noData(), "no pitch for COLLINGWOOD");

		final PlotResult locked = draw(recipe, plot, period(0, 60), true);
		assertEquals(1, ((TimeSeriesCollection) locked.dataset()).getItemCount(0), "just the locked period");
	}

	@Test
	public void testPeriodIsTrimmedToThePrimary() {
		final Layers plot = plot(track("NELSON", 1, 6, 5, 50), track("COLLINGWOOD", 2, 9, 0, 60));
		final TimeSeries line = ((TimeSeriesCollection) draw(range("NELSON", "COLLINGWOOD"), plot, WHOLE, false)
				.dataset()).getSeries(0);
		assertEquals(T0 + 5 * MINUTE, line.getTimePeriod(0).getFirstMillisecond(), "start");
		assertEquals(T0 + 50 * MINUTE, line.getTimePeriod(line.getItemCount() - 1).getFirstMillisecond(), "end");
	}

	@Test
	public void testLockedPeriodIsKept() {
		final Layers plot = plot(track("NELSON", 1, 6, 0, 60), track("COLLINGWOOD", 2, 9, 0, 60));
		final PlotResult result = draw(range("NELSON", "COLLINGWOOD"), plot, period(20, 30), true);
		assertEquals(11, ((TimeSeriesCollection) result.dataset()).getItemCount(0), "just those minutes");

		final PlotResult outside = draw(range("NELSON", "COLLINGWOOD"), plot, period(100, 130), true);
		assertNull(outside.dataset(), "no lines");
		assertEquals("No data in the locked period", outside.describeGaps("run_07.rep"));
	}

	@Test
	public void testMissingTrack() {
		final Layers plot = plot(track("NELSON", 1, 6, 0, 60), track("AGAMEMNON", 3, 4, 0, 60));
		final PlotResult result = draw(range("NELSON", "COLLINGWOOD", "AGAMEMNON"), plot, WHOLE, false);
		assertEquals(1, result.dataset().getSeriesCount(), "the other line is there");
		assertEquals("No COLLINGWOOD in run_07.rep", result.describeGaps("run_07.rep"));
	}

	@Test
	public void testMissingPrimary() {
		final Layers plot = plot(track("COLLINGWOOD", 2, 9, 0, 60));
		final PlotResult result = draw(range("NELSON", "COLLINGWOOD"), plot, WHOLE, false);
		assertNull(result.dataset(), "no lines");
		assertEquals("No NELSON (the primary track) in run_07.rep", result.describeGaps("run_07.rep"));
	}

	@Test
	public void testCaseMatters() {
		final Layers plot = plot(track("Nelson", 1, 6, 0, 60), track("COLLINGWOOD", 2, 9, 0, 60));
		final PlotResult result = draw(range("NELSON", "COLLINGWOOD"), plot, WHOLE, false);
		assertNull(result.dataset(), "no lines");
		assertEquals(List.of("NELSON"), result.missing());
	}

	@Test
	public void testPlotWithNoDates() {
		final PlotResult empty = draw(range("NELSON", "COLLINGWOOD"), plot(), null, false);
		assertNull(empty.dataset(), "no lines");
		assertEquals("No NELSON (the primary track), COLLINGWOOD in new.dpf", empty.describeGaps("new.dpf"));

		final Layers plot = plot(track("NELSON", 1, 6, 0, 60), track("COLLINGWOOD", 2, 9, 0, 60));
		final PlotResult noPeriod = draw(range("NELSON", "COLLINGWOOD"), plot, null, false);
		assertNull(noPeriod.dataset(), "no lines");
		assertEquals("No data in new.dpf", noPeriod.describeGaps("new.dpf"));
	}

	/** a track that's there, but not at the same time, mustn't vanish silently */
	@Test
	public void testTrackWithNoDataInThePeriod() {
		final Layers plot = plot(track("NELSON", 1, 6, 30, 60), track("COLLINGWOOD", 2, 9, 0, 10),
				track("AGAMEMNON", 3, 4, 0, 60));
		final PlotResult result = draw(range("NELSON", "COLLINGWOOD", "AGAMEMNON"), plot, WHOLE, false);
		assertEquals(1, result.dataset().getSeriesCount(), "lines");
		assertEquals("No data for COLLINGWOOD in run_07.rep", result.describeGaps("run_07.rep"));
	}

	@Test
	public void testTopLevelItemWins() {
		final TrackWrapper top = track("NELSON", 1, 6, 0, 60);
		final BaseLayer folder = new BaseLayer();
		folder.setName("Others");
		folder.add(track("NELSON", 5, 6, 0, 60));
		final TrackBinding found = TrackBinding.byName(range(null, "NELSON"), plot(folder, top));
		assertEquals(1, found.tracks().size(), "tracks");
		Assertions.assertSame(top, found.tracks().get(0));
	}

	@Test
	public void testSameNameTwice() {
		final BaseLayer folder = new BaseLayer();
		folder.setName("Labels");
		folder.add(label("Datum"));
		final BaseLayer other = new BaseLayer();
		other.setName("Other labels");
		other.add(label("Datum"));
		other.add(label("Buoy"));
		final Layers plot = plot(folder, other, track("NELSON", 1, 6, 0, 60));

		final PlotResult result = draw(range("NELSON", "Datum", "Buoy"), plot, WHOLE, false);
		assertEquals(List.of("Datum"), result.ambiguous());
		assertEquals(1, result.dataset().getSeriesCount(), "the other line is there");
		assertEquals("More than one item named Datum in run_07.rep", result.describeGaps("run_07.rep"));
	}

	private static LabelWrapper label(final String name) {
		return new LabelWrapper(name, new WorldLocation(1, 1, 0), Color.blue);
	}

	/** (Layers.findLayer skips these) */
	@Test
	public void testLargeLayer() {
		final BaseLayer folder = new BaseLayer();
		folder.setName("Labels");
		for (int i = 0; i < 1500; i++) {
			folder.add(label("Label " + i));
		}
		final TrackBinding found = TrackBinding.byName(range(null, "Label 1400"), plot(folder));
		assertEquals(List.of(), found.missing());
	}

	@Test
	public void testEachGraphHasItsOwnSettings() {
		final dopplerCalc first = (dopplerCalc) CalculationCatalogue
				.create("doppler", Map.of("fNought", "300.5", "speedOfSoundKts", "2900.0"))._theCalc;
		final dopplerCalc second = (dopplerCalc) CalculationCatalogue.create("doppler", Map.of())._theCalc;
		assertEquals(300.5, first.getFNought(), 0d);
		assertEquals(2900, first.getSpeedOfSound(), 0d);
		assertFalse(first.getFNought() == second.getFNought(), "the second has the default");
		assertEquals("km", ((rangeCalc) CalculationCatalogue.create("range", Map.of("units", "km"))._theCalc).getUnits());
		assertThrows(IllegalArgumentException.class, () -> CalculationCatalogue.create("no such thing", Map.of()));
	}

	/** the settings can change while the graph is open, so read them back */
	@Test
	public void testRecipeHasPresentSettings() {
		final RecipeBinder binder = new RecipeBinder(
				new XYPlotRecipe("courseRate", Map.of(), null, List.of("NELSON")));
		((MWC.Tools.Tote.TimeWindowRateCalculation) binder.getCalculation()._theCalc).setWindowSizeMillis(12_000);
		final RecipeBinder copy = new RecipeBinder(binder.getRecipe());
		assertEquals(12_000, ((MWC.Tools.Tote.TimeWindowRateCalculation) copy.getCalculation()._theCalc)
				.getWindowSizeMillis());
	}
}
