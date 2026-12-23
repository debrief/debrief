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
package org.mwc.debrief.core.loaders;

import java.io.InputStream;
import java.lang.reflect.InvocationTargetException;

import org.eclipse.core.runtime.IAdaptable;
import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.jface.operation.IRunnableWithProgress;
import org.mwc.cmap.core.CorePlugin;
import org.mwc.debrief.core.preferences.PrefsPage;

import Debrief.ReaderWriter.FlatFile.NMEA_Radar_FileImporter;
import MWC.GUI.Layers;
import MWC.GUI.Dialogs.DialogFactory;
import MWC.GUI.Tools.Action;
import MWC.GenericData.WorldLocation;

/** Loader for Radar data provided in NMEA 0183 format
 */
public class NMEA_Radar_Loader extends CoreLoader {

	public NMEA_Radar_Loader() {
		super("NMEA Radar File", ".txt");
	}

	/**
	 * @return the number in a preference, or null if it's blank or isn't a number
	 */
	private static Double asNumber(final String value) {
		try {
			return value == null ? null : Double.valueOf(value.trim());
		} catch (final NumberFormatException e) {
			return null;
		}
	}

	@Override
	public boolean canLoad(final String fileName) {
		boolean res = false;
		if (super.canLoad(fileName)) {
			res = NMEA_Radar_FileImporter.canLoad(fileName, CorePlugin.getToolParent());
		}
		return res;
	}

	/*
	 * (non-Javadoc)
	 *
	 * @see
	 * org.mwc.debrief.core.interfaces.IPlotLoader#loadFile(org.mwc.cmap.plotViewer
	 * .editors.CorePlotEditor, org.eclipse.ui.IEditorInput)
	 */
	@Override
	protected IRunnableWithProgress getImporter(final IAdaptable target, final Layers layers,
			final InputStream inputStream, final String fileName) {
		return new IRunnableWithProgress() {
			@Override
			public void run(final IProgressMonitor pm) throws InvocationTargetException {
				final NMEA_Radar_FileImporter importer = new NMEA_Radar_FileImporter();
				
				// get the origin
				final String radarLat = CorePlugin.getToolParent()
						.getProperty(PrefsPage.PreferenceConstants.NMEA_RADAR_LAT);
				final String radarLong = CorePlugin.getToolParent()
						.getProperty(PrefsPage.PreferenceConstants.NMEA_RADAR_LONG);
				
				final Double latitude = asNumber(radarLat);
				final Double longitude = asNumber(radarLong);

				if ((latitude == null) || (longitude == null)) {
					DialogFactory.showMessage("Import NMEA radar",
							"Nothing was loaded, because the position of the radar isn't set.\n\n"
									+ "Enter its latitude and longitude, in decimal degrees, in\n"
									+ "Window > Preferences > Maritime Analysis > Debrief-specific settings,\n"
									+ "then load the file again.");
					throw new InvocationTargetException(new IllegalStateException("Radar origin values not set"));
				} else {
					try {
						final WorldLocation origin = new WorldLocation(latitude, longitude, 0d);
						
						// ok - get loading going
						final Action importAction = importer.importThis(origin, inputStream, layers,
								CorePlugin.getToolParent());

						final WrapDebriefAction dAction = new WrapDebriefAction(importAction, layers);
						CorePlugin.run(dAction);
					} catch (final Exception e) {
						throw new InvocationTargetException(e);
					}					
				}
				
			}
		};
	}
}
