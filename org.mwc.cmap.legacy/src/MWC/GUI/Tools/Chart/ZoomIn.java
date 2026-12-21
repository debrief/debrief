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

package MWC.GUI.Tools.Chart;

// Copyright MWC 1999

import java.awt.Point;
import java.awt.Rectangle;
import java.io.Serializable;

import MWC.GUI.PlainChart;
import MWC.GUI.Rubberband;
import MWC.GUI.ToolParent;
import MWC.GUI.Tools.Action;
import MWC.GUI.Tools.PlainDragTool;
import MWC.GenericData.WorldArea;

public class ZoomIn extends PlainDragTool implements Serializable {
	public static class ZoomInAction implements Action {

		private final PlainChart _theChart;
		private final WorldArea _oldArea;
		private final WorldArea _newArea;

		public ZoomInAction(final PlainChart theChart, final WorldArea oldArea, final WorldArea newArea) {
			_theChart = theChart;
			_oldArea = oldArea;
			_newArea = newArea;
		}

		public void dispose() {
			System.err.println("disposing of zoomin action");
		}

		@Override
		public void execute() {
			// set the data area for the chart to the specified area
			_theChart.getCanvas().getProjection().setDataArea(_newArea);

			// get the projection to refit-itself
			// _theChart.getCanvas().getProjection().zoom(0.0);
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
			return "Zoom in operation";
		}

		@Override
		public void undo() {
			// set the data area for the chart to the old area
			_theChart.getCanvas().getProjection().setDataArea(_oldArea);

			// get the projection to refit-itself
			// _theChart.getCanvas().getProjection().zoom(0.0);
		}
	}

	/**
	 *
	 */
	private static final long serialVersionUID = 1L;
	//////////////////////////////////////////////////
	// member variables
	//////////////////////////////////////////////////
	transient WorldArea _oldArea;

	transient WorldArea _newArea;
//  WorldLocation _startLocation;
	Rubberband _myRubber = new MWC.GUI.RubberBanding.RubberbandRectangle();

	//////////////////////////////////////////////////
	// member functions
	//////////////////////////////////////////////////

	//////////////////////////////////////////////////
	// constructor
	//////////////////////////////////////////////////
	public ZoomIn(final PlainChart theChart, final ToolParent theParent) {
		super(theChart, theParent, "Zoom in", "images/zoomin.png");
	}

	@Override
	public void areaSelected(final MWC.GenericData.WorldLocation theLocation, final Point thePoint) {
		super.areaSelected(theLocation, thePoint);

		// see if we have selected a worthwhile area
		final Rectangle rt = new Rectangle(_theStartPoint);
		rt.add(_theEndPoint);

		if (rt.width + rt.height > 5) {
			// ok, go for it
			_newArea = new WorldArea(_theStart, _theEnd);
			_newArea.normalise();

			super.doExecute(new ZoomInAction(getChart(), _oldArea, _newArea));
		}
	}

	@Override
	public Action getData() {
		return null;
	}

	public String getName() {
		return "Zoom tool";
	}

	//////////////////////////////////////////////////
	// the data for the action
	///////////////////////////////////////////////////

	@Override
	public MWC.GUI.Rubberband getRubberband() {
		return _myRubber;
	}

	@Override
	public void startMotion() {
		// store the current area
		_oldArea = getChart().getCanvas().getProjection().getDataArea();
	}

}
