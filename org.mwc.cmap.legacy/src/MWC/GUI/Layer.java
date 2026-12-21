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

package MWC.GUI;

import java.io.Serializable;

/**
 * this class is a collection of objects which may be plotted to a Chart
 *
 * @see Plottables
 * @see Plottable
 */
public interface Layer extends Serializable, Plottable, HasEditables {
	/////////////////////////////////////////////////////////////
	// member interfaces
	////////////////////////////////////////////////////////////

	/**
	 * marker interface to indicate that this layer wants to be the very first layer
	 */
	public static interface BackgroundLayer {

	}

	/////////////////////////////////////////////////////////////
	// member functions
	////////////////////////////////////////////////////////////

	/**
	 * marker interface for layers that should not be painted in the overview chart
	 *
	 * @author ian
	 *
	 */
	public interface NoPaintInOverview {

	}

	/**
	 * add this element to ourselves
	 *
	 * @param point
	 */
	@Override
	public void add(MWC.GUI.Editable point);

	public void append(Layer other);

	@Override
	public java.util.Enumeration<Editable> elements();

	public void exportShape();

	@Override
	public MWC.GenericData.WorldArea getBounds();

	@Override
	public Editable.EditorType getInfo();

	/**
	 * get the width for objects in this layer
	 *
	 * @return the line width
	 */
	public int getLineThickness();

	@Override
	public String getName();

	@Override
	public boolean hasEditor();

	/**
	 * indicator flag for if the children of this layer should be displayed in an
	 * non-alphanumeric order
	 *
	 * @return
	 */
	@Override
	public boolean hasOrderedChildren();

	@Override
	public void paint(MWC.GUI.CanvasType dest);

	/**
	 * remove this element from this layer
	 *
	 * @param point
	 */
	@Override
	public void removeElement(Editable point);

	public void setName(String val);

	@Override
	public void setVisible(boolean val);

}
