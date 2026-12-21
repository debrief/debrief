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

import MWC.GUI.CanvasType;
import MWC.GUI.Editable;
import MWC.GUI.ExtendedCanvasType;
import MWC.GUI.Layer;
import MWC.GUI.PlainWrapper;
import MWC.GenericData.WorldArea;
import MWC.GenericData.WorldDistance;
import MWC.GenericData.WorldLocation;
import MWC.GenericData.WorldVector;

public class EllipseShape extends PlainShape implements Editable, HasDraggableComponents {

	//////////////////////////////////////////////////
	// member variables
	//////////////////////////////////////////////////

	//////////////////////////////////////////////////////
	// bean info for this class
	/////////////////////////////////////////////////////
	public class EllipseInfo extends Editable.EditorType {

		public EllipseInfo(final EllipseShape data, final String theName) {
			super(data, theName, "");
		}

		@Override
		public PropertyDescriptor[] getPropertyDescriptors() {
			try {
				final PropertyDescriptor[] res = { prop("Maxima", "the Ellipse maxima"),
						prop("Minima", "the Ellipse minima"), prop("Orientation", "the Ellipse orientation (degrees)"),
						prop("Centre", "the centre of the Ellipse"), prop("Filled", "whether to fill the Ellipse"),
						displayProp("SemiTransparent", "Semi transparent",
								"whether the filled Ellipse is semi-transparent") };

				return res;

			} catch (final IntrospectionException e) {
				return super.getPropertyDescriptors();
			}
		}
	}

	// keep track of versions
	static final long serialVersionUID = 1;

	/**
	 * the area covered by this Ellipse
	 */
	private WorldArea _theArea;

	/**
	 * the centre of this Ellipse
	 */
	private WorldLocation _theCentre;

	private final WorldLocation _topPoint;

	private final WorldLocation _midLeft;

	/**
	 * the maxima of this Ellipse (in degs)
	 */
	private WorldDistance _theMaxima;

	/**
	 * the minima of this Ellipse (in degs)
	 */
	private WorldDistance _theMinima;

	/**
	 * the series of world locations which represent this ellipse
	 */
	private ArrayList<WorldLocation> _theDataPoints;

	//////////////////////////////////////////////////
	// constructor
	//////////////////////////////////////////////////

	/**
	 * the orientation of the ellipse (in degrees)
	 */
	private double _theOrientation;

	/**
	 * our editor
	 */
	transient private Editable.EditorType _myEditor;

	/**
	 * constructor
	 *
	 * @param theCentre the WorldLocation marking the centre of the Ellipse
	 * @param theMaxima the length of the Maxima (in degs)
	 * @param theMinima the length of the minima of the ellipse (in degs)
	 * @param theOrient the orientation of the ellipse (in degs)
	 */
	public EllipseShape(final WorldLocation theCentre, final double theOrient, final WorldDistance theMaxima,
			final WorldDistance theMinima) {
		super(0, "Ellipse");

		// store the values
		_theCentre = theCentre;
		_theOrientation = theOrient;
		_theMinima = theMinima;
		_theMaxima = theMaxima;
		final double maxDist = Math.max(_theMaxima.getValueIn(WorldDistance.DEGS),
				_theMinima.getValueIn(WorldDistance.DEGS));

		// create & extend to top left
		_topPoint = _theCentre.add(new WorldVector(0, maxDist, 0));
		_topPoint.addToMe(new WorldVector(MWC.Algorithms.Conversions.Degs2Rads(270), maxDist, 0));

		// create & extend to bottom right

		final double minDist = Math.min(_theMaxima.getValueIn(WorldDistance.DEGS),
				_theMinima.getValueIn(WorldDistance.DEGS));

		// create & extend to top left
		_midLeft = _theCentre.add(new WorldVector(0, minDist, 0));
		_midLeft.addToMe(new WorldVector(MWC.Algorithms.Conversions.Degs2Rads(270), minDist, 0));

		// now represented our Ellipse as an area
		calcPoints();
	}
	//////////////////////////////////////////////////
	// member functions
	//////////////////////////////////////////////////

	/**
	 * calculate the shape as a series of WorldLocation points. Joined up, these
	 * form a representation of the shape
	 */
	private ArrayList<WorldLocation> calcDataPoints() {
		// get ready to store the list
		final ArrayList<WorldLocation> res = new ArrayList();

		// produce the orientation in radians
		final double orient = MWC.Algorithms.Conversions.Degs2Rads(_theOrientation);

		for (int i = 0; i <= CircleShape.NUM_SEGMENTS; i++) {

			// produce the current bearing
			final double this_brg = (360.0 / CircleShape.NUM_SEGMENTS * i) / 180.0 * Math.PI;

			// first produce a standard ellipse of the correct size
			final double x1 = Math.sin(this_brg) * _theMaxima.getValueIn(WorldDistance.DEGS);
			double y1 = Math.cos(this_brg) * _theMinima.getValueIn(WorldDistance.DEGS);

			// now produce the range out to the edge of the ellipse at
			// this point
			final double r = Math.sqrt(Math.pow(x1, 2) + Math.pow(y1, 2));

			// to prevent div/0 error in atan, make y1 small if zero
			if (y1 == 0)
				y1 = 0.0000001;

			// and the new bearing to the correct point on the ellipse
			final double tr = Math.atan2(y1, x1) + orient;

			// use our "add" function to add a vector, rather than the
			// x-y components as we did, so that the ellipse stays correctly
			// shaped as it travels further from the equator.
			final WorldLocation wl = _theCentre.add(new WorldVector(tr, r, 0));

			res.add(wl);
		}

		return res;

	}

