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

package org.mwc.cmap.core.ui_support;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;

import MWC.GenericData.WorldArea;
import MWC.GenericData.WorldLocation;

public class BookmarkViewportTest {

	private static WorldArea area() {
		return new WorldArea(new WorldLocation(60.3200963, -0.2774713, 0), new WorldLocation(59.969762, 0.3904269, 0));
	}

	@Test
	public void roundTripIsExact() {
		final Map<String, Object> attrs = new HashMap<>();
		final WorldArea original = area();
		BookmarkViewport.write(original, attrs);
		final WorldArea read = BookmarkViewport.read(attrs::get);
		assertEquals(original.getTopLeft().getLat(), read.getTopLeft().getLat());
		assertEquals(original.getTopLeft().getLong(), read.getTopLeft().getLong());
		assertEquals(original.getBottomRight().getLat(), read.getBottomRight().getLat());
		assertEquals(original.getBottomRight().getLong(), read.getBottomRight().getLong());
	}

	@Test
	public void writesOnlyStrings() {
		// IMarker attributes may only be String, Integer or Boolean
		final Map<String, Object> attrs = new HashMap<>();
		BookmarkViewport.write(area(), attrs);
		assertEquals(4, attrs.size());
		attrs.values().forEach(v -> assertTrue(v instanceof String, "attribute should be a String: " + v));
	}

	@Test
	public void nullAreaAddsNothing() {
		final Map<String, Object> attrs = new HashMap<>();
		BookmarkViewport.write(null, attrs);
		assertTrue(attrs.isEmpty());
	}

	@Test
	public void bookmarkWithoutViewportReadsAsNull() {
		final Map<String, Object> attrs = new HashMap<>();
		attrs.put("lineNumber", "123456");
		assertNull(BookmarkViewport.read(attrs::get));
	}

	@Test
	public void incompleteOrBadViewportReadsAsNull() {
		final Map<String, Object> attrs = new HashMap<>();
		BookmarkViewport.write(area(), attrs);
		attrs.remove(BookmarkViewport.RIGHT);
		assertNull(BookmarkViewport.read(attrs::get), "missing corner");

		BookmarkViewport.write(area(), attrs);
		attrs.put(BookmarkViewport.TOP, "sixty");
		assertNull(BookmarkViewport.read(attrs::get), "unparseable value");

		BookmarkViewport.write(area(), attrs);
		attrs.put(BookmarkViewport.LEFT, "NaN");
		assertNull(BookmarkViewport.read(attrs::get), "not finite");

		BookmarkViewport.write(area(), attrs);
		attrs.put(BookmarkViewport.BOTTOM, Integer.valueOf(59));
		assertNull(BookmarkViewport.read(attrs::get), "wrong type");
	}
}
