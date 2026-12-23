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
package org.mwc.debrief.core.reload;

import org.eclipse.jface.action.Action;
import org.eclipse.jface.action.IAction;
import org.eclipse.jface.action.IMenuManager;
import org.eclipse.jface.action.Separator;
import org.eclipse.ui.IEditorPart;
import org.eclipse.ui.IEditorReference;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.IWorkbenchWindow;
import org.eclipse.ui.PlatformUI;
import org.mwc.cmap.core.property_support.RightClickSupport.RightClickContextItemGenerator;

import Debrief.ReaderWriter.Replay.reload.RepSource;
import Debrief.ReaderWriter.Replay.reload.RepSourceRegistry;
import MWC.GUI.Editable;
import MWC.GUI.Layer;
import MWC.GUI.Layers;

/**
 * "Reload run.rep" and "Watch run.rep" in the right-click menu of items that came
 * from a REP file, in the plot and the Outline view (#1793)
 */
public class ReloadRepFile implements RightClickContextItemGenerator {

	/** the reload support of the open plot that holds these layers */
	static ReloadSupport supportFor(final Layers layers) {
		if (!PlatformUI.isWorkbenchRunning()) {
			return null;
		}
		for (final IWorkbenchWindow window : PlatformUI.getWorkbench().getWorkbenchWindows()) {
			for (final IWorkbenchPage page : window.getPages()) {
				for (final IEditorReference ref : page.getEditorReferences()) {
					final IEditorPart editor = ref.getEditor(false);
					if (editor != null && editor.getAdapter(Layers.class) == layers) {
						return editor.getAdapter(ReloadSupport.class);
					}
				}
			}
		}
		return null;
	}

	/** the file the selection came from, if it all came from one file */
	static RepSource sourceFor(final RepSourceRegistry registry, final Layer[] parentLayers,
			final Editable[] subjects) {
		RepSource res = null;
		for (int i = 0; i < subjects.length; i++) {
			RepSource source = registry.sourceFor(subjects[i]);
			if (source == null && parentLayers != null && i < parentLayers.length && parentLayers[i] != null) {
				source = registry.sourceFor(parentLayers[i]);
			}
			if (source == null || (res != null && res != source)) {
				return null;
			}
			res = source;
		}
		return res;
	}

	@Override
	public void generate(final IMenuManager parent, final Layers theLayers, final Layer[] parentLayers,
			final Editable[] subjects) {
		final RepSourceRegistry registry = RepSourceRegistry.find(theLayers);
		if (registry == null || subjects == null || subjects.length == 0) {
			return;
		}
		final RepSource source = sourceFor(registry, parentLayers, subjects);
		if (source == null) {
			return;
		}
		final ReloadSupport support = supportFor(theLayers);
		if (support == null) {
			return;
		}

		parent.add(new Separator());
		parent.add(new Action("Reload " + source.getFileName()) {
			@Override
			public void run() {
				support.reload(source, PlatformUI.getWorkbench().getModalDialogShellProvider().getShell());
			}
		});
		final Action watch = new Action("Watch " + source.getFileName(), IAction.AS_CHECK_BOX) {
			@Override
			public void run() {
				support.setWatched(source, isChecked());
			}
		};
		watch.setChecked(support.isWatched(source));
		watch.setToolTipText("Reload " + source.getFileName() + " whenever it changes, until the plot is closed");
		parent.add(watch);
	}
}
