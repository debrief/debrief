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

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Paint;
import java.awt.Toolkit;
import java.awt.datatransfer.ClipboardOwner;
import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.Transferable;
import java.awt.datatransfer.UnsupportedFlavorException;
import java.awt.image.BufferedImage;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.text.DateFormat;
import java.util.Date;
import java.util.UUID;

import javax.swing.JComponent;

import org.eclipse.core.runtime.IStatus;
import org.eclipse.core.runtime.Platform;
import org.eclipse.core.runtime.Status;
import org.eclipse.jface.action.Action;
import org.eclipse.jface.action.IMenuListener;
import org.eclipse.jface.action.IMenuManager;
import org.eclipse.jface.action.IToolBarManager;
import org.eclipse.jface.action.MenuManager;
import org.eclipse.jface.action.Separator;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.swt.SWT;
import org.eclipse.swt.dnd.Clipboard;
import org.eclipse.swt.dnd.RTFTransfer;
import org.eclipse.swt.dnd.Transfer;
import org.eclipse.swt.events.MouseEvent;
import org.eclipse.swt.graphics.Point;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Display;
import org.eclipse.ui.IActionBars;
import org.eclipse.ui.IEditorPart;
import org.eclipse.ui.IMemento;
import org.eclipse.ui.IPartListener;
import org.eclipse.ui.IViewSite;
import org.eclipse.ui.IWorkbenchActionConstants;
import org.eclipse.ui.IWorkbenchPart;
import org.eclipse.ui.PartInitException;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.XMLMemento;
import org.eclipse.ui.actions.ActionFactory;
import org.eclipse.ui.part.ViewPart;
import org.jfree.chart.JFreeChart;
import org.jfree.chart.annotations.XYTextAnnotation;
import org.jfree.chart.axis.DateAxis;
import org.jfree.chart.axis.NumberAxis;
import org.jfree.chart.axis.ValueAxis;
import org.jfree.chart.event.ChartChangeEvent;
import org.jfree.chart.event.ChartChangeListener;
import org.jfree.chart.event.ChartProgressEvent;
import org.jfree.chart.event.ChartProgressListener;
import org.jfree.chart.labels.StandardXYToolTipGenerator;
import org.jfree.chart.labels.XYToolTipGenerator;
import org.jfree.chart.plot.PlotOrientation;
import org.jfree.chart.title.TextTitle;
import org.jfree.data.Range;
import org.jfree.data.general.AbstractSeriesDataset;
import org.jfree.data.time.TimeSeries;
import org.jfree.data.time.TimeSeriesCollection;
import org.jfree.data.time.TimeSeriesDataItem;
import org.jfree.data.xy.XYDataset;
import org.jfree.experimental.chart.swt.ChartComposite;
import org.jfree.ui.TextAnchor;
import org.mwc.cmap.core.CorePlugin;
import org.mwc.cmap.core.preferences.SelectionHelper;
import org.mwc.cmap.core.preferences.WMFExportPrefsPage.PreferenceConstants;
import org.mwc.cmap.core.property_support.EditableWrapper;
import org.mwc.cmap.core.property_support.FontHelper;
import org.mwc.cmap.plotViewer.PlotViewerPlugin;
import org.mwc.cmap.plotViewer.actions.RTFWriter;
import org.mwc.cmap.xyplot.XYPlotPlugin;
import org.mwc.cmap.xyplot.recipe.PlotFollower;
import org.mwc.cmap.xyplot.recipe.PlotResult;
import org.mwc.cmap.xyplot.recipe.PlotSource;
import org.mwc.cmap.xyplot.recipe.RecipeBinder;
import org.mwc.cmap.xyplot.recipe.TrackBinding;
import org.mwc.cmap.xyplot.recipe.XYPlotRecipe;

import com.pietjonas.wmfwriter2d.ClipboardCopy;
import com.thoughtworks.xstream.XStream;

import Debrief.GUI.Tote.StepControl;
import Debrief.Tools.FilterOperations.ShowTimeVariablePlot3.CalculationHolder;
import Debrief.Tools.Tote.Calculations.StateCalc;

import MWC.Algorithms.Projections.FlatProjection;
import MWC.GUI.Defaults;
import MWC.GUI.ToolParent;
import MWC.GUI.Canvas.MetafileCanvasGraphics2d;
import MWC.GUI.JFreeChart.AttractiveDataItem;
import MWC.GUI.JFreeChart.ColourStandardXYItemRenderer;
import MWC.GUI.JFreeChart.DateAxisEditor;
import MWC.GUI.JFreeChart.DatedToolTipGenerator;
import MWC.GUI.JFreeChart.NewFormattedJFreeChart;
import MWC.GUI.JFreeChart.RelativeDateAxis;
import MWC.GUI.JFreeChart.StepperChartPanel;
import MWC.GUI.JFreeChart.StepperXYPlot;
import MWC.GUI.JFreeChart.formattingOperation;
import MWC.GUI.Properties.DebriefColors;
import MWC.GenericData.Duration;
import MWC.GenericData.HiResDate;
import MWC.GenericData.TimePeriod;
import MWC.Tools.Tote.TimeWindowRateCalculation;
import MWC.Tools.Tote.toteCalculation;
import MWC.Utilities.TextFormatting.GMTDateFormat;

public class XYPlotView extends ViewPart {

	// //////////////////////////////////////////////////
	// data we store between sessions
	// //////////////////////////////////////////////////

	private static interface PLOT_ATTRIBUTES {
		final String AxisFont = "AxisFont";

		final String TickFont = "TickFont";

		final String TitleFont = "TitleFont";

		final String LineWidth = "LineWidth";

		final String Title = "Title";

		final String X_Title = "X_Title";

		final String Y_Title = "Y_Title";

		final String LabelFormat = NewFormattedJFreeChart.CHART_LABEL_FORMAT;

		final String RelativeTimes = "RelativeTimes";

		final String ShowSymbols = "ShowSymbols";

		final String SymbolSize = "SymbolSize";

		final String CentreWindow = "CentreWindow";

		final String LegendFont = "LegendFont";

		final String ShowLegend = "ShowLegend";

		final String GrowTimes = "GrowTimes";

		final String HideCrosshairs = "HideCrosshairs";
	}

	private class ShowSymbolAction extends Action {

		private static final String SYMBOL_ON = "icons/16/symbol_on.png";
		private static final String SYMBOL_OFF = "icons/16/symbol_off.png";
		private boolean showSymbols;

		public ShowSymbolAction() {
			super();
			showSymbols = false;
			setText("Show symbols");
			setToolTipText("Show symbols");
			setImageDescriptor(CorePlugin.getImageDescriptor(SYMBOL_OFF));
		}

		public boolean isShowSymbols() {
			return showSymbols;
		}

		@Override
		public void run() {
			if (_thePlotArea != null) {
				if (!_thePlotArea.isShowSymbols()) {
					_thePlotArea.setShowSymbols(true);
					setText("Hide symbols");
					setToolTipText("Hide symbols");
					setImageDescriptor(CorePlugin.getImageDescriptor(SYMBOL_ON));
				} else {
					_thePlotArea.setShowSymbols(false);
					setText("Show symbols");
					setToolTipText("Show symbols");
					setImageDescriptor(CorePlugin.getImageDescriptor(SYMBOL_OFF));
				}
				showSymbols = _thePlotArea.isShowSymbols();
			}
		}

		public void updateAction() {
			if (_thePlotArea != null) {
				if (_thePlotArea.isShowSymbols()) {
					setText("Hide symbols");
					setToolTipText("Hide symbols");
					setImageDescriptor(CorePlugin.getImageDescriptor(SYMBOL_ON));
				} else {
					setText("Show symbols");
					setToolTipText("Show symbols");
					setImageDescriptor(CorePlugin.getImageDescriptor(SYMBOL_OFF));
				}
				showSymbols = _thePlotArea.isShowSymbols();
			}
		}
	}

	private static class XYPlotComposite extends ChartComposite {

