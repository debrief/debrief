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

package MWC.Utilities.ReaderWriter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.io.IOException;
import java.io.StringReader;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

public class ReaderMonitorTest {
	private String _buildMode;

	@BeforeEach
	public void storeBuildMode() {
		_buildMode = System.getProperty("buildMode");
	}

	@AfterEach
	public void restoreBuildMode() {
		if (_buildMode == null) {
			System.clearProperty("buildMode");
		} else {
			System.setProperty("buildMode", _buildMode);
		}
	}

	@Test
	public void testNoSwingProgressInTestRun() throws IOException {
		System.setProperty("buildMode", "true");
		assertNull(ReaderMonitor.defaultProvider(), "no Swing progress bar in a test run");

		// and the file still reads without one
		try (ReaderMonitor reader = new ReaderMonitor(new StringReader("one\ntwo"), 2, "some.rep")) {
			assertEquals("one", reader.readLine());
			assertEquals("two", reader.readLine());
			assertNull(reader.readLine());
		}
	}

	@Test
	public void testSwingProgressForUsers() {
		System.clearProperty("buildMode");
		assertNotNull(ReaderMonitor.defaultProvider(), "users still get a progress bar");
	}
}
