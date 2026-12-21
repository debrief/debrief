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

package MWC.GUI.Tools;

import java.awt.Point;

import MWC.GUI.PlainChart;
import MWC.GUI.ToolParent;
import MWC.GenericData.WorldLocation;

/**
 * abstract class for tools which 'watch' the canvas, normally trapping
 * movements
 */
abstract public class PlainDragTool extends PlainTool implements PlainChart.ChartDragListener {

	//////////////////////////////////////////////////
	// member variables
	//////////////////////////////////////////////////

	/**
	 *
	 */
	private static final long serialVersionUID = 1L;

	/**
	 * keep a reference to the chart we are currently 'watching'
	 */
	private PlainChart _theChart;

	protected WorldLocation _theStart;
	protected WorldLocation _theEnd;

	protected Point _theStartPoint;
	protected Point _theEndPoint;

	private boolean _isAlternateDragger;

	//////////////////////////////////////////////////
	// constructor
	//////////////////////////////////////////////////

	public PlainDragTool() {
		super();
		// default constructor, for serialisation
	}

	public PlainDragTool(final PlainChart theChart, final ToolParent theParent, final String theLabel,
			final String theImage) {
		this(theChart, theParent, theLabel, theImage, false);
	}

	public PlainDragTool(final PlainChart theChart, final ToolParent theParent, final String theLabel,
			final String theImage, final boolean isAlternateDragger) {

		super(theParent, theLabel, theImage);

		// take copy of the chart we are to listen to
		_theChart = theChart;

		_isAlternateDragger = isAlternateDragger;
	}

	//////////////////////////////////////////////////
	// member functions
	//////////////////////////////////////////////////

	@Override
	public void areaSelected(final MWC.GenericData.WorldLocation theLocation, final Point thePoint) {
		_theEnd = new WorldLocation(theLocation);
		_theEndPoint = thePoint;
	}

	public void doExecute(final Action theAction) {
		// start busy
		setCursor(0);

		// do the action
		if (theAction != null)
			theAction.execute();

		// end busy
		restoreCursor();

		if (_theParent != null) {
			// add to the undo buffer
			_theParent.addActionToBuffer(theAction);
		}
	}

	@Override
	public void dragging(final WorldLocation theLocation, final Point thePoint) {
		// don't do anything, really
	}

	@Override
	public void execute() {

		if (_isAlternateDragger) {
			_theChart.setAlternateChartDragListener(this);
		} else {
			// add ourselves as the listener
			_theChart.setChartDragListener(this);
		}

	}

	public PlainChart getChart() {
		return _theChart;
	}

	@Override
	abstract public MWC.GUI.Rubberband getRubberband();

	public void restoreCursor() {
		if (_theParent != null)
			_theParent.restoreCursor();
	}

	public void setCursor(final int theCursor) {
		// check we have a parent
		if (_theParent != null) {
			if (theCursor == 0)
				_theParent.setCursor(java.awt.Cursor.WAIT_CURSOR);
			else
				_theParent.setCursor(theCursor);
		}
	}

	@Override
	public void startDrag(final MWC.GenericData.WorldLocation theLocation, final Point thePoint) {
		_theStart = new WorldLocation(theLocation);
		_theStartPoint = thePoint;

		// start the operation
		startMotion();
	}

	abstract public void startMotion();
}