		public XYPlotComposite(final Composite parent) {
			super(parent, SWT.NONE, null, 400, 600, 300, 200, 1800, 1800, true, false, true, true, true, true);
		}

		/**
		 * forget where the user clicked, which is where the crosshair is drawn
		 */
		public void clearAnchor() {
			setAnchor(null);
		}

		@Override
		public void mouseUp(final MouseEvent event) {
			super.mouseUp(event);
			final JFreeChart c = getChart();
			if (c != null) {
				c.setNotify(true); // force redraw
			}
		}
	}

	public static class StringHolder {
		private String _myString;

		public StringHolder() {
		}

		public StringHolder(final String theString) {
			_myString = theString;
		}

		public String get_myString() {
			return _myString;
		}

		public void set_myString(final String string) {
			_myString = string;
		}
	}

	private static final String FIXED_DURATION = "FixedDuration";

	private static final String DISPLAY_FIXED_DURATION = "DisplayFixedDuration";

	private static final String DO_WATERFALL = "DO_WATERFALL";

	private final String TITLE = "XYPlot_Title";

	private final String UNITS = "XYPlot_Units";

	private final String FORMATTER = "XYPlot_Formatter";

	/**
	 * the only thing we keep in the workbench's memento. The rest is in
	 * {@link XYPlotStateFiles}
	 */
	private static final String STATE_ID = "XYPlot_StateId";

	private static final String FOLLOW_OPEN_PLOT = "FollowOpenPlot";

	private static final String LOCK_TIME_PERIOD = "LockTimePeriod";

	private static final String LOCKED_START = "LockedStart";

	private static final String LOCKED_END = "LockedEnd";

	private static final String PLOT_NAME = "PlotName";

	private static final String NAME_THE_PLOT = "NameThePlot";

	private static final String GIVEN_TITLE = "GivenTitle";

	private static final String MESSAGE = "Message";

	private static final String LISTEN_FOR_CHANGES = "ListenForChanges";

	/**
	 * title of plot, without the name of the plot that the data comes from
	 */
	private String _myTitle = "Empty";

	/**
	 * the title that we gave the chart. If it now has another one, the user typed
	 * it
	 */
	private String _givenTitle;

	/**
	 * the name of the plot that the lines come from
	 */
	private String _plotName;

	/**
	 * whether to put the name of that plot in the title
	 */
	private boolean _nameThePlot;

	/**
	 * what the user should know about the lines, such as which are missing
	 */
	private String _message = "";

	/**
	 * the name of the units on the y axis
	 */
	private String _myUnits;

	/**
	 * how to format the data
	 */
	private formattingOperation _theFormatter;

	/**
	 * the data we're storing
	 */
	private AbstractSeriesDataset _dataset;

	/**
	 * resize the data to fill the window
	 */
	private Action _fitToWindow;

	/**
	 * whether to show/hide the crosshairs
	 */
	private Action _hideCrosshairs;

	/**
	 * resize the data to fill the window
	 */
	private Action _switchAxes;

	/**
	 * make the plot grow in real time
	 */
	private Action _growPlot;

	/**
	 * output the plot as a WMF
	 */
	private Action _exportToWMF;

	/**
	 * put the plot on the clipboard
	 */
	private Action _exportToClipboard;

	/**
	 * put the plot on the clipboard as String matrix
	 */
	private Action _copyToClipboard;

	/**
	 * the SWT control we insert the plot into
	 */
	private XYPlotComposite _plotControl;

	/**
	 * the data-area of the plot
	 */
	StepperXYPlot _thePlot;

	/**
	 * the area surrounding the plot
	 */
	private NewFormattedJFreeChart _thePlotArea;

	/**
	 * object to tie the plot to the step control
	 */
	StepperChartPanel _chartInPanel;

	private IPartListener editorListener = new IPartListener() {
		@Override
		public void partActivated(final IWorkbenchPart part) {
			if (part instanceof IEditorPart && _follower.isFollowing()) {
				_follower.activated(PlotSource.fromEditor((IEditorPart) part));
			}
		}

		@Override
		public void partBroughtToTop(final IWorkbenchPart part) {
		}

		@Override
		public void partClosed(final IWorkbenchPart part) {
			_follower.closed(part);
		}

		@Override
		public void partDeactivated(final IWorkbenchPart part) {
		}

		@Override
		public void partOpened(final IWorkbenchPart part) {
		}
	};

	/**
	 * our link to the plot that the data comes from
	 */
	private final PlotFollower _follower = new PlotFollower(new PlotFollower.Listener() {
		@Override
		public void dataChanged() {
			regenerateData();
		}

		@Override
		public void periodAvailable() {
			if (_follower.isFollowing()) {
				sourceChanged();
			}
		}

		@Override
		public void sourceChanged() {
			// wait until the user stops at a plot, so that we only draw that one
			final PlotSource source = _follower.getSource();
			Display.getDefault().asyncExec(() -> {
				if (source == _follower.getSource() && !_plotControl.isDisposed()) {
					showSource();
				}
			});
		}

		@Override
		public void sourceClosed() {
			// every plot closes when Debrief does, but then this graph has to reopen next time
			if (!PlatformUI.getWorkbench().isClosing()) {
				getSite().getPage().hideView(XYPlotView.this);
			}
		}

		@Override
		public void sourceRenamed() {
			_plotName = _follower.getSource().name();
			if (_nameThePlot && _tracks != null) {
				showResult(calculate(), false);
			}
		}

		@Override
		public void timeChanged(final HiResDate time) {
			showTime(time);
		}
	});

	/**
	 * helper - to let the user edit us
	 */
	private SelectionHelper _selectionHelper;

	private Action _editMyProperties;

	private ShowSymbolAction _showSymbols;

	/**
	 * store the plot information when we're reloading a plot in a fresh session
	 */
	private IMemento _myMemento = null;

	/**
	 * the name of the files that we're saved in
	 */
	private UUID _stateId = UUID.randomUUID();

	/**
	 * the special action that indicates if we should listen to our data changing,
	 * but only if we have a data provider
	 */
	private Action _listenForDataChanges;

	/**
	 * use the data of whichever plot is open
	 */
	private Action _followOpenPlot;

	/**
	 * keep the time axis as it is, whichever plot the data comes from
	 */
	private Action _lockTimePeriod;

	/**
	 * calculates our lines, or null if we were just given them, as for a sensor
	 * range plot. Those can't be calculated again
	 */
	private RecipeBinder _binder;

	/**
	 * the tracks that the lines come from, or null if that plot has gone
	 */
	private TrackBinding _tracks;

	/**
	 * the period of the plot that the lines come from. It can be null
	 */
	private TimePeriod _period;

	/**
	 * the period to keep to, as values on the time axis, or null if it isn't locked
	 */
	private Range _lockedPeriod;

	/**
	 * the limits that the value axis has for this calculation, or null if it fits
	 * the data
	 */
	private Range _fixedValues;

	/**
	 * whether the chart has had a legend. If it no longer does, the user removed it
	 */
	private boolean _legendGiven;

	/**
	 * whether the time axis was fitting the data when it was locked
	 */
	private boolean _fitWhenUnlocked;

	/**
	 * the latest lines to be calculated
	 */
	private PlotResult _latestResult;

	/**
	 * the second line of the title, or null if there isn't one
	 */
	private TextTitle _subtitle;

	private XYTextAnnotation _crosshairValueText;

	/**
	 * The constructor.
	 */
	public XYPlotView() {
	}

