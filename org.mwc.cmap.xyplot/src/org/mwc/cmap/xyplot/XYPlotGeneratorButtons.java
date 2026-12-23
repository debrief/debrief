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

package org.mwc.cmap.xyplot;

import java.util.ArrayList;
import java.util.Arrays;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Vector;

import org.eclipse.core.runtime.IAdaptable;
import org.eclipse.core.runtime.IStatus;
import org.eclipse.jface.action.Action;
import org.eclipse.jface.action.IMenuManager;
import org.eclipse.jface.action.Separator;
import org.eclipse.jface.dialogs.MessageDialog;
import org.eclipse.jface.window.Window;
import org.eclipse.swt.SWT;
import org.eclipse.swt.events.KeyAdapter;
import org.eclipse.swt.events.KeyEvent;
import org.eclipse.swt.events.SelectionAdapter;
import org.eclipse.swt.events.SelectionEvent;
import org.eclipse.swt.layout.RowLayout;
import org.eclipse.swt.widgets.Combo;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Label;
import org.eclipse.ui.IEditorPart;
import org.eclipse.ui.IViewReference;
import org.eclipse.ui.IWorkbench;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.IWorkbenchWindow;
import org.eclipse.ui.PartInitException;
import org.eclipse.ui.PlatformUI;
import org.mwc.cmap.core.CorePlugin;
import org.mwc.cmap.core.property_support.RightClickSupport.RightClickContextItemGenerator;
import org.mwc.cmap.xyplot.recipe.CalculationCatalogue;
import org.mwc.cmap.xyplot.recipe.PlotSource;
import org.mwc.cmap.xyplot.recipe.RecipeBinder;
import org.mwc.cmap.xyplot.recipe.TrackBinding;
import org.mwc.cmap.xyplot.recipe.XYPlotRecipe;
import org.mwc.cmap.xyplot.views.XYPlotView;

import Debrief.Tools.FilterOperations.ShowTimeVariablePlot3.CalculationHolder;
import Debrief.Tools.FilterOperations.ShowTimeVariablePlot3.CalculationWizard;
import Debrief.Wrappers.TacticalDataWrapper;
import MWC.GUI.Editable;
import MWC.GUI.Layer;
import MWC.GUI.Layers;
import MWC.GenericData.HiResDate;
import MWC.GenericData.TimePeriod;
import MWC.GenericData.WatchableList;
import MWC.Tools.Tote.toteCalculation;

/**
 * embedded class to generate menu-items for creating tactical plot
 */
public class XYPlotGeneratorButtons implements RightClickContextItemGenerator {

	public static class GetSelection extends MessageDialog {
		private final String[] _titles;

		Object[] _choices;

		Object _result;

		int _resultIndex;

		private final String _message;

		/**
		 * @param dialogTitle
		 * @param dialogMessage
		 * @param _titles
		 * @param _choices
		 */
		public GetSelection(final String dialogTitle, final String dialogMessage, final String[] titles,
				final Object[] choices) {
			super(Display.getCurrent().getActiveShell(), dialogTitle, null, null, MessageDialog.QUESTION,
					// OK is the default, so Enter accepts the choice shown
					new String[] { "OK", "Cancel" }, 0);
			this._titles = titles;
			this._choices = choices;
			_message = dialogMessage;
		}

		@Override
		protected Control createDialogArea(final Composite parent) {
			final Composite holder = new Composite(parent, SWT.NONE);
			holder.setLayout(new RowLayout(SWT.HORIZONTAL));
			final Label selection = new Label(holder, SWT.NONE);
			selection.setText(_message);
			final Combo theOps = new Combo(holder, SWT.SIMPLE);
			theOps.addSelectionListener(new SelectionAdapter() {
				@Override
				public void widgetSelected(final SelectionEvent e) {
					final int selItem = theOps.getSelectionIndex();
					_result = _choices[selItem];
					_resultIndex = selItem;
				}
			});
			theOps.setItems(_titles);

			// right, have we asked for this one before?
			final Object lastAnswer = _pastSelections.get(_titles[0]);
			if (lastAnswer != null) {
				// re-select it then
				final Integer lastInt = (Integer) lastAnswer;
				theOps.select(lastInt.intValue());
			} else {
				// just select the first one
				theOps.select(0);
			}

			// ok - just store the current one, in case the user just 'accepts' it.
			final int selItem = theOps.getSelectionIndex();
			if (selItem != -1) {
				_result = _choices[selItem];
				_resultIndex = selItem;
			}

			theOps.addKeyListener(new KeyAdapter() {
				private long sequenceTimeOut = 0;
				private String keySequence;

				@Override
				public void keyPressed(final KeyEvent keyEvent) {
					if (!Character.isLetterOrDigit(keyEvent.character)) {
						return;
					}
					final long now = System.currentTimeMillis();
					if (now > sequenceTimeOut) {
						keySequence = "";
					}
					keySequence += Character.toLowerCase(keyEvent.character);
					sequenceTimeOut = now + 1000;
					int index = 0;
					for (final String item : _titles) {
						if (item.toLowerCase().startsWith(keySequence)) {
							// Prevent the ordinary search
							keyEvent.doit = false;
							theOps.select(index);

							_result = _choices[index];
							_resultIndex = index;

							return;
						}
						index++;
					}
					keySequence = "";
				}
			});

			return holder;
		}
	}

