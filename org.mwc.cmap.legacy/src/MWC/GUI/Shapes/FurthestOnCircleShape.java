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
import java.beans.IntrospectionException;
import java.beans.PropertyDescriptor;
import java.text.DecimalFormat;
import java.text.NumberFormat;

import MWC.GUI.CanvasType;
import MWC.GUI.Editable;
import MWC.GUI.PlainWrapper;
import MWC.GUI.Properties.BoundedInteger;
import MWC.GUI.Properties.LabelLocationPropertyEditor;
import MWC.GUI.Properties.TacticalFrequencyPropertyEditor;
import MWC.GenericData.WorldArea;
import MWC.GenericData.WorldDistance;
import MWC.GenericData.WorldLocation;
import MWC.GenericData.WorldSpeed;
import MWC.GenericData.WorldVector;

/**
 * Class representing a furthest on circle
 */
public class FurthestOnCircleShape extends PlainShape implements Editable {

	// ////////////////////////////////////////////////
	// member variables
	// ////////////////////////////////////////////////

	// ////////////////////////////////////////////////////
	// bean info for this class
	// ///////////////////////////////////////////////////
	public class FurthestInfo extends Editable.EditorType {

		public FurthestInfo(final FurthestOnCircleShape data, final String theName) {
			super(data, theName, "");
		}

		@Override
		public PropertyDescriptor[] getPropertyDescriptors() {
			try {
				final PropertyDescriptor[] res = {
						displayProp("RangeLabelLocation", "Range label location", "where to position the labels"),
						displayProp("TimeInterval", "Time interval", "the Interval between the rings"),
						displayProp("NumRings", "Number of rings", "the number of rings to plot"),
						prop("Speed", "the speed for which the circles are calculated"),
						prop("Centre", "the centre of the furthest on circles") };

				// prop("ArcCentre",
				// "the orientation for which to plot the arcs (degs)"),
				// prop("ArcWidth", "the overall width of fan to plot (degs)")

				res[0].setPropertyEditorClass(LabelLocationPropertyEditor.class);
				res[1].setPropertyEditorClass(TacticalFrequencyPropertyEditor.class);

				return res;
			} catch (final IntrospectionException e) {
				return super.getPropertyDescriptors();
			}
		}
	}

	// keep track of versions
	static final long serialVersionUID = 1;

	/**
	 * the default time interval to use
	 *
	 */
	public final static long DEFAULT_INTERVAL = 60 * 60 * 1000;

	/**
	 * the area covered by this Wheel
	 */
	private WorldArea _theArea;

	/**
	 * the centre of this Wheel
	 */
	private WorldLocation _theCentre;

	/**
	 * the number of rings to plot
	 */
	private int _numRings;

	/**
	 * where to plot the range labels
	 *
	 */
	private int _rangeLabelLocation = LabelLocationPropertyEditor.ALL;

	/**
	 * the speed the vehicle is travelling at
	 *
	 */
	private WorldSpeed _speed = new WorldSpeed(5, WorldSpeed.Kts);

	/**
	 * the time interval to use between the rings
	 *
	 */
	private long _intervalMillis;

	/**
	 * the centre bearing for the arcs
	 *
	 */
	private int _arcCentre = 0;

	/**
	 * the overall width of the arcs
	 *
	 */
	private int _arcWidth = 0;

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
	public FurthestOnCircleShape(final WorldLocation theCentre, final int numRings, final WorldSpeed speed,
			final long interval, final int arcCentre, final int arcWidth) {
		super(0, "Furthest On Circle");

		// store the values
		_theCentre = theCentre;
		_numRings = numRings;
		_speed = speed;
		_arcCentre = arcCentre;
		_arcWidth = arcWidth;
		_intervalMillis = interval;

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
		_theArea = RangeRings.bounds(_theCentre, getRingWidth(), _numRings);
	}

	/**
	 * get the 'anchor point' for any labels attached to this shape
	 */
	public MWC.GenericData.WorldLocation getAnchor() {
		return _theCentre;
	}

	public BoundedInteger getArcCentre() {
		return new BoundedInteger(_arcCentre, 0, 360);
	}

	public BoundedInteger getArcWidth() {
		return new BoundedInteger(_arcWidth, 0, 360);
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
			_myEditor = new FurthestInfo(this, this.getName());

		return _myEditor;
	}

	public BoundedInteger getNumRings() {
		return new BoundedInteger(_numRings, 1, 10);
	}

	public int getRangeLabelLocation() {
		return _rangeLabelLocation;
	}

	/**
	 * sort out how far each ring covers
	 *
	 * @return
	 */
	WorldDistance getRingWidth() {
		// calculate the distance travelled at this speed, in this time interval
		final double degsPerHour = _speed.getValueIn(WorldSpeed.Kts) / 60;
		final double hours = _intervalMillis / 1000d / 60d / 60d;
		final double degs = degsPerHour * hours;
		return new WorldDistance(degs, WorldDistance.DEGS);
	}

	public WorldSpeed getSpeed() {
		return _speed;
	}

	public long getTimeInterval() {
		return _intervalMillis;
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

		final WorldDistance ringWidth = getRingWidth();
		final double ringWidthNM = ringWidth.getValueIn(WorldDistance.NM);
		final NumberFormat nf = new DecimalFormat("0.## Nm");
		RangeRings.paint(dest, _theCentre, ringWidth, _numRings, _rangeLabelLocation, getFont(),
				i -> nf.format(ringWidthNM + ringWidthNM * i), CanvasType::drawText);
	}

	/**
	 * get the range from the indicated world location - making this abstract allows
	 * for individual shapes to have 'hit-spots' in various locations.
	 */
	@Override
	public double rangeFrom(final WorldLocation point) {
		return RangeRings.rangeFrom(_theCentre, getRingWidth(), _numRings, point);
	}

	public void setArcCentre(final BoundedInteger centre) {
		_arcCentre = centre.getCurrent();
	}

	public void setArcWidth(final BoundedInteger width) {
		_arcWidth = width.getCurrent();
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
	}

	public void setSpeed(final WorldSpeed _Speed) {
		this._speed = _Speed;
	}

	public void setTimeInterval(final long millis) {
		_intervalMillis = millis;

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