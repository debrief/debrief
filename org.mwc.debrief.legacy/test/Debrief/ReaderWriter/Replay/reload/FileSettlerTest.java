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
package Debrief.ReaderWriter.Replay.reload;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** when a watched file is reloaded (#1793) */
public class FileSettlerTest {

	@Test
	public void testReloadsOnceTheFileSettles() {
		final FileSettler settler = new FileSettler(2000);
		assertFalse(settler.check(0, true, 100, 1), "as loaded");
		assertFalse(settler.check(500, true, 100, 1), "unchanged");
		assertFalse(settler.check(1000, true, 150, 2), "changed");
		assertFalse(settler.check(2500, true, 150, 2), "not settled yet");
		assertTrue(settler.check(3000, true, 150, 2), "unchanged for 2 seconds");
		assertFalse(settler.check(3500, true, 150, 2), "only once");
		assertFalse(settler.check(9000, true, 150, 2));
	}

	@Test
	public void testAHundredWritesGiveOneReload() {
		final FileSettler settler = new FileSettler(2000);
		settler.check(0, true, 0, 0);
		int reloads = 0;
		long now = 0;
		for (int i = 1; i <= 100; i++) {
			now += 100;
			if (settler.check(now, true, i * 10, now)) {
				reloads++;
			}
		}
		for (int i = 0; i < 50; i++) {
			now += 500;
			if (settler.check(now, true, 1000, now - 500 * i - 500)) {
				reloads++;
			}
		}
		assertEquals(1, reloads);
	}

	@Test
	public void testDeletedAndWrittenAgain() {
		final FileSettler settler = new FileSettler(2000);
		settler.check(0, true, 100, 1);
		assertFalse(settler.check(500, false, 0, 0), "gone");
		assertFalse(settler.check(1000, false, 0, 0));
		assertFalse(settler.check(1500, true, 120, 5), "back");
		assertTrue(settler.check(3500, true, 120, 5));
	}

	@Test
	public void testWrittenBackAsItWasIsNoChange() {
		final FileSettler settler = new FileSettler(2000);
		settler.check(0, true, 100, 1);
		assertFalse(settler.check(500, false, 0, 0));
		assertFalse(settler.check(1000, true, 100, 1));
		assertFalse(settler.check(5000, true, 100, 1));
	}
}