	/**
	 * remember past selections from the drop-down list
	 */
	private static HashMap<String, Integer> _pastSelections;

	/**
	 * the last settings that the user gave for a calculation, by its key
	 */
	private static final Map<String, Map<String, String>> _pastSettings = new HashMap<>();

	/**
	 * constructor - just initialise ourselves
	 */
	public XYPlotGeneratorButtons() {
		super();

		if (_pastSelections == null)
			_pastSelections = new HashMap<String, Integer>();
	}

	/**
	 * add items to the popup menu (if suitable tracks are selected)
	 *
	 * @param parent
	 * @param theLayers
	 * @param parentLayers
	 * @param subjects
	 */
	@Override
	public void generate(final IMenuManager parent, final Layers theLayers, final Layer[] parentLayers,
			final Editable[] subjects) {
		final Vector<Editable> candidates = new Vector<Editable>(0, 1);
		boolean duffItemFound = false;

		// right, go through the items and have a nice look at them
		for (int i = 0; i < subjects.length; i++) {
			final Editable thisE = subjects[i];

			// is this one we can watch?
			if (thisE instanceof WatchableList) {
				if (thisE instanceof TacticalDataWrapper) {
					duffItemFound = true;
				} else
					// cool, go for it
					candidates.add(thisE);
			} else
				duffItemFound = true;
		}

		if ((candidates.size() >= 1)) {
			if (duffItemFound) {
				// don't output this message, since it popups up when we're not even
				// trying to do an xy plot.
				// String txt =
				// "Sorry, not all items are suitable data-sources for an xy plot";
				// MessageDialog.openInformation(Display.getCurrent().getActiveShell(),
				// "XY Plot",
				// txt);
				return;
			} else {
				final Action viewPlot = new Action("View XY plot") {
					@Override
					public void run() {

						final IWorkbench wb = PlatformUI.getWorkbench();
						final IWorkbenchWindow win = wb.getActiveWorkbenchWindow();
						final IWorkbenchPage page = win.getActivePage();

						final IEditorPart editor = page.getActiveEditor();

						try {

							// right, we need the time controller if we're going to get the
							// times
							final String timeId = "org.mwc.cmap.TimeController.views.TimeController";
							final IViewReference timeRef = page.findViewReference(timeId);

							if (timeRef == null) {
								final String title = "XY Plot";
								final String message = "Time Controller is not open. Please open time-controller and select a time period";
								MessageDialog.openError(Display.getCurrent().getActiveShell(), title, message);
								return;
							}

							// ok, sort out what we're plotting
							// find out what the user wants to view
							final String calcKey = getChoice(subjects);

							// did user cancel?
							if (calcKey == null)
								return;

							final CalculationHolder theHolder = createCalculation(calcKey);

							// retrieve the necessary input data
							final toteCalculation myOperation = theHolder._theCalc;

							// who is the primary?
							// declare the primary track (even though we may end up not using
							// it)
							WatchableList tmpPrimary = null;

							// is this a relative calculation?
							if (theHolder._isRelative) {
								// hmm, double check we have more than one track
								if (subjects.length < 2) {
									final String title = "XY Plot";
									final String message = "You must have more than one track selected for this operation";
									MessageDialog.openError(Display.getCurrent().getActiveShell(), title, message);
									return;
								}

								// retrieve the necessary input data
								tmpPrimary = getPrimary(subjects);
							}
							final WatchableList thePrimary = tmpPrimary;

							// ////////////////////////////////////////////////
							// sort out the title
							// ////////////////////////////////////////////////
							// get the title to use
							String theTitle = myOperation.getTitle() + " vs Time plot";

							// if we just got one track - put the name in the title
							if (subjects.length == 1)
								theTitle = subjects[0].getName() + " " + theTitle;

							// is this a relative operation
							if (theHolder.isARelativeCalculation()) {
								if (thePrimary != null) {
									// if it's relative, we use the primary track name in the
									// title
									theTitle = thePrimary.getName() + " " + theTitle;
								}
							}

							// lastly, see if there is a wizard
							final CalculationWizard wizard = theHolder.getWizard();
							if (wizard != null) {
								final int res = wizard.open(theHolder._theCalc, thePrimary, subjects);
								if (res == Window.CANCEL) {
									// ok, drop out#
									return;
								}
							}

							// remember any settings, to offer them next time
							if (wizard != null) {
								_pastSettings.put(calcKey, CalculationCatalogue.paramsOf(myOperation));
							}

							// put our subjects into a list
							final List<WatchableList> theTracks = new ArrayList<>();
							final List<String> secondaryNames = new ArrayList<>();
							for (int i = 0; i < subjects.length; i++) {
								final WatchableList thisS = (WatchableList) subjects[i];
								theTracks.add(thisS);
								if (thisS != thePrimary) {
									secondaryNames.add(thisS.getName());
								}
							}

							// ///////////////////////////////////
							// NOW for the time range
							// ///////////////////////////////////
							final IAdaptable timeC = timeRef.getView(true);

							// that's it, now get the data
							final TimePeriod period = timeC.getAdapter(TimePeriod.class);
							if (period == null) {
								CorePlugin.logError(IStatus.ERROR,
										"TimeController view no longer provides TimePeriod adapter", null);
								return;
							}

							final HiResDate startTime = period.getStartDTG();
							final HiResDate endTime = period.getEndDTG();

							if ((startTime.greaterThan(endTime)) || (startTime.equals(endTime))) {
								final String title = "XY Plot";
								final String message = "No time period has been selected.\nPlease select start/stop time from the Time Controller";
								MessageDialog.openError(Display.getCurrent().getActiveShell(), title, message);
								return;
							}

							final XYPlotRecipe recipe = new XYPlotRecipe(calcKey,
									CalculationCatalogue.paramsOf(myOperation),
									thePrimary == null ? null : thePrimary.getName(), secondaryNames);

							// and the plot itself
							final String plotId = "org.mwc.cmap.xyplot.views.XYPlotView";
							final XYPlotView plotter = (XYPlotView) page.showView(plotId, theTitle,
									IWorkbenchPage.VIEW_ACTIVATE);

							try {
								plotter.showPlot(theTitle, new RecipeBinder(recipe, theHolder),
										TrackBinding.of(thePrimary, theTracks), period,
										PlotSource.of(editor, theLayers));
							} catch (final RuntimeException ex) {
								ex.printStackTrace();
								// show the error message
								CorePlugin.errorDialog("Generate XY Plot", ex.getMessage());

								// and remove the view from the screen
								page.hideView(plotter);
							}

						} catch (final PartInitException e) {
							e.printStackTrace();
						}

					}

				};

				// ok - set the image descriptor
				viewPlot.setImageDescriptor(XYPlotPlugin.getImageDescriptor("icons/document_chart.png"));

				parent.add(new Separator());
				parent.add(viewPlot);
			}
		}

	}

