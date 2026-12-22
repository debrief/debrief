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
import java.awt.Font;
import java.awt.Point;
import java.beans.BeanInfo;
import java.beans.IntrospectionException;
import java.beans.MethodDescriptor;
import java.beans.PropertyDescriptor;
import java.util.Enumeration;
import java.util.Vector;

import Debrief.Wrappers.Track.CoreTMASegment;
import Debrief.Wrappers.Track.TrackSegment;
import MWC.GUI.CanPlotFaded;
import MWC.GUI.CanvasType;
import MWC.GUI.CreateEditorForParent;
import MWC.GUI.Defaults;
import MWC.GUI.Editable;
import MWC.GUI.FireReformatted;
import MWC.GUI.Griddable;
import MWC.GUI.PlainWrapper;
import MWC.GUI.Plottable;
import MWC.GUI.TimeStampedDataItem;
import MWC.GUI.Properties.LocationPropertyEditor;
import MWC.GUI.Properties.MyDateFormatPropertyEditor;
import MWC.GUI.Properties.NullableLocationPropertyEditor;
import MWC.GUI.Shapes.Symbols.SymbolScalePropertyEditor;
import MWC.GUI.Tools.SubjectAction;
import MWC.GenericData.HiResDate;
import MWC.GenericData.Watchable;
import MWC.GenericData.WatchableList;
import MWC.GenericData.WorldArea;
import MWC.GenericData.WorldLocation;
import MWC.TacticalData.Fix;
import MWC.Utilities.TextFormatting.FormatRNDateTime;
import MWC.Utilities.TextFormatting.GMTDateFormat;
import MWC.Utilities.TextFormatting.GeneralFormat;

/**
 * The fix wrapper has the responsibility for the GUI and data aspects of the
 * fix, tying the two together.
 */
