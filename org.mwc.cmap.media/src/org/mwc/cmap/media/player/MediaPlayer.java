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

package org.mwc.cmap.media.player;

import java.io.File;
import java.util.LinkedHashSet;
import java.util.Set;

import org.eclipse.jface.action.ControlContribution;
import org.eclipse.jface.action.IStatusLineManager;
import org.eclipse.swt.SWT;
import org.eclipse.swt.SWTException;
import org.eclipse.swt.graphics.GC;
import org.eclipse.swt.graphics.Image;
import org.eclipse.swt.graphics.ImageData;
import org.eclipse.swt.graphics.PaletteData;
import org.eclipse.swt.graphics.Point;
import org.eclipse.swt.layout.FillLayout;
import org.eclipse.swt.widgets.Canvas;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Label;
import org.eclipse.ui.IViewPart;
import org.mwc.cmap.media.utility.ImageUtils;
import org.mwc.cmap.media.views.VideoPlayerView;
import org.mwc.cmap.media.player.impl.MediaDecoder.VideoFrame;
import org.mwc.cmap.media.player.impl.PlayingThread;
import org.mwc.cmap.media.player.impl.ThreadUINotifier;

/**
 * Plays a video or sound file in an SWT canvas, using FFmpeg through JavaCV.
 *
 * <p>
 * It replaces the Xuggler player (#5366). The API is the same; the picture is
 * drawn on an SWT {@link Canvas} instead of an AWT canvas inside
 * <code>SWT_AWT</code>.
 * </p>
 */
public class MediaPlayer extends Composite {

	/**
	 * collects frames from the playing thread and shows the latest one on the UI
	 * thread, dropping any the UI thread can't keep up with
	 */
	private class FrameUpdater implements Runnable, ThreadUINotifier {

		private static final int SEEK_EVENTS_PORTION = 100;

		private long[] seekEvents = new long[SEEK_EVENTS_PORTION];
		private boolean done = true;
		private VideoFrame nextFrame;
		private boolean newFrame;
		private long nextPosition;
		private int seekIndex;

		private void addSeekEvent(final long seek) {
			if (seek == -1) {
				return;
			}
			if (seekIndex >= seekEvents.length) {
				final long[] oldEvents = seekEvents;
				seekEvents = new long[oldEvents.length + SEEK_EVENTS_PORTION];
				System.arraycopy(oldEvents, 0, seekEvents, 0, oldEvents.length);
			}
			seekEvents[seekIndex] = seek;
			seekIndex++;
		}

		@Override
		public void applyPause() {
			asyncExec(() -> pause());
		}

		@Override
		public void applyStop() {
			asyncExec(() -> stop());
		}

		private void asyncExec(final Runnable runnable) {
			if (isDisposed()) {
				return;
			}
			getDisplay().asyncExec(() -> {
				if (!isDisposed()) {
					runnable.run();
				}
			});
		}

		@Override
		public void run() {
			final VideoFrame frame;
			final boolean showFrame;
			final long position;
			final long[] seeks;
			synchronized (this) {
				frame = nextFrame;
				showFrame = newFrame;
				position = nextPosition;
				seeks = new long[seekIndex];
				System.arraycopy(seekEvents, 0, seeks, 0, seekIndex);
				nextFrame = null;
				newFrame = false;
				seekIndex = 0;
				if (seekEvents.length > SEEK_EVENTS_PORTION) {
					seekEvents = new long[SEEK_EVENTS_PORTION];
				}
				done = true;
			}
			if (isDisposed()) {
				return;
			}
			if (showFrame) {
				setFrame(frame);
			}
			firePlaying(position);
			for (final long seek : seeks) {
				fireSeek(seek);
			}
		}

		@Override
		public void updateFrame(final VideoFrame frame, final long position, final long seek) {
			final boolean schedule;
			synchronized (this) {
				this.nextPosition = position;
				addSeekEvent(seek);
				if (frame != null) {
					this.nextFrame = frame;
					this.newFrame = true;
				}
				schedule = done;
				done = false;
			}
			if (schedule) {
				asyncExec(this);
			}
		}
	}

