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

import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;

import org.eclipse.ui.IPropertyListener;
import org.eclipse.ui.IWorkbenchPart;

import MWC.GUI.Layer;
import MWC.GUI.Layers;
import MWC.GUI.Layers.DataListener;
import MWC.GenericData.HiResDate;
import MWC.TacticalData.temporal.TimeProvider;

/**
 * Ties an XY plot to the plot that its data comes from. It owns every listener
 * on that plot, so that they always move together.
 */
public final class PlotFollower {

	/** the XY plot */
	public interface Listener {
		/** the data of the source has changed */
		void dataChanged();

		/** the source has no time period until its data is loaded. Now it has */
		void periodAvailable();

		/** the source has closed, and the XY plot wasn't following */
		void sourceClosed();

		/** there is a different source, because the user activated it */
		void sourceChanged();

		/** the source has a new name, because the user saved it as another file */
		void sourceRenamed();

		void timeChanged(HiResDate time);
	}

	private final Listener _listener;

	private PlotSource _source;

	private boolean _following;

	private boolean _listeningForData;

	private final PropertyChangeListener _timeListener = new PropertyChangeListener() {
		@Override
		public void propertyChange(final PropertyChangeEvent evt) {
			_listener.timeChanged((HiResDate) evt.getNewValue());
		}
	};

	private final PropertyChangeListener _periodListener = new PropertyChangeListener() {
		@Override
		public void propertyChange(final PropertyChangeEvent evt) {
			if (evt.getOldValue() == null && evt.getNewValue() != null) {
				_listener.periodAvailable();
			}
		}
	};

	private final DataListener _dataListener = new DataListener() {
		@Override
		public void dataExtended(final Layers theData) {
			_listener.dataChanged();
		}

		@Override
		public void dataModified(final Layers theData, final Layer changedLayer) {
			_listener.dataChanged();
		}

		@Override
		public void dataReformatted(final Layers theData, final Layer changedLayer) {
			_listener.dataChanged();
		}
	};

	private final IPropertyListener _nameListener = new IPropertyListener() {
		@Override
		public void propertyChanged(final Object source, final int propId) {
			if (propId == IWorkbenchPart.PROP_TITLE) {
				_listener.sourceRenamed();
			}
		}
	};

	public PlotFollower(final Listener listener) {
		_listener = listener;
	}

	/**
	 * the user has activated a plot
	 */
	public void activated(final PlotSource plot) {
		if (_following && plot != null && !isSource(plot.part())) {
			attach(plot);
			_listener.sourceChanged();
		}
	}

	/**
	 * tie the XY plot to this plot, and to no other
	 */
	public void attach(final PlotSource source) {
		detach();
		_source = source;
		if (source.time() != null) {
			source.time().addListener(_timeListener, TimeProvider.TIME_CHANGED_PROPERTY_NAME);
			source.time().addListener(_periodListener, TimeProvider.PERIOD_CHANGED_PROPERTY_NAME);
		}
		if (source.part() instanceof IWorkbenchPart) {
			((IWorkbenchPart) source.part()).addPropertyListener(_nameListener);
		}
		if (_listeningForData) {
			addDataListeners();
		}
	}

	/**
	 * an editor has closed
	 */
	public void closed(final Object part) {
		if (isSource(part)) {
			detach();
			if (!_following) {
				_listener.sourceClosed();
			}
		}
	}

	/**
	 * stop listening to the source
	 */
	public void detach() {
		if (_source != null) {
			if (_source.time() != null) {
				_source.time().removeListener(_timeListener, TimeProvider.TIME_CHANGED_PROPERTY_NAME);
				_source.time().removeListener(_periodListener, TimeProvider.PERIOD_CHANGED_PROPERTY_NAME);
			}
			if (_source.part() instanceof IWorkbenchPart) {
				((IWorkbenchPart) _source.part()).removePropertyListener(_nameListener);
			}
			removeDataListeners();
			_source = null;
		}
	}

	/**
	 * the plot that the XY plot is tied to, or null if there isn't one
	 */
	public PlotSource getSource() {
		return _source;
	}

	public boolean isFollowing() {
		return _following;
	}

	private boolean isSource(final Object part) {
		return _source != null && _source.part() == part;
	}

	/**
	 * whether to move to another plot when the user activates it
	 */
	public void setFollowing(final boolean following) {
		_following = following;
	}

	public void setListeningForData(final boolean listening) {
		if (listening != _listeningForData) {
			_listeningForData = listening;
			if (_source != null) {
				if (listening) {
					addDataListeners();
				} else {
					removeDataListeners();
				}
			}
		}
	}

	private void addDataListeners() {
		final Layers layers = _source.layers();
		if (layers != null) {
			layers.addDataModifiedListener(_dataListener);
			layers.addDataReformattedListener(_dataListener);
			layers.addDataExtendedListener(_dataListener);
		}
	}

	private void removeDataListeners() {
		final Layers layers = _source.layers();
		if (layers != null) {
			layers.removeDataModifiedListener(_dataListener);
			layers.removeDataReformattedListener(_dataListener);
			layers.removeDataExtendedListener(_dataListener);
		}
	}
}
