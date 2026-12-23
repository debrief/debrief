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
package Debrief.ReaderWriter.XML.extensions;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Color;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import Debrief.GUI.Frames.Session;
import Debrief.ReaderWriter.XML.DebriefXMLReaderWriter;
import Debrief.Wrappers.FixWrapper;
import Debrief.Wrappers.TrackWrapper;
import Debrief.Wrappers.Extensions.PlatformStates;
import Debrief.Wrappers.Extensions.PlatformStates.Reading;
import Debrief.Wrappers.Extensions.PlatformStates.StateKey;
import Debrief.Wrappers.Track.LightweightTrackWrapper;
import MWC.GUI.BaseLayer;
import MWC.GUI.Layers;
import MWC.GUI.ToolParent;
import MWC.GenericData.HiResDate;
import MWC.GenericData.WorldLocation;
import MWC.TacticalData.Fix;

/** state values in a saved plot (#1415) */
public class StateDataHandlerTest {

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

	private static final StateKey PITCH = new StateKey("pitch", "degs");
	private static final StateKey NOISE = new StateKey("radiated noise", "dB re 1uPa");
	private static final long T0 = 818744400000L;

	private static FixWrapper fix(final long time) {
		return new FixWrapper(new Fix(new HiResDate(time), new WorldLocation(22, -21, 0), 1, 2));
	}

	private static List<Reading> readings(final int n, final double scale) {
		final List<Reading> res = new ArrayList<>();
		for (int i = 0; i < n; i++) {
			// times to the millisecond, and values that don't round neatly
			res.add(new Reading(T0 + i * 1001L, Math.sin(i) * scale));
		}
		return res;
	}

	private static String save(final Layers layers) {
		final ByteArrayOutputStream os = new ByteArrayOutputStream();
		DebriefXMLReaderWriter.exportThis(new MockSession(layers), os);
		return os.toString(StandardCharsets.UTF_8);
	}

	private static Layers open(final String plot) {
		final String layersXml = plot.substring(plot.indexOf("<layers"), plot.indexOf("</layers>") + "</layers>".length());
		final Layers res = new Layers();
		new DebriefXMLReaderWriter(null).importThis("test.dpf",
				new ByteArrayInputStream(layersXml.getBytes(StandardCharsets.UTF_8)), res);
		return res;
	}

	private static TrackWrapper track(final String name) {
		final TrackWrapper res = new TrackWrapper();
		res.setName(name);
		res.setColor(Color.red);
		res.addFix(fix(T0));
		res.addFix(fix(T0 + 60000));
		return res;
	}

	@Test
	public void testRoundTrip() {
		final Layers layers = new Layers();
		final TrackWrapper nelson = track("NELSON");
		PlatformStates.of(nelson).merge(PITCH, readings(10000, 7));
		PlatformStates.of(nelson).merge(NOISE, readings(50, 100));
		layers.addThisLayer(nelson);

		final BaseLayer blue = new BaseLayer();
		blue.setName("Blue");
		final LightweightTrackWrapper sub = new LightweightTrackWrapper("SUB1", true, true, Color.blue, 0);
		sub.add(fix(T0));
		sub.add(fix(T0 + 60000));
		PlatformStates.of(sub).merge(PITCH, readings(3, 2));
		blue.add(sub);
		layers.addThisLayer(blue);

		final Layers reopened = open(save(layers));
		final PlatformStates nelsonStates = PlatformStates.of((TrackWrapper) reopened.findLayer("NELSON"));
		assertEquals(List.of(PITCH, NOISE), nelsonStates.keys());
		assertSame(readings(10000, 7), nelsonStates.readings(PITCH));
		assertSame(readings(50, 100), nelsonStates.readings(NOISE));

		final LightweightTrackWrapper sub2 = (LightweightTrackWrapper) ((BaseLayer) reopened.findLayer("Blue"))
				.find("SUB1");
		assertSame(readings(3, 2), PlatformStates.of(sub2).readings(PITCH));
	}

	private static void assertSame(final List<Reading> expected, final List<Reading> actual) {
		assertEquals(expected.size(), actual.size());
		for (int i = 0; i < expected.size(); i++) {
			assertEquals(expected.get(i).getTime(), actual.get(i).getTime());
			assertEquals(expected.get(i).getValue(), actual.get(i).getValue(), "exactly the same value");
		}
	}

	@Test
	public void testNothingWrittenWithoutReadings() {
		final Layers layers = new Layers();
		final TrackWrapper never = track("NEVER");
		// the Outline asks for the data, which makes an empty store
		never.getAdditionalData();
		layers.addThisLayer(never);
		final TrackWrapper cleared = track("CLEARED");
		PlatformStates.of(cleared).merge(PITCH, readings(3, 1));
		PlatformStates.of(cleared).remove(PITCH);
		layers.addThisLayer(cleared);
		final TrackWrapper emptied = track("EMPTIED");
		PlatformStates.of(emptied).merge(PITCH, readings(3, 1));
		PlatformStates.of(emptied).clear();
		layers.addThisLayer(emptied);

		final String plot = save(layers);
		assertFalse(plot.contains("AdditionalData"), plot);
		assertFalse(plot.contains("DataFolder"), plot);

		// and they open as before
		final Layers reopened = open(plot);
		assertFalse(PlatformStates.of((TrackWrapper) reopened.findLayer("NEVER")).hasReadings());
		assertTrue(reopened.findLayer("CLEARED") instanceof TrackWrapper);
	}

	/** the layout that sensors' measured data already uses */
	@Test
	public void testLayout() {
		final Layers layers = new Layers();
		final TrackWrapper nelson = track("NELSON");
		PlatformStates.of(nelson).merge(PITCH, readings(3, 1));
		layers.addThisLayer(nelson);
		final String plot = save(layers);
		assertEquals(1, plot.split("<AdditionalData>", -1).length - 1, plot);
		assertTrue(plot.contains("<DataFolder Name=\"State\">"), plot);
		assertTrue(plot.contains("<TimeSeriesDouble Name=\"pitch\" Units=\"degs\">"), plot);
	}
}
