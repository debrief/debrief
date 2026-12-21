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

package MWC.GUI.Properties.AWT;

// Copyright MWC 1999, Debrief 3 Project

import java.awt.BorderLayout;
import java.awt.Button;
import java.awt.Component;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.Frame;
import java.awt.Rectangle;
import java.awt.SystemColor;
import java.awt.Toolkit;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.beans.PropertyEditor;

/////////////////////////////////////////////////////
// frame to pop up, and allow editing
///////////////////////////////////////////////////

public class AWTEditFrame extends Dialog implements ActionListener {
	/**
	 *
	 */
	private static final long serialVersionUID = 1L;
	protected PropertyEditor _pe;

	public AWTEditFrame(final Frame parent, final PropertyEditor pe) {
		super(parent);
		_pe = pe;
		initForm();
		setBackground(SystemColor.control);
		final Dimension di = Toolkit.getDefaultToolkit().getScreenSize();
		final Rectangle dme = getBounds();
		setLocation((di.width - dme.width) / 2, (di.height - dme.height) / 2);
		this.addWindowListener(new WindowAdapter() {
			@Override
			public void windowClosing(final WindowEvent e) {
				dispose();
			}
		});

	}

	@Override
	public void actionPerformed(final ActionEvent e) {
		dispose();
	}

	public void initForm() {
		setLayout(new BorderLayout());
		final Component cp = _pe.getCustomEditor();
		add("Center", cp);
		final Button fin = new Button("Done");
		fin.addActionListener(this);
		add("South", fin);
		final Dimension sz = cp.getPreferredSize();
		setSize(sz.width + 50, sz.height + fin.getPreferredSize().height + 50);
	}
}
