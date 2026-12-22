/*******************************************************************************
 * Debrief - the Open Source Maritime Analysis Application
 * http://debrief.info
 *
 * (C) 2000-2020, Deep Blue C Technology Ltd
 *
 * This library is free software; you can redistribute it and/or
 * modify it under the terms of the Eclipse Public License v1.0
 * (http://www.eclipse.org/legal/epl-v10.html)
 *
 * This library is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.
 *******************************************************************************/
package Debrief.Wrappers.Track;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Color;
import java.util.Collections;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import Debrief.Wrappers.FixWrapper;
import Debrief.Wrappers.SensorContactWrapper;
import Debrief.Wrappers.SensorWrapper;
import Debrief.Wrappers.TMAContactWrapper;
import Debrief.Wrappers.TMAWrapper;
import Debrief.Wrappers.TrackWrapper;
import Debrief.Wrappers.DynamicTrackShapes.DynamicTrackShapeSetWrapper;
import MWC.GUI.BaseLayer;
import MWC.GUI.Editable;
import MWC.GUI.RestorableSettings;
import MWC.GenericData.HiResDate;
import MWC.GenericData.WorldDistance;
import MWC.GenericData.WorldLocation;
import MWC.TacticalData.Fix;

/** undoing changes that replace a track's data puts it all back */
public class RestorableSettingsTest {

	private static final long MINUTE = 60000L;

	private TrackWrapper track;
	private SensorWrapper sensor;
	private TMAWrapper solution;

	@BeforeEach
	public void createTrack() {
		track = new TrackWrapper();
		track.setName("track");
		sensor = new SensorWrapper("sensor");
		sensor.setVisible(true);
		solution = new TMAWrapper("solution");
		for (int i = 0; i < 20; i++) {
			// off the whole minute, so resampling moves them
			final HiResDate time = new HiResDate(i * MINUTE + 7000);
			final FixWrapper fix = new FixWrapper(new Fix(time, new WorldLocation(50 + i * 0.01, -1, 0), 0, 1));
			track.add(fix);
			final SensorContactWrapper cut = new SensorContactWrapper("track", time, null, 10d + i, 350d - i, null,
					null, null, "cut", 0, "sensor");
			sensor.add(cut);
			solution.add(new TMAContactWrapper("solution", "track", time, new WorldLocation(51, -1, 0), 0, 1, 0,
					Color.red, "solution", null, ""));
		}
		track.add(sensor);
		track.add(solution);
		// one set by hand
		final FixWrapper third = (FixWrapper) Collections.list(track.getPositionIterator()).get(3);
		third.setLabelShowing(true);
		third.setArrowShowing(true);
	}

	/** the items themselves, as well as how they're drawn */
	private String describe() {
		final StringBuilder res = new StringBuilder(track.getName());
		for (final Editable item : Collections.list(track.getPositionIterator())) {
			final FixWrapper fix = (FixWrapper) item;
			res.append("\nfix ").append(System.identityHashCode(fix)).append(fix.getLabelShowing())
					.append(fix.getSymbolShowing()).append(fix.getArrowShowing()).append(fix.getCourseDegs())
					.append(fix.getSpeed()).append(fix.getLabelLocation());
			assertSame(track, fix.getTrackWrapper());
		}
		for (final Editable item : Collections.list(track.getSensors().elements())) {
			final SensorWrapper thisSensor = (SensorWrapper) item;
			res.append("\nsensor ").append(thisSensor.getName()).append(thisSensor.getVisible());
			for (final Editable cut : Collections.list(thisSensor.elements())) {
				res.append("\ncut ").append(System.identityHashCode(cut));
				assertSame(thisSensor, ((SensorContactWrapper) cut).getSensor());
			}
		}
		for (final Editable item : Collections.list(solution.elements())) {
			res.append("\nsolution ").append(System.identityHashCode(item));
		}
		return res.append("\nfrequencies ").append(track.getResampleDataAt()).append(track.getLabelFrequency())
				.append(track.getArrowFrequency()).append(track.getSymbolFrequency()).append(sensor.getResampleDataAt())
				.append(" period ").append(track.getStartDTG()).append(track.getEndDTG()).toString();
	}

