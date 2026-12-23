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

package org.mwc.cmap.grideditor;

import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;

import org.eclipse.core.runtime.Platform;
import org.eclipse.swt.SWT;
import org.eclipse.swt.custom.SashForm;
import org.eclipse.swt.events.SelectionAdapter;
import org.eclipse.swt.events.SelectionEvent;
import org.eclipse.swt.layout.FillLayout;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.TableColumn;
import org.mwc.cmap.grideditor.chart.ChartDataManager;
import org.mwc.cmap.grideditor.chart.Date2ValueManager;
import org.mwc.cmap.grideditor.chart.GriddableItemChartComponent;
import org.mwc.cmap.grideditor.chart.JFreeChartComposite;
import org.mwc.cmap.grideditor.data.ChartComponentFactory;
import org.mwc.cmap.grideditor.data.GriddableWrapper;
import org.mwc.cmap.grideditor.table.GridEditorTable;
import org.mwc.cmap.grideditor.table.TableModel;
import org.mwc.cmap.grideditor.table.actons.GridEditorActionGroup;
import org.mwc.cmap.gridharness.data.GriddableItemDescriptor;
import org.mwc.cmap.gridharness.data.GriddableSeries;

import MWC.GUI.Layer;
import MWC.GUI.Layers;
import MWC.GUI.Layers.DataListener;
import MWC.GUI.TimeStampedDataItem;

public class GridEditorUI extends Composite {

	private static class ChartRefresher implements PropertyChangeListener {

		private ChartDataManager myChartInput;

		private GriddableSeries myData;

		public ChartRefresher(final GriddableSeries data, final ChartDataManager chartInput) {
			myData = data;
			myChartInput = chartInput;
			myData.addPropertyChangeListener(this);
		}

		public void dispose() {
			if (myData != null) {
				myData.removePropertyChangeListener(this);
				myData = null;
				myChartInput = null;
			}
		}

		@Override
		public void propertyChange(final PropertyChangeEvent evt) {
			if (myChartInput == null) {
				return;
			}
			if (GriddableSeries.PROPERTY_DELETED.equals(evt.getPropertyName())) {
				myChartInput.handleItemDeleted((TimeStampedDataItem) evt.getNewValue());
			} else if (GriddableSeries.PROPERTY_CHANGED.equals(evt.getPropertyName())) {
				myChartInput.handleItemChanged((TimeStampedDataItem) evt.getNewValue());
			} else if (GriddableSeries.PROPERTY_ADDED.equals(evt.getPropertyName())) {
				myChartInput.handleItemAdded((Integer) evt.getOldValue(), (TimeStampedDataItem) evt.getNewValue());
			}
		}

	}

	/**
	 * keeps us up to date with changes made outside the grid, such as dragging the
	 * track. The series only tells us about changes made in the grid.
	 */
	private class LayersWatcher implements DataListener, PropertyChangeListener {

		/** wait for a burst of changes to finish, since long tracks are slow to show */
		private static final int DELAY_MILLIS = 200;

		private final GriddableSeries mySeries;

		private final Layers myLayers;

		private boolean myRefreshPending;

		/** the chart has already been told about changes made in the grid */
		private boolean myChangedInGrid;

		public LayersWatcher(final GriddableSeries series, final Layers layers) {
			mySeries = series;
			myLayers = layers;
			mySeries.addPropertyChangeListener(this);
			myLayers.addDataExtendedListener(this);
			myLayers.addDataModifiedListener(this);
			myLayers.addDataReformattedListener(this);
		}

		@Override
		public void dataExtended(final Layers theData) {
			layersChanged();
		}

		@Override
		public void dataModified(final Layers theData, final Layer changedLayer) {
			layersChanged();
		}

		@Override
		public void dataReformatted(final Layers theData, final Layer changedLayer) {
			layersChanged();
		}

		public void dispose() {
			mySeries.removePropertyChangeListener(this);
			myLayers.removeDataExtendedListener(this);
			myLayers.removeDataModifiedListener(this);
			myLayers.removeDataReformattedListener(this);
		}

		/** note: files get loaded in a background thread */
		private void layersChanged() {
			final Display display = Display.getDefault();
			if (!display.isDisposed()) {
				display.asyncExec(() -> {
					if (!myRefreshPending) {
						myRefreshPending = true;
						display.timerExec(DELAY_MILLIS, this::refresh);
					}
				});
			}
		}

		@Override
		public void propertyChange(final PropertyChangeEvent evt) {
			myChangedInGrid = true;
		}

