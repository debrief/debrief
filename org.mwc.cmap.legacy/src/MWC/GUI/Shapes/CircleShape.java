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
import java.util.ArrayList;
import java.util.Iterator;

import MWC.GUI.CanvasType;
import MWC.GUI.Editable;
import MWC.GUI.ExtendedCanvasType;
import MWC.GUI.Layer;
import MWC.GUI.PlainWrapper;
import MWC.GenericData.WorldArea;
import MWC.GenericData.WorldDistance;
import MWC.GenericData.WorldLocation;
import MWC.GenericData.WorldVector;

public class CircleShape extends PlainShape implements Editable, HasDraggableComponents {

	// ////////////////////////////////////////////////
	// member variables
	// ////////////////////////////////////////////////

	// ////////////////////////////////////////////////////
	// bean info for this class
	// ///////////////////////////////////////////////////
	public class CircleInfo extends Editable.EditorType {

		public CircleInfo(final CircleShape data, final String theName) {
			super(data, theName, "");
		}

		@Override
		public String getName() {
			return CircleShape.this.getName();
		}

		@Override
		public PropertyDescriptor[] getPropertyDescriptors() {
			try {
				final PropertyDescriptor[] res = { prop("Radius", "the circle radius", SPATIAL),
						prop("Centre", "the centre of the circle", SPATIAL),
						prop("Filled", "whether to fill the circle", FORMAT), displayProp("SemiTransparent",
								"Semi transparent", "whether the filled circle is semi-transparent", FORMAT), };

				return res;

			} catch (final IntrospectionException e) {
				return super.getPropertyDescriptors();
			}
		}
	}

	// keep track of versions
	static final long serialVersionUID = 1;

	/**
	 * the number of segments to use to plot this shape (when applicable)
	 */
	public static final int NUM_SEGMENTS = 40;

	/**
	 * the area covered by this circle
	 */
	protected WorldArea _theArea;

	/**
	 * the shape, broken down into a series of points
	 *
	 */
	protected ArrayList<WorldLocation> _myPoints = new ArrayList<WorldLocation>();

	/**
	 * the centre of this circle
	 */
	protected WorldLocation _theCentre;

	// ////////////////////////////////////////////////
	// constructor
	// ////////////////////////////////////////////////

	/**
	 * the radius of this circle (in yards)
	 */
	protected WorldDistance _theRadius;

	/**
	 * our editor
	 */
	transient protected Editable.EditorType _myEditor;

	/**
	 * constructor
	 *
	 * @param theCentre the WorldLocation marking the centre of the circle
	 * @param theRadius the radius of the circle (in yards)
	 */
	public CircleShape(final WorldLocation theCentre, final double theRadius) {
		this(theCentre, new WorldDistance(theRadius, WorldDistance.YARDS));
	}

	/**
	 * constructor
	 *
	 * @param theCentre the WorldLocation marking the centre of the circle
	 * @param theRadius the radius of the circle (in yards)
	 */
	public CircleShape(final WorldLocation theCentre, final WorldDistance theRadius) {
		this(theCentre, theRadius, "Circle");
	}

	public CircleShape(final WorldLocation theCentre, final WorldDistance theRadius, final String name) {
		super(0, name);

		// store the values
		_theCentre = theCentre;
		_theRadius = theRadius;

		// now represented our circle as an area
		calcPoints();
	}

	/**
	 * calculate some convenience values based on the radius and centre of the
	 * circle
	 */
	protected void calcPoints() {
		// calc the radius in degrees
		final double radDegs = _theRadius.getValueIn(WorldDistance.DEGS);

		// create our area
		_theArea = new WorldArea(_theCentre, _theCentre);

		// create & extend to top left
		WorldLocation other = _theCentre.add(new WorldVector(0, radDegs, 0));
		_theArea.extend(other);
		other.addToMe(new WorldVector(MWC.Algorithms.Conversions.Degs2Rads(270), radDegs, 0));
		_theArea.extend(other);

		// create & extend to bottom right
		other = _theCentre.add(new WorldVector(MWC.Algorithms.Conversions.Degs2Rads(180), radDegs, 0));
		_theArea.extend(other);
		other.addToMe(new WorldVector(MWC.Algorithms.Conversions.Degs2Rads(90), radDegs, 0));
		_theArea.extend(other);

		// clear our local list of points
		_myPoints.clear();

		// and the circle as a series of points (so it turns properly in relative
		// mode)
		final int STEPS = NUM_SEGMENTS;
		for (int i = 0; i < STEPS; i++) {
			final double thisAngle = (Math.PI * 2) / STEPS * i;
			// create & extend to top left
			final WorldLocation newPt = _theCentre.add(new WorldVector(thisAngle, radDegs, 0));
			_myPoints.add(newPt);
		}
	}

