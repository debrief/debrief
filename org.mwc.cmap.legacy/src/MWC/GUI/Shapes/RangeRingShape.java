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

import static MWC.GUI.Properties.LabelLocationPropertyEditor.ALL;
import static MWC.GUI.Properties.LabelLocationPropertyEditor.BOTTOM;
import static MWC.GUI.Properties.LabelLocationPropertyEditor.LEFT;
import static MWC.GUI.Properties.LabelLocationPropertyEditor.RIGHT;
import static MWC.GUI.Properties.LabelLocationPropertyEditor.TOP;

import java.awt.Color;
import java.awt.Font;
import java.awt.Point;
import java.beans.IntrospectionException;
import java.beans.PropertyDescriptor;

import MWC.GUI.CanvasType;
import MWC.GUI.Defaults;
import MWC.GUI.Editable;
import MWC.GUI.PlainWrapper;
import MWC.GUI.Properties.BoundedInteger;
import MWC.GUI.Properties.LabelLocationPropertyEditor;
import MWC.GenericData.WorldArea;
import MWC.GenericData.WorldDistance;
import MWC.GenericData.WorldLocation;
import MWC.GenericData.WorldVector;
import MWC.Utilities.Errors.Trace;

/**
 * Class representing a cart-wheel type shape - drawn with inner and outer
 * radiuses, with spokes at 60 degree intervals
 */
public class RangeRingShape extends PlainShape implements Editable {

	// ////////////////////////////////////////////////
	// member variables
	// ////////////////////////////////////////////////

	// ////////////////////////////////////////////////////
	// bean info for this class
	// ///////////////////////////////////////////////////
	public class WheelInfo extends Editable.EditorType {

		public WheelInfo(final RangeRingShape data, final String theName) {
			super(data, theName, "");
		}

