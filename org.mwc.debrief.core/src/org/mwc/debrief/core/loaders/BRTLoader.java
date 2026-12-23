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

import java.io.File;
import java.io.InputStream;
import java.lang.reflect.InvocationTargetException;
import java.util.concurrent.atomic.AtomicInteger;

import org.eclipse.core.commands.operations.IUndoableOperation;
import org.eclipse.core.runtime.IAdaptable;
import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.jface.dialogs.MessageDialog;
import org.eclipse.jface.operation.IRunnableWithProgress;
import org.eclipse.jface.window.Window;
import org.eclipse.jface.wizard.WizardDialog;
import org.eclipse.swt.widgets.Display;
import org.eclipse.ui.PlatformUI;
import org.mwc.cmap.core.CorePlugin;
import org.mwc.debrief.core.wizards.ImportBRTDialog;

import Debrief.ReaderWriter.BRT.BRTImporter;
import Debrief.ReaderWriter.BRT.BRTImporter.ImportBRTAction;
import Debrief.Wrappers.TrackWrapper;
import MWC.GUI.Layers;
import MWC.GUI.Dialogs.DialogFactory;

public class BRTLoader extends CoreLoader {

	public BRTLoader() {
		super("BRT", ".brt");
	}

	@Override
	protected IRunnableWithProgress getImporter(final IAdaptable target, final Layers layers,
			final InputStream inputStream, final String _fileName) throws Exception {
		final Layers theLayers = target.getAdapter(Layers.class);

		return new IRunnableWithProgress() {
			@Override
			public void run(final IProgressMonitor pm) throws InvocationTargetException, InterruptedException {
				try {
					final BRTImporter importer = new BRTImporter();
					final TrackWrapper[] allTracks = BRTImporter.getTracks(theLayers);
					if (allTracks.length == 0) {
						Display.getDefault().asyncExec(new Runnable() {

							@Override
							public void run() {
								MessageDialog.open(MessageDialog.INFORMATION,
										PlatformUI.getWorkbench().getModalDialogShellProvider().getShell(),
										"BRT Import", "You need to have at least 1 track loaded to add the BRT Data",
										MessageDialog.INFORMATION);
							}
						});
						throw new InvocationTargetException(new IllegalStateException("There is no track for the BRT data"));
					}
					// our best guess. If there are several tracks the user gets to confirm it
					final TrackWrapper theTrack = BRTImporter.findTrack(allTracks);

					// create sensor
					String defaultSensorName = new File(_fileName).getName();
					if (defaultSensorName.lastIndexOf('.') > 0) {
						defaultSensorName = defaultSensorName.substring(0, defaultSensorName.lastIndexOf('.'));
					}

					final ImportBRTDialog wizard = new ImportBRTDialog(theTrack, allTracks, defaultSensorName);

					final AtomicInteger answer = new AtomicInteger(Window.CANCEL);
					Display.getDefault().syncExec(new Runnable() {
						@Override
						public void run() {
							final WizardDialog dialog = new WizardDialog(
									PlatformUI.getWorkbench().getModalDialogShellProvider().getShell(), wizard);
							dialog.create();
							answer.set(dialog.open());
						}
					});
					if (answer.get() == Window.OK) {
						final String shortName = new File(_fileName).getName();
						final ImportBRTAction action;
						try {
							action = importer.importThis(wizard, inputStream);
						} catch (final Exception e) {
							DialogFactory.showMessage("BRT Import",
									"Nothing was loaded from " + shortName + ": " + e.getMessage());
							throw e;
						}

						// tell the user about any cuts we can't place
						if (action.getNumSkipped() > 0) {
							DialogFactory.showMessage("BRT Import",
									action.getNumSkipped() + " of the " + (action.getNumSkipped() + action.getNumLoaded())
											+ " cuts in " + shortName + " were not loaded, because track "
											+ action.getTrackName() + " has no position at that time.");
						}
						if (action.getNumLoaded() == 0) {
							throw new IllegalStateException("No cuts to load");
						}
						final IUndoableOperation operation = new WrapDebriefAction(action, theLayers);
						CorePlugin.run(operation);
					} else {
						throw new InterruptedException();
					}
				} catch (final InterruptedException e) {
					throw e;
				} catch (final Exception e) {
					throw new InvocationTargetException(e);
				}
			}
		};
	}

}
