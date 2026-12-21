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

package MWC.GUI.Tools.Palette;

import MWC.GUI.BaseLayer;
import MWC.GUI.Layer;
import MWC.GUI.Layers;
import MWC.GUI.Plottable;
import MWC.GUI.ToolParent;
import MWC.GUI.Properties.PropertiesPanel;
import MWC.GUI.Tools.Action;
import MWC.GUI.Tools.PlainTool;

abstract public class PlainCreate extends PlainTool {

	// /////////////////////////////////////////////////////
	// store action information
	// /////////////////////////////////////////////////////
	public static class CreateLabelAction implements Action {
		/**
		 * the panel we are going to show the initial editor in
		 */
		final protected PropertiesPanel _thePanel;

		final protected Layer _theLayer;

		protected Layer _addedLayer;

		protected Plottable _theShape;

		final protected Layers _myData;

		public CreateLabelAction(final PropertiesPanel thePanel, final Layer theLayer, final Layers theData,
				final Plottable theShape) {
			_thePanel = thePanel;
			_theLayer = theLayer;
			_theShape = theShape;
			_myData = theData;
		}

		/**
		 * make it so!
		 */
		@Override
		public void execute() {
			// check that the creation worked
			if (_theShape != null) {
				if (_theLayer != null) {

					// add the Shape to the layer, and put it
					// in the property editor
					_theLayer.add(_theShape);
					if (_thePanel != null)
						_thePanel.addEditor(_theShape.getInfo(), _theLayer);
					_myData.fireExtended(_theShape, _theLayer);
				} else {
					// no parent layer
					if (_theShape instanceof Layer) {
						// ok, we're adding a layer

						// ahh, just check we don't have one already
						final Layer newLayer = (Layer) _theShape;
						final Layer sameLayer = _myData.findLayer(newLayer.getName());
						if (sameLayer == null) {
							// no, we don't already store it. add it.
							_myData.addThisLayer((Layer) _theShape);
							if (_thePanel != null)
								_thePanel.addEditor(_theShape.getInfo(), newLayer);
							// no need to fire-extended, "add this layer" will have done it for us
							// _myData.fireExtended(_theShape, newLayer);
						} else {
							// ok - just display the same layer
							if (_thePanel != null)
								_thePanel.addEditor(_theShape.getInfo(), sameLayer);

							// and store the existing layer as the new item
							_theShape = sameLayer;
						}
					} else {
						// ok, the parent layer is missing. Let's drop it into the Chart Features layer
						// (if
						// present), since that's the default behaviour for PlainCreate
						Layer chartF = getLayers().findLayer(Layers.CHART_FEATURES);
						if (chartF == null) {
							// ok, create the chart features
							_addedLayer = new BaseLayer();
							_addedLayer.setName(Layers.CHART_FEATURES);
							chartF = _addedLayer;
							getLayers().addThisLayer(_addedLayer);
						}

						// now we've got somewhere to add the shape to
						chartF.add(_theShape);
						if (_thePanel != null)
							_thePanel.addEditor(_theShape.getInfo(), _addedLayer);
						_myData.fireExtended(_theShape, _addedLayer);
					}
				}
			}
		}

		public Layer getLayer() {
			return _theLayer;
		}

		public Layers getLayers() {
			return _myData;
		}

		public Plottable getNewFeature() {
			return _theShape;
		}

		/**
		 * specify is this is an operation which can be redone
		 */
		@Override
		public boolean isRedoable() {
			return true;
		}

		/**
		 * specify is this is an operation which can be undone
		 */
		@Override
		public boolean isUndoable() {
			return true;
		}

		/**
		 * return string describing this operation
		 *
		 * @return String describing this operation
		 */
		@Override
		public String toString() {
			return "New grid:" + _theShape.getName();
		}

