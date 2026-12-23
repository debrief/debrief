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

package org.mwc.cmap.xyplot.views;

import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.Enumeration;
import java.util.Map;
import java.util.WeakHashMap;

import org.eclipse.jface.action.Action;
import org.eclipse.jface.action.IToolBarManager;
import org.eclipse.jface.viewers.ISelection;
import org.eclipse.jface.viewers.ISelectionChangedListener;
import org.eclipse.jface.viewers.ISelectionProvider;
import org.eclipse.jface.viewers.IStructuredSelection;
import org.eclipse.jface.viewers.SelectionChangedEvent;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Display;
import org.eclipse.ui.IActionBars;
import org.eclipse.ui.IEditorPart;
import org.eclipse.ui.IEditorReference;
import org.eclipse.ui.IMemento;
import org.eclipse.ui.IViewSite;
import org.eclipse.ui.IWorkbench;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.IWorkbenchPart;
import org.eclipse.ui.IWorkbenchWindow;
import org.eclipse.ui.PartInitException;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.part.ViewPart;
import org.mwc.cmap.core.CorePlugin;
import org.mwc.cmap.core.property_support.EditableWrapper;
import org.mwc.cmap.core.ui_support.PartMonitor;
import org.mwc.cmap.xyplot.views.providers.CrossSectionDatasetProvider;
import org.mwc.cmap.xyplot.views.providers.ICrossSectionDatasetProvider;
import org.mwc.cmap.xyplot.views.snail.ISnailPeriodChangedListener;
import org.mwc.cmap.xyplot.views.snail.SnailPeriodTracker;

import Debrief.Wrappers.ShapeWrapper;
import MWC.GUI.Editable;
import MWC.GUI.HasEditables;
import MWC.GUI.Layer;
import MWC.GUI.Layers;
import MWC.GUI.PlainWrapper;
import MWC.GUI.Plottable;
import MWC.GUI.Shapes.LineShape;
import MWC.GUI.Shapes.PlainShape;
import MWC.GenericData.HiResDate;
import MWC.TacticalData.temporal.TimeProvider;

public class CrossSectionView extends ViewPart implements ISnailPeriodChangedListener {

	protected final class LineChangeListener implements PropertyChangeListener {
		@Override
		public void propertyChange(final PropertyChangeEvent event) {
			if (event.getPropertyName().equals(PlainWrapper.LOCATION_CHANGED)) {
				final Runnable nextEvent = new Runnable() {
					@Override
					public void run() {
						if (event.getSource().equals(_line)) {
							_viewer.fillPlot(_myLayers, _line, _datasetProvider);
							// the line may be longer or shorter now
							_viewer.resetBothAxes(_line);
						}
					}
				};
				Display.getDefault().syncExec(nextEvent);
			}
		}
	}

	protected final class NewTimeListener implements PropertyChangeListener {
		@Override
		public void propertyChange(final PropertyChangeEvent event) {
			// see if it's the time or the period which
			// has changed
			if (event.getPropertyName().equals(TimeProvider.TIME_CHANGED_PROPERTY_NAME)) {
				// ok, use the new time
				final HiResDate newDTG = (HiResDate) event.getNewValue();
				final Runnable nextEvent = new Runnable() {
					@Override
					public void run() {
						_viewer.newTime(newDTG);
						_viewer.fillPlot(_myLayers, _line, _datasetProvider);
					}
				};
				Display.getDefault().syncExec(nextEvent);
			}
		}
	}

	CrossSectionViewer _viewer;

	/**
	 * listen to line annotations being selected
	 */
	private ISelectionChangedListener _selectionChangeListener;

	/**
	 * Provider listening to us
	 */
	private ISelectionProvider _selectionProvider;

	/**
	 * helper application to help track activation/closing of new plots
	 */
	private PartMonitor _partMonitor;

	/**
	 * listen out for new times
	 */
	final private PropertyChangeListener _timeListener;

	private TimeProvider _timeProvider;

	private final PropertyChangeListener _lineListener = new LineChangeListener();

	/**
	 * the line chosen in each plot, so it's still chosen when we come back to the
	 * plot
	 */
	private final Map<Layers, LineShape> _linePerPlot = new WeakHashMap<Layers, LineShape>();

	/**
	 * the name of the line in use when Debrief was last closed
	 */
	private String _restoredLineName;

	private static final String LINE_NAME = "CROSS_SECTION_LINE";

	/**
	 * current line annotation being selected
	 */
	private LineShape _line = null;

	/**
	 * Debrief data
	 */
	private Layers _myLayers;

	private Layers.DataListener _myLayersListener;