	protected void bitmapToClipBoard(final JComponent component) {
		final Point size = _plotControl.getSize();
		final BufferedImage img = new BufferedImage(size.x, size.y, BufferedImage.TYPE_INT_ARGB);
		final Graphics g = img.getGraphics();
		g.setColor(component.getForeground());
		g.setFont(component.getFont());
		component.setSize(size.x, size.y);
		component.paint(g);
		final Transferable t = new Transferable() {

			@Override
			public Object getTransferData(final DataFlavor flavor) throws UnsupportedFlavorException, IOException {
				if (isDataFlavorSupported(flavor)) {
					return img;
				}
				return null;
			}

			@Override
			public DataFlavor[] getTransferDataFlavors() {
				return new DataFlavor[] { DataFlavor.imageFlavor };
			}

			@Override
			public boolean isDataFlavorSupported(final DataFlavor flavor) {
				if (flavor == DataFlavor.imageFlavor)
					return true;
				return false;
			}

		};

		final ClipboardOwner co = new ClipboardOwner() {

			@Override
			public void lostOwnership(final java.awt.datatransfer.Clipboard clipboard, final Transferable contents) {
			}

		};
		final java.awt.datatransfer.Clipboard cb = Toolkit.getDefaultToolkit().getSystemClipboard();
		cb.setContents(t, co);

	}

	private void contributeToActionBars() {
		final IActionBars bars = getViewSite().getActionBars();
		fillLocalPullDown(bars.getMenuManager());
		fillLocalToolBar(bars.getToolBarManager());
	}

	/**
	 * This is a callback that will allow us to create the viewer and initialize it.
	 */
	@Override
	public void createPartControl(final Composite parent) {
		_plotControl = new XYPlotComposite(parent);
		_plotControl.setFont(FontHelper.convertFontFromAWT(Defaults.getFont()));

		// and lastly do the remaining bits...
		makeActions();
		hookContextMenu();
		hookDoubleClickAction();
		contributeToActionBars();

		// put in the plot-copy support
		final IActionBars actionBars = getViewSite().getActionBars();
		actionBars.setGlobalActionHandler(ActionFactory.COPY.getId(), _exportToClipboard);

		// and the selection provider bits
		_selectionHelper = new SelectionHelper();
		getSite().setSelectionProvider(_selectionHelper);

		// hey, have we got our data?
		if (_myMemento != null) {
			// yup, better restore it then.
			restorePreviousPlot();
		}

		if (getViewSite().getSecondaryId() != null) {
			// this view was opened for a graph. If it still hasn't got one, then a saved
			// graph couldn't be read
			Display.getDefault().asyncExec(() -> {
				if (_thePlotArea == null && _binder == null && !_plotControl.isDisposed()) {
					getSite().getPage().hideView(XYPlotView.this);
				}
			});
		}

		getSite().getWorkbenchWindow().getPartService().addPartListener(editorListener);
	}

	@Override
	public void dispose() {
		super.dispose();

		if (editorListener != null) {
			getSite().getWorkbenchWindow().getPartService().removePartListener(editorListener);
			editorListener = null;
		}
		if (!PlatformUI.getWorkbench().isClosing()) {
			// the user has closed the graph, so we won't be asked for it again
			try {
				getStateFiles().delete();
			} catch (final IOException e) {
				CorePlugin.logError(IStatus.WARNING, "Failed to delete saved XY Plot", e);
			}
		}

		// closing, ditch the listeners
		_follower.detach();
	}

	protected void doListenStatusUpdate() {
		final boolean doListen = _listenForDataChanges.isChecked();
		_follower.setListeningForData(doListen);
		if (doListen) {
			regenerateData();
		}
	}

	/**
	 * the user has changed whether we follow the open plot
	 */
	private void doFollowStatusUpdate() {
		final boolean follow = _followOpenPlot.isChecked();
		_follower.setFollowing(follow);
		if (follow) {
			final PlotSource old = _follower.getSource();
			attachToActivePlot();
			if (old != null && old == _follower.getSource()) {
				// it's the plot we already show. Find the tracks by name, as we will from
				// now on
				_tracks = _binder.findTracks(old.layers());
				_nameThePlot = true;
				showResult(calculate(), false);
			}
		}
		updateActions();
	}

	/**
	 * the user has changed whether the time period is locked
	 */
	private void doLockStatusUpdate() {
		if (_thePlot == null) {
			return;
		}
		final ValueAxis axis = _thePlot.getDomainAxis();
		final Range visible = axis.getRange();
		if (_lockTimePeriod.isChecked()) {
			_fitWhenUnlocked = axis.isAutoRange();
			setLockedPeriod(visible);
		} else {
			setLockedPeriod(null);
		}

		// calculate just the data for that period, or all of it again
		if (_tracks != null) {
			showResult(calculate(), false);
		}
		if (_lockedPeriod == null && _fitWhenUnlocked) {
			axis.setAutoRange(true);
		} else {
			axis.setRange(visible);
		}
	}

	private void setLockedPeriod(final Range period) {
		_lockedPeriod = period;
		_thePlot.setLockedPeriod(period);
	}

	/**
	 * if we're following, move to the plot that is open
	 */
	private void attachToActivePlot() {
		_follower.activated(PlotSource.fromEditor(getSite().getPage().getActiveEditor()));
	}

	/**
	 * calculate the lines from the tracks we have
	 */
	private PlotResult calculate() {
		final TimePeriod period = _lockedPeriod == null ? _period
				: new TimePeriod.BaseTimePeriod(new HiResDate((long) Math.floor(_lockedPeriod.getLowerBound())),
						new HiResDate((long) Math.ceil(_lockedPeriod.getUpperBound())));
		_latestResult = _binder.calculate(_tracks, period, _lockedPeriod != null);
		return _latestResult;
	}

	/**
	 * draw the graph from the plot that we've just moved to
	 */
	private void showSource() {
		final PlotSource source = _follower.getSource();
		_plotName = source.name();
		_nameThePlot = true;
		_period = source.period();
		_tracks = _binder.findTracks(source.layers());
		showResult(calculate(), true);
		if (source.time() != null) {
			showTime(source.time().getTime());
		}
		updateActions();
	}

	/**
	 * show these lines in the present chart, so that it keeps the formatting that
	 * the user has given it
	 *
	 * @param newSource whether the lines come from a different plot
	 */
	private void showResult(final PlotResult result, final boolean newSource) {
		if (_thePlot == null) {
			// there was nothing to draw until now
			if (result.dataset() == null) {
				return;
			}
			fillThePlot(_myTitle, _myUnits, _theFormatter, result.dataset(), _binder.getCalculation()._theCalc);
		}

		// clear the graph if there's nothing to show. It mustn't keep the lines of
		// another plot
		_dataset = result.dataset() != null ? result.dataset() : new TimeSeriesCollection();
		setSeriesColours(_dataset);
		if (!_legendGiven && _dataset.getSeriesCount() > 1) {
			_thePlotArea.setShowLegend(true);
			_legendGiven = true;
		}
		_thePlot.setDataset((XYDataset) _dataset);

		if (newSource) {
			// that value belongs to a point in the last plot
			_thePlot.setDomainCrosshairValue(0, false);
			_thePlot.setRangeCrosshairValue(0, false);
			_plotControl.clearAnchor();

			if (_lockedPeriod == null) {
				_thePlot.getDomainAxis().setAutoRange(true);
			} else {
				_thePlot.getDomainAxis().setRange(_lockedPeriod);
			}
			if (_fixedValues == null) {
				_thePlot.getRangeAxis().setAutoRange(true);
			} else {
				_thePlot.getRangeAxis().setRange(_fixedValues);
			}
		}

		_message = result.describeGaps(_plotName);
		showTitles(_message);
		refreshPlot();
	}

	/**
	 * name the plot that the lines come from, and say what's missing
	 */
	private void showTitles(final String message) {
		final String title = _nameThePlot ? _myTitle + " (" + _plotName + ")" : _myTitle;
		setPartName(title);
		_chartInPanel.setName(title);

		String subtitle = message;
		if (_givenTitle.equals(_thePlotArea.getTitleText())) {
			_thePlotArea.setTitleText(title);
			_givenTitle = title;
		} else if (_nameThePlot && !message.contains(_plotName)) {
			// the user has typed a title. Leave that alone
			subtitle = message.isEmpty() ? _plotName : _plotName + ". " + message;
		}
		setSubtitle(subtitle);
	}

	private void setSubtitle(final String text) {
		if (_subtitle != null) {
			_thePlotArea.removeSubtitle(_subtitle);
			_subtitle = null;
		}
		if (!text.isEmpty()) {
			_subtitle = new TextTitle(text, Defaults.getFont());
			_thePlotArea.addSubtitle(0, _subtitle);
		}
	}

