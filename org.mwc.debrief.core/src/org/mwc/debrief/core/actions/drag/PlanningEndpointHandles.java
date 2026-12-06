/*******************************************************************************
 * Debrief - the Open Source Maritime Analysis Application
 * http://debrief.info
 *
 * (C) 2000-2026, Deep Blue C Technology Ltd
 *
 * This library is free software; you can redistribute it and/or
 * modify it under the terms of the Eclipse Public License v1.0
 * (http://www.eclipse.org/legal/epl-v10.html)
 *
 * This library is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.
 *******************************************************************************/

package org.mwc.debrief.core.actions.drag;

import java.util.List;

import org.eclipse.swt.SWT;
import org.eclipse.swt.events.DisposeListener;
import org.eclipse.swt.events.MouseTrackAdapter;
import org.eclipse.swt.events.MouseTrackListener;
import org.eclipse.swt.events.PaintListener;
import org.eclipse.swt.graphics.Color;
import org.eclipse.swt.graphics.GC;
import org.eclipse.swt.widgets.Control;
import org.mwc.cmap.plotViewer.editors.chart.SWTCanvas;
import org.mwc.cmap.plotViewer.editors.chart.SWTChart;

import Debrief.Wrappers.CompositeTrackWrapper;
import Debrief.Wrappers.FixWrapper;
import Debrief.Wrappers.Track.PlanningSegment;
import MWC.GUI.Layers;
import MWC.GenericData.WorldLocation;

/**
 * Draws a handle on the end of each planning leg that the Drag Component tool
 * can drag, on one chart. Each chart in Drag Component mode has its own
 * instance, so the hover and drag state of one chart never shows on another.
 *
 * <p>
 * The handles are painted after the chart, from the current model and
 * projection, so they follow zoom, pan, visibility changes and recalculated
 * legs on the next repaint. They are only a picture: hit testing stays with
 * {@link MWC.GUI.Shapes.FindNearest}.
 * </p>
 */
public class PlanningEndpointHandles {

	/**
	 * the side of a handle, in pixels, when it's just available
	 */
	public static final int HANDLE_SIZE = 10;

	/**
	 * the side of a handle, in pixels, when the cursor is over it or it's being
	 * dragged
	 */
	public static final int EMPHASIS_SIZE = 14;

	/**
	 * the side of the dot in the middle of an emphasised handle
	 */
	private static final int DOT_SIZE = 4;

	/**
	 * draw one handle: a white square with a black outline, so it shows on light
	 * and dark backgrounds and against any track colour. The emphasised handle is
	 * bigger, has a thicker outline and a black dot in the middle, so it differs
	 * in shape as well as size.
	 *
	 * @param gc         where to draw
	 * @param x          the centre, in screen pixels
	 * @param y          the centre, in screen pixels
	 * @param emphasised whether the cursor is over it or it's being dragged
	 */
	public static void drawHandle(final GC gc, final int x, final int y, final boolean emphasised) {
		final Color black = gc.getDevice().getSystemColor(SWT.COLOR_BLACK);
		final Color white = gc.getDevice().getSystemColor(SWT.COLOR_WHITE);

		final Color oldFore = gc.getForeground();
		final Color oldBack = gc.getBackground();
		final int oldWidth = gc.getLineWidth();
		final int oldStyle = gc.getLineStyle();

		final int size = emphasised ? EMPHASIS_SIZE : HANDLE_SIZE;
		final int left = x - size / 2;
		final int top = y - size / 2;

		gc.setBackground(white);
		gc.fillRectangle(left, top, size, size);

		gc.setForeground(black);
		gc.setLineStyle(SWT.LINE_SOLID);
		gc.setLineWidth(emphasised ? 3 : 2);
		// drawRectangle covers width + 1 pixels, so take one off to keep the size
		gc.drawRectangle(left, top, size - 1, size - 1);

		if (emphasised) {
			gc.setBackground(black);
			gc.fillRectangle(x - DOT_SIZE / 2, y - DOT_SIZE / 2, DOT_SIZE, DOT_SIZE);
		}

		gc.setForeground(oldFore);
		gc.setBackground(oldBack);
		gc.setLineWidth(oldWidth);
		gc.setLineStyle(oldStyle);
	}

