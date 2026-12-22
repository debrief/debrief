/*
 *    Debrief - the Open Source Maritime Analysis Application
 *    http://debrief.info
 *
 *    (C) 2000-2016, Deep Blue C Technology Ltd
 *
 *    This library is free software; you can redistribute it and/or
 *    modify it under the terms of the Eclipse Public License v1.0
 *    (http://www.eclipse.org/legal/epl-v10.html)
 *
 *    This library is distributed in the hope that it will be useful,
 *    but WITHOUT ANY WARRANTY; without even the implied warranty of
 *    MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. 
 */
package MWC.Utilities.ReaderWriter.Word;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.Collections;
import java.util.List;

import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFTable;
import org.apache.poi.xwpf.usermodel.XWPFTableRow;

import MWC.GUI.Editable;
import MWC.TacticalData.NarrativeEntry;
import MWC.TacticalData.NarrativeWrapper;

/**
 * @author Ayesha
 *
 */
public class NarrativeWriter {

	/** the first unused file name, so that an earlier export isn't overwritten */
	private static File unusedFile(final File directory, final String name) {
		File res = new File(directory, name + ".docx");
		for (int i = 2; res.exists(); i++) {
			res = new File(directory, name + " (" + i + ").docx");
		}
		return res;
	}

	/**
	 * write the entries to a Word document, named after the time of the first one
	 *
	 * @return the new file, or null if there are no entries to write
	 * @throws IOException if the document can't be written
	 */
	public File write(final NarrativeWrapper narratives, final boolean showSource, final boolean showType,
			final File targetDirectory) throws IOException {
		final List<Editable> entries = Collections.list(narratives.elements());
		if (entries.isEmpty()) {
			return null;
		}

		final File res = unusedFile(targetDirectory, ((NarrativeEntry) entries.get(0)).getDTGString());
		try (XWPFDocument document = new XWPFDocument()) {
			int cols = 2;
			if (showSource) {
				cols++;
			}
			if (showType) {
				cols++;
			}
			final XWPFTable table = document.createTable(1, cols);
			setRow(table.getRow(0), showSource, showType, "Time", "Source", "Type", "Entry");
			document.insertTable(1, table);

			for (final Editable item : entries) {
				final NarrativeEntry entry = (NarrativeEntry) item;
				setRow(table.createRow(), showSource, showType, entry.getDTGString(), entry.getSource(),
						entry.getType(), entry.getEntry());
			}

			try (FileOutputStream outStream = new FileOutputStream(res)) {
				document.write(outStream);
			}
		}
		return res;
	}

	private static void setRow(final XWPFTableRow row, final boolean showSource, final boolean showType,
			final String time, final String source, final String type, final String entry) {
		int col = 0;
		row.getCell(col++).setText(time);
		if (showSource) {
			row.getCell(col++).setText(source);
		}
		if (showType) {
			row.getCell(col++).setText(type);
		}
		row.getCell(col).setText(entry);
	}
}