	private void checkRestores(final RestorableSettings subject, final String setter) throws Exception {
		final String before = describe();
		final var method = subject.getClass().getMethod(setter, HiResDate.class);
		final Runnable restore = subject.recordForUndo(method);
		method.invoke(subject, new HiResDate(5 * MINUTE));
		assertNotEquals(before, describe(), setter + " makes a change");
		restore.run();
		assertEquals(before, describe(), setter + " is undone");
	}

	@Test
	public void testTrackSettings() throws Exception {
		checkRestores(track, "setResampleDataAt");
		checkRestores(track, "setLabelFrequency");
		checkRestores(track, "setArrowFrequency");
		checkRestores(track, "setSymbolFrequency");
	}

	@Test
	public void testSegmentAndSensorSettings() throws Exception {
		checkRestores((TrackSegment) track.getSegments().first(), "setResampleDataAt");
		checkRestores(sensor, "setResampleDataAt");
	}

	private void checkCommandRestores(final RestorableSettings subject, final String command) throws Exception {
		final String before = describe();
		final var method = subject.getClass().getMethod(command);
		final Runnable restore = subject.recordForUndo(method);
		method.invoke(subject);
		assertNotEquals(before, describe(), command + " makes a change");
		restore.run();
		assertEquals(before, describe(), command + " is undone");
	}

	@Test
	public void testCommands() throws Exception {
		checkCommandRestores(track, "calcCourseSpeed");
		checkCommandRestores((BaseLayer) track.getSensors(), "hideChildren");

		final TrackSegment leg = (TrackSegment) track.getSegments().first();
		((FixWrapper) leg.first()).setVisible(false);
		checkCommandRestores(leg, "deleteNonVisiblePositions");

		// a gap of over half an hour, which splits the sensor
		sensor.add(new SensorContactWrapper("track", new HiResDate(100 * MINUTE), null, 10d, null, null, null, null,
				"late", 0, "sensor"));
		checkCommandRestores((BaseLayer) track.getSensors(), "AutoSplitTracks");
	}

	/** an array's position can be asked for when the track has no positions left */
	@Test
	public void testArrayOffsetWithoutPositions() {
		assertNull(WormInHoleOffset.getWormOffsetFor(new TrackWrapper(), new HiResDate(MINUTE),
				new WorldDistance(100, WorldDistance.METRES)));
	}

	/** other settings can be undone by setting the old value */
	@Test
	public void testOrdinarySetting() throws Exception {
		assertNull(track.recordForUndo(TrackWrapper.class.getMethod("setName", String.class)));
	}

	private void checkFolderRestored(final BaseLayer folder, final Editable child) {
		final int size = folder.size();
		assertTrue(size > 0);

		track.removeElement(folder);
		assertFalse(Collections.list(track.elements()).contains(folder), "folder has gone");

		track.add(folder);
		assertTrue(Collections.list(track.elements()).contains(folder), "folder is back");
		assertEquals(size, folder.size(), "with its contents");
		assertSame(child, folder.elements().nextElement());

		// and it can be deleted again (redo)
		track.removeElement(folder);
		assertFalse(Collections.list(track.elements()).contains(folder), "folder has gone again");
		track.add(folder);
	}

	@Test
	public void testDeletedFolders() {
		final DynamicTrackShapeSetWrapper shapes = new DynamicTrackShapeSetWrapper("shapes");
		track.add(shapes);

		checkFolderRestored(track.getSensors(), sensor);
		assertSame(track, sensor.getHost());
		checkFolderRestored(track.getSolutions(), solution);
		assertSame(track, solution.getHost());
		checkFolderRestored(track.getDynamicShapes(), shapes);
	}

	@Test
	public void testDitchAmbiguousBearing() {
		// steaming north: 10 degrees is to starboard, 350 to port
		final SensorContactWrapper cut = (SensorContactWrapper) sensor.elements().nextElement();
		for (final boolean keepPort : new boolean[] { true, false }) {
			final SensorContactWrapper.DitchAmbiguousBearing action = new SensorContactWrapper.DitchAmbiguousBearing(
					keepPort, "keep");
			action.execute(cut);
			assertFalse(cut.getHasAmbiguousBearing());
			assertEquals(keepPort ? 350 : 10, cut.getBearing(), 0.001);
			action.undo(cut);
			assertTrue(cut.getHasAmbiguousBearing());
			assertEquals(10, cut.getBearing(), 0.001);
			assertEquals(350, cut.getAmbiguousBearing(), 0.001);
		}
	}
}
