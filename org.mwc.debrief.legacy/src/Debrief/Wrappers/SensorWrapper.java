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
import java.beans.PropertyDescriptor;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Enumeration;
import java.util.Iterator;
import java.util.List;
import java.util.SortedSet;

import Debrief.GUI.Tote.Painters.SnailDrawTacticalContact.PlottableWrapperWithTimeAndOverrideableColor;
import Debrief.Tools.Properties.ArrayCentreModePropertyEditor;
import Debrief.Wrappers.Extensions.AdditionalData;
import Debrief.Wrappers.Extensions.AdditionalProvider;
import Debrief.Wrappers.Extensions.AdditionalProvider.ExistingChildrenMayNeedToBeWrapped;
import Debrief.Wrappers.Extensions.Measurements.TimeSeriesCore;
import Debrief.Wrappers.Extensions.Measurements.TimeSeriesDatasetDouble2;
import Debrief.Wrappers.Track.ArrayOffsetHelper;
import Debrief.Wrappers.Track.ArrayOffsetHelper.ArrayCentreMode;
import Debrief.Wrappers.Track.ArrayOffsetHelper.DeferredDatasetArrayMode;
import Debrief.Wrappers.Track.ArrayOffsetHelper.LegacyArrayOffsetModes;
import Debrief.Wrappers.Track.ArrayOffsetHelper.MeasuredDatasetArrayMode;
import MWC.GUI.Editable;
import MWC.GUI.FireExtended;
import MWC.GUI.FireReformatted;
import MWC.GUI.GriddableSeriesMarker;
import MWC.GUI.Layer;
import MWC.GUI.Layers;
import MWC.GUI.MessageProvider;
import MWC.GUI.PlainWrapper;
import MWC.GUI.RestorableSettings;
import MWC.GUI.SupportsPropertyListeners;
import MWC.GUI.TimeStampedDataItem;
import MWC.GUI.Properties.TimeFrequencyPropertyEditor;
import MWC.GenericData.HiResDate;
import MWC.GenericData.WorldArea;
import MWC.GenericData.WorldDistance;
import MWC.GenericData.WorldLocation;
import MWC.GenericData.WorldVector;
import MWC.TacticalData.Fix;
import MWC.Utilities.TextFormatting.FullFormatDateTime;

