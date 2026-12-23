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
package Debrief.ReaderWriter.XML.extensions;

import org.w3c.dom.Document;
import org.w3c.dom.Element;

import Debrief.Wrappers.Extensions.AdditionalProvider;
import Debrief.Wrappers.Extensions.PlatformStates;
import Debrief.Wrappers.Extensions.Measurements.DataFolder;
import MWC.Utilities.ReaderWriter.XML.MWCXMLReader;

/**
 * Reads and writes the state values of a track, such as its pitch (#1415), in
 * the same layout as a sensor's measured data:
 *
 * <pre>
 * &lt;AdditionalData&gt;
 *   &lt;DataFolder Name="State"&gt;
 *     &lt;TimeSeriesDouble Name="pitch" Units="degs"&gt;
 *       &lt;Item Index="818744400000" Value="-2.5"/&gt;
 * </pre>
 *
 * Unlike {@link AdditionalDataHandler}, it doesn't rely on the handlers that
 * Debrief NG registers, so Debrief Lite reads and writes the values too. The
 * element is written only for a track with readings, because earlier versions
 * of Debrief can't open a file with an element they don't know.
 */
public abstract class StateDataHandler extends MWCXMLReader {

	private static final String MY_TYPE = "AdditionalData";

	/**
	 * write the platform's state values, if it has any readings
	 *
	 * @param platform the track
	 * @param parent   the track's element
	 */
	public static void exportStates(final AdditionalProvider platform, final Element parent, final Document doc) {
		final PlatformStates states = PlatformStates.of(platform);
		if (states.hasReadings()) {
			final Element data = doc.createElement(MY_TYPE);
			DataFolderHandler.exportThisFolder(states.folder(false), data, doc);
			parent.appendChild(data);
		}
	}

	public StateDataHandler() {
		super(MY_TYPE);
		addHandler(new DataFolderHandler() {
			@Override
			public void addFolder(final DataFolder data) {
				storeFolder(data);
			}
		});
	}

	/**
	 * store a folder of values that has been read
	 *
	 * @param folder the folder, named {@link PlatformStates#FOLDER_NAME}
	 */
	public abstract void storeFolder(DataFolder folder);
}
