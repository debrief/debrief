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
package Debrief.ReaderWriter.Replay;

import java.awt.Color;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import MWC.GUI.Properties.DateFormatPropertyEditor;
import MWC.GUI.Properties.TimeIntervalPropertyEditor;
import MWC.GUI.Properties.UnitsPropertyEditor;
import MWC.GUI.Shapes.Symbols.SymbolScalePropertyEditor;
import MWC.GenericData.Duration;

/**
 * settings for a plot, read from the <code>;;DEBRIEF_SETTING: name value</code>
 * lines of a REP file (#5467). Reading a line checks it, so the values held here
 * can be used as they are.
 */
public final class RepSettings {

	/**
	 * the settings we know, each with the type of value it holds
	 */
	public enum Setting {
		/** String: normal or snail */
		DISPLAY_MODE,
		/** String: default, symbol, range_rings or off */
		HIGHLIGHT_MODE,
		/** String: one of the formats in DateFormatPropertyEditor */
		TIME_FORMAT,
		/** Duration */
		SMALL_STEP,
		/** Duration */
		LARGE_STEP,
		/** Duration: one of the intervals in TimeIntervalPropertyEditor */
		AUTO_STEP,
		/** Duration */
		SNAIL_TRAIL_LENGTH,
		/** Boolean */
		SNAIL_LINK_POSITIONS,
		/** Boolean */
		SNAIL_TRACK_NAME,
		/** Boolean */
		SNAIL_FADE_POINTS,
		/** Integer: pixels */
		SNAIL_POINT_SIZE,
		/** Double: pixels per knot */
		SNAIL_VECTOR_STRETCH,
		/** Color */
		DEFAULT_HIGHLIGHT_COLOR,
		/** Integer: pixels */
		DEFAULT_HIGHLIGHT_SIZE,
		/** Double: one of the scales in SymbolScalePropertyEditor */
		SYMBOL_HIGHLIGHT_SCALE,
		/** String: ImportReplay.IMPORT_AS_OTG or IMPORT_AS_DR */
		IMPORT_MODE,
		/** Long: millis between the positions to import, zero for all of them */
		IMPORT_INTERVAL,
		/** String: one of the formats in DateFormatPropertyEditor */
		NARRATIVE_TIME_FORMAT,
		/** String: one of the units in UnitsPropertyEditor */
		RANGE_UNITS;

		/** the name used in a REP file */
		public String getName() {
			return name().toLowerCase(Locale.ROOT);
		}

		/** whether this affects how positions are read, so it must come before them */
		boolean isForImport() {
			return this == IMPORT_MODE || this == IMPORT_INTERVAL;
		}
	}

	/** what a line starts with. Earlier versions see it as a comment */
	private static final String MARKER = ";;DEBRIEF_SETTING";

	private static final String DURATION_HELP = "a number above zero and one of millis, seconds, minutes, hours";

	/**
	 * @return whether this is meant as a settings line, even if there is something
	 *         wrong with it
	 */
	static boolean isSettingLine(final String line) {
		return line.trim().regionMatches(true, 0, MARKER, 0, MARKER.length());
	}

	/** remove quotes round the value, if it has them */
	private static String unquote(final String value) {
		if (value.length() >= 2 && value.startsWith("\"") && value.endsWith("\"")) {
			return value.substring(1, value.length() - 1).trim();
		}
		return value;
	}

	private static String oneOf(final String value, final String... allowed) {
		for (final String option : allowed) {
			if (option.equalsIgnoreCase(value)) {
				return option;
			}
		}
		throw new IllegalArgumentException(String.join(", ", allowed));
	}

	private static boolean readBoolean(final String value) {
		return Boolean.parseBoolean(oneOf(value, "true", "false"));
	}

	private static int readInteger(final String value, final int min, final int max) {
		// (the length check keeps it well inside an int)
		if (value.matches("\\d{1,6}")) {
			final int res = Integer.parseInt(value);
			if (res >= min && res <= max) {
				return res;
			}
		}
		throw new IllegalArgumentException("a whole number from " + min + " to " + max);
	}

	/** a plain decimal, zero or more. Double.parseDouble also takes "NaN" and "1d" */
	private static double readDecimal(final String value, final String help) {
		if (value.matches("\\d{1,12}(\\.\\d{1,12})?|\\.\\d{1,12}")) {
			return Double.parseDouble(value);
		}
		throw new IllegalArgumentException(help);
	}

	private static Duration readDuration(final String value) {
		final String[] parts = value.split("\\s+");
		if (parts.length == 2) {
			final double number = readDecimal(parts[0], DURATION_HELP);
			// Duration's own labels are plural. Allow "1 second" too
			final String unit = parts[1].toLowerCase(Locale.ROOT);
			for (final int units : new int[] { Duration.MILLISECONDS, Duration.SECONDS, Duration.MINUTES,
					Duration.HOURS }) {
				final String label = Duration.getLabelFor(units);
				if (label.equals(unit) || label.equals(unit + "s")) {
					final Duration res = new Duration(number, units);
					if (res.getValueIn(Duration.MILLISECONDS) >= 1) {
						return res;
					}
				}
			}
		}
		throw new IllegalArgumentException(DURATION_HELP);
	}