	/**
	 * show which of our actions can be used
	 */
	private void updateActions() {
		final boolean canCalculate = _binder != null;
		_followOpenPlot.setEnabled(canCalculate);
		_lockTimePeriod.setEnabled(canCalculate);
		_listenForDataChanges.setEnabled(canCalculate && (_follower.getSource() != null || _follower.isFollowing()));
	}

	private final void doWMF(final MetafileCanvasGraphics2d mf) {

		// get the old background colour
		final Paint oldColor = _thePlot.getBackgroundPaint();
		final Paint oldAreaColor = _thePlotArea.getBackgroundPaint();

		// set the background to clear
		_thePlotArea.setBackgroundPaint(Color.white);
		_thePlot.setBackgroundPaint(Color.white);

		// copy the projection
		final MWC.Algorithms.Projections.FlatProjection fp = new FlatProjection();
		final Point size = _plotControl.getSize();
		final Dimension dim = new Dimension(size.x, size.y);
		fp.setScreenArea(dim);
		mf.setProjection(fp);

		// start drawing
		mf.startDraw(null);

		// sort out the background colour
		// final Dimension dim = _plotControl.getSize();
		mf.setBackgroundColor(DebriefColors.WHITE);
		mf.setColor(mf.getBackgroundColor());
		mf.fillRect(0, 0, dim.width, dim.height);

		try {
			// ask the canvas to paint the image
			_chartInPanel.paintWMFComponent(mf);
		} catch (final Exception e) {
			CorePlugin.logError(IStatus.ERROR, "Problem writing WMF", e);
		}

		// and finish
		mf.endDraw(null);

		// and restore the background colour
		_thePlot.setBackgroundPaint(oldColor);
		_thePlotArea.setBackgroundPaint(oldAreaColor);

	}

	/**
	 * Passing the focus request to the viewer's control.
	 */
	public void editMeInProperties() {
		// do we have any data?
		if (_thePlotArea != null) {
			final EditableWrapper wrappedEditable = new EditableWrapper(_thePlotArea);
			final StructuredSelection _propsAsSelection = new StructuredSelection(wrappedEditable);

			_selectionHelper.fireNewSelection(_propsAsSelection);
		} else {
			System.out.println("we haven't got any properties yet");
		}
	}

	void fillContextMenu(final IMenuManager manager) {
		manager.add(_fitToWindow);
		manager.add(_exportToWMF);
		// Other plug-ins can contribute there actions here
		manager.add(new Separator(IWorkbenchActionConstants.MB_ADDITIONS));
	}

	private void fillLocalPullDown(final IMenuManager manager) {
		manager.add(_fitToWindow);
		manager.add(_switchAxes);
		manager.add(_hideCrosshairs);
		manager.add(_showSymbols);
		manager.add(_growPlot);
		manager.add(_lockTimePeriod);
		manager.add(_followOpenPlot);
		manager.add(new Separator());
		manager.add(_exportToWMF);
		manager.add(_exportToClipboard);
		manager.add(_editMyProperties);
	}

	private void fillLocalToolBar(final IToolBarManager manager) {
		manager.add(_fitToWindow);
		manager.add(_switchAxes);
		manager.add(_showSymbols);
		manager.add(_hideCrosshairs);
		manager.add(_growPlot);
		manager.add(_exportToWMF);
		manager.add(_exportToClipboard);
		manager.add(_copyToClipboard);
		manager.add(_editMyProperties);
		manager.add(_listenForDataChanges);
		manager.add(_followOpenPlot);
		manager.add(_lockTimePeriod);
	}

	@SuppressWarnings("deprecation")
	private void fillThePlot(final String title, final String units, final formattingOperation theFormatter,
			final AbstractSeriesDataset dataset, final toteCalculation toteCalc) {

		final StepControl _theStepper = null;

		// the working variables we rely on later
		_thePlotArea = null;
		ValueAxis xAxis = null;

		XYToolTipGenerator tooltipGenerator = null;

		// the y axis is common to hi & lo res. Format it here
		final NumberAxis yAxis = new NumberAxis(units);
		final Font tickFont = Defaults.getFont();
		final Font labelFont = Defaults.getFont();
		yAxis.setLabelFont(labelFont);
		yAxis.setTickLabelFont(tickFont);

		// hmm, see if we are in hi-res mode. If we are, don't use a formatted
		// y-axis, just use the plain long microseconds
		// value
		if (HiResDate.inHiResProcessingMode()) {

			// final SimpleDateFormat _secFormat = new SimpleDateFormat("ss");

			// ok, simple enough for us...
			final NumberAxis nAxis = new NumberAxis("time (secs.micros)") {
				/**
						 *
						 */
				private static final long serialVersionUID = 1L;

				// public String getTickLabel(double currentTickValue)
				// {
				// long time = (long) currentTickValue;
				// Date dtg = new HiResDate(0, time).getDate();
				// String res = _secFormat.format(dtg) + "."
				// + DebriefFormatDateTime.formatMicros(new HiResDate(0, time));
				// return res;
				// }
			};
			nAxis.setAutoRangeIncludesZero(false);
			xAxis = nAxis;

			// just show the raw data values
			tooltipGenerator = new StandardXYToolTipGenerator();
		} else {
			// create a date-formatting axis
			final DateAxis dAxis = new RelativeDateAxis();
			dAxis.setStandardTickUnits(DateAxisEditor.createStandardDateTickUnitsAsTickUnits());
			xAxis = dAxis;

			// also create the date-knowledgable tooltip writer
			tooltipGenerator = new DatedToolTipGenerator();
		}

		xAxis.setTickLabelFont(tickFont);
		xAxis.setLabelFont(labelFont);

		// create the special stepper plot
		final ColourStandardXYItemRenderer theRenderer = new ColourStandardXYItemRenderer(tooltipGenerator, null, null);
		_thePlot = new StepperXYPlot(null, (RelativeDateAxis) xAxis, yAxis, _theStepper, theRenderer);
		theRenderer.setPlot(_thePlot);
		theRenderer.setStroke(new BasicStroke(3.0f));

		_thePlot.setRangeGridlineStroke(new BasicStroke(1f));
		_thePlot.setDomainGridlineStroke(new BasicStroke(1f));
		_thePlot.setRangeGridlinePaint(Color.LIGHT_GRAY);
		xAxis.setTickMarkStroke(new BasicStroke(1f));
		yAxis.setTickMarkStroke(new BasicStroke(1f));
		_thePlot.setOutlineStroke(new BasicStroke(2f));

		setSeriesColours(dataset);

		// apply any formatting for this choice
		if (theFormatter != null) {
			theFormatter.format(_thePlot);
		}
		_fixedValues = yAxis.isAutoRange() ? null : yAxis.getRange();

		final boolean createLegend = dataset.getSeriesCount() > 1;
		_thePlotArea = new NewFormattedJFreeChart(title, null, _thePlot, createLegend, _theStepper,
				(toteCalc instanceof TimeWindowRateCalculation ? (TimeWindowRateCalculation) toteCalc : null));
		_legendGiven = createLegend;
		_givenTitle = title;
		_subtitle = null;

		// set the color of the area surrounding the plot
		// - naah, don't bother. leave it in the application background color.
		_thePlotArea.setBackgroundPaint(Color.white);

		_thePlotArea.addPropertyChangeListener(new PropertyChangeListener() {

			@Override
			public void propertyChange(final PropertyChangeEvent evt) {
				if (NewFormattedJFreeChart.WINDOW_SIZE_PROPERTY.equals(evt.getPropertyName())) {
					regenerateData();
				}
			}
		});

		// ////////////////////////////////////////////////
		// put the holder into one of our special items
		// ////////////////////////////////////////////////
		_chartInPanel = new StepperChartPanel(_thePlotArea, true, _theStepper);

		// format the chart
		_chartInPanel.setName(title);
		_chartInPanel.setMouseZoomable(true, true);

		// and insert into the composite
		_plotControl.setChart(_thePlotArea);

		// get the cross hairs ready
		_thePlot.setDomainCrosshairVisible(true);
		_thePlot.setRangeCrosshairVisible(true);
		_thePlot.setDomainCrosshairPaint(Color.GRAY);
		_thePlot.setRangeCrosshairPaint(Color.GRAY);
		_thePlot.setDomainCrosshairStroke(new BasicStroke(2));
		_thePlot.setRangeCrosshairStroke(new BasicStroke(2));

		// and the plot object to display the cross hair value
		_crosshairValueText = new XYTextAnnotation(" ", 0, 0);
		_crosshairValueText.setTextAnchor(TextAnchor.TOP_LEFT);
		_crosshairValueText.setFont(Defaults.getFont());
		_crosshairValueText.setPaint(Color.black);
		_crosshairValueText.setBackgroundPaint(Color.white);
		_thePlot.addAnnotation(_crosshairValueText);

		_thePlotArea.addChangeListener(new ChartChangeListener() {

			@Override
			public void chartChanged(final ChartChangeEvent event) {
				if (_showSymbols.isShowSymbols() != _thePlotArea.isShowSymbols()) {
					_showSymbols.updateAction();
				}
			}
		});
		_showSymbols.updateAction();
		_thePlotArea.addProgressListener(new ChartProgressListener() {
			@Override
			public void chartProgress(final ChartProgressEvent cpe) {
				if (cpe.getType() != ChartProgressEvent.DRAWING_FINISHED)
					return;

				// double-check our label is still in the right place
				final double xVal = _thePlot.getRangeAxis().getUpperBound();
				final double yVal = _thePlot.getDomainAxis().getLowerBound();

				boolean annotChanged = false;
				if (_crosshairValueText.getX() != yVal) {
					_crosshairValueText.setX(yVal);
					annotChanged = true;
				}
				if (_crosshairValueText.getY() != xVal) {
					_crosshairValueText.setY(xVal);
					annotChanged = true;
				}

				// and write the text
				final String numA = MWC.Utilities.TextFormatting.GeneralFormat
						.formatOneDecimalPlace(_thePlot.getRangeCrosshairValue());
				final Date newDate = new Date((long) _thePlot.getDomainCrosshairValue());
				final DateFormat _df = new GMTDateFormat("HHmm:ss");
				final String dateVal = _df.format(newDate);
				final String theMessage = " [" + dateVal + "," + numA + "]";
				if (!theMessage.equals(_crosshairValueText.getText())) {
					_crosshairValueText.setText(theMessage);
					annotChanged = true;
				}

				if (annotChanged) {
					// draw it again to show the new text, but only once this drawing has
					// finished: the plot control ignores changes made while it is drawing
					Display.getDefault().asyncExec(XYPlotView.this::refreshPlot);
				}
			}
		});

		// ////////////////////////////////////////////////////
		// put the time series into the plot
		// ////////////////////////////////////////////////////
		_thePlot.setDataset((XYDataset) dataset);
	}

