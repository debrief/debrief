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

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

import Debrief.Wrappers.FixWrapper;
import Debrief.Wrappers.SensorContactWrapper;
import Debrief.Wrappers.TMAContactWrapper;
import Debrief.Wrappers.TrackWrapper;
import Debrief.Wrappers.Track.TrackSegment;
import MWC.GUI.Editable;
import MWC.GUI.Layers;

/**
 * the REP files loaded into one open plot, and what each put there (#1793). It's
 * kept in memory with the plot's layers, and never saved
 */
public final class RepSourceRegistry {

	private static final Map<Layers, RepSourceRegistry> REGISTRIES = Collections.synchronizedMap(new WeakHashMap<>());

	/**
	 * the registry for these layers, if there is one
	 *
	 * @return the registry, or null if no REP file has been loaded into them
	 */
	public static RepSourceRegistry find(final Layers layers) {
		return layers == null ? null : REGISTRIES.get(layers);
	}

	/** the registry for these layers, made if need be */
	public static RepSourceRegistry of(final Layers layers) {
		synchronized (REGISTRIES) {
			return REGISTRIES.computeIfAbsent(layers, k -> new RepSourceRegistry());
		}
	}

	/** forget the files loaded into these layers, as when the plot is closed */
	public static void release(final Layers layers) {
		REGISTRIES.remove(layers);
	}

	private final List<RepSource> _sources = new CopyOnWriteArrayList<>();

	private RepSourceRegistry() {
	}

	public void add(final RepSource source) {
		_sources.add(source);
	}

	/**
	 * whether another file, or the plot itself, added positions to a track that
	 * this file created
	 */
	public boolean appendedByOther(final RepSource source, final TrackWrapper track) {
		for (final RepSource other : _sources) {
			if (other != source && other.getAppendedTracks().contains(track)) {
				return true;
			}
		}
		return false;
	}

	public List<RepSource> getSources() {
		return Collections.unmodifiableList(new ArrayList<>(_sources));
	}

	public void remove(final RepSource source) {
		_sources.remove(source);
	}

	/**
	 * the file an item came from. A position, cut or segment belongs to its track
	 * or sensor
	 *
	 * @param item the item, as right-clicked
	 * @return the file, or null
	 */
	public RepSource sourceFor(final Editable item) {
		Editable target = item;
		if (item instanceof FixWrapper) {
			final Object track = ((FixWrapper) item).getTrackWrapper();
			target = track instanceof Editable ? (Editable) track : null;
		} else if (item instanceof SensorContactWrapper) {
			target = ((SensorContactWrapper) item).getSensor();
		} else if (item instanceof TMAContactWrapper) {
			target = ((TMAContactWrapper) item).getTMATrack();
		} else if (item instanceof TrackSegment) {
			target = ((TrackSegment) item).getWrapper();
		}
		if (target == null) {
			return null;
		}
		// the latest file wins, if two hold the same item
		for (int i = _sources.size() - 1; i >= 0; i--) {
			final RepSource source = _sources.get(i);
			if (source.holds(target)) {
				return source;
			}
		}
		return null;
	}
}
