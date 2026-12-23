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

package MWC.GUI.VPF;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Arrays;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.bbn.openmap.LatLonPoint;
import com.bbn.openmap.layer.vpf.LibrarySelectionTable;
import com.bbn.openmap.layer.vpf.VPFFeatureGraphicWarehouse;

import MWC.Algorithms.Projections.FlatProjection;
import MWC.GUI.Canvas.MockCanvasType;
import MWC.GenericData.WorldArea;
import MWC.GenericData.WorldLocation;

/**
 * a feature type with no data mustn't stop the others from being drawn
 */
public class CoverageLayerTest {

	/**
	 * fails as OpenMap does: it gives up at the first feature it has no data for
	 */
	private static class PartialData extends LibrarySelectionTable {
		private final List<String> _drawn = new ArrayList<>();

		@Override
		public void drawFeatures(final int scale, final int width, final int height, final String coverage,
				final VPFFeatureGraphicWarehouse warehouse, final LatLonPoint ll1, final LatLonPoint ll2) {
			for (final Object feature : warehouse.getFeatures()) {
				if (feature.equals("sheda")) {
					throw new NullPointerException("no such table");
				} else if (feature.equals("coastl")) {
					throw new ArrayIndexOutOfBoundsException("6 >= 0");
				}
				_drawn.add((String) feature);
			}
		}

		@Override
		public String getDescription(final String coverage) {
			return coverage;
		}
	}

	@Test
	public void otherFeaturesStillDrawn() {
		final PartialData data = new PartialData();
		final CoverageLayer layer = new CoverageLayer(data, new DebriefFeatureWarehouse(), "trans");
		layer.setVisible(true);
		for (final String type : new String[] { "roadl", "coastl", "sheda", "lakea", "hidden" }) {
			final FeaturePainter painter = new FeaturePainter(type, type);
			painter.setVisible(!type.equals("hidden"));
			layer.add(painter);
		}

		final FlatProjection projection = new FlatProjection();
		projection.setScreenArea(new java.awt.Dimension(200, 200));
		projection.setDataArea(new WorldArea(new WorldLocation(51, -5, 0), new WorldLocation(50, -4, 0)));
		final MockCanvasType canvas = new MockCanvasType() {
			@Override
			public MWC.Algorithms.PlainProjection getProjection() {
				return projection;
			}
		};

		layer.paint(canvas);
		assertEquals(Arrays.asList("lakea", "roadl"), data._drawn);

		// and again, on the next repaint
		layer.paint(canvas);
		assertEquals(4, data._drawn.size());
	}
}
