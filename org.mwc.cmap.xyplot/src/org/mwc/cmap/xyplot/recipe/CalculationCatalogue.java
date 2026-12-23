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

package org.mwc.cmap.xyplot.recipe;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import org.mwc.cmap.xyplot.wizards.DopplerPlotWizard;

import Debrief.Tools.FilterOperations.ShowTimeVariablePlot3.CalculationHolder;
import Debrief.Tools.Tote.Calculations.atbCalc;
import Debrief.Tools.Tote.Calculations.bearingCalc;
import Debrief.Tools.Tote.Calculations.bearingRateCalc;
import Debrief.Tools.Tote.Calculations.courseCalc;
import Debrief.Tools.Tote.Calculations.courseDeltaAverageCalc;
import Debrief.Tools.Tote.Calculations.courseDeltaRateRateCalc;
import Debrief.Tools.Tote.Calculations.depthCalc;
import Debrief.Tools.Tote.Calculations.dopplerCalc;
import Debrief.Tools.Tote.Calculations.rangeCalc;
import Debrief.Tools.Tote.Calculations.relBearingCalc;
import Debrief.Tools.Tote.Calculations.speedCalc;
import Debrief.Tools.Tote.Calculations.speedDeltaAverageCalc;
import Debrief.Tools.Tote.Calculations.speedRateRateCalc;
import Debrief.Tools.Tote.Calculations.StateCalc;
import Debrief.Wrappers.Extensions.AdditionalProvider;
import Debrief.Wrappers.Extensions.PlatformStates;
import Debrief.Wrappers.Extensions.PlatformStates.StateKey;
import MWC.GUI.JFreeChart.BearingRateFormatter;
import MWC.GUI.JFreeChart.CourseFormatter;
import MWC.GUI.JFreeChart.DepthFormatter;
import MWC.GUI.JFreeChart.RelBearingFormatter;
import MWC.GUI.JFreeChart.formattingOperation;
import MWC.GenericData.WatchableList;
import MWC.Tools.Tote.TimeWindowRateCalculation;
import MWC.Tools.Tote.toteCalculation;

/**
 * The calculations an XY plot can show. Each has a key, which is saved in the
 * workspace, so don't change one. The calculations hold settings, so every
 * graph gets its own.
 */
public final class CalculationCatalogue {

	private static final String UNITS = "units";
	private static final String F_NOUGHT = "fNought";
	private static final String SPEED_OF_SOUND = "speedOfSoundKts";
	private static final String WINDOW_SIZE = "windowSizeMillis";

	/** in the order they are offered to the user */
	private static final Map<String, Supplier<CalculationHolder>> CALCULATIONS = new LinkedHashMap<>();

	static {
		CALCULATIONS.put("depth", () -> new CalculationHolder(new depthCalc(), new DepthFormatter(), false, 0));
		CALCULATIONS.put("course", () -> new CalculationHolder(new courseCalc(), new CourseFormatter(), false, 360));
		CALCULATIONS.put("courseRate", () -> new CalculationHolder(new courseDeltaAverageCalc(), null, false, 0));
		CALCULATIONS.put("courseRateRate", () -> new CalculationHolder(new courseDeltaRateRateCalc(), null, false, 0));
		CALCULATIONS.put("speed", () -> new CalculationHolder(new speedCalc(), null, false, 0));
		CALCULATIONS.put("speedRate", () -> new CalculationHolder(new speedDeltaAverageCalc(), null, false, 0));
		CALCULATIONS.put("speedRateRate", () -> new CalculationHolder(new speedRateRateCalc(), null, false, 0));
		CALCULATIONS.put("range", () -> new CalculationHolder(new rangeCalc(), null, true, 0));
		CALCULATIONS.put("bearing", () -> new CalculationHolder(new bearingCalc(), new CourseFormatter(), true, 360));
		CALCULATIONS.put("bearingRate",
				() -> new CalculationHolder(new bearingRateCalc(), new BearingRateFormatter(), true, 180));
		CALCULATIONS.put("doppler",
				() -> new CalculationHolder(new dopplerCalc(), null, true, 0, new DopplerPlotWizard()));
		CALCULATIONS.put("relBearing",
				() -> new CalculationHolder(new relBearingCalc(), relBearingFormatter(), true, 180));
		CALCULATIONS.put("atb", () -> new CalculationHolder(new atbCalc(), relBearingFormatter(), true, 180));
	}

