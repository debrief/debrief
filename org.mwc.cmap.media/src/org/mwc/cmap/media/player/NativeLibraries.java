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

package org.mwc.cmap.media.player;

import java.io.File;

/**
 * Where JavaCPP unpacks the FFmpeg native libraries.
 *
 * <p>
 * The natives ship inside the platform fragment
 * (<code>org.mwc.cmap.media.natives.&lt;os&gt;.&lt;arch&gt;</code>). JavaCPP
 * copies them to a cache folder before loading them. By default that is
 * <code>~/.javacpp/cache</code>; Debrief uses the plugin's own state folder
 * instead, as the Xuggler player did, so that nothing is written outside the
 * workspace.
 * </p>
 */
public final class NativeLibraries {

	/** the JavaCPP system property that names the cache folder */
	public static final String CACHE_DIR_PROPERTY = "org.bytedeco.javacpp.cachedir";

	/**
	 * use this folder for the native cache, unless the user set one on the
	 * command line. Call before any JavaCV class is used.
	 *
	 * @param folder the folder, or null to leave JavaCPP's default
	 */
	public static void useCacheFolder(final File folder) {
		if (folder == null || System.getProperty(CACHE_DIR_PROPERTY) != null) {
			return;
		}
		if (!folder.isDirectory() && !folder.mkdirs()) {
			return;
		}
		System.setProperty(CACHE_DIR_PROPERTY, folder.getAbsolutePath());
	}

	private NativeLibraries() {
	}
}
