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
package Debrief.ReaderWriter.Replay;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import MWC.GUI.Layers;
import MWC.GUI.Dialogs.DialogFactory;

/**
 * The analyst hears about data that was dropped because its track isn't
 * loaded (#3562) and about gaps in the positions (#1362).
 */
public class ImportFeedbackTest {

	private static final long MIN = 60 * 1000L;

	private static List<String> importText(final Layers layers, final String text) {
		DialogFactory.setRunHeadless(true);
		ImportReplay.initialise(new ImportReplayTest.TestParent(ImportReplay.IMPORT_AS_OTG, 0L));
		final ImportReplay ir = new ImportReplay(r -> r.run());
		ir.setLayers(layers);
		ir.importThis(text, text.split("\n").length);
		return ir.getImportProblems().getProblems();
	}

	private static String fix(final String time) {
		return "951212 " + time + " NELSON   @C   22 11 10.63 N 21 41 52.37 W 269.7   2.0      0 \n";
	}

	@Test
	public void testTmaForMissingTrack() {
		final String tma = ";TMA_POS: 951212 050000 CARPET S@ 22 11 10.63 N 21 41 52.37 W TRACK_060 045.0  4000 2000 050 12.4 100 label\n";
		final List<String> problems = importText(new Layers(), tma + tma.replace("050000", "050100")
				+ ";TMA_POS: 951212 050000 R12 S@ 22 11 10.63 N 21 41 52.37 W T1 045.0  4000 2000 050 12.4 100 label\n");
		assertEquals(2, problems.size(), problems.toString());
		assertTrue(problems.get(0).startsWith("2 TMA solution lines not loaded: track \"CARPET\" isn't in the plot"),
				problems.get(0));
		// a short track name used to throw, and was reported as an unreadable line
		assertTrue(problems.get(1).startsWith("1 TMA solution line not loaded: track \"R12\""), problems.get(1));
	}

	@Test
	public void testGapReported() {
		final String text = fix("050000.000") + fix("050100.000") + fix("050200.000") + fix("050300.000")
				+ fix("052500.000") + fix("052600.000");
		final List<String> problems = importText(new Layers(), text);
		assertEquals(List.of("NELSON: no positions for 22 min, from 951212 05:03:00 to 951212 05:25:00"), problems);
	}

	@Test
	public void testRegularDataQuiet() {
		final String text = fix("050000.000") + fix("050100.000") + fix("050200.000") + fix("050300.000")
				+ fix("050500.000");
		assertTrue(importText(new Layers(), text).isEmpty(), "a 2 minute interval in 1 minute data isn't a gap");
	}

	@Test
	public void testFind() {
		// 10 s data with one 3 minute hole
		final long[] t = { 0, 10_000, 20_000, 30_000, 210_000, 220_000 };
		final List<long[]> gaps = TrackGaps.find(t);
		assertEquals(1, gaps.size());
		assertEquals(30_000, gaps.get(0)[0]);
		assertEquals(210_000, gaps.get(0)[1]);

		// 10 s data with a 90 s hole: under the 2 minute floor
		assertTrue(TrackGaps.find(new long[] { 0, 10_000, 20_000, 30_000, 120_000 }).isEmpty());

		// hourly data: an extra hour isn't a gap, 6 hours is
		assertTrue(TrackGaps.find(new long[] { 0, 60 * MIN, 120 * MIN, 180 * MIN, 300 * MIN }).isEmpty());
		assertEquals(1, TrackGaps.find(new long[] { 0, 60 * MIN, 120 * MIN, 180 * MIN, 540 * MIN }).size());

		// too few points to say what's usual
		assertTrue(TrackGaps.find(new long[] { 0, 10_000, 600_000 }).isEmpty());

		assertEquals("22 min", TrackGaps.duration(22 * MIN));
		assertEquals("3 h 5 min", TrackGaps.duration(185 * MIN));
	}
}
