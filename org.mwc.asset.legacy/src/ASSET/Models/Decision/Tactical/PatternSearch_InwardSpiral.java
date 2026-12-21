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

package ASSET.Models.Decision.Tactical;

/**
 * ASSET from PlanetMayo Ltd
 * User: Ian.Mayo
 * Date: $Date: 2011-09-20 11:29:31 +0100 (Tue, 20 Sep 2011) $
 * Time: $Time:$
 */

import java.beans.IntrospectionException;
import java.beans.PropertyDescriptor;
import java.io.Serializable;

import MWC.GenericData.WorldDistance;
import MWC.GenericData.WorldLocation;
import MWC.GenericData.WorldPath;
import MWC.GenericData.WorldSpeed;

/**
 * Class implementing a ladder-shaped search pattern around an initial datum.
 * The search is conducted in a defined box
 */
public final class PatternSearch_InwardSpiral extends PatternSearch_Core implements Serializable {

	// ////////////////////////////////////////////////
	// editable properties
	// ////////////////////////////////////////////////
	static public class SpiralInInfo extends EditorType {
		/**
		 * constructor for editable details of a set of Layers
		 *
		 * @param data the Layers themselves
		 */
		public SpiralInInfo(final PatternSearch_Core data) {
			super(data, data.getName(), "Edit");
		}

		/**
		 * editable GUI properties for our participant
		 *
		 * @return property descriptions
		 */
		@Override
		public PropertyDescriptor[] getPropertyDescriptors() {
			try {
				final PropertyDescriptor[] res = { prop("Name", "the name of this search behaviour"),
						prop("Origin", "the origin for this search"),
						prop("Route", "the series of points comprising the ladder search"),
						prop("Width", "the width of the area to search"),
						prop("Height", "the height of the area to search"),
						prop("SearchHeight", "the height to search at"), prop("SearchSpeed", "the speed to search at"),
						prop("TrackSpacing", "how far apart to make each leg"), };
				return res;
			} catch (final IntrospectionException e) {
				e.printStackTrace();
				return super.getPropertyDescriptors();
			}
		}
	}

	// ////////////////////////////////////////////////
	// constructor
	// ////////////////////////////////////////////////

	/**
	 *
	 */
	private static final long serialVersionUID = 1L;

	/**
	 * the name of this behaviour
	 */
	static final String INWARD_SPIRAL = "Performing inward spiral";

	// ////////////////////////////////////////////////
	// decision options
	// ////////////////////////////////////////////////

	/**
	 * conduct a ladder search
	 *
	 * @param myOrigin     the starting point
	 * @param trackSpacing how far apart to make the legs
	 * @param searchHeight the (optional) height/depth to conduct ladder at
	 * @param searchSpeed  the (optional) height/depth to conduct ladder at
	 * @param name         the name for this ladder search behaviour
	 * @param height       the height of the search area
	 * @param width        the width of the search area
	 */
	public PatternSearch_InwardSpiral(final WorldLocation myOrigin, final WorldDistance trackSpacing,
			final WorldDistance searchHeight, final WorldSpeed searchSpeed, final String name,
			final WorldDistance height, final WorldDistance width) {
		super(name, myOrigin, searchHeight, searchSpeed, trackSpacing, height, width);
		_finished = false;
	}

	// ////////////////////////////////////////////////
	// property editing
	// ////////////////////////////////////////////////

	/**
	 * create the area search path as a route
	 *
	 * @param currentLocation the current location of the platform
	 * @param origin          the start datum
	 * @param trackSpacing    the spacing between loops of the spiral
	 * @return a path containing the route to fly
	 */
	@Override
	protected WorldPath createSearchRoute(final WorldLocation currentLocation) {
		final WorldPath route = new WorldPath();

		final double _heightDegs = _height.getValueIn(WorldDistance.DEGS);
		final double _widthDegs = _width.getValueIn(WorldDistance.DEGS);

		double t, b, l, r, s;
		b = getOrigin().getLat();
		t = b + _heightDegs;
		l = getOrigin().getLong();
		r = l + _widthDegs;
		s = _trackSpacing.getValueIn(WorldDistance.DEGS);

		WorldLocation newP;

		// right, are we at the start point?
		if ((currentLocation != null) && !getOrigin().equals(currentLocation)) {
			// take us to the first point
			newP = new WorldLocation(getOrigin());
			addPointToRoute(_searchHeight, newP, route);
		}

		// do the first, slightly dodgy loop
		newP = new WorldLocation(b, r, 0);
		addPointToRoute(_searchHeight, newP, route);
		newP = new WorldLocation(t, r, 0);
		addPointToRoute(_searchHeight, newP, route);
		newP = new WorldLocation(t, l, 0);
		addPointToRoute(_searchHeight, newP, route);
		b = b + s;
		newP = new WorldLocation(b, l, 0);
		addPointToRoute(_searchHeight, newP, route);

		while (t > (b + s * 1.1)) {
			r = r - s;
			newP = new WorldLocation(b, r, 0);
			addPointToRoute(_searchHeight, newP, route);
			t = t - s;
			newP = new WorldLocation(t, r, 0);
			addPointToRoute(_searchHeight, newP, route);
			l = l + s;
			newP = new WorldLocation(t, l, 0);
			addPointToRoute(_searchHeight, newP, route);
			b = b + s;
			newP = new WorldLocation(b, l, 0);
			addPointToRoute(_searchHeight, newP, route);
		}

		r = r - s;
		newP = new WorldLocation(b, r, 0);
		addPointToRoute(_searchHeight, newP, route);

		return route;
	}

	// //////////////////////////////////////////////////////////
	// model support
	// //////////////////////////////////////////////////////////

	@Override
	protected String getDescriptor() {
		return INWARD_SPIRAL;
	}

	@Override
	public EditorType getInfo() {
		if (_myEditor == null)
			_myEditor = new SpiralInInfo(this);

		return _myEditor;
	}

}