	/**
	 * calculate some convenience values based on the radius and centre of the
	 * Ellipse
	 */
	protected void calcPoints() {
		// check we have a centre point
		if (_theCentre == null)
			return;

		// create our area
		_theArea = new WorldArea(_theCentre, _theCentre);

		final double dist = Math.max(_theMaxima.getValueIn(WorldDistance.DEGS),
				_theMinima.getValueIn(WorldDistance.DEGS));

		// create & extend to top left
		WorldLocation other = _theCentre.add(new WorldVector(0, dist, 0));
		other.addToMe(new WorldVector(MWC.Algorithms.Conversions.Degs2Rads(270), dist, 0));
		_theArea.extend(other);

		// create & extend to bottom right
		other = _theCentre.add(new WorldVector(MWC.Algorithms.Conversions.Degs2Rads(180), dist, 0));
		other.addToMe(new WorldVector(MWC.Algorithms.Conversions.Degs2Rads(90), dist, 0));
		_theArea.extend(other);

		// and produce the list of points
		_theDataPoints = calcDataPoints();
	}

	@Override
	public void findNearestHotSpotIn(final Point cursorPos, final WorldLocation cursorLoc,
			final ComponentConstruct currentNearest, final Layer parentLayer) {
		checkThisOne(_topPoint, cursorLoc, currentNearest, this, parentLayer);
		checkThisOne(_midLeft, cursorLoc, currentNearest, this, parentLayer);

		// now for the more difficult one. See if it is on the radius.
		// - how far is it from the centre
		final WorldVector vec = cursorLoc.subtract(_theCentre);
		final WorldDistance sep = new WorldDistance(vec);

		// ahh, now subtract the maxima from this separation
		final WorldDistance newSep1 = new WorldDistance(
				Math.abs(sep.getValueIn(WorldDistance.YARDS) - this._theMaxima.getValueIn(WorldDistance.YARDS)),
				WorldDistance.YARDS);

		final WorldDistance newSep2 = new WorldDistance(
				Math.abs(sep.getValueIn(WorldDistance.YARDS) - this._theMinima.getValueIn(WorldDistance.YARDS)),
				WorldDistance.YARDS);

		// now we have to wrap this operation in a made-up location
		final WorldLocation dragMaxima = new WorldLocation(cursorLoc) {
			private static final long serialVersionUID = 100L;

			@Override
			public void addToMe(final WorldVector delta) {
				// ok - process the drag
				super.addToMe(delta);
				// ok, what's this distance from the origin?
				final WorldVector newSep1 = subtract(_theCentre);
				final WorldDistance dist = new WorldDistance(newSep1);
				setMaxima(dist);

				// WorldDistance newDist = new
				// WorldDistance(dist.getValueIn(WorldDistance.YARDS) + _theRadius,
				// WorldDistance.YARDS);
				// hmm, are we going in or out?
				// now, change the radius to this
			}
		};
		final WorldLocation dragMinima = new WorldLocation(cursorLoc) {
			private static final long serialVersionUID = 100L;

			@Override
			public void addToMe(final WorldVector delta) {
				// ok - process the drag
				super.addToMe(delta);
				// ok, what's this distance from the origin?
				final WorldVector newSep1 = subtract(_theCentre);
				final WorldDistance dist = new WorldDistance(newSep1);
				setMinima(dist);

				// WorldDistance newDist = new
				// WorldDistance(dist.getValueIn(WorldDistance.YARDS) + _theRadius,
				// WorldDistance.YARDS);
				// hmm, are we going in or out?
				// now, change the radius to this
			}
		};

		// try range
		currentNearest.checkMe(this, newSep1, null, parentLayer, dragMaxima);
		currentNearest.checkMe(this, newSep2, null, parentLayer, dragMinima);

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
	 * return the centre of the Ellipse
	 *
	 * @return the centre of the Ellipse
	 */
	public WorldLocation getCentre() {
		return _theCentre;
	}

	public Color getEllipseColor() {
		return super.getColor();
	}

	@Override
	public Editable.EditorType getInfo() {
		if (_myEditor == null)
			_myEditor = new EllipseInfo(this, this.getName());

		return _myEditor;
	}

	/**
	 * return the maxima of the ellipse
	 *
	 * @return the maxima of the ellipse
	 */
	public WorldDistance getMaxima() {
		// convert to yards
		return _theMaxima;
	}

	/**
	 * return the minima of the ellipse
	 *
	 * @return the minima of the ellipse
	 */
	public WorldDistance getMinima() {
		return _theMinima;
	}

	/**
	 * get the orientation (in degs)
	 *
	 * @return the Orientation of the ellipse (in degrees)
	 */
	public double getOrientation() {
		return _theOrientation;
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

		// set the colour, if we know it
		if (this.getColor() != null) {
			// create a transparent colour
			final Color newcol = getColor();

			dest.setColor(new Color(newcol.getRed(), newcol.getGreen(), newcol.getBlue(), TRANSPARENCY_SHADE));
		}

		// create a polygon to represent the ellipse (so that we can fill or draw it)
		final int len = _theDataPoints.size();
		final int[] xPoints = new int[len];
		final int[] yPoints = new int[len];

		// work through the list to create the list of screen coordinates
		for (int i = 0; i < _theDataPoints.size(); i++) {
			final WorldLocation location = _theDataPoints.get(i);

			final Point p2 = dest.toScreen(location);

			// handle unable to gen screen coords (if off visible area)
			if (p2 == null)
				return;

			xPoints[i] = p2.x;
			yPoints[i] = p2.y;
		}

		if (getFilled()) {
			if (getSemiTransparent() && dest instanceof ExtendedCanvasType) {
				final ExtendedCanvasType ext = (ExtendedCanvasType) dest;
				ext.semiFillPolygon(xPoints, yPoints, len);
			} else
				dest.fillPolygon(xPoints, yPoints, len);
		} else
			dest.drawPolygon(xPoints, yPoints, len);
	}

	/**
	 * get the range from the indicated world location. We always measure the range
	 * from the centre of the ellipse, but only from the edge if the edge itself is
	 * visible.
	 */
	@Override
	public double rangeFrom(final WorldLocation point) {

		double res = -1;

		// check we have a centre point
		if (_theCentre != null) {
			// start off with the range from the centre
			res = _theCentre.rangeFrom(point);

			// right, we only measure the range from the edge of the ellipse if the shape
			// itself is visible
			if (getVisible()) {

				/**
				 * also pass around the points on the ellipse (albeit at a lower fidelity
				 */
				// number of line segments to compare against
				final int NUM_SEGMENTS_TEST = 50;

				// produce the orientation in radians
				final double orient = MWC.Algorithms.Conversions.Degs2Rads(_theOrientation);

				for (int i = 0; i <= NUM_SEGMENTS_TEST; i++) {
					// produce the current bearing
					final double this_brg = (360.0 / NUM_SEGMENTS_TEST * i) / 180.0 * Math.PI;

					// first produce a standard ellipse of the correct size
					final double x1 = Math.sin(this_brg) * _theMaxima.getValueIn(WorldDistance.DEGS);
					double y1 = Math.cos(this_brg) * _theMinima.getValueIn(WorldDistance.DEGS);

					// now produce the range out to the edge of the ellipse at
					// this point
					final double r = Math.sqrt(Math.pow(x1, 2) + Math.pow(y1, 2));

					// to prevent div/0 error in atan, make y1 small if zero
					if (y1 == 0)
						y1 = 0.0000001;

					// and the new bearing to the correct point on the ellipse
					final double tr = Math.atan2(y1, x1) + orient;

					// use our "add" function to add a vector, rather than the
					// x-y components as we did, so that the ellipse stays correctly
					// shaped as it travels further from the equator.
					final WorldLocation wl = _theCentre.add(new WorldVector(tr, r, 0));
					final double res2 = wl.rangeFrom(point);

					res = Math.min(res, res2);
				}
			} // whether the ellipse was visible
		}

		return res;
	}

	/**
	 * set the centre location of the Ellipse
	 */
	public void setCentre(final WorldLocation centre) {
		// get an old location
		final WorldLocation oldLocation = _theCentre;

		// make the change
		_theCentre = centre;

		// and calc the new summary data & shape
		calcPoints();

		// inform our listeners
		firePropertyChange(PlainWrapper.LOCATION_CHANGED, oldLocation, _theCentre);
	}

	//////////////////////////////////////////
	// convenience functions which pass calls back to parent
	//////////////////////////////////////////
	public void setEllipseColor(final Color val) {
		super.setColor(val);
	}

	/**
	 * @param val the maxima of the ellipse
	 */
	public void setMaxima(final WorldDistance val) {
		// check we received data
		if (val == null)
			return;

		// convert to yards
		_theMaxima = val;

		// and calc the new summary data
		calcPoints();

		// and inform the parent (so it can move the label)
		firePropertyChange(PlainWrapper.LOCATION_CHANGED, null, null);

	}

	/**
	 * @param val the minima of the ellipse
	 */
	public void setMinima(final WorldDistance val) {
		// check we received data
		if (val == null)
			return;

		// convert to yarda
		_theMinima = val;

		// and calc the new summary data
		calcPoints();

		// and inform the parent (so it can move the label)
		firePropertyChange(PlainWrapper.LOCATION_CHANGED, null, null);

	}

	/**
	 * @param degs the orientation of the ellipse (in degs)
	 */
	public void setOrientation(final double degs) {
		_theOrientation = degs;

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
