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

package Debrief.Tools.FilterOperations;

import java.awt.datatransfer.Clipboard;
import java.awt.datatransfer.ClipboardOwner;
import java.awt.datatransfer.StringSelection;
import java.awt.datatransfer.Transferable;
import java.text.DecimalFormat;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;

import javax.swing.JOptionPane;

import MWC.Tools.Tote.DeltaRateToteCalculation;
import MWC.Tools.Tote.TimeWindowRateCalculation;
import MWC.Tools.Tote.toteCalculation;
// Copyright MWC 1999, Debrief 3 Project
import Debrief.Tools.Tote.Calculations.atbCalc;
import Debrief.Tools.Tote.Calculations.bearingCalc;
import Debrief.Tools.Tote.Calculations.bearingRateCalc;
import Debrief.Tools.Tote.Calculations.colorCalc;
import Debrief.Tools.Tote.Calculations.courseCalc;
import Debrief.Tools.Tote.Calculations.courseDeltaAverageCalc;
import Debrief.Tools.Tote.Calculations.courseDeltaRateRateCalc;
import Debrief.Tools.Tote.Calculations.DeltaRateToteCalcImplementation;
import Debrief.Tools.Tote.Calculations.depthCalc;
import Debrief.Tools.Tote.Calculations.plainCalc;
import Debrief.Tools.Tote.Calculations.rangeCalc;
import Debrief.Tools.Tote.Calculations.relBearingCalc;
import Debrief.Tools.Tote.Calculations.speedCalc;
import Debrief.Tools.Tote.Calculations.speedDeltaAverageCalc;
import Debrief.Tools.Tote.Calculations.speedRateRateCalc;
import Debrief.Tools.Tote.Calculations.tidyTimeCalc;
import Debrief.Tools.Tote.Calculations.timeCalc;
import MWC.GUI.Editable;
import MWC.GenericData.HiResDate;
import MWC.GenericData.Watchable;
import MWC.GenericData.WatchableList;

public class CopyTimeDataToClipboard implements FilterOperation, ClipboardOwner {
	//////////////////////////////////////////////////
	// member variables
	//////////////////////////////////////////////////

	/** what we write when there isn't a value */
	private static final String NOT_APPLICABLE = " ";

	/** a rate needs at least this many points */
	private static final int MIN_RATE_POINTS = 3;

	/**
	 * whether this calculation relates one track to another, rather than
	 * describing the track the row is for
	 */
	private static boolean isRelative(final toteCalculation calc) {
		// note: ATB is a type of relative bearing
		return calc instanceof rangeCalc || calc instanceof bearingCalc || calc instanceof relBearingCalc
				|| calc instanceof bearingRateCalc;
	}

	private static String tidyUp(final String txt) {
		return txt.replace('\n', ' ');
	}

	/**
	 * the period this operation covers
	 */
	private HiResDate _start_time = null;

	private HiResDate _end_time = null;

	/**
	 * the tracks we should cover
	 */
	private java.util.Vector<WatchableList> _theTracks = null;

	/**
	 * the primary track for the relative parameters
	 */
	private MWC.GenericData.WatchableList _thePrimary = null;

	// the line-break character
	private final String _theSeparator = "\n";

	/**
	 * the tab character
	 */
	private final char tab = '\t';

	/**
	 * the list of calculations we know how to perform
	 */
	private final java.util.Vector<plainCalc> _theOperations;

	/**
	 * how we write the rates. They're per second, so the couple of decimal places
	 * used for speed and course would turn most of them into zero
	 */
	private final DecimalFormat _rateFormat = new DecimalFormat("0.000000");

	///////////////////////////////////////////////////
	// constructor
	//////////////////////////////////////////////////
	public CopyTimeDataToClipboard() {
		_theOperations = new java.util.Vector<plainCalc>(0, 1);

		_theOperations.addElement(new timeCalc());
		_theOperations.addElement(new tidyTimeCalc());
		_theOperations.addElement(new depthCalc());
		_theOperations.addElement(new speedCalc());
		_theOperations.addElement(new speedDeltaAverageCalc());
		_theOperations.addElement(new speedRateRateCalc());
		_theOperations.addElement(new courseCalc());
		_theOperations.addElement(new courseDeltaAverageCalc());
		_theOperations.addElement(new courseDeltaRateRateCalc());
		_theOperations.addElement(new rangeCalc());
		_theOperations.addElement(new bearingCalc());
		_theOperations.addElement(new relBearingCalc());
		_theOperations.addElement(new atbCalc());
		_theOperations.addElement(new bearingRateCalc());
		_theOperations.addElement(new colorCalc());
	}

	@Override
	public final void actionPerformed(final java.awt.event.ActionEvent p1) {

	}

	/**
	 * calculate the rates for a set of points, as the time-variable plots do
	 *
	 * @param items the points, in time order
	 * @return for each rate calculation, a value per point
	 */
	private Map<toteCalculation, double[]> calculateRates(final Watchable[] items) {
		final Map<toteCalculation, double[]> res = new HashMap<toteCalculation, double[]>();
		if (items.length < MIN_RATE_POINTS) {
			return res;
		}

		final HiResDate[] times = new HiResDate[items.length];
		for (int i = 0; i < items.length; i++) {
			times[i] = items[i].getTime();
		}

		for (final plainCalc calc : _theOperations) {
			if (calc instanceof DeltaRateToteCalculation) {
				final long window = calc instanceof TimeWindowRateCalculation
						? ((TimeWindowRateCalculation) calc).getWindowSizeMillis()
						: DeltaRateToteCalcImplementation.TIME_WINDOW;
				res.put(calc, ((DeltaRateToteCalculation) calc).calculate(items, times, window));
			}
		}
		return res;
	}

