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
import java.awt.Font;
import java.awt.Point;
import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.io.Serializable;

import MWC.GUI.CanvasType;
import MWC.GUI.Defaults;
import MWC.GUI.Layer;
import MWC.GUI.Layers;
import MWC.GUI.PlainWrapper;
import MWC.GUI.Properties.ClassWithProperty;
import MWC.GUI.Shapes.HasDraggableComponents.ComponentConstruct;
import MWC.GenericData.WorldArea;
import MWC.GenericData.WorldDistance;
import MWC.GenericData.WorldLocation;

/**
 * parent for Shapes. Shapes are screen entities which are scaled using
 * geographic coordinates, not like @see PlainSymbol which is scaled using a
 * screen scale factor
 */
abstract public class PlainShape implements Serializable, DraggableItem, ClassWithProperty {

	private static final int STANDARD_LINE_WIDTH = 2;

	// ////////////////////////////////////////////////
	// member variables
	// ////////////////////////////////////////////////

	// keep track of versions
	static final long serialVersionUID = 1;

	/**
	 * how transparent do we make the filled shapes?
	 *
	 */
	protected static final int TRANSPARENCY_SHADE = 160;

	/**
	 * our default colour for new features
	 */
	public static final java.awt.Color DEFAULT_COLOR = new java.awt.Color(150, 150, 150);

	/**
	 * utility method to assist in checking draggable components
	 *
	 * @param thisLocation
	 * @param cursorLoc
	 * @param currentNearest
	 * @param shape
	 * @param parentLayer
	 */
	protected static void checkThisOne(final WorldLocation thisLocation, final WorldLocation cursorLoc,
			final ComponentConstruct currentNearest, final HasDraggableComponents shape, final Layer parentLayer) {
		// now for the BL
		final WorldDistance blRange = new WorldDistance(thisLocation.rangeFrom(cursorLoc), WorldDistance.DEGS);

		// try range
		currentNearest.checkMe(shape, blRange, null, parentLayer, thisLocation);
	}

	/**
	 * the style the lines of this shape are drawn in
	 */
	private int _lineStyle;

	/**
	 * the colour this shape is drawn in
	 */
	private Color _foreColor;

	/**
	 * the width of the lines this shape is drawn in
	 */
	private int _lineWidth;

	/**
	 * the name of this shape
	 */
	protected String _myName;

	/**
	 * property change support for this shape, this allows us to store a list of
	 * objects which are intererested in modification to this
	 */
	private final transient PropertyChangeSupport _pSupport;

	private boolean _isVisible;

	/**
	 * the type of this shape
	 *
	 */
	protected String _myType;
	/**
	 * whether this shape is filled
	 *
	 */
	private boolean _isFilled = false;

	/**
	 * whether this filled shape is semi-transparent
	 *
	 */
	private boolean _semiTransparent = false;

	// ////////////////////////////////////////////////
	// constructor
	// ////////////////////////////////////////////////

	/**
	 * the font used for this shape
	 *
	 */
	private Font _myFont;

	// ////////////////////////////////////////////////
	// member functions
	// ////////////////////////////////////////////////

	/**
	 * constructor..
	 *
	 * @param theLineStyle
	 * @param theLineWidth
	 * @param myType
	 */
	protected PlainShape(final int theLineStyle, final String myType) {
		_lineStyle = theLineStyle;
		_foreColor = DEFAULT_COLOR; // set the colour to the default one for our
									// colour editor
		_lineWidth = STANDARD_LINE_WIDTH;

		final StringBuffer sb = new StringBuffer();
		sb.append("Shape");
		sb.append(System.currentTimeMillis());

		_myName = myType;

		// sort the default font
		setFont(Defaults.getFont());

		// declare the property support
		_pSupport = new PropertyChangeSupport(this);

		_myType = myType;

		_isVisible = true;
	}

	// ////////////////////////////////////////////////////
	// property change support
	// ///////////////////////////////////////////////////
	@Override
	public void addPropertyListener(final PropertyChangeListener list) {
		_pSupport.addPropertyChangeListener(list);
	}

	/**
	 * get the centre of this shape (given the provided bounds)
	 *
	 * @param bounds rectangular bounding area
	 * @return centre of area
	 */
	protected WorldLocation centreFor(final WorldArea bounds) {
		return bounds.getCentre();
	}