	/**
	 * a new calculation
	 *
	 * @param params its settings. Any that are missing get their default
	 * @throws IllegalArgumentException if there is no such calculation
	 */
	public static CalculationHolder create(final String key, final Map<String, String> params) {
		// a state value of the tracks, such as pitch (#1415)
		if (StateKey.isId(key)) {
			return new CalculationHolder(new StateCalc(StateKey.fromId(key)), null, false, 0);
		}
		final Supplier<CalculationHolder> supplier = CALCULATIONS.get(key);
		if (supplier == null) {
			throw new IllegalArgumentException("Unknown XY plot calculation: " + key);
		}
		final CalculationHolder res = supplier.get();
		final toteCalculation calc = res._theCalc;
		if (calc instanceof rangeCalc) {
			// The default units are those of the active plot, or else the user's
			// preference. Either may change while the XY plot is open, but the axis
			// shows the units, so keep to them (#5467)
			final String units = params.getOrDefault(UNITS, calc.getUnits());
			return new CalculationHolder(new rangeCalc(units), res._theFormatter, res._isRelative, res._clipMax,
					res.getWizard());
		} else if (calc instanceof dopplerCalc) {
			final dopplerCalc doppler = (dopplerCalc) calc;
			if (params.containsKey(F_NOUGHT)) {
				doppler.setFNought(Double.parseDouble(params.get(F_NOUGHT)));
			}
			if (params.containsKey(SPEED_OF_SOUND)) {
				doppler.setSpeedOfSound(Double.parseDouble(params.get(SPEED_OF_SOUND)));
			}
		} else if (calc instanceof TimeWindowRateCalculation && params.containsKey(WINDOW_SIZE)) {
			((TimeWindowRateCalculation) calc).setWindowSizeMillis(Long.parseLong(params.get(WINDOW_SIZE)));
		}
		return res;
	}

	/** the keys of the calculations, in the order they are offered to the user */
	public static List<String> keys() {
		return List.copyOf(CALCULATIONS.keySet());
	}

	/**
	 * the keys of the state values held by any of these tracks, such as pitch, to
	 * offer after the {@link #keys()} (#1415)
	 */
	public static List<String> stateKeys(final List<?> tracks) {
		final Set<StateKey> keys = new LinkedHashSet<>();
		for (final Object track : tracks) {
			if (track instanceof AdditionalProvider && track instanceof WatchableList) {
				keys.addAll(PlatformStates.of((AdditionalProvider) track).keys());
			}
		}
		final List<String> res = new ArrayList<>();
		for (final StateKey key : keys) {
			res.add(key.toId());
		}
		return res;
	}

	/** the present settings of a calculation, to pass to {@link #create} */

	public static Map<String, String> paramsOf(final toteCalculation calc) {
		if (calc instanceof rangeCalc) {
			return Map.of(UNITS, calc.getUnits());
		} else if (calc instanceof dopplerCalc) {
			final dopplerCalc doppler = (dopplerCalc) calc;
			return Map.of(F_NOUGHT, Double.toString(doppler.getFNought()), SPEED_OF_SOUND,
					Double.toString(doppler.getSpeedOfSound()));
		} else if (calc instanceof TimeWindowRateCalculation) {
			return Map.of(WINDOW_SIZE, Long.toString(((TimeWindowRateCalculation) calc).getWindowSizeMillis()));
		}
		return Map.of();
	}

	/**
	 * extra formatting for the y axis if we're plotting in UK format
	 * (-180...+180), but not for US format
	 */
	private static formattingOperation relBearingFormatter() {
		return relBearingCalc.useUKFormat() ? new RelBearingFormatter() : null;
	}

	private CalculationCatalogue() {
	}
}
