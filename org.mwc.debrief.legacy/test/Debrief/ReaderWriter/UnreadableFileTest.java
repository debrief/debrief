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
package Debrief.ReaderWriter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

public class UnreadableFileTest {

	@Test
	public void testWecdis() {
		for (final String f : new String[] { "/data/trial/OWNSHIP.L24", "c:\\data\\track.l90" }) {
			final String msg = UnreadableFile.messageFor(f);
			assertTrue(msg.contains("binary WECDIS recording"), msg);
			assertTrue(msg.contains(".log"), msg);
		}
		assertTrue(UnreadableFile.messageFor("/data/OWNSHIP.L24").startsWith("OWNSHIP.L24 "), "names the file, not the path");
	}

	@Test
	public void testOthers() {
		assertEquals("Debrief can't load notes.xyz: it has no importer for .xyz files.",
				UnreadableFile.messageFor("/tmp/notes.xyz"));
		assertTrue(UnreadableFile.messageFor("/tmp/README").contains("no file extension"));
		assertTrue(UnreadableFile.messageFor("/tmp/trailing.").contains("no file extension"));
	}

	/** #2863: a REP file Notepad saved as .rep.txt */
	@Test
	public void testHiddenTxtSuffix() {
		final String msg = UnreadableFile.messageFor("C:\\data\\sensor_data.rep.txt");
		assertTrue(msg.startsWith("sensor_data.rep.txt looks like a .rep file"), msg);
		assertTrue(msg.contains("Rename it to sensor_data.rep "), msg);
		assertTrue(UnreadableFile.messageFor("/x/cuts.DSF.TXT").contains("Rename it to cuts.DSF "));
		final String other = UnreadableFile.messageFor("/x/log.txt");
		assertTrue(other.contains("none of its text-file importers"), other);
	}
}
