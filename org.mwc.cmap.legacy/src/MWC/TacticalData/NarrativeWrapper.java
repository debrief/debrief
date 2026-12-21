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

package MWC.TacticalData;

import java.beans.IntrospectionException;
import java.beans.MethodDescriptor;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.beans.PropertyDescriptor;
import java.text.SimpleDateFormat;
import java.util.AbstractCollection;
import java.util.Date;
import java.util.Enumeration;
import java.util.Iterator;
import java.util.SortedSet;
import java.util.Vector;
import java.util.concurrent.ConcurrentSkipListSet;



import MWC.GUI.Editable;
import MWC.GUI.GriddableSeriesMarker;
import MWC.GUI.Layer;
import MWC.GUI.Layers;
import MWC.GUI.Plottable;
import MWC.GUI.TimeStampedDataItem;
import MWC.GenericData.HiResDate;
import MWC.GenericData.TimePeriod;
import MWC.Utilities.ReaderWriter.ImportManager;
import MWC.Utilities.TextFormatting.GMTDateFormat;

public final class NarrativeWrapper extends MWC.GUI.PlainWrapper
		implements Layer, IRollingNarrativeProvider, GriddableSeriesMarker {

	public static interface GetHiResValue {
		public HiResDate getValue();
	}

	/*
	 * embedded class to allow us to pass the local iterator (Iterator) used
	 * internally outside as an Enumeration
	 */
	protected static final class IteratorWrapper implements Enumeration<Editable> {
		private final Iterator<Editable> _val;

		public IteratorWrapper(final Iterator<Editable> iterator) {
			_val = iterator;
		}

		@Override
		public final boolean hasMoreElements() {
			return _val.hasNext();

		}

		@Override
		public final Editable nextElement() {
			return _val.next();
		}
	}

	/**
	 * the definition of what is editable about this object
	 */
	public final class NarrativeInfo extends EditorType {

		/**
		 * constructor for editable details of a set of Layers
		 *
		 * @param data the Layers themselves
		 */
		public NarrativeInfo(final NarrativeWrapper data) {
			super(data, data.getName(), "Narrative");
		}

		// /**
		// * return a description of this bean, also specifies the custom editor we use
		// *
		// * @return the BeanDescriptor
		// */
		// @Override
		// public final BeanDescriptor getBeanDescriptor()
		// {
		// final BeanDescriptor bp = new BeanDescriptor(NarrativeWrapper.class,
		// Debrief.GUI.Panels.NarrativeViewer.class);
		// bp.setDisplayName("Narrative Viewer");
		// return bp;
		// }

		@Override
		public final MethodDescriptor[] getMethodDescriptors() {
			// just add the reset color field first
			final Class<NarrativeWrapper> c = NarrativeWrapper.class;

			final MethodDescriptor[] mds = { method(c, "exportShape", null, "Export Shape") };

			return mds;
		}

		/**
		 * The things about these Layers which are editable. We don't really use this
		 * list, since we have our own custom editor anyway
		 *
		 * @return property descriptions
		 */
		@Override
		public final PropertyDescriptor[] getPropertyDescriptors() {
			try {
				final PropertyDescriptor[] res = { prop("Name", "the name for this narrative"), };

				return res;
			} catch (final IntrospectionException e) {
				return super.getPropertyDescriptors();
			}
		}
	}

	/**
	 *
	 */
	private static final long serialVersionUID = 1L;

	/**
	 * property type to signify data being added or removed
	 */
	public final static String CONTENTS_CHANGED = "CONTENTS_CHANGED";

	public static final String NARRATIVES_PROPERTY = "NARRATIVES";

	@SuppressWarnings("deprecation")
	public static NarrativeWrapper createDummyData(final String title, final int len) {
		final NarrativeWrapper res = new NarrativeWrapper(title);
		final Date newDate = new Date(2005, 06, (int) (Math.random() * 12), (int) (Math.random() * 13), 33);
		for (int i = 0; i < len; i++) {
			String entryTxt = "entry number " + i + " for narrative:" + title;

			if (Math.random() > 0.9) {
				entryTxt += "\n and more...";
			}
			final NarrativeEntry ne = new NarrativeEntry(title, "type_" + (int) (Math.random() * 5),
					new HiResDate(newDate.getTime() + i * 10000, 0), entryTxt);

			res.add(ne);
		}

		return res;
	}

	private String _myName = "blank";
	/**
	 * where we store our narrative data
	 */
	private final ConcurrentSkipListSet<Editable> _myEntries;

	/**
	 * our editor
	 */
	transient private EditorType _myEditor;

	/**
	 * the line width to draw
	 */
	private int _lineWidth = 1;

	/**
	 * anybody listening to this narrative data
	 *
	 */
	private transient Vector<INarrativeListener> _myListeners;

	private final PropertyChangeListener _dateChangeListener;

	private PropertyChangeListener _narrativeViewerListener;

	/**
	 * constructor, of course.
	 *
	 * @param title
	 */
	public NarrativeWrapper(final String title) {
		_dateChangeListener = new PropertyChangeListener() {
			@Override
			public void propertyChange(final PropertyChangeEvent evt) {
				// double-check it's the date
				if (evt.getPropertyName().equals(NarrativeEntry.DTG)) {
					if (evt.getSource() instanceof NarrativeEntry) {
						final NarrativeEntry entry = (NarrativeEntry) evt.getSource();

						final Object oldValue = evt.getOldValue();
						final Object newValue = evt.getNewValue();
						if (oldValue instanceof GetHiResValue && newValue instanceof GetHiResValue) {
							final HiResDate oldHiResValue = ((GetHiResValue) oldValue).getValue();
							final HiResDate newHiResValue = ((GetHiResValue) newValue).getValue();

							/**
							 * This part was tricky. Previously we were editing the key, so the element was
							 * getting lost in the tree. So, what I am doing here is to store the old value
							 * again to find the item in the tree, removing it, and then adding it again.
							 * The idea is to resort the items.
							 *
							 * Saul
							 */

							entry.setDTG(oldHiResValue);
							_myEntries.remove(entry);
							entry.setDTG(newHiResValue);
							_myEntries.add(entry);
						}
					}
				}
			}
		};
		_myEntries = new ConcurrentSkipListSet<Editable>();
		_myName = title;
	}

	@Override
	public final void add(final Editable editable) {
		// check it's a narrative entry
		if (editable instanceof NarrativeEntry) {
			// listen for date changes, since we'll have to re-order
			editable.getInfo().addPropertyChangeListener(NarrativeEntry.DTG, _dateChangeListener);

			if (_narrativeViewerListener != null) {
				editable.getInfo().addPropertyChangeListener(_narrativeViewerListener);
			}
			((NarrativeEntry) editable).setNarrativeWrapper(this);
			_myEntries.add(editable);

			// and inform anybody who happens to be listening
			getSupport().firePropertyChange(NARRATIVES_PROPERTY, null, this);

			// also tell the listeners
			if (_myListeners != null) {
				for (final Iterator<INarrativeListener> iter = _myListeners.iterator(); iter.hasNext();) {
					final INarrativeListener thisL = iter.next();
					thisL.newEntry((NarrativeEntry) editable);
				}
			}
		}
	}

	@Override
	public void addNarrativeListener(final String category, final INarrativeListener listener) {
		if (_myListeners == null)
			_myListeners = new Vector<INarrativeListener>(1, 1);

		_myListeners.add(listener);
	}

	@Override
	public final void append(final Layer layer) {
		// don't bother
	}

	@Override
	public void doSave(final String message) {
		throw new IllegalArgumentException("should not have called manual save for Sensor Wrapper");
	}

	@Override
	public final Enumeration<Editable> elements() {
		return new IteratorWrapper(_myEntries.iterator());
	}

	@Override
	public final void exportShape() {
		ImportManager.exportThis(this);
	}

	/**
	 * filter the list to the specified time period
	 */
	public void filterListTo(final TimePeriod period) {
		boolean updated = false;
		final Enumeration<Editable> enumer = elements();
		while (enumer.hasMoreElements()) {
			final Plottable thisP = (Plottable) enumer.nextElement();
			if (thisP instanceof NarrativeEntry) {
				final NarrativeEntry wl = (NarrativeEntry) thisP;

				final boolean isVisible = period.contains(wl.getDTG());

				if (!updated && wl.getVisible() != isVisible) {
					updated = true;
				}

				wl.setVisible(isVisible);
			}
		}

		// ok, has there been a change?
		if (updated && _myListeners != null) {
			for (final Iterator<INarrativeListener> iter = _myListeners.iterator(); iter.hasNext();) {
				final INarrativeListener thisL = iter.next();
				thisL.filtered();
			}
		}
	}

	@Override
	public final MWC.GenericData.WorldArea getBounds() {
		return null;
	}

	public final AbstractCollection<Editable> getData() {
		return _myEntries;
	}

	/**
	 * convenience function to find the narrative entry immediately before the
	 * supplied dtg.
	 *
	 * @param dtg the time to find an entry for
	 * @return
	 */
	public NarrativeEntry getEntryNearestTo(final HiResDate dtg) {
		NarrativeEntry res = null;

		// ahh, do we have data?
		if (!_myEntries.isEmpty()) {
			final NarrativeEntry firstN = (NarrativeEntry) _myEntries.first();
			final NarrativeEntry lastN = (NarrativeEntry) _myEntries.last();
			// just see if this dtg is outside our time period
			if (dtg.lessThan(firstN.getDTG())) {
				// hmm, off the start of the plot
				res = null;
			} else if (dtg.greaterThan(lastN.getDTG())) {
				res = (NarrativeEntry) _myEntries.last();
			} else {

				// create an object to use for comparisons
				final NarrativeEntry toTest = new NarrativeEntry("", dtg, " ");

				// and retrieve all items before this one
				final SortedSet<Editable> before = _myEntries.headSet(toTest);

				// did we find any?
				if (before != null)
					res = (NarrativeEntry) before.last();
			}
		}

		return res;
	}

	@Override
	public final EditorType getInfo() {
		if (_myEditor == null)
			_myEditor = new NarrativeInfo(this);

		return _myEditor;
	}

	/**
	 * the line thickness (convenience wrapper around width)
	 *
	 * @return
	 */
	@Override
	public int getLineThickness() {
		return _lineWidth;
	}

	@Override
	public final String getName() {
		return _myName;
	}

	/**
	 * ok, retrieve the back-history
	 *
	 * @param categories
	 * @return
	 */
	@Override
	public NarrativeEntry[] getNarrativeHistory(final String[] categories) {
		NarrativeEntry[] res = new NarrativeEntry[] {};
		// ok, cn
		final Vector<NarrativeEntry> theNarrs = new Vector<NarrativeEntry>(10, 10);
		final Iterator<Editable> iter = getData().iterator();
		while (iter.hasNext()) {
			final NarrativeEntry ne = (NarrativeEntry) iter.next();
			theNarrs.add(ne);
		}
		res = theNarrs.toArray(res);

		return res;
	}

	@Override
	public Editable getSampleGriddable() {
		Editable res = null;

		// check we have an item before we edit it
		final Enumeration<Editable> eles = this.elements();
		if (eles.hasMoreElements())
			res = eles.nextElement();
		return res;
	}

	/**
	 * find the time period covered by this narrative data
	 *
	 * @return the inclusive time period
	 */
	public TimePeriod getTimePeriod() {
		final TimePeriod res;

		if (_myEntries.isEmpty()) {
			res = null;
		} else {
			final HiResDate start = ((NarrativeEntry) _myEntries.first()).getDTG();
			final HiResDate end = ((NarrativeEntry) _myEntries.last()).getDTG();
			res = new TimePeriod.BaseTimePeriod(start, end);
		}
		return res;
	}

	@Override
	public final boolean hasEditor() {
		return true;
	}

	@Override
	public boolean hasOrderedChildren() {
		return true;
	}

	@Override
	public TimeStampedDataItem makeCopy(final TimeStampedDataItem item) {
		if (!(item instanceof NarrativeEntry)) {
			throw new IllegalArgumentException("I am expecting the Observation's, don't know how to copy " + item);
		}

		final NarrativeEntry template = (NarrativeEntry) item;

		// note, we silently drop duplicate narratives. So, consciously ensure the
		// new entry has unique text
		final SimpleDateFormat sdf = new GMTDateFormat("HH:mm:ss");
		final String pending = "Pending_" + sdf.format(new Date());

		final NarrativeEntry result = new NarrativeEntry(template.getTrackName(), template.getType(),
				new HiResDate(template.getDTG()), pending);
		result.setVisible(template.getVisible());
		return result;
	}

	@Override
	public final void paint(final MWC.GUI.CanvasType canvas) {
		// don't bother
	}

	@Override
	public final void removeElement(final Editable editable) {
		// check it's a narrative entry
		if (editable instanceof NarrativeEntry) {
			_myEntries.remove(editable);

			// and inform anybody who happens to be listening
			getSupport().firePropertyChange(NARRATIVES_PROPERTY, null, this);

			// stop listening to it
			editable.getInfo().removePropertyChangeListener(NarrativeEntry.DTG, _dateChangeListener);

			// and the narrative listeners, if we have one
			if (_myListeners != null) {
				for (final Iterator<INarrativeListener> iter = _myListeners.iterator(); iter.hasNext();) {
					final INarrativeListener thisL = iter.next();
					thisL.entryRemoved((NarrativeEntry) editable);
				}
			}
		}
	}

	@Override
	public void removeNarrativeListener(final String category, final INarrativeListener listener) {
		_myListeners.remove(listener);
	}

	@Override
	public boolean requiresManualSave() {
		return false;
	}

	/**
	 * the line thickness (convenience wrapper around width)
	 */
	public void setLineThickness(final int val) {
		_lineWidth = val;
	}

	@Override
	public final void setName(final String name) {
		_myName = name;
	}

	public void setNarrativeViewerListener(final PropertyChangeListener _narrativeViewerListener) {
		this._narrativeViewerListener = _narrativeViewerListener;
		for (final Editable e : _myEntries) {
			e.getInfo().removePropertyChangeListener(_narrativeViewerListener);
			e.getInfo().addPropertyChangeListener(_narrativeViewerListener);
		}
	}

	/**
	 * how many entries do we have?
	 *
	 */
	@Override
	public int size() {
		return _myEntries.size();
	}

	@Override
	public boolean supportsAddRemove() {
		return true;
	}

	@Override
	public final String toString() {
		return getName() + " (" + _myEntries.size() + " items)";
	}

}