	private final ICrossSectionDatasetProvider _datasetProvider = new CrossSectionDatasetProvider();

	/**
	 * store the plot information when we're reloading a plot in a fresh session
	 */
	private IMemento _memento = null;

	/**
	 * Toolbar drop down for specifying time period
	 */
	private final SnailPeriodTracker _snailMode = new SnailPeriodTracker();

	/**
	 * whether to fade the trace
	 *
	 */
	private Action _fadeSnail;

	public CrossSectionView() {
		// create our listener
		_timeListener = new NewTimeListener();
	}

	/**
	 * stop listening to the layer, if necessary
	 */
	void clearLayerListener() {
		if (_myLayers != null) {
			_myLayers.removeDataExtendedListener(_myLayersListener);
			_myLayers.removeDataModifiedListener(_myLayersListener);
			_myLayers.removeDataReformattedListener(_myLayersListener);
			_myLayersListener = null;
			_myLayers = null;
		}
	}

	void clearLineListener() {
		if (_line != null) {
			_line.removePropertyListener(_lineListener);
			_line = null;
		}
	}

	void clearTimeListener() {
		if (_timeProvider != null) {
			_timeProvider.removeListener(_timeListener, TimeProvider.TIME_CHANGED_PROPERTY_NAME);
			_timeProvider = null;
		}
	}

	private void contributeToActionBars() {
		final IActionBars bars = getViewSite().getActionBars();
		fillLocalToolBar(bars.getToolBarManager());
	}

	@Override
	public void createPartControl(final Composite parent) {
		_viewer = new CrossSectionViewer(parent);

		_partMonitor = new PartMonitor(getSite().getWorkbenchWindow().getPartService());

		listenToMyParts();
		setupFiringTimeChangesToChart();
		contributeToActionBars();

		_selectionChangeListener = new ISelectionChangedListener() {
			@Override
			public void selectionChanged(final SelectionChangedEvent event) {
				final ISelection sel = event.getSelection();
				if (!(sel instanceof IStructuredSelection))
					return;
				final IStructuredSelection ss = (IStructuredSelection) sel;
				final Object o = ss.getFirstElement();
				if (o instanceof EditableWrapper) {
					// check if Line annotation is selected
					final Editable eb = ((EditableWrapper) o).getEditable();
					if (eb instanceof ShapeWrapper) {
						final PlainShape shape = ((ShapeWrapper) eb).getShape();
						if (shape instanceof LineShape && !shape.equals(_line)) {
							useLine((LineShape) shape);
						}
					}
				}
			}
		};
		_viewer.addSelectionChangedListener(_selectionChangeListener);

		_snailMode.addSnailPeriodChangedListener(this);

		// have we got our data?
		if (_memento != null) {
			// restore it
			_viewer.restoreState(_memento);
			_snailMode.setPeriod(_viewer.getPeriod());
		}
	}

	@Override
	public void dispose() {
		super.dispose();
		// make sure we close the listeners
		clearLayerListener();
		clearLineListener();
		clearTimeListener();

		if (_selectionProvider != null) {
			_selectionProvider.removeSelectionChangedListener(_selectionChangeListener);
			_selectionProvider = null;
		}

		_selectionChangeListener = null;

		if (_partMonitor != null) {
			_partMonitor.ditch();
		}

		if (_viewer != null) {
			_viewer.removeSelectionChangedListener(_selectionChangeListener);
			// _viewer.clearPlot();
		}
	}

	private void fillLocalToolBar(final IToolBarManager manager) {

		_fadeSnail = new Action("Fade", SWT.TOGGLE) {

			@Override
			public void run() {
				super.run();

				_viewer.setSnailFade(_fadeSnail.isChecked());

			}
		};
		_fadeSnail.setImageDescriptor(CorePlugin.getImageDescriptor("icons/16/snail.png"));
		_fadeSnail.setChecked(true);

		manager.add(_snailMode);
		manager.add(_fadeSnail);
	}

	@Override
	public void init(final IViewSite site, final IMemento memento) throws PartInitException {
		super.init(site, memento);
		if (memento != null) {
			_memento = memento;
			// read now: the current plot is picked up before our controls exist
			_restoredLineName = memento.getString(LINE_NAME);
		}
	}

