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

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.Enumeration;

import org.junit.jupiter.api.Test;

import Debrief.Wrappers.CompositeTrackWrapper;
import Debrief.Wrappers.Track.PlanningSegment;
import MWC.GUI.Editable;
import MWC.GUI.Layers;
import MWC.GUI.Properties.PlanningLegCalcModelPropertyEditor;
import MWC.GenericData.Duration;
import MWC.GenericData.WorldDistance;
import MWC.GenericData.WorldSpeed;

/**
 * Pins how the three ;PLANNING_xxx: leg lines are read from a REP file: field order, units, the
 * calculation model, closing legs and quoted names.
 */
public class ImportPlanningLegTest {

	private static final String REP = String.join("\n",
			";PLANNING_ORIGIN: 100112 120000 \"PLAN ONE\" @C 00 03 38.21 S 030 00 33.79 W 0",
			";PLANNING_RANGE_SPEED: \"PLAN ONE\" \"leg one\" 1852 12 270",
			";PLANNING_RANGE_TIME: \"PLAN ONE\" leg_two 3704 600 355",
			";PLANNING_SPEED_TIME: \"PLAN ONE\" \"leg three\" 8.5 720 90.5 OTHER",
			";PLANNING_RANGE_SPEED: \"PLAN ONE\" back 1000 10 180 CLOSING",
			";PLANNING_ORIGIN: 100112 120000 TWO @C 00 03 38.21 S 030 00 33.79 W 0",
			";PLANNING_RANGE_SPEED: TWO out 1852 12 270",
			";PLANNING_RANGE_TIME: TWO back 1000 300 180 CLOSING",
			";PLANNING_ORIGIN: 100112 120000 THREE @C 00 03 38.21 S 030 00 33.79 W 0",
			";PLANNING_RANGE_SPEED: THREE out 1852 12 270",
			";PLANNING_SPEED_TIME: THREE back 6 60 0 CLOSING", "");

	private static Layers read() {
		final Layers layers = new Layers();
		final ImportReplay importer = new ImportReplay();
		ImportReplay.initialise(new ImportReplayTest.TestParent(ImportReplay.IMPORT_AS_OTG, 0L));
		importer.importThis("legs.rep", new ByteArrayInputStream(REP.getBytes(StandardCharsets.UTF_8)), layers);
		return layers;
	}

	private static PlanningSegment[] legsOf(final Layers layers, final String trackName) {
		final CompositeTrackWrapper track = (CompositeTrackWrapper) layers.findLayer(trackName);
		final PlanningSegment[] res = new PlanningSegment[track.getSegments().size()];
		final Enumeration<Editable> segs = track.getSegments().elements();
		int i = 0;
		while (segs.hasMoreElements()) {
			res[i++] = (PlanningSegment) segs.nextElement();
		}
		return res;
	}

	private static void check(final PlanningSegment leg, final String parent, final String name, final double course,
			final int calc, final boolean closing) {
		assertEquals(name, leg.getName(), "name");
		assertEquals(parent, leg.getParentName(), name + " parent");
		assertEquals(course, leg.getCourse(), 1e-9, name + " course");
		assertEquals(calc, leg.getCalculation(), name + " calculation");
		assertEquals(closing, leg instanceof PlanningSegment.ClosingSegment, name + " closing");
	}

	@Test
	public void readsEveryLegType() {
		final Layers layers = read();
		final PlanningSegment[] legs = legsOf(layers, "PLAN ONE");
		assertEquals(4, legs.length, "legs read");

		check(legs[0], "PLAN ONE", "leg one", 270, PlanningLegCalcModelPropertyEditor.RANGE_SPEED, false);
		assertEquals(1852, legs[0].getDistance().getValueIn(WorldDistance.YARDS), 1e-6, "range in yards");
		assertEquals(12, legs[0].getSpeed().getValueIn(WorldSpeed.Kts), 1e-6, "speed in knots");

		check(legs[1], "PLAN ONE", "leg_two", 355, PlanningLegCalcModelPropertyEditor.RANGE_TIME, false);
		assertEquals(3704, legs[1].getDistance().getValueIn(WorldDistance.YARDS), 1e-6, "range in yards");
		assertEquals(600, legs[1].getDuration().getValueIn(Duration.SECONDS), 1e-6, "time in seconds");

		// a trailing token other than CLOSING is ignored
		check(legs[2], "PLAN ONE", "leg three", 90.5, PlanningLegCalcModelPropertyEditor.SPEED_TIME, false);
		assertEquals(8.5, legs[2].getSpeed().getValueIn(WorldSpeed.Kts), 1e-6, "speed in knots");
		assertEquals(720, legs[2].getDuration().getValueIn(Duration.SECONDS), 1e-6, "time in seconds");

		// closing legs: the track works out course and range back to the origin itself
		assertTrue(legs[3] instanceof PlanningSegment.ClosingSegment, "closing leg");
		assertEquals(PlanningLegCalcModelPropertyEditor.RANGE_SPEED, legs[3].getCalculation());
		final PlanningSegment two = legsOf(layers, "TWO")[1];
		assertTrue(two instanceof PlanningSegment.ClosingSegment, "closing leg");
		assertEquals(PlanningLegCalcModelPropertyEditor.RANGE_TIME, two.getCalculation());
		final PlanningSegment three = legsOf(layers, "THREE")[1];
		assertTrue(three instanceof PlanningSegment.ClosingSegment, "closing leg");
		assertEquals(PlanningLegCalcModelPropertyEditor.SPEED_TIME, three.getCalculation());
	}

	@Test
	public void exportsLegsUnchanged() {
		final Layers layers = read();
		final ImportReplay importer = new ImportReplay();
		importer.exportThis(layers.findLayer("PLAN ONE"));
		// the export buffer is shared, so look only at what this export appended
		final String out = importer.getBuffer().toString();
		final String plan = out.substring(out.lastIndexOf(";PLANNING_ORIGIN: 100112 120000 \"PLAN ONE\""));
		assertEquals(String.join(System.lineSeparator(),
				";PLANNING_ORIGIN: 100112 120000 \"PLAN ONE\" @C 00 03 38.21 S 030 00 33.79 W 0",
				";PLANNING_RANGE_SPEED: \"PLAN ONE\" \"leg one\" 1852 12 270 ",
				";PLANNING_RANGE_TIME: \"PLAN ONE\" leg_two 3704 600 355 ",
				";PLANNING_SPEED_TIME: \"PLAN ONE\" \"leg three\" 8.5 720 90.5 ",
				";PLANNING_RANGE_SPEED: \"PLAN ONE\" back 3873.349017 12 199.111678 CLOSING", ""), plan.stripTrailing() + System.lineSeparator());
	}
}
