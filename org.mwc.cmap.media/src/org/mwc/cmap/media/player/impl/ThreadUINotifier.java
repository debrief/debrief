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

/**
 * How the {@link PlayingThread} tells the player widget what happened. Called
 * on the playing thread: implementations hand over to the UI thread.
 */
public interface ThreadUINotifier {
	/** the end of the media was reached: the player rewound and paused */
	void applyPause();

	/** playing failed: the player should stop */
	void applyStop();

	/**
	 * a new position (and, for video, a new picture) is ready
	 *
	 * @param frame    the picture, or null for sound-only media
	 * @param position position from the start, in milliseconds
	 * @param seek     the position asked for, if this came from a seek, else -1
	 */
	void updateFrame(MediaDecoder.VideoFrame frame, long position, long seek);
}
