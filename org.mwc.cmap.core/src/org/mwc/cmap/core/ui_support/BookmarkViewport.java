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

import java.util.Map;
import java.util.function.Function;

import MWC.GenericData.WorldArea;
import MWC.GenericData.WorldLocation;

/**
 * Stores the plot viewport in a bookmark's marker attributes, and reads it
 * back (#5148).
 *
 * <p>
 * The corners go in four attributes of their own, beside the DTG in
 * {@code IMarker.LINE_NUMBER}, so a bookmark without a viewport reads as
 * before. Marker attributes can only hold strings, integers and booleans, so
 * each coordinate is held as the string of its {@code double} value, which
 * reads back exactly.
 * </p>
 */
public final class BookmarkViewport {

	public static final String TOP = "org.mwc.cmap.viewport.top";
	public static final String LEFT = "org.mwc.cmap.viewport.left";
	public static final String BOTTOM = "org.mwc.cmap.viewport.bottom";
	public static final String RIGHT = "org.mwc.cmap.viewport.right";

	private static Double parse(final Object value) {
		if (!(value instanceof String)) {
			return null;
		}
		try {
			final double res = Double.parseDouble((String) value);
			return Double.isFinite(res) ? res : null;
		} catch (final NumberFormatException e) {
			return null;
		}
	}

	/**
	 * read the viewport stored in a bookmark
	 *
	 * @param lookup gets a marker attribute by name, or null if it is not set
	 *               (for instance {@code key -> marker.getAttribute(key, null)})
	 * @return the stored area, or null if the bookmark has no complete, valid
	 *         viewport
	 */
	public static WorldArea read(final Function<String, ?> lookup) {
		final Double top = parse(lookup.apply(TOP));
		final Double left = parse(lookup.apply(LEFT));
		final Double bottom = parse(lookup.apply(BOTTOM));
		final Double right = parse(lookup.apply(RIGHT));
		if (top == null || left == null || bottom == null || right == null) {
			return null;
		}
		return new WorldArea(new WorldLocation(top, left, 0), new WorldLocation(bottom, right, 0));
	}

	/**
	 * add the viewport to a bookmark's attributes
	 *
	 * @param area       the plot's current viewport; nothing is added if it is
	 *                   null
	 * @param attributes the attributes the marker will be given
	 */
	public static void write(final WorldArea area, final Map<String, Object> attributes) {
		if (area == null) {
			return;
		}
		final WorldLocation tl = area.getTopLeft();
		final WorldLocation br = area.getBottomRight();
		attributes.put(TOP, Double.toString(tl.getLat()));
		attributes.put(LEFT, Double.toString(tl.getLong()));
		attributes.put(BOTTOM, Double.toString(br.getLat()));
		attributes.put(RIGHT, Double.toString(br.getLong()));
	}

	private BookmarkViewport() {
	}
}
