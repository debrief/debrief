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

import Debrief.Wrappers.TrackWrapper;
import Debrief.Wrappers.Extensions.PlatformStates;
import Debrief.Wrappers.Extensions.PlatformStates.Reading;
import Debrief.Wrappers.Extensions.PlatformStates.StateKey;
import Debrief.Wrappers.Track.LightweightTrackWrapper;
import MWC.GUI.BaseLayer;
import MWC.GUI.Layers;
import MWC.GUI.Dialogs.DialogFactory;

/** reading ;STATE: lines (#1415) */
public class ImportStateTest {

	private static final StateKey PITCH = new StateKey("pitch", "degs");
	private static final StateKey ROLL = new StateKey("roll", "degs");
	private static final StateKey SHAFT = new StateKey("shaft rate", "rpm");

	/** 12 Dec 1995 05:00:00, in millis */
	private static final long T0 = 818744400000L;

	private static final String NELSON = fix("050000", "NELSON") + fix("050100", "NELSON") + fix("050200", "NELSON");

	private static String fix(final String time, final String track) {
		return "951212 " + time + ".000 " + track + "   @C   22 11 10.63 N 21 41 52.37 W 269.7   2.0      0 \n";
	}

	private static List<String> load(final Layers layers, final String text) {
		DialogFactory.setRunHeadless(true);
		ImportReplay.initialise(new ImportReplayTest.TestParent(ImportReplay.IMPORT_AS_OTG, 0L));
		final ImportReplay ir = new ImportReplay(r -> r.run());
		ir.setLayers(layers);
		ir.importThis(text, text.split("\n").length);
		return ir.getImportProblems().getProblems();
	}

	private static PlatformStates statesOf(final Layers layers, final String track) {
		return PlatformStates.of((LightweightTrackWrapper) layers.findLayer(track, true));
	}

	@Test
	public void testTheSpecExamples() {
		final Layers layers = new Layers();
		final List<String> problems = load(layers, NELSON + fix("050000", "\"HMS NELSON\"")
				+ ";STATE: 951212 050000.000 NELSON pitch -2.5 degs roll 1.0 degs\n"
				+ ";STATE: 951212 050100.000 NELSON pitch -3.0 degs\n"
				+ ";STATE: 951212 050100.000 \"HMS NELSON\" \"shaft rate\" 12.5 rpm\n");
		assertEquals(List.of(), problems);
		final PlatformStates nelson = statesOf(layers, "NELSON");
		assertEquals(List.of(PITCH, ROLL), nelson.keys());
		assertEquals(-2.5, nelson.valueAt(PITCH, T0 + 30000, false));
		assertEquals(-2.75, nelson.valueAt(PITCH, T0 + 30000, true), 1e-9);
		assertEquals(1.0, nelson.valueAt(ROLL, T0, false));
		assertEquals(List.of(SHAFT), statesOf(layers, "HMS NELSON").keys());
	}

	@Test
	public void testStateBeforePositionsAndOutOfOrder() {
		final Layers layers = new Layers();
		final List<String> problems = load(layers,
				";STATE: 951212 050200.000 NELSON pitch 2 degs\n" + ";STATE: 951212 050000.000\tNELSON\tpitch\t0\tdegs\n"
						+ ";STATE: 951212 050100.000 NELSON pitch NULL degs roll 4 degs\n"
						+ ";STATE: 951212 050000.000 NELSON pitch 9 degs\n" + NELSON);
		assertEquals(List.of(), problems);
		final List<Reading> readings = statesOf(layers, "NELSON").readings(PITCH);
		assertEquals(2, readings.size(), "NULL is no reading");
		assertEquals(T0, readings.get(0).getTime());
		assertEquals(9, readings.get(0).getValue(), "the later line wins");
		assertEquals(2, readings.get(1).getValue());
	}

	@Test
	public void testFaults() {
		final Layers layers = new Layers();
		final List<String> problems = load(layers, NELSON + ";STATE: 951212 050000.000 NELSON pitch 1 degs\n"
				+ ";STATE: 951212 050100.000 NELSON pitch 2 rads roll 3 degs\n"
				+ ";STATE: 951212 050100.000 NELSON roll abc degs trim NaN degs heel Infinity degs list 1.5 degs\n"
				+ ";STATE: 951212 050200.000 NELSON pitch 4 degs depth 12\n"
				+ ";STATE: 951212 050000.000 COLLINGWOOD pitch 1 degs\n"
				+ ";STATE: 951212 050100.000 COLLINGWOOD pitch 1 degs\n" + ";STATE: 951212 050100.000 NELSON\n"
				+ ";STATE: 951212 NELSON\n");
		assertEquals(8, problems.size(), problems.toString());
		assertTrue(problems.get(0).contains("pitch is in \"rads\""), problems.get(0));
		assertTrue(problems.get(1).contains("\"abc\" isn't a number"), problems.get(1));
		assertTrue(problems.get(2).contains("\"NaN\" isn't a number"), problems.get(2));
		assertTrue(problems.get(3).contains("\"Infinity\" isn't a number"), problems.get(3));
		assertTrue(problems.get(4).contains("\"depth 12\" isn't a name, value and units"), problems.get(4));
		assertTrue(problems.get(5).contains("there are no values"), problems.get(5));
		assertTrue(problems.get(6).contains("Couldn't read"), problems.get(6));
		assertTrue(problems.get(7).startsWith("2 state lines not loaded: track \"COLLINGWOOD\""), problems.get(7));
		// the good readings are all there
		final PlatformStates nelson = statesOf(layers, "NELSON");
		assertEquals(List.of(PITCH, ROLL, new StateKey("list", "degs")), nelson.keys());
		assertEquals(2, nelson.readings(PITCH).size());
	}