	/**
	 * ok - see if we are any close to the target
	 *
	 * @param cursorPos
	 * @param cursorLoc
	 * @param currentNearest
	 * @param parentLayer
	 */
	@Override
	public final void findNearestHotSpotIn(final Point cursorPos, final WorldLocation cursorLoc,
			final LocationConstruct currentNearest, final Layer parentLayer, final Layers theLayers) {

		// initialise thisDist, since we're going to be over-writing it
		final WorldDistance thisDist = new WorldDistance(rangeFrom(cursorLoc), WorldDistance.DEGS);

		// is this our first item?
		currentNearest.checkMe(this, thisDist, null, parentLayer);
	}

	protected void firePropertyChange(final String name, final Object oldValue, final Object newValue) {
		if (_pSupport != null)
			_pSupport.firePropertyChange(name, oldValue, newValue);
	}

	// ////////////////////////////////////////////////////
	// label/anchor support
	// ///////////////////////////////////////////////////
	public WorldLocation getAnchor(final int location) {
		WorldLocation loc = null;

		final WorldArea wa = getBounds();

		// did we find our bounds?
		if (wa != null) {
			final WorldLocation centre = centreFor(wa);
			switch (location) {
			case MWC.GUI.Properties.LocationPropertyEditor.TOP: {
				final WorldLocation res = new WorldLocation(wa.getTopLeft().getLat(), centre.getLong(), 0);
				loc = res;
				break;
			}
			case MWC.GUI.Properties.LocationPropertyEditor.BOTTOM: {
				final WorldLocation res = new WorldLocation(wa.getBottomRight().getLat(), centre.getLong(), 0);
				loc = res;
				break;
			}
			case MWC.GUI.Properties.LocationPropertyEditor.LEFT: {
				final WorldLocation res = new WorldLocation(centre.getLat(), wa.getTopLeft().getLong(), 0);
				loc = res;
				break;
			}
			case MWC.GUI.Properties.LocationPropertyEditor.RIGHT: {
				final WorldLocation res = new WorldLocation(centre.getLat(), wa.getBottomRight().getLong(), 0);
				loc = res;
				break;
			}
			case MWC.GUI.Properties.LocationPropertyEditor.CENTRE: {
				loc = centre;
			}
			}
		}

		return loc;
	}

	/**
	 * get the are covered by the shape
	 *
	 * @return WorldArea representing geographic coverage
	 */
	public abstract MWC.GenericData.WorldArea getBounds();

	public Color getColor() {
		return _foreColor;
	}

	/**
	 * is this shape filled? (where applicable)
	 *
	 * @return
	 */
	public boolean getFilled() {
		return _isFilled;
	}

	public Font getFont() {
		return _myFont;
	}

	public int getLineStyle() {
		return _lineStyle;
	}

	public int getLineWidth() {
		return _lineWidth;
	}

	/**
	 * getter function for name
	 *
	 * @return String representing name of this shape
	 */
	@Override
	public String getName() {
		return _myName;
	}

	public boolean getSemiTransparent() {
		return _semiTransparent;
	}

	/**
	 * accessor to get the type of this shape
	 *
	 */
	public String getType() {
		return _myType;
	}

	public boolean getVisible() {
		return _isVisible;
	}

	public void move() {
	}

	/**
	 * paint the shape onto the destination. note that the shape knows <i> where
	 * </i> to plot itself to
	 *
	 * @param dest - the place to paint to
	 */
	@Override
	public abstract void paint(CanvasType dest);

	/**
	 * get the range from the indicated world location - making this abstract allows
	 * for individual shapes to have 'hit-spots' in various locations.
	 */
	public abstract double rangeFrom(MWC.GenericData.WorldLocation point);

	@Override
	public void removePropertyListener(final PropertyChangeListener list) {
		_pSupport.removePropertyChangeListener(list);
	}

	public void setColor(final Color color) {
		_foreColor = color;

		// and inform the parent (so it can move the label)
		firePropertyChange(PlainWrapper.COLOR_CHANGED, null, color);
	}

	/**
	 * is this shape filled? (where applicable)
	 *
	 * @param isFilled yes/no
	 */
	public void setFilled(final boolean isFilled) {
		this._isFilled = isFilled;
	}

	public void setFont(final Font theFont) {
		_myFont = theFont;
	}

	public void setLineStyle(final int lineStyle) {
		_lineStyle = lineStyle;
	}

	public void setLineWidth(final int lineWidth) {
		_lineWidth = lineWidth;
	}

	public void setSemiTransparent(final boolean semiTransparent) {
		_semiTransparent = semiTransparent;
	}

	public void setVisible(final boolean val) {
		_isVisible = val;
	}

	/**
	 * return this item as a string
	 */
	@Override
	public String toString() {
		return getName();
	}
}
