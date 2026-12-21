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

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import Debrief.Wrappers.ShapeWrapper;
import MWC.GUI.Shapes.LineShape;

public class ImportLineTest {

	private static final double TOL = 1e-9;

	@Test
	public void readsDecimalDegreesAndMinutesAtBothEnds() {
		final ShapeWrapper sw = (ShapeWrapper) new ImportLine()
				.readThisLine(";LINE: @B 20.5 0 0 N 21 10.5 0 W 22 30.5 0 S 021.25 0 0 E test line");
		final LineShape line = (LineShape) sw.getShape();
		assertEquals(20.5, line.getLine_Start().getLat(), TOL);
		assertEquals(-(21 + 10.5 / 60d), line.getLine_Start().getLong(), TOL);
		assertEquals(-(22 + 30.5 / 60d), line.getLineEnd().getLat(), TOL);
		assertEquals(21.25, line.getLineEnd().getLong(), TOL);
		assertEquals("test line", sw.getLabel());
	}
}
