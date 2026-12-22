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

package MWC.GUI.Tools.Operations;

import static org.junit.jupiter.api.Assertions.*;

import MWC.GUI.BaseLayer;
import MWC.GUI.Chart.Painters.GridPainter;
import org.junit.jupiter.api.Test;

public class CloneUtilTest {

	/** Debrief Lite clones an item when it is copied and when it is pasted */
	@Test
	public void testCloneLayerKeepsItsItems() {
		final BaseLayer layer = new BaseLayer();
		layer.setName("layer");
		layer.add(new GridPainter());

		final BaseLayer clone = (BaseLayer) CloneUtil.cloneThis(layer);
		assertNotNull(clone, "layer was cloned");
		assertNotSame(layer, clone);
		assertEquals("layer", clone.getName());
		assertEquals(1, clone.size());
	}
}
