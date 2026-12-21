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

package MWC.GUI.Chart.Painters;

// Copyright MWC 1999, Debrief 3 Project

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Point;
import java.beans.IntrospectionException;
import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.beans.PropertyDescriptor;
import java.io.Serializable;
import java.text.DecimalFormat;

import MWC.GUI.CanvasType;
import MWC.GUI.Defaults;
import MWC.GUI.Editable;
import MWC.GUI.PlainWrapper;
import MWC.GUI.Plottable;
import MWC.GUI.Properties.ClassWithProperty;
import MWC.GenericData.WorldArea;
import MWC.GenericData.WorldDistance;
import MWC.GenericData.WorldLocation;
import MWC.GenericData.WorldVector;

public class GridPainter implements Plottable, Serializable, ClassWithProperty {
	// ///////////////////////////////////////////////////////////
	// member variables
	// //////////////////////////////////////////////////////////

	// ///////////////////////////////////////////////////////////
	// info class
	// //////////////////////////////////////////////////////////
	public class GridPainterInfo extends Editable.EditorType implements Serializable {

		/**
		 *
		 */
		private static final long serialVersionUID = 1L;

		public GridPainterInfo(final GridPainter data) {
			super(data, data.getName(), "");
		}

		@Override
		public PropertyDescriptor[] getPropertyDescriptors() {
			try {
				final PropertyDescriptor[] res = { prop("Color", "the Color to draw the grid", FORMAT),
						prop("Visible", "whether this grid is visible", VISIBILITY),
						displayProp("PlotLabels", "Plot labels", "whether to plot grid labels", VISIBILITY),
						prop("Font", "font to use for labels", FORMAT), prop("Name", "name of this grid", FORMAT),
						prop("Delta", "the step size for the grid", VISIBILITY) };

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

	public static String GRID_TYPE_NAME;

	/**
	 * the formatter we use which only shows decimal places when they're present
	 */
	private static final DecimalFormat _distanceFormatter = new DecimalFormat("0.##");

	/**
	 * the font to use
	 */
	private Font _theFont = Defaults.getScaledFont(0.8f);

	/**
	 * the colour for this grid
	 */
	protected Color _myColor;

	/**
	 * the grid separation (in degrees)
	 */
	protected WorldDistance _myDelta;

	/**
	 * whether this grid is visible
	 */
	protected boolean _isOn;

	/**
	 * property change support for this shape, this allows us to store a list of
	 * objects which are intererested in modification to this
	 */
	private final PropertyChangeSupport _pSupport;

	/**
	 * are we plotting lat/long labels?
	 */
	protected boolean _plotLabels = true;

	/**
	 * the minimum space between grid lines
	 */
	private final int MIN_SEPARATION = 4;

	/**
	 * our editor
	 */
	transient protected Editable.EditorType _myEditor;

	private String _myName;

	// ///////////////////////////////////////////////////////////
// constructor
// //////////////////////////////////////////////////////////
	public GridPainter() {
		_myColor = Color.darkGray;

		GRID_TYPE_NAME = "Grid";
		_myName = GRID_TYPE_NAME;

// declare the property support
		_pSupport = new PropertyChangeSupport(this);

		setDelta(new WorldDistance(1, WorldDistance.DEGS));
		// make it visible to start with
		setVisible(true);
	}

	@Override
	public void addPropertyListener(final PropertyChangeListener list) {
		_pSupport.addPropertyChangeListener(list);
	}

	@Override
	public int compareTo(final Plottable arg0) {
		final Plottable other = arg0;
		final String myName = this.getName() + this.hashCode();
		final String hisName = other.getName() + arg0.hashCode();
		return myName.compareTo(hisName);
	}

	protected void firePropertyChange(final String name, final Object oldValue, final Object newValue) {
		if (_pSupport != null)
			_pSupport.firePropertyChange(name, oldValue, newValue);
	}

	@Override
	public MWC.GenericData.WorldArea getBounds() {
		// doesn't return a sensible size
		return null;
	}

	public Color getColor() {
		return _myColor;
	}

	/**
	 * get the delta for the grid
	 *
	 * @return the size in minutes
	 */
	public WorldDistance getDelta() {
		return _myDelta;
	}

	public Font getFont() {
		return _theFont;
	}

	/**
	 * determine where to start counting our grid labels from
	 *
	 * @param bounds
	 * @return
	 */
	protected WorldLocation getGridLabelOrigin(final WorldArea bounds) {
		return bounds.getBottomLeft();
	}

	@Override
	public Editable.EditorType getInfo() {
		if (_myEditor == null)
			_myEditor = new GridPainterInfo(this);

		return _myEditor;
	}

	@Override
	public String getName() {
		return _myName;
	}

	/**
	 * find the top, bottom, left and right limits to plot. We've refactored it to a
	 * child class so that it can be overwritten
	 *
	 * @param g          the plotting converter
	 * @param screenArea the visible screen area
	 * @param deltaDegs  the grid separation requested
	 * @return an area providing the coverage requested
	 */
	protected WorldArea getOuterBounds(final CanvasType g, final Dimension screenArea, final double deltaDegs) {
		// create data coordinates from the current corners of the screen
		final WorldLocation topLeft = g.toWorld(new Point(0, 0));

		// create new corners just outside the current plot area, and clip
		// them to the nearest 'delta' value
		final double maxLat1 = Math.ceil(topLeft.getLat() / deltaDegs) * deltaDegs;
		final double minLong1 = (int) Math.floor(topLeft.getLong() / deltaDegs) * deltaDegs;

		// now for the bottom right
		final WorldLocation bottomRight = g.toWorld(new Point(screenArea.width, screenArea.height));

		// create new corners just outside the current plot area, and clip
		// them to the nearest 'delta' value
		final double maxLong1 = Math.ceil(bottomRight.getLong() / deltaDegs) * deltaDegs;
		final double minLat1 = Math.floor(bottomRight.getLat() / deltaDegs) * deltaDegs;

		final WorldArea bounds = new WorldArea(new WorldLocation(maxLat1, minLong1, 0),
				new WorldLocation(minLat1, maxLong1, 0));
		return bounds;
	}

	/**
	 * whether to plot the labels or not
	 */
	public boolean getPlotLabels() {
		return _plotLabels;
	}

	@Override
	public boolean getVisible() {
		return _isOn;
	}

	@Override
	public boolean hasEditor() {
		return true;
	}

	/**
	 * unfortunately we need to do some plotting tricks when we're doing a
	 * locally-origined grid. This method is over-ridden by the LocalGrid to allow
	 * this
	 *
	 * @return
	 */
	protected boolean isLocalPlotting() {
		return false;
	}

	/**
	 * whether the plotting algorithm should offset the origin to the nearest whole
	 * number of selected units
	 *
	 * @return yes/no
	 */
	protected boolean offsetOrigin() {
		return true;
	}

	@Override
	public void paint(final CanvasType g) {

		// check we are visible
		if (!_isOn)
			return;

		// we can't do a grid when it's being plotted relative orientation
		// - since it could easily trigger epilepsy...
		if (g.getProjection().getPrimaryOriented())
			return;

		final float oldLineWidth = g.getLineWidth();

		g.setLineWidth(1.0f);

		Dimension screenArea;

		// get the current screen area
		screenArea = g.getProjection().getScreenArea();

		// check that the projection is initialised
		if (screenArea == null)
			return;

		// set the current colour
		g.setColor(_myColor);

		// get the delta in degrees
		final double deltaDegs = _myDelta.getValueIn(WorldDistance.DEGS);

		// ok, find the outer limits of the lines to plot
		final WorldArea outerBounds = getOuterBounds(g, screenArea, deltaDegs);

		double maxLat = outerBounds.getTopLeft().getLat();
		double minLong = outerBounds.getTopLeft().getLong();
		double minLat = outerBounds.getBottomRight().getLat();
		double maxLong = outerBounds.getBottomRight().getLong();

		final WorldArea screenBounds = new WorldArea(g.toWorld(new Point(0, 0)), g.toWorld(new Point(0, 0)));
		screenBounds.extend(g.toWorld(new Point(screenArea.width, screenArea.height)));
		final double maxScreenLat = screenBounds.getTopLeft().getLat();
		final double minScreenLat = screenBounds.getBottomLeft().getLat();

		// keep track of the point separation: if they are closer than 3 pixels,
		// drop out
		Point lastPoint = null;

		// doDecide if we want to see the decimal portion of the plotted labels
		boolean plotDecimals;

		// is our delta less than 1 second in width?
		if (deltaDegs < 1d / 60d / 60d) {
			plotDecimals = true;
		} else
			plotDecimals = false;

		// just trim the latitude, to ensure we plot realistic lats
		minLat = Math.max(minLat, -90);
		maxLat = Math.min(maxLat, 90);

		int counter = 0;

		final WorldLocation gridOrigin = getGridLabelOrigin(outerBounds);
		int latGridCounterOffset = (int) ((gridOrigin.getLat() - minLat) / _myDelta.getValueIn(WorldDistance.DEGS));
		int longGridCounterOffset = (int) ((gridOrigin.getLong() - minLong) / _myDelta.getValueIn(WorldDistance.DEGS));

		// if we're using a local plot we need to decrement both of these offsets by
		// one
		if (this.isLocalPlotting()) {
			latGridCounterOffset--;
			longGridCounterOffset--;
		}

		// //////////////////////////////////////////////////////////
		// first draw the lines going across
		// ///////////////////////////////////////////////////////////

		for (double thisLat = minLat; thisLat <= maxLat; thisLat += deltaDegs) {
			final Point p3 = g.toScreen(new WorldLocation(thisLat, maxLong, 0));

			if (p3 == null) {
				// code red, zoomed out too far!!!!
				// gracefully quit
				return;
			}

			// the delta in screen coordinates
			int dy = 0;

			if (lastPoint == null)
				lastPoint = new Point(p3);
			else {
				// find how far apart they are
				dy = lastPoint.y - p3.y;

				// check if we're too close
				if (dy < MIN_SEPARATION)
					return;

				lastPoint = new Point(p3);
			}

			g.drawLine(0, p3.y, screenArea.width, p3.y);

			// ///////////////////////////////////////////////////////////
			// and the labels
			// ///////////////////////////////////////////////////////////

			if (_plotLabels) {
				// so, we are going to plot a label in the middle of this grid line

				// check if the lines are too close for labels (we'll use 15 pixels)
				if (dy >= 15) {
					String val;
					if (_myDelta.isAngular()) {
						// get the formatted label
						val = MWC.Utilities.TextFormatting.BriefFormatLocation.toStringLat(thisLat, plotDecimals);
					} else {
						// ok, use a counter for the units
						final double thisVal = (counter++ - latGridCounterOffset)
								* _myDelta.getValueIn(_myDelta.getUnits());
						val = _distanceFormatter.format(thisVal) + " " + _myDelta.getUnitsLabel();
					}
					// and output it
					g.drawText(_theFont, val, 0, p3.y - 2);
				}
			}
		}

		// just trim the latitude, to ensure we plot realistic lats
		minLong = Math.max(minLong, -180);
		maxLong = Math.min(maxLong, 180);

		counter = 0;

		WorldVector symetricUnitOffset = null;
		if (!_myDelta.isAngular()) {
			symetricUnitOffset = new WorldVector(MWC.Algorithms.Conversions.Degs2Rads(90), deltaDegs, 0);
		}

		// ///////////////////////////////////////////////////////////
		// now draw the lines going down
		// ///////////////////////////////////////////////////////////

		double thisLong = minLong;
		while (thisLong < maxLong) {
			// find out if this is one of our "special cases" where lines of long
			// are in yds (absolute) not degrees (adjusted)
			if (_myDelta.isAngular()) {
				thisLong += deltaDegs;
			} else {

				final WorldLocation thisLoc = new WorldLocation(minLat, thisLong, 0);
				// move it across a bit
				thisLoc.addToMe(symetricUnitOffset);

				// and take a copy of it.
				thisLong = thisLoc.getLong();

			}

			// note: we only use the screen-lat limits, not the outer bounds ones
			// this improves how we locate the axis labels
			final Point p3 = g.toScreen(new WorldLocation(minScreenLat, thisLong, 0));

			final int p3x = p3.x;
			final int p3y = p3.y;
			final Point p4 = g.toScreen(new WorldLocation(maxScreenLat, thisLong, 0));

			// just check that both ends of the line are visible
			if ((p3x >= 0) || (p4.x >= 0)) {
				g.drawLine(p3x, p3y, p4.x, p4.y);

				// ///////////////////////////////////////////////////////////
				// and the labels
				// ///////////////////////////////////////////////////////////

				if (_plotLabels) {

					String thisLabel;
					if (_myDelta.isAngular()) {
						// get the formatted label
						thisLabel = MWC.Utilities.TextFormatting.BriefFormatLocation.toStringLong(thisLong,
								plotDecimals);
					} else {
						// ok, use a counter for the units
						final double thisVal = (counter++ - longGridCounterOffset)
								* _myDelta.getValueIn(_myDelta.getUnits());
						thisLabel = _distanceFormatter.format(thisVal) + " " + _myDelta.getUnitsLabel();
					}

					// and output it
					g.drawText(thisLabel, p4.x + 2, 12);
				}
			}
		}

		// and restore the line width
		g.setLineWidth(oldLineWidth);

	}

	@Override
	public double rangeFrom(final MWC.GenericData.WorldLocation other) {
		// doesn't return a sensible distance;
		return INVALID_RANGE;
	}

	@Override
	public void removePropertyListener(final PropertyChangeListener list) {
		_pSupport.removePropertyChangeListener(list);
	}

	public void setColor(final Color val) {
		_myColor = val;

		// and inform the parent (so it can move the label)
		firePropertyChange(PlainWrapper.LOCATION_CHANGED, null, val);
	}

	/**
	 * set the delta for this grid
	 *
	 * @param val the size in minutes
	 */
	public void setDelta(final WorldDistance val) {
		if (val != null)
			_myDelta = val;

		// and inform the parent (so it can move the label)
		firePropertyChange(PlainWrapper.LOCATION_CHANGED, null, val);
	}

	public void setFont(final Font theFont) {
		_theFont = theFont;

		// and inform the parent (so it can move the label)
		firePropertyChange(PlainWrapper.LOCATION_CHANGED, null, theFont);
	}

	public void setName(final String name) {
		_myName = name;
	}

	/**
	 * whether to plot the labels or not
	 */
	public void setPlotLabels(final boolean val) {
		_plotLabels = val;

		// and inform the parent (so it can move the label)
		firePropertyChange(PlainWrapper.LOCATION_CHANGED, null, val);
	}

	@Override
	public void setVisible(final boolean val) {
		_isOn = val;

		// and inform the parent (so it can move the label)
		firePropertyChange(PlainWrapper.LOCATION_CHANGED, null, val);
	}

	/**
	 * return this item as a string
	 */
	@Override
	public String toString() {
		return getName();
	}
	
	@Override
	public int hashCode() {
		return System.identityHashCode(this);
	}
	
	@Override
	public boolean equals(Object obj) {
		if(obj==this) {
			return true;
		}
		if(obj instanceof Plottable) {
			Plottable p = (Plottable)obj;
			if(compareTo(p)==0) {
				return true;
			}
		}
		return false;
	}

}
