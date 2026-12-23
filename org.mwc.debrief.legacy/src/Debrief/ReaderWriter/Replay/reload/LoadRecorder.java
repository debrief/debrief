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
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import Debrief.ReaderWriter.Replay.ImportReplay.ProvidesModeSelector.ImportSettings;
import Debrief.ReaderWriter.Replay.reload.SourceLink.Kind;
import Debrief.Wrappers.SensorContactWrapper;
import Debrief.Wrappers.SensorWrapper;
import Debrief.Wrappers.TMAWrapper;
import Debrief.Wrappers.TrackWrapper;
import Debrief.Wrappers.Extensions.PlatformStates;
import Debrief.Wrappers.Extensions.PlatformStates.StateKey;
import MWC.GUI.Editable;
import MWC.GUI.Layer;
import MWC.GUI.Layers;
import MWC.GenericData.WorldDistance;

/**
 * works out what loading a REP file put into a plot, by comparing the plot before
 * and after (#1793). That way the importer itself needs no changes to say what it
 * made
 */
public final class LoadRecorder {

	/** a track as it was before the file was loaded */
	private static final class TrackBefore {
		final Set<Editable> sensors = identitySet();
		final Set<Editable> solutions = identitySet();
		final Set<Editable> shapes = identitySet();
		final int fixes;
		final Map<StateKey, Integer> states = new HashMap<>();

		TrackBefore(final TrackWrapper track) {
			sensors.addAll(Collections.list(track.getSensors().elements()));
			solutions.addAll(Collections.list(track.getSolutions().elements()));
			shapes.addAll(Collections.list(track.getDynamicShapes().elements()));
			fixes = track.numFixes();
			final PlatformStates values = PlatformStates.of(track);
			for (final StateKey key : values.keys()) {
				states.put(key, values.readings(key).size());
			}
		}
	}

	/** a sensor's names in the file, before the user could rename it */
	private static final class SensorNames {
		final String name;
		final String trackName;
		final boolean hadRange;

		SensorNames(final SensorWrapper sensor) {
			name = sensor.getName();
			trackName = sensor.getTrackName();
			hadRange = firstRange(sensor) != null;
		}
	}

	private static WorldDistance firstRange(final SensorWrapper sensor) {
		for (final Editable item : Collections.list(sensor.elements())) {
			final WorldDistance range = ((SensorContactWrapper) item).getRange();
			if (range != null) {
				return range;
			}
		}
		return null;
	}

	static <T> Set<T> identitySet() {
		return Collections.newSetFromMap(new IdentityHashMap<>());
	}

	/** whether we look inside a layer. Chart and backdrop layers can be huge */
	static boolean holdsAnnotations(final Layer layer) {
		return layer instanceof MWC.GUI.BaseLayer || layer instanceof MWC.TacticalData.NarrativeWrapper;
	}

	private final Layers _layers;
	private final Set<Layer> _layersBefore = identitySet();
	private final Map<TrackWrapper, TrackBefore> _tracksBefore = new IdentityHashMap<>();
	private final Map<Layer, Set<Editable>> _elementsBefore = new IdentityHashMap<>();
	private final Map<SensorWrapper, SensorNames> _sensorNames = new IdentityHashMap<>();

	/**
	 * take a note of the plot, before a file is loaded into it
	 *
	 * @param layers the plot
	 */
	public LoadRecorder(final Layers layers) {
		_layers = layers;
		for (final Layer layer : RepReloader.topLayers(layers)) {
			_layersBefore.add(layer);
			if (layer instanceof TrackWrapper) {
				_tracksBefore.put((TrackWrapper) layer, new TrackBefore((TrackWrapper) layer));
			} else if (holdsAnnotations(layer)) {
				final Set<Editable> items = identitySet();
				items.addAll(Collections.list(layer.elements()));
				_elementsBefore.put(layer, items);
			}
		}
	}

