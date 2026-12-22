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

// / Copyright MWC 1999, Debrief 3 Project
package Debrief.Wrappers;

import java.awt.Color;
import java.awt.Point;
import java.beans.IntrospectionException;
import java.beans.MethodDescriptor;
import java.beans.PropertyDescriptor;
import java.util.IdentityHashMap;
import java.util.Map;

import Debrief.GUI.Frames.Application;
import Debrief.GUI.Tote.Painters.SnailDrawTMAContact;
import Debrief.Wrappers.Track.ArrayOffsetHelper;
import Debrief.Wrappers.Track.Doublet;
import Debrief.Wrappers.Track.LightweightTrackWrapper;
import MWC.Algorithms.Conversions;
import MWC.GUI.CanvasType;
import MWC.GUI.Editable;
import MWC.GUI.ExcludeFromRightClickEdit;
import MWC.GUI.ExtendedCanvasType;
import MWC.GUI.FireExtended;
import MWC.GUI.FireReformatted;
import MWC.GUI.Griddable;
import MWC.GUI.MessageProvider;
import MWC.GUI.Plottable;
import MWC.GUI.TimeStampedDataItem;
import MWC.GUI.ToolParent;
import MWC.GUI.Properties.LineLocationPropertyEditor;
import MWC.GUI.Properties.LineStylePropertyEditor;
import MWC.GUI.Properties.LocationPropertyEditor;
import MWC.GUI.Shapes.TextLabel;
import MWC.GUI.Tools.SubjectAction;
import MWC.GenericData.HiResDate;
import MWC.GenericData.Watchable;
import MWC.GenericData.WatchableList;
import MWC.GenericData.WorldArea;
import MWC.GenericData.WorldDistance;
import MWC.GenericData.WorldLocation;
import MWC.GenericData.WorldVector;
import MWC.Utilities.Errors.Trace;
import MWC.Utilities.TextFormatting.DebriefFormatDateTime;