	/** SWT reads 24-bit pixels as one big-endian value: blue, green, red */
	private static final PaletteData BGR_PALETTE = new PaletteData(0xFF, 0xFF00, 0xFF0000);

	private final Set<PlayerListener> playerListeners = new LinkedHashSet<>();
	private final Canvas videoCanvas;
	private final FrameUpdater frameUpdater = new FrameUpdater();
	private final IViewPart view;

	private Image currentFrame;
	private boolean stretchMode = true;

	private String fileName;
	private PlayingThread thread;
	private Label label;

	private String message = "";

	private final ControlContribution statusContribution = new ControlContribution(VideoPlayerView.ID) {

		@Override
		protected Control createControl(final Composite parent) {
			label = new Label(parent, SWT.RIGHT | SWT.BORDER);
			label.setText(message);
			return label;
		}

		@Override
		public void dispose() {
			if (label != null && !label.isDisposed()) {
				label.dispose();
			}
			label = null;
			super.dispose();
		}
	};

	public MediaPlayer(final Composite composite, final IViewPart viewPart) {
		super(composite, SWT.NONE);
		this.view = viewPart;
		setLayout(new FillLayout());
		videoCanvas = new Canvas(this, SWT.DOUBLE_BUFFERED);
		videoCanvas.addPaintListener(e -> paintFrame(e.gc));
		videoCanvas.addListener(SWT.MouseMove, e -> showPixel(e.x, e.y));
		videoCanvas.addListener(SWT.MouseExit, e -> clearPixel());
		addDisposeListener(e -> {
			// the view's controls may already be gone (#545): tell nobody
			playerListeners.clear();
			stop();
			if (currentFrame != null) {
				currentFrame.dispose();
				currentFrame = null;
			}
			final IStatusLineManager status = statusLine();
			if (status != null) {
				status.remove(statusContribution);
			}
			statusContribution.dispose();
		});
	}

	public void addPlayerListener(final PlayerListener listener) {
		playerListeners.add(listener);
	}

	private void checkNotDisposed() {
		if (isDisposed()) {
			throw new SWTException("Widget is disposed");
		}
	}

	private void clearPixel() {
		final IStatusLineManager status = statusLine();
		if (status != null) {
			status.remove(statusContribution);
			view.getViewSite().getActionBars().updateActionBars();
		}
	}

	protected void firePause() {
		for (final PlayerListener listener : listeners()) {
			listener.onPause(this);
		}
	}

	protected void firePlay() {
		for (final PlayerListener listener : listeners()) {
			listener.onPlay(this);
		}
	}

	protected void firePlaying(final long milli) {
		for (final PlayerListener listener : listeners()) {
			listener.onPlaying(this, milli);
		}
	}

	protected void fireSeek(final long milli) {
		for (final PlayerListener listener : listeners()) {
			listener.onSeek(this, milli);
		}
	}

	protected void fireStop() {
		for (final PlayerListener listener : listeners()) {
			listener.onStop(this);
		}
	}

	protected void fireVideoOpened() {
		for (final PlayerListener listener : listeners()) {
			listener.onVideoOpened(this, getFileName());
		}
	}

	public long getCurrentPosition() {
		return thread == null ? 0 : thread.getCurrentPosition();
	}

	public long getDuration() {
		return thread == null ? 0 : thread.getDuration();
	}

	public String getFileName() {
		return fileName;
	}

	/** the text the pixel readout shows, for tests */
	public String getPixelMessage() {
		return message;
	}

	public boolean hasAudio() {
		return thread != null && thread.hasAudio();
	}

	public boolean hasVideo() {
		return thread != null && thread.hasVideo();
	}

	public boolean isOpened() {
		return thread != null;
	}

	public boolean isPaused() {
		return thread == null || thread.isPaused();
	}

	public boolean isPlaying() {
		return isOpened() && !isPaused();
	}

	public boolean isStretchMode() {
		return stretchMode;
	}

	/** listeners may remove themselves while being told of an event */
	private PlayerListener[] listeners() {
		return playerListeners.toArray(new PlayerListener[0]);
	}

