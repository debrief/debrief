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

package Debrief.ReaderWriter.XML.Tactical;

import java.text.ParseException;
import java.util.Enumeration;

import org.w3c.dom.Document;
import org.w3c.dom.Element;

import Debrief.Wrappers.CompositeTrackWrapper;
import Debrief.Wrappers.TrackWrapper;
import Debrief.Wrappers.Track.ICompositeTrackSegment;
import Debrief.Wrappers.Track.PlanningSegment;
import Debrief.Wrappers.Track.TrackSegment;
import MWC.GUI.Editable;
import MWC.GUI.Layers;
import MWC.GUI.Properties.TimeFrequencyPropertyEditor;
import MWC.GenericData.HiResDate;
import MWC.GenericData.WorldLocation;
import MWC.Utilities.ReaderWriter.XML.Util.LocationHandler;
import MWC.Utilities.TextFormatting.DebriefFormatDateTime;

public class CompositeTrackHandler extends TrackHandler {
	private static final String COMPOSITE_TRACK = "composite_track";
	private static final String ORIGIN = "Origin";
	private static final String START_TIME = "StartTime";
	private static final String SYMBOL_INTERVAL = "SymbolIntervalMillis";
	private static final String LABEL_INTERVAL = "LabelIntervalMillis";
	private static final String ARROW_INTERVAL = "ArrowIntervalMillis";

	private static void exportCompositeTrackObject(final TrackWrapper track, final Element trk, final Document doc) {
		final Enumeration<Editable> allItems = track.elements();
		while (allItems.hasMoreElements()) {
			final Editable next = allItems.nextElement();
			if (next instanceof TrackSegment && next instanceof ICompositeTrackSegment) {
				exportThisCompositeTrackSegment(doc, trk, (TrackSegment) next);
			}
		}
	}

	private static void exportThisCompositeTrackSegment(final org.w3c.dom.Document doc, final Element trk,
			final TrackSegment segment) {
		if (segment instanceof PlanningSegment.ClosingSegment) {
			PlanningSegmentHandler.exportThisClosingSegment(doc, trk, (PlanningSegment) segment);
		} else if (segment instanceof PlanningSegment) {
			PlanningSegmentHandler.exportThisSegment(doc, trk, (PlanningSegment) segment);
		}
	}

	public static void exportTrack(final Debrief.Wrappers.TrackWrapper track, final org.w3c.dom.Element parent,
			final org.w3c.dom.Document doc) {
		final CompositeTrackWrapper comp = (CompositeTrackWrapper) track;
		final Element trk = doc.createElement(COMPOSITE_TRACK);
		parent.appendChild(trk);

		// now the child track elements
		exportTrackObject(track, trk, doc);

		// start off with the origin for the data
		LocationHandler.exportLocation(comp.getOrigin(), ORIGIN, trk, doc);

		// now the child composite_track elements
		exportCompositeTrackObject(track, trk, doc);

		// and the DTG
		trk.setAttribute(START_TIME, writeThis(comp.getStartDate()));

		// we also wish to store the symbol and label frequencies - they're more
		// effective in
		// planning charts
		trk.setAttribute(SYMBOL_INTERVAL, writeThis(toMillis(track.getSymbolFrequency())));
		trk.setAttribute(LABEL_INTERVAL, writeThis(toMillis(track.getLabelFrequency())));
		trk.setAttribute(ARROW_INTERVAL, writeThis(toMillis(track.getArrowFrequency())));
	}

	private static HiResDate fromMillis(final String value) {
		final long millis = Long.parseLong(value);
		return new HiResDate(0, millis == TimeFrequencyPropertyEditor.SHOW_ALL_FREQUENCY ? millis : millis * 1000);
	}

	private static long toMillis(final HiResDate frequency) {
		final long micros = frequency.getMicros();
		return micros == TimeFrequencyPropertyEditor.SHOW_ALL_FREQUENCY ? micros : micros / 1000;
	}

	protected WorldLocation _origin;

	protected HiResDate _startTime;

	public CompositeTrackHandler(final Layers theLayers) {
		super(theLayers, COMPOSITE_TRACK);

		// add our own special handlers
		addHandler(new LocationHandler(ORIGIN) {

			@Override
			public void setLocation(final WorldLocation res) {
				_origin = res;
			}
		});

		addAttributeHandler(new HandleAttribute(START_TIME) {
			@Override
			public void setValue(final String name, final String value) {
				try {
					_startTime = DebriefFormatDateTime.parseThis(value);
				} catch (final ParseException e) {
					reportProblem("While parsing date" + ": " + e.getMessage(), e);
				}
			}
		});

		// note: the frequencies are set before the track has any legs, so they don't
		// replace the formatting that was stored with each position
		addAttributeHandler(new HandleAttribute(SYMBOL_INTERVAL) {
			@Override
			public void setValue(final String name, final String value) {
				_myTrack.setSymbolFrequency(fromMillis(value));
			}
		});
		addAttributeHandler(new HandleAttribute(LABEL_INTERVAL) {
			@Override
			public void setValue(final String name, final String value) {
				_myTrack.setLabelFrequency(fromMillis(value));
			}
		});
		addAttributeHandler(new HandleAttribute(ARROW_INTERVAL) {
			@Override
			public void setValue(final String name, final String value) {
				_myTrack.setArrowFrequency(fromMillis(value));
			}
		});

	}

	@Override
	public void elementClosed() {
		// sort out the origin and start time
		final CompositeTrackWrapper comp = (CompositeTrackWrapper) super._myTrack;
		comp.setOrigin(_origin);
		comp.setStartDate(_startTime);

		// and let the parent do its bit
		super.elementClosed();

		// and trigger a recalculation
		comp.recalculate();

		// and do some resetting
		_origin = null;
		_startTime = null;
	}

	@Override
	protected TrackWrapper getWrapper() {
		return new CompositeTrackWrapper(null, null);
	}

}
