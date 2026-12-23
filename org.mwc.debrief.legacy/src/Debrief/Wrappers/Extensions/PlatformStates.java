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
package Debrief.Wrappers.Extensions;

import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import Debrief.Wrappers.Extensions.Measurements.DataFolder;
import Debrief.Wrappers.Extensions.Measurements.DataItem;
import Debrief.Wrappers.Extensions.Measurements.TimeSeriesDatasetDouble;

/**
 * The state values of a platform, such as pitch or battery charge, read from
 * <code>;STATE:</code> lines (#1415). They are kept as measured data, in a
 * folder named "State" in the platform's additional data. Every rule about
 * readings is here: merging, units, holding and interpolating.
 */
public final class PlatformStates {

	/** a value's name and units. Both are case-sensitive and kept as written */
	public static final class StateKey implements Comparable<StateKey> {

		private static final String ID_PREFIX = "state:";

		/** whether this id, from {@link #toId()}, names a state value */
		public static boolean isId(final String id) {
			return id != null && id.startsWith(ID_PREFIX);
		}

		/**
		 * the key from an id made by {@link #toId()}
		 *
		 * @throws IllegalArgumentException if it isn't one
		 */
		public static StateKey fromId(final String id) {
			if (!isId(id)) {
				throw new IllegalArgumentException("Not a state value: " + id);
			}
			final String[] parts = id.substring(ID_PREFIX.length()).split(":", -1);
			if (parts.length != 2) {
				throw new IllegalArgumentException("Not a state value: " + id);
			}
			return new StateKey(URLDecoder.decode(parts[0], StandardCharsets.UTF_8),
					URLDecoder.decode(parts[1], StandardCharsets.UTF_8));
		}

		private final String _name;
		private final String _units;

		public StateKey(final String name, final String units) {
			if (name == null || units == null) {
				throw new IllegalArgumentException("A state value needs a name and units");
			}
			_name = name;
			_units = units;
		}

		@Override
		public int compareTo(final StateKey o) {
			final int res = _name.compareTo(o._name);
			return res != 0 ? res : _units.compareTo(o._units);
		}

		@Override
		public boolean equals(final Object obj) {
			return obj instanceof StateKey && ((StateKey) obj)._name.equals(_name)
					&& ((StateKey) obj)._units.equals(_units);
		}

		public String getName() {
			return _name;
		}

		public String getUnits() {
			return _units;
		}

		@Override
		public int hashCode() {
			return _name.hashCode() * 31 + _units.hashCode();
		}

		/** as shown to the user, such as "pitch (degs)" */
		public String title() {
			return NO_UNITS.equals(_units) ? _name : _name + " (" + _units + ")";
		}

		/** an id that names this key in saved settings. See {@link #fromId} */
		public String toId() {
			return ID_PREFIX + URLEncoder.encode(_name, StandardCharsets.UTF_8) + ":"
					+ URLEncoder.encode(_units, StandardCharsets.UTF_8);
		}

		@Override
		public String toString() {
			return title();
		}
	}

	/** one reading: the time in milliseconds, and the value */
	public static final class Reading {
		private final long _time;
		private final double _value;

		public Reading(final long time, final double value) {
			_time = time;
			_value = value;
		}

		public long getTime() {
			return _time;
		}

		public double getValue() {
			return _value;
		}
	}

	/** the name of the folder that holds the values */
	public static final String FOLDER_NAME = "State";

	/** the units of a value that has none */
	public static final String NO_UNITS = "-";

	/** what is shown for a value, to three decimals at most */
	public static String format(final double value) {
		final DecimalFormat df = new DecimalFormat("0.###", DecimalFormatSymbols.getInstance(Locale.UK));
		return df.format(value);
	}

	/** the values of this platform */
	public static PlatformStates of(final AdditionalProvider platform) {
		return new PlatformStates(platform);
	}

	private final AdditionalProvider _platform;

	private PlatformStates(final AdditionalProvider platform) {
		_platform = platform;
	}

	/** the series, in the order they were first stored */
	private List<TimeSeriesDatasetDouble> allSeries() {
		final List<TimeSeriesDatasetDouble> res = new ArrayList<>();
		final DataFolder folder = folder(false);
		if (folder != null) {
			for (final DataItem item : folder) {
				if (item instanceof TimeSeriesDatasetDouble) {
					res.add((TimeSeriesDatasetDouble) item);
				}
			}
		}
		return res;
	}

	/**
	 * add these values to another platform's, as when tracks are merged
	 *
	 * @param target the other platform's values
	 * @return the values that weren't copied, because the target holds that name in
	 *         other units
	 */
	public List<StateKey> copyInto(final PlatformStates target) {
		final List<StateKey> res = new ArrayList<>();
		if (target._platform == _platform) {
			return res;
		}
		for (final StateKey key : keys()) {
			if (!target.merge(key, readings(key))) {
				res.add(key);
			}
		}
		return res;
	}

	/** remove every value */

	public void clear() {
		final DataFolder folder = folder(false);
		if (folder != null) {
			_platform.getAdditionalData().remove(folder);
		}
	}

	/**
	 * the folder of values
	 *
	 * @param create whether to make it, if there isn't one
	 * @return the folder, or null if there isn't one and create is false
	 */
	public DataFolder folder(final boolean create) {
		final AdditionalData data = _platform.getAdditionalData();
		if (data != null) {
			for (final Object item : data) {
				if (item instanceof DataFolder && FOLDER_NAME.equals(((DataFolder) item).getName())) {
					return (DataFolder) item;
				}
			}
			if (create) {
				final DataFolder res = new DataFolder(FOLDER_NAME);
				data.add(res);
				return res;
			}
		}
		return null;
	}

