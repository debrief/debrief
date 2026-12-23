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

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.UUID;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

import org.eclipse.core.runtime.CoreException;
import org.eclipse.ui.IMemento;
import org.eclipse.ui.XMLMemento;
import org.jfree.data.general.AbstractSeriesDataset;

/**
 * The files that keep an XY plot while Debrief is closed: one for its settings,
 * and one for its lines.
 * <P>
 * They can't go in the workbench's own memento. Eclipse keeps that as one XML
 * attribute, and Java 25 refuses to read an attribute with more than 100,000
 * escaped characters, which is just a few hundred points. Eclipse then starts
 * with its default layout, so the user loses every open plot and view.
 */
public final class XYPlotStateFiles {

	private final File _settings;

	private final File _lines;

	/**
	 * @param folder where to keep the files
	 * @param id     which graph this is
	 */
	public XYPlotStateFiles(final File folder, final UUID id) {
		_settings = new File(folder, id + ".xml");
		_lines = new File(folder, id + ".lines.gz");
	}

	/** the graph is closed, so it won't be needed again */
	public void delete() throws IOException {
		Files.deleteIfExists(_settings.toPath());
		Files.deleteIfExists(_lines.toPath());
	}

	public boolean exist() {
		return _settings.exists();
	}

	public AbstractSeriesDataset readLines() throws IOException {
		try (Reader in = new InputStreamReader(new GZIPInputStream(new FileInputStream(_lines)),
				StandardCharsets.UTF_8)) {
			return (AbstractSeriesDataset) XYPlotStateXml.readDataset(XYPlotStateXml.reader(), in);
		}
	}

	public IMemento readSettings() throws IOException, CoreException {
		try (Reader in = Files.newBufferedReader(_settings.toPath(), StandardCharsets.UTF_8)) {
			return XMLMemento.createReadRoot(in);
		}
	}

	public void write(final XMLMemento settings, final AbstractSeriesDataset lines) throws IOException {
		Files.createDirectories(_settings.getParentFile().toPath());
		replace(_lines, temp -> {
			try (Writer out = new OutputStreamWriter(new GZIPOutputStream(new FileOutputStream(temp)),
					StandardCharsets.UTF_8)) {
				XYPlotStateXml.writer().toXML(lines, out);
			}
		});
		replace(_settings, temp -> {
			try (Writer out = Files.newBufferedWriter(temp.toPath(), StandardCharsets.UTF_8)) {
				settings.save(out);
			}
		});
	}

	private interface FileWriter {
		void writeTo(File file) throws IOException;
	}

	/** keep the last version until the new one is complete */
	private static void replace(final File file, final FileWriter writer) throws IOException {
		final File temp = new File(file.getPath() + ".tmp");
		writer.writeTo(temp);
		Files.move(temp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING);
	}
}