public class SensorWrapper extends TacticalDataWrapper
		implements GriddableSeriesMarker, Cloneable, AdditionalProvider, ExistingChildrenMayNeedToBeWrapped,
		RestorableSettings {

	// //////////////////////////////////////////////////////////////////////////
	// embedded class, used for editing the projection
	// //////////////////////////////////////////////////////////////////////////
	/**
	 * the definition of what is editable about this object
	 */
	public final class SensorInfo extends Editable.EditorType implements Editable.DynamicDescriptors {

		/**
		 * constructor for editable details of a set of Layers
		 *
		 * @param data the Layers themselves
		 */
		public SensorInfo(final SensorWrapper data) {
			super(data, data.getName(), "Sensor");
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
				PropertyDescriptor[] res = { prop("Name", "the name for this sensor"),
						prop("Visible", "whether this sensor data is visible"),
						displayProp("LineThickness", "Line thickness", "the thickness to draw these sensor lines"),
						displayProp("DefaultColor", "Default color",
								"the default colour to plot this set of sensor data"),
						displayReadOnlyProp("Coverage", "Start/Finish DTG", "the time coverage for this sensor"),
						displayLongProp("VisibleFrequency", "Visible frequency",
								"How frequently to display sensor cuts",
								MWC.GUI.Properties.TimeFrequencyPropertyEditor.class),
						displayExpertProp("BaseFrequency", "Base frequency",
								"The base frequency of the source for this sound", OPTIONAL),
						displayExpertLongProp("ResampleDataAt", "Resample data at", "the sensor cut sample rate",
								TEMPORAL, MWC.GUI.Properties.TimeFrequencyPropertyEditor.class),
						displayExpertLongProp("ArrayCentreMode", "Array Centre Mode",
								"the method used to calculate the array centre", SPATIAL,
								ArrayCentreModePropertyEditor.class) };

				res[2].setPropertyEditorClass(MWC.GUI.Properties.LineWidthPropertyEditor.class);

				// the array centre editor needs to know about our data. Inject the suitable
				// array centre options
				final List<ArrayCentreMode> arrayCentres = getAdditionalArrayCentreModes();
				ArrayCentreModePropertyEditor.setCustomModes(arrayCentres);

				// hey, only bother with the sensor offset if we're in a legacy mode
				final ArrayCentreMode curMode = getArrayCentreMode();
				if (curMode instanceof LegacyArrayOffsetModes) {
					final List<PropertyDescriptor> tmpList = new ArrayList<PropertyDescriptor>();
					tmpList.addAll(Arrays.asList(res));

					// ok, add the sensor offset distance
					tmpList.add(displayProp("SensorOffset", "Sensor offset",
							"the forward/backward offset (m) of this sensor from the attack datum"));

					res = tmpList.toArray(res);

					// NOTE: this info class to implement Editable.DynamicDescriptors
					// to avoid these descriptors being cached
				}

				return res;
			} catch (final IntrospectionException e) {
				e.printStackTrace();
				return super.getPropertyDescriptors();
			}
		}
	}

	/**
	 *
	 */
	private static final long serialVersionUID = 1L;


	/**
	 * perform a merge of the supplied tracks.
	 *
	 * @param target    the final recipient of the other items
	 * @param theLayers
	 * @param parent    the parent tracks for the supplied items
	 * @param subjects  the actual selected items
	 * @return sufficient information to undo the merge
	 */
	public static int mergeSensors(final Editable targetE, final Layers theLayers, final Layer parent,
			final Editable[] subjects) {
		final SensorWrapper target = (SensorWrapper) targetE;
		final Color defaultColor = target.getColor();

		for (int i = 0; i < subjects.length; i++) {
			final SensorWrapper sensor = (SensorWrapper) subjects[i];
			if (sensor != target) {
				// ok, append the items in this layer to the target
				target.append(sensor, defaultColor);
				parent.removeElement(sensor);
			}
		}

		return MessageProvider.OK;
	}

	/**
	 * more optimisatons
	 */
	transient private SensorContactWrapper nearestContact;

	/**
	 * the (optional) sensor offset value, indicating the forward/backward offset
	 * compared to the attack datum of the platform.
	 */
	private WorldDistance.ArrayLength _sensorOffset = new WorldDistance.ArrayLength(0);

	/**
	 * the (optional) indicator for whether the centre of this sensor is in a
	 * straight line fwd/backward of the attack datum, or whether it's a dragged
	 * sensor that follows the track of it's host platform (like a towed array).
	 */
	private ArrayCentreMode _arrayCentreMode = LegacyArrayOffsetModes.WORM;

	/**
	 * the radiated (source) transmitted frequency
	 *
	 */
	private double _baseFrequency = 0;

	// //////////////////////////////////////
	// member methods to meet plain wrapper responsibilities
	// //////////////////////////////////////

	private HiResDate _lastDataFrequency = new HiResDate(0, TimeFrequencyPropertyEditor.SHOW_ALL_FREQUENCY);

	/**
	 * handler for supplemental data
	 *
	 */
	private AdditionalData _additionalData;

	/**
	 * create a copy of the supplied sensor wrapper
	 *
	 * @param other wrapper to copy
	 */
	public SensorWrapper(final SensorWrapper other) {
		super(other.getName());
		this.setTrackName(other.getTrackName());
		this.setHost(other.getHost());
		this.setColor(other.getColor());
		this.setVisible(other.getVisible());
		this.setSensorOffset(other.getSensorOffset());
		this.setLineThickness(other.getLineThickness());
		this.setArrayCentreMode(other.getArrayCentreMode());
		// note: we no longer use the boolean worm in hole
		// mode, it's part of the above array centre mode
		// this.setWormInHole(other.getWormInHole());
	}

	// //////////////////////////////////////
	// constructors
	/**
	 * ////////////////////////////////////////
	 */
	public SensorWrapper(final String title) {
		super(title);
	}

	/**
	 * add
	 *
	 * @param plottable parameter for add
	 */
	@Override
	public final void add(final MWC.GUI.Editable plottable) {
		// check it's a sensor contact entry
		if (plottable instanceof SensorContactWrapper) {
			_myContacts.add(plottable);
			clearNearestCache();

			final SensorContactWrapper scw = (SensorContactWrapper) plottable;

			// maintain our time period
			if (_timePeriod == null)
				_timePeriod = new MWC.GenericData.TimePeriod.BaseTimePeriod(scw.getDTG(), scw.getDTG());
			else
				_timePeriod.extend(scw.getDTG());

			// and tell the contact about us
			scw.setSensor(this);
		}
	}

	public final void append(final Layer theLayer, final Color defaultColor) {
		if (theLayer instanceof SensorWrapper) {
			final SensorWrapper other = (SensorWrapper) theLayer;
			final SortedSet<Editable> otherC = other._myContacts;
			final Color hisColor = other.getColor();
			final Color colorToUse;
			if (!hisColor.equals(defaultColor)) {
				colorToUse = hisColor;
			} else {
				colorToUse = null;
			}
			for (final Iterator<Editable> iterator = otherC.iterator(); iterator.hasNext();) {
				final SensorContactWrapper thisC = (SensorContactWrapper) iterator.next();
				if (thisC.getActualColor() == null && colorToUse != null) {
					thisC.setColor(colorToUse);
				}
				this.add(thisC);
			}

			// and clear him out...
			otherC.clear();

			// and drop the links
			other.setHost(null);
			other.setTrackName(null);
		}
	}

	@Override
	public boolean childrenNeedWrapping() {
		// this is always true, since objects using a sensor-wrapper
		// always expect the cuts to be returned from the
		// elements() call
		return true;
	}

	// ///////////////////////////////////////
	// other member functions
	// ///////////////////////////////////////

	/**
	 * our parent has changed, clear data that depends on it
	 *
	 */
	private void clearChildOffsets() {
		// we also need to reset the origins on our child elements, since
		// the offset will have changed
		final java.util.Iterator<Editable> it = this._myContacts.iterator();
		while (it.hasNext()) {
			final SensorContactWrapper fw = (SensorContactWrapper) it.next();
			fw.clearCalculatedOrigin();

			// and tell it we're the boss
			fw.setSensor(this);
		}
	}

	/**
	 * create a new instance of an entity of this type, interpolated between the
	 * supplied sample objects
	 *
	 */
	@Override
	protected PlottableWrapperWithTimeAndOverrideableColor createItem(
			final PlottableWrapperWithTimeAndOverrideableColor last,
			final PlottableWrapperWithTimeAndOverrideableColor next, final LinearInterpolator interp, final long tNow) {
		final SensorContactWrapper _next = (SensorContactWrapper) next;
		final SensorContactWrapper _last = (SensorContactWrapper) last;

		final double brg = interp.interpDegs(_last.getBearing(), _next.getBearing());
		double ambig = 0;
		// note - don't bother checking for has ambig, just do the interpolation
		ambig = interp.interpDegs(_last.getAmbiguousBearing(), _next.getAmbiguousBearing());

		final double freq = interp.interp(_last.getFrequency(), _next.getFrequency());
		// do we have range?
		WorldDistance theRng = null;
		if ((_last.getRange() != null) && (_next.getRange() != null)) {
			// are they both in the same units?
			if (_last.getRange().getUnits() == _next.getRange().getUnits()) {
				// they're in the same units, stick with it.
				final int theUnits = _last.getRange().getUnits();
				final double theVal = interp.interp(_last.getRange().getValue(), _next.getRange().getValue());
				theRng = new WorldDistance(theVal, theUnits);
			} else {
				// they're in different units, do it all in degrees
				final double rngDegs = interp.interp(_last.getRange().getValueIn(WorldDistance.DEGS),
						_next.getRange().getValueIn(WorldDistance.DEGS));
				theRng = new WorldDistance(rngDegs, WorldDistance.DEGS);
			}
		}
		// do we have an origin?
		WorldLocation origin = null;
		if ((_last.getOrigin() != null) && (_next.getOrigin() != null)) {
			final double orLat = interp.interp(_last.getOrigin().getLat(), _next.getOrigin().getLat());
			final double orLong = interp.interp(_last.getOrigin().getLong(), _next.getOrigin().getLong());
			origin = new WorldLocation(orLat, orLong, 0);
		}

		// now, go create the new data item
		final SensorContactWrapper newS = new SensorContactWrapper(_last.getTrackName(), new HiResDate(0, tNow), theRng,
				brg, ambig, freq, origin, _last.getActualColor(), _last.getName(), _last.getLineStyle().intValue(),
				_last.getSensorName());

		// sort out the ambiguous data
		newS.setHasAmbiguousBearing(_last.getHasAmbiguousBearing());

		return newS;
	}

	@Override
	public void doSave(final String message) {
		throw new RuntimeException("should not have called manual save for Sensor Wrapper");
	}

	/**
	 * retrieve any measured datasets that are capable of providing a location for
	 * the sensor
	 *
	 * @return list of suitable datasets
	 */
	List<ArrayCentreMode> getAdditionalArrayCentreModes() {
		return ArrayOffsetHelper.getAdditionalArrayCentreModes(this);
	}

	// /////////////////////////////////////////////////////////////////
	// support for WatchableList interface (required for Snail Trail plotting)
	// //////////////////////////////////////////////////////////////////

	@Override
	public AdditionalData getAdditionalData() {
		if (_additionalData == null) {
			_additionalData = new AdditionalData();
		}
		return _additionalData;
	}

	public WorldLocation getArrayCentre(final HiResDate time, final WorldLocation hostLocation,
			final TrackWrapper track) {
		return ArrayOffsetHelper.getArrayCentre(this, time, hostLocation, track);
	}

	/**
	 * get the current array centre mode. Note: this now includes the ability to
	 * name a measured data source as the origin for the sensor
	 *
	 * @return one of {@link #ArrayCentreMode} or the name of a specific dataset
	 */
	public ArrayCentreMode getArrayCentreMode() {
		// ok, see if we're using a deferred mode. If we are, we should correct it
		if (_arrayCentreMode instanceof DeferredDatasetArrayMode) {
			_arrayCentreMode = ArrayOffsetHelper.sortOutDeferredMode((DeferredDatasetArrayMode) _arrayCentreMode, this);
		}

		return _arrayCentreMode;
	}

	// ///////////////////////////////////////////
	// constructor
	// ///////////////////////////////////////////

	public double getBaseFrequency() {
		return _baseFrequency;
	}

	/**
	 * the real getBounds object, which uses properties of the parent
	 */
	@Override
	public final MWC.GenericData.WorldArea getBounds() {
		// we no longer just return the bounds of the track, because a portion
		// of the track may have been made invisible.
		// instead, we will pass through the full dataset and find the outer
		// bounds of the visible area
		WorldArea res = null;

		if (!getVisible()) {
			// hey, we're invisible, return null
		} else {
			final java.util.Iterator<Editable> it = this._myContacts.iterator();
			while (it.hasNext()) {
				final SensorContactWrapper fw = (SensorContactWrapper) it.next();

				// is this point visible?
				if (fw.getVisible()) {

					// has our data been initialised?
					if (res == null) {
						// no, initialise it
						final WorldLocation startOfLine = fw.getCalculatedOrigin(_myHost);

						// we may not have a sensor-data origin, since the
						// sensor may be out of the time period of the track
						if (startOfLine != null)
							res = new WorldArea(startOfLine, startOfLine);
					} else {
						// yes, extend to include the new area
						res.extend(fw.getCalculatedOrigin(_myHost));
					}

					// do we have a far end?

					if (fw.getRange() != null) {
						final WorldLocation farEnd = fw.getFarEnd(null);
						if (farEnd != null) {
							if (res == null)
								res = new WorldArea(farEnd, farEnd);
							else
								res.extend(fw.getFarEnd(null));
						}
					}
				}
			}
		}

		return res;
	}

	/**
	 * provide the time coverage, in text form
	 *
	 * @return
	 */
	public String getCoverage() {
		final String res;
		if (_myContacts.isEmpty()) {
			res = "n/a";
		} else {
			final SensorContactWrapper first = (SensorContactWrapper) _myContacts.first();
			final SensorContactWrapper last = (SensorContactWrapper) _myContacts.last();
			res = FullFormatDateTime.toString(first.getDTG().getDate().getTime()) + " - "
					+ FullFormatDateTime.toString(last.getDTG().getDate().getTime());
		}

		return res;
	}

	/**
	 * get the parent's color Note: we're wrapping the color paramter with
	 * defaultColor so that we can provide more understable attribute names in
	 * property editor
	 *
	 * @return
	 */
	public Color getDefaultColor() {
		return super.getColor();
	}

	/**
	 * getInfo
	 *
	 * @return the returned MWC.GUI.Editable.EditorType
	 */
	@Override
	public final MWC.GUI.Editable.EditorType getInfo() {
		if (_myEditor == null)
			_myEditor = new SensorInfo(this);

		return _myEditor;
	}

	@Override
	public String getItemsName() {
		return "Cuts (" + this.size() + " items)";
	}

	/**
	 * use the specified measured dataset to produce a sensor origin
	 *
	 * @param dataset
	 * @param time
	 * @param nearestTrackFix
	 * @return
	 */
	public WorldLocation getMeasuredLocationAt(final MeasuredDatasetArrayMode measuredMode, final HiResDate time,
			final WorldLocation hostLocation) {
		// ok, is it a relative or absolute dataset
		final TimeSeriesDatasetDouble2 dataset = measuredMode.getDataset();

		final String units = dataset.getUnits();

		final int index = dataset.getIndexNearestTo(time.getDate().getTime());

		final WorldLocation res;

		if (index == TimeSeriesCore.INVALID_INDEX) {
			// ok, failed
			res = null;
		} else {
			final double after1 = dataset.getValue1At(index);
			final double after2 = dataset.getValue2At(index);
			final long afterTime = dataset.getTimes().get(index);

			// ok, get the location
			final WorldLocation afterLoc = getValueAt(hostLocation, units, after1, after2);

			// right, see if we should be interpolating
			if (measuredMode.getInterpolatePositions()) {
				// check the time of the data
				if (afterTime == time.getDate().getTime()) {
					// don't bother, we've got the best value
					res = afterLoc;
				} else {
					// ok, we need to interpolate
					if (index > 0) {
						final double before1 = dataset.getValue1At(index - 1);
						final double before2 = dataset.getValue2At(index - 1);
						final long beforeTime = dataset.getTimes().get(index - 1);

						// ok, get the location
						final WorldLocation beforeLoc = getValueAt(hostLocation, units, before1, before2);

						// put the locations into fixes, so we can do fix interpolation (with time)
						final Fix beforeFix = new Fix(new HiResDate(beforeTime), beforeLoc, 0d, 0d);
						final FixWrapper before = new FixWrapper(beforeFix);

						final Fix afterFix = new Fix(new HiResDate(afterTime), afterLoc, 0d, 0d);
						final FixWrapper after = new FixWrapper(afterFix);

						// and now interpolate to find the right value
						final FixWrapper interp = FixWrapper.interpolateFix(before, after, time);

						res = interp.getLocation();
					} else {
						// we're using the first value, we can't go back any further
						res = afterLoc;
					}
				}
			} else {
				// we don't want to interpolate
				res = afterLoc;
			}
		}

		return res;
	}

	/**
	 * get the watchable in this list nearest to the specified DTG - we take most of
	 * this processing from the similar method in TrackWrappper. If the DTG is after
	 * our end, return our last point
	 *
	 * @param DTG the DTG to search for
	 * @return the nearest Watchable
	 */
	@Override
	public final MWC.GenericData.Watchable[] getNearestTo(final HiResDate DTG) {

		/**
		 * we need to end up with a watchable, not a fix, so we need to work our way
		 * through the fixes
		 */
		MWC.GenericData.Watchable[] res = new MWC.GenericData.Watchable[] {};

		// check that we do actually contain some data
		if (_myContacts.size() == 0)
			return res;

		// see if this is the DTG we have just requestsed
		if ((DTG.equals(lastDTG)) && (lastContact != null)) {
			res = lastContact;
		} else {
			// see if this DTG is inside our data range
			// in which case we will just return null
			final SensorContactWrapper theFirst = (SensorContactWrapper) _myContacts.first();
			final SensorContactWrapper theLast = (SensorContactWrapper) _myContacts.last();

			if ((DTG.greaterThanOrEqualTo(theFirst.getDTG())) && (DTG.lessThanOrEqualTo(theLast.getDTG()))) {
				// yes it's inside our data range, find the first fix
				// after the indicated point

				// see if we have to create our local temporary fix
				if (nearestContact == null) {
					nearestContact = new SensorContactWrapper(null, DTG, null, null, null, null, null, 0, getName());
				} else
					nearestContact.setDTG(DTG);

				// get the data..
				final java.util.Vector<SensorContactWrapper> list = new java.util.Vector<SensorContactWrapper>(0, 1);
				boolean finished = false;
				final java.util.Iterator<Editable> it = _myContacts.iterator();
				while ((it.hasNext()) && (!finished)) {
					final SensorContactWrapper scw = (SensorContactWrapper) it.next();
					final HiResDate thisDate = scw.getTime();
					if (thisDate.lessThan(DTG)) {
						// before it, ignore!
					} else if (thisDate.greaterThan(DTG)) {
						// hey, it's a possible - if we haven't found an exact
						// match
						if (list.size() == 0) {
							list.add(scw);
						} else {
							// hey, we're finished!
							finished = true;
						}
					} else {
						// hey, it must be at the same time!
						list.add(scw);
					}

				}

				if (list.size() > 0) {
					final MWC.GenericData.Watchable[] dummy = new MWC.GenericData.Watchable[] { null };
					res = list.toArray(dummy);
				}
			} else if (DTG.greaterThanOrEqualTo(theLast.getDTG())) {
				// is it after the last one? If so, just plot the last one. This
				// helps us when we're doing snail trails.
				final java.util.Vector<SensorContactWrapper> list = new java.util.Vector<SensorContactWrapper>(0, 1);
				list.add(theLast);
				final MWC.GenericData.Watchable[] dummy = new MWC.GenericData.Watchable[] { null };
				res = list.toArray(dummy);
			}

			// and remember this fix
			lastContact = res;
			lastDTG = DTG;
		}

		return res;

	}

	/**
	 * method to allow the setting of data sampling frequencies for the track &
	 * sensor data
	 *
	 * @return frequency to use
	 */
	public final HiResDate getResampleDataAt() {
		return this._lastDataFrequency;
	}

	@Override
	public Editable getSampleGriddable() {
		Editable res = null;

		// check we have an item before we edit it
		final Enumeration<Editable> eles = this.elements();
		if (eles.hasMoreElements())
			res = eles.nextElement();
		return res;
	}

	// ////////////////////////////////////////////////////
	// nested class for testing
	// /////////////////////////////////////////////////////

	public WorldDistance.ArrayLength getSensorOffset() {
		return _sensorOffset;
	}

	private WorldLocation getValueAt(final WorldLocation hostLocation, final String units, final double val1,
			final double val2) {
		final WorldLocation res;
		if (units.equals("m")) {
			// ok, relative calculation
			final double rangeM = Math.sqrt(Math.pow(val1, 2) + Math.pow(val2, 2));
			final double angleRads = Math.atan2(val1, val2);

			res = hostLocation.add(new WorldVector(angleRads, new WorldDistance(rangeM, WorldDistance.METRES),
					new WorldDistance(0, WorldDistance.METRES)));

		} else {
			// ok, absolute location
			res = new WorldLocation(val1, val2, 0);
		}
		return res;
	}

	/**
	 *
	 * @return yes/no for whether to use worm in hole
	 * @deprecated we no long use this boolean mode. We now allow custom array modes
	 *             - so please use {@link #setArrayCentreMode(String)}
	 */
	@Deprecated
	public Boolean getWormInHole() {
		return getArrayCentreMode().equals(LegacyArrayOffsetModes.WORM);
	}

	@Override
	public TimeStampedDataItem makeCopy(final TimeStampedDataItem item) {
		if (false == item instanceof SensorContactWrapper) {
			throw new IllegalArgumentException("I am expecting the Observation's, don't know how to copy " + item);
		}
		final SensorContactWrapper template = (SensorContactWrapper) item;
		final SensorContactWrapper result = new SensorContactWrapper();
		result.setAmbiguousBearing(template.getAmbiguousBearing());
		result.setBearing(template.getBearing());
		result.setColor(template.getColor());
		result.setDTG(template.getDTG());
		result.setFrequency(template.getFrequency());
		result.setHasAmbiguousBearing(template.getHasAmbiguousBearing());
		result.setHasFrequency(template.getHasFrequency());
		result.setLabel(template.getLabel());
		result.setLabelLocation(template.getLabelLocation());
		result.setLabelVisible(template.getLabelVisible());
		result.setLineStyle(template.getLineStyle());
		result.setOrigin(template.getOrigin());
		result.setPutLabelAt(template.getPutLabelAt());
		result.setRange(template.getRange());
		result.setSensor(template.getSensor());
		return result;
	}

	/**
	 * how far away are we from this point? or return null if it can't be calculated
	 */
	@Override
	public final double rangeFrom(final WorldLocation other) {
		double res = INVALID_RANGE;

		// if we have a nearest contact, see how far away it is.
		if (nearestContact != null)
			res = nearestContact.rangeFrom(other);

		return res;
	}

	@Override
	public boolean requiresManualSave() {
		return false;
	}

	/**
	 * get the current array centre mode. Note: this now includes the ability to
	 * name a measured data source as the origin for the sensor
	 *
	 * @param one of {@link #ArrayCentreMode} or the name of a specific dataset
	 */
	public void setArrayCentreMode(final ArrayCentreMode mode) {
		if (mode != _arrayCentreMode) {
			// remember the new value
			_arrayCentreMode = mode;

			// we've got to recalculate our positions now, really.
			clearChildOffsets();

			// ok, fire the property change - to tell folks we've moved
			firePropertyChange(PlainWrapper.LOCATION_CHANGED, null, _arrayCentreMode);
		}
	}

	public void setBaseFrequency(final double baseFrequency) {
		final double oldFreq = _baseFrequency;

		_baseFrequency = baseFrequency;

		// hmm, can we fire an update?
		final TrackWrapper hostTrack = this.getHost();
		if (hostTrack != null) {
			hostTrack.firePropertyChange(SupportsPropertyListeners.FORMAT, oldFreq, _baseFrequency);
		}
	}

	/**
	 * just pass the property onto the parent
	 *
	 * @param defaultColor
	 */
	@FireReformatted
	public void setDefaultColor(final Color defaultColor) {
		super.setColor(defaultColor);
	}

	/**
	 * override the parent method - since we want to reset the origin for our child
	 * sensor data items
	 */
	@Override
	public void setHost(final TrackWrapper host) {
		super.setHost(host);

		// and clear offsets
		clearChildOffsets();
	}

	/**
	 * set the data frequency (in seconds) for the track & sensor data
	 *
	 * @param theVal frequency to use
	 */
	@FireExtended
	public final void setResampleDataAt(final HiResDate theVal) {
		this._lastDataFrequency = theVal;

		// have a go at trimming the start time to a whole number of intervals
		final long interval = theVal.getMicros();

		// do we have a start time (we may just be being tested...)
		if (this.getStartDTG() == null) {
			return;
		}

		final long currentStart = this.getStartDTG().getMicros();

		// determine when the resampling should start
		final long startTime;
		if (interval > 0) {
			long tmpStartTime = (currentStart / interval) * interval;

			// just check we're in the range
			if (tmpStartTime < currentStart)
				tmpStartTime += interval;

			startTime = tmpStartTime;
		} else {
			startTime = currentStart;
		}

		// just check it's not a barking frequency
		if (theVal.getDate().getTime() <= 0) {
			// ignore, we don't need to do anything for a zero or a -1
		} else {
			decimate(theVal, startTime);
		}
	}

	@Override
	public Runnable recordForUndo(final Method method) {
		if (!"setResampleDataAt".equals(method.getName())) {
			return null;
		}
		final HiResDate frequency = _lastDataFrequency;
		final Runnable items = recordItems();
		return () -> {
			items.run();
			_lastDataFrequency = frequency;
		};
	}

	public void setSensorOffset(final WorldDistance.ArrayLength sensorOffset) {
		if (sensorOffset != null && !sensorOffset.equals(_sensorOffset)) {
			_sensorOffset = sensorOffset;

			if (_sensorOffset != null) {
				clearChildOffsets();
			}

			// ok, fire the property change
			firePropertyChange(PlainWrapper.LOCATION_CHANGED, null, sensorOffset);
		}
	}

	/**
	 * Set the array centre mode to worm in hole.
	 *
	 * @param wormInHole boolean yes/no
	 * @deprecated we no long use this boolean mode. We now allow custom array modes
	 *             - so please use {@link #setArrayCentreMode(String)}.
	 */
	@Deprecated
	public void setWormInHole(final Boolean wormInHole) {
		// sort out the new mode
		final ArrayCentreMode mode = wormInHole ? LegacyArrayOffsetModes.WORM : LegacyArrayOffsetModes.PLAIN;

		setArrayCentreMode(mode);
	}

	@Override
	public boolean supportsAddRemove() {
		return true;
	}

	/**
	 */

	@Override
	public final String toString() {
		return "Sensor:" + getName() + " (" + _myContacts.size() + " cuts)";
	}

}
