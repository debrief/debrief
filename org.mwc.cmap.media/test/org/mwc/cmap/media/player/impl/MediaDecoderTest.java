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
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mwc.cmap.media.player.impl.MediaDecoder.AudioChunk;
import org.mwc.cmap.media.player.impl.MediaDecoder.VideoFrame;

/**
 * Decodes the sample media that ships with Debrief, through FFmpeg (#5366).
 */
public class MediaDecoderTest {

	static final String SAMPLES = "../org.mwc.cmap.combined.feature/root_installs/sample_data/other_formats/";

	/** the AVI of the tutorial: 1 frame a second, starting 4 seconds in */
	static final String VIDEO = SAMPLES + "19951212_103415.avi";
	static final String VIDEO_1SEC = SAMPLES + "19951212_102956_1sec.avi";
	static final String AUDIO = SAMPLES + "AirborneSound.mp3";

	private static void assertNotBlank(final VideoFrame frame) {
		final byte[] bgr = frame.getBgr();
		final byte first = bgr[0];
		for (final byte b : bgr) {
			if (b != first) {
				return;
			}
		}
		throw new AssertionError("frame at " + frame.getPosition() + " is one flat colour");
	}

	@Test
	public void testAudioOnly() throws IOException {
		try (MediaDecoder decoder = MediaDecoder.open(AUDIO)) {
			assertFalse(decoder.hasVideo());
			assertTrue(decoder.hasAudio());
			assertEquals(185_991, decoder.getDuration(), 50);
			assertEquals(11_025, decoder.getSampleRate());
			assertEquals(1, decoder.getAudioChannels());
			assertEquals(0, decoder.getWidth());

			final Object first = decoder.next();
			final AudioChunk chunk = assertInstanceOf(AudioChunk.class, first);
			assertEquals(0, chunk.getPosition());
			// mono, 16 bits a sample
			assertTrue(chunk.getPcm().length > 0);
			assertEquals(0, chunk.getPcm().length % 2);

			// seeking in sound returns no picture, and sound carries on from there
			assertNull(decoder.seek(93_000));
			final AudioChunk after = assertInstanceOf(AudioChunk.class, decoder.next());
			assertEquals(93_000, after.getPosition(), 100);
		}
	}

	@Test
	public void testMissingFile() {
		assertThrows(IOException.class, () -> MediaDecoder.open(SAMPLES + "no_such_file.avi"));
		assertThrows(IOException.class, () -> MediaDecoder.open(null));
	}

	@Test
	public void testNotMedia(@TempDir final File folder) throws IOException {
		final File junk = new File(folder, "junk.avi");
		Files.writeString(junk.toPath(), "this is not a video");
		assertThrows(IOException.class, () -> MediaDecoder.open(junk.getAbsolutePath()));
	}

	@Test
	public void testPlaysToTheEnd() throws IOException {
		try (MediaDecoder decoder = MediaDecoder.open(VIDEO_1SEC)) {
			// near the end, then read on
			decoder.seek(decoder.getDuration() - 5_000);
			int frames = 0;
			Object next;
			while ((next = decoder.next()) != null) {
				assertInstanceOf(VideoFrame.class, next);
				frames++;
			}
			assertTrue(frames > 0 && frames <= 6, "frames after seek: " + frames);
		}
	}

	@Test
	public void testSecondVideo() throws IOException {
		try (MediaDecoder decoder = MediaDecoder.open(VIDEO_1SEC)) {
			assertTrue(decoder.hasVideo());
			assertEquals(650, decoder.getWidth());
			assertEquals(400, decoder.getHeight());
			final VideoFrame first = assertInstanceOf(VideoFrame.class, decoder.next());
			assertEquals(0, first.getPosition());
			final VideoFrame second = assertInstanceOf(VideoFrame.class, decoder.next());
			assertEquals(1_000, second.getPosition());
		}
	}

	@Test
	public void testVideo() throws IOException {
		try (MediaDecoder decoder = MediaDecoder.open(VIDEO)) {
			assertTrue(decoder.hasVideo());
			assertFalse(decoder.hasAudio());
			assertEquals(3_601_000, decoder.getDuration());
			assertEquals(1000, decoder.getWidth());
			assertEquals(600, decoder.getHeight());
			assertEquals(1.0, decoder.getFrameRate(), 0.001);

			// the first frame is 4 seconds in
			final VideoFrame first = assertInstanceOf(VideoFrame.class, decoder.next());
			assertEquals(4_000, first.getPosition());
			assertEquals(1000, first.getWidth());
			assertEquals(600, first.getHeight());
			assertEquals(1000 * 600 * 3, first.getBgr().length);
			assertNotBlank(first);

			final VideoFrame next = assertInstanceOf(VideoFrame.class, decoder.next());
			assertEquals(5_000, next.getPosition());
		}
	}

	@Test
	public void testVideoSeek() throws IOException {
		try (MediaDecoder decoder = MediaDecoder.open(VIDEO)) {
			// forwards, between frames: the frame showing then (within a frame)
			VideoFrame frame = decoder.seek(1_800_500);
			assertNotNull(frame);
			assertEquals(1_800_000, frame.getPosition(), 1_000);
			assertNotBlank(frame);

			// and reading on gives the following frame
			final VideoFrame next = assertInstanceOf(VideoFrame.class, decoder.next());
			assertEquals(frame.getPosition() + 1_000, next.getPosition());

			// backwards
			frame = decoder.seek(600_000);
			assertEquals(600_000, frame.getPosition(), 1_000);

			// to the start: the first frame
			frame = decoder.seek(0);
			assertEquals(4_000, frame.getPosition());

			// past the end is clamped to the end
			frame = decoder.seek(10_000_000);
			assertTrue(frame == null || frame.getPosition() >= 3_590_000);
		}
	}
}
