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
package Debrief.ReaderWriter;

import java.util.Locale;

/**
 * What to tell the user when no importer can read a file they dropped or
 * opened, instead of silently doing nothing (#5225).
 */
public final class UnreadableFile {

	/** dialog title */
	public static final String TITLE = "File not loaded";

	/**
	 * @param fileName the file's name or path
	 * @return why it wasn't loaded, and what to do instead where we know
	 */
	public static String messageFor(final String fileName) {
		// either separator, since Windows paths may reach us on any platform
		final String name = fileName.substring(Math.max(fileName.lastIndexOf('/'), fileName.lastIndexOf('\\')) + 1);
		final int dot = name.lastIndexOf('.');
		final String ext = dot > 0 && dot < name.length() - 1 ? name.substring(dot + 1).toLowerCase(Locale.ROOT)
				: null;
		if ("l24".equals(ext) || "l90".equals(ext)) {
			return name + " is a binary WECDIS recording, which Debrief can't read.\n\n"
					+ "Debrief reads WECDIS data in its text .log format: export the track from the WECDIS as a "
					+ ".log file and load that instead.";
		}
		if ("txt".equals(ext)) {
			// #2863: Windows hides known extensions, so Notepad's "track.rep" is
			// really "track.rep.txt"
			final String stem = name.substring(0, dot);
			final int inner = stem.lastIndexOf('.');
			final String innerExt = inner > 0 ? stem.substring(inner + 1).toLowerCase(Locale.ROOT) : "";
			if ("rep".equals(innerExt) || "dsf".equals(innerExt) || "dtf".equals(innerExt)) {
				return name + " looks like a ." + innerExt + " file saved with an extra .txt suffix (Windows hides "
						+ "file extensions, so Notepad adds one unseen).\n\nRename it to " + stem + " and load it again.";
			}
			return "Debrief can't load " + name + ": none of its text-file importers (AIS, Nisida, Antares, OTH-Gold, "
					+ "C-Log, NMEA radar) recognised the contents.";
		}
		if (ext == null) {
			return "Debrief doesn't recognise " + name
					+ ": it has no file extension, and Debrief picks its importer from the extension.";
		}
		return "Debrief can't load " + name + ": it has no importer for ." + ext + " files.";
	}

	private UnreadableFile() {
	}
}
