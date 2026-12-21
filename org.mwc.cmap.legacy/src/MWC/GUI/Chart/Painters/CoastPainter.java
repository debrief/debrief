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

package MWC.GUI.Chart.Painters;

// Copyright MWC 1999, Debrief 3 Project

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Point;
import java.beans.IntrospectionException;
import java.beans.PropertyDescriptor;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.io.Serializable;
import java.text.ParseException;
import java.util.Iterator;

import MWC.Algorithms.PlainProjection;
import MWC.GUI.CanvasType;
import MWC.GUI.Editable;
import MWC.GUI.Plottable;
import MWC.GUI.ToolParent;
import MWC.GUI.Coast.CoastSegment;
import MWC.GUI.Coast.Coastline;
import MWC.GenericData.WorldArea;
import MWC.GenericData.WorldLocation;
import MWC.Utilities.Errors.Trace;

public class CoastPainter implements Runnable, Serializable, Plottable {

	// ///////////////////////////////////////////////////////////
	// info class
	// //////////////////////////////////////////////////////////
	final public class CoastPainterInfo extends Editable.EditorType implements Serializable {

		/**
		 *
		 */
		private static final long serialVersionUID = 1L;

		public CoastPainterInfo(final CoastPainter data) {
			super(data, data.getName(), "");
		}

		@Override
		final public PropertyDescriptor[] getPropertyDescriptors() {
			try {
				final PropertyDescriptor[] res = { prop("Color", "the Color to draw the coast"),
						prop("Visible", "whether the coast is visible"), };

				return res;
			} catch (final IntrospectionException e) {
				return super.getPropertyDescriptors();
			}
		}
	}

	/**
	 *
	 */
	private static final long serialVersionUID = 1L;

	// ///////////////////////////////////////////////////////////
	// member variables
	// //////////////////////////////////////////////////////////
	transient static protected Coastline _myCoast;

	transient static protected boolean _loading = false;

	/**
	 * static copy of parent, so we can retrieve the path
	 */
	private static MWC.GUI.ToolParent _myParent = null;

	/**
	 * the filename to use to read the coastline data
	 */
	final public static String FILENAME = "World.dat";

	/**
	 * the property name storing the location of the hi-res coastline file
	 */
	final public static String PREF_NAME = "LOW_RES_COAST_NAME";

	/**
	 * special constructor factory - generate constructor but don't load data. we'll
	 * do that by hand if we need to
	 */
	public static CoastPainter getCoastPainterDontLoadData() {
		return new CoastPainter((Coastline) null);
	}

	/**
	 * initialise the tool, so that it knows where to get it's layers information
	 *
	 * @param theParent
	 */
	public static void initialise(final ToolParent theParent) {
		_myParent = theParent;
	}

	/**
	 * make the coastline visible by default
	 */
	private boolean _visible = true;

	/**
	 * the default color for the coastline
	 */
	private Color _myColor = Color.gray;

	/**
	 * our editor
	 */
	transient private Editable.EditorType _myEditor;

	// ///////////////////////////////////////////////////////////
	// member functions
	// //////////////////////////////////////////////////////////

	public CoastPainter() {
		initData();
	}

	// ///////////////////////////////////////////////////////////
	// constructor
	// //////////////////////////////////////////////////////////
	/**
	 * copy constructor
	 */
	public CoastPainter(final Coastline cl) {
		_myCoast = cl;
	}

	/**
	 * default constructor, loads global chart
	 */
	public CoastPainter(final ToolParent parent) {
		this();
		_myParent = parent;
	}

	@Override
	public int compareTo(final Plottable arg0) {
		final Plottable other = arg0;
		return this.getName().compareTo(other.getName());
	}

	@Override
	final public WorldArea getBounds() {
		return null;
	}

	/**
	 * find out where our coastline file is
	 *
	 * @return stream pointing at the coastline file
	 */
	protected InputStream getCoastLineInput() {
		InputStream res = null;

		// hmm, see if there is a full file-location to use
		String fProp = _myParent.getProperty(PREF_NAME);

		if (fProp == null || fProp.equals(""))
			fProp = FILENAME;

		final File testFile = new File(fProp);
		if (testFile.exists()) {
			try {
				res = new FileInputStream(fProp);
			} catch (final FileNotFoundException e) {
				// try getting the file from classloader path
				if (res == null) {
					_myParent.logError(ToolParent.ERROR, "Coastline file could not be loaded from file system", null);
				}
			}
		} else {
			// not in the normal file-system, see if it's packed into the app jar
			_myParent.logError(ToolParent.INFO, "Coastline file not found,trying to load from classloader", null);
			res = getClass().getClassLoader().getResourceAsStream("/World.dat");
			if (res == null) {
				_myParent.logError(ToolParent.ERROR, "Coastline file could not be loaded from class loader", null);
			}
		}
		return res;
	}

