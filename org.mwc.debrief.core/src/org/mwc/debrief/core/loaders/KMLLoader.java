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

import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.InvocationTargetException;

import org.eclipse.core.runtime.IAdaptable;
import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.jface.operation.IRunnableWithProgress;

import Debrief.ReaderWriter.XML.KML.ImportKML;
import MWC.GUI.Layers;

/**
 * @author ian.mayo
 */
public class KMLLoader extends CoreLoader {

	public KMLLoader() {
		super("KML", null);
	}

	@Override
	protected IRunnableWithProgress getImporter(final IAdaptable target, final Layers layers,
			final InputStream inputStream, final String fileName) {
		return new IRunnableWithProgress() {
			@Override
			public void run(final IProgressMonitor pm) throws InvocationTargetException {
				// quick check, is this a KMZ
				if (fileName.toLowerCase().endsWith(".kmz")) {
					// ok - get loading going
					if (!ImportKML.doZipImport(layers, inputStream, fileName)) {
						// the user has been told, make sure it isn't logged as loaded
						throw new InvocationTargetException(new IOException("No KML found"));
					}

				} else if (fileName.toLowerCase().endsWith(".kml")) {
					// ok - get loading going
					ImportKML.doImport(layers, inputStream, fileName);
				}
			}
		};
	}
}
