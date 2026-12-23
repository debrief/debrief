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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.awt.Color;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Enumeration;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import Debrief.ReaderWriter.Replay.RepSettings.Setting;
import Debrief.Wrappers.FixWrapper;
import Debrief.Wrappers.TrackWrapper;
import Debrief.Wrappers.Track.TrackSegment;
import MWC.GUI.Editable;
import MWC.GUI.Layers;
import MWC.GenericData.Duration;

/**
 * the ;;DEBRIEF_SETTING: lines of a REP file (#5467)
 */
public class RepSettingsTest {

	/** a parent whose preference is to ask, and which fails if anyone does */
	private static class NeverAsk extends ImportReplayTest.TestParent {
		NeverAsk() {
			super(ImportReplay.ASK_THE_AUDIENCE, 0L);
		}

		@Override
		public Long getSelectedImportFrequency(final String trackName) {
			return fail("asked for the interval of " + trackName);
		}

		@Override
		public ImportReplay.ProvidesModeSelector.ImportSettings getSelectedImportMode(final String trackName) {
			return fail("asked for the mode of " + trackName);
		}
	}

	private static final String SAMPLES = "../org.mwc.cmap.combined.feature/root_installs/sample_data";

	private static Object value(final String text) {
		final RepSettings settings = new RepSettings();
		return settings.get(settings.read(";;DEBRIEF_SETTING: " + text));
	}

	private static void refused(final String text, final String... expected) {
		final RepSettings settings = new RepSettings();
		final String message = assertThrows(IllegalArgumentException.class,
				() -> settings.read(";;DEBRIEF_SETTING: " + text), text).getMessage();
		for (final String part : expected) {
			assertTrue(message.contains(part), message);
		}
		assertTrue(settings.isEmpty(), "nothing stored for " + text);
	}

	private static double millis(final Object duration) {
		return ((Duration) duration).getValueIn(Duration.MILLISECONDS);
	}

	/** positions for a track, a second apart */
	private static String fixes(final String track, final int start, final int count) {
		final StringBuilder res = new StringBuilder();
		for (int i = start; i < start + count; i++) {
			res.append(String.format("951212 0500%02d.000 %s @C 22 11 10.63 N 21 41 52.37 W 269.7 2.0 0%n", i, track));
		}
		return res.toString();
	}

	private static int countFixes(final Layers layers, final String track) {
		final Enumeration<Editable> iter = ((TrackWrapper) layers.findLayer(track)).getPositionIterator();
		int res = 0;
		while (iter.hasMoreElements()) {
			assertTrue(iter.nextElement() instanceof FixWrapper);
			res++;
		}
		return res;
	}

	private static boolean isDR(final Layers layers, final String track) {
		return ((TrackSegment) ((TrackWrapper) layers.findLayer(track)).getSegments().first()).getPlotRelative();
	}

	private final Layers _layers = new Layers();
	private final RepSettings _plot = new RepSettings();
	// don't show the import problems
	private final ImportReplay _importer = new ImportReplay(runnable -> {
	});

	@BeforeEach
	void setUp() {
		ImportReplay.initialise(new NeverAsk());
		_importer.setPlotSettings(_plot);
	}

	@AfterEach
	void tearDown() {
		ImportReplay.initialise(null);
	}

	private List<String> load(final String text) {
		_importer.importThis("test.rep", new ByteArrayInputStream(text.getBytes(StandardCharsets.UTF_8)), _layers);
		return _importer.getImportProblems().getProblems();
	}