	final public Color getColor() {
		return _myColor;
	}

	@Override
	final public Editable.EditorType getInfo() {
		if (_myEditor == null)
			_myEditor = new CoastPainterInfo(this);

		return _myEditor;
	}

	@Override
	final public String getName() {
		String res = "Coast plotter";
		if (_myCoast == null)
			res = res + ": empty";
		else
			res = res + ": ready";

		return res;
	}

	@Override
	final public boolean getVisible() {
		return _visible;
	}

	@Override
	final public boolean hasEditor() {
		return true;
	}

	/**
	 * load the data (in a separate thread of course)
	 */
	final public void initData() {
		if (!_loading)
			if (_myCoast == null) {
				// start loading data, in a new thread
				final Thread runner = new Thread(this);
				runner.setPriority(Thread.MIN_PRIORITY);
				runner.start();
			}
	}

	@Override
	final public void paint(final CanvasType dest) {
		// and get on with the painting
		if (_myCoast != null) { // check we have data
			if (_visible) // check we are visible
				if (dest.getProjection().getDataArea() != null) // check the plot has
				// data
				{
					// draw to the canvas
					CoastSegment cs = null;
					final PlainProjection proj = dest.getProjection();
					final WorldArea dArea = proj.getVisibleDataArea();

					dest.setColor(_myColor);

					// get ready to loop through
					final Iterator<CoastSegment> iterator = _myCoast.iterator();
					while (iterator.hasNext()) {
						cs = iterator.next();
						boolean firstPoint = true;
						final Point lastP = new Point();

						// see of this section of coastline is in our area
						if (cs.getBounds().overlaps(dArea)) {
							// so, it is visible, let's draw it
							for (int j = 0; j < cs.size(); j++) {
								// get the next position
								final WorldLocation loc = cs.elementAt(j);

								// see if this is a point we are interested in
								{
									if (firstPoint) {
										final Point tmp = proj.toScreen(loc);
										lastP.move(tmp.x, tmp.y);
										firstPoint = false;
									} else {
										final Point thisP = proj.toScreen(loc);

										dest.drawLine(lastP.x, lastP.y, thisP.x, thisP.y);
										lastP.move(thisP.x, thisP.y);
									}

								}

							}

						}
					}
				}
		}
	}

	@Override
	final public double rangeFrom(final MWC.GenericData.WorldLocation other) {
		return INVALID_RANGE;
	}

	final public void resizedEvent(final PlainProjection theProj, final Dimension newScreenArea) {
		// not really interested, although we could use this
		// to keep an internal (threaded) eye on what sections are visible
	}

	@Override
	final public void run() {
		InputStream fs = null;
		// load our own coastline
		try {
			// we will have to read it in from file
			fs = getCoastLineInput();

			if (fs != null) {

				long tNow = System.currentTimeMillis();
				_myCoast = new Coastline(fs);

				tNow = System.currentTimeMillis() - tNow;

				if (_myParent != null)
					_myParent.logError(ToolParent.INFO, "Coastline loaded after: " + tNow + " millis", null);
			} else {
				if (_myParent != null)
					_myParent.logError(ToolParent.ERROR, "File not available. Coastline not loaded.", null);
			}
		} catch (final ParseException e) {
			final String msg = "Can't read world file, is it a suitable file?";
			if (_myParent != null)
				_myParent.logError(ToolParent.ERROR, msg + ":" + e.getMessage(), null);
			else
				Trace.trace(msg + ":" + e.getLocalizedMessage(), false);

			// also, clear the my_coast object - so we can give it a second try if the
			// user fixes the problem
			_myCoast = null;
		} catch (final Exception e) {
			if (_myParent != null)
				_myParent.logError(ToolParent.ERROR, "World file not found, coastlines not available:" + e.getMessage(),
						null);
			else
				Trace.trace("World file not found, coastlines not available:" + e.getLocalizedMessage(), false);

			// also, clear the my_coast object - so we can give it a second try if the
			// user fixes the problem
			_myCoast = null;
		} finally {
			// close the file
			if (fs != null) {
				try {
					fs.close();
				} catch (final IOException e) {
					e.printStackTrace();
				}
			}
		}

		_loading = false;
	}

	final public void setColor(final Color val) {
		_myColor = val;
	}

	@Override
	final public void setVisible(final boolean val) {
		_visible = val;
	}

	/**
	 * return this item as a string
	 */
	@Override
	final public String toString() {
		return getName();
	}
}
