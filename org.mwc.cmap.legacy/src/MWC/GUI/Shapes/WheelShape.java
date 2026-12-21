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
import java.beans.PropertyDescriptor;

import MWC.GUI.CanvasType;
import MWC.GUI.Editable;
import MWC.GUI.PlainWrapper;
import MWC.GUI.Properties.SteppingBoundedInteger;
import MWC.GenericData.WorldArea;
import MWC.GenericData.WorldDistance;
import MWC.GenericData.WorldLocation;
import MWC.GenericData.WorldVector;

/**
 * Class representing a cart-wheel type shape - drawn with inner and outer
 * radiuses, with spokes at 60 degree intervals
 */
public class WheelShape extends PlainShape implements Editable {

	// ////////////////////////////////////////////////
	// member variables
	// ////////////////////////////////////////////////

	// ////////////////////////////////////////////////////
	// bean info for this class
	// ///////////////////////////////////////////////////
	public class WheelInfo extends Editable.EditorType {

		public WheelInfo(final WheelShape data, final String theName) {
			super(data, theName, "");
		}

		@Override
		public PropertyDescriptor[] getPropertyDescriptors() {
			try {
				final PropertyDescriptor[] res = {
						displayProp("RadiusInner", "Inner radius", "the Inner radius of the wheel (yds)"),
						displayProp("SpokeSize", "Spoke size", "the arc covered by each spoke (degs)"),
						displayProp("EmptyInner", "Empty inner", "whether to keep the inner circle clear of spokes"),
						displayProp("RadiusOuter", "Outer radius", "the Outer radius of the wheel (yds)"),
						prop("Orientation", "the orientation of the wheel"),
						prop("Centre", "the centre of the Wheel") };

				return res;

			} catch (final IntrospectionException e) {
				return super.getPropertyDescriptors();
			}
		}
	}

	// keep track of versions
	static final long serialVersionUID = 1;

	/**
	 * the area covered by this Wheel
	 */
	private WorldArea _theArea;

	/**
	 * the centre of this Wheel
	 */
	private WorldLocation _theCentre;

	/**
	 * whether to keep the inner circle clear of spokes
	 *
	 */
	private boolean _emptyInner = false;

	/**
	 * the outer radius of the wheel (in degs)
	 */
	private WorldDistance _theOuterRadius;

	/**
	 * the inner radius of the wheel (in degs)
	 */
	private WorldDistance _theInnerRadius;

	/**
	 * the size of each spoke (in degs)
	 */
	private int _theSpokeSize = 60;
	/**
	 * The (clockwise) orientation of the wheel : that is, the rotation of the
	 * spokes of the wheel.
	 */
	private int _orientation = 0;

	/**
	 * our editor
	 */
	transient private Editable.EditorType _myEditor;

	// ////////////////////////////////////////////////
	// constructor
	// ////////////////////////////////////////////////

	/**
	 * Normal constructor for object
	 *
	 * @param theCentre      the centre of the wheel
	 * @param theInnerRadius the inner radius of the wheel, in yds
	 * @param theOuterRadius the outer radius of the wheel, in yds
	 * @param theColor       the colour to plot the wheel
	 */
	public WheelShape(final WorldLocation theCentre, final double theInnerRadius, final double theOuterRadius) {
		this(theCentre, new WorldDistance(theInnerRadius, WorldDistance.YARDS),
				new WorldDistance(theOuterRadius, WorldDistance.YARDS));
	}

	/**
	 * Normal constructor for object
	 *
	 * @param theCentre      the centre of the wheel
	 * @param theInnerRadius the inner radius of the wheel, in yds
	 * @param theOuterRadius the outer radius of the wheel, in yds
	 * @param theColor       the colour to plot the wheel
	 */
	public WheelShape(final WorldLocation theCentre, final WorldDistance theInnerRadius,
			final WorldDistance theOuterRadius) {
		super(0, "Wheel");

		// store the values
		_theCentre = theCentre;
		_theInnerRadius = theInnerRadius;
		_theOuterRadius = theOuterRadius;

		// store the corners of the area,
		calcPoints();
	}

	/**
	 * default constructor
	 */
	// public WheelShape(){
	// // scrap, in case we are serializing
	// _theArea = null;
	// }

	// ////////////////////////////////////////////////
	// member functions
	// ////////////////////////////////////////////////