	@Test
	void readsEachSetting() {
		assertEquals("snail", value("display_mode snail"));
		assertEquals("range_rings", value("highlight_mode range_rings"));
		assertEquals("HHmm.ss", value("time_format HHmm.ss"));
		assertEquals("yy/MM/dd HH:mm", value("time_format yy/MM/dd HH:mm"));
		assertEquals("ddHHmm", value("narrative_time_format ddHHmm"));
		assertEquals(1000, millis(value("small_step 1 seconds")));
		assertEquals(90000, millis(value("large_step 1.5 minutes")));
		assertEquals(333, millis(value("auto_step 333 millis")));
		assertEquals(3600000, millis(value("snail_trail_length 1 hour")));
		assertEquals(false, value("snail_link_positions false"));
		assertEquals(true, value("snail_track_name true"));
		assertEquals(true, value("snail_fade_points TRUE"));
		assertEquals(20, value("snail_point_size 20"));
		assertEquals(0.5, value("snail_vector_stretch 0.5"));
		assertEquals(new Color(255, 0, 10), value("default_highlight_color 255, 0,10"));
		assertEquals(0, value("default_highlight_size 0"));
		assertEquals(4d, value("symbol_highlight_scale huge"));
		assertEquals(ImportReplay.IMPORT_AS_DR, value("import_mode dr"));
		assertEquals(0L, value("import_interval all"));
		assertEquals(5000L, value("import_interval 5 seconds"));
		assertEquals("m", value("range_units m"));
	}

	@Test
	void namesAndValuesIgnoreCaseAndQuotes() {
		assertEquals("snail", value("Display_Mode   \"SNAIL\""));
		assertEquals("yy/MM/dd HH:mm:ss", value("time_format \"yy/MM/dd HH:mm:ss\""));
		final RepSettings settings = new RepSettings();
		assertEquals(Setting.DISPLAY_MODE, settings.read("  ;;debrief_setting:display_mode normal"));
	}

	@Test
	void refusesWrongValuesAndSaysWhatIsAllowed() {
		refused("display_mode snial", "display_mode", "normal, snail");
		refused("display_mode", "normal, snail");
		refused("colour_scheme dark", "not recognised", "display_mode", "range_units");
		refused("", "not recognised");
		refused("time_format hhmm.ss", "HHmm.ss");
		refused("time_format HHMM", "HHmm");
		refused("small_step 0 seconds", "above zero");
		refused("small_step -1 seconds", "above zero");
		refused("small_step 10", "seconds");
		refused("small_step 10 secs", "seconds");
		refused("small_step NaN seconds", "above zero");
		refused("small_step 1d seconds", "above zero");
		refused("auto_step 7 seconds", "5 Secs, 10 Secs");
		refused("snail_link_positions yes", "true, false");
		refused("snail_point_size 0", "1 to 20");
		refused("snail_point_size 21", "1 to 20");
		refused("snail_point_size 99999999999", "1 to 20");
		refused("snail_vector_stretch -1", "zero or more");
		refused("default_highlight_color red", "255,0,0");
		refused("default_highlight_color 256,0,0", "255,0,0");
		refused("default_highlight_color 1,2,3,4", "255,0,0");
		refused("symbol_highlight_scale 2.5", "Small, Medium, Large, Huge");
		refused("import_mode ask", "OTG, DR");
		refused("import_interval none", "all, or");
		refused("range_units yards", "yd, kyd, nm, km, m");
	}

	@Test
	void eachWrongLineIsReportedOnceAndTheRestLoads() {
		final List<String> problems = load(";;DEBRIEF_SETTING: display_mode snial\n" //
				+ ";;DEBRIEF_SETTING: small_step 1 seconds\n" //
				+ ";;DEBRIEF_SETTING display_mode snail\n" //
				+ ";;DEBRIEF_SETTING: import_mode OTG\n" + fixes("NEL", 0, 5) //
				+ ";;DEBRIEF_SETTING: large_step 10 fortnights\n");

		assertEquals(3, problems.size(), problems.toString());
		assertTrue(problems.get(0).startsWith("Line 1: "), problems.get(0));
		assertTrue(problems.get(1).startsWith("Line 3: "), problems.get(1));
		assertTrue(problems.get(2).startsWith("Line 10: "), problems.get(2));
		assertEquals(5, countFixes(_layers, "NEL"));

		final RepSettings loaded = _importer.takeLoadedSettings();
		assertNull(loaded.get(Setting.DISPLAY_MODE));
		assertNull(loaded.get(Setting.LARGE_STEP));
		assertEquals(1000, millis(loaded.get(Setting.SMALL_STEP)));
		assertNull(_importer.takeLoadedSettings(), "only given once");
	}

