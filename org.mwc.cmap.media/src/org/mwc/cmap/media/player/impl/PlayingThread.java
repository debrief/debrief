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

import java.io.IOException;
import java.util.concurrent.atomic.AtomicLong;

import org.mwc.cmap.media.player.impl.MediaDecoder.AudioChunk;
import org.mwc.cmap.media.player.impl.MediaDecoder.VideoFrame;

/**
 * Decodes a media file and paces its pictures and sound to the wall clock.
 *
 * <p>
 * The thread starts paused. {@link #resumePlaying()}, {@link #pause()},
 * {@link #seek(long)} and {@link #stopPlaying()} may be called from any
 * thread. Each new picture or position goes to the {@link ThreadUINotifier}.
 * At the end of the media it rewinds to the start and pauses.
 * </p>
 */
public class PlayingThread extends Thread {

	/** keeps pictures in step with the wall clock */
	private static final class PlayerClock {
		private long firstPosition = -1;
		private long systemStart;

		/** how long to wait before showing this position, in ms */
		long delayFor(final long position, final boolean hasVideo) {
			final long now = System.currentTimeMillis();
			if (firstPosition < 0) {
				firstPosition = position;
				systemStart = now;
				return 0;
			}
			// give ourselves 50 ms of tolerance for pictures
			final long tolerance = hasVideo ? 50 : 0;
			return (position - firstPosition) - (now - systemStart + tolerance);
		}

		void reset() {
			firstPosition = -1;
		}
	}

	private static final long NO_SEEK = -1;

	private final String fileName;
	private final ThreadUINotifier notifier;
	private final Object lock = new Object();
	private final AtomicLong seekMillis = new AtomicLong(NO_SEEK);
	private final PlayerClock clock = new PlayerClock();

	private volatile boolean stop = false;
	private volatile boolean pause = true;
	private volatile long currentPosition;

	private MediaDecoder decoder;
	private SoundThread soundThread;

	/** a picture that was due when the user paused: shown first on resume */
	private VideoFrame heldFrame;

	public PlayingThread(final String fileName, final ThreadUINotifier notifier) {
		super("Media player: " + fileName);
		this.notifier = notifier;
		this.fileName = fileName;
		setDaemon(true);
	}

	private void closeResources() {
		if (soundThread != null) {
			soundThread.finish();
		}
		if (decoder != null) {
			decoder.close();
		}
	}

	public long getCurrentPosition() {
		return currentPosition;
	}

	public long getDuration() {
		return decoder == null ? 0 : decoder.getDuration();
	}

	public String getFileName() {
		return fileName;
	}

	public boolean hasAudio() {
		return decoder != null && decoder.hasAudio();
	}

	public boolean hasVideo() {
		return decoder != null && decoder.hasVideo();
	}

	private boolean interruptedByUser() {
		return stop || pause || seekMillis.get() != NO_SEEK;
	}

	public boolean isPaused() {
		return pause;
	}

	private void notifyStateChange() {
		synchronized (lock) {
			lock.notifyAll();
		}
	}

	public void pause() {
		pause = true;
		notifyStateChange();
	}

	public void resumePlaying() {
		pause = false;
		notifyStateChange();
	}

	@Override
	public void run() {
		try {
			runInternal();
		} catch (final IOException | RuntimeException ex) {
			ex.printStackTrace();
			notifier.applyStop();
		} catch (final InterruptedException ex) {
			// stopping
		} finally {
			closeResources();
		}
	}

	private void doSeek(final long seek) throws IOException {
		heldFrame = null;
		resetSound();
		final VideoFrame frame = decoder.seek(seek);
		currentPosition = frame != null ? frame.getPosition() : seek;
		notifier.updateFrame(frame, currentPosition, seek);
		// only clear it if nobody asked for another seek meanwhile
		seekMillis.compareAndSet(seek, NO_SEEK);
		clock.reset();
	}

	private void playNext() throws IOException, InterruptedException {
		if (heldFrame != null) {
			final VideoFrame frame = heldFrame;
			heldFrame = null;
			showFrame(frame);
			return;
		}
		final Object next = decoder.next();
		if (next == null) {
			// end of the media: rewind and pause, as the old player did
			pause = true;
			seekMillis.set(0);
			notifier.applyPause();
		} else if (next instanceof VideoFrame) {
			showFrame((VideoFrame) next);
		} else {
			playSound((AudioChunk) next);
		}
	}

	private void playSound(final AudioChunk chunk) throws InterruptedException {
		if (soundThread != null) {
			soundThread.play(chunk.getPcm());
		}
		// with no pictures, the sound sets the pace
		if (!decoder.hasVideo() && waitUntilDue(chunk.getPosition(), false)) {
			currentPosition = chunk.getPosition();
			notifier.updateFrame(null, currentPosition, NO_SEEK);
		}
	}

	private void resetSound() {
		if (soundThread != null) {
			soundThread.reset();
		}
	}

	private void runInternal() throws IOException, InterruptedException {
		while (!stop) {
			final long seek = seekMillis.get();
			if (seek != NO_SEEK) {
				doSeek(seek);
			} else if (pause) {
				waitWhilePaused();
			} else {
				playNext();
			}
		}
	}

	private void waitWhilePaused() throws InterruptedException {
		resetSound();
		synchronized (lock) {
			while (pause && !stop && seekMillis.get() == NO_SEEK) {
				lock.wait();
			}
		}
		clock.reset();
	}

	/**
	 * move to a new position, in milliseconds from the start. Works while paused
	 * too: the picture at that position is shown.
	 */
	public void seek(final long milli) {
		seekMillis.set(Math.max(0, milli));
		notifyStateChange();
	}

	private void showFrame(final VideoFrame frame) throws InterruptedException {
		if (waitUntilDue(frame.getPosition(), true)) {
			currentPosition = frame.getPosition();
			notifier.updateFrame(frame, currentPosition, NO_SEEK);
		} else if (pause && seekMillis.get() == NO_SEEK) {
			// paused while waiting: show it when play resumes
			heldFrame = frame;
		}
	}

	/**
	 * open the file and start the (paused) thread
	 *
	 * @return false if the file can't be played
	 */
	public synchronized boolean startVideoThread() {
		try {
			decoder = MediaDecoder.open(fileName);
		} catch (final IOException e) {
			System.err.println("Media player: " + e.getMessage());
			if (e.getCause() != null) {
				e.getCause().printStackTrace();
			}
			return false;
		}
		if (decoder.hasAudio()) {
			soundThread = SoundThread.create(decoder.getSampleRate(), decoder.getAudioChannels());
			if (soundThread != null) {
				soundThread.start();
			}
		}
		start();
		return true;
	}

	/** stop and release the file. Waits for the thread to finish. */
	public void stopPlaying() {
		stop = true;
		notifyStateChange();
		if (!isAlive()) {
			closeResources();
			return;
		}
		if (Thread.currentThread() != this) {
			try {
				this.join(5000);
			} catch (final InterruptedException ex) {
				Thread.currentThread().interrupt();
			}
		}
	}

	/**
	 * wait until this position is due on the wall clock
	 *
	 * @return true if it is due, false if a pause, seek or stop came first
	 */
	private boolean waitUntilDue(final long position, final boolean hasVideo) throws InterruptedException {
		long delay = clock.delayFor(position, hasVideo);
		final long deadline = System.currentTimeMillis() + delay;
		synchronized (lock) {
			while (delay > 0 && !interruptedByUser()) {
				lock.wait(delay);
				delay = deadline - System.currentTimeMillis();
			}
		}
		return !interruptedByUser();
	}
}
