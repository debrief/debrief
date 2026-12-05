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

package org.mwc.cmap.media.player.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.mwc.cmap.media.player.impl.MediaDecoder.VideoFrame;

/**
 * Plays, pauses, seeks and reaches the end of the sample video, without a UI
 * (#5366).
 */
public class PlayingThreadTest {

	/** what the thread told the UI */
	private static class Recorder implements ThreadUINotifier {
		final List<long[]> updates = new ArrayList<>();
		int pauses;
		int stops;

		@Override
		public synchronized void applyPause() {
			pauses++;
			notifyAll();
		}

		@Override
		public synchronized void applyStop() {
			stops++;
			notifyAll();
		}

		synchronized long[] last() {
			return updates.isEmpty() ? null : updates.get(updates.size() - 1);
		}

		synchronized int size() {
			return updates.size();
		}

		@Override
		public synchronized void updateFrame(final VideoFrame frame, final long position, final long seek) {
			updates.add(new long[] { position, seek, frame == null ? 0 : 1 });
			notifyAll();
		}

		synchronized void waitFor(final int count, final long timeout) throws InterruptedException {
			final long end = System.currentTimeMillis() + timeout;
			while (updates.size() < count && System.currentTimeMillis() < end) {
				wait(Math.max(1, end - System.currentTimeMillis()));
			}
		}

		synchronized void waitForPause(final long timeout) throws InterruptedException {
			final long end = System.currentTimeMillis() + timeout;
			while (pauses == 0 && System.currentTimeMillis() < end) {
				wait(Math.max(1, end - System.currentTimeMillis()));
			}
		}
	}

	@Test
	public void testCantOpen() {
		final PlayingThread thread = new PlayingThread(MediaDecoderTest.SAMPLES + "missing.avi", new Recorder());
		assertFalse(thread.startVideoThread());
		thread.stopPlaying();
	}

	@Test
	public void testEndRewindsAndPauses() throws InterruptedException {
		final Recorder recorder = new Recorder();
		final PlayingThread thread = new PlayingThread(MediaDecoderTest.VIDEO_1SEC, recorder);
		assertTrue(thread.startVideoThread());
		try {
			final long nearEnd = thread.getDuration() - 1_500;
			thread.seek(nearEnd);
			recorder.waitFor(1, 5_000);
			thread.resumePlaying();
			recorder.waitForPause(10_000);
			assertEquals(1, recorder.pauses);
			assertTrue(thread.isPaused());
			// then it shows the first frame again
			final long end = System.currentTimeMillis() + 5_000;
			while (recorder.last()[1] != 0 && System.currentTimeMillis() < end) {
				Thread.sleep(20);
			}
			assertEquals(0, recorder.last()[0]);
			assertEquals(0, recorder.last()[1]);
			assertEquals(0, recorder.stops);
		} finally {
			thread.stopPlaying();
		}
	}

	@Test
	public void testSeekPlayPause() throws InterruptedException {
		final Recorder recorder = new Recorder();
		final PlayingThread thread = new PlayingThread(MediaDecoderTest.VIDEO_1SEC, recorder);
		assertTrue(thread.startVideoThread());
		try {
			assertTrue(thread.hasVideo());
			assertTrue(thread.isPaused());

			// a seek while paused shows that frame, and reports the seek
			thread.seek(10_000);
			recorder.waitFor(1, 5_000);
			final long[] seek = recorder.last();
			assertNotNull(seek);
			assertEquals(10_000, seek[0]);
			assertEquals(10_000, seek[1]);
			assertEquals(1, seek[2]);
			assertEquals(10_000, thread.getCurrentPosition());

			// play, at 1 frame a second
			final long start = System.currentTimeMillis();
			thread.resumePlaying();
			recorder.waitFor(4, 10_000);
			final long elapsed = System.currentTimeMillis() - start;
			assertTrue(recorder.size() >= 4);
			assertEquals(13_000, recorder.updates.get(3)[0]);
			assertEquals(-1, recorder.updates.get(3)[1]);
			// paced to the clock: frames 11, 12 and 13 take about 2 seconds
			assertTrue(elapsed >= 1_800, "played too fast: " + elapsed + " ms");

			// pause: no more frames
			thread.pause();
			Thread.sleep(200);
			final int count = recorder.size();
			Thread.sleep(1_500);
			assertEquals(count, recorder.size());
			assertTrue(thread.isPaused());
		} finally {
			thread.stopPlaying();
		}
		assertFalse(thread.isAlive());
	}

	@Test
	public void testSoundOnly() throws InterruptedException {
		final Recorder recorder = new Recorder();
		final PlayingThread thread = new PlayingThread(MediaDecoderTest.AUDIO, recorder);
		assertTrue(thread.startVideoThread());
		try {
			assertFalse(thread.hasVideo());
			assertTrue(thread.hasAudio());
			thread.seek(60_000);
			recorder.waitFor(1, 5_000);
			assertEquals(60_000, recorder.last()[0]);
			assertEquals(0, recorder.last()[2]);
			thread.resumePlaying();
			Thread.sleep(1_000);
			thread.pause();
			final long position = recorder.last()[0];
			// about a second on, sound or no sound device
			assertTrue(position > 60_400 && position < 61_600, "position " + position);
		} finally {
			thread.stopPlaying();
		}
	}
}