	/** whether there is at least one reading */
	public boolean hasReadings() {
		for (final TimeSeriesDatasetDouble series : allSeries()) {
			if (series.size() > 0) {
				return true;
			}
		}
		return false;
	}

	/** the values held, in the order they were first stored */
	public List<StateKey> keys() {
		final Set<StateKey> res = new LinkedHashSet<>();
		for (final TimeSeriesDatasetDouble series : allSeries()) {
			if (series.size() > 0) {
				res.add(new StateKey(series.getName(), series.getUnits()));
			}
		}
		return new ArrayList<>(res);
	}

	/**
	 * add readings to a value. They are sorted, and where a time is already held
	 * the new reading wins
	 *
	 * @param key      the value
	 * @param readings in the order they were read: a later one wins at the same
	 *                 time
	 * @return false if the platform already holds that name in other units, in
	 *         which case nothing is stored
	 */
	public boolean merge(final StateKey key, final Collection<Reading> readings) {
		final TimeSeriesDatasetDouble existing = seriesNamed(key.getName());
		if (existing != null && !existing.getUnits().equals(key.getUnits())) {
			return false;
		}
		if (readings.isEmpty()) {
			return true;
		}
		final TreeMap<Long, Double> merged = new TreeMap<>();
		if (existing != null) {
			final Iterator<Long> times = existing.getIndices();
			final Iterator<Double> values = existing.getValues();
			while (times.hasNext()) {
				merged.put(times.next(), values.next());
			}
		}
		for (final Reading reading : readings) {
			merged.put(reading.getTime(), reading.getValue());
		}
		final long[] times = new long[merged.size()];
		final double[] values = new double[merged.size()];
		int i = 0;
		for (final Map.Entry<Long, Double> entry : merged.entrySet()) {
			times[i] = entry.getKey();
			values[i] = entry.getValue();
			i++;
		}
		final TimeSeriesDatasetDouble series = new TimeSeriesDatasetDouble(key.getName(), key.getUnits(), times,
				values);
		final DataFolder folder = folder(true);
		final int index = existing == null ? -1 : folder.indexOf(existing);
		if (index >= 0) {
			folder.remove(existing);
			folder.add(index, series);
			series.setParent(folder);
		} else {
			folder.add(series);
		}
		return true;
	}

	/**
	 * all the readings of a value, in time order
	 *
	 * @return the readings, empty if there are none
	 */
	public List<Reading> readings(final StateKey key) {
		final List<Reading> res = new ArrayList<>();
		final TimeSeriesDatasetDouble series = series(key);
		if (series != null) {
			final Iterator<Long> times = series.getIndices();
			final Iterator<Double> values = series.getValues();
			while (times.hasNext()) {
				res.add(new Reading(times.next(), values.next()));
			}
		}
		return res;
	}

	/** remove one value */
	public void remove(final StateKey key) {
		final TimeSeriesDatasetDouble series = series(key);
		if (series != null) {
			series.getParent().remove(series);
		}
	}

	private TimeSeriesDatasetDouble series(final StateKey key) {
		final TimeSeriesDatasetDouble res = seriesNamed(key.getName());
		return res != null && res.getUnits().equals(key.getUnits()) ? res : null;
	}

	private TimeSeriesDatasetDouble seriesNamed(final String name) {
		for (final TimeSeriesDatasetDouble series : allSeries()) {
			if (series.getName().equals(name)) {
				return series;
			}
		}
		return null;
	}

	/** the units held for this name, or null if there are none */
	public String unitsOf(final String name) {
		final TimeSeriesDatasetDouble series = seriesNamed(name);
		return series == null ? null : series.getUnits();
	}

	/**
	 * the value at a time. Between readings it is held from the last reading, or
	 * interpolated in a straight line
	 *
	 * @param key         the value
	 * @param time        the time, in milliseconds
	 * @param interpolate whether to interpolate, rather than hold
	 * @return the value, or NaN before the first reading, after the last, or if
	 *         there are none
	 */
	public double valueAt(final StateKey key, final long time, final boolean interpolate) {
		final TimeSeriesDatasetDouble series = series(key);
		if (series == null || series.size() == 0) {
			return Double.NaN;
		}
		final int len = series.size();
		final long first = series.getTimes().get(0);
		final long last = series.getTimes().get(len - 1);
		if (time < first || time > last) {
			return Double.NaN;
		}
		// the last reading at or before the time
		int lo = 0;
		int hi = len - 1;
		while (lo < hi) {
			final int mid = (lo + hi + 1) >>> 1;
			if (series.getTimes().get(mid) <= time) {
				lo = mid;
			} else {
				hi = mid - 1;
			}
		}
		final double before = valueOf(series, lo);
		final long beforeTime = series.getTimes().get(lo);
		if (!interpolate || beforeTime == time || lo == len - 1) {
			return before;
		}
		final long afterTime = series.getTimes().get(lo + 1);
		final double after = valueOf(series, lo + 1);
		return before + (after - before) * (time - beforeTime) / (afterTime - beforeTime);
	}

	private static double valueOf(final TimeSeriesDatasetDouble series, final int index) {
		return series.getDataset().getDouble(index);
	}
}