	@Override
	public void findNearestHotSpotIn(final Point cursorPos, final WorldLocation cursorLoc,
			final ComponentConstruct currentNearest, final Layer parentLayer) {
		// right, see if the cursor is at the centre (that's the easy component)
		checkThisOne(_theCentre, cursorLoc, currentNearest, this, parentLayer);

		// now for the more difficult one. See if it is on the radius.
		// - how far is it from the centre
		final WorldVector vec = cursorLoc.subtract(_theCentre);
		final WorldDistance sep = new WorldDistance(vec);

		// ahh, now subtract the radius from this separation
		final WorldDistance newSep = new WorldDistance(
				Math.abs(sep.getValueIn(WorldDistance.YARDS) - this._theRadius.getValueIn(WorldDistance.YARDS)),
				WorldDistance.YARDS);

		// now we have to wrap this operation in a made-up location
		final WorldLocation dragCentre = new WorldLocation(cursorLoc) {
			private static final long serialVersionUID = 100L;

			@Override
			public void addToMe(final WorldVector delta) {
				// ok - process the drag
				super.addToMe(delta);
				// ok, what's this distance from the origin?
				final WorldVector newSep1 = subtract(_theCentre);
				final WorldDistance dist = new WorldDistance(newSep1);
				setRadius(dist);

				// WorldDistance newDist = new
				// WorldDistance(dist.getValueIn(WorldDistance.YARDS) + _theRadius,
				// WorldDistance.YARDS);
				// hmm, are we going in or out?
				// now, change the radius to this
			}
		};
		// try range
		currentNearest.checkMe(this, newSep, null, parentLayer, dragCentre);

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
	 * @return the centre of the circle
	 */
	public WorldLocation getCentre() {
		return _theCentre;
	}

	public Color getCircleColor() {
		return super.getColor();
	}

	@Override
	public Editable.EditorType getInfo() {
		if (_myEditor == null)
			_myEditor = new CircleInfo(this, this.getName());

		return _myEditor;
	}

	/**
	 * return the radius of this circle
	 *
	 * @return the radius of this circle
	 */
	public WorldDistance getRadius() {
		return _theRadius;
	}

	@Override
	public boolean hasEditor() {
		return true;
	}

	@Override
	public void paint(final CanvasType dest) {

		// are we visible?
		if (!getVisible())
			return;

		if (this.getColor() != null) {
			// create a transparent colour
			final Color newcol = getColor();
			dest.setColor(new Color(newcol.getRed(), newcol.getGreen(), newcol.getBlue(), TRANSPARENCY_SHADE));
		}

		// break the circle down into points
		final int STEPS = _myPoints.size();
		final int[] xP = new int[STEPS];
		final int[] yP = new int[STEPS];
		int ctr = 0;
		final Iterator<WorldLocation> iter = _myPoints.iterator();
		while (iter.hasNext()) {
			final WorldLocation nextPos = iter.next();
			final Point pt = dest.toScreen(nextPos);
			if (pt == null) {
				return;
			}
			xP[ctr] = pt.x;
			yP[ctr++] = pt.y;
		}

		// and plot the polygon
		if (getFilled()) {
			if (getSemiTransparent() && dest instanceof ExtendedCanvasType) {
				final ExtendedCanvasType ext = (ExtendedCanvasType) dest;
				ext.semiFillPolygon(xP, yP, STEPS);
			} else
				dest.fillPolygon(xP, yP, STEPS);
		} else {
			dest.drawPolygon(xP, yP, STEPS);
		}
	}

	/**
	 * get the range from the indicated world location - making this abstract allows
	 * for individual shapes to have 'hit-spots' in various locations.
	 */
	@Override
	public double rangeFrom(final WorldLocation point) {
		final double res = this._theCentre.rangeFrom(point);

		/**
		 * note, also allow us to recognise that the user may be clicking on the circle
		 * itself, so do a second check using the difference between the range from the
		 * centre of the circle and the radius of the circle
		 */
		final double res2 = Math.abs(_theRadius.getValueIn(WorldDistance.DEGS) - res);

		return Math.min(res, res2);
	}

	// ////////////////////////////////////////////////
	// 3-d support
	// ////////////////////////////////////////////////

	/**
	 * set the centre location of the circle
	 *
	 * @param centre the WorldLocation marking the centre
	 */
	public void setCentre(final WorldLocation centre) {
		// remember the old value of centre
		final WorldLocation oldCentre = _theCentre;

		// make the change
		_theCentre = centre;

		// and calc the new summary data
		calcPoints();

		// inform our listeners, including the parent (so it can move the label)
		firePropertyChange(PlainWrapper.LOCATION_CHANGED, oldCentre, centre);
	}

	public void setCircleColor(final Color val) {
		super.setColor(val);
	}

	/**
	 * set the radius of this circle
	 */
	public void setRadius(final WorldDistance val) {
		_theRadius = val;

		// and calc the new summary data
		calcPoints();

		// and inform the parent (so it can move the label)
		firePropertyChange(PlainWrapper.LOCATION_CHANGED, null, null);

	}

	@Override
	public void shift(final WorldLocation feature, final WorldVector vector) {
		// ok, just shift it...
		feature.addToMe(vector);

		// and calc the new summary data
		calcPoints();

		// and inform the parent (so it can move the label)
		firePropertyChange(PlainWrapper.LOCATION_CHANGED, null, null);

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
