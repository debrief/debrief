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
package org.mwc.cmap.core;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.lang.ref.WeakReference;
import java.util.Objects;

import org.eclipse.swt.widgets.Display;
import org.eclipse.ui.IEditorPart;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.IWorkbenchWindow;
import org.eclipse.ui.PlatformUI;

/**
 * the preferences that one plot has values of its own for, which it uses in
 * place of the analyst's (#5467). A value of null means that it uses the
 * analyst's.
 */
public final class PlotPreferences {

	/** the name of the change that's fired for the range units */
	public static final String RANGE_UNITS = "RangeUnits";

	/** the name of the change that's fired for the Narrative Viewer's format */
	public static final String NARRATIVE_FORMAT = "NarrativeDateFormat";

	/** the plot being drawn by this thread, which may not be the active one */
	private static final ThreadLocal<PlotPreferences> _drawing = new ThreadLocal<>();

	/**
	 * the last plot we found to be active, for when something else is, or when we're
	 * asked from another thread
	 */
	private static volatile WeakReference<PlotPreferences> _lastActive = new WeakReference<>(null);

	/**
	 * the range units to use now: those of the plot that's being drawn, or else of
	 * the active plot
	 *
	 * @return the units, or null to use the analyst's preference
	 */
	static String currentRangeUnits() {
		final PlotPreferences drawing = _drawing.get();
		final PlotPreferences plot = drawing != null ? drawing : findActive();
		return plot == null ? null : plot.getRangeUnits();
	}

	private static PlotPreferences findActive() {
		// we can only look at the workbench from the UI thread
		if (PlatformUI.isWorkbenchRunning() && Display.getCurrent() != null) {
			final IWorkbenchWindow window = PlatformUI.getWorkbench().getActiveWorkbenchWindow();
			final IWorkbenchPage page = window == null ? null : window.getActivePage();
			final IEditorPart editor = page == null ? null : page.getActiveEditor();
			final PlotPreferences active = editor == null ? null : editor.getAdapter(PlotPreferences.class);
			if (active != null && active != _lastActive.get()) {
				_lastActive = new WeakReference<>(active);
			}
		}
		return _lastActive.get();
	}

	private final PropertyChangeSupport _listeners = new PropertyChangeSupport(this);

	private volatile String _rangeUnits;

	private volatile String _narrativeFormat;

	public void addPropertyChangeListener(final PropertyChangeListener listener) {
		_listeners.addPropertyChangeListener(listener);
	}

	public void removePropertyChangeListener(final PropertyChangeListener listener) {
		_listeners.removePropertyChangeListener(listener);
	}

	/**
	 * @return one of the units in UnitsPropertyEditor, or null
	 */
	public String getRangeUnits() {
		return _rangeUnits;
	}

	public void setRangeUnits(final String units) {
		final String old = _rangeUnits;
		_rangeUnits = units;
		if (!Objects.equals(old, units)) {
			_listeners.firePropertyChange(RANGE_UNITS, old, units);
		}
	}

	/**
	 * @return one of the formats in DateFormatPropertyEditor, or null
	 */
	public String getNarrativeFormat() {
		return _narrativeFormat;
	}

	public void setNarrativeFormat(final String format) {
		final String old = _narrativeFormat;
		_narrativeFormat = format;
		if (!Objects.equals(old, format)) {
			_listeners.firePropertyChange(NARRATIVE_FORMAT, old, format);
		}
	}

	/**
	 * draw this plot with its own preferences, even if another plot is active
	 */
	public void draw(final Runnable drawing) {
		final PlotPreferences previous = _drawing.get();
		_drawing.set(this);
		try {
			drawing.run();
		} finally {
			_drawing.set(previous);
		}
	}

	/** the plot has closed, so stop using its preferences */
	public void close() {
		if (_lastActive.get() == this) {
			_lastActive = new WeakReference<>(null);
		}
	}
}