	/**
	 * loop through the datasets, setting the color of each series to the first color
	 * in that series
	 */
	private void setSeriesColours(final AbstractSeriesDataset dataset) {
		if (dataset instanceof TimeSeriesCollection) {
			final TimeSeriesCollection tsc = (TimeSeriesCollection) dataset;
			for (int i = 0; i < dataset.getSeriesCount(); i++) {
				final TimeSeries ts = tsc.getSeries(i);
				if (ts.getItemCount() > 0) {
					final TimeSeriesDataItem dataItem = ts.getDataItem(0);
					if (dataItem instanceof AttractiveDataItem) {
						final AttractiveDataItem cd = (AttractiveDataItem) dataItem;
						_thePlot.getRenderer().setSeriesPaint(i, cd.getColor());
					}
				}
			}
		}
	}

	private Font getFont(final IMemento memento, final String entryHeader) {

		Font res = null;
		final String family = memento.getString(entryHeader + "_FAMILY");
		final Integer size = memento.getInteger(entryHeader + "_SIZE");
		final Integer style = memento.getInteger(entryHeader + "_STYLE");
		if (family != null)
			res = new Font(family, style, size);
		return res;
	}

	private void hookContextMenu() {
		final MenuManager menuMgr = new MenuManager("#PopupMenu");
		menuMgr.setRemoveAllWhenShown(true);
		menuMgr.addMenuListener(new IMenuListener() {
			@Override
			public void menuAboutToShow(final IMenuManager manager) {
				XYPlotView.this.fillContextMenu(manager);
			}
		});
		// Menu menu = menuMgr.createContextMenu(viewer.getControl());
		// viewer.getControl().setMenu(menu);
		// getSite().registerContextMenu(menuMgr, viewer);
	}

	private void hookDoubleClickAction() {
		// viewer.addDoubleClickListener(new IDoubleClickListener() {
		// public void doubleClick(DoubleClickEvent event) {
		// doubleClickAction.run();
		// }
		// });
	}

	/**
	 * right, load ourselves from the supplied dataset
	 *
	 * @param site
	 * @param memento
	 * @throws PartInitException
	 */
	@Override
	public void init(final IViewSite site, final IMemento memento) throws PartInitException {
		// let our parent go for it first
		super.init(site, memento);

		// is there any data waiting? We get an empty memento if this is a fresh
		// view
		if (memento != null) {
			_myMemento = memento;
		}
	}

