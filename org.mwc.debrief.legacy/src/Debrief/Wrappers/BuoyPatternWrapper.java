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

import java.awt.Color;
import java.beans.IntrospectionException;
import java.beans.MethodDescriptor;
import java.beans.PropertyDescriptor;
import java.util.Collection;
import java.util.Enumeration;
import java.util.Iterator;
import java.util.Vector;

import MWC.GUI.CanvasType;
import MWC.GUI.Editable;
import MWC.GUI.FireReformatted;
import MWC.GUI.Layer;
import MWC.GUI.PlainWrapper;
import MWC.GUI.Plottable;
import MWC.GUI.Shapes.Symbols.SymbolScalePropertyEditor;
import MWC.GenericData.HiResDate;
import MWC.GenericData.TimePeriod;
import MWC.GenericData.Watchable;
import MWC.GenericData.WatchableList;
import MWC.GenericData.WorldArea;
import MWC.GenericData.WorldLocation;

/**
 * the BuoyPatternWrapper is a Layer containing a buoypattern
 */
public final class BuoyPatternWrapper extends PlainWrapper implements WatchableList, Layer, Editable.DoNotHighlightMe {

	// //////////////////////////////////////
	// member variables
	// //////////////////////////////////////

	// //////////////////////////////////////
	// simple watchable which draws a rectangle around this field
	// //////////////////////////////////////
	public static final class BuoyPatternAdaptor implements Watchable {
		private WorldArea _theArea = null;

		private final String _theName;

		private final Color _theColor;

		private boolean _visible = true;

		private final HiResDate _theTime;

		private BuoyPatternWrapper _thePattern = null;

		public BuoyPatternAdaptor(final WorldArea theArea, final HiResDate theTime, final Color theColor,
				final String theName, final BuoyPatternWrapper thePattern) {
			_theArea = theArea;
			_theTime = theTime;
			_theColor = theColor;
			_theName = theName;
			_thePattern = thePattern;
		}

		/**
		 * get the bounds of the object (used when we are painting it)
		 */
		@Override
		public final WorldArea getBounds() {
			return _theArea;
		}

		/**
		 * find out the colour of this watchable
		 */
		@Override
		public final java.awt.Color getColor() {
			return _theColor;
		}

		/**
		 * get the current course of the watchable (rads)
		 *
		 * @return course in radians
		 */
		@Override
		public final double getCourse() {
			return 0.0;
		}

		/**
		 * get the current depth of the watchable (m)
		 *
		 * @return depth in metres
		 */
		@Override
		public final double getDepth() {
			return 0.0;
		}

		/**
		 * get the current location of the watchable
		 *
		 * @return the location
		 */
		@Override
		public final WorldLocation getLocation() {
			return _theArea.getCentre();
		}

		/**
		 * find out the name of this watchable
		 */
		@Override
		public final String getName() {
			return _theName;
		}

		/**
		 * get the pattern represented by this watchable
		 */
		public final BuoyPatternWrapper getPattern() {
			return _thePattern;
		}

		/**
		 * get the current speed of the watchable (kts)
		 *
		 * @return speed in knots
		 */
		@Override
		public final double getSpeed() {
			return 0.0;
		}

		/**
		 * find out the time of this watchable
		 */
		@Override
		public final HiResDate getTime() {
			return _theTime;
		}

		/**
		 * determine if this Watchable is visible or not
		 *
		 * @return boolean whether it's visible
		 */
		@Override
		public final boolean getVisible() {
			return _visible;
		}

		/**
		 * specify if this Watchable is visible or not
		 *
		 * @param val whether it's visible
		 */
		@Override
		public final void setVisible(final boolean val) {
			_visible = val;
		}

	}

	/**
	 * class containing editable details of a pattern
	 */
	public final class BuoyPatternInfo extends Editable.EditorType {

		/**
		 * constructor for this editor, takes the actual pattern as a parameter
		 *
		 * @param data track being edited
		 */
		public BuoyPatternInfo(final BuoyPatternWrapper data) {
			super(data, data.getName(), "");
		}

