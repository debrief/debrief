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
package Debrief.ReaderWriter.Replay.reload;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import Debrief.GUI.Frames.Session;
import Debrief.ReaderWriter.Replay.ImportReplay;
import Debrief.ReaderWriter.Replay.ImportReplayTest;
import Debrief.ReaderWriter.Replay.reload.RepReloader.ReloadException;
import Debrief.ReaderWriter.Replay.reload.RepReloader.ReloadPlan;
import Debrief.ReaderWriter.XML.DebriefXMLReaderWriter;
import Debrief.Wrappers.FixWrapper;
import Debrief.Wrappers.LabelWrapper;
import Debrief.Wrappers.SensorContactWrapper;
import Debrief.Wrappers.SensorWrapper;
import Debrief.Wrappers.TrackWrapper;
import Debrief.Wrappers.Extensions.PlatformStates;
import Debrief.Wrappers.Extensions.PlatformStates.StateKey;
import MWC.GUI.BaseLayer;
import MWC.GUI.Editable;
import MWC.GUI.Layer;
import MWC.GUI.Layers;
import MWC.GUI.ToolParent;
import MWC.GUI.Dialogs.DialogFactory;
import MWC.GenericData.WorldDistance;
import MWC.GenericData.WorldLocation;

/** loading a REP file again into its plot (#1793) */
public class RepReloaderTest {

	private static class MockSession extends Session {
		private static final long serialVersionUID = 1L;

		MockSession(final Layers layers) {
			super(null, layers);
		}

		@Override
		public void closeGUI() {
		}

		@Override
		public void initialiseForm(final ToolParent theParent) {
		}

		@Override
		public void repaint() {
		}

		@Override
		protected boolean wantsToClose() {
			return false;
		}
	}

	private static String fix(final String time, final String track, final String sym, final double lat) {
		return "951212 " + time + ".000 " + track + " " + sym + " " + lat + " 0 0 N 21 41 52.37 W 269.7 2.0 0\n";
	}

	private static String fix(final String time, final String track, final double lat) {
		return fix(time, track, "@C", lat);
	}

	private static String sensor(final String time, final String track, final String sensor, final double brg) {
		return ";SENSOR: 951212 " + time + " " + track + " @A NULL " + brg + " NULL \"" + sensor + "\" held\n";
	}

	/** the DPF the plot would save, less the line that changes each time */
	private static String dpf(final Layers layers) {
		final ByteArrayOutputStream os = new ByteArrayOutputStream();
		DebriefXMLReaderWriter.exportThis(new MockSession(layers), os);
		return os.toString(StandardCharsets.UTF_8).replaceAll("Created=\"[^\"]*\"", "");
	}

	private static List<String> names(final Layers layers) {
		final List<String> res = new ArrayList<>();
		for (final Layer layer : RepReloader.topLayers(layers)) {
			res.add(layer.getName());
		}
		Collections.sort(res);
		return res;
	}

	@TempDir
	Path _folder;

	private Layers _plot;
	private RepSourceRegistry _registry;

	/** load a file as the plot editor does: note the plot, import, then record */
	private RepSource load(final Path file) throws IOException {
		final LoadRecorder recorder = new LoadRecorder(_plot);
		final ImportReplay importer = new ImportReplay(r -> r.run());
		importer.setLayers(_plot);
		importer.clearPendingSensorList();
		try (InputStream is = new FileInputStream(file.toFile())) {
			importer.importThis(file.toString(), is);
		}
		recorder.noteSensors(importer.getPendingSensors());
		// as the import dialog would, for a single sensor with no host
		for (final SensorWrapper sensor : importer.getPendingSensors()) {
			if (sensor.getHost() == null) {
				sensor.setHost((TrackWrapper) _plot.findLayer("NELSON"));
			}
		}
		importer.storePendingSensors();
		final RepSource source = recorder.finish(file.toString(), importer.getImportSettings());
		_registry.add(source);
		return source;
	}

	private Path write(final String name, final String text) throws IOException {
		final Path file = _folder.resolve(name);
		Files.writeString(file, text);
		return file;
	}

	@BeforeEach
	public void setUp() {
		DialogFactory.setRunHeadless(true);
		ImportReplay.initialise(new ImportReplayTest.TestParent(ImportReplay.IMPORT_AS_OTG, 0L));
		_plot = new Layers();
		_registry = RepSourceRegistry.of(_plot);
	}

	private TrackWrapper track(final String name) {
		return (TrackWrapper) _plot.findLayer(name);
	}

	private static List<FixWrapper> fixes(final TrackWrapper track) {
		final List<FixWrapper> res = new ArrayList<>();
		for (final Editable item : Collections.list(track.getPositionIterator())) {
			res.add((FixWrapper) item);
		}
		return res;
	}

