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

import java.io.File;
import java.lang.reflect.InvocationTargetException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.core.runtime.IStatus;
import org.eclipse.jface.action.IStatusLineManager;
import org.eclipse.jface.dialogs.MessageDialog;
import org.eclipse.jface.dialogs.MessageDialogWithToggle;
import org.eclipse.jface.preference.IPreferenceStore;
import org.eclipse.jface.window.Window;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.ui.PlatformUI;
import org.mwc.cmap.core.CorePlugin;
import org.mwc.debrief.core.DebriefPlugin;

import Debrief.ReaderWriter.Replay.reload.FileSettler;
import Debrief.ReaderWriter.Replay.reload.RepReloader;
import Debrief.ReaderWriter.Replay.reload.RepReloader.ReloadException;
import Debrief.ReaderWriter.Replay.reload.RepReloader.ReloadPlan;
import Debrief.ReaderWriter.Replay.reload.RepReloader.Scratch;
import Debrief.ReaderWriter.Replay.reload.RepSource;
import Debrief.ReaderWriter.Replay.reload.RepSourceRegistry;
import MWC.GUI.Layers;
import MWC.Utilities.ReaderWriter.ImportProblems;

/**
 * reloads and watches the REP files loaded into one open plot (#1793). The plot
 * editor owns one, and disposes of it when the plot closes
 */
public final class ReloadSupport {

	/** what we need from the plot editor */
	public interface Host {
		/** the plot's data */
		Layers getLayers();

		/** the status line, or null */
		IStatusLineManager getStatusLine();

		/**
		 * the data has been reloaded: check the time, forget the undo history, and
		 * mark the plot as changed
		 */
		void reloaded();
	}

	/** don't ask before reloading */
	public static final String DONT_ASK = "RELOAD_REP_DONT_ASK";

	private static final String TITLE = "Reload REP file";

	/** how often a watched file is looked at */
	private static final long POLL_MILLIS = 500;

	private final Host _host;
	private final Map<RepSource, FileSettler> _watched = new ConcurrentHashMap<>();
	private final AtomicBoolean _reloading = new AtomicBoolean();
	private ScheduledExecutorService _timer;
	private ScheduledFuture<?> _poll;

	public ReloadSupport(final Host host) {
		_host = host;
	}

	/** stop watching, and forget the files. The plot is closing */
	public synchronized void dispose() {
		_watched.clear();
		if (_timer != null) {
			_timer.shutdownNow();
			_timer = null;
		}
		RepSourceRegistry.release(_host.getLayers());
	}

	public RepSourceRegistry getRegistry() {
		return RepSourceRegistry.of(_host.getLayers());
	}

	public boolean isWatched(final RepSource source) {
		return _watched.containsKey(source);
	}

	/** look at each watched file, on the timer's thread */
	private void poll() {
		for (final Map.Entry<RepSource, FileSettler> entry : _watched.entrySet()) {
			final File file = new File(entry.getKey().getPath());
			final boolean exists = file.isFile();
			if (entry.getValue().check(System.currentTimeMillis(), exists, exists ? file.length() : 0,
					exists ? file.lastModified() : 0)) {
				reloadInBackground(entry.getKey());
			}
		}
	}

	/** read a changed file away from the UI thread, then apply it there */
	private void reloadInBackground(final RepSource source) {
		if (!_reloading.compareAndSet(false, true)) {
			// one at a time. The file will be checked again
			return;
		}
		Scratch scratch = null;
		String failure = null;
		try {
			scratch = RepReloader.read(source, _host.getLayers(), null);
		} catch (final ReloadException e) {
			failure = e.getMessage();
		}
		final Scratch read = scratch;
		final String readFailure = failure;
		final Display display = PlatformUI.getWorkbench().getDisplay();
		if (display.isDisposed()) {
			_reloading.set(false);
			return;
		}
		display.asyncExec(() -> {
			try {
				if (!isWatched(source)) {
					return;
				}
				if (!source.hasItemsIn(_host.getLayers())) {
					setWatched(source, false);
					status("Stopped watching " + source.getFileName() + ": nothing from it is left in the plot");
					return;
				}
				if (readFailure != null) {
					status(source.getFileName() + " not reloaded at " + now() + ": " + readFailure);
					return;
				}
				final ReloadPlan plan = RepReloader.plan(source, read, _host.getLayers(), getRegistry());
				plan.apply();
				_host.reloaded();
				status(describe(plan, "Reloaded " + source.getFileName() + " at " + now()));
				log(plan);
			} catch (final ReloadException e) {
				status(source.getFileName() + " not reloaded at " + now() + ": " + e.getMessage());
			} catch (final RuntimeException e) {
				CorePlugin.logError(IStatus.ERROR, "Reloading " + source.getPath(), e);
				status(source.getFileName() + " not reloaded at " + now() + ": " + e);
			} finally {
				_reloading.set(false);
			}
		});
	}

