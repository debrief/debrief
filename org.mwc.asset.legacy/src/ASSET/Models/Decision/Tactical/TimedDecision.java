/*******************************************************************************
 * Debrief - the Open Source Maritime Analysis Application
 * http://debrief.info
 *
 * (C) 2000-2020, Deep Blue C Technology Ltd
 *
 * This library is free software; you can redistribute it and/or
 * modify it under the terms of the Eclipse Public License v1.0
 * (http://www.eclipse.org/legal/epl-v10.html)
 *
 * This library is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.
 *******************************************************************************/

package ASSET.Models.Decision.Tactical;

import java.io.Serializable;

import ASSET.Models.Decision.CoreDecision;
import ASSET.Participants.DemandedStatus;
import ASSET.Participants.Status;
import MWC.GenericData.Duration;

/**
 * a decision that holds a participant for a set period, then hands back the
 * demanded status it had when the period started
 */
public abstract class TimedDecision extends CoreDecision implements Serializable {

	/**
	 *
	 */
	private static final long serialVersionUID = 1L;

	/**
	 * the time to wait for
	 */
	private Duration _myDuration;

	/**
	 * the time at which we finish waiting
	 */
	protected long _expiryTime = -1;

	/**
	 * the previous status for this platform (so we can return to it on completion)
	 */
	private DemandedStatus _originalStatus;

	private EditorType _myEditor;

	/**
	 * @param myDuration how long to wait for
	 * @param myName     our name
	 */
	protected TimedDecision(final Duration myDuration, final String myName) {
		super(myName);
		this._myDuration = myDuration;
	}

	/**
	 * create the property editor for this decision
	 */
	protected abstract EditorType createEditor();

	public Duration getDuration() {
		return _myDuration;
	}

	@Override
	public EditorType getInfo() {
		if (_myEditor == null)
			_myEditor = createEditor();

		return _myEditor;
	}

	/**
	 * get the version details for this model.
	 */
	@Override
	public String getVersion() {
		return "$Date$";
	}

	/**
	 * whether the wait that started at the first call has finished
	 *
	 * @param newTime the current time
	 */
	protected boolean hasExpired(final long newTime) {
		return newTime >= _expiryTime;
	}

	@Override
	public boolean hasEditor() {
		return true;
	}

	@Override
	public void interrupted(final Status currentStatus) {
		// ignore.
	}

	@Override
	public void restart() {
		_expiryTime = -1;
	}

	public void setDuration(final Duration myDuration) {
		this._myDuration = myDuration;
	}

	/**
	 * on the first call since a restart, start the clock and remember the demanded
	 * status to return to
	 */
	protected void startTimer(final long newTime, final DemandedStatus demStatus) {
		if (_expiryTime == -1) {
			_expiryTime = newTime + _myDuration.getMillis();
			_originalStatus = demStatus;
		}
	}

	/**
	 * the demanded status from when the clock started. It is handed back once:
	 * later calls return null.
	 */
	protected DemandedStatus takeOriginalStatus() {
		final DemandedStatus res = _originalStatus;
		_originalStatus = null;
		return res;
	}
}
