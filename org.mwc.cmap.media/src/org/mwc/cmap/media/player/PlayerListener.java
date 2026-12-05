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

/**
 * Events from a {@link MediaPlayer}. All of them arrive on the SWT UI thread.
 */
public interface PlayerListener {
	void onPause(MediaPlayer player);

	void onPlay(MediaPlayer player);

	/**
	 * a new frame (or, for audio-only files, a new position) is showing
	 *
	 * @param milli position from the start of the media, in milliseconds
	 */
	void onPlaying(MediaPlayer player, long milli);

	/**
	 * a seek has completed
	 *
	 * @param milli the position that was asked for, in milliseconds
	 */
	void onSeek(MediaPlayer player, long milli);

	void onStop(MediaPlayer player);

	void onVideoOpened(MediaPlayer player, String fileName);
}
