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

import java.text.ParseException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import MWC.GUI.Plottable;
import MWC.GenericData.HiResDate;
import MWC.Utilities.ReaderWriter.AbstractPlainLineImporter;
import MWC.Utilities.TextFormatting.DebriefFormatDateTime;

/**
 * Reads a line of state values for a platform, such as its pitch (#1415):
 *
 * <pre>
 * ;STATE: YYMMDD HHMMSS.SSS TRACKNAME NAME VALUE UNITS [NAME VALUE UNITS ...]
 * </pre>
 *
 * A name, units or track name with a space in it goes in double quotes. NULL as
 * a value means no reading. The values are stored by {@link ImportReplay} once
 * the whole file is read, because the line may come before the track's
 * positions. Importers are shared, so this one keeps nothing between lines.
 */
public final class ImportState extends AbstractPlainLineImporter {

	/** what a STATE line holds */
	public static final class StateLine {
		private final HiResDate _time;
		private final String _trackName;
		private final List<StateValue> _values;
		private final List<String> _faults;

		StateLine(final HiResDate time, final String trackName, final List<StateValue> values,
				final List<String> faults) {
			_time = time;
			_trackName = trackName;
			_values = Collections.unmodifiableList(values);
			_faults = Collections.unmodifiableList(faults);
		}

		/** what was wrong with parts of the line. The rest of it is still good */
		public List<String> getFaults() {
			return _faults;
		}

		public HiResDate getTime() {
			return _time;
		}

		public String getTrackName() {
			return _trackName;
		}

		/** the readings, in the order they're on the line. NULL values are left out */
		public List<StateValue> getValues() {
			return _values;
		}
	}

	/** one value on a line */
	public static final class StateValue {
		private final String _name;
		private final double _value;
		private final String _units;

		StateValue(final String name, final double value, final String units) {
			_name = name;
			_value = value;
			_units = units;
		}

		public String getName() {
			return _name;
		}

		public String getUnits() {
			return _units;
		}

		public double getValue() {
			return _value;
		}
	}

	public static final String TYPE = ";STATE:";

	private static final String NULL_VALUE = "NULL";

	/**
	 * split a line at spaces and tabs, keeping anything in double quotes together
	 * (without the quotes)
	 *
	 * @throws ParseException if a quote isn't closed
	 */
	static List<String> tokens(final String line) throws ParseException {
		final List<String> res = new ArrayList<>();
		int i = 0;
		final int len = line.length();
		while (i < len) {
			final char c = line.charAt(i);
			if (c == ' ' || c == '\t') {
				i++;
			} else if (c == '"') {
				final int end = line.indexOf('"', i + 1);
				if (end < 0) {
					throw new ParseException("a double quote isn't closed", i);
				}
				res.add(line.substring(i + 1, end));
				i = end + 1;
			} else {
				int end = i;
				while (end < len && line.charAt(end) != ' ' && line.charAt(end) != '\t') {
					end++;
				}
				res.add(line.substring(i, end));
				i = end;
			}
		}
		return res;
	}

	@Override
	public boolean canExportThis(final Object val) {
		return false;
	}

	@Override
	public String exportThis(final Plottable theShape) {
		return null;
	}

	@Override
	public String getYourType() {
		return TYPE;
	}

	/**
	 * @return the values on the line, or null if it has no time or track name
	 * @throws ParseException if the time can't be read
	 */
	@Override
	public Object readThisLine(final String theLine) throws ParseException {
		final List<String> tokens = tokens(theLine.trim());
		// the type, date, time and track name
		if (tokens.size() < 4) {
			return null;
		}
		final HiResDate time = DebriefFormatDateTime.parseThis(tokens.get(1), tokens.get(2));
		if (time == null) {
			throw new ParseException("can't read the time " + tokens.get(1) + " " + tokens.get(2), 0);
		}
		final String trackName = tokens.get(3);
		final List<StateValue> values = new ArrayList<>();
		final List<String> faults = new ArrayList<>();
		if (tokens.size() == 4) {
			faults.add("there are no values");
		}
		for (int i = 4; i < tokens.size(); i += 3) {
			if (i + 2 >= tokens.size()) {
				faults.add("\"" + String.join(" ", tokens.subList(i, tokens.size()))
						+ "\" isn't a name, value and units");
			} else {
				readValue(tokens.get(i), tokens.get(i + 1), tokens.get(i + 2), values, faults);
			}
		}
		return new StateLine(time, trackName, values, faults);
	}

	/** read one name, value and units, into the values or the faults */
	private static void readValue(final String name, final String valueText, final String units,
			final List<StateValue> values, final List<String> faults) {
		if (NULL_VALUE.equals(valueText)) {
			return;
		}
		double value;
		try {
			value = Double.parseDouble(valueText);
		} catch (final NumberFormatException e) {
			value = Double.NaN;
		}
		if (Double.isNaN(value) || Double.isInfinite(value)) {
			faults.add(name + ": \"" + valueText + "\" isn't a number");
		} else {
			values.add(new StateValue(name, value, units));
		}
	}

}
