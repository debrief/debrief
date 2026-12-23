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

package org.mwc.cmap.xyplot.views;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Color;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import org.eclipse.ui.IMemento;
import org.eclipse.ui.XMLMemento;
import org.jfree.data.time.FixedMillisecond;
import org.jfree.data.time.TimeSeries;
import org.jfree.data.time.TimeSeriesCollection;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import MWC.GUI.JFreeChart.ColouredDataItem;

public final class XYPlotStateFilesTest {

	@TempDir
	Path _folder;

	private static TimeSeriesCollection lines(final int points) {
		final TimeSeriesCollection res = new TimeSeriesCollection();
		final TimeSeries series = new TimeSeries("HMS \"Nelson\" & <friends>");
		for (int i = 0; i < points; i++) {
			series.add(new ColouredDataItem(new FixedMillisecond(818740800000L + i * 1000L), i * 1.1, Color.red, i > 0,
					null, true, true), false);
		}
		res.addSeries(series);
		return res;
	}

	private static XMLMemento settings(final String title) {
		final XMLMemento res = XMLMemento.createWriteRoot("XYPlot");
		res.putString("Title", title);
		return res;
	}

	/** as many points as a long, high-rate track */
	@Test
	public void testLargeGraph() throws Exception {
		final XYPlotStateFiles files = new XYPlotStateFiles(_folder.resolve("new folder").toFile(), UUID.randomUUID());
		files.write(settings("first"), lines(10));
		files.write(settings("Range <run_01.rep> & \"Агамемнон\""), lines(10_000));

		final IMemento settings = files.readSettings();
		assertEquals("Range <run_01.rep> & \"Агамемнон\"", settings.getString("Title"));
		final TimeSeriesCollection read = (TimeSeriesCollection) files.readLines();
		assertEquals(10_000, read.getItemCount(0));
		assertEquals("HMS \"Nelson\" & <friends>", read.getSeriesKey(0));
		assertEquals(9_999 * 1.1, read.getYValue(0, 9_999), 0d);
	}

	/** when every track is missing */
	@Test
	public void testClearedGraph() throws Exception {
		final XYPlotStateFiles files = new XYPlotStateFiles(_folder.toFile(), UUID.randomUUID());
		files.write(settings("empty"), new TimeSeriesCollection());
		assertEquals(0, ((TimeSeriesCollection) files.readLines()).getSeriesCount());
	}

	@Test
	public void testDamagedAndMissingFiles() throws Exception {
		final UUID id = UUID.randomUUID();
		final XYPlotStateFiles files = new XYPlotStateFiles(_folder.toFile(), id);
		assertFalse(files.exist(), "nothing saved yet");
		assertThrows(IOException.class, files::readLines);
		assertThrows(IOException.class, files::readSettings);
		files.write(settings("title"), lines(10));
		assertTrue(files.exist(), "saved");
		Files.writeString(_folder.resolve(id + ".lines.gz"), "not a zip");
		Files.writeString(_folder.resolve(id + ".xml"), "<XYPlot Ti");
		assertThrows(IOException.class, files::readLines);
		assertThrows(Exception.class, files::readSettings);

		files.delete();
		assertArrayEquals(new File[0], _folder.toFile().listFiles(), "nothing left behind");
		files.delete();
	}
}
