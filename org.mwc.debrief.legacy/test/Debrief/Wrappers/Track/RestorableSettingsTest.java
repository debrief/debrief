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
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Supplier;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import Debrief.Wrappers.FixWrapper;
import Debrief.Wrappers.SensorContactWrapper;
import Debrief.Wrappers.SensorWrapper;
import Debrief.Wrappers.TMAContactWrapper;
import Debrief.Wrappers.TMAWrapper;
import Debrief.Wrappers.TrackWrapper;
import Debrief.Wrappers.DynamicTrackShapes.DynamicTrackCoverageWrapper;
import Debrief.Wrappers.DynamicTrackShapes.DynamicTrackShapeSetWrapper;
import Debrief.Wrappers.DynamicTrackShapes.DynamicTrackShapeWrapper.DynamicShape;
import Debrief.Wrappers.Track.TrackWrapper_Support.SegmentList;
import MWC.GUI.BaseLayer;
import MWC.GUI.Editable;
import MWC.GUI.MessageProvider;
import MWC.GUI.MessageProvider.TestableMessageProvider;
import MWC.GUI.RestorableSettings;
import MWC.GenericData.HiResDate;
import MWC.GenericData.TimePeriod;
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
		checkCommandRestores(subject, command, this::describe);
	}

	private static void checkCommandRestores(final RestorableSettings subject, final String command,
			final Supplier<String> description) throws Exception {
		final String before = description.get();
		final var method = subject.getClass().getMethod(command);
		final Runnable restore = subject.recordForUndo(method);
		method.invoke(subject);
		assertNotEquals(before, description.get(), command + " makes a change");
		restore.run();
		assertEquals(before, description.get(), command + " is undone");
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

	@Test
	public void testMergeSegments() throws Exception {
		final SegmentList segments = track.getSegments();
		final TrackSegment second = new TrackSegment(TrackSegment.RELATIVE);
		final TrackSegment third = new TrackSegment(TrackSegment.ABSOLUTE);
		for (int i = 0; i < 5; i++) {
			second.addFix(createFix(100 + i));
			third.addFix(createFix(200 + i));
		}
		track.add(third);
		track.add(second);
		second.setName("my leg");
		final List<Editable> before = Collections.list(segments.elements());
		assertEquals(3, before.size());
		final List<String> names = before.stream().map(Editable::getName).toList();
		final List<Integer> sizes = before.stream().map(leg -> ((TrackSegment) leg).size()).toList();

		checkCommandRestores(segments, "mergeAllSegments", () -> {
			final List<Editable> now = Collections.list(segments.elements());
			return now.size() + describe() + now.stream().map(Editable::getName).toList();
		});

		final List<Editable> after = Collections.list(segments.elements());
		assertEquals(before, after);
		assertEquals(names, after.stream().map(Editable::getName).toList());
		assertEquals(sizes, after.stream().map(leg -> ((TrackSegment) leg).size()).toList());
		for (final Editable leg : after) {
			assertSame(track, ((TrackSegment) leg).getWrapper());
			for (final Editable fix : Collections.list(((TrackSegment) leg).elements())) {
				assertSame(leg, ((FixWrapper) fix).getSegment());
			}
		}
	}

	private static FixWrapper createFix(final int minute) {
		return new FixWrapper(
				new Fix(new HiResDate(minute * MINUTE), new WorldLocation(50 + minute * 0.01, -1, 0), 1, 2));
	}

	@Test
	public void testTrim() {
		final DynamicTrackShapeSetWrapper shapes = new DynamicTrackShapeSetWrapper("shapes");
		shapes.add(new DynamicTrackCoverageWrapper("track", new HiResDate(MINUTE), new HiResDate(2 * MINUTE),
				new ArrayList<DynamicShape>(), Color.red, 0, "shapes"));
		track.add(shapes);
		// this leg is trimmed away completely
		final TrackSegment second = new TrackSegment(TrackSegment.ABSOLUTE);
		second.addFix(createFix(100));
		track.add(second);

		final String before = describe();
		final Runnable restore = track.recordForTrim();
		track.trimTo(new TimePeriod.BaseTimePeriod(new HiResDate(5 * MINUTE), new HiResDate(8 * MINUTE)));
		assertEquals(3, Collections.list(track.getPositionIterator()).size());
		assertEquals(3, sensor.size());
		assertEquals(3, solution.size());
		assertEquals(0, shapes.size());
		assertEquals(5 * MINUTE + 7000, track.getStartDTG().getDate().getTime(), "the track's period is up to date");

		restore.run();
		assertEquals(before, describe());
		assertEquals(1, shapes.size());
		assertEquals(1, second.size());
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

	/** we can't tell port from starboard if ownship isn't there, but the other cuts can be done */
	@Test
	public void testDitchWithoutHostPosition() {
		final TestableMessageProvider messages = new TestableMessageProvider();
		MessageProvider.Base.setProvider(messages);
		final SensorContactWrapper good = (SensorContactWrapper) sensor.elements().nextElement();
		final SensorContactWrapper.DitchAmbiguousBearing action = new SensorContactWrapper.DitchAmbiguousBearing(true,
				"keep");
		for (int i = 0; i < 2; i++) {
			final SensorContactWrapper late = new SensorContactWrapper("track", new HiResDate((500 + i) * MINUTE), null,
					10d, 350d, null, null, null, "late", 0, "sensor");
			sensor.add(late);
			action.execute(late);
			assertTrue(late.getHasAmbiguousBearing());
			assertEquals(10, late.getBearing(), 0.001);
			assertFalse(late.keepStarboardBearing());
			action.undo(late);
			assertEquals(350, late.getAmbiguousBearing(), 0.001);
		}
		action.execute(good);
		assertFalse(good.getHasAmbiguousBearing());
		assertEquals(350, good.getBearing(), 0.001);
		assertEquals(List.of(SensorContactWrapper.NO_HOST_POSITION), messages._messages, "one message for them all");
	}
}
