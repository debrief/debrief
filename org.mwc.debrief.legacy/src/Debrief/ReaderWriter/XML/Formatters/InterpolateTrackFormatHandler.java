
package Debrief.ReaderWriter.XML.Formatters;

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

import java.util.ArrayList;
import java.util.List;
import java.util.StringTokenizer;

import org.w3c.dom.Element;

import Debrief.Wrappers.Formatters.InterpolateTrackFormatListener;
import MWC.Utilities.ReaderWriter.AbstractPlainLineImporter;

public abstract class InterpolateTrackFormatHandler extends MWC.Utilities.ReaderWriter.XML.MWCXMLReader {
	private static final String MY_TYPE = "InterpolateTrackFormatter";

	/**
	 * and define the strings used to describe the shape
	 *
	 */
	private static final String NAME = "Name";
	private static final String ACTIVE = "Active";
	private static final String TRACKS = "Tracks";

	static public void exportThisPlottable(final MWC.GUI.Plottable plottable, final org.w3c.dom.Element parent,
			final org.w3c.dom.Document doc) {

		final Element theFormatter = doc.createElement(MY_TYPE);
		parent.appendChild(theFormatter);

		final InterpolateTrackFormatListener theShape = (InterpolateTrackFormatListener) plottable;

		// put the parameters into the parent
		theFormatter.setAttribute(NAME, theShape.getName());
		final StringBuffer trackNames = new StringBuffer();
		final String[] tracks = theShape.getTracks();
		for (int i = 0; i < tracks.length; i++) {
			final String string = tracks[i];
			trackNames.append(string);
			trackNames.append(" ");
		}

		theFormatter.setAttribute(NAME, theShape.getName());
		theFormatter.setAttribute(TRACKS, trackNames.toString());
		theFormatter.setAttribute(ACTIVE, writeThis(theShape.getVisible()));
	}

	private String fName;

	private List<String> trackNames;

	protected boolean active = true;

	public InterpolateTrackFormatHandler() {
		super(MY_TYPE);

		addAttributeHandler(new HandleAttribute(NAME) {
			@Override
			public void setValue(final String name, final String value) {
				fName = value;
			}
		});
		addAttributeHandler(new HandleAttribute(TRACKS) {
			@Override
			public void setValue(final String name, final String value) {
				// check it's non-empty
				if (value.length() > 0) {
					trackNames = new ArrayList<String>();

					// ok, parse the tracks
					// get a stream from the string
					final StringTokenizer st = new StringTokenizer(value);

					while (st.hasMoreElements()) {
						final String nextItem = AbstractPlainLineImporter.checkForQuotedName(st).trim();
						if (nextItem != null && nextItem.length() > 0) {
							trackNames.add(nextItem);
						}
					}
				}

			}
		});
		addAttributeHandler(new HandleBooleanAttribute(ACTIVE) {
			@Override
			public void setValue(final String name, final boolean value) {
				active = value;
			}
		});

	}

	abstract public void addFormatter(MWC.GUI.Editable editable);

	@Override
	public void elementClosed() {
		String[] names = null;
		if (trackNames != null) {
			names = trackNames.toArray(new String[] {});
		}

		// create the object
		final InterpolateTrackFormatListener listener = new InterpolateTrackFormatListener(fName, names);
		listener.setVisible(active);

		addFormatter(listener);

		// reset the local parameters
		fName = null;
		trackNames = null;
		active = true;
	}

}