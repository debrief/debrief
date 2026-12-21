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

package Debrief.Wrappers;

// Copyright MWC 1999, Debrief 3 Project

import java.awt.Color;
import java.awt.Font;
import java.awt.Point;
import java.beans.BeanInfo;
import java.beans.IntrospectionException;
import java.beans.MethodDescriptor;
import java.beans.PropertyDescriptor;
import java.util.Vector;


import MWC.GUI.CanPlotFaded;
import MWC.GUI.CanvasType;
import MWC.GUI.Defaults;
import MWC.GUI.Editable;
import MWC.GUI.FireReformatted;
import MWC.GUI.Layer;
import MWC.GUI.Layers;
import MWC.GUI.PlainWrapper;
import MWC.GUI.Shapes.DraggableItem;
import MWC.GUI.Shapes.Symbols.PlainSymbol;
import MWC.GenericData.HiResDate;
import MWC.GenericData.TimePeriod;
import MWC.GenericData.Watchable;
import MWC.GenericData.WatchableList;
import MWC.GenericData.WorldArea;
import MWC.GenericData.WorldDistance;
import MWC.GenericData.WorldLocation;
import MWC.GenericData.WorldVector;

public class LabelWrapper extends MWC.GUI.PlainWrapper implements MWC.GenericData.WatchableList,
		MWC.GenericData.Watchable, DraggableItem, Editable.DoNotHighlightMe, CanPlotFaded {
	// ///////////////////////////////////////////////////////////
	// member variables
	// //////////////////////////////////////////////////////////

	// ////////////////////////////////////////////////////
	// bean info for this class
	// ///////////////////////////////////////////////////
	public final class labelInfo extends Editable.EditorType {

		public labelInfo(final LabelWrapper data, final String theName) {
			super(data, theName, "Label:");
		}

		@Override
		public final BeanInfo[] getAdditionalBeanInfo() {

			java.util.Vector<BeanInfo> list = null;

			// see if we have a parent class
			BeanInfo[] res = null;
			BeanInfo sampler = null;

			// see if our parent has any properties
			if (_myParent != null) {
				// create list
				list = new Vector<BeanInfo>(0, 1);

				// add this item to the list
				list.addElement(_myParent.getInfo());

				// take a copy of the data, for us to use as a sample later on
				sampler = _myParent.getInfo();
			}

			// see if our symbol has any properties

			// has it got an editor?
			if (_theShape.hasEditor()) {
				final BeanInfo info = _theShape.getInfo();

				// do we need to create our list?
				if (list == null)
					list = new Vector<BeanInfo>(0, 1);

				// remember it
				list.addElement(info);
			}

			if (list != null) {
				// create the dummy list to show toArray what we are after
				final BeanInfo[] dummy = new BeanInfo[] { sampler };

				// put the list onto the array
				res = list.toArray(dummy);
			}

			return res;
		}

		@Override
		public final MethodDescriptor[] getMethodDescriptors() {
			// just add the reset color field first
			final Class<ShapeWrapper> c = ShapeWrapper.class;
			final MethodDescriptor[] mds = { method(c, "exportThis", null, "Export Shape") };
			return mds;
		}

		@Override
		public final PropertyDescriptor[] getPropertyDescriptors() {
			try {
				final PropertyDescriptor[] res = { prop("Color", "the label color", FORMAT),
						prop("Label", "the text showing"), prop("Font", "the label font", FORMAT),
						displayProp("SymbolVisible", "Symbol visible", "whether a symbol is plotted", FORMAT),
						displayProp("LabelLocation", "Label location", "the relative location of the label", FORMAT),
						expertProp("Location", "the location of the origin of the label", SPATIAL),
						displayProp("SymbolType", "Symbol type", "the type of symbol plotted for this label", FORMAT),
						displayProp("SymbolSize", "Symbol size", "the scale of the symbol", FORMAT),
						displayProp("LabelVisible", "Label visible", "whether the label is plotted", FORMAT),
						prop("Visible", "whether the label and symbol are plotted", FORMAT),
						displayProp("StartDTGProperty", "Time start", "the start DTG", TEMPORAL),
						displayProp("EndDTGProperty", "Time end", "the end DTG", TEMPORAL) };

				// set the custom editors
				res[4].setPropertyEditorClass(MWC.GUI.Properties.LocationPropertyEditor.class);
				res[6].setPropertyEditorClass(MWC.GUI.Shapes.Symbols.SymbolFactoryPropertyEditor.class);
				res[7].setPropertyEditorClass(MWC.GUI.Shapes.Symbols.SymbolScalePropertyEditor.class);

				return res;

			} catch (final IntrospectionException e) {
				System.err.println("Problem generating property editors (see below)");
				e.printStackTrace();
				return super.getPropertyDescriptors();
			}
		}

	}

	/**
	 * property name to indicate that the symbol visibility has been changed
	 */
	public static final String SYMBOL_VIS_CHANGED = "SYMBOL_VIS_CHANGE";

	/**
	 * property name to indicate that the symbol visibility has been changed
	 */
	public static final String LABEL_VIS_CHANGED = "LABEL_VIS_CHANGE";

	// keep track of versions
	static final long serialVersionUID = 1;


	/**
	 * the label
	 */
	private final MWC.GUI.Shapes.TextLabel _theLabel;

	/**
	 * the symbol for this label
	 */
	MWC.GUI.Shapes.Symbols.PlainSymbol _theShape;

	/**
	 * the origin for this text label
	 */
	private WorldLocation _theLocation;

	/**
	 * the time period this object covers
	 */
	private TimePeriod _theTimePeriod;

	/**
	 * our editor
	 */
	transient private Editable.EditorType _myEditor = null;

	/**
	 * whether we plot in the symbol
	 */
	private boolean _plotSymbol = true;

	/**
	 * an editable parent class, if applicable
	 */
	Editable _myParent = null;

	// ///////////////////////////////////////////////////////////
	// member functions
	// //////////////////////////////////////////////////////////

	/**
	 * whether to show the label
	 */
	private boolean _showLabel = true;

	// ///////////////////////////////////////////////////////////
	// constructor
	// //////////////////////////////////////////////////////////
	public LabelWrapper(final String label, final WorldLocation location, final java.awt.Color theColor) {
		this(label, location, theColor, null, null);
	}

	/**
	 * constructor with date info
	 *
	 * @param label    the text to display
	 * @param location the location to centre the label on
	 * @param theColor the colour to plot the text
	 * @param startDTG the start (or centre) time of the label
	 * @param endDTG   the end time, or null if single date value
	 */
	public LabelWrapper(final String label, final WorldLocation location, final java.awt.Color theColor,
			final HiResDate startDTG, final HiResDate endDTG) {
		_theLocation = location;
		_theLabel = new MWC.GUI.Shapes.TextLabel(location, label);
		_theLabel.setColor(theColor);
		_theShape = MWC.GUI.Shapes.Symbols.SymbolFactory.createSymbol("Square");
		_theShape.setColor(theColor);
		_theLabel.setFont(Defaults.getFont());

		// and the dates
		_theTimePeriod = new TimePeriod.BaseTimePeriod(startDTG, endDTG);

	}

	@Override
	public final void filterListTo(final HiResDate start, final HiResDate end) {
		final HiResDate myStart = _theTimePeriod.getStartDTG();
		final HiResDate myEnd = _theTimePeriod.getEndDTG();

		// are we in the time period
		if (myStart != null) {
			// do we have an end time?
			if (myEnd != null) {
				// we must check both ends to see if we overlap
				if ((myStart.lessThan(end)) && (myEnd.greaterThan(start))) {
					setVisible(true);
				} else {
					setVisible(false);
				}
			} else {
				// we just have a centre time, see if it is in the area
				if ((myStart.greaterThan(start)) && (myStart.lessThan(end))) {
					setVisible(true);
				} else {
					setVisible(false);
				}
			}
		} else {
			// we must be visible if we are'nt time related
			setVisible(true);
		}

		// if we have a property support class, fire the filtered event
		if (getSupport() != null)
			getSupport().firePropertyChange(MWC.GenericData.WatchableList.FILTERED_PROPERTY, null, null);

	}

	@Override
	public void findNearestHotSpotIn(final Point cursorPos, final WorldLocation cursorLoc,
			final LocationConstruct currentNearest, final Layer parentLayer, final Layers theData) {
		// calculate the distance
		final WorldDistance thisDist = new WorldDistance(rangeFrom(cursorLoc), WorldDistance.DEGS);

		// see if we're closer
		currentNearest.checkMe(this, thisDist, this.getLocation(), parentLayer);
	}

	@Override
	public final WorldArea getBounds() {
		// get the bounds from the data object (or its location object)
		return _theLabel.getBounds();
	}

	@Override
	public final java.awt.Color getColor() {
		return _theLabel.getColor();
	}

	@Override
	public final double getCourse() {
		return 0;
	}

	@Override
	public final double getDepth() {
		return _theLocation.getDepth();
	}

	@Override
	public final HiResDate getEndDTG() {
		return _theTimePeriod.getEndDTG();
	}

	public final HiResDate getEndDTGProperty() {
		return HiResDate.wrapped(_theTimePeriod.getEndDTG());
	}

	public final Font getFont() {
		return _theLabel.getFont();
	}

	@Override
	public final Editable.EditorType getInfo() {
		if (_myEditor == null)
			_myEditor = new labelInfo(this, this.getName());

		return _myEditor;
	}

	/**
	 * return the set of items which fall inside the indicated period. If an items
	 * has an "alive" period which overlaps this period then it will be returned. If
	 * the item has no time set, then return it as being valid
	 */
	@Override
	public final java.util.Collection<Editable> getItemsBetween(final HiResDate start, final HiResDate end) {
		java.util.Vector<Editable> res = null;

		if (this.getStartDTG() != null) {
			// are we inside this period
			final HiResDate startTime = getStartDTG();
			final HiResDate endTime = getEndDTG();

			// have any dates been set?
			if (startTime != null) {
				// do we have a finish time?
				if (endTime != null) {
					// we have start and finish times, see if we overlap the period at all
					if ((startTime.lessThanOrEqualTo(end)) && (endTime.greaterThanOrEqualTo(start))) {
						res = new Vector<Editable>(0, 1);
					}
				} else {
					// we don't have a finish time, see if we are inside the period
					if ((startTime.greaterThanOrEqualTo(start)) && (startTime.lessThanOrEqualTo(end))) {
						res = new Vector<Editable>(0, 1);
					}
				}

				// do we have any valid data?
				if (res != null) {
					// yes, do we have an end time?
					if (endTime != null) {
						// HI-RES NOT DONE - WHAT ON EARTH IS HAPPENING IN THIS NEXT
						// SECTION?

						// produce data from the last of our start time and the period
						// start, to the first
						// of our finish time and the period end
						final long st = Math.max(startTime.getMicros(), start.getMicros());
						final long en = Math.min(endTime.getMicros(), end.getMicros());

						// work through this dataset, in minutes
						for (long i = st; i <= en; i += 60 * 1000 * 1000) {
							res.addElement(new LabelWrapper(this.getLabel(), this.getLocation(), this.getColor(),
									new HiResDate(0, i), new HiResDate(0, i)));
						}
					} else {
						// HI-RES NOT DONE - WHAT ON EARTH IS HAPPENING IN THIS NEXT
						// SECTION?

						// produce data from the last of our start time and the data start
						// time, to the end time of the
						// data
						final long st = Math.max(startTime.getMicros(), start.getMicros());

						// work through this dataset, in minutes
						for (long i = st; i <= end.getMicros(); i += 60 * 1000 * 1000) {
							res.addElement(new LabelWrapper(this.getLabel(), this.getLocation(), this.getColor(),
									new HiResDate(0, i), new HiResDate(0, i)));
						}
					}
				}

			} else {
				// no dates have been set - just say yes we are visible
				res = new Vector<Editable>(0, 1);
				res.add(this);
			}
		} else {
			// no times are set - just return ourselves
			res = new Vector<Editable>(0, 1);
			res.add(this);
		}

		return res;
	}

	public final String getLabel() {
		return _theLabel.getString();
	}

	public final Integer getLabelLocation() {
		return _theLabel.getRelativeLocation();
	}

	public final boolean getLabelVisible() {
		return _showLabel;
	}

	/**
	 * return the origin point for the label
	 */
	@Override
	public final WorldLocation getLocation() {
		return _theLabel.getLocation();
	}

	@Override
	public final String getName() {
		return _theLabel.getString();
	}

	@Override
	public final MWC.GenericData.Watchable[] getNearestTo(final HiResDate DTG) {
		// special case, have we been asked for an invalid time period?
		if (DTG == TimePeriod.INVALID_DATE) {
			// yes, just return ourselves
			return new Watchable[] { this };
		}

		// Let's assume It is inside, then we validate it.
		boolean itIsInside = true;
		// We check the start date.
		itIsInside &= getStartDTG() == null || getStartDTG().lessThanOrEqualTo(DTG);
		itIsInside &= getEndDTG() == null || getEndDTG().greaterThan(DTG);

		if (itIsInside) {
			// We know it is inside.
			return new MWC.GenericData.Watchable[] { this };
		} else {
			return EMPTY_WATCHABLE_LIST;
		}
	}

	public final Editable getParent() {
		return _myParent;
	}

	/**
	 * get the symbol itself
	 *
	 * @return
	 */
	public final PlainSymbol getShape() {
		return _theShape;
	}

	/**
	 * return the symbol to be used for plotting this track in snail mode
	 */
	@Override
	public final MWC.GUI.Shapes.Symbols.PlainSymbol getSnailShape() {
		return _theShape;
	}

	// ///////////////////////////////////
	// watchable list implementations
	// ///////////////////////////////////

	@Override
	public final double getSpeed() {
		return 0;
	}

	@Override
	public final HiResDate getStartDTG() {
		return _theTimePeriod.getStartDTG();
	}

	public final HiResDate getStartDTGProperty() {
		return HiResDate.wrapped(_theTimePeriod.getStartDTG());
	}

	public final Double getSymbolSize() {
		return new Double(_theShape.getScaleVal());
	}

	public final String getSymbolType() {
		return _theShape.getType();
	}

	public final boolean getSymbolVisible() {
		return _plotSymbol;
	}

	/**
	 * get the threshold for which points should be visible
	 *
	 * @return time either side in milliseconds
	 */
	private long getThreshold() {
		long res = MWC.GenericData.WatchableList.TIME_THRESHOLD;
		final String appThreshold = Debrief.GUI.Frames.Application.getThisProperty("STEP_THRESHOLD");

		if (appThreshold != null) {
			// aaah, we actually get a zero length string in SWT, check for that
			if (appThreshold.length() > 0) {
				try {
					// get actual value (in seconds)
					res = Long.parseLong(appThreshold);
					// convert to millis
					res *= 1000;
				} catch (final Exception e) {
					MWC.Utilities.Errors.Trace.trace(e, "Retrieving step threshold from properties");
				}
			}
		}

		return res;
	}

	/**
	 * method to fulfil requirements of Watchable
	 */
	@Override
	public final HiResDate getTime() {
		return getStartDTG();
	}

	// ///////////////////////////////////
	// manage the time period
	// ///////////////////////////////////
	public final TimePeriod getTimePeriod() {
		return _theTimePeriod;
	}

	/**
	 * does this item have an editor?
	 */
	@Override
	public final boolean hasEditor() {
		return true;
	}

	@Override
	public final void paint(final CanvasType dest) {
		if (getVisible()) {
			paintMe(dest, _theLocation, _theShape.getColor());
		}
	}

	// /////////////////////////////////////
	// watchable implementations
	// /////////////////////////////////////

	@Override
	public final void paintMe(final CanvasType dest, final WorldLocation centre, final Color theColor) {

		if (_plotSymbol) {
			// store the color
			final Color oldColor = _theShape.getColor();

			if (!theColor.equals(oldColor)) {
				_theShape.setColor(theColor);
			}

			// update the line width
			final float lineWid = dest.getLineWidth();

			// assign the line widht
			_theShape.setLineWid(dest);

			// first paint the symbol
			_theShape.paint(dest, centre);

			// and restore the line width
			dest.setLineWidth(lineWid);

			// also indicate to the text that we are using an offset
			_theLabel.setFixedOffset(_theShape.getBounds());

			// restore it
			if (!theColor.equals(oldColor)) {
				_theShape.setColor(oldColor);
			}
		} else {
			// indicate to the shape that we don't need an offset
			_theLabel.setFixedOffset(new java.awt.Dimension(0, 0));
		}

		// do we want to paint the label?
		if (_showLabel == true) {
			final Color oldColor = _theLabel.getColor();
			if (!theColor.equals(oldColor)) {
				_theShape.setColor(theColor);
			}

			final WorldLocation oldLoc = _theLabel.getLocation();
			if (!oldLoc.equals(centre)) {
				_theLabel.setLocation(centre);
			}

			// now paint the text
			_theLabel.paint(dest);

			if (!theColor.equals(oldColor)) {
				_theShape.setColor(oldColor);
			}
			if (!oldLoc.equals(centre)) {
				_theLabel.setLocation(oldLoc);
			}
		}

	}

	@Override
	public final double rangeFrom(final WorldLocation other) {
		return _theLocation.rangeFrom(other);
	}

	@Override
	@FireReformatted
	public final void setColor(final java.awt.Color theCol) {
		_theLabel.setColor(theCol);
		_theShape.setColor(theCol);

		super.setColor(theCol);
	}

	/**
	 * we've got this extra time accessor so we can have nicely named properties in
	 * the editor
	 */
	public final void setEndDTG(final HiResDate val) {
		_theTimePeriod.setEndDTG(HiResDate.unwrapped(val));
	}

	/**
	 * we've got this extra time accessor so we can have nicely named properties in
	 * the editor
	 */
	public final void setEndDTGProperty(final HiResDate val) {
		final HiResDate res;
		if (HiResDate.NULL_DATE.equals(val)) {
			res = null;
		} else {
			res = val;
		}
		_theTimePeriod.setEndDTG(res);
	}

	public final void setFont(final Font theFont) {
		_theLabel.setFont(theFont);
	}

	@FireReformatted
	public final void setLabel(final String val) {
		final String oldVal = _theLabel.getString();

		// do the update
		_theLabel.setString(val);

		// ok, inform any listeners
		getSupport().firePropertyChange(PlainWrapper.TEXT_CHANGED, oldVal, val);
	}

	public final void setLabelLocation(final Integer loc) {
		_theLabel.setRelativeLocation(loc);
	}

	public final void setLabelVisible(final boolean val) {
		_showLabel = val;

		// ok, inform any listeners
		getSupport().firePropertyChange(LabelWrapper.LABEL_VIS_CHANGED, null, new Boolean(val));
	}

	public final void setLabelVisible(final Boolean val) {
		setLabelVisible(val.booleanValue());
	}

	/**
	 * set the origin point for the label
	 */
	public final void setLocation(final WorldLocation val) {
		// remember the existing location
		final WorldLocation oldVal = _theLocation;

		// set the new location
		_theLabel.setLocation(val);
		_theLocation = val;

		// fire the update event
		getSupport().firePropertyChange(PlainWrapper.LOCATION_CHANGED, oldVal, val);
	}

	@Override
	public void setName(final String name) {
		setLabel(name);
	}

	/**
	 * if this item has a parent class which should be returned within the editable
	 * data, then specify it here
	 */
	public final void setParent(final Editable parent) {
		_myParent = parent;
	}

	/**
	 * we've got this extra time accessor so we can have nicely named properties in
	 * the editor
	 */
	public final void setStartDTG(final HiResDate val) {
		_theTimePeriod.setStartDTG(val);
	}

	/**
	 * we've got this extra time accessor so we can have nicely named properties in
	 * the editor
	 */
	public final void setStartDTGProperty(final HiResDate val) {
		_theTimePeriod.setStartDTG(HiResDate.unwrapped(val));
	}

	public final void setSymbolSize(final Double val) {
		_theShape.setScaleVal(val.doubleValue());
	}

	public final void setSymbolType(final String val) {
		// is this the type of our symbol?
		if (val.equals(_theShape.getType())) {
			// don't bother we're using it already
		} else {
			// remember the size of the symbol
			final double scale = _theShape.getScaleVal();
			// replace our symbol with this new one
			_theShape = MWC.GUI.Shapes.Symbols.SymbolFactory.createSymbol(val);
			if (_theShape == null) {
				MWC.Utilities.Errors.Trace.trace("Unable to create symbol of type:" + val);
			} else {
				_theShape.setColor(this.getColor());

				// update the size
				_theShape.setScaleVal(scale);
			}
		}
	}

	public final void setSymbolVisible(final boolean val) {
		_plotSymbol = val;

		// ok, inform any listeners
		getSupport().firePropertyChange(LabelWrapper.SYMBOL_VIS_CHANGED, null, new Boolean(val));
	}

	public final void setTimePeriod(final TimePeriod val) {
		_theTimePeriod = val;
	}

	@Override
	public void shift(final WorldVector vector) {
		// ok, shift it
		final WorldLocation oldCentre = getLocation();
		final WorldLocation newCentre = oldCentre.add(vector);
		setLocation(newCentre);
	}

	@Override
	public final String toString() {
		return "Label: " + getName();
	}

}
