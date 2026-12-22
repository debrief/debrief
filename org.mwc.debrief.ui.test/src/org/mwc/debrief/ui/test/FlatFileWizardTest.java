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

import org.eclipse.jface.preference.IPreferenceStore;
import org.eclipse.jface.wizard.WizardDialog;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swtbot.swt.finder.finders.UIThreadRunnable;
import org.eclipse.swtbot.swt.finder.junit5.SWTBotJunit5Extension;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mwc.cmap.core.ui_support.wizards.SimplePageListWizard;
import org.mwc.debrief.core.DebriefPlugin;
import org.mwc.debrief.core.wizards.FlatFilenameWizardPage;

import Debrief.ReaderWriter.FlatFile.FlatFileExporter;

/**
 * The flat file wizard must export the sensor type it shows. It used to give a
 * blank type until the analyst clicked one.
 */
@ExtendWith(SWTBotJunit5Extension.class)
public class FlatFileWizardTest {

	private static final String SENSOR_TYPE = "3Debrief.FlatFileSensorType1";

	private String _oldType;

	@BeforeAll
	static void prepareWorkbench() throws Exception {
		DebriefBot.prepareWorkbench();
	}

	private static IPreferenceStore prefs() {
		return DebriefPlugin.getDefault().getPreferenceStore();
	}

	@BeforeEach
	void rememberType() {
		_oldType = prefs().getString(SENSOR_TYPE);
	}

	@AfterEach
	void restoreType() {
		prefs().setValue(SENSOR_TYPE, _oldType);
	}

	/** open the wizard, and give the type shown and the type it would export */
	private static String shownAndExported(final String remembered, final String version) {
		return UIThreadRunnable.syncExec(() -> {
			prefs().setValue(SENSOR_TYPE, remembered);
			final FlatFilenameWizardPage page = new FlatFilenameWizardPage(version, 1);
			final SimplePageListWizard wizard = new SimplePageListWizard();
			wizard.addWizard(page);
			final WizardDialog dialog = new WizardDialog(DebriefBot.window().getShell(), wizard);
			dialog.setBlockOnOpen(false);
			dialog.open();
			try {
				return selectedRadio((Composite) page.getControl()) + "=" + page.getSensor1Type();
			} finally {
				dialog.close();
			}
		});
	}

	private static String selectedRadio(final Composite parent) {
		for (final Control child : parent.getChildren()) {
			if (child instanceof Button && (child.getStyle() & SWT.RADIO) != 0 && ((Button) child).getSelection()) {
				return ((Button) child).getText();
			}
			if (child instanceof Composite) {
				final String res = selectedRadio((Composite) child);
				if (res != null) {
					return res;
				}
			}
		}
		return null;
	}

	@Test
	void firstUseExportsTheTypeShown() {
		assertEquals("Towed Array=T", shownAndExported("", FlatFileExporter.INITIAL_VERSION));
		assertEquals("Towed-LF=TL", shownAndExported("", FlatFileExporter.UPDATED_VERSION));
	}

	@Test
	void rememberedTypeIsKept() {
		assertEquals("Hull mounted array=H", shownAndExported("H", FlatFileExporter.INITIAL_VERSION));
		assertEquals("HM-Bow=HB", shownAndExported("HB", FlatFileExporter.UPDATED_VERSION));
	}

	@Test
	void typeFromTheOtherFormatIsNotExported() {
		assertEquals("Towed-LF=TL", shownAndExported("H", FlatFileExporter.UPDATED_VERSION));
	}
}