	private void makeActions() {

		_editMyProperties = new Action() {
			@Override
			public void run() {
				editMeInProperties();
			}
		};
		_editMyProperties.setText("Configure plot");
		_editMyProperties.setToolTipText("Change editable properties for this chart");
		_editMyProperties.setImageDescriptor(CorePlugin.getImageDescriptor("icons/16/properties.png"));

		_listenForDataChanges = new Action("Listen for data changes", SWT.TOGGLE) {
			@Override
			public void run() {
				super.run();
				doListenStatusUpdate();
			}
		};
		_listenForDataChanges.setToolTipText("Auto-sync with calculated track data.");
		_listenForDataChanges.setImageDescriptor(CorePlugin.getImageDescriptor("icons/16/follow_time.png"));

		_followOpenPlot = new Action("Follow open plot", SWT.TOGGLE) {
			@Override
			public void run() {
				doFollowStatusUpdate();
			}
		};
		_followOpenPlot.setToolTipText("Show the same tracks from whichever plot is open");
		_followOpenPlot.setImageDescriptor(XYPlotPlugin.getImageDescriptor("icons/follow_plot.png"));
		_followOpenPlot.setEnabled(false);

		_lockTimePeriod = new Action("Lock time period", SWT.TOGGLE) {
			@Override
			public void run() {
				doLockStatusUpdate();
			}
		};
		_lockTimePeriod.setToolTipText("Keep the time axis as it is now when the graph moves to another plot");
		_lockTimePeriod.setImageDescriptor(XYPlotPlugin.getImageDescriptor("icons/lock_time.png"));
		_lockTimePeriod.setEnabled(false);

		_switchAxes = new Action("Plot as waterfall", SWT.TOGGLE) {
			@Override
			public void run() {
				try {
					if (_switchAxes.isChecked())
						_thePlot.setOrientation(PlotOrientation.HORIZONTAL);
					else
						_thePlot.setOrientation(PlotOrientation.VERTICAL);

				} catch (final Exception e) {
					MWC.Utilities.Errors.Trace.trace(e, "whilst performing resize after loading new plot");
				}
			}
		};
		_switchAxes.setToolTipText("Switch axes");
		_switchAxes.setImageDescriptor(CorePlugin.getImageDescriptor("icons/16/swap_axis.png"));

		_growPlot = new Action("Grow times", SWT.TOGGLE) {
			@Override
			public void run() {
				try {
					_thePlot.setGrowWithTime(_growPlot.isChecked());

					// and show it now, rather than at the next time step
					refreshPlot();
				} catch (final Exception e) {
					MWC.Utilities.Errors.Trace.trace(e, "whilst performing resize after loading new plot");
				}
			}
		};
		_growPlot.setToolTipText("Expand period covered in sync with scenario time");
		_growPlot.setImageDescriptor(CorePlugin.getImageDescriptor("icons/16/clock.png"));

		_fitToWindow = new Action() {
			@Override
			public void run() {
				try {
					_thePlot.zoom(0.0);
				} catch (final Exception e) {
					MWC.Utilities.Errors.Trace.trace(e, "whilst performing resize after loading new plot");
				}
			}
		};
		_fitToWindow.setText("Fit to window");
		_fitToWindow.setToolTipText("Scale the graph to show all data");
		_fitToWindow.setImageDescriptor(CorePlugin.getImageDescriptor("icons/16/fit_to_win.png"));

		_exportToWMF = new Action() {
			@Override
			public void run() {
				wmfToFile();
			}
		};
		_exportToWMF.setText("Export to WMF file");
		_exportToWMF.setToolTipText("Produce a WMF file of the graph");
		_exportToWMF.setImageDescriptor(CorePlugin.getImageDescriptor("icons/16/ex_2word.png"));

		_exportToClipboard = new Action() {
			@Override
			public void run() {
				bitmapToClipBoard(_chartInPanel);
			}
		};
		_exportToClipboard.setText("Copy bitmap to Clipboard");
		_exportToClipboard.setToolTipText("Place a bitmap image of the graph on the clipboard");
		_exportToClipboard.setImageDescriptor(CorePlugin.getImageDescriptor("icons/16/copy.png"));

		_hideCrosshairs = new Action("Hide crosshairs", SWT.TOGGLE) {
			@Override
			public void run() {
				try {
					_thePlot.setDomainCrosshairVisible(!_hideCrosshairs.isChecked());
					_thePlot.setRangeCrosshairVisible(!_hideCrosshairs.isChecked());

					if (_hideCrosshairs.isChecked())
						_thePlot.removeAnnotation(_crosshairValueText);
					else
						_thePlot.addAnnotation(_crosshairValueText);

					// may aswell trigger a redraw
					_chartInPanel.invalidate();
				} catch (final Exception e) {
					MWC.Utilities.Errors.Trace.trace(e, "whilst changing crosshair visibility");
				}
			}
		};
		_hideCrosshairs.setChecked(false);
		_hideCrosshairs.setToolTipText("Hide the crosshair from the graph (for printing)");
		_hideCrosshairs.setImageDescriptor(CorePlugin.getImageDescriptor("icons/16/fix.png"));

		_copyToClipboard = new Action() {
			@Override
			public void run() {
				if (_thePlot != null) {
					final TimeSeriesCollection dataset = (TimeSeriesCollection) _thePlot.getDataset();
					XYPlotUtilities.copyToClipboard(_chartInPanel.getName(), dataset);
				}
			}
		};
		_copyToClipboard.setText("Copy to Clipboard");
		_copyToClipboard.setToolTipText("Copies the graph as a text matrix to the clipboard");
		_copyToClipboard.setImageDescriptor(CorePlugin.getImageDescriptor("icons/16/export.png"));

		_showSymbols = new ShowSymbolAction();
	}

	private void refreshPlot() {
		final Runnable runnable = new Runnable() {

			@Override
			public void run() {
				if (_plotControl != null && !_plotControl.isDisposed()) {
					final JFreeChart c = _plotControl.getChart();
					if (c != null) {
						c.setNotify(true);
					}
				}
			}
		};
		if (Display.getCurrent() != null) {
			runnable.run();
		} else {
			Display.getDefault().syncExec(runnable);
		}
	}

	protected void regenerateData() {
		if (_binder == null || _tracks == null) {
			return;
		}
		if (_follower.isFollowing() && _follower.getSource() != null) {
			// a track may have been added, removed or renamed
			_tracks = _binder.findTracks(_follower.getSource().layers());
		}
		final PlotResult result = calculate();
		Display.getDefault().asyncExec(new Runnable() {
			@Override
			public void run() {
				// have we moved to another plot since then?
				if (_plotControl.isDisposed() || _latestResult != result) {
					return;
				}
				if (_follower.isFollowing()) {
					showResult(result, false);
				} else if (_thePlot != null) {
					// (if we failed in plot creation, maybe because a track was empty, then
					// _thePlot may not have been created)
					// Nothing to show (every track or position hidden) clears the graph,
					// rather than leaving the old lines
					_dataset = result.dataset() != null ? result.dataset() : new TimeSeriesCollection();
					_thePlot.setDataset((XYDataset) _dataset);
				}
			}
		});
	}

	/**
	 * we're restoring a previous plot. retrieve the data from the memento, and
	 * stick it back into the plot
	 *
	 */
	private void restorePreviousPlot() {
		try {
			// hmm, is there anything in it? (there isn't in a new view)
			final String stateId = _myMemento.getString(STATE_ID);
			if (stateId == null)
				return;
			_stateId = UUID.fromString(stateId);
			final XYPlotStateFiles files = getStateFiles();
			if (!files.exist()) {
				// the user closed this graph, and has now made it again
				return;
			}
			_myMemento = files.readSettings();
			_dataset = files.readLines();

			// retrieve the obvious stuff
			_myTitle = _myMemento.getString(TITLE);
			_myUnits = _myMemento.getString(UNITS);
			_plotName = _myMemento.getString(PLOT_NAME);

			// what we need to calculate it again. There's none for a sensor range plot
			final XYPlotRecipe recipe = XYPlotRecipe.fromMemento(_myMemento);
			_binder = recipe == null ? null : new RecipeBinder(recipe);

			// get our special streaming library ready
			final XStream xs = XYPlotStateXml.reader();

			// formatter first
			final String theFormatterStr = _myMemento.getString(FORMATTER);

			// hey, do we have a formatter?
			if (theFormatterStr != null)
				_theFormatter = (formattingOperation) xs.fromXML(theFormatterStr);

			// right, that's the essential bits, now open the plot
			fillThePlot(_myTitle, _myUnits, _theFormatter, _dataset,
					_binder == null ? null : _binder.getCalculation()._theCalc);

			// sort out the fixed duration bits - now we've got our plot
			final String theDur = _myMemento.getString(FIXED_DURATION);
			Duration someDur = null;
			if (theDur != null) {
				final long dur = Long.parseLong(theDur);
				someDur = new Duration(dur, Duration.MILLISECONDS);
			}
			final Boolean doFixed = _myMemento.getBoolean(DISPLAY_FIXED_DURATION);
			if (doFixed != null) {
				this._thePlotArea.setFixedDuration(someDur);
				// (switching it off makes the time axis fit the data, which we don't want if
				// it's locked)
				if (doFixed) {
					this._thePlotArea.setDisplayFixedDuration(true);
				}
			}

			// right the plot's done, put back in our fancy formatting bits
			String str;
			str = _myMemento.getString(PLOT_ATTRIBUTES.Title);
			if (str != null)
				_thePlotArea.setTitle((String) xs.fromXML(str));
			Font theF = getFont(_myMemento, PLOT_ATTRIBUTES.AxisFont);
			if (theF != null)
				_thePlotArea.setAxisFont(theF);
			theF = getFont(_myMemento, PLOT_ATTRIBUTES.TickFont);
			if (theF != null)
				_thePlotArea.setTickFont(theF);
			theF = getFont(_myMemento, PLOT_ATTRIBUTES.TitleFont);
			if (theF != null)
				_thePlotArea.setTitleFont(theF);
			str = _myMemento.getString(PLOT_ATTRIBUTES.LineWidth);
			if (str != null)
				_thePlotArea.setDataLineWidth(((Integer) xs.fromXML(str)).intValue());
			str = _myMemento.getString(PLOT_ATTRIBUTES.X_Title);
			if (str != null)
				_thePlotArea.setX_AxisTitle((String) xs.fromXML(str));
			str = _myMemento.getString(PLOT_ATTRIBUTES.Y_Title);
			if (str != null)
				_thePlotArea.setY_AxisTitle((String) xs.fromXML(str));
			str = _myMemento.getString(PLOT_ATTRIBUTES.LabelFormat);
			if (str != null) {
				// this also makes it the format for new graphs, which isn't what we want
				final ToolParent settings = CorePlugin.getToolParent();
				final String newGraphs = settings.getProperty(PLOT_ATTRIBUTES.LabelFormat);
				_thePlotArea.setLabelFormat((String) xs.fromXML(str));
				if (newGraphs != null) {
					settings.setProperty(PLOT_ATTRIBUTES.LabelFormat, newGraphs);
				}
			}
			str = _myMemento.getString(PLOT_ATTRIBUTES.RelativeTimes);
			if (str != null)
				_thePlotArea.setRelativeTimes(((Boolean) xs.fromXML(str)).booleanValue());
			str = _myMemento.getString(PLOT_ATTRIBUTES.ShowSymbols);
			if (str != null)
				_thePlotArea.setShowSymbols(((Boolean) xs.fromXML(str)).booleanValue());

			// and the axis orientation
			final String doWaterTxt = _myMemento.getString(DO_WATERFALL);
			if (doWaterTxt != null) {
				_switchAxes.setChecked(Boolean.parseBoolean(doWaterTxt));
				_switchAxes.run();
			}

			str = _myMemento.getString(PLOT_ATTRIBUTES.SymbolSize);
			if (str != null)
				_thePlotArea.setSymbolSize(Double.parseDouble(str));
			_thePlotArea.setCentreWindow(isSet(PLOT_ATTRIBUTES.CentreWindow));
			final Boolean showLegend = _myMemento.getBoolean(PLOT_ATTRIBUTES.ShowLegend);
			if (showLegend != null) {
				_thePlotArea.setShowLegend(showLegend);
				_legendGiven |= showLegend;
			}
			theF = getFont(_myMemento, PLOT_ATTRIBUTES.LegendFont);
			if (theF != null)
				_thePlotArea.setLegendFont(theF);
			if (isSet(PLOT_ATTRIBUTES.GrowTimes)) {
				_growPlot.setChecked(true);
				_growPlot.run();
			}
			if (isSet(PLOT_ATTRIBUTES.HideCrosshairs)) {
				_hideCrosshairs.setChecked(true);
				_hideCrosshairs.run();
			}

			restoreLinks();
		} catch (final Exception e) {
			CorePlugin.logError(IStatus.ERROR, "Failed to read in saved XY Plot data", e);

			// we'll be closed, since we haven't got a graph
			_binder = null;
			_thePlotArea = null;
		}
	}

