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

package Debrief.ReaderWriter.GeoPDF;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import Debrief.ReaderWriter.GeoPDF.AbstractGeoPDFBuilder.GeoPDFConfiguration;
import Debrief.ReaderWriter.GeoPDF.GeoPDF.GeoPDFLayer;
import Debrief.ReaderWriter.GeoPDF.GeoPDF.GeoPDFLayerTrack;
import Debrief.ReaderWriter.GeoPDF.GeoPDF.GeoPDFLayerVector;
import Debrief.Wrappers.FixWrapper;
import Debrief.Wrappers.TrackWrapper;
import MWC.GUI.Layers;
import MWC.GenericData.HiResDate;
import MWC.GenericData.TimePeriod;
import MWC.GenericData.WorldLocation;
import MWC.TacticalData.Fix;

/**
 * hidden tracks and hidden fixes are left out of a GeoPDF export (#4992, #4996)
 */
public class GeoPDFSegmentedBuilderTest {

	private static final long MINUTE = 60 * 1000L;

	/** a track with one fix a minute, from the given minute */
	private static TrackWrapper track(final String name, final int firstMinute, final int count) {
		final TrackWrapper track = new TrackWrapper();
		track.setName(name);
		for (int i = 0; i < count; i++) {
			final long millis = (firstMinute + i) * MINUTE;
			final FixWrapper fix = new FixWrapper(
					new Fix(new HiResDate(millis), new WorldLocation(50 + i * 0.01, -1 + i * 0.01, 0), 0.5, 3));
			fix.setSymbolShowing(true);
			fix.setLabelShowing(true);
			track.addFix(fix);
		}
		return track;
	}

	private static void hide(final TrackWrapper track, final int... indices) {
		final FixWrapper[] fixes = track.getFixes();
		for (final int i : indices) {
			fixes[i].setVisible(false);
		}
	}

	/** the vector names in the track's non-interactive (whole-track) layer */
	private static List<String> vectorNames(final GeoPDF geoPdf, final String trackName) {
		final List<String> res = new ArrayList<>();
		for (final GeoPDFLayer layer : geoPdf.getPages().get(0).getLayers()) {
			if (layer instanceof GeoPDFLayerTrack && trackName.equals(layer.getId())) {
				for (final GeoPDFLayerVector vector : ((GeoPDFLayerTrack) layer).getVectors()) {
					res.add(vector.getName());
				}
			}
		}
		return res;
	}

	private static long count(final List<String> names, final String kind) {
		return names.stream().filter(n -> n.contains(kind)).count();
	}

	private static GeoPDF build(final Layers layers) throws Exception {
		final GeoPDFConfiguration configuration = new GeoPDFConfiguration();
		final TimePeriod period = GeoPDFSegmentedBuilder.exportPeriod(layers);
		configuration.setStartTime(period.getStartDTG());
		configuration.setEndTime(period.getEndDTG());
		configuration.setStepDeltaMilliSeconds(2 * MINUTE);
		configuration.setDateFormat("ddHHmm");
		configuration.setTempFolder("geopdf-segmented-test-" + System.nanoTime());
		return new GeoPDFSegmentedBuilder().build(layers, configuration);
	}

	@Test
	public void exportPeriodCoversOnlyVisibleFixesOfVisibleTracks() {
		final TrackWrapper alpha = track("ALPHA", 10, 5); // minutes 10 to 14
		hide(alpha, 0); // so 11 to 14
		final TrackWrapper bravo = track("BRAVO", 12, 6); // minutes 12 to 17
		hide(bravo, 5); // so 12 to 16
		final TrackWrapper hidden = track("HIDDEN", 0, 30);
		hidden.setVisible(false);

		final Layers layers = new Layers();
		layers.addThisLayer(alpha);
		layers.addThisLayer(bravo);
		layers.addThisLayer(hidden);

		final TimePeriod alphaBefore = alpha.getVisiblePeriod();
		final long alphaEndBefore = alphaBefore.getEndDTG().getDate().getTime();

		final TimePeriod period = GeoPDFSegmentedBuilder.exportPeriod(layers);
		assertEquals(11 * MINUTE, period.getStartDTG().getDate().getTime(), "start: first visible fix");
		assertEquals(16 * MINUTE, period.getEndDTG().getDate().getTime(), "end: last visible fix");

		// the first track's own (cached) period must not have been stretched
		assertEquals(alphaEndBefore, alpha.getVisiblePeriod().getEndDTG().getDate().getTime(),
				"track's visible period unchanged");
		assertEquals(14 * MINUTE, alpha.getVisiblePeriod().getEndDTG().getDate().getTime());
	}

	@Test
	public void exportPeriodIsNullWithNothingVisible() {
		final TrackWrapper alpha = track("ALPHA", 0, 3);
		hide(alpha, 0, 1, 2);
		final Layers layers = new Layers();
		layers.addThisLayer(alpha);
		assertNull(GeoPDFSegmentedBuilder.exportPeriod(layers));
	}

	@Test
	public void hiddenFixesAreLeftOut() throws Exception {
		final TrackWrapper alpha = track("ALPHA", 0, 6);
		hide(alpha, 2, 5);
		final Layers layers = new Layers();
		layers.addThisLayer(alpha);

		final List<String> names = vectorNames(build(layers), "ALPHA");
		assertEquals(4, count(names, "_TICKS_"), "a tick for each visible fix: " + names);
		assertEquals(4, count(names, "_LABEL_"), "a label for each visible fix: " + names);
		assertEquals(3, count(names, "_LINE_"), "a line joining the visible fixes: " + names);
		assertEquals(1, count(names, "_FIRST_POINT"), "the track name");

		// nothing at the hidden fixes' times
		for (final int hiddenIndex : new int[] { 2, 5 }) {
			final String time = AbstractGeoPDFBuilder.HiResDateToFileName(alpha.getFixes()[hiddenIndex].getDTG());
			for (final String name : names) {
				assertFalse(name.endsWith(time), "hidden fix exported: " + name);
			}
		}
	}

	@Test
	public void trackWithEveryFixHiddenExportsNothing() throws Exception {
		final TrackWrapper alpha = track("ALPHA", 0, 4);
		final TrackWrapper bravo = track("BRAVO", 0, 3);
		hide(bravo, 0, 1, 2);
		final Layers layers = new Layers();
		layers.addThisLayer(alpha);
		layers.addThisLayer(bravo);

		// used to throw when the name layer looked for the first fix
		final GeoPDF geoPdf = build(layers);
		assertEquals(0, vectorNames(geoPdf, "BRAVO").size(), "nothing for a fully hidden track");
		assertEquals(4, count(vectorNames(geoPdf, "ALPHA"), "_TICKS_"));
	}
}
