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

package org.mwc.debrief.core.editors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

public class SafeOverwriteTest {

	@TempDir
	Path _folder;

	private List<String> contents() throws IOException {
		try (Stream<Path> files = Files.list(_folder)) {
			return files.map(f -> f.getFileName().toString()).sorted().collect(Collectors.toList());
		}
	}

	@Test
	public void failurePartWayPutsEarlierVersionBack() throws Exception {
		final Path plot = Files.writeString(_folder.resolve("plot.dpf"), "earlier version");
		final IOException full = new IOException("No space left on device");
		final IOException thrown = assertThrows(IOException.class, () -> SafeOverwrite.run(plot.toFile(), () -> {
			Files.writeString(plot, "part of");
			throw full;
		}));
		assertSame(full, thrown, "reports the original problem");
		assertEquals("earlier version", Files.readString(plot));
		assertEquals(List.of("plot.dpf"), contents(), "no backup left behind");
	}

	@Test
	public void failureOfNewFileLeavesNothing() throws Exception {
		final Path plot = _folder.resolve("plot.dpf");
		assertThrows(IOException.class, () -> SafeOverwrite.run(plot.toFile(), () -> {
			Files.writeString(plot, "part of");
			throw new IOException("No space left on device");
		}));
		assertFalse(Files.exists(plot), "part-written file removed");
	}

	@Test
	public void failureBeforeWritingLeavesFileAlone() throws Exception {
		final Path plot = Files.writeString(_folder.resolve("plot.dpf"), "earlier version");
		final Object key = Files.readAttributes(plot, "*").get("fileKey");
		assertThrows(IOException.class, () -> SafeOverwrite.run(plot.toFile(), () -> {
			throw new IOException("Read only");
		}));
		assertEquals("earlier version", Files.readString(plot));
		assertEquals(key, Files.readAttributes(plot, "*").get("fileKey"), "still the same file");
		assertEquals(List.of("plot.dpf"), contents(), "no backup left behind");
	}

	@Test
	public void saysWhereBackupIsIfItCannotBePutBack() throws Exception {
		final Path plot = Files.writeString(_folder.resolve("plot.dpf"), "earlier version");
		final SafeOverwrite.NotRestoredException thrown = assertThrows(SafeOverwrite.NotRestoredException.class,
				() -> SafeOverwrite.run(plot.toFile(), () -> {
					// a folder with something in it can't be replaced
					Files.delete(plot);
					Files.createDirectory(plot);
					Files.writeString(plot.resolve("inside"), "in the way");
					throw new IOException("No space left on device");
				}));
		assertEquals("No space left on device", thrown.getMessage());
		assertEquals("earlier version", Files.readString(thrown.getBackup()));
	}

	@Test
	public void successKeepsNewVersion() throws Exception {
		final Path plot = Files.writeString(_folder.resolve("plot.dpf"), "earlier version");
		SafeOverwrite.run(plot.toFile(), () -> Files.writeString(plot, "new version"));
		assertEquals("new version", Files.readString(plot));
		assertTrue(contents().size() == 1, "no backup left behind");
	}
}