	/**
	 * reload a file, when the user asks. Call it on the UI thread
	 *
	 * @param source the file
	 * @param shell  for the dialogs
	 */
	public void reload(final RepSource source, final Shell shell) {
		final IPreferenceStore store = DebriefPlugin.getDefault().getPreferenceStore();
		if (!store.getBoolean(DONT_ASK) && !Boolean.getBoolean("buildMode")) {
			final MessageDialogWithToggle dialog = MessageDialogWithToggle.openOkCancelConfirm(shell, TITLE,
					"Reload " + source.getFileName() + "?\n\n"
							+ "Data from the file replaces what is in the plot. Changes you made to that data, such "
							+ "as moved positions, or trimmed or split tracks, are lost. How things look is kept.\n\n"
							+ "Reloading can't be undone, and clears the undo history of this plot.",
					"Don't ask again", false, null, null);
			if (dialog.getReturnCode() != Window.OK) {
				return;
			}
			if (dialog.getToggleState()) {
				store.setValue(DONT_ASK, true);
			}
		}

		if (!_reloading.compareAndSet(false, true)) {
			MessageDialog.openInformation(shell, TITLE, "A reload is already under way. Try again in a moment.");
			return;
		}
		try {
			final Scratch[] scratch = new Scratch[1];
			final ReloadException[] failure = new ReloadException[1];
			PlatformUI.getWorkbench().getProgressService().busyCursorWhile(monitor -> {
				monitor.beginTask("Reading " + source.getFileName(), IProgressMonitor.UNKNOWN);
				try {
					scratch[0] = RepReloader.read(source, _host.getLayers(), null);
				} catch (final ReloadException e) {
					failure[0] = e;
				} finally {
					monitor.done();
				}
			});
			if (failure[0] != null) {
				throw failure[0];
			}
			final ReloadPlan plan = RepReloader.plan(source, scratch[0], _host.getLayers(), getRegistry());
			plan.apply();
			_host.reloaded();
			status(describe(plan, "Reloaded " + source.getFileName() + " at " + now()));
			log(plan);
			final String report = report(plan);
			if (report != null) {
				MessageDialog.openInformation(shell, TITLE, report);
			}
		} catch (final ReloadException e) {
			MessageDialog.openError(shell, TITLE, e.getMessage() + "\n\nThe plot hasn't changed.");
		} catch (final InvocationTargetException e) {
			CorePlugin.logError(IStatus.ERROR, "Reloading " + source.getPath(), e.getCause());
			MessageDialog.openError(shell, TITLE, "Couldn't reload " + source.getFileName() + ": " + e.getCause()
					+ "\n\nThe plot hasn't changed.");
		} catch (final InterruptedException e) {
			Thread.currentThread().interrupt();
		} finally {
			_reloading.set(false);
		}
	}

	/**
	 * turn watching on or off for a file. It lasts until the plot is closed
	 */
	public synchronized void setWatched(final RepSource source, final boolean watched) {
		source.setWatched(watched);
		if (watched) {
			if (_watched.putIfAbsent(source, new FileSettler(FileSettler.SETTLE_MILLIS)) == null) {
				// note the file as it is now
				final File file = new File(source.getPath());
				_watched.get(source).check(System.currentTimeMillis(), file.isFile(), file.length(),
						file.lastModified());
				status("Watching " + source.getFileName() + ": the plot reloads it when it changes");
			}
			if (_timer == null) {
				_timer = Executors.newSingleThreadScheduledExecutor(runnable -> {
					final Thread thread = new Thread(runnable, "Watch REP files");
					thread.setDaemon(true);
					return thread;
				});
				_poll = _timer.scheduleWithFixedDelay(this::pollSafely, POLL_MILLIS, POLL_MILLIS,
						TimeUnit.MILLISECONDS);
			}
		} else if (_watched.remove(source) != null) {
			status("Stopped watching " + source.getFileName());
			if (_watched.isEmpty() && _timer != null) {
				_poll.cancel(false);
				_timer.shutdown();
				_timer = null;
			}
		}
	}

	private void pollSafely() {
		try {
			poll();
		} catch (final RuntimeException e) {
			// keep watching
			CorePlugin.logError(IStatus.WARNING, "Watching REP files", e);
		}
	}

	private void status(final String message) {
		final IStatusLineManager line = _host.getStatusLine();
		if (line != null) {
			line.setMessage(message);
		}
		CorePlugin.logError(IStatus.INFO, message, null);
	}

	private static String now() {
		return new SimpleDateFormat("HH:mm:ss").format(new Date());
	}

	/** the status line: what happened, in brief */
	private static String describe(final RepReloader.ReloadPlan plan, final String start) {
		final StringBuilder res = new StringBuilder(start);
		final int removed = plan.getRemoved().size();
		if (removed > 0) {
			res.append(", ").append(removed).append(removed == 1 ? " item" : " items").append(" removed");
		}
		final int skipped = plan.getProblems().size();
		if (skipped > 0) {
			res.append(", ").append(skipped).append(skipped == 1 ? " problem" : " problems").append(" (see the log)");
		}
		return res.toString();
	}

	/** the details, for the log */
	private static void log(final ReloadPlan plan) {
		for (final String removed : plan.getRemoved()) {
			CorePlugin.logError(IStatus.INFO, "Reload of " + plan.getSource().getFileName() + " removed: " + removed,
					null);
		}
		for (final String problem : plan.getProblems().getProblems()) {
			CorePlugin.logError(IStatus.WARNING, "Reload of " + plan.getSource().getFileName() + ": " + problem,
					null);
		}
	}

	/** the message after a reload the user asked for, or null if all went well */
	private static String report(final ReloadPlan plan) {
		final List<String> removed = plan.getRemoved();
		final ImportProblems problems = plan.getProblems();
		if (removed.isEmpty() && problems.isEmpty()) {
			return null;
		}
		final StringBuilder res = new StringBuilder("Reloaded " + plan.getSource().getFileName() + ".");
		if (!removed.isEmpty()) {
			res.append("\n\nNo longer in the file, so removed from the plot:");
			final int shown = Math.min(removed.size(), ImportProblems.MAX_LISTED);
			for (int i = 0; i < shown; i++) {
				res.append("\n  ").append(removed.get(i));
			}
			if (removed.size() > shown) {
				res.append("\n  ...and ").append(removed.size() - shown).append(" more");
			}
		}
		if (!problems.isEmpty()) {
			res.append("\n\n").append(problems.summary(plan.getSource().getFileName()));
		}
		return res.toString();
	}
}