	@Override
	public final void close() {

	}

	@Override
	public final void execute() {
	}

	/**
	 * write one point's data, as a line of the table
	 */
	private void appendRow(final StringBuffer str, final WatchableList track, final Watchable item,
			final Watchable primary, final Map<toteCalculation, double[]> rates, final int index) {
		// put in the boat name
		str.append(tidyUp(track.getName()) + tab);

		for (final plainCalc calc : _theOperations) {
			final String value;
			if (calc instanceof DeltaRateToteCalculation) {
				value = formatRate(rates.get(calc), index);
			} else if (isRelative(calc)) {
				value = calc.update(primary, item, item.getTime());
			} else {
				// this describes the track that the row is for
				value = calc.update(item, item, item.getTime());
			}
			str.append(value + tab);
		}

		// append the name of the nearest item in this list
		str.append(tidyUp(item.getName()) + tab);

		// append the name of the primary item we are being calculated against
		str.append((primary != null ? primary.getName() : "n/a") + tab);

		// and onto the next line
		str.append(_theSeparator);
	}

	/**
	 * write one track's data, a line for each point in the time period
	 */
	private void appendTrack(final StringBuffer str, final WatchableList track, final WatchableList thePrimary) {
		final Collection<Editable> inPeriod = track.getItemsBetween(_start_time, _end_time);
		if (inPeriod == null) {
			// no data in this period
			return;
		}
		final Watchable[] items = inPeriod.toArray(new Watchable[0]);

		// the rates come from neighbouring points, so work them out for the whole track
		final Map<toteCalculation, double[]> rates = calculateRates(items);

		for (int i = 0; i < items.length; i++) {
			// find the fix on the primary track which is nearest in time to this one
			final Watchable[] nearest = thePrimary.getNearestTo(items[i].getTime());
			final Watchable primary = nearest.length > 0 ? nearest[0] : null;
			appendRow(str, track, items[i], primary, rates, i);
		}
	}

	/**
	 * write the table of data
	 *
	 * @param thePrimary the track that relative data is measured from
	 */
	final String createText(final WatchableList thePrimary) {
		final StringBuffer str = new StringBuffer(2000);

		// produce the header line
		str.append("Track" + tab);
		for (final plainCalc calc : _theOperations) {
			str.append(calc.getTitle() + "(" + calc.getUnits() + ")" + tab);
		}
		str.append("Name" + tab);
		str.append("PrimaryName" + tab);
		str.append(_theSeparator);

		// now produce the rows of data themselves
		for (final WatchableList track : _theTracks) {
			appendTrack(str, track, thePrimary);
		}

		return str.toString();
	}

	private String formatRate(final double[] rates, final int index) {
		if (rates == null || index >= rates.length || !Double.isFinite(rates[index])) {
			return NOT_APPLICABLE;
		}
		return _rateFormat.format(rates[index]);
	}

	@Override
	public final MWC.GUI.Tools.Action getData() {
// retrieve the necessary input data
		_thePrimary = getPrimary();

// check it worked
		if (_thePrimary != null) {

			// create the clipboard buffer
			final Clipboard clip = java.awt.Toolkit.getDefaultToolkit().getSystemClipboard();

			// put the string in a holder
			final StringSelection sel = new java.awt.datatransfer.StringSelection(createText(_thePrimary));

			// and put it on the clipboard
			clip.setContents(sel, this);

		} // whether a valid value was returned

// return the new action
		return null;
	}

	@Override
	public final String getDescription() {
		String res = "2. Select tracks to be recorded";
		res += _theSeparator + "3. Select time period to cover";
		res += _theSeparator + "4. Press 'Apply' button";
		res += _theSeparator + "5. Select primary track when requested";
		res += _theSeparator + "The data will appear in comma-separated form on the clipboard";
		return res;
	}

	@Override
	public final String getImage() {
		return null;
	}

	@Override
	public final String getLabel() {
		return "Copy data to the clipboard";
	}

	public WatchableList getPrimary() {
		WatchableList res = null;

		// check we have some tracks selected
		if (_theTracks != null) {
			final Object[] opts = new Object[_theTracks.size()];
			_theTracks.copyInto(opts);
			res = (WatchableList) JOptionPane.showInputDialog(null, "Which is the primary track?",
					"Copy time variables", JOptionPane.QUESTION_MESSAGE, null, opts, null);
		} else {
			MWC.GUI.Dialogs.DialogFactory.showMessage("Track Selector", "Please select one or more tracks");
		}
		return res;
	}

	@Override
	public final void lostOwnership(final Clipboard clipboard, final Transferable contents) {
		// don't bother really
	}

	/**
	 * the user has pressed RESET whilst this button is pressed
	 *
	 * @param startTime the new start time
	 * @param endTime   the new end time
	 */
	@Override
	public void resetMe(final HiResDate startTime, final HiResDate endTime) {
	}

	@Override
	public final void setPeriod(final HiResDate startDTG, final HiResDate finishDTG) {
		_start_time = startDTG;
		_end_time = finishDTG;
	}

	///////////////////////////////////////////////////////
	// nested classes
	///////////////////////////////////////////////////////

	@Override
	public final void setTracks(final java.util.Vector<WatchableList> selectedTracks) {
		_theTracks = selectedTracks;
	}
}