	@Test
	void lastLineWinsAndThreeSemicolonsSwitchOff() {
		assertTrue(load(";;DEBRIEF_SETTING: display_mode snail\n;;DEBRIEF_SETTING: display_mode normal\n"
				+ ";;;DEBRIEF_SETTING: display_mode snail\n").isEmpty());
		assertEquals("normal", _importer.takeLoadedSettings().get(Setting.DISPLAY_MODE));
	}

	@Test
	void ignoredUnlessAskedFor() {
		_importer.setPlotSettings(null);
		ImportReplay.initialise(new ImportReplayTest.TestParent(ImportReplay.IMPORT_AS_OTG, 0L));
		assertTrue(load(";;DEBRIEF_SETTING: import_mode DR\n;;DEBRIEF_SETTING: nonsense\n" + fixes("NEL", 0, 3))
				.isEmpty());
		assertNull(_importer.takeLoadedSettings());
		assertFalse(isDR(_layers, "NEL"));
	}

	@Test
	void importModeReplacesTheQuestion() {
		assertTrue(load(";;DEBRIEF_SETTING: import_mode OTG\n" + fixes("NEL", 0, 10) + fixes("COL", 0, 10)).isEmpty());
		assertEquals(10, countFixes(_layers, "NEL"));
		assertEquals(10, countFixes(_layers, "COL"));
		assertFalse(isDR(_layers, "NEL"));
	}

	@Test
	void drImport() {
		assertTrue(load(";;DEBRIEF_SETTING: import_mode DR\n" + fixes("NEL", 0, 10)).isEmpty());
		assertTrue(isDR(_layers, "NEL"));
	}

	@Test
	void importSettingsLastForLaterFiles() {
		load(";;DEBRIEF_SETTING: import_interval 5 seconds\n");
		assertTrue(_layers.size() == 0, "just settings");
		assertTrue(load(fixes("NEL", 0, 10)).isEmpty());
		assertEquals(2, countFixes(_layers, "NEL"), "0 and 5 secs");

		// and for more positions for a track we have
		load(fixes("NEL", 20, 10));
		assertEquals(4, countFixes(_layers, "NEL"));
	}

	@Test
	void drCannotHaveAnInterval() {
		// whichever comes first
		for (final String lines : new String[] {
				";;DEBRIEF_SETTING: import_mode DR\n;;DEBRIEF_SETTING: import_interval 5 seconds\n",
				";;DEBRIEF_SETTING: import_interval 5 seconds\n;;DEBRIEF_SETTING: import_mode DR\n" }) {
			_layers.clear();
			final List<String> problems = load(lines + fixes("NEL", 0, 10));
			assertEquals(1, problems.size(), problems.toString());
			assertTrue(problems.get(0).contains("[;;DEBRIEF_SETTING: import_interval 5 seconds]"), problems.get(0));
			assertTrue(isDR(_layers, "NEL"));
			assertEquals(10, countFixes(_layers, "NEL"));
		}
	}

	@Test
	void drReplacesAnEarlierFilesInterval() {
		load(";;DEBRIEF_SETTING: import_interval 5 seconds\n");
		assertTrue(load(";;DEBRIEF_SETTING: import_mode DR\n" + fixes("NEL", 0, 10)).isEmpty());
		assertTrue(isDR(_layers, "NEL"));
		assertEquals(10, countFixes(_layers, "NEL"));
		assertNull(_plot.get(Setting.IMPORT_INTERVAL));
	}

	@Test
	void importSettingsMustComeFirst() {
		final List<String> problems = load(";;DEBRIEF_SETTING: import_mode OTG\n" + fixes("NEL", 0, 2)
				+ ";;DEBRIEF_SETTING: import_mode DR\n;;DEBRIEF_SETTING: display_mode snail\n" + fixes("COL", 0, 2));
		assertEquals(1, problems.size(), problems.toString());
		assertTrue(problems.get(0).startsWith("Line 4: import_mode must come before the first position"),
				problems.get(0));
		assertFalse(isDR(_layers, "COL"));
		assertEquals("snail", _importer.takeLoadedSettings().get(Setting.DISPLAY_MODE), "others can be anywhere");
	}

