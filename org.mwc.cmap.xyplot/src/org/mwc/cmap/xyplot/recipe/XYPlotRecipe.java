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
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.eclipse.ui.IMemento;

/**
 * What an XY plot draws, as names and settings only, so that the same graph can
 * be made from any plot that holds the same tracks (#4516). It never holds a
 * track, since the plot that owns the track may close.
 *
 * @param calcKey        the calculation, as a key of
 *                       {@link CalculationCatalogue}
 * @param calcParams     the settings of the calculation, such as its units
 * @param primaryName    the primary track, or null if the calculation isn't
 *                       relative
 * @param secondaryNames the other tracks, in the order of their lines
 */
public record XYPlotRecipe(String calcKey, Map<String, String> calcParams, String primaryName,
		List<String> secondaryNames) {

	private static final String CALC_KEY = "CalcKey";
	private static final String CALC_PARAM = "CalcParam";
	private static final String PRIMARY_NAME = "PrimaryName";
	private static final String SECONDARY = "Secondary";
	private static final String NAME = "Name";
	private static final String VALUE = "Value";

	/**
	 * @return the recipe in this memento, or null if it doesn't hold one
	 */
	public static XYPlotRecipe fromMemento(final IMemento memento) {
		final String key = memento.getString(CALC_KEY);
		if (key == null) {
			return null;
		}
		final Map<String, String> params = new LinkedHashMap<>();
		for (final IMemento child : memento.getChildren(CALC_PARAM)) {
			params.put(child.getString(NAME), child.getString(VALUE));
		}
		final List<String> secondaries = new ArrayList<>();
		for (final IMemento child : memento.getChildren(SECONDARY)) {
			secondaries.add(child.getString(NAME));
		}
		return new XYPlotRecipe(key, params, memento.getString(PRIMARY_NAME), secondaries);
	}

	public XYPlotRecipe {
		calcParams = Collections.unmodifiableMap(new LinkedHashMap<>(calcParams));
		secondaryNames = List.copyOf(secondaryNames);
	}

	public void toMemento(final IMemento memento) {
		memento.putString(CALC_KEY, calcKey);
		for (final Map.Entry<String, String> param : calcParams.entrySet()) {
			final IMemento child = memento.createChild(CALC_PARAM);
			child.putString(NAME, param.getKey());
			child.putString(VALUE, param.getValue());
		}
		if (primaryName != null) {
			memento.putString(PRIMARY_NAME, primaryName);
		}
		for (final String name : secondaryNames) {
			memento.createChild(SECONDARY).putString(NAME, name);
		}
	}
}