		private void refresh() {
			if (isDisposed() || myLayersWatcher != this) {
				return;
			}
			if (myTable.getTableViewer().isCellEditorActive()) {
				// don't disturb the user, try again shortly
				getDisplay().timerExec(DELAY_MILLIS, this::refresh);
				return;
			}
			myRefreshPending = false;
			myTable.getTableViewer().refresh(true);
			if (!myChangedInGrid && myChartedColumn != null && !myChartedColumn.isDisposed()) {
				updateChart(myChartedColumn);
			}
			myChangedInGrid = false;
		}
	}

	private final SashForm mySashForm;

	private final GridEditorTable myTable;

	private final JFreeChartComposite myChart;

	private GriddableSeries myInput;

	private ChartRefresher myChartRefresher;

	private LayersWatcher myLayersWatcher;

	/** the column that the chart is showing, or null if there's no chart */
	private TableColumn myChartedColumn;

	public GridEditorUI(final Composite parent, final GridEditorActionGroup actionGroup) {
		super(parent, SWT.NONE);
		setLayout(new FillLayout());
		mySashForm = new SashForm(this, SWT.VERTICAL);

		myTable = new GridEditorTable(mySashForm, actionGroup);
		myChart = new JFreeChartComposite(mySashForm, actionGroup.getContext(), myTable);

		myTable.setColumnHeaderSelectionListener(new SelectionAdapter() {

			@Override
			public void widgetSelected(final SelectionEvent e) {
				if (e.widget instanceof TableColumn) {
					updateChart((TableColumn) e.widget);
				}
			}
		});

		myChart.setVisible(false);
		myTable.setVisible(false);

		mySashForm.setWeights(new int[] { 50, 50 });

		addDisposeListener(e -> disposeLayersWatcher());
	}

	public ChartDataManager createChartDataManager(final GriddableItemDescriptor descriptor) {
		// first try adapter manager - allows redefinition for some descriptor types
		final ChartDataManager adapatee = Platform.getAdapterManager().getAdapter(descriptor, ChartDataManager.class);
		if (adapatee != null) {
			return adapatee;
		}
		if (ChartComponentFactory.isChartable(descriptor)) {
			final GriddableItemChartComponent chartable = ChartComponentFactory.newChartComponent(descriptor);
			return new Date2ValueManager(descriptor, chartable);
		}
		return null;
	}

	private void disposeLayersWatcher() {
		if (myLayersWatcher != null) {
			myLayersWatcher.dispose();
			myLayersWatcher = null;
		}
	}

	private void disposeRefresher() {
		if (myChartRefresher != null) {
			myChartRefresher.dispose();
			myChartRefresher = null;
		}
	}

	public void forceTableFocus() {
		myTable.getTableViewer().getTable().forceFocus();
	}

	public JFreeChartComposite getChart() {
		return myChart;
	}

	public GridEditorTable getTable() {
		return myTable;
	}

	public void inputSeriesChanged(final GriddableSeries input) {
		if (myInput == input) {
			return;
		}
		if (!myTable.isTrackingSelection()) {
			return;
		}

		disposeRefresher();
		disposeLayersWatcher();
		myChartedColumn = null;

		if (input instanceof GriddableWrapper) {
			final Layers layers = ((GriddableWrapper) input).getWrapper().getLayers();
			if (layers != null) {
				myLayersWatcher = new LayersWatcher(input, layers);
			}
		}

		myInput = input;
		myTable.setInput(input);
		myTable.setVisible(input != null);
		myChart.setVisible(false);

		refreshSashForm();
	}

	private void refreshSashForm() {
		mySashForm.layout();
		mySashForm.update();
		mySashForm.redraw();
	}

	private boolean showChart(final TableColumn tableColumn) {
		if (myInput == null) {
			return false;
		}
		final TableModel.ColumnBase column = myTable.getTableModel().findColumnData(tableColumn);
		if (column == null) {
			return false;
		}
		final GriddableItemDescriptor descriptor = column.getDescriptor();
		if (descriptor == null) {
			return false;
		}
		final ChartDataManager chartDataManager = createChartDataManager(descriptor);
		if (chartDataManager == null) {
			return false;
		}
		disposeRefresher();
		chartDataManager.setInput(myInput);
		myChartRefresher = new ChartRefresher(myInput, chartDataManager);
		myChart.setInput(chartDataManager);
		return true;
	}

	private void updateChart(final TableColumn tableColumn) {
		final boolean shown = showChart(tableColumn);
		myChartedColumn = shown ? tableColumn : null;
		myChart.setVisible(shown);
		refreshSashForm();
		myChart.forceRedraw();
	}

}
