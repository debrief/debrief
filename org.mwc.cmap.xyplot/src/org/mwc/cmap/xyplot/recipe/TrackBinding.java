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
import java.util.Enumeration;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import Debrief.Wrappers.TacticalDataWrapper;
import MWC.GUI.Editable;
import MWC.GUI.HasEditables;
import MWC.GUI.Layers;
import MWC.GenericData.WatchableList;

/**
 * The tracks of one plot that an XY plot is drawn from.
 *
 * @param primary   the primary track, or null if there isn't one
 * @param tracks    every track to use, including any primary
 * @param missing   the names that the plot doesn't hold
 * @param ambiguous the names that match more than one item in the plot. They are
 *                  treated as missing
 */
public record TrackBinding(WatchableList primary, List<WatchableList> tracks, List<String> missing,
		List<String> ambiguous) {

	/**
	 * find the tracks that a recipe names. The names have to match exactly.
	 * {@link Layers#findLayer} can't be used: it ignores case, returns the first of
	 * several matches, and skips large layers
	 */
	public static TrackBinding byName(final XYPlotRecipe recipe, final Layers layers) {
		final List<WatchableList> tracks = new ArrayList<>();
		final List<String> missing = new ArrayList<>();
		final List<String> ambiguous = new ArrayList<>();

		final Set<String> names = new LinkedHashSet<>();
		if (recipe.primaryName() != null) {
			names.add(recipe.primaryName());
		}
		names.addAll(recipe.secondaryNames());

		WatchableList primary = null;
		for (final String name : names) {
			final List<WatchableList> matches = find(name, layers);
			if (matches.size() == 1) {
				tracks.add(matches.get(0));
				if (name.equals(recipe.primaryName())) {
					primary = matches.get(0);
				}
			} else {
				(matches.isEmpty() ? missing : ambiguous).add(name);
			}
		}
		return new TrackBinding(primary, tracks, missing, ambiguous);
	}

	/**
	 * the items with this name at the highest level of the plot that has any
	 */
	private static List<WatchableList> find(final String name, final Layers layers) {
		final List<WatchableList> res = new ArrayList<>();
		final Set<Object> seen = Collections.newSetFromMap(new IdentityHashMap<>());
		List<Enumeration<Editable>> level = new ArrayList<>();
		level.add(layers.elements());
		while (!level.isEmpty() && res.isEmpty()) {
			final List<Enumeration<Editable>> nextLevel = new ArrayList<>();
			for (final Enumeration<Editable> items : level) {
				while (items.hasMoreElements()) {
					final Editable item = items.nextElement();
					// (sensors and TMA solutions can't be shown on an XY plot)
					if (item instanceof TacticalDataWrapper || !(item instanceof WatchableList || item instanceof HasEditables)
							|| !seen.add(item)) {
						continue;
					}
					if (item instanceof WatchableList && name.equals(item.getName())) {
						res.add((WatchableList) item);
					}
					if (item instanceof HasEditables) {
						final Enumeration<Editable> children = ((HasEditables) item).elements();
						if (children != null) {
							nextLevel.add(children);
						}
					}
				}
			}
			level = nextLevel;
		}
		return res;
	}

	/** the tracks that the user selected */
	public static TrackBinding of(final WatchableList primary, final List<WatchableList> tracks) {
		return new TrackBinding(primary, tracks, List.of(), List.of());
	}

	public TrackBinding {
		tracks = List.copyOf(tracks);
		missing = List.copyOf(missing);
		ambiguous = List.copyOf(ambiguous);
	}
}