	@Test
	public void testLoadedTwiceAndUnitsClashWithThePlot() {
		final Layers layers = new Layers();
		load(layers, NELSON + ";STATE: 951212 050000.000 NELSON pitch 1 degs\n");
		List<String> problems = load(layers, ";STATE: 951212 050000.000 NELSON pitch 5 degs\n"
				+ ";STATE: 951212 050100.000 NELSON pitch 6 degs\n");
		assertEquals(List.of(), problems);
		final PlatformStates nelson = statesOf(layers, "NELSON");
		assertEquals(1, nelson.folder(false).size());
		assertEquals(5, nelson.valueAt(PITCH, T0, false), "the later load wins");
		assertEquals(2, nelson.readings(PITCH).size());

		problems = load(layers, ";STATE: 951212 050000.000 NELSON pitch 0.1 rads\n");
		assertEquals(1, problems.size(), problems.toString());
		assertTrue(problems.get(0).contains("already holds pitch in \"degs\""), problems.get(0));
	}

	@Test
	public void testTrackInALayer() {
		final Layers layers = new Layers();
		final String text = "951212 050000.000 SUB1 @C[LAYER=Blue] 22 11 10.63 N 21 41 52.37 W 269.7 2.0 0\n"
				+ "951212 050100.000 SUB1 @C[LAYER=Blue] 22 11 10.63 N 21 41 52.37 W 269.7 2.0 0\n"
				+ ";STATE: 951212 050000.000 SUB1 pitch 1 degs\n";
		assertEquals(List.of(), load(layers, text));
		final BaseLayer blue = (BaseLayer) layers.findLayer("Blue");
		final LightweightTrackWrapper sub = (LightweightTrackWrapper) blue.find("SUB1");
		assertEquals(List.of(PITCH), PlatformStates.of(sub).keys());
		assertTrue(!(sub instanceof TrackWrapper));
	}

	/** the sample engagement loads cleanly, and tells its story */
	@Test
	public void testSampleFile() throws Exception {
		final String text = new String(java.nio.file.Files.readAllBytes(java.nio.file.Paths
				.get("../org.mwc.cmap.combined.feature/root_installs/sample_data/state_values_demo.rep")),
				java.nio.charset.StandardCharsets.UTF_8);
		final Layers layers = new Layers();
		assertEquals(List.of(), load(layers, text));
		final StateKey noise = new StateKey("radiated noise", "dB");
		final StateKey battery = new StateKey("battery", "%");
		final PlatformStates kestrel = statesOf(layers, "KESTREL");
		final PlatformStates harrier = statesOf(layers, "HARRIER");
		assertEquals(List.of(PITCH, battery, new StateKey("battery drain", "kW"), noise,
				new StateKey("snorting", PlatformStates.NO_UNITS)), kestrel.keys());
		assertEquals(List.of(PITCH, noise), harrier.keys());
		// HARRIER is always louder than KESTREL on its battery, but not than KESTREL
		// snorting
		final List<Reading> k = kestrel.readings(noise);
		final List<Reading> snort = kestrel.readings(new StateKey("snorting", PlatformStates.NO_UNITS));
		final List<Reading> h = harrier.readings(noise);
		boolean quieterOnce = false;
		for (int i = 0; i < k.size(); i++) {
			if (snort.get(i).getValue() == 0) {
				assertTrue(h.get(i).getValue() > k.get(i).getValue(), "at " + i);
			} else {
				quieterOnce |= h.get(i).getValue() < k.get(i).getValue();
			}
		}
		assertTrue(quieterOnce);
		// the battery goes down, up while snorting, and down again
		final List<Reading> b = kestrel.readings(battery);
		final double low = b.stream().mapToDouble(Reading::getValue).min().getAsDouble();
		assertTrue(low < b.get(0).getValue() && b.get(b.size() - 1).getValue() > low + 30);
	}

	@Test
	public void testTokens() throws Exception {
		assertEquals(List.of(";STATE:", "a b", "c", "", "d"), ImportState.tokens(" ;STATE: \"a b\"\tc \"\" d "));
	}
}