	/** the Step Interval property can only show the intervals in its list */
	private static Duration readAutoStep(final String value) {
		final String help = "one of these intervals: " + String.join(", ", TimeIntervalPropertyEditor.getTagList());
		final Duration res;
		try {
			res = readDuration(value);
		} catch (final IllegalArgumentException e) {
			throw new IllegalArgumentException(DURATION_HELP + ", giving " + help);
		}
		final long millis = Math.round(res.getValueIn(Duration.MILLISECONDS));
		for (final long allowed : TimeIntervalPropertyEditor.getValueList()) {
			if (allowed == millis) {
				return new Duration(allowed, Duration.MILLISECONDS);
			}
		}
		throw new IllegalArgumentException(help);
	}

	private static Color readColor(final String value) {
		final String help = "red, green and blue from 0 to 255, such as 255,0,0";
		final String[] parts = value.split(",", -1);
		if (parts.length != 3) {
			throw new IllegalArgumentException(help);
		}
		final int[] rgb = new int[3];
		for (int i = 0; i < 3; i++) {
			try {
				rgb[i] = readInteger(parts[i].trim(), 0, 255);
			} catch (final IllegalArgumentException e) {
				throw new IllegalArgumentException(help);
			}
		}
		return new Color(rgb[0], rgb[1], rgb[2]);
	}

	/** case matters in a time format: mm is minutes, MM is months */
	private static String readTimeFormat(final String value) {
		final List<String> formats = Arrays.asList(DateFormatPropertyEditor.getTagList());
		if (formats.contains(value)) {
			return value;
		}
		throw new IllegalArgumentException(String.join(", ", formats));
	}

	private static double readScale(final String value) {
		final SymbolScalePropertyEditor editor = new SymbolScalePropertyEditor();
		editor.setAsText(oneOf(value, editor.getTags()));
		return (Double) editor.getValue();
	}

	/**
	 * @throws IllegalArgumentException if the value isn't allowed. The message lists
	 *                                  what is
	 */
	private static Object readValue(final Setting setting, final String value) {
		switch (setting) {
		case DISPLAY_MODE:
			return oneOf(value, "normal", "snail");
		case HIGHLIGHT_MODE:
			return oneOf(value, "default", "symbol", "range_rings", "off");
		case TIME_FORMAT:
		case NARRATIVE_TIME_FORMAT:
			return readTimeFormat(value);
		case SMALL_STEP:
		case LARGE_STEP:
		case SNAIL_TRAIL_LENGTH:
			return readDuration(value);
		case AUTO_STEP:
			return readAutoStep(value);
		case SNAIL_LINK_POSITIONS:
		case SNAIL_TRACK_NAME:
		case SNAIL_FADE_POINTS:
			return readBoolean(value);
		case SNAIL_POINT_SIZE:
			return readInteger(value, 1, 20);
		case SNAIL_VECTOR_STRETCH:
			return readDecimal(value, "a number, zero or more");
		case DEFAULT_HIGHLIGHT_COLOR:
			return readColor(value);
		case DEFAULT_HIGHLIGHT_SIZE:
			return readInteger(value, 0, 20);
		case SYMBOL_HIGHLIGHT_SCALE:
			return readScale(value);
		case IMPORT_MODE:
			return "OTG".equals(oneOf(value, "OTG", "DR")) ? ImportReplay.IMPORT_AS_OTG : ImportReplay.IMPORT_AS_DR;
		case IMPORT_INTERVAL:
			if ("all".equalsIgnoreCase(value)) {
				return 0L;
			}
			try {
				return Math.round(readDuration(value).getValueIn(Duration.MILLISECONDS));
			} catch (final IllegalArgumentException e) {
				throw new IllegalArgumentException("all, or " + e.getMessage());
			}
		case RANGE_UNITS:
			return oneOf(value, new UnitsPropertyEditor().getTags());
		default:
			throw new IllegalStateException("No reader for " + setting);
		}
	}

	private final Map<Setting, Object> _values = new EnumMap<>(Setting.class);

	/**
	 * read a settings line, and store its value
	 *
	 * @return the setting that was stored
	 * @throws IllegalArgumentException if there's something wrong with the line. The
	 *                                  message says what is allowed, and nothing is
	 *                                  stored
	 */
	Setting read(final String line) {
		String text = line.trim().substring(MARKER.length());
		if (!text.startsWith(":")) {
			throw new IllegalArgumentException("A setting must start with " + MARKER + ":");
		}
		text = text.substring(1).trim();
		final String[] parts = text.split("\\s+", 2);
		final String name = parts[0];

		Setting setting = null;
		for (final Setting candidate : Setting.values()) {
			if (candidate.getName().equalsIgnoreCase(name)) {
				setting = candidate;
			}
		}
		if (setting == null) {
			final StringBuilder names = new StringBuilder();
			for (final Setting candidate : Setting.values()) {
				names.append(names.length() == 0 ? "" : ", ").append(candidate.getName());
			}
			throw new IllegalArgumentException("Setting not recognised. The settings are: " + names);
		}

		final Object value;
		try {
			value = readValue(setting, unquote(parts.length > 1 ? parts[1].trim() : ""));
		} catch (final IllegalArgumentException e) {
			throw new IllegalArgumentException(
					"Value not recognised for " + setting.getName() + ". It can be: " + e.getMessage());
		}
		_values.put(setting, value);
		return setting;
	}

	/** @return the value (its type is given with each setting), or null if it isn't set */
	public Object get(final Setting setting) {
		return _values.get(setting);
	}

	public boolean isEmpty() {
		return _values.isEmpty();
	}

	void remove(final Setting setting) {
		_values.remove(setting);
	}

	/** take on these settings, in place of any we already have */
	void putAll(final RepSettings other) {
		_values.putAll(other._values);
	}
}
