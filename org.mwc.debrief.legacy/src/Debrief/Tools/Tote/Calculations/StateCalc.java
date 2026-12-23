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
package Debrief.Tools.Tote.Calculations;

import java.text.NumberFormat;

import Debrief.Wrappers.FixWrapper;
import Debrief.Wrappers.TrackWrapper;
import Debrief.Wrappers.Extensions.AdditionalProvider;
import Debrief.Wrappers.Extensions.PlatformStates;
import Debrief.Wrappers.Extensions.PlatformStates.StateKey;
import MWC.GenericData.HiResDate;
import MWC.GenericData.Watchable;
import MWC.GenericData.WatchableList;
import MWC.Tools.Tote.toteCalculation;

/**
 * A state value of a track, such as its pitch, for the tote and XY plots
 * (#1415). The value is held from the last reading, or interpolated if the
 * track is set to interpolate.
 */
public final class StateCalc implements toteCalculation {

	/** the track that a position belongs to, if it holds state values */
	private static AdditionalProvider trackOf(final Watchable item) {
		if (item instanceof FixWrapper) {
			final WatchableList track = ((FixWrapper) item).getTrackWrapper();
			if (track instanceof AdditionalProvider) {
				return (AdditionalProvider) track;
			}
		}
		return null;
	}

	private final StateKey _key;

	public StateCalc(final StateKey key) {
		_key = key;
	}

	/**
	 * the value for the track of the first position
	 *
	 * @param primary   a position of the track whose value is wanted
	 * @param secondary not used
	 * @return the value, or NaN if there isn't one at that time
	 */
	@Override
	public double calculate(final Watchable primary, final Watchable secondary, final HiResDate thisTime) {
		final AdditionalProvider track = trackOf(primary);
		if (track == null || thisTime == null) {
			return Double.NaN;
		}
		// tracks in layers can't interpolate, so they hold
		final boolean interpolate = track instanceof TrackWrapper && ((TrackWrapper) track).getInterpolatePoints();
		return PlatformStates.of(track).valueAt(_key, thisTime.getDate().getTime(), interpolate);
	}

	public StateKey getKey() {
		return _key;
	}

	@Override
	public String getTitle() {
		return _key.title();
	}

	@Override
	public String getUnits() {
		return _key.getUnits();
	}

	@Override
	public boolean isWrappableData() {
		return false;
	}

	@Override
	public void setPattern(final NumberFormat format) {
		// values are shown as read, to three decimals at most
	}

	@Override
	public String toString() {
		return getTitle();
	}

	@Override
	public String update(final Watchable primary, final Watchable secondary, final HiResDate thisTime) {
		final double value = calculate(primary, secondary, thisTime);
		return Double.isNaN(value) ? " " : PlatformStates.format(value);
	}
}
