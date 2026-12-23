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

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import Debrief.ReaderWriter.Replay.ImportReplay;
import Debrief.ReaderWriter.Replay.ImportReplay.ProvidesModeSelector.ImportSettings;
import Debrief.ReaderWriter.Replay.reload.SourceLink.Kind;
import Debrief.Wrappers.TrackWrapper;
import MWC.GUI.Editable;
import MWC.GUI.Layers;
import MWC.GenericData.WorldDistance;

/**
 * a REP file loaded into an open plot: where it is, the answers given when it was
 * loaded, and what it put in the plot (#1793). It lives with the open plot, and
 * isn't saved
 */
public final class RepSource {

	/** used when a file had no positions the first time, so no answer was given */
	static final ImportSettings ALL_POSITIONS = new ImportSettings(ImportReplay.IMPORT_AS_OTG, 0L);

	static String sensorKey(final String trackName, final String sensorName) {
		return RepReloader.lower(trackName) + "\u0000" + sensorName;
	}

	private final String _path;
	private final ImportSettings _answers;
	private final Map<String, WorldDistance> _sensorRanges = new HashMap<>();
	private final Set<TrackWrapper> _appendedTracks = Collections.newSetFromMap(new IdentityHashMap<>());
	private List<SourceLink> _links = new ArrayList<>();
	private volatile boolean _watched;

	/**
	 * @param path    the file
	 * @param answers how positions were imported, or null if nobody was asked
	 */
	public RepSource(final String path, final ImportSettings answers) {
		_path = path;
		_answers = answers;
	}

	/** remember the range the user gave a sensor that had none, at import */
	void addSensorRange(final String trackName, final String sensorName, final WorldDistance range) {
		_sensorRanges.put(sensorKey(trackName, sensorName), range);
	}

	/** tracks that were already in the plot, and that this file added positions to */
	void addAppendedTrack(final TrackWrapper track) {
		_appendedTracks.add(track);
	}

	/** how to import the positions on a reload */
	public ImportSettings getAnswers() {
		return _answers == null ? ALL_POSITIONS : _answers;
	}

	public Set<TrackWrapper> getAppendedTracks() {
		return Collections.unmodifiableSet(_appendedTracks);
	}

	/** the file's name, without its folder */
	public String getFileName() {
		return new File(_path).getName();
	}

	public synchronized List<SourceLink> getLinks() {
		return Collections.unmodifiableList(_links);
	}

	public String getPath() {
		return _path;
	}

	/** the range the user gave a sensor at import, or null */
	WorldDistance getSensorRange(final String trackName, final String sensorName) {
		return _sensorRanges.get(sensorKey(trackName, sensorName));
	}

	/**
	 * whether anything from the file is still in the plot. If not, there's nothing
	 * to right-click, so it can't be reloaded or watched
	 */
	public boolean hasItemsIn(final Layers layers) {
		for (final SourceLink link : getLinks()) {
			if (RepReloader.isPresent(layers, link)) {
				return true;
			}
		}
		return false;
	}

	/** whether this item came from the file */
	public boolean holds(final Editable item) {
		for (final SourceLink link : getLinks()) {
			if (link.getItem() == item && link.getKind() != Kind.STATES) {
				return true;
			}
		}
		return false;
	}

	public boolean isWatched() {
		return _watched;
	}

	synchronized void setLinks(final List<SourceLink> links) {
		_links = new ArrayList<>(links);
	}

	public void setWatched(final boolean watched) {
		_watched = watched;
	}

	@Override
	public String toString() {
		return _path;
	}
}