	@Test
	public void testNewDataKeepsTheFormatting() throws Exception {
		final Path file = write("run.rep", fix("050000", "NELSON", 22) + fix("050100", "NELSON", 22.1)
				+ fix("050000", "COLLINGWOOD", 23) + ";TEXT: @E 21.7 0 0 N 21.5 0 0 W start\n");
		final RepSource source = load(file);
		final TrackWrapper nelson = track("NELSON");
		nelson.setColor(Color.GREEN);
		nelson.setName("Flagship");
		final FixWrapper first = fixes(nelson).get(0);
		first.setLabelShowing(true);
		first.setLabel("start here");
		first.setSymbolShowing(true);
		final FixWrapper second = fixes(nelson).get(1);
		second.setVisible(false);

		// the rerun moves NELSON, adds a position and a track, and drops COLLINGWOOD
		write("run.rep", fix("050000", "NELSON", 24) + fix("050100", "NELSON", 24.1) + fix("050200", "NELSON", 24.2)
				+ fix("050000", "HOOD", 25) + ";TEXT: @E 21.7 0 0 N 21.5 0 0 W start\n");
		final ReloadPlan plan = RepReloader.reload(source, _plot, _registry);

		assertSame(nelson, _plot.findLayer("Flagship"), "the same track, with its name on screen");
		assertEquals(Color.GREEN, nelson.getColor());
		final List<FixWrapper> after = fixes(nelson);
		assertEquals(3, after.size());
		assertEquals(24, after.get(0).getLocation().getLat(), 1e-6, "the new positions");
		assertTrue(after.get(0).getLabelShowing(), "a position at the same time keeps its formatting");
		assertEquals("start here", after.get(0).getLabel());
		assertTrue(after.get(0).getSymbolShowing());
		assertFalse(after.get(1).getVisible());
		assertTrue(after.get(2).getVisible());
		assertSame(nelson, after.get(2).getTrackWrapper());
		assertNull(_plot.findLayer("COLLINGWOOD"));
		assertNotNull(_plot.findLayer("HOOD"));
		assertEquals(List.of("Track COLLINGWOOD"), plan.getRemoved());
	}

	@Test
	public void testHandDrawnItemsStay() throws Exception {
		final Path file = write("run.rep",
				fix("050000", "NELSON", 22) + ";TEXT: @E 21.7 0 0 N 21.5 0 0 W start\n"
						+ ";TEXT: @E 21.8 0 0 N 21.5 0 0 W finish\n");
		final RepSource source = load(file);
		final BaseLayer annotations = (BaseLayer) _plot.findLayer(ImportReplay.ANNOTATION_LAYER);
		final LabelWrapper byHand = new LabelWrapper("mine", new WorldLocation(1, 1, 0), Color.RED);
		annotations.add(byHand);
		final BaseLayer mine = new BaseLayer();
		mine.setName("Mine");
		_plot.addThisLayer(mine);

		write("run.rep", fix("050000", "NELSON", 22) + ";TEXT: @E 21.7 0 0 N 21.5 0 0 W start\n");
		final ReloadPlan plan = RepReloader.reload(source, _plot, _registry);

		assertTrue(RepReloader.contains(annotations, byHand));
		assertEquals(2, annotations.size(), "start and the hand-drawn label");
		assertNotNull(_plot.findLayer("Mine"));
		assertEquals(List.of("finish in Annotations"), plan.getRemoved());

		// now the file has no annotations. The layer stays, for the hand-drawn one
		write("run.rep", fix("050000", "NELSON", 22));
		RepReloader.reload(source, _plot, _registry);
		assertSame(annotations, _plot.findLayer(ImportReplay.ANNOTATION_LAYER));
		assertEquals(1, annotations.size());
	}

	@Test
	public void testAnnotationsMatchedByNameAndOrder() throws Exception {
		final Path file = write("run.rep", ";TEXT: @E 21.7 0 0 N 21.5 0 0 W buoy\n"
				+ ";TEXT: @E 21.8 0 0 N 21.5 0 0 W buoy\n" + ";TEXT: @E 21.9 0 0 N 21.5 0 0 W wreck\n");
		final RepSource source = load(file);
		final BaseLayer annotations = (BaseLayer) _plot.findLayer(ImportReplay.ANNOTATION_LAYER);
		for (final Editable item : Collections.list(annotations.elements())) {
			((LabelWrapper) item).setColor(Color.ORANGE);
		}

		write("run.rep", ";TEXT: @E 22.7 0 0 N 21.5 0 0 W buoy\n" + ";TEXT: @E 22.8 0 0 N 21.5 0 0 W buoy\n"
				+ ";TEXT: @E 22.9 0 0 N 21.5 0 0 W wreck\n" + ";TEXT: @E 22.9 0 0 N 21.5 0 0 W new\n");
		RepReloader.reload(source, _plot, _registry);

		assertEquals(4, annotations.size());
		for (final Editable item : Collections.list(annotations.elements())) {
			final LabelWrapper label = (LabelWrapper) item;
			assertTrue(label.getLocation().getLat() > 22.5, "new positions");
			if (!"new".equals(label.getLabel())) {
				assertEquals(Color.ORANGE, label.getColor(), label.getLabel() + " keeps its colour");
			}
		}
	}

