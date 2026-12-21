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

package Debrief.Testing;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Enumeration;
import java.util.TimeZone;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import Debrief.ReaderWriter.Replay.ImportReplay;
import Debrief.ReaderWriter.Replay.ImportReplayTest;
import Debrief.ReaderWriter.XML.DebriefXMLReaderWriter;
import Debrief.Wrappers.SensorContactWrapper;
import Debrief.Wrappers.SensorWrapper;
import Debrief.Wrappers.TrackWrapper;
import MWC.Algorithms.Projections.FlatProjection;
import MWC.GUI.Editable;
import MWC.GUI.Layers;
import MWC.GUI.Canvas.ExtendedCanvasAdapter;
import MWC.GenericData.HiResDate;
import MWC.GenericData.WorldArea;

/**
 * Golden-image tests of plot rendering, as Debrief NG draws a plot: the
 * sample plots are loaded through the legacy importers (REP, DSF and DPF),
 * projected with {@link FlatProjection} (NG's default) fitted to the window,
 * and painted by Debrief's own canvas ({@link ExtendedCanvasAdapter}) onto a
 * {@link BufferedImage}. No Eclipse, SWT or GeoTools is involved, so these run
 * in the plain plugin build, headless.
 *
 * <p>
 * They catch a change to how tracks, sensors, planning legs, shapes and labels
 * are drawn: a wrapper's paint code, the canvas, the projection or Java 2D.
 * They don't cover what only the RCP editor draws (the SWT canvas, GeoTools
 * charts, the time-highlighter), which {@code MapScreenshotTest} in
 * {@code org.mwc.debrief.ui.test} checks, nor narratives, which are not drawn
 * on the plot.
 *
 * <p>
 * The per-pixel colour tolerance is Lite's {@code MapRenderingTest}'s, but
 * fewer pixels may differ (see {@link #MAX_DIFFERENT}). References are made on
 * CI's Linux runner (fonts differ between machines). macOS needs its own set;
 * until one is committed these tests are skipped on a Mac, and write their
 * images to the failure folder so the set can be made from CI's artifact. See
 * {@code test_data/golden/README.md}.
 */
public class PlotRenderingTest {

	/** largest per-channel colour difference that still counts as the same pixel */
	static final int CHANNEL_TOLERANCE = 48;

	/**
	 * largest share of different pixels that still passes: 0.01%, 48 pixels at
	 * 800x600. Tighter than Lite's 0.2%: these plots are mostly thin lines, and
	 * at 0.2% a whole sensor's bearings turned by 1 degree (about 150 pixels)
	 * would pass. {@link #testDetectsBearingChange} checks this.
	 */
	static final double MAX_DIFFERENT = 0.0001;

	private static final int WIDTH = 800;

	private static final int HEIGHT = 600;

	private static final String SAMPLES = "../org.mwc.cmap.combined.feature/root_installs/sample_data/";

	private static TimeZone _oldZone;

	@BeforeAll
	public static void setUp() {
		// REP fixes as "over the ground", without asking (as the other REP tests do)
		ImportReplay.initialise(new ImportReplayTest.TestParent(ImportReplay.IMPORT_AS_OTG, 0L));
		// time labels are drawn in the default zone: fix it, or the images depend
		// on where the test runs
		_oldZone = TimeZone.getDefault();
		TimeZone.setDefault(TimeZone.getTimeZone("GMT"));
	}

	@AfterAll
	public static void tearDown() {
		TimeZone.setDefault(_oldZone);
	}

