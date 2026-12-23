/*******************************************************************************
 * Debrief - the Open Source Maritime Analysis Application
 * http://debrief.info
 *
 * (C) 2000-2020, Deep Blue C Technology Ltd
 *
 * This library is free software; you can redistribute it and/or
 * modify it under the terms of the Eclipse Public License v1.0
 * (http://www.eclipse.org/legal/epl-v10.html)
 *
 * This library is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.
 *******************************************************************************/

package Debrief.ReaderWriter;

import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;

import Debrief.Wrappers.FixWrapper;
import Debrief.Wrappers.TrackWrapper;
import MWC.GUI.Editable;
import MWC.GUI.Layer;
import MWC.GUI.Layers;
import MWC.GUI.Tools.Action;

/**
 * adds layers that an importer has read into a scratch set of layers to the
 * plot, so that the import can be undone. Positions for a track that the plot
 * already holds are added to that track, as the importers do themselves.
 */
public class ImportedLayersAction implements Action {

	private final Layers _imported;

	private final Layers _target;

	private final String _description;

	/**
	 * what we added, worked out the first time we run, so that a redo adds the
	 * same objects again
	 */
	private List<Layer> _newLayers;

	private List<FixWrapper> _newFixes;

	private List<TrackWrapper> _fixOwners;

	public ImportedLayersAction(final Layers imported, final Layers target, final String description) {
		_imported = imported;
		_target = target;
		_description = description;
	}

	@Override
	public void execute() {
		if (_newLayers == null) {
			_newLayers = new ArrayList<>();
			_newFixes = new ArrayList<>();
			_fixOwners = new ArrayList<>();
			final Enumeration<Editable> layers = _imported.elements();
			while (layers.hasMoreElements()) {
				final Layer layer = (Layer) layers.nextElement();
				final Layer existing = _target.findLayer(layer.getName());
				if (existing instanceof TrackWrapper && layer instanceof TrackWrapper) {
					final Enumeration<Editable> fixes = ((TrackWrapper) layer).getPositionIterator();
					while (fixes.hasMoreElements()) {
						_newFixes.add((FixWrapper) fixes.nextElement());
						_fixOwners.add((TrackWrapper) existing);
					}
				} else {
					_newLayers.add(layer);
				}
			}
		}

		for (final Layer layer : _newLayers) {
			_target.addThisLayer(layer);
		}
		for (int i = 0; i < _newFixes.size(); i++) {
			_fixOwners.get(i).addFix(_newFixes.get(i));
		}
		_target.fireExtended();
	}

	/**
	 * @return whether there is anything to add
	 */
	public boolean isEmpty() {
		return _imported.size() == 0;
	}

	@Override
	public boolean isRedoable() {
		return true;
	}

	@Override
	public boolean isUndoable() {
		return true;
	}

	@Override
	public String toString() {
		return _description;
	}

	@Override
	public void undo() {
		for (int i = 0; i < _newFixes.size(); i++) {
			_fixOwners.get(i).removeFix(_newFixes.get(i));
		}
		for (final Layer layer : _newLayers) {
			_target.removeThisLayer(layer);
		}
		_target.fireExtended();
	}
}
