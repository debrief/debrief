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

package Debrief.GUI.Tote.Painters;

// Copyright MWC 1999, Debrief 3 Project

import java.awt.Color;
import java.awt.FontMetrics;
import java.awt.Point;
import java.awt.Rectangle;
import java.beans.PropertyDescriptor;

import Debrief.Wrappers.FixWrapper;
import MWC.GUI.Editable;
import MWC.GUI.Properties.BoundedInteger;
import MWC.GUI.Properties.FractionPropertyEditor;
import MWC.GenericData.Duration;
import MWC.GenericData.HiResDate;
import MWC.GenericData.Watchable;
import MWC.GenericData.WatchableList;
import MWC.GenericData.WorldArea;
import MWC.GenericData.WorldLocation;
import MWC.GenericData.WorldVector;

public final class SnailDrawFix implements SnailPainter.drawHighLight, Editable {

	public static final class SnailFixPainterInfo extends Editable.EditorType {

		public SnailFixPainterInfo(final SnailDrawFix data) {
			super(data, "Snail Painter", "");
		}

		@Override
		public final PropertyDescriptor[] getPropertyDescriptors() {
			try {
				final PropertyDescriptor[] res = {
						displayProp("LinkPositions", "Link positions", "whether to join the points in the trail"),
						displayProp("PlotTrackName", "Plot track name", "whether to plot the name of the track"),
						displayProp("FadePoints", "Fade points", "whether the trails should fade to black"),
						displayProp("PointSize", "Point size", "the size of the points in the trail"),
						displayProp("TrailLength", "Trail length", "the length of trail to draw"),
						displayProp("VectorStretch", "Vector stretch",
								"how far to stretch the speed vector (pixels per knot)"), };

				res[5].setPropertyEditorClass(FractionPropertyEditor.class);

				return res;
			} catch (final Exception e) {
				MWC.Utilities.Errors.Trace.trace(e);
				return super.getPropertyDescriptors();
			}

		}

	}

	/**
	 * keep a copy of the track plotter we are using
	 */
	private final SnailDrawTrack _trackPlotter = new SnailDrawTrack();

	/**
	 * keep a copy of the requested point size
	 */
	private int _pointSize;

	/**
	 * do we draw in the track/vessel name?
	 */
	private boolean _plotName;

	/**
	 * the 'stretch' factor to put on the speed vector (factor to apply to the speed
	 * vector, in pixels)
	 */
	private double _vectorStretch;

	/**
	 * our editor
	 */
	transient private Editable.EditorType _myEditor = null;

	/**
	 * the name we display when shown in an editor (which may initially be Snail or
	 * Relative)
	 */
	private final String _myName;

	/*******************************************************
	 * constructor
	 ******************************************************/
	public SnailDrawFix(final String name) {
		_myName = name;
	}

	@Override
	public final boolean canPlot(final Watchable wt) {
		boolean res = false;

		if (wt instanceof Debrief.Wrappers.FixWrapper) {
			res = true;
		}
		return res;
	}