	/**
	 * calculate some convenience values based on the radius and centre of the Wheel
	 */
	protected void calcPoints() {
		// create our area
		_theArea = new WorldArea(_theCentre, _theCentre);

		// create & extend to top left
		WorldLocation other = _theCentre.add(new WorldVector(0, _theOuterRadius.getValueIn(WorldDistance.DEGS), 0));
		other.addToMe(new WorldVector(MWC.Algorithms.Conversions.Degs2Rads(270),
				_theOuterRadius.getValueIn(WorldDistance.DEGS), 0));
		_theArea.extend(other);

		// create & extend to bottom right
		other = _theCentre.add(new WorldVector(MWC.Algorithms.Conversions.Degs2Rads(180),
				_theOuterRadius.getValueIn(WorldDistance.DEGS), 0));
		other.addToMe(new WorldVector(MWC.Algorithms.Conversions.Degs2Rads(90),
				_theOuterRadius.getValueIn(WorldDistance.DEGS), 0));
		_theArea.extend(other);
	}

	/**
	 * get the 'anchor point' for any labels attached to this shape
	 */
	public MWC.GenericData.WorldLocation getAnchor() {
		return _theCentre;
	}

	@Override
	public MWC.GenericData.WorldArea getBounds() {
		return _theArea;
	}

	/**
	 * return the centre of the Wheel
	 *
	 * @return the centre of the Wheel
	 */
	public WorldLocation getCentre() {
		return _theCentre;
	}

	@Override
	public Editable.EditorType getInfo() {
		if (_myEditor == null)
			_myEditor = new WheelInfo(this, this.getName());

		return _myEditor;
	}

	public Integer getOrientation() {
		return _orientation;
	}

	/**
	 * get the inner radius of the Wheel
	 *
	 * @return radius in yards
	 */
	public WorldDistance getRadiusInner() {
		return _theInnerRadius;
	}

	/**
	 * get the outer radius of the Wheel
	 *
	 * @return radius in yards
	 */
	public WorldDistance getRadiusOuter() {
		return _theOuterRadius;
	}

	/**
	 * @return Returns the _theSpokeSize.
	 */
	public SteppingBoundedInteger getSpokeSize() {
		return new SteppingBoundedInteger(_theSpokeSize, 5, 180, 5);
	}

	public Color getWheelColor() {
		return super.getColor();
	}

	@Override
	public boolean hasEditor() {
		return true;
	}

	public boolean isEmptyInner() {
		return _emptyInner;
	}

	/**
	 * paint the object
	 *
	 * @param dest the destination
	 */
	@Override
	public void paint(final CanvasType dest) {
		// are we visible?
		if (!getVisible())
			return;
		// set the colour, if we know it
		if (this.getColor() != null)
			dest.setColor(this.getColor());

		final double spoke_separation = _theSpokeSize;
		final int arcs = 180;

		dest.setColor(getColor());

		final MWC.Algorithms.PlainProjection _proj = dest.getProjection();

		// sort out the centre in screen coords
		final Point centre = new Point(_proj.toScreen(_theCentre));

		// sort out the range in screen coords
		final WorldLocation outerEdge = _theCentre.add(new WorldVector(MWC.Algorithms.Conversions.Degs2Rads(0),
				_theOuterRadius.getValueIn(WorldDistance.DEGS), 0));
		final WorldLocation innerEdge = _theCentre.add(new WorldVector(MWC.Algorithms.Conversions.Degs2Rads(0),
				_theInnerRadius.getValueIn(WorldDistance.DEGS), 0));
		final Point screenOuterEdge = new Point(_proj.toScreen(outerEdge));
		final Point screenInnerEdge = new Point(_proj.toScreen(innerEdge));
		int dx = screenOuterEdge.x - centre.x;
		int dy = screenOuterEdge.y - centre.y;
		final int outerRadius = (int) Math.sqrt(dx * dx + dy * dy);

		dx = screenInnerEdge.x - centre.x;
		dy = screenInnerEdge.y - centre.y;
		final int innerRadius = (int) Math.sqrt(dx * dx + dy * dy);

		// check that the axis is in the correct direction (we may be in relative
		// projection)
		int axis = (int) MWC.Algorithms.Conversions.Rads2Degs(Math.atan2(dx, -dy));
		// Add the orientation to offest the spokes correctly
		axis += _orientation;

		// now draw the spokes, working out either side from the axis
		double thisSpoke = 0; // on the axis
		double spokeRads1 = 0;
		double spokeRads2 = 0;
		final Point edge1 = new Point();
		final Point edge2 = new Point();
		final Point inner1 = new Point();
		final Point inner2 = new Point();

		inner1.setLocation(centre);
		inner2.setLocation(centre);

		while (thisSpoke <= arcs) {
			// find the left/right angles in rads
			spokeRads1 = MWC.Algorithms.Conversions.Degs2Rads(axis - thisSpoke);
			spokeRads2 = MWC.Algorithms.Conversions.Degs2Rads(axis + thisSpoke);
			// calculate the offset produced by this angle
			edge1.setLocation((int) (outerRadius * Math.sin(spokeRads1)), -(int) (outerRadius * Math.cos(spokeRads1)));
			edge2.setLocation((int) (outerRadius * Math.sin(spokeRads2)), -(int) (outerRadius * Math.cos(spokeRads2)));

			if (isEmptyInner()) {
				// calculate the offset produced by this angle
				inner1.setLocation((int) (innerRadius * Math.sin(spokeRads1)),
						-(int) (innerRadius * Math.cos(spokeRads1)));
				inner2.setLocation((int) (innerRadius * Math.sin(spokeRads2)),
						-(int) (innerRadius * Math.cos(spokeRads2)));
				inner1.translate(centre.x, centre.y);
				inner2.translate(centre.x, centre.y);
			}

			// add this to the centre
			edge1.translate(centre.x, centre.y);
			edge2.translate(centre.x, centre.y);

			// draw the line
			dest.drawLine(inner1.x, inner1.y, edge1.x, edge1.y);
			dest.drawLine(inner2.x, inner2.y, edge2.x, edge2.y);
			// move on to the next spoke
			thisSpoke += spoke_separation;
		}

		// now the inner and outer range rings
		final double ring_separation = outerRadius - innerRadius;
		int thisRadius = innerRadius;
		final Point origin = new Point();

		// draw the ovals
		for (int i = 0; i < 2; i++) {
			origin.setLocation(centre);

			// shift the centre point to the TL corner of the area
			origin.translate(-thisRadius, -thisRadius);

			// draw in the arc itself
			dest.drawOval(origin.x, origin.y, thisRadius * 2, thisRadius * 2);

			// move on to the next radius
			thisRadius += ring_separation;
		}

	}