public final class SensorContactWrapper extends SnailDrawTMAContact.PlottableWrapperWithTimeAndOverrideableColor
		implements Watchable, CanvasType.MultiLineTooltipProvider, Editable.DoNotHighlightMe, TimeStampedDataItem,
		ExcludeFromRightClickEdit {

	/** why we can't choose between the bearings of a cut */
	public static final String NO_HOST_POSITION = "Some cuts were left alone: their track has no position at that time, "
			+ "so Debrief can't tell which bearing is to port.";

	public static class DitchAmbiguousBearing implements SubjectAction {
		private final boolean _keepPort;
		private final String _title;

		/** how each subject was, for undo */
		private final Map<Editable, Runnable> _previous = new IdentityHashMap<Editable, Runnable>();

		/** whether we've said that we can't do some cuts (once is enough) */
		private boolean _warned = false;

		/**
		 * create an instance of this operation
		 *
		 * @param keepPort whether to keep the port removal
		 * @param title    what to call ourselves
		 */
		public DitchAmbiguousBearing(final boolean keepPort, final String title) {
			_keepPort = keepPort;
			_title = title;
		}

		@Override
		public boolean doFireExtended() {
			return false;
		}

		@Override
		public void execute(final Editable subject) {
			final SensorContactWrapper contact = (SensorContactWrapper) subject;
			_previous.put(subject, contact.recordState());

			// go for it
			if (!contact.ditchBearing(_keepPort) && !_warned) {
				_warned = true;
				MessageProvider.Base.show(_title, NO_HOST_POSITION, MessageProvider.WARNING);
			}
		}

		@Override
		public boolean isEnabled() {
			return true;
		}

		@Override
		public boolean isRedoable() {
			return true;
		}

		@Override
		public boolean isUndoable() {
			return true;
		}

		@Override
		public String toString() {
			return _title;
		}

		@Override
		public void undo(final Editable subject) {
			final Runnable previous = _previous.remove(subject);
			if (previous != null) {
				previous.run();
			}
		}

	}

	// //////////////////////////////////////////////////////////////////////////
	// embedded class, used for editing the projection
	// //////////////////////////////////////////////////////////////////////////
	/**
	 * the definition of what is editable about this object
	 */
	public static final class SensorContactInfo extends Griddable {

		/**
		 * constructor for editable details of a set of Layers
		 *
		 * @param data the Layers themselves
		 */
		public SensorContactInfo(final SensorContactWrapper data) {
			super(data, data.getName(), "Sensor");
		}

		@Override
		public PropertyDescriptor[] getGriddablePropertyDescriptors() {
			try {
				final PropertyDescriptor[] res = { prop("Label", "the label for this data item", FORMAT),
						prop("Visible", "whether this sensor contact data is visible", FORMAT),
						prop("Frequency", "the frequency measurement for this data item", OPTIONAL),
						prop("Bearing", "bearing to target", SPATIAL),
						displayProp("EditableRange", "Range", "range to target", SPATIAL),
						displayProp("AmbiguousBearing", "Ambiguous bearing", "ambiguous bearing to target", SPATIAL), };

				return res;

			} catch (final IntrospectionException e) {
				return super.getPropertyDescriptors();
			}
		}

		/**
		 * getMethodDescriptors
		 *
		 * @return the returned MethodDescriptor[]
		 */
		@Override
		public final MethodDescriptor[] getMethodDescriptors() {
			// just add the reset color field first
			final Class<SensorContactWrapper> c = SensorContactWrapper.class;
			final MethodDescriptor[] mds = { method(c, "resetColor", null, "Reset Color"),
					method(c, "clearOrigin", null, "Clear Origin") };
			return mds;
		}

		@Override
		public NonBeanPropertyDescriptor[] getNonBeanGriddableDescriptors() {
			// don't worry - we do the bean-based method
			return null;
		}

		/**
		 * The things about these Layers which are editable. We don't really use this
		 * list, since we have our own custom editor anyway
		 *
		 * @return property descriptions
		 */
		@Override
		public final PropertyDescriptor[] getPropertyDescriptors() {
			try {
				final PropertyDescriptor[] res = { prop("Label", "the label for this data item", FORMAT),
						prop("Visible", "whether this sensor contact data is visible", FORMAT),
						displayProp("LabelVisible", "Label visible", "whether the label for this contact is visible",
								FORMAT),
						prop("Color", "the color for this sensor contact", FORMAT),
						displayProp("HasFrequency", "Has frequency", "whether this data item includes frequency data",
								OPTIONAL),
						displayProp("HasBearing", "Has bearing", "whether this data item includes a bearing line",
								OPTIONAL),
						displayProp("HasAmbiguousBearing", "Has ambiguous bearing",
								"whether this data item includes an ambiguous bearing line", OPTIONAL),
						prop("Frequency", "the frequency measurement for this data item", OPTIONAL),
						displayProp("AmbiguousBearing", "Ambiguous bearing",
								"the Ambiguous Bearing line for this data item", OPTIONAL),
						displayLongProp("LabelLocation", "Label location", "the label location",
								LocationPropertyEditor.class),
						displayLongProp("PutLabelAt", "Put label at", "whereabouts on the line to position the label",
								LineLocationPropertyEditor.class),
						displayLongProp("LineStyle", "Line style", "style to use to plot the line",
								LineStylePropertyEditor.class),
						prop("Range", "range to centre of solution", SPATIAL),
						displayProp("Comment", "Comment", "Comment for this entry", OPTIONAL),
						prop("Bearing", "bearing to centre of solution", SPATIAL)

				};

				// see if we need to add rng/brg or origin data
				final SensorContactWrapper tc = (SensorContactWrapper) getData();
				final PropertyDescriptor[] res1;
				if (tc.getOrigin() == null) {
					// no origin, don't try to edit it
					res1 = new PropertyDescriptor[0];
				} else {
					// rng, brg data
					final PropertyDescriptor[] res2 = { prop("Origin", "centre of solution", SPATIAL) };
					res1 = res2;
				}

				final PropertyDescriptor[] res3 = new PropertyDescriptor[res.length + res1.length];
				System.arraycopy(res, 0, res3, 0, res.length);
				System.arraycopy(res1, 0, res3, res.length, res1.length);

				return res3;

			} catch (final IntrospectionException e) {
				return super.getPropertyDescriptors();
			}
		}

		@Override
		public final SubjectAction[] getUndoableActions() {
			final SubjectAction[] res = new SubjectAction[] { new DitchAmbiguousBearing(true, "Keep port bearing"),
					new DitchAmbiguousBearing(false, "Keep starboard bearing") };
			return res;
		}

	}

	/**
	 * if the sensor cut doesn't have a range, we plot it out to the height + width
	 * of the screen (to be sure it extends past the visible viewport) But, if we're
	 * looking at the whole globe, that may give a distance that goes off the globe.
	 * So we double-check that it's not greater than a Monster range value.
	 */
	private static final int MAXIMUM_SENSOR_BEARING_RANGE = 5;

	/**
	 *
	 */
	private static final long serialVersionUID = 1L;

	/**
	 * our position in the creation sequence, used to give a stable order to items
	 * with the same time (see {@link CreationOrder})
	 */
	private final long _creationSeq = CreationOrder.next();

	public static final String TRANSPARENCY = "SensorTransparency";

	/**
	 * calculate the relative bearing when on this course
	 *
	 * @param course  current course (Degs)
	 * @param bearing absolute bearing to target (degs)
	 * @return relative bearing to target (degs)
	 */
	public static double relBearing(final double course, final double bearing) {
		double res = bearing - course;
		while (res > 180) {
			res -= 360;
		}
		while (res < -180) {
			res += 360;
		}

		return res;
	}

	// ///////////////////////////////////////////
	// member variables
	/**
	 * /////////////////////////////////////////////
	 */
	private String _trackName;

	/**
	 * long _DTG
	 */
	private HiResDate _DTG;

	/**
	 * Range to target (in Degrees)
	 */
	private WorldDistance _range;

	private boolean _hasBearing = false;

	/**
	 * Bearing to target (in degs)
	 */
	private double _bearing;

	/**
	 * origin of the target, or null to read origin from host vessel
	 */
	private WorldLocation _absoluteOrigin;

	/**
	 * the calculated origin for this item, when we're dependent on a parent track
	 */
	private WorldLocation _calculatedOrigin;

	/**
	 * whether to show the label
	 */
	private boolean _showLabel = false;

	/**
	 * our editor
	 */
	transient private EditorType _myEditor;

	/**
	 * the style to plot this line
	 */
	private int _myLineStyle = 0;

	/**
	 * the parent object (which supplies our colour, should we need it)
	 */
	private SensorWrapper _mySensor;

	/**
	 * the label describing this contact
	 */
	private final TextLabel _theLabel;

	/**
	 * whereabouts on the line where we plot the label
	 */
	private int _theLineLocation = LineLocationPropertyEditor.MIDDLE;
	private String _sensorName;

	private boolean _hasAmbiguous = false;

	/**
	 * the (optional) ambiguous bearing (degs)
	 *
	 */
	private double _bearingAmbig = Double.NaN;

	/**
	 * the (optional) frequency
	 *
	 */
	private boolean _hasFreq = false;

	private double _freq;

	/**
	 * cache the date string
	 */
	private transient String _cachedName = null;

	/**
	 * the calculation to determine if the bearing is to the port is expensive, so
	 * cache the result
	 */
	private transient Boolean _cachedPortBearing;

	/**
	 * default constructor, used when we read in from XML
	 */
	public SensorContactWrapper() {
		// create the label
		_theLabel = new TextLabel(new WorldLocation(0, 0, 0), null);

		// by default, objects based on plain wrapper are coloured yellow.
		// but, we use a null colour value to indicate 'use parent color'
		setColor(null);

		setVisible(true);
		setLabelVisible(false);
	}

	/**
	 * deep copy constructor
	 *
	 * @param other
	 */
	public SensorContactWrapper(final SensorContactWrapper other) {
		this(other.getTrackName(), new HiResDate(other.getDTG()), other.getRange(), other.getBearing(),
				other.getAmbiguousBearing(), other.getFrequency(), other.getOrigin(), other.getColor(),
				other.getLabel(), other.getLineStyle(), other.getSensorName());
	}

	public SensorContactWrapper(final String theTrack, final HiResDate theDtg, final WorldDistance range,
			final Double brgDegs, final Double ambigBearingDegs, final Double freq, final WorldLocation origin,
			final Color theColor, final String labelStr, final int theStyle, final String sensorName) {
		this();

		_trackName = theTrack;
		_DTG = theDtg;
		_range = range;

		if (brgDegs != null) {
			_hasBearing = true;
			_bearing = brgDegs;
		} else {
			_hasBearing = false;
			_bearing = Doublet.INVALID_BASE_FREQUENCY;
		}

		// do we have ambiguous bearing data?
		if (ambigBearingDegs != null) {
			_hasAmbiguous = true;
			_bearingAmbig = ambigBearingDegs.doubleValue();
		} else {
			_hasAmbiguous = false;
			_bearingAmbig = Doublet.INVALID_BASE_FREQUENCY;
		}

		// do we have frequency data?
		if (freq != null) {
			_hasFreq = true;
			_freq = freq.doubleValue();
		} else {
			_hasFreq = false;
			_freq = Doublet.INVALID_BASE_FREQUENCY;
		}

		// store the origin, and update the far end if required
		setOrigin(origin);

		// and the gui parameters
		setColor(theColor);
		_myLineStyle = theStyle;
		_theLabel.setLocation(origin);
		_theLabel.setString(labelStr);
		_sensorName = sensorName;
	}

	/**
	 * build a new sensor contact wrapper
	 *
	 * @param trackName
	 * @param dtg
	 * @param rangeYds
	 * @param bearingDegs
	 * @param origin
	 * @param color
	 * @param label
	 * @param style
	 * @param sensorName
	 * @param sensorName
	 */
	public SensorContactWrapper(final String trackName, final HiResDate dtg, final WorldDistance range,
			final Double bearingDegs, final WorldLocation origin, final java.awt.Color color, final String label,
			final int style, final String sensorName) {
		this(trackName, dtg, range, bearingDegs, null, null, origin, color, label, style, sensorName);
	}

	/**
	 * we cache whether the bearing is to Port or Stbd Occasionally we need to clear
	 * this value
	 */
	private void clearCachedPortBearing() {
		_cachedPortBearing = null;
	}

	public final void clearCalculatedOrigin() {
		_calculatedOrigin = null;
	}

	/**
	 * method to reset the colour, so that we take that of our parent
	 */
	@FireExtended
	public final void clearOrigin() {
		setOrigin(null);
	}

	/**
	 * member function to meet requirements of comparable interface *
	 */
	@Override
	public final int compareTo(final Plottable o) {
		final SensorContactWrapper other = (SensorContactWrapper) o;
		if (other == null) {
			return 1;
		}
		if (_DTG == null || other._DTG == null) {
			// items without a DTG go last
			if (_DTG != null) {
				return -1;
			} else if (other._DTG != null) {
				return 1;
			}
			return CreationOrder.compare(this, _creationSeq, other, other._creationSeq);
		}
		int res = 0;
		if (_DTG.lessThan(other._DTG)) {
			res = -1;
		} else if (_DTG.greaterThan(other._DTG)) {
			res = 1;
		} else {
			// same times. Return 0 only for the same object, otherwise make the newer
			// item appear later. This gives a consistent (total) order, so we don't
			// lose items at the same DTG, and we can find them to delete them.
			res = CreationOrder.compare(this, _creationSeq, other, other._creationSeq);
		}

		return res;

	}

	/**
	 * record the bearings and colour, for operations that may be undone
	 *
	 * @return puts them back
	 */
	public Runnable recordState() {
		final double bearing = _bearing;
		final double ambiguous = _bearingAmbig;
		final boolean hasAmbiguous = _hasAmbiguous;
		final Color color = getActualColor();
		return () -> {
			_bearing = bearing;
			_bearingAmbig = ambiguous;
			_hasAmbiguous = hasAmbiguous;
			setColor(color);
			clearCachedPortBearing();
		};
	}

	/**
	 * drop one of our ambiguous bearings
	 *
	 * @param isPort whether to keep the port one
	 * @return false if there's no ownship position at our time, so we can't tell
	 *         which is which. We're left as we were.
	 */
	private final boolean ditchBearing(final boolean isPort) {
		final Boolean toPort = findBearingToPort();
		if (toPort == null) {
			return false;
		}

		// cool, we have a course - we can go for it. remember the bearings
		final double bearing1 = getBearing();
		final double bearing2 = getAmbiguousBearing();

		if (toPort == isPort) {
			setBearing(bearing1);
			setAmbiguousBearing(bearing2);
		} else {
			setBearing(bearing2);
			setAmbiguousBearing(bearing1);
		}

		// aah, we've switched hte bearings, clear the cached port flag
		clearCachedPortBearing();

		// remember we're morally ambiguous
		setHasAmbiguousBearing(false);
		return true;
	}

	/**
	 * method to provide the actual colour value stored in this fix
	 *
	 * @return fix colour, including null if applicable
	 */
	@Override
	public final Color getActualColor() {
		return super.getColor();
	}

	/**
	 * get the ambiguous bearing
	 *
	 * @return the value
	 */
	public final double getAmbiguousBearing() {
		return _bearingAmbig;
	}

	// ///////////////////////////////////////////
	// member methods to meet requirements of Plottable interface
	// ///////////////////////////////////////////

	/**
	 * return the coordinates of the end of hte line
	 */
	private final WorldLocation getAmbiguousFarEnd(final WorldArea outerEnvelope) {
		return (getEnd(outerEnvelope, _bearingAmbig));
	}

	/**
	 * get the bearing (in degrees)
	 */
	public final double getBearing() {
		return _bearing;
	}

	/**
	 * find the data area occupied by this item
	 */
	@Override
	public final WorldArea getBounds() {
		WorldArea res = null;
		final WorldLocation origin = getCalculatedOrigin(null);

		// do we know our origin?
		if (origin != null) {
			// do we know our range?
			if (getRange() != null) {
				res = new WorldArea(getCalculatedOrigin(null), getFarEnd(null));
			} else {
				res = new WorldArea(getCalculatedOrigin(null), getCalculatedOrigin(null));
			}
		}

		// done.
		return res;
	}

	/**
	 * return the coordinates for the start of the line
	 */
	public final WorldLocation getCalculatedOrigin(final WatchableList parent) {
		if ((_calculatedOrigin == null)) {
			if (_absoluteOrigin != null) {
				// note, we don't bother with the offset if we have an absolute origin
				_calculatedOrigin = new WorldLocation(_absoluteOrigin);
			} else {
				final WatchableList theParent = parent != null ? parent : _mySensor.getHost();

				if (theParent != null) {
					// better calculate it ourselves then
					final TrackWrapper parentTrack = (TrackWrapper) theParent;

					// retrieve the origin, according to the array centre mode
					_calculatedOrigin = ArrayOffsetHelper.getArrayCentre(this.getSensor(), _DTG, null, parentTrack);
				}
			}

		}

		return _calculatedOrigin;
	}

	/**
	 * get the colour (or that of our parent, if we don't have one
	 */
	@Override
	public final java.awt.Color getColor() {
		java.awt.Color res = super.getColor();

		// has our colour been set?
		if (res == null) {
			// no, get the colour from our parent
			res = _mySensor.getColor();
		}

		return res;
	}

	/**
	 * get the current course of the watchable (rads)
	 *
	 * @return course in radians
	 */
	@Override
	public final double getCourse() {
		return -1;
	}

	/**
	 * get the current depth of the watchable (m)
	 *
	 * @return depth in metres
	 */
	@Override
	public final double getDepth() {
		return 0;
	}

	/**
	 * getDTG
	 *
	 * @return the returned long
	 */
	@Override
	public final HiResDate getDTG() {
		return _DTG;
	}

	final private WorldLocation getEnd(final WorldArea outerEnvelope, final double bearing) {

		WorldLocation res = null;

		// do we have a calculated origin?
		if (_calculatedOrigin == null) {
			// nope, copy the absolute origin - if we have one
			_calculatedOrigin = _absoluteOrigin;
		}

		// have we found one?
		if (_calculatedOrigin != null) {
			final double rangeToUse;

			// do we have the range?
			if (_range == null) {
				final WorldArea totalArea = new WorldArea(outerEnvelope);
				totalArea.extend(_calculatedOrigin);

				// just use the maximum dimension of the plot
				final double twiceRange = 2 * Math.max(totalArea.getWidth(), totalArea.getHeight());

				// hey, trim it to something that's at least humanly possible
				rangeToUse = Math.min(twiceRange, MAXIMUM_SENSOR_BEARING_RANGE);
			} else {
				rangeToUse = _range.getValueIn(WorldDistance.DEGS);
			}

			// also do the far end
			res = _calculatedOrigin.add(new WorldVector(Conversions.Degs2Rads(bearing), rangeToUse, 0d));

			// just do an idiot check, to ensure it's possible to calculate us
			if (res.getLat() > 89d) {
				res.setLat(89d);
			}

		}

		return res;
	}

	/**
	 * return the coordinates of the end of hte line
	 *
	 * @param dest
	 */
	final public WorldLocation getFarEnd(final WorldArea outerEnvelope) {
		return getEnd(outerEnvelope, _bearing);
	}

	public final double getFrequency() {
		return _freq;
	}

	/**
	 * do we have ambiguous data?
	 *
	 * @return yes/no
	 */
	public final boolean getHasAmbiguousBearing() {
		return _hasAmbiguous;
	}

	/**
	 * do we have ambiguous data?
	 *
	 * @return yes/no
	 */
	public final boolean getHasBearing() {
		return _hasBearing;
	}

	public final boolean getHasFrequency() {
		return _hasFreq;
	}

	/**
	 * getInfo
	 *
	 * @return the returned MWC.GUI.Editable.EditorType
	 */
	@Override
	public final EditorType getInfo() {
		if (_myEditor == null) {
			_myEditor = new SensorContactInfo(this);
		}

		return _myEditor;
	}

	/**
	 * get the label for this data item
	 */
	public final String getLabel() {
		return _theLabel.getString();
	}

	/**
	 * update the location of the label
	 */
	public final Integer getLabelLocation() {
		return _theLabel.getRelativeLocation();
	}

	/**
	 * it this Label item currently visible?
	 */
	public final boolean getLabelVisible() {
		return _showLabel;
	}

	/**
	 * retrieve the line style
	 */
	public final Integer getLineStyle() {
		return _myLineStyle;
	}

	// ////////////////////////////////////////////////////////////
	// methods to support Watchable interface
	// ////////////////////////////////////////////////////////////
	/**
	 * get the current location of the watchable
	 *
	 * @return the location
	 */
	@Override
	public final WorldLocation getLocation() {
		return this.getCalculatedOrigin(null);
	}

	/**
	 * get the data name in multi-line format (for tooltips)
	 *
	 * @return multi-line text label
	 */
	@Override
	public String getMultiLineName() {
		return "Sensor:" + getSensorName() + "\nDTG:" + getName() + "\nTrack:" + getLabel();
	}

	/**
	 * get the name of this entry, using the formatted DTG
	 */
	@Override
	public final String getName() {
		if (_cachedName == null) {
			_cachedName = DebriefFormatDateTime.toStringHiRes(_DTG);
		}
		return _cachedName;
	}

	public final WorldLocation getOrigin() {
		return _absoluteOrigin;
	}

	/**
	 * update the location of the label
	 */
	public final Integer getPutLabelAt() {
		return _theLineLocation;
	}

	/**
	 * get the range (in yards)
	 */
	public final WorldDistance getRange() {
		return _range;
	}
	
	public final WorldDistance getEditableRange() {
		if(getRange() == null) {
			return new WorldDistance(0,WorldDistance.METRES);
		}
		return getRange();
	}
	
	

	public final SensorWrapper getSensor() {
		return _mySensor;
	}

	/**
	 * find the name of the sensor which recorded this contact
	 */
	public final String getSensorName() {
		String res;
		if (_mySensor != null) {
			res = _mySensor.getName();
		} else {
			res = _sensorName;
		}
		return res;
	}

	/**
	 * get the current speed of the watchable (kts)
	 *
	 * @return speed in knots
	 */
	@Override
	public final double getSpeed() {
		return -1;
	}

	/**
	 * find out the time of this watchable
	 */
	@Override
	public final HiResDate getTime() {
		return this.getDTG();
	}

	/**
	 * getTrackName
	 *
	 * @return the returned String
	 */
	public final String getTrackName() {
		return _trackName;
	}

	/**
	 * whether there is any edit information for this item this is a convenience
	 * function to save creating the EditorType data first
	 *
	 * @return yes/no
	 */
	@Override
	public final boolean hasEditor() {
		return true;
	}

	public final boolean isBearingToPort() {
		return Boolean.TRUE.equals(findBearingToPort());
	}

	/**
	 * find which side our first bearing is on
	 *
	 * @return null if ownship doesn't have a position at our time
	 */
	private Boolean findBearingToPort() {
		if (_cachedPortBearing == null) {
			// get the origin
			final Watchable[] list = _mySensor._myHost.getNearestTo(_DTG, false);
			Watchable wa = null;
			if (list != null && list.length > 0) {
				wa = list[0];
			}

			// did we find it?
			if (wa != null) {
				// find out current course
				final double course = Conversions.Rads2Degs(wa.getCourse());

				// cool, we have a course - we can go for it. remember the bearings
				final double bearing1 = getBearing();

				// is the first bearing our one?
				final double relB = relBearing(course, bearing1);

				_cachedPortBearing = relB < 0;
			}
		}
		return _cachedPortBearing;
	}

	/**
	 * @return false if we were left alone, since ownship has no position at our
	 *         time
	 */
	public final boolean keepPortBearing() {
		return ditchBearing(true);
	}

	/**
	 * @return false if we were left alone, since ownship has no position at our
	 *         time
	 */
	public final boolean keepStarboardBearing() {
		return ditchBearing(false);
	}

	/**
	 * paint this object to the specified canvas
	 */
	@Override
	public final void paint(final CanvasType dest) {
		// DUFF METHOD TO MEET INTERFACE REQUIREMENTS
	}

	/**
	 * paint this object to the specified canvas
	 *
	 * @param track       the parent list (from which we calculate origins if
	 *                    required)
	 * @param dest        where we're painting it to
	 * @param keep_simple whether to allow a change in line style
	 */
	@Override
	public final void paint(final WatchableList track, final CanvasType dest, final boolean keep_simple,
			final int alpha) {
		if (!getVisible()) {
			return;
		}

		// do we know our track?
		if (track == null) {
			Trace.trace("failed to find track for sensor data:" + this.getLabel());
			return;
		}

		// check that the parent track is visible at this time
		if (track instanceof LightweightTrackWrapper) {
			final LightweightTrackWrapper tw = (LightweightTrackWrapper) track;
			if (!tw.isVisibleAt(this.getDTG())) {
				return;
			}
		}

		// do we need an origin
		final WorldLocation origin = getCalculatedOrigin(track);

		// check we've managed to determine an origin
		if (origin != null) {

			// ok, we have the start - convert it to a point
			final Point screen = dest.toScreen(origin);

			// handle unable to gen screen coords (if off visible area)
			if (screen == null)
				return;

			final Point pt = new Point(screen);

			// check we have at least a bearing
			if (this.getHasBearing()) {

				// see if we have ambiguous data
				final boolean hasAmbig = !Double.isNaN(_bearingAmbig);

				// and convert to screen coords
				final WorldLocation theFarEnd = getFarEnd(dest.getProjection().getDataArea());
				final Point farEnd = dest.toScreen(theFarEnd);

				final Color baseColor = getColor();

				final Color bearingOneColor;
				final Color bearingTwoColor;
				if (hasAmbig && getHasAmbiguousBearing()) {
					if (isBearingToPort()) {
						bearingOneColor = baseColor;
						bearingTwoColor = baseColor.darker();
					} else {
						bearingOneColor = baseColor.darker();
						bearingTwoColor = baseColor;
					}
				} else {
					bearingOneColor = baseColor;
					bearingTwoColor = null;
				}

				// set the colour
				dest.setColor(bearingOneColor);

				// only use line styles if we are allowed to (it is a particular problem
				// when in snail mode)
				if (!keep_simple) {
					// set the line style
					dest.setLineStyle(_myLineStyle);
				}

				// draw the line
				if (farEnd != null) {
					if (dest instanceof ExtendedCanvasType) {
						final ExtendedCanvasType ex = (ExtendedCanvasType) dest;
						ex.drawLine(pt.x, pt.y, farEnd.x, farEnd.y, alpha);
					} else {
						dest.drawLine(pt.x, pt.y, farEnd.x, farEnd.y);
					}
				}

				// do we have an ambiguous bearing?
				if (hasAmbig && this.getHasAmbiguousBearing()) {
					dest.setColor(bearingTwoColor);

					final WorldLocation theOtherFarEnd = getAmbiguousFarEnd(dest.getProjection().getDataArea());

					final Point otherFarEnd = dest.toScreen(theOtherFarEnd);

					if (dest instanceof ExtendedCanvasType) {
						final ExtendedCanvasType ex = (ExtendedCanvasType) dest;
						ex.drawLine(pt.x, pt.y, otherFarEnd.x, otherFarEnd.y, alpha);
					} else {
						dest.drawLine(pt.x, pt.y, otherFarEnd.x, otherFarEnd.y);
					}
				}

				// only plot the label if we don't want it simple
				if (!keep_simple && getLabelVisible()) {
					// restore the solid line style, for the next poor bugger
					dest.setLineStyle(CanvasType.SOLID);

					// now draw the label
					WorldLocation labelPos = null;

					// sort out where to plot it
					if (_theLineLocation == LineLocationPropertyEditor.START) {
						// use the start
						labelPos = origin;
					} else if (_theLineLocation == LineLocationPropertyEditor.END) {
						// put it at the end
						labelPos = theFarEnd;
					} else if (_theLineLocation == LineLocationPropertyEditor.MIDDLE) {
						// calculate the centre point
						final WorldArea tmpArea = new WorldArea(origin, theFarEnd);
						labelPos = tmpArea.getCentre();
					}

					// update it's location
					_theLabel.setLocation(labelPos);
					_theLabel.setColor(getColor());
					_theLabel.paint(dest);

				}
				// restore the solid line style, for the next poor bugger
				dest.setLineStyle(CanvasType.SOLID);
			}
		}
	}

	/**
	 * how far away are we from this point? or return null if it can't be calculated
	 */
	@Override
	public final double rangeFrom(final WorldLocation other) {
		// return the distance from each end
		double res = Plottable.INVALID_RANGE;

		if (getVisible()) {
			// an outer area we create for when the sensor data doesn't have range
			// attribute
			WorldArea outerEnvelope = null;

			// get the range from the origin

			// find our origin
			final WorldLocation theOrigin = getCalculatedOrigin(null);

			// did we manage it?
			if (theOrigin == null) {
				// nope, poss because we don't have a position for this time
				return INVALID_RANGE;
			} else {
				res = theOrigin.rangeFrom(other);
			}

			// create a monster world area - so we can extend the line
			outerEnvelope = new WorldArea(_calculatedOrigin, _calculatedOrigin);
			outerEnvelope.grow(1, 0);

			// we can only do the far end if we have the range of the sensor contact
			final WorldLocation farEnd = getFarEnd(outerEnvelope);

			// and get the range from the far end
			if (farEnd != null) {
				res = Math.min(res, farEnd.rangeFrom(other));
			}

			// lastly determine the range from the nearest point on the track
			if ((_calculatedOrigin != null) && (farEnd != null)) {
				final WorldDistance dist = other.rangeFrom(_calculatedOrigin, farEnd);
				res = Math.min(res, dist.getValueIn(WorldDistance.DEGS));
			}

			// we should also do this for an ambiguous cut
			if (getHasAmbiguousBearing()) {
				// we can only do the far end if we have the range of the sensor contact
				final WorldLocation farEndAmbig = getAmbiguousFarEnd(outerEnvelope);

				// and get the range from the far end
				if (farEndAmbig != null) {
					res = Math.min(res, farEndAmbig.rangeFrom(other));
				}

				// lastly determine the range from the nearest point on the track
				if ((_calculatedOrigin != null) && (farEndAmbig != null)) {
					final WorldDistance dist = other.rangeFrom(_calculatedOrigin, farEndAmbig);
					res = Math.min(res, dist.getValueIn(WorldDistance.DEGS));
				}
			}
		}

		return res;
	}

	/**
	 * method to reset the colour, so that we take that of our parent
	 */
	@FireReformatted
	public final void resetColor() {
		setColor(null);
	}

	public final void setAmbiguousBearing(final double valDegs) {
		_bearingAmbig = valDegs;

		// also clear the cached value
		clearCachedPortBearing();
	}

	/**
	 * set the bearing (in degrees)
	 */
	public final void setBearing(final double degs) {
		_bearing = degs;
		_hasBearing = true;

		// also clear the cached value
		clearCachedPortBearing();
	}

	/**
	 * set the time
	 */
	@Override
	public final void setDTG(final HiResDate val) {
		_DTG = val;

		// also clear the cached name
		_cachedName = null;
	}

	public final void setFrequency(final double val) {
		_freq = val;
	}

	public final void setHasAmbiguousBearing(final boolean val) {
		// just double-check that we have some ambiguous data
		if (val && Double.isNaN(_bearingAmbig)) {
			// ignore the call, we don't have an ambig
			// bearing anyway
			Application.logError2(ToolParent.WARNING, "User tried to set un-ambig bearing as ambiguous, ignoring",
					null);
		} else {
			_hasAmbiguous = val;

			// and clear the cached value
			clearCachedPortBearing();
		}
	}

	public final void setHasBearing(final boolean val) {
		_hasBearing = val;
	}

	public final void setHasFrequency(final boolean val) {
		_hasFreq = val;
	}

	/**
	 * set the label for this data item
	 */
	public final void setLabel(final String val) {
		_theLabel.setString(val);
	}

	/**
	 * return the location of the label
	 */
	public final void setLabelLocation(final Integer loc) {
		_theLabel.setRelativeLocation(loc);
	}

	/**
	 * set the Label visibility
	 */
	public final void setLabelVisible(final boolean val) {
		_showLabel = val;
	}

	/**
	 * update the line style
	 */
	public final void setLineStyle(final Integer style) {
		_myLineStyle = style.intValue();
	}

	@Override
	public void setName(final String name) {
		setLabel(name);
	}

	/**
	 * set the origin for this object
	 */
	public final void setOrigin(final WorldLocation val) {
		_absoluteOrigin = val;
	}

	/**
	 * return the location of the label
	 */
	public final void setPutLabelAt(final Integer loc) {
		_theLineLocation = loc.intValue();
	}

	/**
	 * set the range (in yards)
	 */
	public final void setRange(final WorldDistance dist) {
		_range = dist;
	}
	
	/**
	 * set the range (in yards)
	 */
	public final void setEditableRange(final WorldDistance dist) {
		if(dist.getValueIn(WorldDistance.METRES)==0) {
			setRange(null);
		}
		else {
			setRange(dist);
		}
	}

	/**
	 * inform us of our sensor
	 */
	public final void setSensor(final SensorWrapper sensor) {
		_mySensor = sensor;
	}

	/**
	 * toString
	 *
	 * @return the returned String
	 */
	@Override
	public final String toString() {
		return getName();
	}
}
