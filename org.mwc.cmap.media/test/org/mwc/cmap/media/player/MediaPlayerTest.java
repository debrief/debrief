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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;

import org.eclipse.swt.SWT;
import org.eclipse.swt.graphics.GC;
import org.eclipse.swt.graphics.Image;
import org.eclipse.swt.graphics.ImageData;
import org.eclipse.swt.graphics.RGB;
import org.eclipse.swt.layout.FillLayout;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Shell;
import org.junit.jupiter.api.Test;
import org.mwc.cmap.media.player.impl.MediaDecoder.VideoFrame;

/**
 * The SWT player widget (#5366): pixel colours, events, drawing and the pixel
 * readout.
 */
public class MediaPlayerTest {

	private static final String VIDEO = "../org.mwc.cmap.combined.feature/root_installs/sample_data/other_formats/19951212_102956_1sec.avi";

	private static void waitFor(final Display display, final BooleanSupplier condition) {
		final long end = System.currentTimeMillis() + 10_000;
		while (!condition.getAsBoolean() && System.currentTimeMillis() < end) {
			if (!display.readAndDispatch()) {
				try {
					Thread.sleep(10);
				} catch (final InterruptedException e) {
					Thread.currentThread().interrupt();
					return;
				}
			}
		}
	}

	@Test
	public void testColoursKeepTheirOrder() {
		// two pixels: pure red, then pure blue, as FFmpeg gives them (B, G, R)
		final byte[] bgr = { 0, 0, (byte) 255, (byte) 255, 0, 0 };
		final ImageData data = MediaPlayer.toImageData(new VideoFrame(0, 2, 1, bgr));
		assertEquals(new RGB(255, 0, 0), data.palette.getRGB(data.getPixel(0, 0)));
		assertEquals(new RGB(0, 0, 255), data.palette.getRGB(data.getPixel(1, 0)));
	}

	@Test
	public void testPlayerInAShell() {
		final Display display = Display.getDefault();
		final Shell shell = new Shell(display);
		shell.setLayout(new FillLayout());
		shell.setSize(400, 300);
		try {
			final MediaPlayer player = new MediaPlayer(shell, null);
			final List<String> events = new ArrayList<>();
			final long[] lastSeek = { -1 };
			player.addPlayerListener(new PlayerAdapter() {
				@Override
				public void onSeek(final MediaPlayer p, final long milli) {
					lastSeek[0] = milli;
					events.add("seek " + milli);
				}

				@Override
				public void onVideoOpened(final MediaPlayer p, final String fileName) {
					events.add("opened");
				}

				@Override
				public void onStop(final MediaPlayer p) {
					events.add("stop");
				}
			});
			shell.open();
			assertFalse(player.isOpened());

			assertTrue(player.open(VIDEO));
			assertTrue(player.isOpened());
			assertTrue(player.isPaused());
			assertTrue(player.hasVideo());
			assertEquals(3_863_000, player.getDuration());
			assertEquals("opened", events.get(0));

			// opening loads the first frame
			waitFor(display, () -> lastSeek[0] == 0);
			assertEquals(0, lastSeek[0]);

			player.seek(20_000);
			waitFor(display, () -> lastSeek[0] == 20_000);
			assertEquals(20_000, player.getCurrentPosition());

			// the picture fills the panel, inside a 1-pixel border
			display.readAndDispatch();
			final Control canvas = player.getChildren()[0];
			final org.eclipse.swt.graphics.Point size = canvas.getSize();
			final Image shot = new Image(display, size.x, size.y);
			final GC gc = new GC(canvas);
			gc.copyArea(shot, 0, 0);
			gc.dispose();
			final ImageData pixels = shot.getImageData();
			shot.dispose();
			final java.util.Set<Integer> colours = new java.util.HashSet<>();
			for (int x = 2; x < size.x - 2; x += 7) {
				for (int y = 2; y < size.y - 2; y += 7) {
					colours.add(pixels.getPixel(x, y));
				}
			}
			assertTrue(colours.size() > 3, "the panel looks empty: " + colours.size() + " colours");

			// mouse-over reads out panel coordinates, y up from the bottom
			final Event move = new Event();
			move.x = 10;
			move.y = 20;
			canvas.notifyListeners(SWT.MouseMove, move);
			assertEquals("(10," + (size.y - 20) + ")", player.getPixelMessage());

			player.setStretchMode(false);
			assertFalse(player.isStretchMode());

			player.stop();
			assertFalse(player.isOpened());
			assertTrue(events.contains("stop"));
		} finally {
			shell.dispose();
		}
	}

	@Test
	public void testUnplayableFile() {
		final Display display = Display.getDefault();
		final Shell shell = new Shell(display);
		try {
			final MediaPlayer player = new MediaPlayer(shell, null);
			assertFalse(player.open(VIDEO + ".missing"));
			assertFalse(player.isOpened());
		} finally {
			shell.dispose();
		}
	}
}