		@Override
		public final MethodDescriptor[] getMethodDescriptors() {
			// just add the reset color field first
			final Class<ShapeWrapper> c = ShapeWrapper.class;
			final MethodDescriptor[] mds = { method(c, "exportThis", null, "Export Shape") };
			return mds;
		}

		@Override
		public final String getName() {
			return getData().toString();
		}

		@Override
		public final PropertyDescriptor[] getPropertyDescriptors() {
			try {
				final PropertyDescriptor[] res = { expertProp("Name", "the pattern name"),
						displayExpertProp("Color", "Label color", "the colour of the label for this pattern"),
						displayExpertProp("NameLocation", "Name location", "the location of the pattern name"),
						expertProp("Font", "the font to use for the label"),
						displayExpertProp("NameVisible", "Name visible", "the location of the pattern name"),
						expertProp("Visible", "whether to show this buoypattern"),
						displayExpertProp("TimeStart", "Time start", "time the pattern becomes active"),
						displayExpertProp("Time_End", "Time end", "time the pattern expires"),
						displayExpertProp("BuoyColor", "Buoy color", "colour of the individual buoys in this pattern"),
						displayExpertProp("BuoySymbolSize", "Buoy symbol size",
								"size of the buoys symbols this pattern"),
						displayExpertProp("BuoySymbolType", "Buoy symbol type", "symbol type of buoys in this pattern"),
						displayExpertProp("BuoyLabelVisible", "Buoy label visible",
								"label visibility for buoys in this pattern"),
						displayExpertProp("BuoyLabelLocation", "Buoy label location",
								"label location for buoys in this pattern"),
						displayExpertProp("LineThickness", "Line thickness", "the thickness of to draw the lines"), };
				res[2].setPropertyEditorClass(MWC.GUI.Properties.LocationPropertyEditor.class);
				res[9].setPropertyEditorClass(MWC.GUI.Shapes.Symbols.SymbolScalePropertyEditor.class);
				res[10].setPropertyEditorClass(
						MWC.GUI.Shapes.Symbols.SymbolFactoryPropertyEditor.SymbolFactoryBuoyPropertyEditor.class);
				res[12].setPropertyEditorClass(MWC.GUI.Properties.LocationPropertyEditor.class);
				res[13].setPropertyEditorClass(MWC.GUI.Properties.LineWidthPropertyEditor.class);

				return res;
			} catch (final IntrospectionException e) {
				// find out which property fell over
				MWC.Utilities.Errors.Trace.trace(e, "Creating editor for Buoy Pattern");

				// and return the parent's null set
				return super.getPropertyDescriptors();
			}
		}

	}

	/**
	 *
	 */
	private static final long serialVersionUID = 1L;


	/**
	 * our editable details
	 */
	transient private Editable.EditorType _myEditor = null;

	/**
	 * the label describing this pattern
	 */
	private final MWC.GUI.Shapes.TextLabel _theLabel;

	/**
	 * the buoys in this pattern
	 */
	private final java.util.Vector<Editable> _myBuoys;

	/**
	 * the area we cover
	 */
	private WorldArea _myArea;

	/**
	 * the time period we cover
	 */
	private final TimePeriod.BaseTimePeriod _thePeriod;

	/**
	 * the shape we use when in snail mode
	 */
	private final MWC.GUI.Shapes.Symbols.PlainSymbol _snailShape;

	/**
	 * the colour used for the buoys in this pattern
	 */
	private java.awt.Color _buoyPatternColour = Color.white;

	/**
	 * the symbol type used for the buoys in this pattern
	 */
	private String _buoySymbolType = "Square";

	/**
	 * the symbol size for the buoys in this pattern
	 */
	private double _buoySymbolSize = SymbolScalePropertyEditor.MEDIUM;

	/**
	 * the label visibility for the buoys in this pattern
	 */
	private boolean _buoyLabelVisible = false;

	/**
	 * the label location for the buoys in this pattern
	 */
	private int _buoyLabelLocation = MWC.GUI.Properties.LocationPropertyEditor.LEFT;

	// //////////////////////////////////////
	// member functions
	// //////////////////////////////////////

	/**
	 * width of line to draw
	 */
	private int _lineWidth = 1;

