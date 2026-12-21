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

import java.io.File;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ShortBuffer;

import org.bytedeco.ffmpeg.global.avutil;
import org.bytedeco.javacv.FFmpegFrameGrabber;
import org.bytedeco.javacv.Frame;

/**
 * Reads a media file with FFmpeg (through JavaCV's {@link FFmpegFrameGrabber})
 * and hands out decoded pictures and sound.
 *
 * <p>
 * It has no SWT or AWT dependencies, so it can be tested headless. Pictures
 * come as packed BGR bytes, sound as signed 16-bit little-endian PCM, both
 * copied out of FFmpeg's buffers so they stay valid after the next read.
 * Positions are milliseconds from the start of the media.
 * </p>
 *
 * <p>
 * Not thread-safe: one thread at a time.
 * </p>
 */
public class MediaDecoder implements AutoCloseable {

	/** a chunk of decoded sound */
	public static final class AudioChunk {
		private final long position;
		private final byte[] pcm;

		AudioChunk(final long position, final byte[] pcm) {
			this.position = position;
			this.pcm = pcm;
		}

		/** signed 16-bit little-endian samples, channels interleaved */
		public byte[] getPcm() {
			return pcm;
		}

		public long getPosition() {
			return position;
		}
	}

	/** one decoded picture */
	public static final class VideoFrame {
		private final long position;
		private final int width;
		private final int height;
		private final byte[] bgr;

		public VideoFrame(final long position, final int width, final int height, final byte[] bgr) {
			this.position = position;
			this.width = width;
			this.height = height;
			this.bgr = bgr;
		}

		/** pixels, top row first, 3 bytes (blue, green, red) each, no row padding */
		public byte[] getBgr() {
			return bgr;
		}

		public int getHeight() {
			return height;
		}

		public long getPosition() {
			return position;
		}

		public int getWidth() {
			return width;
		}
	}

	private static volatile boolean logConfigured;

	private static void configureLogging() {
		if (!logConfigured) {
			// FFmpeg is chatty on stderr: only report errors
			avutil.av_log_set_level(avutil.AV_LOG_ERROR);
			logConfigured = true;
		}
	}

	/**
	 * open a media file
	 *
	 * @param fileName the file
	 * @return the decoder, positioned at the start
	 * @throws IOException if the file is missing or FFmpeg can't read it, or it
	 *                     has neither pictures nor sound
	 */
	public static MediaDecoder open(final String fileName) throws IOException {
		if (fileName == null || !new File(fileName).isFile()) {
			throw new IOException("File not found: " + fileName);
		}
		final FFmpegFrameGrabber grabber;
		try {
			configureLogging();
			grabber = new FFmpegFrameGrabber(fileName);
		} catch (final LinkageError e) {
			// the FFmpeg natives for this platform are missing or won't load
			throw new IOException("Can't load FFmpeg: " + e, e);
		}
		grabber.setPixelFormat(avutil.AV_PIX_FMT_BGR24);
		grabber.setSampleFormat(avutil.AV_SAMPLE_FMT_S16);
		try {
			grabber.start();
		} catch (final Exception | LinkageError e) {
			closeQuietly(grabber);
			throw new IOException("Can't open " + fileName + ": " + e.getMessage(), e);
		}
		final boolean video = grabber.hasVideo() && grabber.getImageWidth() > 0 && grabber.getImageHeight() > 0;
		final boolean audio = grabber.hasAudio() && grabber.getSampleRate() > 0 && grabber.getAudioChannels() > 0;
		if (!video && !audio) {
			closeQuietly(grabber);
			throw new IOException("No pictures or sound in " + fileName);
		}
		return new MediaDecoder(grabber, video, audio);
	}

	private static void closeQuietly(final FFmpegFrameGrabber grabber) {
		try {
			grabber.close();
		} catch (final Exception e) {
			// ignore, we're giving up on it anyway
		}
	}

	private final FFmpegFrameGrabber grabber;
	private final boolean video;
	private final boolean audio;

	/** FFmpeg's container start time: frame timestamps include it */
	private final long startMicros;

	/**
	 * where the sound read so far ends, in milliseconds, or -1 after opening or
	 * seeking. Some decoders give the last chunk of a file no timestamp, which
	 * reads as 0 (seen with WMA): such a chunk carries on from here instead, so
	 * the player's clock doesn't jump back to the start (#3400).
	 */
	private long audioEnd = -1;

	private MediaDecoder(final FFmpegFrameGrabber grabber, final boolean video, final boolean audio) {
		this.grabber = grabber;
		this.video = video;
		this.audio = audio;
		final long start = grabber.getFormatContext().start_time();
		this.startMicros = start == avutil.AV_NOPTS_VALUE || start < 0 ? 0 : start;
	}

