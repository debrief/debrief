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
package Debrief.ReaderWriter.Replay;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Enumeration;
import java.util.List;

import Debrief.Wrappers.FixWrapper;
import Debrief.Wrappers.TrackWrapper;
import Debrief.Wrappers.Track.TrackSegment;
import MWC.GUI.Editable;
import MWC.GenericData.HiResDate;
import MWC.Utilities.TextFormatting.GMTDateFormat;

/**
 * Finds unusual gaps in a track's positions, so the analyst hears about them
 * at import rather than discovering a DR track in the wrong place later
 * (#1362).
 */
public final class TrackGaps {

	/** a gap must be this many times the track's usual interval... */
	static final int TIMES_USUAL = 5;

	/** ...and at least this long */
	static final long MIN_GAP_MILLIS = 2 * 60 * 1000L;

	/** fewer intervals than this and there's no "usual" to compare with */
	private static final int MIN_INTERVALS = 3;

	/** don't list more than this per track */
	static final int MAX_LISTED = 5;

	/**
	 * @return a description of each gap in this track, empty if none
	 */
	public static List<String> describe(final TrackWrapper track) {
		final List<long[]> gaps = new ArrayList<>();
		final Enumeration<Editable> segments = track.getSegments().elements();
		while (segments.hasMoreElements()) {
			final Editable seg = segments.nextElement();
			if (seg instanceof TrackSegment) {
				gaps.addAll(find(times((TrackSegment) seg)));
			}
		}
		final List<String> res = new ArrayList<>();
		final GMTDateFormat df = new GMTDateFormat("yyMMdd HH:mm:ss");
		for (int i = 0; i < gaps.size() && i < MAX_LISTED; i++) {
			final long[] gap = gaps.get(i);
			res.add(track.getName() + ": no positions for " + duration(gap[1] - gap[0]) + ", from "
					+ df.format(new HiResDate(gap[0]).getDate()) + " to " + df.format(new HiResDate(gap[1]).getDate()));
		}
		if (gaps.size() > MAX_LISTED) {
			res.add(track.getName() + ": " + (gaps.size() - MAX_LISTED) + " more gaps");
		}
		return res;
	}

	/** gaps (start, end millis) in these ascending times */
	static List<long[]> find(final long[] times) {
		final List<long[]> res = new ArrayList<>();
		if (times.length < MIN_INTERVALS + 1) {
			return res;
		}
		final long[] intervals = new long[times.length - 1];
		for (int i = 1; i < times.length; i++) {
			intervals[i - 1] = times[i] - times[i - 1];
		}
		final long[] sorted = intervals.clone();
		Arrays.sort(sorted);
		final long usual = sorted[sorted.length / 2];
		final long limit = Math.max(usual * TIMES_USUAL, MIN_GAP_MILLIS);
		for (int i = 0; i < intervals.length; i++) {
			if (intervals[i] > limit) {
				res.add(new long[] { times[i], times[i + 1] });
			}
		}
		return res;
	}

	static String duration(final long millis) {
		final long mins = Math.round(millis / 60000d);
		if (mins >= 120) {
			return (mins / 60) + " h " + (mins % 60) + " min";
		}
		return mins + " min";
	}

	private static long[] times(final TrackSegment seg) {
		final List<Long> list = new ArrayList<>();
		final Enumeration<Editable> fixes = seg.elements();
		while (fixes.hasMoreElements()) {
			final Editable e = fixes.nextElement();
			if (e instanceof FixWrapper) {
				list.add(((FixWrapper) e).getDTG().getDate().getTime());
			}
		}
		final long[] res = new long[list.size()];
		for (int i = 0; i < res.length; i++) {
			res[i] = list.get(i);
		}
		Arrays.sort(res);
		return res;
	}

	private TrackGaps() {
	}
}
