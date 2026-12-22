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

package MWC.GUI.Tools.Chart;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Component;
import java.awt.Dimension;
import java.io.File;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import MWC.Algorithms.PlainProjection;
import MWC.Algorithms.Projections.FlatProjection;
import MWC.GUI.CanvasType;
import MWC.GUI.HasEditables;
import MWC.GUI.Layers;
import MWC.GUI.PlainChart;
import MWC.GUI.ToolParent;
import MWC.GUI.Canvas.MetafileCanvas;
import MWC.GUI.Canvas.MockCanvasType;
import MWC.GUI.Tools.Action;
import MWC.GenericData.WorldArea;
import MWC.GenericData.WorldLocation;

/**
 * Where a WMF export goes, and what it is called.
 */
public class WriteMetafileTest {

	private static class Canvas extends MockCanvasType {
		private final PlainProjection _projection = new FlatProjection();

		Canvas() {
			_projection.setScreenArea(new Dimension(400, 300));
			_projection.setDataArea(new WorldArea(new WorldLocation(1, 0, 0), new WorldLocation(0, 1, 0)));
		}

		@Override
		public PlainProjection getProjection() {
			return _projection;
		}
	}

	private static class Chart extends PlainChart {
		private static final long serialVersionUID = 1L;
		private final CanvasType _canvas = new Canvas();

		Chart() {
			super(new Layers());
		}

		@Override
		public CanvasType getCanvas() {
			return _canvas;
		}

		@Override
		public Component getPanel() {
			return null;
		}

		@Override
		public Dimension getScreenSize() {
			return new Dimension(400, 300);
		}

		@Override
		public void repaint() {
			// nothing to do
		}

		@Override
		public void repaintNow(final java.awt.Rectangle rect) {
			// nothing to do
		}

		@Override
		public void rescale() {
			// nothing to do
		}

		@Override
		public void update() {
			// nothing to do
		}

		@Override
		public void update(final HasEditables changedLayer) {
			// nothing to do
		}
	}

	/** supplies the WMF folder preference */
	private static class Parent implements ToolParent {
		private final String _folder;

		Parent(final String folder) {
			_folder = folder;
		}

		@Override
		public void addActionToBuffer(final Action theAction) {
			// nothing to do
		}

		@Override
		public Map<String, String> getPropertiesLike(final String pattern) {
			return null;
		}

		@Override
		public String getProperty(final String name) {
			return _folder;
		}

		@Override
		public void logError(final int status, final String text, final Exception e) {
			// nothing to do
		}

		@Override
		public void logError(final int status, final String text, final Exception e, final boolean revealLog) {
			// nothing to do
		}

		@Override
		public void logStack(final int status, final String text) {
			// nothing to do
		}

		@Override
		public void restoreCursor() {
			// nothing to do
		}

		@Override
		public void setCursor(final int theCursor) {
			// nothing to do
		}

		@Override
		public void setProperty(final String name, final String value) {
			// nothing to do
		}
	}

	@TempDir
	private File _home;

	private String _realHome;

	private static void export(final String folder) {
		final WriteMetafile write = new WriteMetafile(new Parent(folder), new Chart(), true) {
			private static final long serialVersionUID = 1L;

			@Override
			protected void paintToMetafile(final MetafileCanvas mf) {
				mf.drawLine(0, 0, 10, 10);
			}
		};
		write.execute();
		assertTrue(write.isWritable(), "could write to the folder");
	}

	@AfterEach
	void restoreHome() {
		System.setProperty("user.home", _realHome);
	}

	@BeforeEach
	void useTemporaryHome() {
		_realHome = System.getProperty("user.home");
		System.setProperty("user.home", _home.getPath());
	}

	@Test
	void blankFolderMeansHome() {
		export("");
		assertEquals(1, _home.list().length, "one file, in the home folder");
	}

	@Test
	void exportsDoNotOverwriteEachOther() {
		final File folder = new File(_home, "wmf");
		assertTrue(folder.mkdir());

		export(folder.getPath());
		export(folder.getPath());
		export(folder.getPath());

		final File[] files = folder.listFiles();
		assertEquals(3, files.length, "a file for each export");
		for (final File file : files) {
			assertTrue(file.getName().matches("d3_\\d{8}_\\d{6}(_\\d+)?\\.wmf"), file.getName());
			assertTrue(file.length() > 1, "holds the picture, not just the write check");
		}
	}
}