	@Test
	public void testUnchangedFileTwentyTimes() throws Exception {
		final Path file = write("run.rep",
				fix("050000", "NELSON", 22) + fix("050100", "NELSON", 22.1) + sensor("050000", "NELSON", "S1", 90)
						+ sensor("050100", "NELSON", "S1", 91) + ";TEXT: @E 21.7 0 0 N 21.5 0 0 W start\n"
						+ ";NARRATIVE: 951212 050000 NELSON hello\n"
						+ ";STATE: 951212 050000.000 NELSON pitch 1 degs\n");
		final RepSource source = load(file);
		track("NELSON").setColor(Color.BLUE);
		final String before = dpf(_plot);
		final List<String> layers = names(_plot);
		for (int i = 0; i < 20; i++) {
			final ReloadPlan plan = RepReloader.reload(source, _plot, _registry);
			assertEquals(List.of(), plan.getRemoved());
		}
		assertEquals(layers, names(_plot));
		assertEquals(before, dpf(_plot), "an unchanged file leaves the plot as it was");
		assertEquals(1, track("NELSON").getSensors().size());
	}

	@Test
	public void testFailuresChangeNothing() throws Exception {
		final Path file = write("run.rep", fix("050000", "NELSON", 22));
		final RepSource source = load(file);
		final String before = dpf(_plot);

		write("run.rep", "; just a comment\n");
		assertThrows(ReloadException.class, () -> RepReloader.reload(source, _plot, _registry), "no data");
		write("run.rep", "rubbish line\n");
		assertThrows(ReloadException.class, () -> RepReloader.reload(source, _plot, _registry), "nothing readable");
		Files.delete(file);
		final ReloadException e = assertThrows(ReloadException.class,
				() -> RepReloader.reload(source, _plot, _registry));
		assertTrue(e.getMessage().startsWith("Can't find"), e.getMessage());
		assertEquals(before, dpf(_plot));
	}

	@Test
	public void testSensorOnlyFile() throws Exception {
		load(write("tracks.rep", fix("050000", "NELSON", 22) + fix("050200", "NELSON", 22.2)));
		final RepSource sensors = load(write("cuts.rep",
				sensor("050000", "NELSON", "S1", 90) + sensor("050100", "NELSON", "S1", 91)));
		final TrackWrapper nelson = track("NELSON");
		final SensorWrapper s1 = (SensorWrapper) nelson.getSensors().elements().nextElement();
		s1.setName("Bow array");
		s1.setColor(Color.MAGENTA);
		nelson.setName("Flagship");

		write("cuts.rep", sensor("050000", "NELSON", "S1", 100) + sensor("050100", "NELSON", "S1", 101)
				+ sensor("050200", "NELSON", "S1", 102));
		RepReloader.reload(sensors, _plot, _registry);

		assertEquals(1, nelson.getSensors().size(), "the same sensor");
		assertSame(s1, nelson.getSensors().elements().nextElement());
		assertEquals("Bow array", s1.getName());
		assertEquals(Color.MAGENTA, s1.getColor());
		assertEquals(3, s1.size());
		assertEquals(100, ((SensorContactWrapper) s1.elements().nextElement()).getBearing(), 1e-6);
		assertEquals(2, nelson.numFixes(), "the track is left alone");
	}

	@Test
	public void testSensorWithNoHostAndARange() throws Exception {
		load(write("tracks.rep", fix("050000", "NELSON", 22)));
		final RepSource cuts = load(write("cuts.rep", sensor("050000", "UNKNOWN_HOST", "S1", 90)));
		final SensorWrapper s1 = (SensorWrapper) track("NELSON").getSensors().elements().nextElement();
		assertSame(track("NELSON"), s1.getHost());
		// the user gave a range for cuts that had none... which a real load records
		final RepSource withRange = new RepSource(cuts.getPath(), cuts.getAnswers());
		withRange.setLinks(cuts.getLinks());
		withRange.addSensorRange("UNKNOWN_HOST", "S1", new WorldDistance(3, WorldDistance.KM));

		write("cuts.rep", sensor("050000", "UNKNOWN_HOST", "S1", 95) + sensor("050100", "UNKNOWN_HOST", "S1", 96));
		RepReloader.reload(withRange, _plot, _registry);
		assertEquals(2, s1.size(), "found its host by the name in the file");
		final SensorContactWrapper cut = (SensorContactWrapper) s1.elements().nextElement();
		assertEquals(3, cut.getRange().getValueIn(WorldDistance.KM), 1e-6, "the range given at import");
	}