	/** load these sample files, in order, into one set of layers */
	static Layers load(final String... files) throws Exception {
		final Layers layers = new Layers();
		for (final String name : files) {
			final File file = new File(SAMPLES, name);
			assertTrue(file.isFile(), "sample file " + file + " exists");
			if (name.endsWith(".dpf")) {
				// the plot's layers, without the RCP-only parts of the file (view, tote)
				final String plot = new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);
				final String xml = plot.substring(plot.indexOf("<layers"),
						plot.indexOf("</layers>") + "</layers>".length());
				new DebriefXMLReaderWriter(null).importThis(name,
						new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8)), layers);
			} else {
				try (InputStream is = new FileInputStream(file)) {
					final ImportReplay importer = new ImportReplay();
					importer.importThis(file.getPath(), is, layers);
					// as the import manager does: put sensor cuts onto their host tracks
					importer.storePendingSensors();
					// and show them, as NG does when the user accepts the sensor import
					showSensors(layers);
				}
			}
		}
		assertNotNull(layers.getBounds(), "plot has bounds");
		return layers;
	}

	/** draw the layers, fitted to the window, as NG's plot editor does */
	static BufferedImage render(final Layers layers, final int width, final int height) {
		return renderIn(layers, layers.getBounds(), width, height);
	}

	/** draw the layers with the window fitted to this area */
	static BufferedImage renderIn(final Layers layers, final WorldArea area, final int width, final int height) {
		final FlatProjection projection = new FlatProjection();
		projection.setScreenArea(new Dimension(width, height));
		projection.setDataArea(area);
		// the 10% margin NG's plot editor puts around the data
		projection.setDataBorder(1.1);
		projection.zoom(0);

		final BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
		final Graphics2D g = image.createGraphics();
		try {
			g.setColor(Color.WHITE);
			g.fillRect(0, 0, width, height);
			// fixed hints, so the output does not depend on the machine's defaults
			g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
			g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_OFF);
			g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);

			final ExtendedCanvasAdapter dest = new PinnedFontCanvas(projection, g);
			dest.setLineWidth(2f);
			dest.startDraw(g);
			layers.paint(dest);
			dest.endDraw(g);
		} finally {
			g.dispose();
		}
		return image;
	}

	/**
	 * the font every label is drawn in, whatever font the plot asks for: a
	 * plot's "Arial" resolves to a different font on each machine (Inter,
	 * DejaVu Sans, Helvetica...), and on CI that alone changed 0.1-0.9% of the
	 * pixels, as much as a real regression. Liberation Sans, under the SIL Open
	 * Font License (test_data/fonts/OFL.txt).
	 */
	private static final String PINNED_FONT = "test_data/fonts/LiberationSans-Regular.ttf";

	private static Font _pinned;

	private static synchronized Font pinnedFont() {
		if (_pinned == null) {
			try (InputStream is = new FileInputStream(PINNED_FONT)) {
				_pinned = Font.createFont(Font.TRUETYPE_FONT, is);
			} catch (final Exception e) {
				throw new IllegalStateException("Can't load " + PINNED_FONT, e);
			}
		}
		return _pinned;
	}

	/** the canvas, with every font replaced by the pinned one at the same size and style */
	private static final class PinnedFontCanvas extends ExtendedCanvasAdapter {
		PinnedFontCanvas(final FlatProjection projection, final Graphics2D g) {
			super(projection, g, Color.WHITE);
		}

		private static Font pin(final Font font) {
			return font == null ? null : pinnedFont().deriveFont(font.getStyle(), font.getSize2D());
		}

		@Override
		public void drawText(final Font theFont, final String theStr, final int x, final int y) {
			super.drawText(pin(theFont), theStr, x, y);
		}

		@Override
		public int getStringHeight(final Font theFont) {
			return super.getStringHeight(pin(theFont));
		}

		@Override
		public int getStringWidth(final Font theFont, final String theString) {
			return super.getStringWidth(pin(theFont), theString);
		}

		@Override
		public void setFont(final Font theFont) {
			super.setFont(pin(theFont));
		}
	}

	private static void check(final String name, final Layers layers) throws Exception {
		check(name, render(layers, WIDTH, HEIGHT));
	}

	private static void check(final String name, final BufferedImage image) throws Exception {
		final String path = "plot/" + name + ".png";
		if (!GoldenFile.isRegenerating() && System.getProperty("os.name", "").toLowerCase().startsWith("mac")
				&& !GoldenImage.goldenFile(path).isFile()) {
			// no macOS reference yet: keep the image for whoever adds one, and skip
			final File out = new File(GoldenImage.failureDir(), "plot_" + name + "-actual.png");
			out.getParentFile().mkdirs();
			ImageIO.write(image, "png", out);
			// and say how far it is from the Linux reference, to show whether a macOS
			// set is needed at all
			final File linux = new File(GoldenFile.dir(), path);
			String fromLinux = "";
			if (linux.isFile()) {
				final GoldenImage.Comparison c = GoldenImage.compare(ImageIO.read(linux), image, CHANNEL_TOLERANCE);
				fromLinux = String.format("; %d pixels (%.3f%%) differ from the Linux reference", c.differentPixels,
						100 * c.fraction());
			}
			final String message = "No macOS reference for " + path + " yet; actual image written to " + out
					+ fromLinux;
			System.out.println(message);
			Assumptions.abort(message);
		}
		GoldenImage.assertMatches(path, image, CHANNEL_TOLERANCE, MAX_DIFFERENT);
	}

	/** two REP tracks: lines, symbols, labels and the name at the start */
	@Test
	public void testRepTracks() throws Exception {
		check("boat1_boat2_rep", load("boat1.rep", "boat2.rep"));
	}

	/** REP tracks with two sensors' bearing lines (DSF) */
	@Test
	public void testSensors() throws Exception {
		final Layers layers = load("sen_tracks.rep", "sen_frig_sensor.dsf", "sen_ssk_sensor.dsf");
		assertTrue(countSensors(layers) >= 2, "sensors loaded onto their host tracks");
		check("sen_tracks_sensors", layers);
	}

	/** planning legs (composite track) from REP: range/speed and speed/time legs */
	@Test
	public void testPlanningLegsRep() throws Exception {
		check("planning_tracks_rep", load("planning_tracks.rep"));
	}

	/** planning legs from a saved plot (DPF) */
	@Test
	public void testPlanningLegsDpf() throws Exception {
		check("composite_track_dpf", load("compositeTrack.dpf"));
	}

	/**
	 * the AEUK REP features: interpolated track, per-phase line styles, range
	 * rings, sensor arcs and detection-probability bands
	 */
	@Test
	public void testAeukFeatures() throws Exception {
		check("aeuk_features_rep", load("aeuk_features.rep"));
	}

	/** REP shapes, TMA solutions and symbols */
	@Test
	public void testShapes() throws Exception {
		check("shapes_rep", load("shapes.rep"));
	}

	/**
	 * the sensors plot filtered to a 20-minute period, as stepping the time
	 * controller with a filter does: only that period's fixes and cuts are drawn.
	 * The period starts 90 minutes into the Frigate's track, while both sensors
	 * hold cuts
	 */
	@Test
	public void testTimeFiltered() throws Exception {
		final Layers layers = load("sen_tracks.rep", "sen_frig_sensor.dsf", "sen_ssk_sensor.dsf");
		// fit to the whole plot first, so the filtered image keeps the same view
		final BufferedImage whole = render(layers, WIDTH, HEIGHT);
		final TrackWrapper frigate = (TrackWrapper) layers.findLayer("Frigate");
		assertNotNull(frigate, "Frigate track loaded");
		final long start = frigate.getStartDTG().getDate().getTime() + 90 * 60 * 1000L;
		final HiResDate from = new HiResDate(start);
		final HiResDate to = new HiResDate(start + 20 * 60 * 1000L);
		final WorldArea wholeArea = new WorldArea(layers.getBounds());
		filter(layers, from, to);
		final BufferedImage image = renderIn(layers, wholeArea, WIDTH, HEIGHT);
		assertTrue(GoldenImage.compare(whole, image, CHANNEL_TOLERANCE).fraction() > MAX_DIFFERENT,
				"filtering hides part of the plot");
		check("sen_tracks_filtered", image);
	}

	/**
	 * rendering is deterministic: the same plot drawn twice gives identical
	 * pixels, so a failure is a real change, not noise within one machine
	 */
	@Test
	public void testDeterministic() throws Exception {
		final BufferedImage a = render(load("aeuk_features.rep"), WIDTH, HEIGHT);
		final BufferedImage b = render(load("aeuk_features.rep"), WIDTH, HEIGHT);
		assertEquals(0, GoldenImage.compare(a, b, 0).differentPixels, "identical renders");
	}

	/**
	 * the tolerance is tight enough to catch a small regression: the Frigate's
	 * main sensor (47 cuts) with its bearings turned by 1 degree fails the
	 * comparison. (A sensor with only a few short cuts turned by 1 degree moves
	 * too few pixels to fail: the limit is a share of the whole image.)
	 */
	@Test
	public void testDetectsBearingChange() throws Exception {
		final Layers layers = load("sen_tracks.rep", "sen_frig_sensor.dsf", "sen_ssk_sensor.dsf");
		final BufferedImage base = render(layers, WIDTH, HEIGHT);
		final SensorWrapper sensor = sensor(layers, "Frigate_Optic");
		assertNotNull(sensor, "a sensor to change");
		final Enumeration<Editable> cuts = sensor.elements();
		while (cuts.hasMoreElements()) {
			final SensorContactWrapper cut = (SensorContactWrapper) cuts.nextElement();
			cut.setBearing(cut.getBearing() + 1);
		}
		final BufferedImage changed = render(layers, WIDTH, HEIGHT);
		final GoldenImage.Comparison c = GoldenImage.compare(base, changed, CHANNEL_TOLERANCE);
		assertTrue(c.fraction() > MAX_DIFFERENT,
				"a 1-degree bearing change should exceed the limit, but only " + c.differentPixels + " pixels differ");
	}

	/** filter every track (and its sensors) to the period */
	private static void filter(final Layers layers, final HiResDate from, final HiResDate to) {
		for (int i = 0; i < layers.size(); i++) {
			if (layers.elementAt(i) instanceof TrackWrapper) {
				((TrackWrapper) layers.elementAt(i)).filterListTo(from, to);
			}
		}
	}

	private static void showSensors(final Layers layers) {
		for (int i = 0; i < layers.size(); i++) {
			if (layers.elementAt(i) instanceof TrackWrapper) {
				final Enumeration<Editable> sensors = ((TrackWrapper) layers.elementAt(i)).getSensors().elements();
				while (sensors.hasMoreElements()) {
					((SensorWrapper) sensors.nextElement()).setVisible(true);
				}
			}
		}
	}

	private static int countSensors(final Layers layers) {
		int n = 0;
		for (int i = 0; i < layers.size(); i++) {
			if (layers.elementAt(i) instanceof TrackWrapper) {
				final Enumeration<Editable> sensors = ((TrackWrapper) layers.elementAt(i)).getSensors().elements();
				while (sensors.hasMoreElements()) {
					sensors.nextElement();
					n++;
				}
			}
		}
		return n;
	}

	private static SensorWrapper sensor(final Layers layers, final String name) {
		for (int i = 0; i < layers.size(); i++) {
			if (layers.elementAt(i) instanceof TrackWrapper) {
				final Enumeration<Editable> sensors = ((TrackWrapper) layers.elementAt(i)).getSensors().elements();
				while (sensors.hasMoreElements()) {
					final SensorWrapper sensor = (SensorWrapper) sensors.nextElement();
					if (name.equals(sensor.getName())) {
						return sensor;
					}
				}
			}
		}
		return null;
	}
}