public class FixWrapper extends PlainWrapper implements Watchable, CanvasType.MultiLineTooltipProvider,
		TimeStampedDataItem, CreateEditorForParent, CanPlotFaded {

	static class CantDoIt implements SubjectAction {
		private final String _reason;

		protected CantDoIt(final String reason) {
			_reason = reason;
		}

		@Override
		public boolean doFireExtended() {
			return false;
		}

		@Override
		public void execute(final Editable subject) {
			throw new IllegalArgumentException("Can't call this method, it's disabled");
		}

		@Override
		public boolean isEnabled() {
			return false;
		}

		@Override
		public boolean isRedoable() {
			return false;
		}

		@Override
		public boolean isUndoable() {
			return false;
		}

		@Override
		public String toString() {
			return _reason;
		}

		@Override
		public void undo(final Editable subject) {
			throw new IllegalArgumentException("Can't undo this method, it's disabled");
		}
	}
	// //////////////////////////////////////
	// member variables
	// //////////////////////////////////////

	// ////////////////////////////////////////////////////
	// bean info for this class
	// ///////////////////////////////////////////////////
	public final class fixInfo extends Griddable {

		public fixInfo(final FixWrapper data, final String theName, final String trackName) {
			super(data, theName, trackName + ":" + theName);
		}

		@Override
		public final BeanInfo[] getAdditionalBeanInfo() {
			// final BeanInfo[] res =
			// {getTrackWrapper().getInfo()};
			// return res;
			// Hey: let's not return the parent track. The parent track is accessible via
			// it's own menu entry
			return null;
		}

		@Override
		public final String getDisplayName() {
			return getTrackWrapper().getName() + ":" + super.getName();
		}

		@Override
		public PropertyDescriptor[] getGriddablePropertyDescriptors() {
			try {
				if (_griddableDescriptors == null) {
					_griddableDescriptors = new PropertyDescriptor[] { prop("Label", "the label for this data item"),
							prop("Depth", "depth of this position"),
							prop("Visible", "whether this position is visible"),
							displayProp("FixLocation", "Fix location", "the location for this position", OPTIONAL),
							displayProp("CourseDegs", "Course(degs)", "current course of this platform (degs)",
									SPATIAL),
							prop("Speed", "current speed of this vehicle", SPATIAL) };
				}
				return _griddableDescriptors;
			} catch (final IntrospectionException e) {
				return super.getPropertyDescriptors();
			}
		}

		@Override
		public final MethodDescriptor[] getMethodDescriptors() {
			if (_methodDescriptors == null) {
				final Class<FixWrapper> c = FixWrapper.class;
				_methodDescriptors = new MethodDescriptor[] { method(c, "resetColor", null, "Reset Color"),
						method(c, "resetName", null, "Reset Label"),
						method(c, "resetLabelLocation", null, "Reset Label Loc"),
						method(c, "exportThis", null, "Export Shape") };
			}
			return _methodDescriptors;
		}

		@Override
		public NonBeanPropertyDescriptor[] getNonBeanGriddableDescriptors() {
			// don't worry - we provide the bean-based model
			return null;
		}

		@Override
		public final PropertyDescriptor[] getPropertyDescriptors() {
			PropertyDescriptor[] res;
			try {
				if (_coreDescriptors == null) {
					_coreDescriptors = new PropertyDescriptor[] {
							displayExpertLongProp("SymbolScale", "Symbol scale", "the scale of the symbol", FORMAT,
									SymbolScalePropertyEditor.class),
							displayProp("SymbolShowing", "Symbol showing", "whether the symbol is showing", VISIBILITY),
							displayProp("ArrowShowing", "Arrow showing", "whether the arrow is showing", VISIBILITY),
							displayProp("LineShowing", "Line showing",
									"whether the to join this position it's predecessor", VISIBILITY),
							displayProp("DateTimeGroup", "DateTime group", "the DTG for the fix"),
							prop("Color", "the position color", FORMAT), prop("Label", "the position label", FORMAT),
							prop("Font", "the label font", FORMAT),
							displayProp("FixLocation", "Fix location", "the location of the fix", SPATIAL),
							prop("Visible", "whether the whole fix is visible", VISIBILITY),
							displayExpertProp("Comment", "Comment", "Comment for this entry", OPTIONAL),
							displayProp("LabelShowing", "Label showing", "whether the label is showing", VISIBILITY),
							displayLongProp("LabelFormat", "Label format",
									"the time format of the label, or N/A to leave as-is",
									MyDateFormatPropertyEditor.class, FORMAT),
							displayLongProp("LabelLocation", "Label location", "the label location",
									LocationPropertyEditor.class, FORMAT) };
				}

				// do we have a comment?
				final FixWrapper fix = (FixWrapper) this.getData();
				if (fix.getComment() != null) {
					// ok
					// yes = better create height/width editors
					final PropertyDescriptor[] coreDescriptorsWithComment = new PropertyDescriptor[_coreDescriptors.length
							+ 1];
					System.arraycopy(_coreDescriptors, 0, coreDescriptorsWithComment, 1, _coreDescriptors.length);
					coreDescriptorsWithComment[0] = displayProp("CommentShowing", "Comment showing",
							"whether the comment is showing", VISIBILITY);
					res = coreDescriptorsWithComment;
				} else {
					res = _coreDescriptors;
				}
			} catch (final IntrospectionException e) {
				_coreDescriptors = super.getPropertyDescriptors();
				res = _coreDescriptors;
			}

			return res;
		}

		@Override
		public final SubjectAction[] getUndoableActions() {
			// NOTE: we aren't cacheing these, since they're unique
			// to each instance.

			final FixWrapper fw = (FixWrapper) getData();
			final String lbl = fw.getLabel();

			final SubjectAction beforeA;
			final SubjectAction afterA;

			final TrackSegment parent = fw.getSegment();

			if (parent == null) {
				// note: lightweight tracks may not have segment parent
				return null;
			} else {
				// find our index
				int ctr = 0;
				final Enumeration<Editable> numer = parent.elements();
				final int len = parent.size();
				while (numer.hasMoreElements()) {
					final FixWrapper thisF = (FixWrapper) numer.nextElement();
					if (thisF.equals(fw)) {
						break;
					}
					ctr++;
				}

				final String beforeLabel = "Split track before " + lbl;
				final SplitTrack goodBefore = new SplitTrack(true, beforeLabel);
				final String afterLabel = "Split track after " + lbl;
				final SplitTrack goodAfter = new SplitTrack(false, afterLabel);

				if (ctr == 0) {
					beforeA = new CantDoIt(beforeLabel + " - invalid");
					afterA = new CantDoIt(afterLabel + " - can't create one-point leg");
				} else if (ctr == 1) {
					beforeA = new CantDoIt(beforeLabel + " - can't create one-point leg");
					afterA = goodAfter;

				} else if (ctr == len - 2) {
					beforeA = goodBefore;
					afterA = new CantDoIt(afterLabel + " - can't create one-point leg");
				} else if (ctr == len - 1) {
					beforeA = new CantDoIt(beforeLabel + " - can't create one-point leg");
					afterA = new CantDoIt(afterLabel + " - invalid");
				} else {
					beforeA = goodBefore;
					afterA = goodAfter;
				}

				final SubjectAction[] res = new SubjectAction[] { beforeA, afterA };
				return res;
			}
		}
	}

	// //////////////////////////////////////////////////////////////
	// and a class representing interpolated fixes
	// //////////////////////////////////////////////////////////////
	private static class InterpolatedFixWrapper extends FixWrapper implements PlainWrapper.InterpolatedData {

		/**
		 *
		 */
		private static final long serialVersionUID = 1L;

		/**
		 * constructor - just pass the child fix back to the parent
		 *
		 * @param fixData
		 */
		public InterpolatedFixWrapper(final Fix fixData) {
			super(fixData);
		}

	}

	private static class SplitTrack implements SubjectAction {
		private final boolean _splitBefore;
		private final String _title;
		private Vector<TrackSegment> _splitSections;

		/**
		 * create an instance of this operation
		 *
		 * @param keepPort whether to keep the port removal
		 * @param title    what to call ourselves
		 */
		public SplitTrack(final boolean splitBefore, final String title) {
			_splitBefore = splitBefore;
			_title = title;
		}

		@Override
		public boolean doFireExtended() {
			return true;
		}

		@Override
		public void execute(final Editable subject) {
			final FixWrapper fix = (FixWrapper) subject;
			final WatchableList parent = fix.getTrackWrapper();
			if (parent instanceof TrackWrapper) {
				final TrackWrapper track = (TrackWrapper) parent;
				_splitSections = track.splitTrack(fix, _splitBefore);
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
			final FixWrapper fix = (FixWrapper) subject;
			final WatchableList parent = fix.getTrackWrapper();
			if (parent instanceof TrackWrapper) {
				final TrackWrapper track = (TrackWrapper) parent;
				if (_splitSections != null) {
					track.combineSections(_splitSections);
				}
			}
		}

	}

	public static final String INTERPOLATED_FIX = "INTERPOLATED";
	/**
	 * sort out the version id (recommended to serialisable bits)
	 */
	private static final long serialVersionUID = 1L;

	/**
	 * take a static reference for the list of property descriptors for this object,
	 * since we repeatedly retrieve them (each time we do a property edit), yet they
	 * are identical across all objects of this type
	 */
	private static PropertyDescriptor[] _coreDescriptors;

	private static PropertyDescriptor[] _griddableDescriptors;

	private static MethodDescriptor[] _methodDescriptors;

	/**
	 * put a course (in radians) into the range 0 to 2 PI
	 */
	static double normaliseCourse(final double course) {
		final double twoPi = 2 * Math.PI;
		final double res = course % twoPi;
		return res < 0 ? res + twoPi : res;
	}

	/**
	 * the smallest signed turn (in radians, -PI to PI) from one course to
	 * another
	 */
	static double shortestTurn(final double from, final double to) {
		double res = normaliseCourse(to) - normaliseCourse(from);
		if (res > Math.PI) {
			res -= 2 * Math.PI;
		} else if (res < -Math.PI) {
			res += 2 * Math.PI;
		}
		return res;
	}

	/**
	 * produce an interpolated fix between the two supplied ones
	 *
	 */
	static public FixWrapper interpolateFix(final Watchable previous, final Watchable next, final HiResDate dtg) {
		FixWrapper res = null;

		// and the time different?
		final long timeDiffMicros = next.getTime().getMicros() - previous.getTime().getMicros();

		// through what proportion are we travelling?
		final long thisDelta = dtg.getMicros() - previous.getTime().getMicros();

		// sort out the proportion
		final double proportion = (double) thisDelta / (double) timeDiffMicros;

		// LOCATION

		// do the calcs
		double dLat = next.getLocation().getLat() - previous.getLocation().getLat();
		double dLong = next.getLocation().getLong() - previous.getLocation().getLong();
		double dDepth = next.getLocation().getDepth() - previous.getLocation().getDepth();

		// SPECIAL HANDLING FOR COURSE - take the shortest way round, so that
		// 359 to 1 or 180 to -180 doesn't swing through the whole compass (#1408)
		final double dCourse = shortestTurn(previous.getCourse(), next.getCourse());

		double dSpeed = next.getSpeed() - previous.getSpeed();

		// sort out the proportions
		dLat *= proportion;
		dLong *= proportion;
		dDepth *= proportion;
		dSpeed *= proportion;

		// and apply it (for both range and depth)
		// WorldVector newSep = new WorldVector(sep.getBearing(), sep.getRange()
		// *
		// proportion, sep.getDepth() * proportion);

		// cool, sort out the new location
		final WorldLocation newLoc = new WorldLocation(previous.getLocation().getLat() + dLat,
				previous.getLocation().getLong() + dLong, previous.getDepth() + dDepth);

		// COURSE + SPEED
		// calculate the course and speed as being the MLA of the unit
		final double newCourse = normaliseCourse(previous.getCourse() + dCourse * proportion);
		final double newSpeed = previous.getSpeed() + dSpeed;

		final Fix tmpFix = new Fix(dtg, newLoc, newCourse, MWC.Algorithms.Conversions.Kts2Yps(newSpeed));

		res = new InterpolatedFixWrapper(tmpFix);
		if (previous instanceof FixWrapper) {
			final FixWrapper prev = (FixWrapper) previous;
			res.setTrackWrapper(prev.getTrackWrapper());
		}

		// don't forget to indicate it's interpolated
		res.setLabel(INTERPOLATED_FIX);

		return res;
	}


	/**
	 * intelligently locate the text label. Note, this isn't exactly according to
	 * the quadrants, since we know the label is wider than it is tall, so it's
	 * suitable for courses that are more horizontal than vertical
	 *
	 * @param courseRads the current course (Rads)
	 * @return the label orientation to use
	 */
	static int orientationFor(final double courseRads) {
		final int res;

		double degs = Math.toDegrees(courseRads);

		// put it in the correct domain
		while (degs < 0) {
			degs += 360;
		}
		while (degs > 360) {
			degs -= 360;
		}

		// ok, now decide the quadrant
		if (degs >= 295 || degs <= 65) {
			res = LocationPropertyEditor.LEFT;
		} else if (degs <= 115) {
			res = LocationPropertyEditor.TOP;
		} else if (degs <= 245) {
			res = LocationPropertyEditor.RIGHT;
		} else {
			res = LocationPropertyEditor.BOTTOM;
		}

		return res;
	}

	/**
	 * the tactical data item we are storing
	 */
	private Fix _theFix;

	/**
	 * the label describing this fix
	 */
	private MWC.GUI.Shapes.TextLabel _theLabel;

	/**
	 * the comment describing this fix
	 */
	private MWC.GUI.Shapes.TextLabel _theCommentBox;

	/**
	 * the symbol representing the center of the fix
	 */
	private LocationWrapper _theLocationWrapper;

	/**
	 * flag for whether to show the label
	 */
	private boolean _showLabel;

	/**
	 * flag for whether to show the comment
	 *
	 */
	private boolean _showComment;

	/**
	 * the font to draw this track in.
	 */
	private Font _theFont;

	/**
	 * whether the location symbol is drawn
	 */
	private boolean _showSymbol = false;

	/**
	 * whether the arrow symbol is drawn
	 */
	private boolean _showArrow = false;
	/**
	 * the area covered by this fix
	 */
	private transient WorldArea _myArea;
	/**
	 * a single instance of our editor type - which can be listened to by multiple
	 * listeners
	 */
	transient private Editable.EditorType _myEditor = null;

	/**
	 * the current format we're using
	 *
	 */
	private String _theFormat = MyDateFormatPropertyEditor.getTagList()[0];

	/**
	 * whether to connect this fix to the previous one.
	 *
	 */
	private boolean _lineShowing = true;

	/**
	 * the style of the line from this fix to the next one, or null to use the
	 * track's style (#4463)
	 */
	private Integer _lineStyle;

	// //////////////////////////////////////
	// member functions
	// //////////////////////////////////////

	/**
	 * whether a user label was supplied. if it wasn't, we allow the reset labels to
	 * run
	 *
	 */
	private boolean _userLabelSupplied = false;

	/**
	 * the segment we're inside
	 *
	 */
	private TrackSegment _parentSegment;

	/**
	 * the track we are a part of (note, we're making it static so that when we
	 * serialise it we don't store a full copy of the parent track and all it's
	 * other fixes. We don't need to store it since it gets set when we add it to a
	 * new parent layer
	 */
	private transient WatchableList _trackWrapper;

	public FixWrapper(final Fix theFix) {
		// store the fix
		_theFix = theFix;
		// create the symbol
		_theLocationWrapper = new LocationWrapper(_theFix.getLocation());
		// create the label
		_theLabel = new MWC.GUI.Shapes.TextLabel(_theFix.getLocation(), "");

		// move the label around a bit
		_theLabel.setFixedOffset(new java.awt.Dimension(4, 4));

		_theCommentBox = new MWC.GUI.Shapes.TextLabel(_theFix.getLocation(), "");

		// move the label around a bit
		_theCommentBox.setFixedOffset(new java.awt.Dimension(4, 4));
		_theCommentBox.setRelativeLocation(NullableLocationPropertyEditor.AUTO);

		// orient the label according to the current heading
		resetLabelLocation();

		// hide the name, by default
		_showLabel = Boolean.FALSE;
		_showComment = Boolean.FALSE;

		// declare a duff track
		setTrackWrapper(null);
		// start us off with a nice font
		setFont(Defaults.getFont());
		// whether to show symbol
		_showSymbol = false;

		// reset the colour
		setColorQuiet(null);

		// check that/if we have an area for this fix
		final WorldLocation wl = theFix.getLocation();
		if (wl != null) {
			// store the area
			_myArea = new WorldArea(wl, wl);
		}

	}

	/**
	 * instruct this object to clear itself out, ready for ditching
	 *
	 */
	@Override
	public final void closeMe() {
		// do the parent
		super.closeMe();

		// forget the track
		setTrackWrapper(null);
		_theLocationWrapper = null;
		_theFix = null;
		_myEditor = null;
		_myArea = null;
		_theLabel = null;
		_theCommentBox = null;
		setFont(null);
		_showLabel = false;

	}

	/**
	 * meet the requirements of the comparable interface
	 *
	 */
	@Override
	public final int compareTo(final Plottable o) {
		int res = 0;

		if (o instanceof FixWrapper) {
			final FixWrapper f = (FixWrapper) o;

			// cool, use our HiResDate comparator
			res = getTime().compareTo(f.getTime());

		} else {
			// just put it first
			res = 1;
		}

		return res;
	}

	public void fireUpdateIfDR_Track() {
		// if we're in a DR track, then
		// changing our time will actually change our location
		final TrackSegment parent = this.getSegment();
		if (parent != null && parent.getPlotRelative()) {
			parent.firePropertyChange(CoreTMASegment.ADJUSTED, null, this);
		}
	}

	/**
	 * method to provide the actual colour value stored in this fix
	 *
	 * @return fix colour, including null if applicable
	 */
	public final Color getActualColor() {
		// take the colour from the parent class, not from this one
		// - this is mostly because when we do a save, we want to
		// correctly reflect that this instance may take it's
		// colour from the track - meaning it's storing a null value
		return super.getColor();
	}

	public final boolean getArrowShowing() {
		return _showArrow;
	}

	@Override
	public final WorldArea getBounds() {
		// check that our bounds have been defined
		if (_myArea == null) {
			_myArea = new WorldArea(this.getLocation(), this.getLocation());
		}

		// get the bounds from the data object (or its location object)
		return _myArea;
	}

	/**
	 * method to return the "sanitised" colour value stored in this fix, that-is if
	 * it is null, the colour of the track is returned
	 *
	 * @return the colour of this fix, or the track if null
	 */
	@Override
	public final Color getColor() {
		Color res = Color.RED;
		if (super.getColor() == null) {
			if (_trackWrapper != null) {
				res = _trackWrapper.getColor();
			}
		} else {
			res = super.getColor();
		}

		return res;
	}

	public final boolean getCommentShowing() {
		return _showComment;
	}

	/**
	 * return the course (in radians)
	 */
	@Override
	public final double getCourse() {
		return _theFix.getCourse();
	}

	/**
	 * return the course (in radians)
	 */
	public final double getCourseDegs() {
		return MWC.Algorithms.Conversions.Rads2Degs(_theFix.getCourse());
	}

	public final HiResDate getDateTimeGroup() {
		return _theFix.getTime();
	}

	/**
	 * return the depth (in metres)
	 */
	@Override
	public final double getDepth() {
		return _theFix.getLocation().getDepth();
	}

	@Override
	public HiResDate getDTG() {
		return _theFix.getTime();
	}

	public final Fix getFix() {
		return _theFix;
	}

	/**
	 * return the current location of the fix (as a world location). Keep this
	 * method, since it's used from the fix property editors
	 */
	public final WorldLocation getFixLocation() {
		return _theFix.getLocation();
	}

	public final Font getFont() {
		return _theFont;
	}

	/**
	 * get the editing information for this type
	 */
	@Override
	public final Editable.EditorType getInfo() {
		String trkName = "Track unset";

		if (_trackWrapper != null) {
			trkName = _trackWrapper.getName();
		}

		if (_myEditor == null) {
			_myEditor = new fixInfo(this, this.getName(), trkName);
		}

		return _myEditor;
	}

	public final String getLabel() {
		return _theLabel.getString();
	}

	public final String getLabelFormat() {
		return _theFormat;
		/**
		 * note, we return null, not the "N/A" value, so that none of the values in the
		 * tag list are designated as "current value"
		 */
	}

	public final Integer getLabelLocation() {
		return _theLabel.getRelativeLocation();
	}

	public final boolean getLabelShowing() {
		return _showLabel;
	}

	public boolean getLineShowing() {
		return _lineShowing;
	}

	/**
	 * the style of the line from this fix to the next one
	 *
	 * @return the style (see CanvasType), or null to use the track's style
	 */
	public Integer getLineStyle() {
		return _lineStyle;
	}

	// ////////////////////////////////////////////////////
	// watchable (tote) information for this class
	// ///////////////////////////////////////////////////
	@Override
	public final WorldLocation getLocation() {
		return _theFix.getLocation();
	}

	@Override
	public String getMultiLineName() {
		return "<u>" + _trackWrapper.getName() + ":" + getName() + "</u>\n"
				+ GeneralFormat.formatStatus(MWC.Algorithms.Conversions.Rads2Degs(_theFix.getCourse()), getSpeed(),
						_theFix.getLocation().getDepth());
	}

	@Override
	public String getName() {
		return getLabel();
	}

	@Override
	public Editable getParent() {
		return getTrackWrapper();
	}

	public TrackSegment getSegment() {
		return _parentSegment;
	}

	/**
	 * return the speed (in knots)
	 */
	@Override
	public final double getSpeed() {
		return MWC.Algorithms.Conversions.Yps2Kts(_theFix.getSpeed());
	}

	/**
	 * method to get the size of the symbol plotted
	 */
	public final Double getSymbolScale() {
		return _theLocationWrapper.getSymbolScale();
	}

	public final boolean getSymbolShowing() {
		return _showSymbol;
	}

	/**
	 * return the time of the fix (as long)
	 */
	@Override
	public final HiResDate getTime() {
		if (_theFix != null) {
			return _theFix.getTime();
		}
		return HiResDate.NULL_DATE;
	}

	public final WatchableList getTrackWrapper() {
		return _trackWrapper;
	}

	/**
	 * indicate that the user has supplied a label for this position fix
	 *
	 * @return whether a user label was supplied
	 */
	public boolean getUserLabelSupplied() {
		return _userLabelSupplied;

	}

	@Override
	public final boolean hasEditor() {
		return true;
	}

	/**
	 * whether this fix has been interpolated
	 *
	 * @return
	 */
	public boolean isInterpolated() {
		return this instanceof FixWrapper.InterpolatedFixWrapper;
	}

	@Override
	public final void paint(final CanvasType dest) {
		/**
		 * control of the painting functionality has been passed back to the Track
		 * object
		 */
	}

	/**
	 * paint the label using the current settings.
	 *
	 * @param dest the destination to paint to
	 */
	public void paintLabel(final CanvasType dest, final Color theCol) {
		// now draw the label
		if (getLabelShowing()) {
			_theLabel.setColor(theCol);
			_theLabel.paint(dest);
		}

		if (getCommentShowing() && _theCommentBox != null) {
			_theCommentBox.setColor(theCol);
			_theCommentBox.paint(dest);
		}
	}

	/**
	 * paint this shape
	 *
	 * @param dest
	 * @param centre
	 */
	@Override
	public void paintMe(final CanvasType dest, final WorldLocation centre, final Color theColor) {
		if (!getLabelShowing() && !getArrowShowing() && !getSymbolShowing() && !getCommentShowing()) {
			// ok, they're all off. ignore
			return;
		}

		// take a copy of the color
		final Color safeColor = getColor();

		// use the provided color
		_theLocationWrapper.setColor(theColor);
		_theLabel.setColor(theColor);

		// // check the color of the location wrapper
		// final Color locCol = _theLocationWrapper.getColor();
		// if (locCol != getColor())
		// {
		// _theLocationWrapper.setColor(getColor());
		// }

		if (getSymbolShowing() && !getArrowShowing()) {
			// see if the symbol should be shaded (if the lable is showing)
			_theLocationWrapper.setFillSymbol(getLabelShowing());

			// override it's location
			_theLocationWrapper.setLocation(centre);

			// first draw the location (by calling the parenet
			_theLocationWrapper.paint(dest);
		}

		if (getArrowShowing()) {
			// ok, have a go at drawing an arrow...
			final double direction = (this.getFix().getCourse() + Math.PI / 2);

			final double theScale = _theLocationWrapper.getSymbolScale();

			// derived mx + c empirically by converting symbol
			// scale values to roughly desired size
			final double len = 7d * theScale + 10d;
			final double angle = MWC.Algorithms.Conversions.Degs2Rads(20);

			// move the start point forward, so the centre of the triangle is over the
			// point
			final Point p0 = dest.toScreen(centre);

			// handle unable to gen screen coords (if off visible area)
			if (p0 == null)
				return;

			final Point p1 = new Point(p0);
			p1.translate(-(int) (len / 2d * Math.cos(direction)), -(int) (len / 2d * Math.sin(direction)));

			// now the back corners
			final Point p2 = new Point(p1);
			p2.translate((int) (len * Math.cos(direction - angle)), (int) (len * Math.sin(direction - angle)));
			final Point p3 = new Point(p1);
			p3.translate((int) (len * Math.cos(direction + angle)), (int) (len * Math.sin(direction + angle)));

			dest.fillPolygon(new int[] { p1.x, p2.x, p3.x }, new int[] { p1.y, p2.y, p3.y }, 3);
		}

		// override the label location
		_theLabel.setLocation(centre);
		_theCommentBox.setLocation(centre);

		// and paint the label - if we're asked nicely
		paintLabel(dest, theColor);

		_theLocationWrapper.setColor(safeColor);
	}

	/**
	 * how far away are we from this point? or return null if it can't be calculated
	 */
	@Override
	public final double rangeFrom(final WorldLocation other) {
		return _theFix.getLocation().rangeFrom(other);
	}

	@FireReformatted
	public final void resetColor() {
		// do we know our parent?
		if (_trackWrapper != null) {
			// ok, revert to the parent color, we can retrieve
			// the color to use from the parent, when we need it
			super.setColor(null);
		}
	}

	/**
	 * the course may have changed, or been assigned. So recalculate where the label
	 * should be
	 */
	@FireReformatted
	final public void resetLabelLocation() {
		_theLabel.setRelativeLocation(orientationFor(getCourse()));

		// ok, but the comment opposite the label
		_theCommentBox.setRelativeLocation(orientationFor(getCourse() + Math.PI));
	}

	@FireReformatted
	public void resetName() {
		// do we have a time?
		if (_theFix.getTime() != null) {
			_theLabel.setString(FormatRNDateTime.toShortString(_theFix.getTime().getDate().getTime()));
			_theFormat = FormatRNDateTime.getExample();
		} else {
			_theLabel.setString("Pending");
		}

		// forget if there was a user label supplied
		this.setUserLabelSupplied(false);
	}

	public void setArrowShowing(final boolean val) {
		_showArrow = val;
	}

	@Override
	@FireReformatted
	public void setColor(final Color theColor) {
		if (theColor != null && !theColor.equals(getColor())) {
			// let the parent do the business
			super.setColor(theColor);

			// and update the color of the location wrapper
			_theLocationWrapper.setColor(getColor());
		}
	}

	@Override
	public void setComment(final String comment) {
		_theCommentBox.setString(comment);

		super.setComment(comment);
	}

	@FireReformatted
	public final void setCommentShowing(final boolean val) {
		_showComment = val;
	}

	/**
	 * set the course for this observation
	 *
	 * @param val the course (rads)
	 */
	public void setCourse(final double val) {
		setCourseQuiet(val);

		// fire update, if necessary
		fireUpdateIfDR_Track();
	}

	/**
	 * change the course
	 *
	 */
	public void setCourseDegs(final double val) {
		_theFix.setCourse(MWC.Algorithms.Conversions.Degs2Rads(val));

		// fire update, if necessary
		fireUpdateIfDR_Track();
	}

	/**
	 * set the course for this observation
	 *
	 * @param val the course (rads)
	 */
	public void setCourseQuiet(final double val) {
		_theFix.setCourse(val);
	}

	@FireReformatted
	public final void setDateTimeGroup(final HiResDate val) {
		setDTG(val);
	}

	public void setDepth(final double val) {
		_theFix.getLocation().setDepth(val);

		// fire update, if necessary
		fireUpdateIfDR_Track();
	}

	public void setDisplayComment(final boolean displayComment) {
		_theCommentBox.setVisible(displayComment);
	}

	@Override
	public void setDTG(final HiResDate date) {
		_theFix.setTime(date);

		// fire update, if necessary
		fireUpdateIfDR_Track();
	}

	/**
	 * set the current location of the fix
	 */
	public final void setFixLocation(final WorldLocation val) {
		// set the central bits
		setFixLocationSilent(val);

		// also, fire the parent's updated method
		super.getSupport().firePropertyChange(PlainWrapper.LOCATION_CHANGED, null, val);
	}

	/**
	 * set the current location of the fix
	 */
	public final void setFixLocationSilent(final WorldLocation val) {
		_theFix.setLocation(val);
		_theLabel.setLocation(val);
		_theCommentBox.setLocation(val);
		_theLocationWrapper.setLocation(val);

		// try to reduce object allocation, if we can...
		if (_myArea == null) {
			_myArea = new WorldArea(val, val);
		} else {
			// just reuse our current object
			_myArea.setTopLeft(val);
			_myArea.setBottomRight(val);
		}

		// lastly, if we're using a label format that
		// includes speed, we've got to update it
		if (this.getLabelFormat().equals(MyDateFormatPropertyEditor.DTG_SPEED)) {
			this.setLabelFormat(this.getLabelFormat());
		}

	}

	public final void setFont(final Font theFont) {
		_theFont = theFont;

		if (_theLabel != null) {
			_theLabel.setFont(getFont());
		}
	}

	@FireReformatted
	public final void setLabel(final String val) {
		_theLabel.setString(val);
	}

	@FireReformatted
	public final void setLabelFormat(final String format) {
		// store the value
		setLabelFormatSilent(format);

		// just check that the user isn't keeping the value as null
		if (format == null) {
			return;
		}

		// check it's a legitimate format
		if (!MyDateFormatPropertyEditor.NULL_VALUE.equals(format)) {
			final boolean includesSpeed = MyDateFormatPropertyEditor.DTG_SPEED.equals(format);

			final String theFormat;
			final String suffix;
			if (includesSpeed) {
				// ok, split it
				final String[] parts = format.split(" ");
				theFormat = parts[0].trim();
				final String speedStr = GeneralFormat
						.formatOneDecimalPlace(MWC.Algorithms.Conversions.Yps2Kts(this.getFix().getSpeed()));
				suffix = " " + speedStr + "kt";
			} else {
				theFormat = format;
				suffix = "";
			}

			// ok, reformat the label to this format
			final java.text.DateFormat df = new GMTDateFormat(theFormat);

			final String timeStr = df.format(this.getTime().getDate());
			// special handling. See if it's the special SPEED marker

			this.setLabel(timeStr + suffix);
		}
	}

	public final void setLabelFormatSilent(final String format) {
		_theFormat = format;
	}

	// ////////////////////////////////////////////////////////////////////////////////////////////////
	// property editor which looks just like the one provided in MWC.GUI, but
	// which also has
	// a N/A property - which means leave the label as it is
	// ////////////////////////////////////////////////////////////////////////////////////////////////

	public final void setLabelLocation(final Integer loc) {
		_theLabel.setRelativeLocation(loc);

		// if the location is auto, we can handle that
		final int newLoc;
		switch (loc) {
		case LocationPropertyEditor.BOTTOM:
			newLoc = LocationPropertyEditor.TOP;
			break;
		case LocationPropertyEditor.TOP:
			newLoc = LocationPropertyEditor.BOTTOM;
			break;
		case LocationPropertyEditor.LEFT:
			newLoc = LocationPropertyEditor.RIGHT;
			break;
		case LocationPropertyEditor.RIGHT:
			newLoc = LocationPropertyEditor.LEFT;
			break;
		case NullableLocationPropertyEditor.AUTO:
			newLoc = NullableLocationPropertyEditor.AUTO;
			break;
		default:
			newLoc = LocationPropertyEditor.TOP;
			break;
		}
		_theCommentBox.setRelativeLocation(newLoc);
	}

	@FireReformatted
	public final void setLabelShowing(final boolean val) {
		_showLabel = val;
	}

	public void setLineShowing(final boolean val) {
		_lineShowing = val;
	}

	/**
	 * set the style of the line from this fix to the next one
	 *
	 * @param val the style (see CanvasType), or null to use the track's style
	 */
	public void setLineStyle(final Integer val) {
		_lineStyle = val;
	}

	public void setLocation(final WorldLocation val) {
		_theFix.setLocation(val);
	}

	@Override
	public void setName(final String name) {
		setLabel(name);
	}

	public void setSegment(final TrackSegment trackSegment) {
		_parentSegment = trackSegment;
	}

	/**
	 * set the speed of this participant (in knots)
	 *
	 * @param val the speed (knots)
	 */
	public void setSpeed(final double val) {
		setSpeedQuiet(val);

		// fire update, if necessary
		fireUpdateIfDR_Track();
	}

	/**
	 * set the speed of this participant (in knots)
	 *
	 * @param val the speed (knots)
	 */
	public void setSpeedQuiet(final double val) {
		_theFix.setSpeed(MWC.Algorithms.Conversions.Kts2Yps(val));
	}

	/**
	 * method to set the size of the symbol plotted
	 */
	public final void setSymbolScale(final Double val) {
		_theLocationWrapper.setSymbolScale(val);
	}

	public final void setSymbolShowing(final boolean val) {
		_showSymbol = val;
	}

	public final void setTrackWrapper(final WatchableList theTrack) {
		if (_trackWrapper != theTrack) {
			_trackWrapper = theTrack;
		}
	}

	/**
	 * indicate that the user has supplied a label for this position fix
	 *
	 * @param yesNo whether a user label was supplied
	 */
	public void setUserLabelSupplied(final boolean yesNo) {
		_userLabelSupplied = yesNo;
	}

	@Override
	public final String toString() {
		return getName();
	}

	public final boolean visibleBetween(final HiResDate start, final HiResDate end) {
		return ((this.getTime().greaterThan(start)) && (getTime().lessThan(end)));
	}

	@Override
	public Object clone() {
		final FixWrapper template = this;
		final FixWrapper result = new FixWrapper(template.getFix().makeCopy());
		result.setLabelShowing(template.getLabelShowing());
		result.setLineShowing(template.getLineShowing());
		result.setLineStyle(template.getLineStyle());
		result.setSymbolShowing(template.getSymbolShowing());
		result.setArrowShowing(template.getArrowShowing());
		result.setLabelLocation(template.getLabelLocation());
		result.setLabel(template.getLabel());
		result.setUserLabelSupplied(template.getUserLabelSupplied());

		final Color col = template.getActualColor();
		if (col != null) {
			result.setColor(col);
		}

		return result;
	}
	
	
}
