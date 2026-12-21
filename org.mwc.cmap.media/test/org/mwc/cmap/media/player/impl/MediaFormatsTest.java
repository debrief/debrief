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

import java.io.IOException;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mwc.cmap.media.player.impl.MediaDecoder.AudioChunk;
import org.mwc.cmap.media.player.impl.MediaDecoder.VideoFrame;

/**
 * Formats the old Xuggler player couldn't play (#2947, #3401) and the uneven
 * audio rate it showed (#3400), decoded through the FFmpeg player (#5366).
 *
 * The clips in test_data/formats were made with the ffmpeg command line: 3
 * seconds of the FFmpeg test pattern at 160x96, 5 frames a second, and/or a
 * 440 Hz tone sampled at 8 kHz. This proves decoding and timing, not what the
 * Media Player view shows on screen.
 */
public class MediaFormatsTest {

	private static final String FORMATS = "test_data/formats/";

	/** samples in an audio chunk: 16 bits each, interleaved channels */
	private static long samplesIn(final AudioChunk chunk, final int channels) {
		return chunk.getPcm().length / (2L * channels);
	}

	/**
	 * read every chunk, checking that each one starts where the sound before it
	 * ended, so playback paced by these positions runs at an even rate
	 *
	 * @return the length of the sound, in milliseconds
	 */
	private static long assertEvenAudio(final MediaDecoder decoder, final long toleranceMillis) throws IOException {
		final int rate = decoder.getSampleRate();
		final int channels = decoder.getAudioChannels();
		long samples = 0;
		long first = -1;
		long last = -1;
		int chunks = 0;
		Object next;
		while ((next = decoder.next()) != null) {
			if (!(next instanceof AudioChunk)) {
				continue;
			}
			final AudioChunk chunk = (AudioChunk) next;
			if (first < 0) {
				first = chunk.getPosition();
			}
			final long expected = first + samples * 1000 / rate;
			assertEquals(expected, chunk.getPosition(), toleranceMillis, "chunk " + chunks);
			assertTrue(chunk.getPosition() >= last, "chunk " + chunks + " went backwards");
			last = chunk.getPosition();
			samples += samplesIn(chunk, channels);
			chunks++;
		}
		assertTrue(chunks > 1, "too few audio chunks: " + chunks);
		return samples * 1000 / rate;
	}

	private static void assertNotBlank(final VideoFrame frame) {
		final byte[] bgr = frame.getBgr();
		for (final byte b : bgr) {
			if (b != bgr[0]) {
				return;
			}
		}
		throw new AssertionError("frame at " + frame.getPosition() + " is one flat colour");
	}

	/** #3401 (WAV) and the WMA the old player could play */
	@ParameterizedTest
	@ValueSource(strings = { "tone.wav", "tone.wma" })
	public void testAudioFormats(final String file) throws IOException {
		try (MediaDecoder decoder = MediaDecoder.open(FORMATS + file)) {
			assertFalse(decoder.hasVideo(), file);
			assertTrue(decoder.hasAudio(), file);
			assertEquals(8_000, decoder.getSampleRate(), file);
			assertEquals(1, decoder.getAudioChannels(), file);
			assertEquals(3_000, decoder.getDuration(), 150, file);
			assertEquals(3_000, assertEvenAudio(decoder, 30), 150, file);
		}
	}

	/** #3400: the tutorial's MP3 plays at an even rate, all the way through */
	@Test
	public void testMp3EvenRate() throws IOException {
		try (MediaDecoder decoder = MediaDecoder.open(MediaDecoderTest.AUDIO)) {
			final long duration = decoder.getDuration();
			final long played = assertEvenAudio(decoder, 60);
			assertEquals(duration, played, 500);
		}
	}

	/** #2947: MP4, MOV and WMV as well as AVI */
	@ParameterizedTest
	@ValueSource(strings = { "clip.mp4", "clip.mov", "clip.wmv" })
	public void testVideoFormats(final String file) throws IOException {
		try (MediaDecoder decoder = MediaDecoder.open(FORMATS + file)) {
			assertTrue(decoder.hasVideo(), file);
			assertEquals(160, decoder.getWidth(), file);
			assertEquals(96, decoder.getHeight(), file);
			assertEquals(5.0, decoder.getFrameRate(), 0.01, file);
			assertEquals(3_000, decoder.getDuration(), 200, file);

			// pictures in step, 200 ms apart
			VideoFrame previous = null;
			int frames = 0;
			Object next;
			while ((next = decoder.next()) != null) {
				if (!(next instanceof VideoFrame)) {
					continue;
				}
				final VideoFrame frame = (VideoFrame) next;
				assertEquals(160 * 96 * 3, frame.getBgr().length, file);
				assertNotBlank(frame);
				if (previous != null) {
					assertEquals(200, frame.getPosition() - previous.getPosition(), 1, file + " frame " + frames);
				}
				previous = frame;
				frames++;
			}
			assertEquals(15, frames, file);

			// and seeking lands on the picture showing then
			final VideoFrame mid = decoder.seek(1_500);
			assertNotNull(mid, file);
			assertEquals(1_400, mid.getPosition(), 200, file);
		}
	}

	/** the MP4 and WMV clips carry sound too */
	@ParameterizedTest
	@ValueSource(strings = { "clip.mp4", "clip.wmv" })
	public void testVideoWithSound(final String file) throws IOException {
		try (MediaDecoder decoder = MediaDecoder.open(FORMATS + file)) {
			assertTrue(decoder.hasAudio(), file);
			assertEquals(8_000, decoder.getSampleRate(), file);
			boolean sound = false;
			Object next;
			while (!sound && (next = decoder.next()) != null) {
				sound = next instanceof AudioChunk;
			}
			assertTrue(sound, file + " gave no sound");
		}
	}
}
