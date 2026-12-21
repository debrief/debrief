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

package Debrief.GUI;

// Copyright MWC 1999, Debrief 3 Project

/**
 * This class can take a variable number of parameters on the command
 * line. Program execution begins with the main() method. The class
 * constructor is not invoked unless an object of type 'Class1'
 * created in the main() method.
 */

import javax.swing.UIManager;
import javax.swing.UnsupportedLookAndFeelException;

import Debrief.GUI.Frames.Application;
import Debrief.GUI.Frames.AWT.AWTApplication;
import Debrief.GUI.Frames.Swing.SwingApplication;

/**
 * Top level class for Debrief 3 application
 */
public class DebriefApp {

	/**
	 * the application we start
	 */
	protected static Application aw;

	/**
	 * The main entry point for the application.
	 *
	 * @param args Array of parameters passed to the application via the command
	 *             line.
	 */
	public static void main(final String[] args) {

		new DebriefApp();

		// and now open any files, as requested
		final int num = args.length;
		aw.setCursor(java.awt.Cursor.WAIT_CURSOR);
		for (int i = 0; i < num; i++) {
			aw.openFile(new java.io.File(args[i]));
		}
		aw.setCursor(java.awt.Cursor.DEFAULT_CURSOR);

	}

	/**
	 * Whether to create a SWING application, or an AWT application
	 */
	final boolean USE_SWING = true;

	/**
	 * Constructor for this class
	 */
	public DebriefApp() {
		if (USE_SWING) {
			// try setting the look & feel
			try {
				// UIManager.setLookAndFeel("com.sun.java.swing.plaf.windows.WindowsLookAndFeel");
//              UIManager.setLookAndFeel("com.sun.java.swing.plaf.motif.MotifLookAndFeel");
				UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());

			} catch (final ClassNotFoundException e) {
				e.printStackTrace(); // To change body of catch statement use File | Settings | File Templates.
			} catch (final InstantiationException e) {
				e.printStackTrace(); // To change body of catch statement use File | Settings | File Templates.
			} catch (final IllegalAccessException e) {
				e.printStackTrace(); // To change body of catch statement use File | Settings | File Templates.
			} catch (final UnsupportedLookAndFeelException e) {
				e.printStackTrace(); // To change body of catch statement use File | Settings | File Templates.
			}
			aw = new SwingApplication();
		} else
			aw = new AWTApplication();
	}

}
