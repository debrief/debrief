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

import java.text.ParseException;
import java.util.StringTokenizer;

import MWC.GenericData.WorldLocation;
import MWC.Utilities.ReaderWriter.XML.MWCXMLReader;

/**
 * Reads a position in the Replay format used by REP annotation lines:
 *
 * <pre>
 * DD MM SS.S H DDD MM SS.S H
 * </pre>
 *
 * The longitude degrees may follow the latitude hemisphere with no space (e.g. {@code N120} or
 * {@code S030}), so a hemisphere token longer than three characters carries both.
 */
final class ReplayLocation {

	/**
	 * Reads the next position from the tokenizer, at zero depth.
	 *
	 * @param st tokenizer positioned at the latitude degrees
	 * @return the position read
	 * @throws ParseException if a number can't be read
	 */
	static WorldLocation read(final StringTokenizer st) throws ParseException {
		final double latDeg = MWCXMLReader.readThisDouble(st.nextToken());
		final double latMin = MWCXMLReader.readThisDouble(st.nextToken());
		final double latSec = MWCXMLReader.readThisDouble(st.nextToken());

		final String vDiff = st.nextToken();
		final char latHem = vDiff.charAt(0);
		final double longDeg;
		if (vDiff.length() > 3) {
			// the hemisphere and longitude degrees are combined
			longDeg = MWCXMLReader.readThisDouble(vDiff.substring(1));
		} else {
			longDeg = MWCXMLReader.readThisDouble(st.nextToken());
		}
		final double longMin = MWCXMLReader.readThisDouble(st.nextToken());
		final double longSec = MWCXMLReader.readThisDouble(st.nextToken());
		final char longHem = st.nextToken().charAt(0);

		return new WorldLocation(latDeg, latMin, latSec, latHem, longDeg, longMin, longSec, longHem, 0);
	}

	private ReplayLocation() {
	}
}
