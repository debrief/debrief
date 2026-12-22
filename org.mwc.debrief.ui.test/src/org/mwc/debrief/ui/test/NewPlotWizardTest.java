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
package org.mwc.debrief.ui.test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.eclipse.jface.wizard.Wizard;
import org.eclipse.jface.wizard.WizardDialog;
import org.eclipse.swt.widgets.Combo;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swtbot.swt.finder.finders.UIThreadRunnable;
import org.eclipse.swtbot.swt.finder.junit5.SWTBotJunit5Extension;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mwc.cmap.core.wizards.CoreEditableWizardPage;
import org.mwc.cmap.core.wizards.GridWizardPage;
import org.mwc.cmap.core.wizards.ScaleWizardPage;

/**
 * The scale and grid pages of the New Debrief Plot wizard used to open with
 * blank lists, which left Next and Finish disabled.
 */
@ExtendWith(SWTBotJunit5Extension.class)
public class NewPlotWizardTest {

	@BeforeAll
	static void prepareWorkbench() throws Exception {
		DebriefBot.prepareWorkbench();
	}

	/** open a wizard holding this page, and read the lists on it */
	private static List<String> openPage(final CoreEditableWizardPage page) {
		return UIThreadRunnable.syncExec(() -> {
			final Wizard wizard = new Wizard() {
				@Override
				public boolean performFinish() {
					return true;
				}
			};
			wizard.addPage(page);
			final WizardDialog dialog = new WizardDialog(DebriefBot.window().getShell(), wizard);
			dialog.setBlockOnOpen(false);
			dialog.open();
			try {
				assertTrue(page.isPageComplete(), "Finish is enabled without choosing anything");
				final List<String> res = new ArrayList<>();
				listCombos((Composite) page.getControl(), res);
				return res;
			} finally {
				dialog.close();
			}
		});
	}

	private static void listCombos(final Composite parent, final List<String> res) {
		for (final Control child : parent.getChildren()) {
			if (child instanceof Combo) {
				res.add(((Combo) child).getText());
			} else if (child instanceof Composite) {
				listCombos((Composite) child, res);
			}
		}
	}

	@Test
	void scalePageShowsItsDefaults() {
		assertEquals(List.of("yd", "Bottom Right"), openPage(new ScaleWizardPage(null)));
	}

	@Test
	void gridPageShowsItsDefaults() {
		assertEquals(1, openPage(new GridWizardPage(null)).size(), "the grid's step size");
	}
}