	private void listenToMyParts() {
		// Listen to Layers
		_partMonitor.addPartListener(Layers.class, PartMonitor.ACTIVATED, new PartMonitor.ICallback() {
			@Override
			public void eventTriggered(final String type, final Object part, final IWorkbenchPart parentPart) {
				processNewLayers(part);
			}
		});
		_partMonitor.addPartListener(Layers.class, PartMonitor.CLOSED, new PartMonitor.ICallback() {
			@Override
			public void eventTriggered(final String type, final Object part, final IWorkbenchPart parentPart) {
				// is this our set of layers?
				if (part == _myLayers) {
					clearLineListener();
					// stop listening to this layer
					clearLayerListener();
				}
			}
		});
		_partMonitor.addPartListener(ISelectionProvider.class, PartMonitor.ACTIVATED, new PartMonitor.ICallback() {
			@Override
			public void eventTriggered(final String type, final Object part, final IWorkbenchPart parentPart) {
				// aah, just check it's not is
				if (part != _viewer) {
					final ISelectionProvider iS = (ISelectionProvider) part;
					if (!iS.equals(_selectionProvider)) {
						// are we already listening to something?
						if (_selectionProvider != null) {

							// ok, stop listening
							_selectionProvider.removeSelectionChangedListener(_selectionChangeListener);
							_selectionProvider = null;
						}

						_selectionProvider = iS;
						if (_selectionChangeListener != null) {
							_selectionProvider.addSelectionChangedListener(_selectionChangeListener);
						}
					}
				}
			}
		});
		_partMonitor.addPartListener(ISelectionProvider.class, PartMonitor.CLOSED, new PartMonitor.ICallback() {
			@Override
			public void eventTriggered(final String type, final Object part, final IWorkbenchPart parentPart) {
				// ok, if it's our time provider, stop listening to it
				if (part == _selectionProvider) {
					_selectionProvider.removeSelectionChangedListener(_selectionChangeListener);
				}
			}
		});

		_partMonitor.addPartListener(TimeProvider.class, PartMonitor.ACTIVATED, new PartMonitor.ICallback() {
			@Override
			public void eventTriggered(final String type, final Object part, final IWorkbenchPart parentPart) {
				// is it our current one?
				if (part != _timeProvider) {
					// ok, do we have a time provider?
					if (_timeProvider != null) {
						clearTimeListener();
					}

					// ok, now listen to the new one
					setUpTimeProvider((TimeProvider) part);
				}
			}
		});
		_partMonitor.addPartListener(TimeProvider.class, PartMonitor.CLOSED, new PartMonitor.ICallback() {
			@Override
			public void eventTriggered(final String type, final Object part, final IWorkbenchPart parentPart) {
				// aah, just check if it's our provider
				if (part == _timeProvider) {
					clearTimeListener();
				}
			}
		});

		// ok we're all ready now. just try and see if the current part is valid
		_partMonitor.fireActivePart(getSite().getWorkbenchWindow().getActivePage());
	}

	void processNewData(final Layers theData, final Editable newItem, final HasEditables parentLayer) {
		Display.getDefault().asyncExec(new Runnable() {
			@Override
			public void run() {
				// ok, fire the change in the UI thread
				_viewer.fillPlot(theData, _line, _datasetProvider);
			}
		});
	}

	void processNewLayers(final Object part) {
		// just check we're not already looking at it
		if (!part.equals(_myLayers)) {
			// de-register current layers before tracking the new one
			clearLayerListener();
			clearLineListener();
			_viewer.clearPlot();
		} else {
			return;
		}

		_myLayers = (Layers) part;
		if (_myLayersListener == null) {
			_myLayersListener = new Layers.DataListener2() {

				@Override
				public void dataExtended(final Layers theData) {
					dataExtended(theData, null, null);
				}

				@Override
				public void dataExtended(final Layers theData, final Plottable newItem,
						final HasEditables parentLayer) {
					processNewData(theData, newItem, parentLayer);
				}

				@Override
				public void dataModified(final Layers theData, final Layer changedLayer) {
					processReformattedLayer(theData, changedLayer);
				}

				@Override
				public void dataReformatted(final Layers theData, final Layer changedLayer) {
					processReformattedLayer(theData, changedLayer);
				}
			};
		}
		// right, listen for data being added
		_myLayers.addDataExtendedListener(_myLayersListener);

		// and listen for items being reformatted
		_myLayers.addDataReformattedListener(_myLayersListener);

		// and listen for items being reformatted
		_myLayers.addDataModifiedListener(_myLayersListener);

		// go back to the line last used with this plot, if it's still there
		LineShape line = _linePerPlot.get(_myLayers);
		if (line == null && _restoredLineName != null) {
			line = findLine(_myLayers, _restoredLineName);
			if (line != null) {
				_restoredLineName = null;
			}
		}
		if (line != null && findLine(_myLayers, line) != null) {
			useLine(line);
		}

		// do an initial population.
		processNewData(_myLayers, null, null);
	}