	@Test
	public void testTwoFilesFeedOneTrack() throws Exception {
		final RepSource first = load(write("a.rep", fix("050000", "NELSON", 22)));
		final RepSource second = load(write("b.rep", fix("050100", "NELSON", 22.1)));
		final String before = dpf(_plot);
		final ReloadException e1 = assertThrows(ReloadException.class,
				() -> RepReloader.reload(first, _plot, _registry));
		assertTrue(e1.getMessage().contains("NELSON"), e1.getMessage());
		assertThrows(ReloadException.class, () -> RepReloader.reload(second, _plot, _registry));
		assertEquals(before, dpf(_plot));
	}

	@Test
	public void testDeletedItemsComeBack() throws Exception {
		final Path file = write("run.rep", fix("050000", "NELSON", 22) + sensor("050000", "NELSON", "S1", 90));
		final RepSource source = load(file);
		_plot.removeThisLayer(track("NELSON"));
		assertTrue(source.hasItemsIn(_plot) == false, "nothing left to right-click");
		RepReloader.reload(source, _plot, _registry);
		assertNotNull(track("NELSON"));
		assertEquals(1, track("NELSON").getSensors().size());
		assertTrue(source.hasItemsIn(_plot));
	}

	@Test
	public void testStateValuesReplaced() throws Exception {
		final StateKey pitch = new StateKey("pitch", "degs");
		final StateKey roll = new StateKey("roll", "degs");
		final Path file = write("run.rep", fix("050000", "NELSON", 22) + fix("050100", "NELSON", 22.1)
				+ ";STATE: 951212 050000.000 NELSON pitch 1 degs roll 2 degs\n");
		final RepSource source = load(file);
		write("run.rep", fix("050000", "NELSON", 22) + fix("050100", "NELSON", 22.1)
				+ ";STATE: 951212 050000.000 NELSON pitch 5 degs\n"
				+ ";STATE: 951212 050100.000 NELSON pitch 6 degs\n");
		RepReloader.reload(source, _plot, _registry);
		final PlatformStates values = PlatformStates.of(track("NELSON"));
		assertEquals(List.of(pitch), values.keys(), "roll is no longer in the file");
		assertEquals(2, values.readings(pitch).size());
		assertFalse(values.keys().contains(roll));
	}

	@Test
	public void testNothingAskedAndAnswersKept() throws Exception {
		// first load: DR, as the user chose
		ImportReplay.initialise(new ImportReplayTest.TestParent(ImportReplay.IMPORT_AS_DR, null));
		final Path file = write("run.rep", fix("050000", "NELSON", 22) + fix("050100", "NELSON", 22.1));
		final RepSource source = load(file);
		assertEquals(ImportReplay.IMPORT_AS_DR, source.getAnswers().importMode);
		// a reload doesn't ask, even if the preference now says to
		ImportReplay.initialise(null);
		write("run.rep", fix("050000", "NELSON", 22) + fix("050100", "NELSON", 22.1) + fix("050000", "HOOD", 22));
		RepReloader.reload(source, _plot, _registry);
		assertNotNull(track("HOOD"));
		assertEquals(2, track("NELSON").numFixes());
	}

	@Test
	public void testSourceForItems() throws Exception {
		final RepSource source = load(write("run.rep", fix("050000", "NELSON", 22)
				+ sensor("050000", "NELSON", "S1", 90) + ";TEXT: @E 21.7 0 0 N 21.5 0 0 W start\n"));
		final TrackWrapper nelson = track("NELSON");
		assertSame(source, _registry.sourceFor(nelson));
		assertSame(source, _registry.sourceFor(fixes(nelson).get(0)));
		final SensorWrapper s1 = (SensorWrapper) nelson.getSensors().elements().nextElement();
		assertSame(source, _registry.sourceFor(s1));
		assertSame(source, _registry.sourceFor(s1.elements().nextElement()));
		final Layer annotations = _plot.findLayer(ImportReplay.ANNOTATION_LAYER);
		assertSame(source, _registry.sourceFor(annotations.elements().nextElement()));
		assertNull(_registry.sourceFor(new LabelWrapper("x", new WorldLocation(1, 1, 0), Color.RED)));
	}
}
