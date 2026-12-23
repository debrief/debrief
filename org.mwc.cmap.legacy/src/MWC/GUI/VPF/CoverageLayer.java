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

package MWC.GUI.VPF;

// Copyright MWC 1999, Debrief 3 Project

import java.awt.Dimension;
import java.awt.Point;
import java.beans.IntrospectionException;
import java.beans.PropertyDescriptor;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Hashtable;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.bbn.openmap.layer.vpf.CoverageAttributeTable;
import com.bbn.openmap.layer.vpf.CoverageTable;
import com.bbn.openmap.layer.vpf.LibrarySelectionTable;
import com.bbn.openmap.layer.vpf.VPFFeatureGraphicWarehouse;
import com.bbn.openmap.layer.vpf.VPFGraphicWarehouse;

import MWC.GUI.CanvasType;
import MWC.GUI.Editable;
import MWC.GenericData.WorldLocation;

public class CoverageLayer extends MWC.GUI.BaseLayer {

	///////////////////////////////////////////////////
	// member variables
	///////////////////////////////////////////////////

	/////////////////////////////////
	// a specific instance of coverage layer which plots data which has
	// been read from a reference directory
	/////////////////////////////////
	public static class ReferenceCoverageLayer extends CoverageLayer {
		//
		public class FeaturePainterInfo extends Editable.EditorType implements Serializable {

			/**
				 *
				 */
			private static final long serialVersionUID = 1L;

			public FeaturePainterInfo(final ReferenceCoverageLayer data) {
				super(data, data.getName(), "");
			}