	@Test
	void commentsDontStopAPaste() {
		final String settings = ";;DEBRIEF_SETTING: display_mode snail\n".repeat(8);
		assertTrue(ImportReplay.isContentImportable(settings + fixes("NEL", 0, 3)));
		assertTrue(ImportReplay.isContentImportable(";; my track\n" + fixes("NEL", 0, 3)));
		assertFalse(ImportReplay.isContentImportable(settings), "nothing to paste");
		assertFalse(ImportReplay.isContentImportable(";; dear all\nsee you on Monday"));
	}

	/** watch_file belongs to the file that holds it, not to the plot (#1793) */
	@Test
	void watchFileBelongsToTheFile() {
		assertEquals(Boolean.TRUE, value("watch_file true"));
		assertEquals(Boolean.FALSE, value("watch_file FALSE"));
		refused("watch_file yes", "watch_file", "true, false");

		assertEquals(List.of(), load(";;DEBRIEF_SETTING: import_mode OTG\n;;DEBRIEF_SETTING: watch_file true\n" + fixes("NELSON", 0, 2)));
		assertEquals(Boolean.TRUE, _importer.takeLoadedSettings().get(Setting.WATCH_FILE));
		assertNull(_plot.get(Setting.WATCH_FILE), "the next file isn't watched because of this one");

		// another file, without the line
		load(fixes("HOOD", 0, 2));
		assertNull(_importer.takeLoadedSettings().get(Setting.WATCH_FILE));

		// a file with no data can't be watched
		final List<String> problems = load(";;DEBRIEF_SETTING: watch_file true\n;; nothing else\n");
		assertEquals(1, problems.size(), problems.toString());
		assertTrue(problems.get(0).contains("watch_file has no effect in a file with no data"), problems.get(0));
		final RepSettings loaded = _importer.takeLoadedSettings();
		assertTrue(loaded == null || loaded.get(Setting.WATCH_FILE) == null);
	}

	/**
	 * files without settings load as they did: the same data, and the same problems,
	 * with the settings lines read or ignored
	 */
	@Test
	void sampleFilesAreUnchanged() throws Exception {
		ImportReplay.initialise(new ImportReplayTest.TestParent(ImportReplay.IMPORT_AS_OTG, 0L));
		final List<File> files = new ArrayList<>();
		for (final String folder : new String[] { SAMPLES, SAMPLES + "/S2R", SAMPLES + "/other_formats" }) {
			files.addAll(Arrays.asList(new File(folder).listFiles((dir, name) -> name.toLowerCase().endsWith(".rep")
					&& !name.equals("display_settings.rep"))));
		}
		assertTrue(files.size() > 10, "found the samples");
		for (final File file : files) {
			assertEquals(describe(file, null), describe(file, new RepSettings()), file.getName());
		}
	}

	private static String describe(final File file, final RepSettings settings) throws Exception {
		final Layers layers = new Layers();
		final ImportReplay importer = new ImportReplay(runnable -> {
		});
		importer.setPlotSettings(settings);
		try (FileInputStream stream = new FileInputStream(file)) {
			importer.importThis(file.getPath(), stream, layers);
		}
		final StringBuilder res = new StringBuilder();
		res.append(importer.getImportProblems().getProblems()).append('\n');
		for (int i = 0; i < layers.size(); i++) {
			res.append(layers.elementAt(i).getName()).append(' ').append(layers.elementAt(i).getBounds());
			int count = 0;
			final Enumeration<Editable> items = layers.elementAt(i).elements();
			while (items.hasMoreElements()) {
				items.nextElement();
				count++;
			}
			res.append(' ').append(count).append('\n');
		}
		return res.toString();
	}
}
