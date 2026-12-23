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
package Debrief.ReaderWriter.Replay.reload;

/**
 * decides when a watched file has changed and then settled, so it can be loaded
 * again (#1793). A model may write its file in many small steps, so we wait until
 * its size and time have stayed the same for a while. It's given the time and the
 * file's details, so it can be tested without files or waiting
 */
public final class FileSettler {

	/** how long the file must stay the same, before it's reloaded */
	public static final long SETTLE_MILLIS = 2000;

	private final long _settleMillis;

	/** the file as it was when last loaded, or null if we haven't seen it */
	private String _loaded;

	/** the file as it was when last checked */
	private String _lastSeen;

	/** when it last changed */
	private long _changedAt;

	/**
	 * @param settleMillis how long the file must stay the same
	 */
	public FileSettler(final long settleMillis) {
		_settleMillis = settleMillis;
	}

	/**
	 * look at the file
	 *
	 * @param now      the time, in millis
	 * @param exists   whether the file is there. Programs often delete it, then
	 *                 write it again
	 * @param size     its size
	 * @param modified when it was last written
	 * @return whether it should be loaded now
	 */
	public boolean check(final long now, final boolean exists, final long size, final long modified) {
		if (!exists) {
			// keep watching, in case it comes back
			_lastSeen = null;
			return false;
		}
		final String seen = size + "/" + modified;
		if (_loaded == null) {
			// the first look, at the file as it was loaded
			_loaded = seen;
			_lastSeen = seen;
			return false;
		}
		if (seen.equals(_loaded)) {
			_lastSeen = seen;
			return false;
		}
		if (!seen.equals(_lastSeen)) {
			_lastSeen = seen;
			_changedAt = now;
			return false;
		}
		if (now - _changedAt >= _settleMillis) {
			_loaded = seen;
			return true;
		}
		return false;
	}
}