	private boolean isSet(final String attribute) {
		return Boolean.TRUE.equals(_myMemento.getBoolean(attribute));
	}

	/**
	 * restore how we're tied to the plots. A graph that wasn't following stays as a
	 * saved copy: its plot may not be open, or may have changed since then
	 */
	private void restoreLinks() {
		_givenTitle = _myMemento.getString(GIVEN_TITLE);
		_nameThePlot = isSet(NAME_THE_PLOT);
		_message = _myMemento.getString(MESSAGE);

		final String start = _myMemento.getString(LOCKED_START);
		final String end = _myMemento.getString(LOCKED_END);
		if (isSet(LOCK_TIME_PERIOD) && start != null && end != null) {
			setLockedPeriod(new Range(Double.parseDouble(start), Double.parseDouble(end)));
			_thePlot.getDomainAxis().setRange(_lockedPeriod);
			_lockTimePeriod.setChecked(true);
			_fitWhenUnlocked = true;
		}

		final String copy = "Saved copy of the graph from " + _plotName;
		showTitles(_message.isEmpty() ? copy : copy + ". " + _message);

		final boolean listen = _binder != null && isSet(LISTEN_FOR_CHANGES);
		_listenForDataChanges.setChecked(listen);
		_follower.setListeningForData(listen);

		if (_binder != null && isSet(FOLLOW_OPEN_PLOT)) {
			_followOpenPlot.setChecked(true);
			_follower.setFollowing(true);

			// a plot may already be active, in which case we won't be told about it. Wait
			// for the window to finish opening
			Display.getDefault().asyncExec(() -> {
				if (!_plotControl.isDisposed()) {
					attachToActivePlot();
				}
			});
		}
		updateActions();
	}

	private void rtfToClipboard(final String fName, final Dimension dim) {
		// Issue #520 - Copy WMF embedded in RTF
		ByteArrayOutputStream os = null;
		DataInputStream dis = null;
		try {
			os = new ByteArrayOutputStream();
			final RTFWriter writer = new RTFWriter(os);
			final File file = new File(fName);
			final byte[] data = new byte[(int) file.length()];
			dis = new DataInputStream(new FileInputStream(file));
			dis.readFully(data);
			writer.writeHeader();
			writer.writeEmfPicture(data, dim.getWidth(), dim.getHeight());
			writer.writeTail();

			final RTFTransfer rtfTransfer = RTFTransfer.getInstance();
			final Clipboard clipboard = new Clipboard(Display.getDefault());
			final Object[] rtfData = new Object[] { os.toString() };
			clipboard.setContents(rtfData, new Transfer[] { rtfTransfer });
		} catch (final Exception e1) {
			final IStatus status = new Status(IStatus.ERROR, PlotViewerPlugin.PLUGIN_ID, e1.getLocalizedMessage(), e1);
			XYPlotPlugin.getDefault().getLog().log(status);
		} finally {
			if (os != null) {
				try {
					os.close();
				} catch (final IOException e1) {
					// ignore
				}
			}
			if (dis != null) {
				try {
					dis.close();
				} catch (final IOException e1) {
					// ignore
				}
			}
		}

	}

	/**
	 * right - store ourselves into the supplied memento object
	 *
	 * @param memento
	 */
	@Override
	public void saveState(final IMemento memento) {
		// check we have some data
		if (_thePlotArea == null)
			return;

		// let our parent go for it first
		super.saveState(memento);

		try {
			final XMLMemento settings = XMLMemento.createWriteRoot("XYPlot");
			saveSettings(settings);
			getStateFiles().write(settings, _dataset);
			memento.putString(STATE_ID, _stateId.toString());
		} catch (final IOException | RuntimeException e) {
			CorePlugin.logError(IStatus.ERROR, "Failed to save XY Plot", e);
		}
	}

	private XYPlotStateFiles getStateFiles() {
		return new XYPlotStateFiles(XYPlotPlugin.getDefault().getStateLocation().append("plots").toFile(), _stateId);
	}