		/**
		 * take the shape away from the layer
		 */
		@Override
		public void undo() {
			if (_theLayer != null) {
				_theLayer.removeElement(_theShape);
			} else {
				if (_theShape instanceof Layer) {
					_myData.removeThisLayer((Layer) _theShape);
				} else if (_addedLayer != null) {
					_myData.removeThisLayer(_addedLayer);
				} else
					MWC.Utilities.Errors.Trace.trace("Missing layer data in undo operation");
			}

			_myData.fireExtended();
		}
	}

// /////////////////////////////////////////////////////
	// store action information
	// /////////////////////////////////////////////////////
	public static class CreateLayerAction implements Action {
		/**
		 * the panel we are going to show the initial editor in
		 */
		final protected PropertiesPanel _thePanel;

		final protected Layer _theLayer;

		final protected Layers _myData;

		public CreateLayerAction(final PropertiesPanel thePanel, final Layer theLayer, final Layers theData) {
			_thePanel = thePanel;
			_theLayer = theLayer;
			_myData = theData;
		}

		/**
		 * make it so!
		 */
		@Override
		public void execute() {
			// add our new layer, and put it
			// in the property editor
			_myData.addThisLayer(_theLayer);

			if (_thePanel != null)
				_thePanel.addEditor(_theLayer.getInfo(), _theLayer);
			_myData.fireExtended();
		}

		/**
		 * specify is this is an operation which can be redone
		 */
		@Override
		public boolean isRedoable() {
			return true;
		}

		/**
		 * specify is this is an operation which can be undone
		 */
		@Override
		public boolean isUndoable() {
			return true;
		}

		/**
		 * return string describing this operation
		 *
		 * @return String describing this operation
		 */
		@Override
		public String toString() {
			return "New layer:" + _theLayer.getName();
		}

		/**
		 * take the shape away from the layer
		 */
		@Override
		public void undo() {
			if (_theLayer != null) {
				_myData.removeThisLayer(_theLayer);
			}

			_myData.fireExtended();
		}
	}

	/**
	 *
	 */
	private static final long serialVersionUID = 1L;

	/**
	 * the panel used to edit this item
	 */
	private final PropertiesPanel _thePanel;

	/**
	 * the Layers object, which we need in order to fire data extended event
	 */
	private final Layers _theData;

	// ///////////////////////////////////////////////////////////
	// member functions
	// //////////////////////////////////////////////////////////

	private final BoundsProvider _boundsProvider;

	// ///////////////////////////////////////////////////////////
	// constructor
	// //////////////////////////////////////////////////////////
	/**
	 * constructor for label
	 *
	 * @param theParent parent where we can change cursor
	 * @param thePanel  panel
	 * @param theData   the layer we are adding the item to
	 */
	public PlainCreate(final ToolParent theParent, final PropertiesPanel thePanel, final Layers theData,
			final BoundsProvider boundsProvider, final String theName, final String theImage) {
		super(theParent, theName, theImage);

		_thePanel = thePanel;
		_theData = theData;
		_boundsProvider = boundsProvider;
	}

	protected abstract Plottable createItem();

	protected BoundsProvider getBounds() {
		return _boundsProvider;
	}

	@Override
	public Action getData() {
		final Action res;

		// ask the child class to create itself
		final Plottable pl = createItem();

		// did it work?
		if (pl != null) {
			final Layer theLayer = getDestinationLayer();
			// wrap it up in an action
			res = new CreateLabelAction(_thePanel, theLayer, _theData, pl);
		} else {
			res = null;
		}

		return res;
	}

	/**
	 * Get the chart features layer,creating if necessary
	 *
	 * @return Chart Features layer
	 */
	private Layer getDestinationLayer() {
		Layer layer = _theData.findLayer(Layers.CHART_FEATURES);
		if(layer == null) {
			layer = new BaseLayer();
			layer.setName(Layers.CHART_FEATURES);
			_theData.addThisLayer(layer);
			
		}
		return layer;
	}

	/**
	 * accessor to retrieve the layered data
	 */
	public Layers getLayers() {
		return _theData;
	}
}
