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

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.PosixFilePermission;
import java.util.Set;

/**
 * overwrites a file, putting the earlier version back if that fails part-way
 * (such as when the disk fills up). The file is still written in place, so it
 * keeps its owner, permissions and links.
 */
class SafeOverwrite {

	/**
	 * the write failed, and we couldn't put the earlier version back
	 */
	static class NotRestoredException extends IOException {
		private static final long serialVersionUID = 1L;

		private final Path _backup;

		NotRestoredException(final Path backup, final Exception cause) {
			super(cause.getMessage() == null ? cause.toString() : cause.getMessage(), cause);
			_backup = backup;
		}

		/**
		 * @return where to find the earlier version
		 */
		Path getBackup() {
			return _backup;
		}
	}

	/**
	 * something that writes to the file
	 */
	interface Writer {
		void write() throws Exception;
	}

	/**
	 * copy the file, beside the original if we can, since putting it back is then
	 * just a rename, which works on a full disk
	 */
	private static Path backup(final Path original) throws IOException {
		Path res;
		try {
			res = Files.createTempFile(original.getParent(), "." + original.getFileName() + "-", ".bak");
		} catch (final IOException e) {
			// we may only have permission to change the file itself
			res = Files.createTempFile("DebNG_backup", ".dpf");
		}
		try {
			Files.copy(original, res, StandardCopyOption.REPLACE_EXISTING);
		} catch (final IOException e) {
			Files.deleteIfExists(res);
			throw e;
		}
		return res;
	}

	/**
	 * put the earlier version back, if the file has changed
	 */
	private static void restore(final Path backup, final Path original) throws IOException {
		if (Files.exists(original)) {
			if (Files.mismatch(backup, original) == -1) {
				// the write failed before it changed anything
				Files.delete(backup);
				return;
			}
			if (Files.getFileStore(original).supportsFileAttributeView("posix")) {
				final Set<PosixFilePermission> permissions = Files.getPosixFilePermissions(original);
				Files.setPosixFilePermissions(backup, permissions);
			}
		}
		Files.move(backup, original, StandardCopyOption.REPLACE_EXISTING);
	}

	/**
	 * run this writer, making sure that a failure leaves the file as it was
	 *
	 * @param file   the file that gets written to, or null if it isn't on a local
	 *               disk
	 * @param writer does the writing
	 * @throws Exception whatever the writer threw, or a
	 *                   {@link NotRestoredException}
	 */
	static void run(final File file, final Writer writer) throws Exception {
		if (file == null) {
			writer.write();
			return;
		}

		final boolean exists = file.exists();
		// follow links, so that we'd restore the target rather than replace the link
		final Path original = exists ? file.toPath().toRealPath() : file.toPath();
		final Path backup = exists ? backup(original) : null;
		try {
			writer.write();
		} catch (final Exception e) {
			try {
				if (exists) {
					restore(backup, original);
				} else {
					// don't leave part of a file behind
					Files.deleteIfExists(original);
				}
			} catch (final IOException e2) {
				e.addSuppressed(e2);
				if (exists) {
					throw new NotRestoredException(backup, e);
				}
			}
			throw e;
		}
		if (exists) {
			try {
				Files.deleteIfExists(backup);
			} catch (final IOException e) {
				// the save itself worked
				backup.toFile().deleteOnExit();
			}
		}
	}

	private SafeOverwrite() {
	}
}
