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

package MWC.GUI.Shapes;

import java.awt.Color;
import java.awt.Point;
import java.beans.IntrospectionException;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.beans.PropertyDescriptor;

//import org.mwc.cmap.core.CorePlugin;

import MWC.Algorithms.Conversions;
import MWC.GUI.CanvasType;
import MWC.GUI.Editable;
import MWC.GUI.Layer;
import MWC.GUI.PlainWrapper;
import MWC.GenericData.WorldArea;
import MWC.GenericData.WorldLocation;
import MWC.GenericData.WorldVector;
import MWC.Utilities.Errors.Trace;

public class LineShape extends PlainShape implements Editable, HasDraggableComponents {

	// ////////////////////////////////////////////////////
	// bean info for this class
	// ///////////////////////////////////////////////////
	public class LineInfo extends Editable.EditorType {

		public LineInfo(final LineShape data, final String theName) {
			super(data, theName, "");
		}

		@Override
		public PropertyDescriptor[] getPropertyDescriptors() {
			try {
				final PropertyDescriptor[] res = {
						displayProp("Line_Start", "Line start", "the start of the line", SPATIAL),
						displayProp("LineEnd", "Line end", "the end of the line", SPATIAL),
						displayProp("ArrowAtEnd", "Arrow at end", "whether to show an arrow at one end of the line",
								FORMAT),
						displayProp("ShowAutoCalc", "Show auto calc",
								"whether to show range/bearing in the middle of the line", FORMAT), };

				return res;

			} catch (final IntrospectionException e) {
				return super.getPropertyDescriptors();
			}
		}
	}

	// ////////////////////////////////////////////////
	// member variables
	// ////////////////////////////////////////////////
	// keep track of versions
	static final long serialVersionUID = 1;
	protected WorldLocation _start;

	protected WorldLocation _end;

	private WorldLocation _centre;

	private boolean _arrowAtEnd = false;

	// ////////////////////////////////////////////////
	// constructor
	// ////////////////////////////////////////////////

	private boolean _showAutoCalc = false;

	/**
	 * our editor
	 */
	transient private Editable.EditorType _myEditor;

	public LineShape(final WorldLocation start, final WorldLocation end) {
		this(start, end, "Line");
	}

	// ////////////////////////////////////////////////
	// member functions
	// ////////////////////////////////////////////////

	public LineShape(final WorldLocation start, final WorldLocation end, final String name) {
		super(0, name);
		// store the data
		_start = start;
		_end = end;

		calcCentre();
	}

	private void calcCentre() {
		_centre = new WorldArea(_start, _end).getCentre();
	}

	@Override
	public void findNearestHotSpotIn(final Point cursorPos, final WorldLocation cursorLoc,
			final ComponentConstruct currentNearest, final Layer parentLayer) {

		// right - the first two points are easy, we just pass the location directly
		// to the caller
		checkThisOne(_start, cursorLoc, currentNearest, this, parentLayer);
		checkThisOne(_end, cursorLoc, currentNearest, this, parentLayer);
	}

	/**
	 * get the 'anchor point' for any labels attached to this shape
	 */
	public MWC.GenericData.WorldLocation getAnchor() {
		return _centre;
	}

	// ////////////////////////////////////////////////////
	// label/anchor support
	// ///////////////////////////////////////////////////
	@Override
	public WorldLocation getAnchor(final int location) {
		WorldLocation loc = null;

		WorldLocation north = null;
		WorldLocation south = null;
		WorldLocation east = null;
		WorldLocation west = null;

		if (_start.getLat() > _end.getLat()) {
			north = _start;
			south = _end;
		} else {
			north = _end;
			south = _start;
		}

		if (_start.getLong() > _end.getLong()) {
			east = _start;
			west = _end;
		} else {
			east = _end;
			west = _start;
		}

		switch (location) {
		case MWC.GUI.Properties.LocationPropertyEditor.TOP: {
			loc = north;
			break;
		}
		case MWC.GUI.Properties.LocationPropertyEditor.BOTTOM: {
			loc = south;
			break;
		}
		case MWC.GUI.Properties.LocationPropertyEditor.LEFT: {
			loc = west;
			break;
		}
		case MWC.GUI.Properties.LocationPropertyEditor.RIGHT: {
			loc = east;
			break;
		}
		case MWC.GUI.Properties.LocationPropertyEditor.CENTRE: {
			loc = _centre;
		}
		}

		return loc;
	}

	public boolean getArrowAtEnd() {
		return _arrowAtEnd;
	}

	@Override
	public MWC.GenericData.WorldArea getBounds() {
		return new WorldArea(_start, _end);
	}

