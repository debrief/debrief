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

package MWC.GUI.Dialogs;

import java.awt.Dimension;
import java.awt.Frame;
import java.awt.Toolkit;
import java.text.ParseException;

import javax.swing.JOptionPane;

import MWC.GUI.MessageProvider;
import MWC.GUI.Dialogs.AWT.AWTFile;
import MWC.GUI.Dialogs.Swing.SwingFile;
import MWC.Utilities.ReaderWriter.XML.MWCXMLReader;

public class DialogFactory {

	public interface FileGetter {
		public java.io.File[] getExistingFile(String filter, String description, String lastDirectory);

		public java.io.File getNewFile(String filter, String description, String lastDirectory);
	}

	protected static boolean _useSwing = false;
	static SwingFile _swinger = new SwingFile();

	static AWTFile _awter = new AWTFile();

	/**
	 * no dialogs: messages go to the console. On when the build runs the tests
	 * (-DbuildMode=true, as DebriefPlugin.isRunningTests checks), so that a test
	 * cannot block on a modal dialog.
	 */
	static private boolean _runHeadless = Boolean.getBoolean("buildMode");

	/**
	 * popup a dialog to retrieve an integer value from the user.
	 *
	 * @return the integer in an Integer object, or a null value
	 */
	static public Double getDouble(final String title, final String message, final int defaultVal) {
		Double res = null;

		final javax.swing.JOptionPane myMessage = new javax.swing.JOptionPane();
		myMessage.setInitialSelectionValue("" + defaultVal);

		final String s = JOptionPane.showInputDialog(message);

		if (s == null) {
			res = null;
		} else {
			if (s.length() > 0) {
				try {
					res = MWCXMLReader.readThisDouble(s);
				} catch (final ParseException e) {
					MWC.Utilities.Errors.Trace.trace(e);
					showMessage("Integer entry", "Sorry, invalid double entered");
				}
			}
		}

		return res;
	}

	/**
	 * popup a dialog to retrieve an integer value from the user.
	 *
	 * @return the integer in an Integer object, or a null value
	 */
	static public Integer getInteger(final String title, final String message, final int defaultVal) {
		Integer res = null;

		final javax.swing.JOptionPane myMessage = new javax.swing.JOptionPane();
		myMessage.setInputValue("" + defaultVal);

		final String s = JOptionPane.showInputDialog(message, new String("" + defaultVal));

		if (s == null) {
			res = null;
		} else {
			try {
				res = Integer.valueOf(s);
			} catch (final java.lang.NumberFormatException e) {
				MWC.Utilities.Errors.Trace.trace(e);
				showMessage("Integer entry", "Sorry, invalid integer entered");
			}
		}

		return res;
	}

	/**
	 * GUI-independent function to get filename of file to use in save operation
	 *
	 * @param filter      string containing wildcard to use
	 * @param description a String describing the type of file we are opening
	 * @param directory   the initial directory to open up in
	 * @return the filename as a string, or null if cancelled
	 */
	static public java.io.File getNewFile(final String filter, final String description, final String directory) {
		if (_useSwing)
			return _swinger.getNewFile(filter, description, directory);
		else
			return _awter.getNewFile(filter, description, directory);
	}

	/**
	 * GUI-independent function to get filename of existing file
	 *
	 * @return the filename as a string, or null if cancelled
	 */
	static public java.io.File[] getOpenFileName(final String filter, final String description,
			final String directory) {

		java.io.File[] res = null;
		if (_useSwing)
			res = _swinger.getExistingFile(filter, description, directory);
		else
			res = _awter.getExistingFile(filter, description, directory);

		return res;
	}

	public static void main(final String[] args) {
		showMessage("test", "duff");
		System.exit(0);
	}

	/**
	 * direct the code to run headless, so we don't try to open dialogs
	 *
	 * @param runHeadless whether to run headless
	 */
	static public void setRunHeadless(final boolean runHeadless) {
		_runHeadless = runHeadless;
	}

	static public void showMessage(final String title, final String msg) {
		showMessage(title, msg, MessageProvider.ERROR);
	}

	/**
	 *
	 * @param title  message panel title
	 * @param msg    message to show
	 * @param status type of icon to show
	 */
	static public void showMessage(final String title, final String msg, final int status) {
		if (!_runHeadless) {
			// create duff frame, that message dialog can appear
			// in centre of
			final Frame tmp = new Frame();
			// and put the frame in the centre of the screen
			final Dimension sz = Toolkit.getDefaultToolkit().getScreenSize();
			tmp.setLocation(sz.width / 2, sz.height / 2);

			MessageProvider.Base.show(title, msg, status);
		}
	}

	static public void useSwing(final boolean val) {
		_useSwing = val;
	}

}