	/**
	 * the kingpin for this buoy pattern
	 */
	private LabelWrapper _theKingpin;

	/**
	 * no-op constructor, mainly for XML creation
	 */
	public BuoyPatternWrapper() {
		this(null);
	}

	// //////////////////////////////////////
	// constructors
	// //////////////////////////////////////
	/**
	 * Wrapper for a buoy pattern
	 */
	public BuoyPatternWrapper(final WorldLocation origin) {
		_myBuoys = new java.util.Vector<Editable>(0, 1);
		_theLabel = new MWC.GUI.Shapes.TextLabel(origin, "waiting");
		_thePeriod = new TimePeriod.BaseTimePeriod(null, null);
		// don't set a snail shape, we will stick to "highlighting" the field
		_snailShape = null;
	}

	/**
	 * add the indicated point to the pattern
	 *
	 * @param point point to add
	 */
	@Override
	public void add(final MWC.GUI.Editable point) {
		// see if this is a buoy (symbol)
		if (point instanceof Debrief.Wrappers.LabelWrapper) {
			_myBuoys.addElement(point);

			// is this the kingpin?
			final LabelWrapper lw = (LabelWrapper) point;
			if (lw.getSymbolType().equals("Kingpin")) {
				setKingpin(lw);
			}
		} else {
			MWC.Utilities.Errors.Trace.trace("BuoyPattern not expecting to add: " + point);
		}

		// recalculate our area
		recalculateAreaCovered();
	}

	/**
	 * append this other layer to ourselves (although we don't really bother with
	 * it)
	 *
	 * @param other the layer to add to ourselves
	 */
	@Override
	public void append(final Layer other) {

	}

	public boolean contains(final HiResDate val) {
		return _thePeriod.contains(val);
	}

	/**
	 * get an enumeration of the points in this pattern
	 *
	 * @return the points in this track
	 */
	@Override
	public java.util.Enumeration<Editable> elements() {
		return _myBuoys.elements();
	}

	/**
	 * export this pattern to REPLAY file
	 */
	@Override
	public void exportShape() {
		// call the method in PlainWrapper
		this.exportThis();
	}

	// //////////////////////////////////////
	// time period related methods
	// //////////////////////////////////////
	public void extend(final HiResDate date) {
		_thePeriod.extend(date);
	}

	@Override
	public void filterListTo(final HiResDate start, final HiResDate end) {
		//
		final Iterator<Editable> buoyWrappers = _myBuoys.iterator();
		while (buoyWrappers.hasNext()) {
			final LabelWrapper fw = (LabelWrapper) buoyWrappers.next();
			final TimePeriod tp = new TimePeriod.BaseTimePeriod(fw.getStartDTG(), fw.getEndDTG());
			fw.setVisible(tp.overlaps(start, end));
			// long dtg = fw.getTime();
			// if((dtg >= start) &&
			// (dtg <= end))
			// {
			// fw.setVisible(true);
			// }
			// else
			// {
			// fw.setVisible(false);
			// }
		}

	}

	private WorldLocation getAnchor(final int location) {
		WorldLocation loc = null;

		// find out the area
		final WorldArea wa = getBounds();

		// check that we've received data
		if (wa != null) {

			final WorldLocation centre = wa.getCentre();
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
		} // whether we have any data yet

		return loc;
	}

	/**
	 * what geographic area is covered by this pattern?
	 *
	 * @return get the outer bounds of the area
	 */
	@Override
	public WorldArea getBounds() {
		// get the bounds from the data object
		return _myArea;
	}

	// //////////////////////////////////////
	// provide nicely named accessors so that they
	// appear together in the property editor
	// //////////////////////////////////////

	/**
	 * get the colour of this pattern label
	 *
	 * @return the colour
	 */
	public Color getBuoyColor() {
		return _buoyPatternColour;
	}

	/**
	 * get the colour of this pattern label
	 *
	 * @return the colour
	 */
	public Integer getBuoyLabelLocation() {
		return new Integer(_buoyLabelLocation);
	}

	/**
	 * get the colour of this pattern label
	 *
	 * @return the colour
	 */
	public boolean getBuoyLabelVisible() {
		return _buoyLabelVisible;
	}

