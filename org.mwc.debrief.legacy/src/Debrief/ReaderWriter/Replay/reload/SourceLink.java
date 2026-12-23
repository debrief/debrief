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

import Debrief.Wrappers.Extensions.PlatformStates.StateKey;
import MWC.GUI.Editable;
import MWC.GUI.Layer;

/**
 * ties an item in the plot to the REP file it came from, and to its name in that
 * file (#1793). Names on screen can change, so matching uses the name in the file
 */
public final class SourceLink {

	/** what sort of item, which says how it's matched and replaced */
	public enum Kind {
		/** a track the file created. The item is a TrackWrapper */
		TRACK,
		/** a sensor the file added to a track. The host is the track */
		SENSOR,
		/** a TMA solution the file added to a track. The host is the track */
		SOLUTION,
		/** a set of dynamic shapes the file added to a track. The host is the track */
		SHAPES,
		/** state values the file added to a track. The item and host are the track */
		STATES,
		/** a layer the file created, other than a track */
		LAYER,
		/** an item the file added to a layer. The host is the layer */
		ELEMENT
	}

	private final Kind _kind;
	private final Editable _item;
	private final Layer _host;
	private final String _nameInFile;
	private final String _hostNameInFile;
	private final List<StateKey> _stateKeys;

	/**
	 * @param kind           what sort of item
	 * @param item           the item in the plot
	 * @param host           its parent in the plot, or null for a top-level layer
	 * @param nameInFile     its name in the file
	 * @param hostNameInFile its parent's name in the file, or null
	 * @param stateKeys      for STATES, the values the file gave the track
	 */
	public SourceLink(final Kind kind, final Editable item, final Layer host, final String nameInFile,
			final String hostNameInFile, final List<StateKey> stateKeys) {
		_kind = kind;
		_item = item;
		_host = host;
		_nameInFile = nameInFile;
		_hostNameInFile = hostNameInFile;
		_stateKeys = stateKeys == null ? Collections.emptyList()
				: Collections.unmodifiableList(new ArrayList<>(stateKeys));
	}

	public String getHostNameInFile() {
		return _hostNameInFile;
	}

	public Layer getHost() {
		return _host;
	}

	public Editable getItem() {
		return _item;
	}

	public Kind getKind() {
		return _kind;
	}

	public String getNameInFile() {
		return _nameInFile;
	}

	public List<StateKey> getStateKeys() {
		return _stateKeys;
	}

	@Override
	public String toString() {
		return _kind + " " + _nameInFile + (_hostNameInFile == null ? "" : " in " + _hostNameInFile);
	}
}