		@Override
		public PropertyDescriptor[] getPropertyDescriptors() {
			try {
				final PropertyDescriptor[] res = {
						displayProp("NumRings", "Number of rings", "the number of rings to plot"),
						displayProp("RingWidth", "Ring width", "the width of the range rings"),
						prop("Centre", "the centre of the range rings"), prop("Color", "Color of the range rings"),
						displayLongProp("RangeLabelLocation", "Range label location", "where to position the labels",
								LabelLocationPropertyEditor.class) };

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
	 * the font to use
	 */
	private final Font _theFont = Defaults.getScaledFont(0.8f);

	/**
	 * the centre of this Wheel
	 */
	private WorldLocation _theCentre;

	/**
	 * the width of the rings
	 */
	private WorldDistance _ringWidth;

	/**
	 * the inner radius of the wheel (in degs)
	 */
	private int _numRings;

	/**
	 * where to plot the range labels
	 *
	 */
	private int _rangeLabelLocation = LabelLocationPropertyEditor.ALL;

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
	public RangeRingShape(final WorldLocation theCentre, final int numRings, final WorldDistance ringWidth) {
		super(0, "Range Ring");

		// store the values
		_theCentre = theCentre;
		_numRings = numRings;
		_ringWidth = ringWidth;

		// store the corners of the area,
		calcPoints();
	}

	// ////////////////////////////////////////////////
	// member functions
	// ////////////////////////////////////////////////

	/**
	 * calculate some convenience values based on the radius and centre of the Wheel
	 */
	protected void calcPoints() {
		// create our area
		_theArea = new WorldArea(_theCentre, _theCentre);

		final WorldDistance ringWidth = getRingWidth();
		if (ringWidth == null) {
			Trace.trace("Range Rings must have non-null width");
		} else {
			// create & extend to top left
			WorldLocation other = _theCentre
					.add(new WorldVector(0, getRingWidth().getValueIn(WorldDistance.DEGS) * _numRings, 0));
			other.addToMe(new WorldVector(MWC.Algorithms.Conversions.Degs2Rads(270),
					getRingWidth().getValueIn(WorldDistance.DEGS) * _numRings, 0));
			_theArea.extend(other);

			// create & extend to bottom right
			other = _theCentre.add(new WorldVector(MWC.Algorithms.Conversions.Degs2Rads(180),
					getRingWidth().getValueIn(WorldDistance.DEGS) * _numRings, 0));
			other.addToMe(new WorldVector(MWC.Algorithms.Conversions.Degs2Rads(90),
					getRingWidth().getValueIn(WorldDistance.DEGS) * _numRings, 0));
			_theArea.extend(other);
		}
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

	public BoundedInteger getNumRings() {
		return new BoundedInteger(_numRings, 1, 10);
	}

	public int getRangeLabelLocation() {
		return _rangeLabelLocation;
	}

	public WorldDistance getRingWidth() {
		return _ringWidth;
	}

	public Color getWheelColor() {
		return super.getColor();
	}

	@Override
	public boolean hasEditor() {
		return true;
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

		dest.setColor(getColor());

		final MWC.Algorithms.PlainProjection _proj = dest.getProjection();

		// sort out the centre in screen coords
		final Point centre = new Point(_proj.toScreen(_theCentre));

		// sort out the range in screen coords
		final WorldLocation outerEdge = _theCentre.add(new WorldVector(MWC.Algorithms.Conversions.Degs2Rads(0),
				getRingWidth().getValueIn(WorldDistance.DEGS), 0));
		final Point screenOuterEdge = new Point(_proj.toScreen(outerEdge));
		final int dx = screenOuterEdge.x - centre.x;
		final int dy = screenOuterEdge.y - centre.y;
		final int ringRadius = (int) Math.sqrt(dx * dx + dy * dy);

		int thisRadius = ringRadius;

		// now the inner and outer range rings
		final Point origin = new Point();

		final int lLoc = _rangeLabelLocation;

		// draw the ovals
		for (int i = 0; i < _numRings; i++) {
			origin.setLocation(centre);

			// shift the centre point to the TL corner of the area
			origin.translate(-thisRadius, -thisRadius);

			// draw in the arc itself
			dest.drawOval(origin.x, origin.y, thisRadius * 2, thisRadius * 2);

			// sort out the labels
			final double ringWidth = getRingWidth().getValue();

			// if the width is an integer, we don't need the decimal place
			final String widthStr = ringWidth == (int) ringWidth ? "" + (int) ringWidth * (i + 1)
					: "" + ringWidth * (i + 1);

			final String thisLabel = widthStr + " " + getRingWidth().getUnitsLabel();

			final int strWidth = dest.getStringWidth(null, thisLabel);
			final int strHeight = dest.getStringHeight(null);

			if ((lLoc == ALL) || (lLoc == TOP))
				dest.drawText(_theFont, thisLabel, (int) (centre.x - strWidth / 2.3),
						(int) (centre.y - thisRadius - strHeight * 0.4));
			if ((lLoc == ALL) || (lLoc == BOTTOM))
				dest.drawText(_theFont, thisLabel, (int) (centre.x - strWidth / 2.3),
						(int) (centre.y + thisRadius + strHeight * 1.2));
			if ((lLoc == ALL) || (lLoc == LEFT))
				dest.drawText(_theFont, thisLabel, centre.x - strWidth - thisRadius, centre.y + strHeight / 2);
			if ((lLoc == ALL) || (lLoc == RIGHT))
				dest.drawText(_theFont, thisLabel, (int) (centre.x + thisRadius + strWidth / 15d),
						centre.y + strHeight / 2);

			// move on to the next radius
			thisRadius += ringRadius;
		}

	}

	/**
	 * get the range from the indicated world location - making this abstract allows
	 * for individual shapes to have 'hit-spots' in various locations.
	 */
	@Override
	public double rangeFrom(final WorldLocation point) {
		final double thisRes = _theCentre.rangeFrom(point);
		double res = thisRes;

		// sort out the range from each radius
		for (int i = 0; i <= _numRings; i++) {
			final double thisR = i * _ringWidth.getValueIn(WorldDistance.DEGS);

			res = Math.min(Math.abs(thisR - thisRes), res);
		}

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

	public void setNumRings(final BoundedInteger numRings) {
		_numRings = numRings.getCurrent();

		// and calc the new summary data
		calcPoints();

		// and inform the parent (so it can move the label)
		firePropertyChange(PlainWrapper.LOCATION_CHANGED, null, null);
	}

	public void setRangeLabelLocation(final int rangeLabelLocation) {
		_rangeLabelLocation = rangeLabelLocation;

		// and inform the parent (so it can move the label)
		firePropertyChange(PlainWrapper.TEXT_CHANGED, null, rangeLabelLocation);
	}

	public void setRingWidth(final WorldDistance ringWidth) {
		_ringWidth = ringWidth;

		// and calc the new summary data
		calcPoints();

		// and inform the parent (so it can move the label)
		firePropertyChange(PlainWrapper.LOCATION_CHANGED, null, ringWidth);
	}

	// ////////////////////////////////////////
	// convenience functions which pass calls back to parent
	// ////////////////////////////////////////
	public void setWheelColor(final Color val) {
		super.setColor(val);

		// and inform the parent (so it can move the label)
		firePropertyChange(PlainWrapper.COLOR_CHANGED, null, null);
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