	/**
	 * get the list of buoys themselves
	 */
	public Vector<Editable> getBuoys() {
		return _myBuoys;
	}

	// //////////////////////////////////////
	// editing parameters
	// //////////////////////////////////////

	/**
	 * get the colour of this pattern label
	 *
	 * @return the colour
	 */
	public double getBuoySymbolSize() {
		return _buoySymbolSize;
	}

	/**
	 * get the colour of this pattern label
	 *
	 * @return the colour
	 */
	public String getBuoySymbolType() {
		return _buoySymbolType;
	}

	/**
	 * get the colour of this pattern label
	 *
	 * @return the colour
	 */
	@Override
	public Color getColor() {
		return _theLabel.getColor();
	}

	/**
	 * the time of the last fix
	 *
	 * @return the DTG
	 */
	@Override
	public HiResDate getEndDTG() {
		return _thePeriod.getEndDTG();
	}

	/**
	 * font handler
	 *
	 * @return the font to use for the label
	 */
	public java.awt.Font getFont() {
		return _theLabel.getFont();
	}

	/**
	 * the editable details for this pattern
	 *
	 * @return the details
	 */
	@Override
	public Editable.EditorType getInfo() {
		if (_myEditor == null)
			_myEditor = new BuoyPatternInfo(this);

		return _myEditor;
	}

	/**
	 * get the set of fixes contained within this time period
	 *
	 * @param start start DTG
	 * @param end   end DTG
	 * @return series of fixes
	 */
	@Override
	public Collection<Editable> getItemsBetween(final HiResDate start, final HiResDate end) {
		final java.util.Vector<Editable> res = new Vector<Editable>(0, 1);
		final Enumeration<Editable> iter = _myBuoys.elements();
		while (iter.hasMoreElements()) {
			final LabelWrapper nextW = (LabelWrapper) iter.nextElement();
			final HiResDate startD = nextW.getStartDTG();
			// if(startD != -1)
			// {
			if ((startD.greaterThanOrEqualTo(start)) && (startD.lessThanOrEqualTo(end))) {
				res.addElement(nextW);
			}
			// }
		}

		return res;
	}

