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

package MWC.GUI.Properties;

import java.beans.PropertyEditorSupport;

public class TimeStepPropertyEditor extends PropertyEditorSupport {

	/**
	 * the time step (micros)
	 */
	protected long _myStep;

	/**
	 * the string tags representing selectable items
	 */
	protected String _stringTags[];

	/**
	 * the frequencies which the tags represent
	 */
	protected long _freqs[];

	@Override
	public String getAsText() {
		initialiseLists();

		String res = null;
		for (int i = 0; i < _freqs.length; i++) {
			final double v = _freqs[i];
			if (v == _myStep) {
				res = _stringTags[i];
			}

		}

		return res;
	}

	@Override
	public String[] getTags() {
		initialiseLists();

		return _stringTags;
	}

	@Override
	public Object getValue() {
		return new Long(_myStep);
	}

	/**
	 * put the items into the lists. We do it here so that we can over-ride it to
	 * provide the hi-res timers
	 */
	protected void initialiseLists() {
		if (_stringTags == null) {

			_stringTags = new String[] { "1/10 Sec", "1/2 Sec", "1 Sec", "5 Secs", "15 Secs", "30 Secs", "1 Min",
					"5 Mins", "10 Mins", "15 Mins", "30 Mins", "60 Mins" };

			_freqs = new long[] { 100 * 1000, 500 * 1000, 1000 * 1000, 5 * 1000 * 1000, 15 * 1000 * 1000,
					30 * 1000 * 1000, 1 * 60 * 1000 * 1000, 5 * 60 * 1000 * 1000, 10 * 60 * 1000 * 1000,
					15 * 60 * 1000 * 1000, 30 * 60 * 1000 * 1000, 60 * 60 * 1000 * 1000L, };
		}
	}

	@Override
	public void setAsText(final String val) {
		initialiseLists();

		for (int i = 0; i < _stringTags.length; i++) {
			final String thisS = _stringTags[i];
			if (thisS.equals(val)) {
				_myStep = _freqs[i];
			}
		}

	}

	@Override
	public void setValue(final Object p1) {
		if (p1 instanceof Long) {
			_myStep = ((Long) p1).longValue();
		} else if (p1 instanceof String) {
			final String val = (String) p1;
			setAsText(val);
		}
	}
}