	/**
	 * work out what the file put into the plot
	 *
	 * @param path    the file
	 * @param answers how its positions were imported, or null
	 * @return the record, or null if the file put nothing in the plot
	 */
	public RepSource finish(final String path, final ImportSettings answers) {
		final RepSource source = new RepSource(path, answers);
		final List<SourceLink> links = new ArrayList<>();
		for (final Layer layer : RepReloader.topLayers(_layers)) {
			final boolean isNew = !_layersBefore.contains(layer);
			if (layer instanceof TrackWrapper) {
				final TrackWrapper track = (TrackWrapper) layer;
				final TrackBefore before = isNew ? null : _tracksBefore.get(track);
				if (isNew) {
					links.add(new SourceLink(Kind.TRACK, track, null, track.getName(), null, null));
				} else if (before != null && track.numFixes() != before.fixes) {
					source.addAppendedTrack(track);
				}
				recordChildren(source, links, track, before);
			} else if (holdsAnnotations(layer)) {
				final Set<Editable> before = _elementsBefore.get(layer);
				if (isNew) {
					links.add(new SourceLink(Kind.LAYER, layer, null, layer.getName(), null, null));
				}
				for (final Editable item : Collections.list(layer.elements())) {
					if (before == null || !before.contains(item)) {
						links.add(new SourceLink(Kind.ELEMENT, item, layer, item.getName(), layer.getName(), null));
					}
				}
			} else if (isNew) {
				// a layer we can't look inside. Replace it whole
				links.add(new SourceLink(Kind.LAYER, layer, null, layer.getName(), null, null));
			}
		}
		if (links.isEmpty() && source.getAppendedTracks().isEmpty()) {
			return null;
		}
		source.setLinks(links);
		return source;
	}

	/**
	 * note the sensors the file holds, before the user is asked to name them, so we
	 * know their names in the file
	 */
	public void noteSensors(final Collection<SensorWrapper> sensors) {
		for (final SensorWrapper sensor : sensors) {
			_sensorNames.put(sensor, new SensorNames(sensor));
		}
	}

	private void recordChildren(final RepSource source, final List<SourceLink> links, final TrackWrapper track,
			final TrackBefore before) {
		final String trackName = track.getName();
		for (final Editable item : Collections.list(track.getSensors().elements())) {
			if (before == null || !before.sensors.contains(item)) {
				links.add(recordSensor(source, track, (SensorWrapper) item));
			}
		}
		for (final Editable item : Collections.list(track.getSolutions().elements())) {
			if (before == null || !before.solutions.contains(item)) {
				final TMAWrapper solution = (TMAWrapper) item;
				final String host = solution.getTrackName() == null ? trackName : solution.getTrackName();
				links.add(new SourceLink(Kind.SOLUTION, solution, track, solution.getName(), host, null));
			}
		}
		for (final Editable item : Collections.list(track.getDynamicShapes().elements())) {
			if (before == null || !before.shapes.contains(item)) {
				links.add(new SourceLink(Kind.SHAPES, item, track, item.getName(), trackName, null));
			}
		}
		final List<StateKey> keys = newStateKeys(track, before);
		if (!keys.isEmpty()) {
			links.add(new SourceLink(Kind.STATES, track, track, trackName, trackName, keys));
		}
	}

	/** link a sensor the load added, and keep any range the user gave its cuts */
	private SourceLink recordSensor(final RepSource source, final TrackWrapper track, final SensorWrapper sensor) {
		final SensorNames names = _sensorNames.get(sensor);
		final String name = names == null ? sensor.getName() : names.name;
		final String host = names == null || names.trackName == null ? track.getName() : names.trackName;
		// the user gave a range to cuts that had none
		final WorldDistance range = firstRange(sensor);
		if (names != null && !names.hadRange && range != null) {
			source.addSensorRange(host, name, range);
		}
		return new SourceLink(Kind.SENSOR, sensor, track, name, host, null);
	}

	/** the state values the load added readings to */
	private static List<StateKey> newStateKeys(final TrackWrapper track, final TrackBefore before) {
		final PlatformStates values = PlatformStates.of(track);
		final List<StateKey> keys = new ArrayList<>();
		for (final StateKey key : values.keys()) {
			final Integer count = before == null ? null : before.states.get(key);
			if (count == null || count != values.readings(key).size()) {
				keys.add(key);
			}
		}
		return keys;
	}
}
