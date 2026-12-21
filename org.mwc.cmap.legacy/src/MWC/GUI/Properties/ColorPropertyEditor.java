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

package MWC.GUI.Properties;

// Copyright MWC 1999, Debrief 3 Project

import java.awt.Color;
import java.beans.PropertyEditorSupport;
import java.util.Enumeration;
import java.util.Vector;

/**
 * class providing GUI-independent editing of colours
 */
public class ColorPropertyEditor extends PropertyEditorSupport {
	/**
	 * inner class, which contains a colour together with its name
	 */
	public static class NamedColor {
		/**
		 * name of this colour
		 */
		final public String name;
		/**
		 * colour of this colour
		 */
		final Color color;

		/**
		 * constructor, sets member values
		 *
		 * @param theName  name to use
		 * @param theColor colour to use
		 */
		public NamedColor(final String theName, final Color theColor) {
			name = theName;
			color = theColor;
		}

		/**
		 * get the current colour
		 *
		 * @return the color
		 */
		public Color getColor() {
			return color;
		}

		/**
		 * return the current colour as a String
		 *
		 * @return name of this colour
		 */
		@Override
		public String toString() {
			return name;
		}

	}

	/**
	 * list of values to choose from
	 */
	protected static Vector<NamedColor> _theColors;

	/**
	 * initialise the list of colours
	 */
	public static Vector<NamedColor> createColors() {
		final Vector<NamedColor> theColors = new Vector<NamedColor>();
		theColors.addElement(new NamedColor("Red", DebriefColors.RED));
		theColors.addElement(new NamedColor("Blue", DebriefColors.BLUE));
		theColors.addElement(new NamedColor("Green", DebriefColors.GREEN));

		theColors.addElement(new NamedColor("Yellow", DebriefColors.YELLOW));
		theColors.addElement(new NamedColor("Magenta", DebriefColors.MAGENTA));
		theColors.addElement(new NamedColor("Purple", DebriefColors.PURPLE));
		theColors.addElement(new NamedColor("Orange", DebriefColors.ORANGE));
		theColors.addElement(new NamedColor("Brown", DebriefColors.BROWN));
		theColors.addElement(new NamedColor("Cyan", DebriefColors.CYAN));
		theColors.addElement(new NamedColor("Light Green", DebriefColors.LIGHT_GREEN));
		theColors.addElement(new NamedColor("Gold", DebriefColors.GOLD));
		theColors.addElement(new NamedColor("Pink", DebriefColors.PINK));
		theColors.addElement(new NamedColor("Light Grey", DebriefColors.LIGHT_GRAY));
		theColors.addElement(new NamedColor("Grey", DebriefColors.GRAY));
		theColors.addElement(new NamedColor("Dark Grey", DebriefColors.DARK_GRAY));
		theColors.addElement(new NamedColor("White", DebriefColors.WHITE));
		theColors.addElement(new NamedColor("Black", DebriefColors.BLACK));
		theColors.addElement(new NamedColor("Medium Blue", DebriefColors.MEDIUM_BLUE));
		theColors.addElement(new NamedColor("Dark Blue", DebriefColors.DARK_BLUE));

		return theColors;
	}

	/////////////////////////////////////////////////////////////
	// member functions
	////////////////////////////////////////////////////////////

	/////////////////////////////////////////////////////////////
	// member variables
	////////////////////////////////////////////////////////////
	/**
	 * current value
	 */
	protected Color _theColor;

	/////////////////////////////////////////////////////////////
	// constructor
	////////////////////////////////////////////////////////////
	/**
	 * constructor, which initialises the list of colours
	 */
	public ColorPropertyEditor() {
		if (_theColors == null)
			_theColors = createColors();
	}

	/**
	 * get the current colour as a text string
	 *
	 * @return current colour as a string
	 */
	@Override
	public String getAsText() {
		String res = null;

		// try to get the name of the current colour
		final NamedColor val = getNamedColor();
		// did we find it
		if (val != null)
			res = val.name;

		return res;
	}

	/**
	 * find the current value as a named colour
	 *
	 * @return current NamedColor
	 */
	protected NamedColor getNamedColor() {
		NamedColor res = null;
		final Enumeration<NamedColor> enumer = _theColors.elements();
		while (enumer.hasMoreElements()) {
			final NamedColor cl = enumer.nextElement();

			if (cl.color.equals(_theColor)) {
				// cool, found it
				res = cl;
				break;
			}
		}

		// are we still trying to find a color?
		if (res == null) {
			res = new NamedColor("Custom", _theColor);
		}

		return res;
	}

	/**
	 * get the list of colours as a String array - used to populate a menu box
	 *
	 * @return String list of colours
	 */
	@Override
	public String[] getTags() {
		final int num = _theColors.size();
		final String res[] = new String[num];
		for (int i = 0; i < num; i++) {
			final NamedColor cl = _theColors.elementAt(i);
			res[i] = cl.name;
		}

		return res;
	}

	/**
	 * return the current colour
	 *
	 * @return current (selected) colour
	 */
	@Override
	public Object getValue() {
		return _theColor;
	}

	/**
	 * user has selected one of the String tags, update accordingly
	 *
	 * @param p1 new value as String
	 */
	@Override
	public void setAsText(final String p1) {
		final Enumeration<NamedColor> enumer = _theColors.elements();
		while (enumer.hasMoreElements()) {
			final NamedColor cl = enumer.nextElement();
			if (cl.name.equals(p1)) {
				setValue(cl.color);
				break;
			}
		}
	}

	/**
	 * update the current value
	 *
	 * @param p1 colour to use
	 */
	@Override
	public void setValue(final Object p1) {
		if (p1 instanceof Color) {
			_theColor = (Color) p1;
		}
	}

	////////////////////////////////////////////////////////////////////
	// nested classes
	////////////////////////////////////////////////////////////////////

	/**
	 * whether we can provide a custom editor component
	 *
	 * @return yes, of course
	 */
	@Override
	public boolean supportsCustomEditor() {
		return false;
	}

}