	private static CalculationHolder createCalculation(final String key) {
		return CalculationCatalogue.create(key, _pastSettings.getOrDefault(key, Map.of()));
	}

	/**
	 * ask which calculation to show
	 *
	 * @return its key, or null if the user cancels
	 */
	String getChoice(final Editable[] subjects) {
		final List<String> keys = new ArrayList<>(CalculationCatalogue.keys());
		// and the state values of these tracks, such as pitch (#1415)
		keys.addAll(CalculationCatalogue.stateKeys(Arrays.asList(subjects)));


		// and create the title
		final String[] choices = new String[keys.size()];
		for (int i = 0; i < choices.length; i++) {
			choices[i] = createCalculation(keys.get(i)).toString();
		}

		final GetSelection dialog = new GetSelection("View time-variable plot", "Please select the attribute to view",
				choices, keys.toArray());

		final int selection = dialog.open();
		String res;
		if (selection == 0) {
			res = (String) dialog._result;

			// right, remember what was selected
			_pastSelections.put(choices[0], new Integer(dialog._resultIndex));

		} else {
			res = null;
		}
		return res;
	}

	protected WatchableList getPrimary(final Editable[] subjects) {

		WatchableList res = null;

		// check we have some tracks selected
		if (subjects != null) {
			// sort out what we're looking at
			final String[] labels = new String[subjects.length];
			final Object[] values = new Object[subjects.length];
			for (int i = 0; i < subjects.length; i++) {
				final Editable thisE = subjects[i];
				labels[i] = thisE.toString();
				values[i] = thisE;
			}

			final GetSelection sel = new GetSelection("Select primary", "Which is the primary track", labels, values);
			final int selection = sel.open();
			if (selection == 0) {
				res = (WatchableList) sel._result;

				// right, remember what was selected
				_pastSelections.put(labels[0], new Integer(sel._resultIndex));
			}
		} else {
			MWC.GUI.Dialogs.DialogFactory.showMessage("Track Selector", "Please select one or more tracks");
		}
		return res;

	}
}