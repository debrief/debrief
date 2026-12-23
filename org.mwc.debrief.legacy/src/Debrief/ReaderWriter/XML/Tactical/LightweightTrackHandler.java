
package Debrief.ReaderWriter.XML.Tactical;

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

import java.awt.Color;
import java.awt.Font;
import java.util.ArrayList;
import java.util.Iterator;

import org.w3c.dom.Document;
import org.w3c.dom.Element;

import Debrief.ReaderWriter.XML.extensions.StateDataHandler;
import Debrief.Wrappers.FixWrapper;
import Debrief.Wrappers.Extensions.Measurements.DataFolder;
import Debrief.Wrappers.Track.LightweightTrackWrapper;
import MWC.GUI.Plottable;
import MWC.Utilities.ReaderWriter.XML.PlottableExporter;
import MWC.Utilities.ReaderWriter.XML.Util.ColourHandler;
import MWC.Utilities.ReaderWriter.XML.Util.FontHandler;

public abstract class LightweightTrackHandler extends MWC.Utilities.ReaderWriter.XML.MWCXMLReader
		implements PlottableExporter {

	private static final String NAME = "Name";
	private static final String VISIBLE = "Visible";
	private static final String MY_NAME = "LightweightTrack";
	private static final String COLOR = "Color";
	private static final String SHOW_NAME = "NameVisible";
	private static final String LINE_STYLE = "LineStyle";
	private static final String LINE_THICKNESS = "LineThickness";

	private final ArrayList<FixWrapper> _fixes = new ArrayList<FixWrapper>();

	/** state values, such as pitch (#1415) */
	private final ArrayList<DataFolder> _states = new ArrayList<DataFolder>();

	protected Color _color;
	protected boolean _visible;
	protected String _name;
	private boolean _nameVisible;
	protected int _lineStyle;
	protected Integer _lineWidth;
	protected Font _font;

	protected LightweightTrackHandler() {
		// inform our parent what type of class we are
		super(MY_NAME);

		addHandler(new FixHandler() {
			@Override
			public void addPlottable(final Plottable plottable) {
				_fixes.add((FixWrapper) plottable);
			}
		});
		addHandler(new StateDataHandler() {
			@Override
			public void storeFolder(final DataFolder folder) {
				_states.add(folder);
			}
		});
		addAttributeHandler(new HandleIntegerAttribute(LINE_THICKNESS) {
			@Override
			public void setValue(final String name, final int value) {
				_lineWidth = value;
			}
		});

		addHandler(new ColourHandler(COLOR) {
			@Override
			public void setColour(final Color res) {
				_color = res;
			}
		});
		addHandler(new FontHandler() {

			@Override
			public void setFont(final Font res) {
				_font = res;
			}
		});
		addAttributeHandler(new HandleIntegerAttribute(LINE_STYLE) {
			@Override
			public void setValue(final String name, final int value) {
				_lineStyle = value;
			}
		});

		addAttributeHandler(new HandleBooleanAttribute(VISIBLE) {
			@Override
			public void setValue(final String name, final boolean val) {
				_visible = val;
			}
		});
		addAttributeHandler(new HandleBooleanAttribute(SHOW_NAME) {
			@Override
			public void setValue(final String name, final boolean val) {
				_nameVisible = val;
			}
		});
		addAttributeHandler(new HandleAttribute(NAME) {
			@Override
			public void setValue(final String name, final String value) {
				_name = value;
			}
		});

	}

	@Override
	public void elementClosed() {
		// ok, generate the object
		final LightweightTrackWrapper track = new LightweightTrackWrapper(_name, _visible, _nameVisible, _color,
				_lineStyle);
		track.setVisible(_visible);
		track.setNameVisible(_nameVisible);
		if (_font != null) {
			track.setTrackFont(_font);
		}

		for (final FixWrapper t : _fixes) {
			track.add(t);
		}

		if (_lineWidth != null) {
			track.setLineThickness(_lineWidth);
		}

		track.getAdditionalData().addAll(_states);

		_fixes.clear();
		_states.clear();
		_color = null;
		_font = null;
		_lineWidth = null;

		storeTrack(track);

	}

	@Override
	public void exportThisPlottable(final Plottable plottable, final Element parent, final Document doc) {
		final LightweightTrackWrapper track = (LightweightTrackWrapper) plottable;

		final Element trk = doc.createElement(MY_NAME);
		trk.setAttribute(NAME, toXML(track.getName()));
		trk.setAttribute(VISIBLE, writeThis(track.getVisible()));
		trk.setAttribute(SHOW_NAME, writeThis(track.getNameVisible()));
		trk.setAttribute(LINE_STYLE, writeThis(track.getLineStyle()));
		trk.setAttribute(LINE_THICKNESS, writeThis(track.getLineThickness()));

		final Color hisColor = track.getCustomColor();
		if (hisColor != null) {
			ColourHandler.exportColour(hisColor, trk, doc, COLOR);
		}

		final Font font = track.getTrackFont();
		if (font != null) {
			FontHandler.exportFont(font, trk, doc);
		}

		// state values, such as pitch, only if there are any (#1415)
		StateDataHandler.exportStates(track, trk, doc);

		final Iterator<FixWrapper> allItems = track.iterator();

		while (allItems.hasNext()) {
			final FixWrapper next = allItems.next();
			FixHandler.exportFix(next, trk, doc);
		}

		parent.appendChild(trk);
	}

	public abstract void storeTrack(LightweightTrackWrapper track);

}