	private final SWTChart _chart;

	private final SWTCanvas _canvas;

	private final Control _control;

	/**
	 * the leg whose handle the cursor is over (null for none)
	 */
	private PlanningSegment _hoverSegment;

	/**
	 * whether the hovered leg is being dragged
	 */
	private boolean _dragging;

	private boolean _disposed;

	private final PaintListener _painter = e -> paintHandles(e.gc);

	private final MouseTrackListener _exitListener = new MouseTrackAdapter() {
		@Override
		public void mouseExit(final org.eclipse.swt.events.MouseEvent e) {
			if (!_dragging) {
				setHover(null);
			}
		}
	};

	private final DisposeListener _disposeListener = e -> _disposed = true;

	/**
	 * start drawing handles on this chart
	 *
	 * @param chart  the chart whose layers we mark
	 * @param canvas the chart's canvas
	 */
	public PlanningEndpointHandles(final SWTChart chart, final SWTCanvas canvas) {
		_chart = chart;
		_canvas = canvas;
		_control = canvas.getCanvas();
		_control.addPaintListener(_painter);
		_control.addMouseTrackListener(_exitListener);
		_control.addDisposeListener(_disposeListener);
		_control.redraw();
	}

	/**
	 * stop drawing handles, and repaint the chart without them
	 */
	public void dispose() {
		if (_disposed) {
			return;
		}
		_disposed = true;
		_hoverSegment = null;
		_dragging = false;
		if (!_control.isDisposed()) {
			_control.removePaintListener(_painter);
			_control.removeMouseTrackListener(_exitListener);
			_control.removeDisposeListener(_disposeListener);
			_control.redraw();
		}
	}

	/**
	 * @return whether this chart's canvas has gone, or we've been disposed
	 */
	public boolean isDisposed() {
		return _disposed || _control.isDisposed();
	}

	/**
	 * draw the handle of the leg being dragged, where it is now. The drag preview
	 * moves the leg after the handles have been painted, so it calls this once it
	 * has.
	 *
	 * @param gc where to draw
	 */
	public void paintDraggedHandle(final GC gc) {
		if (!_dragging || isDisposed()) {
			return;
		}
		paintHandle(gc, _hoverSegment, true);
	}

	private void paintHandle(final GC gc, final PlanningSegment segment, final boolean emphasised) {
		final FixWrapper end = CompositeTrackWrapper.getDraggableEndFix(segment);
		if (end == null) {
			return;
		}
		final WorldLocation loc = end.getLocation();
		final java.awt.Point pt = _canvas.toScreen(loc);
		if (pt == null) {
			// the projection can't place it this time round
			return;
		}
		drawHandle(gc, pt.x, pt.y, emphasised);
	}

	private void paintHandles(final GC gc) {
		if (isDisposed()) {
			return;
		}
		final Layers layers = _chart.getLayers();
		if (layers == null) {
			return;
		}
		final List<PlanningSegment> segments = CompositeTrackWrapper.findDraggableEndSegments(layers);
		for (final PlanningSegment segment : segments) {
			if (segment == _hoverSegment) {
				// during a drag the preview paints it, once the leg has moved
				if (!_dragging) {
					paintHandle(gc, segment, true);
				}
			} else {
				paintHandle(gc, segment, false);
			}
		}
	}

	/**
	 * mark whether the hovered leg is being dragged
	 *
	 * @param dragging yes/no
	 */
	public void setDragging(final boolean dragging) {
		_dragging = dragging && _hoverSegment != null;
	}

	/**
	 * the cursor has moved onto (or off) a leg end. Repaints only if that changes
	 * which handle is emphasised.
	 *
	 * @param segment the leg whose end is under the cursor, or null
	 */
	public void setHover(final PlanningSegment segment) {
		if (segment == _hoverSegment || isDisposed()) {
			return;
		}
		_hoverSegment = segment;
		_control.redraw();
	}
}
