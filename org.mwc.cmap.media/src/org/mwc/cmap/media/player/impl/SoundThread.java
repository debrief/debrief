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

import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.TimeUnit;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.DataLine;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.SourceDataLine;

/**
 * Plays decoded sound through <code>javax.sound</code>. The playing thread
 * queues chunks, this thread writes them to the sound line.
 */
public class SoundThread extends Thread {

	/** about a second of sound for typical chunk sizes */
	private static final int QUEUE_SIZE = 48;

	/**
	 * open a sound line for this format
	 *
	 * @return the thread (not started), or null if the computer can't play this
	 *         sound (no sound device, or a channel layout Java can't play)
	 */
	public static SoundThread create(final int sampleRate, final int channels) {
		try {
			final AudioFormat format = new AudioFormat(sampleRate, 16, channels, true, false);
			final DataLine.Info info = new DataLine.Info(SourceDataLine.class, format);
			final SourceDataLine line = (SourceDataLine) AudioSystem.getLine(info);
			line.open(format);
			line.start();
			return new SoundThread(line);
		} catch (final LineUnavailableException | IllegalArgumentException | SecurityException e) {
			return null;
		}
	}

	private final SourceDataLine soundLine;
	private final BlockingQueue<byte[]> buffers = new ArrayBlockingQueue<>(QUEUE_SIZE);

	private volatile boolean finished;

	private SoundThread(final SourceDataLine line) {
		super("Media player sound");
		this.soundLine = line;
		setDaemon(true);
	}

	/** stop playing and release the sound line */
	public void finish() {
		finished = true;
		buffers.clear();
		interrupt();
		if (!isAlive()) {
			soundLine.close();
		}
	}

	/**
	 * queue some sound. Waits if a lot of sound is already queued.
	 *
	 * @param pcm signed 16-bit little-endian samples
	 * @throws InterruptedException if the playing thread is interrupted
	 */
	public void play(final byte[] pcm) throws InterruptedException {
		if (pcm.length == 0) {
			return;
		}
		boolean queued = false;
		while (!finished && !queued) {
			// if the line is busy, wait for room
			queued = buffers.offer(pcm, 200, TimeUnit.MILLISECONDS);
		}
	}

	/** drop the queued sound, for a pause or a seek */
	public void reset() {
		buffers.clear();
		soundLine.flush();
	}

	@Override
	public void run() {
		try {
			while (!finished) {
				final byte[] buffer = buffers.poll(200, TimeUnit.MILLISECONDS);
				if (buffer != null && !finished) {
					soundLine.write(buffer, 0, buffer.length);
				}
			}
		} catch (final InterruptedException e) {
			// finished
		} finally {
			soundLine.flush();
			soundLine.close();
		}
	}
}
