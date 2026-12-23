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
package org.mwc.debrief.core.actions;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.nio.file.Files;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;

/**
 * The tutorials that the Welcome page links to are supplied with the product.
 */
public class WelcomePageTutorialsTest {

	private static final String PAGE = "intro_content/debrief_tutorials.xml";

	private static final String INSTALLED = "../org.mwc.cmap.combined.feature/root_installs";

	@Test
	public void testLinkedTutorialsAreSupplied() throws Exception {
		final Matcher link = Pattern.compile("OpenDebriefTutorialAction&#38;file=([^\"&]+)\"")
				.matcher(Files.readString(new File(PAGE).toPath()));
		int links = 0;
		while (link.find()) {
			links++;
			assertTrue(new File(INSTALLED, link.group(1)).isFile(), "not supplied: " + link.group(1));
		}
		assertEquals(2, links, "tutorial links on the page");
	}
}
