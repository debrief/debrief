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
package org.mwc.cmap.TimeController.views;

import MWC.GenericData.HiResDate;
import MWC.GenericData.TimePeriod;

/**
 * How the Time Controller's selected period follows the data. Kept apart
 * from the view so it can be tested without a workbench.
 */
public final class PeriodSelection {

	/**
	 * the selected period to show once the data's period changes from
	 * {@code oldOuter} to {@code newPeriod}. If the analyst had narrowed the
	 * selection, keep it (trimmed to the new data); if they had everything
	 * selected, or it no longer overlaps the data, select all of it (#5133).
	 */
	public static TimePeriod afterPeriodChange(final TimePeriod oldOuter, final TimePeriod oldSelection,
			final TimePeriod newPeriod) {
		if (oldOuter == null || oldSelection == null || oldSelection.equals(oldOuter)) {
			return newPeriod;
		}
		final HiResDate start = oldSelection.getStartDTG().greaterThan(newPeriod.getStartDTG())
				? oldSelection.getStartDTG()
				: newPeriod.getStartDTG();
		final HiResDate end = oldSelection.getEndDTG().lessThan(newPeriod.getEndDTG()) ? oldSelection.getEndDTG()
				: newPeriod.getEndDTG();
		if (!end.greaterThan(start)) {
			return newPeriod;
		}
		return new TimePeriod.BaseTimePeriod(start, end);
	}

	private PeriodSelection() {
	}
}