	/**
	 * store everything but the lines
	 */
	private void saveSettings(final IMemento memento) {
		memento.putString(TITLE, _myTitle);
		memento.putString(UNITS, _myUnits);
		memento.putString(PLOT_NAME, _plotName);
		memento.putBoolean(NAME_THE_PLOT, _nameThePlot);
		memento.putString(GIVEN_TITLE, _givenTitle);
		memento.putString(MESSAGE, _message);

		// how we're tied to the plots
		if (_binder != null) {
			_binder.getRecipe().toMemento(memento);
		}
		memento.putBoolean(FOLLOW_OPEN_PLOT, _followOpenPlot.isChecked());
		memento.putBoolean(LISTEN_FOR_CHANGES, _listenForDataChanges.isChecked());
		memento.putBoolean(LOCK_TIME_PERIOD, _lockedPeriod != null);
		if (_lockedPeriod != null) {
			memento.putString(LOCKED_START, Double.toString(_lockedPeriod.getLowerBound()));
			memento.putString(LOCKED_END, Double.toString(_lockedPeriod.getUpperBound()));
		}

		// sort out the fixed duration bits
		memento.putBoolean(DISPLAY_FIXED_DURATION, this._thePlotArea.getDisplayFixedDuration());
		memento.putString(FIXED_DURATION, "" + this._thePlotArea.getFixedDuration().getMillis());

		// store whether the axes are switched
		memento.putString(DO_WATERFALL, Boolean.toString(_switchAxes.isChecked()));

		final XStream xs = XYPlotStateXml.writer();
		String str;

		// String str = xs.toXML(_theFormatter);
		if (_theFormatter != null) {
			str = xs.toXML(_theFormatter);
			memento.putString(FORMATTER, str);
		}

		// now the other plot bits
		// @@
		storeFont(memento, PLOT_ATTRIBUTES.AxisFont, _thePlotArea.getAxisFont());
		storeFont(memento, PLOT_ATTRIBUTES.TickFont, _thePlotArea.getTickFont());
		storeFont(memento, PLOT_ATTRIBUTES.TitleFont, _thePlotArea.getTitleFont());
		str = xs.toXML(new Integer(_thePlotArea.getDataLineWidth()));
		memento.putString(PLOT_ATTRIBUTES.LineWidth, str);
		str = xs.toXML(_thePlotArea.getTitle().getText());
		memento.putString(PLOT_ATTRIBUTES.Title, str);
		str = xs.toXML(_thePlotArea.getX_AxisTitle());
		memento.putString(PLOT_ATTRIBUTES.X_Title, str);
		str = xs.toXML(_thePlotArea.getY_AxisTitle());
		memento.putString(PLOT_ATTRIBUTES.Y_Title, str);
		str = xs.toXML(_thePlotArea.getLabelFormat());
		memento.putString(PLOT_ATTRIBUTES.LabelFormat, str);
		str = xs.toXML(new Boolean(_thePlotArea.getRelativeTimes()));
		memento.putString(PLOT_ATTRIBUTES.RelativeTimes, str);
		str = xs.toXML(new Boolean(_thePlotArea.isShowSymbols()));
		memento.putString(PLOT_ATTRIBUTES.ShowSymbols, str);
		memento.putString(PLOT_ATTRIBUTES.SymbolSize, Double.toString(_thePlotArea.getSymbolSize()));
		memento.putBoolean(PLOT_ATTRIBUTES.CentreWindow, _thePlotArea.getCentreWindow());
		memento.putBoolean(PLOT_ATTRIBUTES.ShowLegend, _thePlotArea.isShowLegend());
		storeFont(memento, PLOT_ATTRIBUTES.LegendFont, _thePlotArea.getLegendFont());
		memento.putBoolean(PLOT_ATTRIBUTES.GrowTimes, _growPlot.isChecked());
		memento.putBoolean(PLOT_ATTRIBUTES.HideCrosshairs, _hideCrosshairs.isChecked());
	}

	/**
	 * Passing the focus request to the viewer's control.
	 */
	@Override
	public void setFocus() {
		// viewer.getControl().setFocus();
	}

	/**
	 * show the current time of the plot
	 */
	private void showTime(final HiResDate time) {
		if (_thePlot != null) {
			// right tell the plot it's new time
			_thePlot.newTime(null, time, null);

			// and tell the plot holder to redraw everything
			_chartInPanel.newTime(null, time, null);

			refreshPlot();
		}
	}

	/**
	 * show some lines that can't be calculated again
	 *
	 * @param title        - the title for the plot
	 * @param dataset      - the dataset to plot
	 * @param units        - the units (for the y axis)
	 * @param theFormatter - an object capable of applying formatting to the plot
	 * @param source       - the plot that the data comes from
	 */
	public void showPlot(final String title, final AbstractSeriesDataset dataset, final String units,
			final formattingOperation theFormatter, final PlotSource source) {
		startPlot(title, units, theFormatter, source);
		_binder = null;
		_tracks = null;
		_listenForDataChanges.setChecked(false);

		if (dataset != null) {
			// store the incoming data, so we can save it when/if
			// Eclipse closes with this view still open
			_dataset = dataset;
			fillThePlot(title, units, theFormatter, dataset, null);
		}

		_follower.setListeningForData(false);
		_follower.attach(source);
		updateActions();
	}

	/**
	 * show the lines for some tracks
	 *
	 * @param title  - the title for the plot
	 * @param binder - calculates the lines
	 * @param tracks - the tracks to use
	 * @param period - the period to show
	 * @param source - the plot that the tracks are in
	 */
	public void showPlot(final String title, final RecipeBinder binder, final TrackBinding tracks,
			final TimePeriod period, final PlotSource source) {
		final CalculationHolder calc = binder.getCalculation();
		// a state value's title already has its units (#1415)
		final String axisTitle = calc._theCalc instanceof StateCalc ? calc._theCalc.getTitle()
				: calc._theCalc.toString() + " (" + calc._theCalc.getUnits() + ")";
		startPlot(title, axisTitle, calc._theFormatter, source);

		_binder = binder;
		_tracks = tracks;
		_period = period;
		_listenForDataChanges.setChecked(true);

		final AbstractSeriesDataset dataset = calculate().dataset();
		if (dataset != null) {
			_dataset = dataset;
			fillThePlot(_myTitle, _myUnits, _theFormatter, dataset, calc._theCalc);
		}

		_follower.setListeningForData(true);
		_follower.attach(source);
		updateActions();
	}

	/**
	 * get ready for a new graph. There may be one here already, if the user makes
	 * the same graph again, maybe from another plot
	 */
	private void startPlot(final String title, final String units, final formattingOperation theFormatter,
			final PlotSource source) {
		_myTitle = title;
		_myUnits = units;
		_theFormatter = theFormatter;
		_plotName = source.name();
		_nameThePlot = false;
		_message = "";
		_lockedPeriod = null;
		setPartName(_myTitle);

		// the new chart has none of these
		_follower.setFollowing(false);
		for (final Action action : new Action[] { _followOpenPlot, _lockTimePeriod, _switchAxes, _growPlot,
				_hideCrosshairs }) {
			action.setChecked(false);
		}
	}

	private void storeFont(final IMemento memento, final String entryHeader, final Font theFont) {
		// write elements
		memento.putInteger(entryHeader + "_SIZE", theFont.getSize());
		memento.putString(entryHeader + "_FAMILY", theFont.getFamily());
		memento.putInteger(entryHeader + "_STYLE", theFont.getStyle());
	}

	final void wmfToClipboard() {
		// create the metafile graphics
		final String dir = System.getProperty("java.io.tmpdir");
		final MetafileCanvasGraphics2d mf = new MetafileCanvasGraphics2d(dir, (Graphics2D) _chartInPanel.getGraphics());

		doWMF(mf);

		// try to get the filename
		final String fName = MetafileCanvasGraphics2d.getLastFileName();

		// get the dimensions of the last plot operation
		final Dimension dim = MetafileCanvasGraphics2d.getLastScreenSize();

		// try to copy the wmf to the clipboard
		if (Platform.OS_WIN32.equals(Platform.getOS()) && Platform.ARCH_X86.equals(Platform.getOSArch())) {
			try {
				// create the clipboard
				final ClipboardCopy cc = new ClipboardCopy();

				cc.copyWithPixelSize(fName, dim.width, dim.height, false);
			} catch (final Exception e) {
				MWC.Utilities.Errors.Trace.trace(e, "Whilst writing WMF to clipboard");
			}
		} else {
			rtfToClipboard(fName, dim);
		}

	}

	final void wmfToFile() {
		// create the metafile graphics
		final String dir;

		// retrieve the prefs location for writing WMF
		final String tmpDir = CorePlugin.getDefault().getPreferenceStore().getString(PreferenceConstants.WMF_DIRECTORY);

		// did we find the preference for the WMF location?
		if (tmpDir != null && !tmpDir.isEmpty()) {
			dir = tmpDir;
		} else {
			dir = System.getProperty("java.io.tmpdir");
		}

		if (_plotControl == null || _plotControl.isDisposed()) {
			return;
		}
		// ok, setup the export
		final Point size = _plotControl.getSize();
		final BufferedImage image = new BufferedImage(size.x, size.x, BufferedImage.TYPE_INT_RGB);
		final Graphics2D g2d = image.createGraphics();
		_chartInPanel.setSize(size.x, size.y);
		_chartInPanel.paint(g2d);
		final MetafileCanvasGraphics2d mf = new MetafileCanvasGraphics2d(dir, g2d);

		doWMF(mf);
	}
}