	@Override
	public void close() {
		closeQuietly(grabber);
	}

	private AudioChunk copyAudio(final Frame frame) {
		if (frame.samples == null || frame.samples.length == 0 || !(frame.samples[0] instanceof ShortBuffer)) {
			return null;
		}
		final ShortBuffer src = ((ShortBuffer) frame.samples[0]).duplicate();
		src.rewind();
		final int count = src.remaining();
		final byte[] pcm = new byte[count * 2];
		for (int i = 0; i < count; i++) {
			final short s = src.get();
			pcm[2 * i] = (byte) s;
			pcm[2 * i + 1] = (byte) (s >> 8);
		}
		long position = toPosition(frame.timestamp);
		if (audioEnd >= 0 && position < audioEnd - 1) {
			position = audioEnd;
		}
		final int channels = Math.max(1, grabber.getAudioChannels());
		final int rate = grabber.getSampleRate();
		audioEnd = rate > 0 ? position + count * 1000L / channels / rate : position;
		return new AudioChunk(position, pcm);
	}

	private VideoFrame copyVideo(final Frame frame) {
		if (frame.image == null || frame.image.length == 0 || !(frame.image[0] instanceof ByteBuffer)) {
			return null;
		}
		final int width = frame.imageWidth;
		final int height = frame.imageHeight;
		final int rowBytes = width * 3;
		final ByteBuffer src = ((ByteBuffer) frame.image[0]).duplicate();
		final byte[] bgr = new byte[rowBytes * height];
		for (int y = 0; y < height; y++) {
			src.position(y * frame.imageStride);
			src.get(bgr, y * rowBytes, rowBytes);
		}
		return new VideoFrame(toPosition(frame.timestamp), width, height, bgr);
	}

	/** audio channels, or 0 if there is no sound */
	public int getAudioChannels() {
		return audio ? grabber.getAudioChannels() : 0;
	}

	/** length of the media, in milliseconds */
	public long getDuration() {
		return Math.max(0, grabber.getLengthInTime() / 1000);
	}

	/** frames per second of the video, or 0 */
	public double getFrameRate() {
		return video ? grabber.getFrameRate() : 0;
	}

	/** picture height in pixels, or 0 */
	public int getHeight() {
		return video ? grabber.getImageHeight() : 0;
	}

	/** audio sample rate, or 0 if there is no sound */
	public int getSampleRate() {
		return audio ? grabber.getSampleRate() : 0;
	}

	/** picture width in pixels, or 0 */
	public int getWidth() {
		return video ? grabber.getImageWidth() : 0;
	}

	public boolean hasAudio() {
		return audio;
	}

	public boolean hasVideo() {
		return video;
	}

	/**
	 * read on through the file
	 *
	 * @return the next {@link VideoFrame} or {@link AudioChunk}, or null at the
	 *         end of the file
	 * @throws IOException if FFmpeg fails
	 */
	public Object next() throws IOException {
		Frame frame = grab();
		while (frame != null) {
			final Object res = copy(frame);
			if (res != null) {
				return res;
			}
			frame = grab();
		}
		return null;
	}

	/** copy a frame's picture or sound, or null if it has neither */
	private Object copy(final Frame frame) {
		if (video && frame.image != null) {
			return copyVideo(frame);
		}
		if (audio && frame.samples != null) {
			return copyAudio(frame);
		}
		return null;
	}

	private Frame grab() throws IOException {
		try {
			return grabber.grabFrame(audio, video, true, false, false);
		} catch (final Exception e) {
			throw new IOException(e.getMessage(), e);
		}
	}

	/**
	 * move to a new position. For a file with pictures it returns the picture
	 * showing at that time. Sound read after this starts at the new position.
	 *
	 * @param millis position from the start, in milliseconds
	 * @return the picture showing at that position, or null for sound-only media
	 *         (or if FFmpeg found none)
	 * @throws IOException if FFmpeg fails
	 */
	public VideoFrame seek(final long millis) throws IOException {
		audioEnd = -1;
		final long target = Math.max(0, Math.min(millis, getDuration())) * 1000;
		try {
			if (video) {
				grabber.setVideoTimestamp(target);
				final Frame frame = grabber.grabImage();
				return frame == null ? null : copyVideo(frame);
			}
			grabber.setAudioTimestamp(target);
			return null;
		} catch (final Exception e) {
			throw new IOException(e.getMessage(), e);
		}
	}

	private long toPosition(final long timestampMicros) {
		return Math.max(0, (timestampMicros - startMicros) / 1000);
	}
}
