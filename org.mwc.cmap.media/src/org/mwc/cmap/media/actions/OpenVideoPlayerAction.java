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

package org.mwc.cmap.media.actions;

import java.io.File;
import java.net.URI;
import java.util.Date;

import org.eclipse.core.commands.AbstractHandler;
import org.eclipse.core.commands.ExecutionEvent;
import org.eclipse.core.commands.ExecutionException;
import org.eclipse.core.filesystem.EFS;
import org.eclipse.core.resources.IFile;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.core.runtime.NullProgressMonitor;
import org.eclipse.jface.viewers.ISelection;
import org.eclipse.jface.viewers.IStructuredSelection;
import org.eclipse.jface.window.Window;
import org.eclipse.ui.IEditorPart;
import org.eclipse.ui.IViewPart;
import org.eclipse.ui.IViewReference;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.handlers.HandlerUtil;
import org.mwc.cmap.core.CorePlugin;
import org.mwc.cmap.media.Activator;
import org.mwc.cmap.media.dialog.VideoPlayerStartTimeDialog;
import org.mwc.cmap.media.views.VideoPlayerView;

import MWC.TacticalData.temporal.TimeProvider;

public class OpenVideoPlayerAction extends AbstractHandler {

	/**
	 * Finds an open player showing the file, or else an empty one.
	 */
	private static VideoPlayerView findPlayer(final IWorkbenchPage page, final String fileName) {
		VideoPlayerView emptyVpv = null;
		for (final IViewReference viewReference : page.getViewReferences()) {
			final IViewPart view = viewReference.getView(false);
			if (view instanceof VideoPlayerView) {
				final VideoPlayerView vpv = (VideoPlayerView) view;
				if (fileName.equals(vpv.getSelected())) {
					return vpv;
				}
				if (vpv.getSelected() == null) {
					emptyVpv = vpv;
				}
			}
		}
		return emptyVpv;
	}

	/**
	 * The start time: the active plot's time, else the user's choice. Null if the
	 * user cancels.
	 */
	private static Date chooseStartTime() {
		final IEditorPart editor = CorePlugin.getActivePage().getActiveEditor();
		if (editor != null) {
			final TimeProvider timeC = editor.getAdapter(TimeProvider.class);
			if (timeC != null) {
				return timeC.getTime().getDate();
			}
		}
		final VideoPlayerStartTimeDialog dialog = new VideoPlayerStartTimeDialog();
		dialog.setStartTime(new Date());
		dialog.setBlockOnOpen(true);
		return dialog.open() == Window.OK ? dialog.getStartTime() : null;
	}

	private static File toLocalFile(final IFile file) throws CoreException {
		final URI uri = file.isLinked() ? file.getRawLocationURI() : file.getLocationURI();
		return EFS.getStore(uri).toLocalFile(0, new NullProgressMonitor());
	}

	private static void openFile(final IFile file) throws ExecutionException, CoreException {
		final String fileName = toLocalFile(file).getAbsolutePath();
		final IWorkbenchPage page = PlatformUI.getWorkbench().getActiveWorkbenchWindow().getActivePage();
		final VideoPlayerView existing = findPlayer(page, fileName);
		final Date startTime = chooseStartTime();
		if (startTime == null) {
			return;
		}
		if (existing != null) {
			page.activate(existing);
			if (existing.getSelected() == null) {
				existing.open(fileName, startTime);
			}
		} else {
			final Object o = new NewVideoPlayerAction().execute(null);
			if (o instanceof VideoPlayerView) {
				((VideoPlayerView) o).open(fileName, startTime);
			}
		}
	}

	@Override
	public Object execute(final ExecutionEvent event) throws ExecutionException {
		final ISelection sel = HandlerUtil.getCurrentSelectionChecked(event);
		if (!(sel instanceof IStructuredSelection)) {
			return null;
		}
		final Object object = ((IStructuredSelection) sel).getFirstElement();
		if (object instanceof IFile && ((IFile) object).exists()) {
			try {
				openFile((IFile) object);
			} catch (final CoreException e) {
				Activator.log(e);
			}
		}
		return null;
	}

}
