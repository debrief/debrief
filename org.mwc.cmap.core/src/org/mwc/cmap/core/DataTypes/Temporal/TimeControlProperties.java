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

package org.mwc.cmap.core.DataTypes.Temporal;

import java.beans.PropertyChangeEvent;

import org.eclipse.jface.viewers.CellEditor;
import org.eclipse.jface.viewers.ILabelProvider;
import org.eclipse.jface.viewers.LabelProvider;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.ui.views.properties.ComboBoxPropertyDescriptor;
import org.eclipse.ui.views.properties.IPropertyDescriptor;
import org.eclipse.ui.views.properties.IPropertySource2;
import org.eclipse.ui.views.properties.PropertyDescriptor;
import org.mwc.cmap.core.CorePlugin;
import org.mwc.cmap.core.preferences.CMAPPrefsPage;
import org.mwc.cmap.core.property_support.DurationHelper;

import MWC.GUI.Properties.DateFormatPropertyEditor;
import MWC.GUI.Properties.TimeIntervalPropertyEditor;
import MWC.GenericData.Duration;
import MWC.GenericData.HiResDate;
import MWC.TacticalData.temporal.TimeControlPreferences;

public class TimeControlProperties extends java.beans.PropertyChangeSupport
		implements IPropertySource2, TimeControlPreferences {

	/**
	 *
	 */
	private static final long serialVersionUID = 1L;

	static private String[] DTG_FORMAT_STRINGS;

	/**
	 * the property names
	 */
	final public static String LARGE_STEP_ID = "Large Step";

	final public static String SMALL_STEP_ID = "Small Step";

	final public static String STEP_INTERVAL_ID = "Step Interval";

	final public static String DTG_FORMAT_ID = "DTG Format";

	final public static String SLIDER_LIMITS_ID = "Slider limits";

	/**
	 * the small step size
	 */
	private Duration _smallStep, _defaultSmallStep;

	/**
	 * and the large step size
	 */
	private Duration _largeStep, _defaultLargeStep;

	/**
	 * and the time interval between auto-steps
	 */
	private Duration _autoInterval, _defaultAutoInterval;

	/**
	 * and the format for the DTG
	 */
	private Integer _dtgFormat, _defaultFormat;

	/**
	 * and the slider limits (which may be different to the period of the data
	 *
	 */
	private HiResDate _sliderStart, _sliderEnd;

	/**
	 * whether the plot is filtered to the selected period
	 */
	private boolean _filterToPeriod = true;

	/**
	 * static instances of our properties
	 */
	private PropertyDescriptor LARGE_STEP = null;

	private PropertyDescriptor SMALL_STEP = null;

	private PropertyDescriptor AUTO_STEP = null;

	private PropertyDescriptor DTG_FORMAT = null;

	private PropertyDescriptor[] PROPERTY_DESCRIPTORS = null;

	// //////////////////////////////////////////////////////////////
	// constructor
	// ///////////////////////////////////////////////////////////////

	/**
	 * create/initialise our set of properties
	 */
	public TimeControlProperties() {
		super(LARGE_STEP_ID);

		// ok, set the default values
		_smallStep = _defaultSmallStep = new Duration(1, Duration.MINUTES);
		_largeStep = _defaultLargeStep = new Duration(10, Duration.MINUTES);
		_autoInterval = _defaultAutoInterval = new Duration(1, Duration.SECONDS);
		// see if our tags need declaring
		if (DTG_FORMAT_STRINGS == null)
			DTG_FORMAT_STRINGS = DateFormatPropertyEditor.getTagList();

		_dtgFormat = _defaultFormat = Integer.valueOf(defaultFormatIndex(preferredFormat()));

	}

	/**
	 * the index of the default DTG format, falling back on ddHHmm if the
	 * preference is missing or not one we offer (#5226)
	 *
	 * @param preferred the format from the preferences, may be null
	 * @return index into the list of formats
	 */
	static int defaultFormatIndex(final String preferred) {
		// note: DateFormatPropertyEditor.getIndexOf can't tell us about a missing
		// format, since its INVALID_INDEX is a real index
		final java.util.List<String> formats = java.util.Arrays.asList(DateFormatPropertyEditor.getTagList());
		final int res = formats.indexOf(preferred);
		return res >= 0 ? res : formats.indexOf(DateFormatPropertyEditor.DATE_FORMAT);
	}

	/**
	 * the user's preferred DTG format for new plots
	 *
	 * @return the format, or null if we're not running inside Debrief
	 */
	private static String preferredFormat() {
		final CorePlugin plugin = CorePlugin.getDefault();
		if (plugin == null) {
			return null;
		}
		final String res = plugin.getPreferenceStore().getString(CMAPPrefsPage.PreferenceConstants.DTG_FORMAT);
		return res == null || res.isEmpty() ? null : res;
	}

	private void fireChange(final String name, final Object oldValue, final Object newValue) {
		final PropertyChangeEvent pe = new PropertyChangeEvent(this, name, oldValue, newValue);
		super.firePropertyChange(pe);
	}

	@Override
	public Duration getAutoInterval() {
		return _autoInterval;
	}

	@Override
	public String getDTGFormat() {
		return DTG_FORMAT_STRINGS[_dtgFormat.intValue()];
	}

	@Override
	public Object getEditableValue() {
		return this;
	}

	@Override
	public Duration getLargeStep() {
		return _largeStep;
	}

	public Duration getLargeStepSize() {
		return _largeStep;
	}

	@Override
	public synchronized IPropertyDescriptor[] getPropertyDescriptors() {
		if (LARGE_STEP == null) {

			// ok, better create our property descriptors

			LARGE_STEP = new PropertyDescriptor(LARGE_STEP_ID, LARGE_STEP_ID) {
				@Override
				public CellEditor createPropertyEditor(final Composite parent) {
					return new DurationHelper.DurationCellEditor(parent);
				}
			};
			LARGE_STEP.setAlwaysIncompatible(true);
			LARGE_STEP.setDescription("The size of the large time step");

			SMALL_STEP = new PropertyDescriptor(SMALL_STEP_ID, SMALL_STEP_ID) {
				@Override
				public CellEditor createPropertyEditor(final Composite parent) {
					return new DurationHelper.DurationCellEditor(parent);
				}

			};
			SMALL_STEP.setAlwaysIncompatible(true);
			SMALL_STEP.setDescription("The size of the small time step");

			// AUTO_STEP = new PropertyDescriptor(STEP_INTERVAL_ID, STEP_INTERVAL_ID)
			// {
			// public CellEditor createPropertyEditor(Composite parent)
			// {
			// return new DurationHelper.DurationCellEditor(parent);
			// }
			// };
			AUTO_STEP = new PropertyDescriptor(STEP_INTERVAL_ID, STEP_INTERVAL_ID) {
				@Override
				public CellEditor createPropertyEditor(final Composite parent) {
					return new DurationHelper.TimeIntervalEditor(parent);
				}

				/**
				 * @return
				 */
				@Override
				public ILabelProvider getLabelProvider() {
					final ILabelProvider provider = new LabelProvider() {
						@Override
						public String getText(final Object element) {
							// ok, this is a duration. get the duration itself
							final Duration dur = (Duration) element;

							// find which is the matching entry
							final TimeIntervalPropertyEditor ep = new TimeIntervalPropertyEditor();
							ep.setValue(new Integer((int) dur.getValueIn(Duration.MILLISECONDS)));

							return ep.getAsText();
						}

					};
					return provider;
				}

			};
			AUTO_STEP.setAlwaysIncompatible(true);
			AUTO_STEP.setDescription("The interval between automatic time steps");

			DTG_FORMAT = new ComboBoxPropertyDescriptor(DTG_FORMAT_ID, DTG_FORMAT_ID, DTG_FORMAT_STRINGS) {
			};
			DTG_FORMAT.setAlwaysIncompatible(true);
			DTG_FORMAT.setDescription("The format to use to display the DTG");

			// hey, don't bother putting the DTG format in the properties window
			// anymore - we've got it in the time-controller's
			// drop-down menu
			PROPERTY_DESCRIPTORS = new PropertyDescriptor[] { LARGE_STEP, SMALL_STEP, AUTO_STEP };

		}

		return PROPERTY_DESCRIPTORS;
	}

	@Override
	public Object getPropertyValue(final Object id) {
		Object res = null;
		if (id == LARGE_STEP_ID)
			res = _largeStep;
		else if (id == SMALL_STEP_ID)
			res = _smallStep;
		else if (id == STEP_INTERVAL_ID)
			res = _autoInterval;
		else if (id == DTG_FORMAT_ID)
			res = _dtgFormat;

		return res;
	}

	@Override
	public HiResDate getSliderEndTime() {
		return _sliderEnd;
	}

	// ////////////////////////////////////////////////////
	// AND ACCESSING THE PROPERTIES THEMSELVES
	// ////////////////////////////////////////////////////

	@Override
	public HiResDate getSliderStartTime() {
		return _sliderStart;
	}

	@Override
	public Duration getSmallStep() {
		return _smallStep;
	}

	public Duration getSmallStepSize() {
		return _smallStep;
	}

	public boolean isFilterToPeriod() {
		return _filterToPeriod;
	}

	@Override
	public boolean isPropertyResettable(final Object id) {
		return true;
	}

	@Override
	public boolean isPropertySet(final Object id) {
		boolean res = false;
		if (id == LARGE_STEP_ID)
			res = _largeStep == _defaultLargeStep;
		else if (id == SMALL_STEP_ID)
			res = _smallStep == _defaultSmallStep;
		else if (id == STEP_INTERVAL_ID)
			res = _autoInterval == _defaultAutoInterval;
		else if (id == DTG_FORMAT_ID)
			res = _dtgFormat.equals(_defaultFormat);

		return res;
	}

	@Override
	public void resetPropertyValue(final Object id) {
		Object oldVal = null;
		Object newVal = null;

		if (id == LARGE_STEP_ID) {
			oldVal = _largeStep;
			newVal = _largeStep = _defaultLargeStep;
		} else if (id == SMALL_STEP_ID) {
			oldVal = _smallStep;
			newVal = _smallStep = _defaultSmallStep;
		} else if (id == STEP_INTERVAL_ID) {
			oldVal = _autoInterval;
			newVal = _autoInterval = _defaultAutoInterval;
		} else if (id == DTG_FORMAT_ID) {
			oldVal = _dtgFormat;
			newVal = _dtgFormat = _defaultFormat;
		}

		fireChange((String) id, oldVal, newVal);
	}

	@Override
	public void setAutoInterval(final Duration duration) {
		_autoInterval = duration;
	}

	@Override
	public void setDTGFormat(final String format) {
		final int index = DateFormatPropertyEditor.getIndexOf(format);

		// ok, what's the index
		// if (index == DateFormatPropertyEditor.INVALID_INDEX)
		// {
		// // bugger, didn't find it.
		// index = 0;
		// }

		// ok, sorted.
		_dtgFormat = new Integer(index);
	}

	public void setFilterToPeriod(final boolean filterToPeriod) {
		_filterToPeriod = filterToPeriod;
	}

	@Override
	public void setLargeStep(final Duration step) {
		if (step != null)
			_largeStep = step;
	}

	@Override
	public void setPropertyValue(final Object id, final Object value) {
		Object oldVal = null;
		Object newVal = null;

		if (id == LARGE_STEP_ID) {
			oldVal = _largeStep;
			newVal = _largeStep = (Duration) value;
		} else if (id == SMALL_STEP_ID) {
			oldVal = _smallStep;
			newVal = _smallStep = (Duration) value;
		} else if (id == STEP_INTERVAL_ID) {
			oldVal = _autoInterval;
			newVal = _autoInterval = (Duration) value;
		} else if (id == DTG_FORMAT_ID) {
			oldVal = _dtgFormat;
			newVal = _dtgFormat = (Integer) value;
		}

		fireChange((String) id, oldVal, newVal);

	}

	@Override
	public void setSliderEndTime(final HiResDate dtg) {
		// take a copy, to start with
		final HiResDate oldDTG = dtg;

		// update the value
		_sliderEnd = dtg;

		// and fire the update
		firePropertyChange(SLIDER_LIMITS_ID, oldDTG, _sliderEnd);
	}

	@Override
	public void setSliderStartTime(final HiResDate dtg) {
		// take a copy, to start with
		final HiResDate oldDTG = dtg;

		// update the value
		_sliderStart = dtg;

		// and fire the update
		firePropertyChange(SLIDER_LIMITS_ID, oldDTG, _sliderStart);

	}

	@Override
	public void setSmallStep(final Duration step) {
		if (step != null)
			_smallStep = step;

	}
}
