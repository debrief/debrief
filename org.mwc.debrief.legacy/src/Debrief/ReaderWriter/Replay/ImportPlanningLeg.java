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

package Debrief.ReaderWriter.Replay;

import java.text.ParseException;
import java.util.StringTokenizer;

import Debrief.Wrappers.Track.PlanningSegment;
import MWC.GUI.Properties.PlanningLegCalcModelPropertyEditor;
import MWC.GenericData.Duration;
import MWC.GenericData.WorldDistance;
import MWC.GenericData.WorldSpeed;
import MWC.Utilities.ReaderWriter.AbstractPlainLineImporter;
import MWC.Utilities.ReaderWriter.XML.MWCXMLReader;

/**
 * Reads one leg of a planning track. There are three line types, one per calculation model; each
 * gives two of range (yards), speed (knots) and time (seconds), always in that order:
 *
 * <pre>
 * ;PLANNING_RANGE_SPEED: TRACK LEG RRRR SSS CCC [CLOSING]
 * ;PLANNING_RANGE_TIME:  TRACK LEG RRRR TTT CCC [CLOSING]
 * ;PLANNING_SPEED_TIME:  TRACK LEG SSS TTT CCC [CLOSING]
 * </pre>
 *
 * Legs are written by {@link ImportPlanningLegOrigin}, with the track's origin.
 */
final class ImportPlanningLeg extends AbstractPlainLineImporter {

	static ImportPlanningLeg rangeSpeed() {
		return new ImportPlanningLeg(";PLANNING_RANGE_SPEED:", PlanningLegCalcModelPropertyEditor.RANGE_SPEED, true,
				true, false);
	}

	static ImportPlanningLeg rangeTime() {
		return new ImportPlanningLeg(";PLANNING_RANGE_TIME:", PlanningLegCalcModelPropertyEditor.RANGE_TIME, true,
				false, true);
	}

	static ImportPlanningLeg speedTime() {
		return new ImportPlanningLeg(";PLANNING_SPEED_TIME:", PlanningLegCalcModelPropertyEditor.SPEED_TIME, false,
				true, true);
	}

	private final String _myType;
	private final int _calculation;
	private final boolean _hasRange;
	private final boolean _hasSpeed;
	private final boolean _hasTime;

	private ImportPlanningLeg(final String type, final int calculation, final boolean hasRange,
			final boolean hasSpeed, final boolean hasTime) {
		_myType = type;
		_calculation = calculation;
		_hasRange = hasRange;
		_hasSpeed = hasSpeed;
		_hasTime = hasTime;
	}

	@Override
	public boolean canExportThis(final Object val) {
		return false;
	}

	@Override
	public String exportThis(final MWC.GUI.Plottable theWrapper) {
		throw new IllegalArgumentException("Don't export with this class, use ImportPlanningLegOrigin");
	}

	@Override
	public String getYourType() {
		return _myType;
	}

	@Override
	public Object readThisLine(final String theLine) throws ParseException {
		final StringTokenizer st = new StringTokenizer(theLine);

		// skip the comment identifier
		st.nextToken();

		// get the (possibly multi-word) track and leg names
		final String theTrack = AbstractPlainLineImporter.checkForQuotedName(st);
		final String theLeg = AbstractPlainLineImporter.checkForQuotedName(st);

		final WorldDistance range = _hasRange
				? new WorldDistance(MWCXMLReader.readThisDouble(st.nextToken()), WorldDistance.YARDS)
				: null;
		final WorldSpeed speed = _hasSpeed
				? new WorldSpeed(MWCXMLReader.readThisDouble(st.nextToken()), WorldSpeed.Kts)
				: null;
		final Duration time = _hasTime
				? new Duration(MWCXMLReader.readThisDouble(st.nextToken()), Duration.SECONDS)
				: null;
		final double course = MWCXMLReader.readThisDouble(st.nextToken());

		final boolean closing = st.hasMoreTokens() && ImportPlanningLegOrigin.CLOSING.equals(st.nextToken());

		final PlanningSegment res = closing ? new PlanningSegment.ClosingSegment(theLeg, course, speed, range)
				: new PlanningSegment(theLeg, course, speed, range);

		if (time != null) {
			res.setDuration(time);
		}
		res.setParentName(theTrack);
		res.setCalculation(_calculation);

		return res;
	}
}
