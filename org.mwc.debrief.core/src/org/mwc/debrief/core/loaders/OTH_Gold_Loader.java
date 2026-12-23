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
import java.util.concurrent.atomic.AtomicInteger;

import org.eclipse.core.runtime.IAdaptable;
import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.jface.dialogs.IDialogConstants;
import org.eclipse.jface.dialogs.MessageDialog;
import org.eclipse.jface.operation.IRunnableWithProgress;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Display;
import org.eclipse.ui.PlatformUI;
import org.mwc.cmap.core.CorePlugin;

import Debrief.ReaderWriter.FlatFile.OTH_Helper_Headless;
import Debrief.ReaderWriter.FlatFile.OTH_Importer;
import MWC.GUI.Layers;
import MWC.GUI.Tools.Action;

/**
 */
public class OTH_Gold_Loader extends CoreLoader {

	/**
	 * the position of the buttons in the question we ask
	 */
	private static final int YES = 0;
	private static final int NO = 1;

	/**
	 * ask whether to generate the ellipses
	 *
	 * @return YES, NO, or anything else if the user cancelled
	 */
	private static int askAboutEllipses() {
		final AtomicInteger answer = new AtomicInteger(-1);
		Display.getDefault().syncExec(new Runnable() {
			@Override
			public void run() {
				answer.set(MessageDialog.open(MessageDialog.QUESTION,
						PlatformUI.getWorkbench().getModalDialogShellProvider().getShell(),
						"Import OTH-Gold", "Do you wish to generate ellipse shapes for TUAs?", SWT.NONE,
						IDialogConstants.YES_LABEL, IDialogConstants.NO_LABEL, IDialogConstants.CANCEL_LABEL));
			}
		});
		return answer.get();
	}

	public OTH_Gold_Loader() {
		super("OTH Gold", ".txt");
	}

	@Override
	public boolean canLoad(final String fileName) {
		boolean res = false;

		if (super.canLoad(fileName)) {
			res = OTH_Importer.canLoad(fileName, CorePlugin.getToolParent());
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
		// ask before the import starts. While it runs the progress dialog can open
		// over the question, and then neither of them responds
		final int answer = askAboutEllipses();

		return new IRunnableWithProgress() {
			@Override
			public void run(final IProgressMonitor pm) throws InvocationTargetException, InterruptedException {
				if (answer != YES && answer != NO) {
					throw new InterruptedException();
				}

				final OTH_Importer importer = new OTH_Importer();
				final OTH_Helper_Headless othHelper = new OTH_Helper_Headless(answer == YES);

				try {
					// ok - get loading going
					final Action importAction = importer.importThis(othHelper, inputStream, layers,
							CorePlugin.getToolParent());

					final WrapDebriefAction dAction = new WrapDebriefAction(importAction);
					CorePlugin.run(dAction);
				} catch (final Exception e) {
					throw new InvocationTargetException(e);
				}
			}
		};
	}
}