	/**
	 * retrieve the kingpin for this pattern
	 *
	 * @return
	 */
	public final LabelWrapper getKingpin() {
		return _theKingpin;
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

	/**
	 * name of this pattern
	 *
	 * @return the name
	 */
	@Override
	public String getName() {
		return _theLabel.getString();
	}

	public Color getNameColor() {
		return getColor();
	}

	/**
	 * the relative location of the label
	 *
	 * @return the relative location
	 */
	public Integer getNameLocation() {
		return _theLabel.getRelativeLocation();
	}

	/**
	 * whether the pattern label is visible or not
	 *
	 * @return yes/no
	 */
	public boolean getNameVisible() {
		return _theLabel.getVisible();
	}

	@Override
	public MWC.GenericData.Watchable[] getNearestTo(final HiResDate DTG) {
		final BuoyPatternAdaptor ans = new BuoyPatternAdaptor(getBounds(), DTG, getColor(), getName(), this);
		// special case, have we been asked for an invalid time period?
		if (DTG == TimePeriod.INVALID_DATE) {
			// yes, just return ourselves
			return new Watchable[] { ans };
		}

		// Let's assume It is inside, then we validate it.
		boolean itIsInside = true;
		// We check the start date.
		itIsInside &= getStartDTG() == null || getStartDTG().lessThanOrEqualTo(DTG);
		itIsInside &= getEndDTG() == null || getEndDTG().greaterThan(DTG);

		if (itIsInside) {
			// We know it is inside.
			return new MWC.GenericData.Watchable[] { ans };
		} else {
			return EMPTY_WATCHABLE_LIST;
		}
	}

	// //////////////////////////////////////////////////
	// support for WatchableList
	// //////////////////////////////////////////////////
	@Override
	public MWC.GUI.Shapes.Symbols.PlainSymbol getSnailShape() {
		return _snailShape;
	}

	// //////////////////////////////////////
	// watchable (tote related) parameters
	// //////////////////////////////////////
	/**
	 * the earliest fix in the pattern
	 *
	 * @return the DTG
	 */
	@Override
	public HiResDate getStartDTG() {
		return _thePeriod.getStartDTG();
	}

	public HiResDate getTime_End() {
		return getEndDTG();
	}

	public HiResDate getTimeStart() {
		return getStartDTG();
	}

	// //////////////////////////////////////////////////
	// support for editing the buoys in this field
	// //////////////////////////////////////////////////

	/**
	 * whether this object has editor details
	 *
	 * @return yes/no
	 */
	@Override
	public boolean hasEditor() {
		return true;
	}

	@Override
	public boolean hasOrderedChildren() {
		return false;
	}

	/**
	 * see if this time period overlaps the one provided
	 */
	public boolean overlaps(final HiResDate start, final HiResDate end) {
		return _thePeriod.overlaps(start, end);
	}

	/**
	 * see if this time period overlaps the one provided
	 */
	public boolean overlaps(final TimePeriod other) {
		return _thePeriod.overlaps(other);
	}

	/**
	 * draw this pattern
	 *
	 * @param dest the destination
	 */
	@Override
	public void paint(final CanvasType dest) {
		if (getVisible()) {

			dest.setColor(getColor());

			// start off with the buoys
			final Enumeration<Editable> iter = _myBuoys.elements();
			while (iter.hasMoreElements()) {
				final Plottable pl = (Plottable) iter.nextElement();
				pl.paint(dest);
			}

			// and draw the pattern label
			if (_theLabel.getVisible()) {

				// check that we have found a location for the lable
				if (_theLabel.getLocation() != null) {

					// check that we have set the name for the label
					if (_theLabel.getString() == null) {
						_theLabel.setString(getName());
					}

					if (_theLabel.getColor() == null) {
						_theLabel.setColor(getColor());
					}

					// and paint it
					_theLabel.paint(dest);

				}
			}
		}
	}

	/**
	 * return the range from the nearest corner of the track
	 *
	 * @param other the other location
	 * @return the range
	 */
	@Override
	public double rangeFrom(final WorldLocation other) {
		return _myArea.rangeFrom(other);
	}

	/**
	 * method to recalculate the area and time covered by the plottables
	 */
	private void recalculateAreaCovered() {
		// so, step through the array, and calculate the area
		WorldArea res = null;

		final Enumeration<Editable> iter = _myBuoys.elements();
		while (iter.hasMoreElements()) {
			final Plottable thisOne = (Plottable) iter.nextElement();

			res = WorldArea.extend(res, thisOne.getBounds());
		}

		// store the result
		_myArea = res;

		// also update the location of the label
		updateLabelLocation();
	}

	/**
	 * remove the requested item from the pattern
	 *
	 * @param point point to remove
	 */
	@Override
	public void removeElement(final Editable point) {
		if (_myBuoys.contains(point)) {
			_myBuoys.remove(point);
		} else {
			MWC.Utilities.Errors.Trace.trace("BuoyPattern does not contain: " + point);
		}

		// recalculate our area
		recalculateAreaCovered();

	}

	/**
	 * set the colour of this pattern label
	 *
	 * @param theCol the colour
	 */
	public void setBuoyColor(final Color theCol) {
		setChildren("setColor", new Object[] { theCol }, new Class[] { Color.class });
		_buoyPatternColour = theCol;
	}

	/**
	 * set the colour of this pattern label
	 *
	 * @param theVal the colour
	 */
	public void setBuoyLabelLocation(final Integer theVal) {
		setChildren("setLabelLocation", new Object[] { theVal }, new Class[] { Integer.class });
		_buoyLabelLocation = theVal.intValue();
	}

	/**
	 * set the colour of this pattern label
	 *
	 * @param theVal the colour
	 */
	public void setBuoyLabelVisible(final boolean theVal) {
		setChildren("setLabelVisible", new Object[] { new Boolean(theVal) }, new Class[] { Boolean.class });
		_buoyLabelVisible = theVal;
	}

	/**
	 * set the colour of this pattern label
	 *
	 * @param theVal the colour
	 */
	public void setBuoySymbolSize(final double theVal) {
		setChildren("setSymbolSize", new Object[] { new Double(theVal) }, new Class[] { Double.class });
		_buoySymbolSize = theVal;
	}

	/**
	 * set the colour of this pattern label
	 *
	 * @param theVal the colour
	 */
	public void setBuoySymbolType(final String theVal) {
		setChildren("setSymbolType", new Object[] { theVal }, new Class[] { String.class });
		_buoySymbolType = theVal;
	}

	private void setChildren(final String methodName, final Object[] args, final Class<?>[] parameters) {
		try {
			final java.lang.reflect.Method setter = LabelWrapper.class.getMethod(methodName, parameters);

			final Enumeration<Editable> iter = _myBuoys.elements();
			while (iter.hasMoreElements()) {
				final Object nextO = iter.nextElement();
				if (nextO instanceof LabelWrapper) {
					final LabelWrapper lw = (LabelWrapper) nextO;
					setter.invoke(lw, args);
				}
			}
		} catch (final java.lang.NoSuchMethodException nm) {
			MWC.Utilities.Errors.Trace.trace(nm, "Buoy setter unable to find method:" + methodName);
		} catch (final java.lang.reflect.InvocationTargetException te) {
			MWC.Utilities.Errors.Trace.trace(te, "Buoy setter unable execute method:" + methodName);
		} catch (final java.lang.IllegalAccessException ie) {
			MWC.Utilities.Errors.Trace.trace(ie, "Buoy setter illegally accessing method:" + methodName);
		}
	}

	/**
	 * set the colour of this pattern label
	 *
	 * @param theCol the colour
	 */
	@Override
	@FireReformatted

	public void setColor(final Color theCol) {
		super.setColor(theCol);
		_theLabel.setColor(theCol);
	}

	// ////////////////////////////////////////////////////
	// LAYER support methods
	// /////////////////////////////////////////////////////

	/**
	 * set the end time
	 */
	public void setEndDTG(final HiResDate val) {
		_thePeriod.setEndDTG(val);
	}

	/**
	 * font handler
	 *
	 * @param font font to use for the label
	 */
	public void setFont(final java.awt.Font font) {
		_theLabel.setFont(font);
	}

	/**
	 * make a note of which is the kingpin
	 *
	 * @param kingpin
	 */
	private void setKingpin(final LabelWrapper kingpin) {
		_theKingpin = kingpin;
	}

	/**
	 * the line thickness (convenience wrapper around width)
	 */
	public void setLineThickness(final int val) {
		_lineWidth = val;
	}

	/**
	 * set the name of this pattern
	 *
	 * @param theName the name as a String
	 */
	@Override
	@FireReformatted
	public void setName(final String theName) {
		_theLabel.setString(theName);
	}

	public void setNameColor(final Color theCol) {
		setColor(theCol);
	}

	/**
	 * the relative location of the label
	 *
	 * @param val the relative location
	 */
	public void setNameLocation(final Integer val) {
		_theLabel.setRelativeLocation(val);
		// and update it relative to the current area
		updateLabelLocation();
	}

	/**
	 * whether to show the pattern name
	 *
	 * @param val yes/no
	 */
	public void setNameVisible(final boolean val) {
		_theLabel.setVisible(val);
	}

	/**
	 * set the start time
	 */
	public void setStartDTG(final HiResDate val) {
		_thePeriod.setStartDTG(val);
	}

	public void setTime_End(final HiResDate val) {
		setEndDTG(val);
	}

	// //////////////////////////////////////
	// beaninfo
	// //////////////////////////////////////

	public void setTimeStart(final HiResDate val) {
		setStartDTG(val);
	}

	/**
	 * extra parameter, so that jvm can produce a sensible name for this
	 *
	 * @return the pattern name, as a string
	 */
	@Override
	public String toString() {
		return "Pattern:" + getName() + " (" + _myBuoys.size() + " buoys)";
	}

	private void updateLabelLocation() {
		final WorldLocation newLoc = getAnchor(_theLabel.getRelativeLocation().intValue());
		if (newLoc != null)
			_theLabel.setLocation(newLoc);
	}
}