			@Override
			public PropertyDescriptor[] getPropertyDescriptors() {
				try {
					final PropertyDescriptor[] res = { prop("Color", "the Color to draw this Feature"),
							prop("Visible", "whether this feature is visible"),
							displayProp("DrawText", "Draw text", "whether to draw text"),
							displayProp("DrawLine", "Draw line", "whether to paint lines"), };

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

		/**
		 * the feature list we want to plot
		 */
		FeaturePainter _myFeature;

		transient private Editable.EditorType _myEditor1;

		/**
		 * the name of this feature
		 */
		private final String _featureType;

		/**
		 * whether to draw lines for this feature
		 */
		private boolean _drawLine = true;

		/**
		 * whether to draw text for this feature
		 */
		private boolean _drawText = true;

		public ReferenceCoverageLayer(final LibrarySelectionTable LST, final VPFGraphicWarehouse warehouse,
				final String coverageType, final String featureType, final String description,
				final FeaturePainter theFeature) {
			super(LST, warehouse, coverageType);

			_myFeature = theFeature;
			_featureType = featureType;

			setName(description);
		}

		/**
		 * paint operation, used to hide whether this class does a drawTile, or a
		 * drawFeature
		 */
		@Override
		protected void doDraw(final LibrarySelectionTable lst, final int scale, final int screenwidth,
				final int screenheight, final String covname, final VPFFeatureGraphicWarehouse warehouse,
				final com.bbn.openmap.LatLonPoint ll1, final com.bbn.openmap.LatLonPoint ll2) {
			// set the painting characteristics in the painting warehouse
			super._myWarehouse.setCoastlinePainting(new Boolean(_drawText), new Boolean(_drawLine));

			// draw tile by tile
			lst.drawTile(scale, screenwidth, screenheight, covname, warehouse, ll1, ll2);

			// clear the painting characteristics in the painting warehouse
			super._myWarehouse.setCoastlinePainting(null, null);

		}

		public java.awt.Color getColor() {
			return _myFeature.getColor();
		}

		public boolean getDrawLine() {
			return _drawLine;
		}

		public boolean getDrawText() {
			return _drawText;
		}

		/**
		 * accessor to get the list of features we want to plot
		 */
		@Override
		protected Hashtable<String, FeaturePainter> getFeatureHash() {
			final Hashtable<String, FeaturePainter> res = new Hashtable<String, FeaturePainter>();
			res.put(_featureType, _myFeature);
			return res;
		}

		@Override
		public Editable.EditorType getInfo() {
			if (_myEditor1 == null)
				_myEditor1 = new FeaturePainterInfo(this);

			return _myEditor1;
		}

		public void setColor(final java.awt.Color color) {
			_myFeature.setColor(color);
		}

		public void setDrawLine(final boolean val) {
			_drawLine = val;
		}

		public void setDrawText(final boolean val) {
			_drawText = val;
		}

	}

	/**
		 *
		 */
	private static final long serialVersionUID = 1L;

	/**
	 * the library selection table we view
	 */
	transient LibrarySelectionTable _myLST = null;

	/**
	 * the graphic warehouse, which does the plotting for us
	 */
	DebriefFeatureWarehouse _myWarehouse;

	/**
	 * the type of coverage we are plotting
	 */
	private String _myType = null;

	///////////////////////////////////////////////////
	// constructor
	///////////////////////////////////////////////////

	/**
	 * the list of features which we pass to the painter
	 */
	private Hashtable<String, FeaturePainter> _myFeatureHash;

	/**
	 * the types of feature we've already reported as having no data
	 */
	private final Set<String> _notDrawn = new HashSet<String>();

	/**
	 * the positions of point features, read when first shown
	 */
	private transient Map<String, List<WorldLocation>> _points;

	public CoverageLayer(final LibrarySelectionTable LST, final VPFGraphicWarehouse warehouse,
			final String coverageType) {
		_myType = coverageType;

		setVisible(false);

		// store the other data
		_myWarehouse = (DebriefFeatureWarehouse) warehouse;
		_myLST = LST;

		try {
			if (_myLST != null)
				setName(_myLST.getDescription(_myType));
		} catch (final Exception fe) {
			fe.printStackTrace();
		}
	}

	@SuppressWarnings({ "rawtypes" })
	public CoverageLayer(final LibrarySelectionTable LST, final VPFGraphicWarehouse warehouse,
			final String coverageType, final CoverageAttributeTable cat) {

		this(LST, warehouse, coverageType);

		// we now pass through the coverages, adding a feature painter for each layer
		// now get the features inside this coverage
		final CoverageTable ct = cat.getCoverageTable(_myType);

		// get the list of features in this coverage
		final Hashtable hash = ct.getFeatureTypeInfo();

		try {
			final Enumeration enumer = hash.keys();
			while (enumer.hasMoreElements()) {
				final String thisFeature = (String) enumer.nextElement();

				final String description = _myLST.getDescription(thisFeature);
				final FeaturePainter fp = new FeaturePainter(thisFeature, description,
						FeaturePainter.defaultColorFor(_myType));
				this.add(fp);
			}
		} catch (final Exception e) {
			e.printStackTrace();
		}
	}

	/**
	 * whether this type of BaseLayer is able to have shapes added to it
	 *
	 * @return
	 */
	@Override
	public boolean canTakeShapes() {
		return false;
	}

	/**
	 * paint operation, used to hide whether this class does a drawTile, or a
	 * drawFeature.
	 * <p>
	 * The features are drawn one type at a time. A coverage can list types that it
	 * has no data for, and OpenMap fails when it's asked for one of those. That
	 * mustn't stop the other types from being drawn.
	 */
	protected void doDraw(final LibrarySelectionTable lst, final int scale, final int screenwidth,
			final int screenheight, final String covname, final VPFFeatureGraphicWarehouse warehouse,
			final com.bbn.openmap.LatLonPoint ll1, final com.bbn.openmap.LatLonPoint ll2) {
		final Hashtable<String, FeaturePainter> allFeatures = getFeatureHash();

		// the warehouse puts the visible ones in order: areas, text, then lines
		final List<String> visible = new ArrayList<String>(_myWarehouse.getFeatures());
		try {
			for (final String feature : visible) {
				final Hashtable<String, FeaturePainter> justThis = new Hashtable<String, FeaturePainter>();
				justThis.put(feature, allFeatures.get(feature));
				_myWarehouse.setCurrentFeatures(justThis);
				try {
					lst.drawFeatures(scale, screenwidth, screenheight, covname, warehouse, ll1, ll2);
				} catch (final NullPointerException | IndexOutOfBoundsException e) {
					// we get here on every repaint, so only mention it once
					if (_notDrawn.add(feature)) {
						MWC.Utilities.Errors.Trace.trace("VPF: no data to draw for " + allFeatures.get(feature).getName()
								+ " (" + feature + ") in " + covname, false);
					}
				}
			}
		} finally {
			_myWarehouse.setCurrentFeatures(allFeatures);
		}
	}

	/**
	 * accessor to get the list of features we want to plot
	 */
	protected Hashtable<String, FeaturePainter> getFeatureHash() {
		if (_myFeatureHash == null) {
			_myFeatureHash = new Hashtable<String, FeaturePainter>();
			final Enumeration<Editable> enumer = this.elements();
			while (enumer.hasMoreElements()) {
				final FeaturePainter fp = (FeaturePainter) enumer.nextElement();
				_myFeatureHash.put(fp.getFeatureType(), fp);
			}
		}

		return _myFeatureHash;
	}

	/**
	 * get the coverage type
	 */
	public String getType() {
		return _myType;
	}

	@Override
	public void paint(final CanvasType g) {

		// check we are visible
		if (!getVisible())
			return;

		if (_myLST == null) {
			System.err.println("No LST for:" + _myType);
		} else {
			final float oldWid = g.getLineWidth();
			g.setLineWidth(this.getLineThickness());

			final MWC.GenericData.WorldArea area = g.getProjection().getVisibleDataArea();

			// check that an area has been created
			if (area == null)
				return;

			// get the feature list
			final Hashtable<String, FeaturePainter> _myFeatures = getFeatureHash();

			// put our data into the warehouse
			_myWarehouse.setCurrentFeatures(_myFeatures);

			_myWarehouse.setCanvas(g);

			// SPECIAL PROCESSING
			// we determine the bounds of the visible area, but on occasion the perspective
			// means that areas further from the equator are shown on the plot but they're
			// outside what's described as the visible area. So, ensure the bounds rectangle
			// represents the outer corners of the area

			// top left
			final Dimension scr = g.getProjection().getScreenArea();
			final WorldLocation tl2 = new WorldLocation(g.getProjection().toWorld(new Point(0, 0)));
			final WorldLocation tl2a = new WorldLocation(g.getProjection().toWorld(new Point(0, scr.height)));
			tl2.setLong(Math.min(tl2.getLong(), tl2a.getLong()));
			tl2.setLat(tl2.getLat());

			// bottom right
			final WorldLocation br2 = new WorldLocation(g.getProjection().toWorld(new Point(scr.width, 0)));
			final WorldLocation br2a = new WorldLocation(g.getProjection().toWorld(new Point(scr.width, scr.height)));
			br2.setLong(Math.max(br2.getLong(), br2a.getLong()));
			br2.setLat(br2a.getLat());

			// put the coordinates into bbn objects
			final com.bbn.openmap.LatLonPoint tlp = new com.bbn.openmap.LatLonPoint(tl2.getLat(), tl2.getLong());
			final com.bbn.openmap.LatLonPoint brp = new com.bbn.openmap.LatLonPoint(br2.getLat(), br2.getLong());

			// how many yards wide is this?
			final int data_wid = (int) MWC.Algorithms.Conversions.Degs2Yds(area.getWidth());

			final java.awt.Dimension dim = g.getProjection().getScreenArea();

			// catch the occasional error we get when first paining a new layer
			try {
				// and start the repaint
				doDraw(_myLST, data_wid, dim.width, dim.height, _myType, _myWarehouse, tlp, brp);
				drawPoints(g, area);
			} catch (final java.lang.NullPointerException ne) {
				MWC.Utilities.Errors.Trace.trace("Error painting VPF for first time", false);
			}

			g.setLineWidth(oldWid);
		}

	}

	/**
	 * draw the visible point features, which OpenMap doesn't draw for us
	 */
	private void drawPoints(final CanvasType g, final MWC.GenericData.WorldArea area) {
		final Enumeration<Editable> features = elements();
		while (features.hasMoreElements()) {
			final Editable next = features.nextElement();
			if (!(next instanceof FeaturePainter) || !((FeaturePainter) next).getVisible()) {
				continue;
			}
			final FeaturePainter painter = (FeaturePainter) next;
			final List<WorldLocation> points = getPoints(painter.getFeatureType());
			if (points.isEmpty()) {
				continue;
			}
			g.setColor(painter.getColor());
			for (final WorldLocation point : points) {
				if (area.contains(point)) {
					final Point pt = g.toScreen(point);
					if (pt != null) {
						g.fillOval(pt.x - POINT_RADIUS, pt.y - POINT_RADIUS, 2 * POINT_RADIUS, 2 * POINT_RADIUS);
					}
				}
			}
		}
	}

	/**
	 * how big to draw a point feature, in pixels
	 */
	private static final int POINT_RADIUS = 3;

	/**
	 * @return the positions of this point feature. Empty if it isn't one
	 */
	List<WorldLocation> getPoints(final String featureType) {
		if (_points == null) {
			_points = new HashMap<String, List<WorldLocation>>();
		}
		List<WorldLocation> res = _points.get(featureType);
		if (res == null) {
			res = new ArrayList<WorldLocation>();
			try {
				final CoverageAttributeTable cat = findCAT();
				if (cat != null && cat.getCoverageTable(_myType) != null) {
					res = PointFeatureReader.read(cat.getCoverageTable(_myType).getDataPath(), cat, featureType);
				}
			} catch (final com.bbn.openmap.io.FormatException | RuntimeException e) {
				MWC.Utilities.Errors.Trace.trace(e, "VPF: unable to read points for " + featureType);
			}
			_points.put(featureType, res);
		}
		return res;
	}

	/**
	 * @return the coverage table of the library that holds our coverage
	 */
	private CoverageAttributeTable findCAT() throws com.bbn.openmap.io.FormatException {
		if (_myLST == null) {
			return null;
		}
		for (final String library : _myLST.getLibraryNames()) {
			final CoverageAttributeTable cat = _myLST.getCAT(library);
			if (cat != null && cat.getCoverageTable(_myType) != null) {
				return cat;
			}
		}
		return null;
	}

	/**
	 * set the description of this coverage
	 */
	public void setDescription(final String desc) {
		setName(desc);
	}

	/**
	 * set the library selection table, to allow deferred creation
	 */
	public void setLST(final LibrarySelectionTable lst) {
		_myLST = lst;
	}

}