	///////////////////////////////////
	// member functions
	//////////////////////////////////
	@Override
	public final java.awt.Rectangle drawMe(final MWC.Algorithms.PlainProjection proj, final java.awt.Graphics dest,
			final WatchableList list, final Watchable watch, final SnailPainter parent, final HiResDate dtg,
			final java.awt.Color backColor) {
		Rectangle thisR = null;

		dest.setXORMode(backColor);

// get a pointer to the fix
		final FixWrapper fix = (FixWrapper) watch;

		// get the colour of the track
		final Color col = fix.getColor();
		dest.setColor(col);

// produce the centre point
		final Point p = new Point(proj.toScreen(fix.getLocation()));

// see if we are in symbol plotting mode
		final Debrief.GUI.Tote.Painters.Highlighters.PlotHighlighter thisHighlighter = parent
				.getCurrentPrimaryHighlighter();
		if (thisHighlighter instanceof Debrief.GUI.Tote.Painters.Highlighters.SymbolHighlighter) {
			// just plot away!
			thisHighlighter.highlightIt(proj, dest, list, watch, true);

			// work out the area covered
			final WorldArea wa = watch.getBounds();
			final WorldLocation tl = wa.getTopLeft();
			final WorldLocation br = wa.getBottomRight();
			final Point pTL = new Point(proj.toScreen(tl));
			final Point pBR = new Point(proj.toScreen(br));
			final Rectangle thisArea = new java.awt.Rectangle(pTL);
			thisArea.add(pBR);
			thisR = thisArea;

		} else {
			// plot the pointy vector thingy

			// get the current area of the watchable
			final WorldArea wa = watch.getBounds();
			// convert to screen coordinates
			final Point tl = new Point(proj.toScreen(wa.getTopLeft()));
			final Point br = new Point(proj.toScreen(wa.getBottomRight()));

			final int mySize = _pointSize;

			// get the width
			final int x = tl.x - mySize;
			final int y = tl.y - mySize;
			final int wid = (br.x - tl.x) + mySize * 2;
			final int ht = (br.y - tl.y) + mySize * 2;

			// represent this area as a rectangle
			thisR = new Rectangle(x, y, wid, ht);

			// plot the rectangle anyway
			dest.drawOval(x, y, wid, ht);

			// get the fix to draw itself

			// create our own canvas object (don't bother - do it all from the Track, so we
			// know
			// the correct size of the resulting object
//      final CanvasAdaptor cad = new CanvasAdaptor(proj, dest);

			// and do the paint
			// fix.paintMe(cad);

			// and now plot the vector
			final double crse = watch.getCourse();
			final double spd = watch.getSpeed();

			//
			final int dx = (int) (Math.sin(crse) * mySize * spd * _vectorStretch);
			final int dy = (int) (Math.cos(crse) * mySize * spd * _vectorStretch);

			// produce the end of the stick (just to establish the length in data units)
			final Point p2 = new Point(p.x + dx, p.y - dy);

			// how long is the stalk in data units?
			final WorldLocation w3 = proj.toWorld(p2);
			final double len = w3.rangeFrom(fix.getLocation());

			// now sort out the real end of this stalk
			final WorldLocation stalkEnd = fix.getLocation().add(new WorldVector(crse, len, 0));
			// and get this in screen coordinates
			final Point pStalkEnd = proj.toScreen(stalkEnd);

			// and plot the stalk itself
			dest.drawLine(p.x, p.y, pStalkEnd.x, pStalkEnd.y);

			// extend the area covered to include the stick
			thisR.add(p2);

		}

		// draw the trailing dots
		final java.awt.Rectangle dotsArea = _trackPlotter.drawMe(proj, dest, watch, parent, dtg, backColor);

		// extend the rectangle, if necesary
		if (dotsArea != null)
			thisR.add(dotsArea);

		// plot the track name
		if (_plotName) {
			final String msg = fix.getTrackWrapper().getName();

			// shift the centre point across a bit
			p.translate(5, 0);

			// HACK: TRY TO PAINT THIS IN
			dest.setXORMode(Color.black);

			// and draw the text
			dest.drawString(msg, p.x, p.y);

			// somehow we need to include this extended area
			final FontMetrics fm = dest.getFontMetrics();

			final int sWid = fm.stringWidth(msg);

			// shift from the start of the string
			p.translate(sWid, 0);

			// and add to the limits rectangle
			thisR.add(p);
		}

// set the width
//    if(dest instanceof CanvasType)
//    {
//      CanvasType ct = (CanvasType)dest;
//      ct.setLineWidth(1);
//    }
//    if(dest instanceof Graphics2D)
//    {
//      Graphics2D g2 = (Graphics2D)dest;
//      BasicStroke bs = new BasicStroke(1);
//    }

		return thisR;
	}

	public final boolean getFadePoints() {
		return _trackPlotter.getFadePoints();
	}

	@Override
	public final Editable.EditorType getInfo() {
		if (_myEditor == null)
			_myEditor = new SnailFixPainterInfo(this);

		return _myEditor;
	}

	//////////////////////////////////////////////////////////
	// accessors for editable parameters
	/////////////////////////////////////////////////////////

	public final boolean getLinkPositions() {
		return _trackPlotter.getJoinPositions();
	}

	@Override
	public final String getName() {
		return _myName;
	}

	/**
	 * whether to plot in the name of the vessel
	 */
	public final boolean getPlotTrackName() {
		return _plotName;
	}

	/**
	 * point size of symbols (pixels)
	 */
	public final BoundedInteger getPointSize() {
		return new BoundedInteger(_trackPlotter.getPointSize(), 1, 20);
	}

	/**
	 * length of trail to plot
	 */
	public final Duration getTrailLength() {
		return new Duration(_trackPlotter.getTrailLength().longValue(), Duration.MICROSECONDS);
	}

	/**
	 * how much to stretch the vector
	 */
	public final double getVectorStretch() {
		return _vectorStretch;
	}

	@Override
	public final boolean hasEditor() {
		return true;
	}

	public final void setFadePoints(final boolean val) {
		_trackPlotter.setFadePoints(val);
	}

	public final void setLinkPositions(final boolean val) {
		_trackPlotter.setJoinPositions(val);
	}

	/**
	 * whether to plot in the name of the vessel
	 */
	public final void setPlotTrackName(final boolean val) {
		_plotName = val;
	}

	/**
	 * size of points to draw (pixels)
	 */
	public final void setPointSize(final BoundedInteger val) {

		_trackPlotter.setPointSize(val.getCurrent());
		_pointSize = val.getCurrent();
	}

	/**
	 * length of trail to draw
	 */
	public final void setTrailLength(final Duration len) {
		_trackPlotter.setTrailLength(new Long((long) len.getValueIn(Duration.MICROSECONDS)));
	}

	//////////////////////////////////////////////////////////
	// nested editable class
	/////////////////////////////////////////////////////////

	/**
	 * how much to stretch the vector
	 */
	public final void setVectorStretch(final double val) {
		_vectorStretch = val;
	}

	@Override
	public final String toString() {
		return getName();
	}
}
