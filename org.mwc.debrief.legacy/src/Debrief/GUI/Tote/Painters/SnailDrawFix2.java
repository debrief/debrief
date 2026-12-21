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

import Debrief.GUI.Tote.AnalysisTote;
import Debrief.GUI.Tote.Painters.SnailPainter2.ColorFadeCalculator;
import Debrief.GUI.Tote.Painters.Highlighters.PlotHighlighter;
import Debrief.GUI.Tote.Painters.Highlighters.PlotHighlighter.RectangleHighlight;
import Debrief.GUI.Tote.Painters.Highlighters.SymbolHighlighter;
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

public final class SnailDrawFix2 implements SnailPainter2.drawHighLight2, Editable {

	public static final class SnailFixPainterInfo extends Editable.EditorType {

		public SnailFixPainterInfo(final SnailDrawFix2 data) {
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
	private final SnailDrawTrack2 _trackPlotter = new SnailDrawTrack2();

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

	/*
	 * We are storing the tote to retrieve the properties of the highlighter
	 * specified by the user.
	 */
	private final AnalysisTote _theTote;

	/*******************************************************
	 * constructor
	 ******************************************************/
	public SnailDrawFix2(final String name, final AnalysisTote theTote) {
		_myName = name;
		_theTote = theTote;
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
			final WatchableList list, final Watchable watch, final TotePainter parent, final HiResDate dtg,
			final ColorFadeCalculator fader) {
		Rectangle thisR = null;

		// get a pointer to the fix
		final FixWrapper fix = (FixWrapper) watch;

		// get the colour of the track
		final Color snailColor = fix.getColor();
		Color selectedColor = fix.getColor();
		int selectedSize = _pointSize;

		if (_theTote != null) {
			final PlotHighlighter highlighter = _theTote.getCurrentHighlighter();
			if (highlighter instanceof RectangleHighlight) {
				selectedColor = ((RectangleHighlight) highlighter).getColor();
				selectedSize = ((RectangleHighlight) highlighter).getSize().getCurrent();
			} else if (highlighter instanceof SymbolHighlighter) {
				// Are we using the symbol highlighter?? I think not, let's add this just in
				// case. Saul
				selectedColor = ((SymbolHighlighter) highlighter).getColor();
				selectedSize = (int) ((SymbolHighlighter) highlighter).getScale();
			}
		}
		dest.setColor(snailColor);

		// is this item even visible?
		if (!watch.getVisible()) {
			return thisR;
		}

		final Point screenPos = proj.toScreen(fix.getLocation());

		// handle instance where screen layout means plot isn't actually visible,
		// and we don't get a screen position
		if (screenPos != null) {

			// produce the centre point
			final Point p = new Point(screenPos);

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
				final Point tlPos = proj.toScreen(wa.getTopLeft());
				final Point brPos = proj.toScreen(wa.getBottomRight());

				final Point tl = new Point(tlPos);
				final Point br = new Point(brPos);

				final int mySize = selectedSize;

				// get the width
				final int x = tl.x - mySize;
				final int y = tl.y - mySize;
				final int wid = (br.x - tl.x) + mySize * 2;
				final int ht = (br.y - tl.y) + mySize * 2;

				// represent this area as a rectangle
				thisR = new Rectangle(x, y, wid, ht);

				dest.setColor(selectedColor);
				// plot the rectangle anyway
				dest.drawOval(x, y, wid, ht);

				dest.setColor(snailColor);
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
			final java.awt.Rectangle dotsArea = _trackPlotter.drawMe(proj, dest, watch, parent, watch.getTime(), fader);

			// extend the rectangle, if necesary
			if (dotsArea != null) {
				thisR.add(dotsArea);
			}

			// plot the track name
			if (_plotName) {
				final String msg = fix.getTrackWrapper().getName();

				// shift the centre point across a bit
				p.translate(5, 0);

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
		}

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