	/**
	 * get the range from the indicated world location - making this abstract allows
	 * for individual shapes to have 'hit-spots' in various locations.
	 */
	@Override
	public double rangeFrom(final WorldLocation point) {
		final double res = _theCentre.rangeFrom(point);

		return res;
	}

	/**
	 * set the centre location of the Wheel
	 */
	public void setCentre(final WorldLocation centre) {
		// inform our listeners
		firePropertyChange(PlainWrapper.LOCATION_CHANGED, _theCentre, centre);
		// make the change
		_theCentre = centre;
		// and calc the new summary data
		calcPoints();

		// and inform the parent (so it can move the label)
		firePropertyChange(PlainWrapper.LOCATION_CHANGED, null, null);

	}

	public void setEmptyInner(final boolean emptyInner) {
		_emptyInner = emptyInner;
	}

	public void setOrientation(final Integer orientation) {
		this._orientation = orientation;
	}

	/**
	 * set the inner radius of the wheel
	 *
	 * @param val the new radius (in degrees)
	 */
	public void setRadiusInner(final WorldDistance val) {
		_theInnerRadius = val;
		// and calc the new summary data
		calcPoints();

		// and inform the parent (so it can move the label)
		firePropertyChange(PlainWrapper.LOCATION_CHANGED, null, null);

	}

	/**
	 * set the outer radius of the wheel
	 *
	 * @param val the new radius (in degrees)
	 */
	public void setRadiusOuter(final WorldDistance val) {
		_theOuterRadius = val;

		// and calc the new summary data
		calcPoints();

		// and inform the parent (so it can move the label)
		firePropertyChange(PlainWrapper.LOCATION_CHANGED, null, null);

	}

	/**
	 * @param spokeSize The _theSpokeSize to set.
	 */
	public void setSpokeSize(final SteppingBoundedInteger spokeSize) {
		_theSpokeSize = spokeSize.getCurrent();

		// and calc the new summary data
		calcPoints();

		// and inform the parent (so it can move the label)
		firePropertyChange(PlainWrapper.LOCATION_CHANGED, null, null);

	}

	// ////////////////////////////////////////
	// convenience functions which pass calls back to parent
	// ////////////////////////////////////////
	public void setWheelColor(final Color val) {
		super.setColor(val);
	}

	@Override
	public void shift(final WorldVector vector) {
		final WorldLocation oldCentre = getCentre();
		final WorldLocation newCentre = oldCentre.add(vector);
		setCentre(newCentre);

		// and calc the new summary data
		calcPoints();

		// and inform the parent (so it can move the label)
		firePropertyChange(PlainWrapper.LOCATION_CHANGED, null, null);

	}
}