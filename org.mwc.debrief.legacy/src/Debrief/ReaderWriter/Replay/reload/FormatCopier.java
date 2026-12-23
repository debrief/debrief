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
package Debrief.ReaderWriter.Replay.reload;

import java.lang.reflect.Method;

import Debrief.Wrappers.FixWrapper;
import MWC.GUI.Editable;

/**
 * copies how an item looks from the old copy to the new one, when a REP file is
 * loaded again (#1793). Data, such as positions and times, comes from the file
 */
final class FormatCopier {

	/**
	 * formatting properties of annotations and lightweight tracks. A property is
	 * copied if both items have it
	 */
	private static final String[] ANNOTATION_PROPERTIES = { "Color", "Visible", "LabelColor", "LabelVisible",
			"LabelLocation", "Font", "LineStyle", "LineThickness", "SymbolType", "SymbolSize", "SymbolVisible",
			"NameVisible", "NameAtStart", "NameLocation", "PositionsVisible", "LinesVisible", "SymbolColor",
			"SymbolScale" };

	/** copy the formatting of one position to the position at the same time */
	static void copyFix(final FixWrapper from, final FixWrapper to) {
		if (from.getLabelFormat() != null) {
			to.setLabelFormatSilent(from.getLabelFormat());
		}
		to.setLabel(from.getLabel());
		to.setUserLabelSupplied(from.getUserLabelSupplied());
		to.setLabelShowing(from.getLabelShowing());
		if (from.getLabelLocation() != null) {
			to.setLabelLocation(from.getLabelLocation());
		}
		if (from.getFont() != null) {
			to.setFont(from.getFont());
		}
		to.setSymbolShowing(from.getSymbolShowing());
		if (from.getSymbolScale() != null) {
			to.setSymbolScale(from.getSymbolScale());
		}
		to.setArrowShowing(from.getArrowShowing());
		to.setLineShowing(from.getLineShowing());
		to.setLineStyle(from.getLineStyle());
		to.setVisible(from.getVisible());
		if (from.getActualColor() == null) {
			to.resetColor();
		} else {
			to.setColor(from.getActualColor());
		}
	}

	/** copy what properties the two items share */
	static void copyAnnotation(final Editable from, final Editable to) {
		for (final String property : ANNOTATION_PROPERTIES) {
			copyProperty(from, to, property);
		}
	}

	private static void copyProperty(final Object from, final Object to, final String property) {
		final Method getter = getter(from.getClass(), property);
		if (getter == null) {
			return;
		}
		try {
			final Object value = getter.invoke(from);
			if (value == null) {
				return;
			}
			for (final Method setter : to.getClass().getMethods()) {
				if (setter.getName().equals("set" + property) && setter.getParameterCount() == 1
						&& box(setter.getParameterTypes()[0]).isInstance(value)) {
					setter.invoke(to, value);
					return;
				}
			}
		} catch (final ReflectiveOperationException | RuntimeException e) {
			// it's only formatting. Leave the new item's own value
			MWC.Utilities.Errors.Trace.trace(e, "Couldn't copy " + property + " on reload");
		}
	}

	private static Method getter(final Class<?> type, final String property) {
		for (final String prefix : new String[] { "get", "is" }) {
			try {
				return type.getMethod(prefix + property);
			} catch (final NoSuchMethodException e) {
				// try the next
			}
		}
		return null;
	}

	private static Class<?> box(final Class<?> type) {
		if (!type.isPrimitive()) {
			return type;
		} else if (type == boolean.class) {
			return Boolean.class;
		} else if (type == int.class) {
			return Integer.class;
		} else if (type == double.class) {
			return Double.class;
		} else if (type == long.class) {
			return Long.class;
		} else if (type == float.class) {
			return Float.class;
		}
		return type;
	}

	private FormatCopier() {
	}
}