	public boolean open(final String fileName) {
		return open(fileName, true);
	}

	public boolean open(final String fileName, final boolean loadFirstFrame) {
		checkNotDisposed();
		stop();
		this.fileName = fileName;
		if (fileName == null || !new File(fileName).exists()) {
			return false;
		}
		setFrame(null);
		final PlayingThread newThread = new PlayingThread(fileName, frameUpdater);
		if (!newThread.startVideoThread()) {
			return false;
		}
		thread = newThread;
		if (loadFirstFrame) {
			thread.seek(0);
		}
		fireVideoOpened();
		return true;
	}

	private void paintFrame(final GC gc) {
		if (currentFrame == null || currentFrame.isDisposed()) {
			return;
		}
		final Point size = videoCanvas.getSize();
		final org.eclipse.swt.graphics.Rectangle bounds = currentFrame.getBounds();
		gc.setForeground(getDisplay().getSystemColor(SWT.COLOR_BLACK));
		gc.setInterpolation(SWT.HIGH);
		if (stretchMode) {
			gc.drawRectangle(0, 0, size.x - 1, size.y - 1);
			if (size.x > 2 && size.y > 2) {
				gc.drawImage(currentFrame, 0, 0, bounds.width, bounds.height, 1, 1, size.x - 2, size.y - 2);
			}
		} else {
			final Point scaled = new Point(0, 0);
			ImageUtils.getScaledSize(bounds.width, bounds.height, size.x - 2, size.y - 2, scaled);
			final int startX = (size.x - 2 - scaled.x) / 2;
			final int startY = (size.y - 2 - scaled.y) / 2;
			gc.drawRectangle(startX, startY, scaled.x + 1, scaled.y + 1);
			if (scaled.x > 0 && scaled.y > 0) {
				gc.drawImage(currentFrame, 0, 0, bounds.width, bounds.height, startX + 1, startY + 1, scaled.x,
						scaled.y);
			}
		}
	}

	public void pause() {
		checkNotDisposed();
		if (thread != null) {
			thread.pause();
			firePause();
		}
	}

	public void play() {
		checkNotDisposed();
		if (thread != null) {
			thread.resumePlaying();
			firePlay();
		}
	}

	public void removePlayerListener(final PlayerListener listener) {
		playerListeners.remove(listener);
	}

	public boolean reopen() {
		return open(fileName);
	}

	public void seek(final long millisecond) {
		checkNotDisposed();
		if (thread != null) {
			thread.seek(millisecond);
		}
	}

	/** wrap a decoded picture for SWT, without copying its pixels */
	static ImageData toImageData(final VideoFrame frame) {
		return new ImageData(frame.getWidth(), frame.getHeight(), 24, BGR_PALETTE, 1, frame.getBgr());
	}

	private void setFrame(final VideoFrame frame) {
		final Image old = currentFrame;
		if (frame == null) {
			currentFrame = null;
		} else {
			currentFrame = new Image(getDisplay(), toImageData(frame));
		}
		if (old != null) {
			old.dispose();
		}
		videoCanvas.redraw();
	}

	public void setStretchMode(final boolean stretchMode) {
		this.stretchMode = stretchMode;
		// clear the whole panel, so no edge of the old picture is left behind
		videoCanvas.redraw();
	}

	private void showPixel(final int x, final int y) {
		// y is measured up from the bottom of the panel
		message = "(" + x + "," + (videoCanvas.getSize().y - y) + ")";
		final IStatusLineManager status = statusLine();
		if (status == null) {
			return;
		}
		if (label != null && !label.isDisposed()) {
			label.setText(message);
			label.getParent().layout(true);
		} else {
			status.remove(statusContribution);
			status.add(statusContribution);
			view.getViewSite().getActionBars().updateActionBars();
		}
	}

	private IStatusLineManager statusLine() {
		if (view == null || view.getViewSite() == null) {
			return null;
		}
		return view.getViewSite().getActionBars().getStatusLineManager();
	}

	public void stop() {
		checkNotDisposed();
		if (thread != null) {
			thread.stopPlaying();
			this.thread = null;
			fireStop();
		}
	}
}
