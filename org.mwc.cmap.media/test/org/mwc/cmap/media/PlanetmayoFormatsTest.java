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

package org.mwc.cmap.media;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Date;

import org.junit.jupiter.api.Test;

/**
 * The Media Player takes a file's start time from its name (#5366, F4).
 */
public class PlanetmayoFormatsTest {

	@Test
	public void testDateFromFileName() {
		final PlanetmayoFormats formats = PlanetmayoFormats.getInstance();
		// 1995-12-12 10:34:15 GMT
		final Date expected = new Date(818764455000L);
		assertEquals(expected, formats.parseDateFromFileName("19951212_103415.avi"));
		// anything after a second underscore is ignored
		assertEquals(new Date(818764196000L), formats.parseDateFromFileName("19951212_102956_1sec.avi"));
		assertNull(formats.parseDateFromFileName("AirborneSound.mp3"));
	}

	@Test
	public void testMediaFormats() {
		final PlanetmayoFormats formats = PlanetmayoFormats.getInstance();
		assertTrue(formats.isSupportedMedia("/data/19951212_103415.avi"));
		assertTrue(formats.isSupportedMedia("C:\\clips\\sound.WAV"));
		assertTrue(formats.isSupportedMedia("bridge.mpg"));
		assertFalse(formats.isSupportedMedia("sample.dpf"));
		assertFalse(formats.isSupportedMedia("avi"));
		assertFalse(formats.isSupportedMedia(".avi"));
		assertFalse(formats.isSupportedMedia(null));
		assertArrayEquals(new String[] { "*.avi", "*.vob", "*.mp4", "*.mov", "*.mpeg", "*.mpg", "*.flv", "*.wmv", "*.mp3",
				"*.wma", "*.wav", "*.*" }, formats.getMediaFileFilters());
	}
}