	void processReformattedLayer(final Layers theData, final Layer changedLayer) {
		_viewer.fillPlot(theData, _line, _datasetProvider);
	}

	@Override
	public void saveState(final IMemento memento) {
		// let our parent go for it first
		super.saveState(memento);
		_viewer.saveState(memento);
		final String lineName = nameOf(_myLayers, _line);
		if (lineName != null) {
			memento.putString(LINE_NAME, lineName);
		} else if (_restoredLineName != null) {
			memento.putString(LINE_NAME, _restoredLineName);
		}
	}

	/**
	 * show the cross section along this line
	 */
	void useLine(final LineShape line) {
		clearLineListener();
		_line = line;
		_line.addPropertyListener(_lineListener);
		if (_myLayers != null) {
			_linePerPlot.put(_myLayers, line);
		}
		_viewer.fillPlot(_myLayers, _line, _datasetProvider);

		// and resize the axes
		_viewer.resetBothAxes(_line);
	}

	/**
	 * @return the line in these layers with this name, or null
	 */
	static LineShape findLine(final Layers layers, final String name) {
		final LineShape[] res = new LineShape[1];
		forEachLine(layers, wrapper -> {
			if (res[0] == null && name.equals(wrapper.getName())) {
				res[0] = (LineShape) wrapper.getShape();
			}
		});
		return res[0];
	}

	/**
	 * @return the line, if it's still in these layers, or null
	 */
	static LineShape findLine(final Layers layers, final LineShape target) {
		final LineShape[] res = new LineShape[1];
		forEachLine(layers, wrapper -> {
			if (wrapper.getShape() == target) {
				res[0] = target;
			}
		});
		return res[0];
	}

	/**
	 * @return the name shown for this line, or null if it isn't in these layers
	 */
	static String nameOf(final Layers layers, final LineShape target) {
		final String[] res = new String[1];
		if (target != null) {
			forEachLine(layers, wrapper -> {
				if (wrapper.getShape() == target) {
					res[0] = wrapper.getName();
				}
			});
		}
		return res[0];
	}

	private static void forEachLine(final Layers layers, final java.util.function.Consumer<ShapeWrapper> consumer) {
		if (layers == null) {
			return;
		}
		final Enumeration<Editable> layerIter = layers.elements();
		while (layerIter.hasMoreElements()) {
			final Editable next = layerIter.nextElement();
			if (next instanceof Layer) {
				final Enumeration<Editable> items = ((Layer) next).elements();
				while (items.hasMoreElements()) {
					final Editable item = items.nextElement();
					if (item instanceof ShapeWrapper && ((ShapeWrapper) item).getShape() instanceof LineShape) {
						consumer.accept((ShapeWrapper) item);
					}
				}
			}
		}
	}

	@Override
	public void setFocus() {
		_viewer.getControl().setFocus();
	}

	private void setupFiringTimeChangesToChart() {

		// see if we've alreay been configured
		if (_timeListener != null)
			return;

		// get the document being edited
		final IWorkbench wb = PlatformUI.getWorkbench();
		final IWorkbenchWindow win = wb.getActiveWorkbenchWindow();
		final IWorkbenchPage page = win.getActivePage();
		IEditorPart editor = null;

		// the page might not yet be open...
		if (page != null) {
			editor = page.getActiveEditor();
			// do we have an active editor?
			if (editor == null) {
				// see if there are any editors at all open
				final IEditorReference[] theEditors = page.getEditorReferences();
				for (int i = 0; i < theEditors.length; i++) {
					final IEditorReference thisE = theEditors[i];
					editor = thisE.getEditor(false);

					// right, see if it has a time manager
					final TimeProvider tp = editor.getAdapter(TimeProvider.class);
					if (tp != null) {
						final String hisId = tp.getId();
						if (hisId.equals(_viewer.getPlotId()))
							break;
					}
				}

				// nope, drop out.
				return;
			}
		}

		// ok, now do time listening
		final TimeProvider provider = editor.getAdapter(TimeProvider.class);
		if (provider != null) {
			setUpTimeProvider(provider);
		}
	}

	private void setUpTimeProvider(final TimeProvider prov) {
		_timeProvider = prov;

		// add our listener to the time object
		_timeProvider.addListener(_timeListener, TimeProvider.TIME_CHANGED_PROPERTY_NAME);
		_viewer.setPlotId(_timeProvider.getId());
	}

	@Override
	public void snailPeriodChanged(final long timePeriod) {
		_viewer.fillPlot(_myLayers, _line, _datasetProvider, timePeriod);
	}

}