	@Override
	public Editable.EditorType getInfo() {
		if (_myEditor == null) {
			_myEditor = new LineInfo(this, getName());

			// also, propagate any events up from our info object
			_myEditor.addPropertyChangeListener(new PropertyChangeListener() {

				@Override
				public void propertyChange(final PropertyChangeEvent evt) {
					firePropertyChange(evt.getPropertyName(), evt.getOldValue(), evt.getNewValue());
				}
			});
		}
		return _myEditor;
	}

	/**
	 * get the start of the line
	 *
	 * @return WorldLocation representing the start
	 */
	public WorldLocation getLine_Start() {
		return _start;
	}

	public Color getLineColor() {
		return super.getColor();
	}

	/**
	 * get the end of the line
	 *
	 * @return WorldLocation representing the end
	 */
	public WorldLocation getLineEnd() {
		return _end;
	}

	@Override
	public boolean hasEditor() {
		return true;
	}

	public boolean isShowAutoCalc() {
		return _showAutoCalc;
	}

	@Override
	public void paint(final CanvasType dest) {
		// are we visible?
		if (!getVisible())
			return;

		if (this.getColor() != null)
			dest.setColor(this.getColor());

		if (getFont() != null)
			dest.setFont(getFont());

		// get the origin
		final Point startP = dest.toScreen(_start);

		// drop out if we can't get screen coords
		if (startP == null)
			return;

		final Point start = new Point(startP);
		final Point endP = dest.toScreen(_end);
		if (endP == null)
			return;

		// get the width and height
		final Point end = new Point(endP);

		// and now draw it
		dest.drawLine(start.x, start.y, end.x, end.y);

		if (getArrowAtEnd()) {

			// sort out the direction
			final double direction = _end.bearingFrom(_start) + Math.PI / 2;

			// and the size
			final double theScale = 1;

			final double len = 15d * theScale;
			final double angle = MWC.Algorithms.Conversions.Degs2Rads(20);

			// find the tip of the arrow
			final Point p1 = dest.toScreen(_end);

			// now the back corners
			final Point p2 = new Point(p1);
			p2.translate((int) (len * Math.cos(direction - angle)), (int) (len * Math.sin(direction - angle)));
			final Point p3 = new Point(p1);
			p3.translate((int) (len * Math.cos(direction + angle)), (int) (len * Math.sin(direction + angle)));

			dest.fillPolygon(new int[] { p1.x, p2.x, p3.x }, new int[] { p1.y, p2.y, p3.y }, 3);

		}

		// Draw range/bearing at the center of the line
		if (isShowAutoCalc()) {
			calcCentre();
			final Point center = new Point(dest.toScreen(_centre));

			String myUnits = Trace.getParent().getProperty(MWC.GUI.Properties.UnitsPropertyEditor.UNITS_PROPERTY);
			if (myUnits == null)
				myUnits = MWC.GUI.Properties.UnitsPropertyEditor.YDS_UNITS;

			final WorldVector wv = _end.subtract(_start);
			final double range = Conversions.convertRange(wv.getRange(), myUnits);
			final double bearing = wv.getBearing();
			final String msg = String.format("%.1f", range) + " " + myUnits + " "
					+ String.format("%d", (int) Math.toDegrees(bearing)) + "\u00B0";

			float rotate = (float) Math.toDegrees(bearing);
			if (start.x < end.x) {
				rotate -= 90;
			} else {
				rotate += 90;
			}
			dest.drawText(msg, center.x, center.y, rotate);
		}
	}

	/**
	 * get the range from the indicated world location - making this abstract allows
	 * for individual shapes to have 'hit-spots' in various locations.
	 */
	@Override
	public double rangeFrom(final WorldLocation point) {
		final double r1 = point.rangeFrom(_start);
		final double r2 = point.rangeFrom(_end);
		return Math.min(r1, r2);
	}

	public void setArrowAtEnd(final boolean lineAtEnd) {
		_arrowAtEnd = lineAtEnd;
	}

	/**
	 * set the start of the line
	 *
	 * @param loc WorldLocation representing the start of the line
	 */
	public void setLine_Start(final WorldLocation loc) {
		_start = loc;
		calcCentre();
		firePropertyChange(PlainWrapper.LOCATION_CHANGED, null, null);
	}

	public void setLineColor(final Color val) {
		super.setColor(val);
	}

	/**
	 * set the end of the line
	 *
	 * @param loc WorldLocation representing the end of the line
	 */
	public void setLineEnd(final WorldLocation loc) {
		_end = loc;
		calcCentre();
		firePropertyChange(PlainWrapper.LOCATION_CHANGED, null, null);
	}

	public void setShowAutoCalc(final boolean showAutoCalc) {
		_showAutoCalc = showAutoCalc;
	}

	@Override
	public void shift(final WorldLocation feature, final WorldVector vector) {
		// ok, just shift it...
		feature.addToMe(vector);
	}

	@Override
	public void shift(final WorldVector vector) {
		setLine_Start(getLine_Start().add(vector));
		setLineEnd(getLineEnd().add(vector));
	}

}
