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

import java.io.File;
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
		final String name = new File(fileName).getName();
		final int dot = name.lastIndexOf('.');
		final String ext = dot > 0 && dot < name.length() - 1 ? name.substring(dot + 1).toLowerCase(Locale.ROOT)
				: null;
		if ("l24".equals(ext) || "l90".equals(ext)) {
			return name + " is a binary WECDIS recording, which Debrief can't read.\n\n"
					+ "Debrief reads WECDIS data in its text .log format: export the track from the WECDIS as a "
					+ ".log file and load that instead.";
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
