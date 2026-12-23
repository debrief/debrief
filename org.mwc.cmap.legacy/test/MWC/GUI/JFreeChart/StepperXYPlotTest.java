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

package MWC.GUI.JFreeChart;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.BasicStroke;
import java.awt.Graphics2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.lang.reflect.Proxy;
import java.util.Date;

import org.jfree.chart.ChartRenderingInfo;
import org.jfree.chart.axis.NumberAxis;
import org.jfree.data.time.FixedMillisecond;
import org.jfree.data.time.TimeSeries;
import org.jfree.data.time.TimeSeriesCollection;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import MWC.GUI.ToolParent;
import MWC.GenericData.Duration;
import MWC.GenericData.HiResDate;

/**
 * the period and line width of a time-variable plot
 */
public class StepperXYPlotTest {

	private static final long MINUTE = 60000L;
	private static final long HOUR = 60 * MINUTE;
	private static final long START = 818744400000L;

	private StepperXYPlot _plot;
	private NewFormattedJFreeChart _chart;

	@BeforeEach
	public void setUp() {
		// the chart keeps its label format in the application's properties
		NewFormattedJFreeChart.initialise((ToolParent) Proxy.newProxyInstance(getClass().getClassLoader(),
				new Class<?>[] { ToolParent.class }, (proxy, method, args) -> null));

		final TimeSeriesCollection data = new TimeSeriesCollection();
		for (final String name : new String[] { "NELSON", "COLLINGWOOD" }) {
			final TimeSeries series = new TimeSeries(name);
			for (int i = 0; i <= 6; i++) {
				series.add(new FixedMillisecond(START + i * HOUR), i);
			}
			data.addSeries(series);
		}

		final ColourStandardXYItemRenderer renderer = new ColourStandardXYItemRenderer(null, null, null);
		_plot = new StepperXYPlot(data, new RelativeDateAxis(), new NumberAxis("Speed"), null, renderer);
		renderer.setPlot(_plot);
		// as the XY Plot view does
		renderer.setStroke(new BasicStroke(3));
		_chart = new NewFormattedJFreeChart("Speed", null, _plot, true, null, null);
		draw();
	}

	private void draw() {
		final BufferedImage image = new BufferedImage(600, 300, BufferedImage.TYPE_INT_RGB);
		final Graphics2D g2 = image.createGraphics();
		_chart.draw(g2, new Rectangle2D.Double(0, 0, 600, 300), new ChartRenderingInfo());
		g2.dispose();
	}

	/**
	 * go to a time, and draw the plot once
	 */
	private void goTo(final long millis) {
		_plot.newTime(null, new HiResDate(new Date(millis)), null);
		draw();
	}

	private long lower() {
		return (long) _plot.getDomainAxis().getLowerBound();
	}

	private long upper() {
		return (long) _plot.getDomainAxis().getUpperBound();
	}

	@Test
	public void growingPlotEndsAtTheCurrentTime() {
		final long start = lower();
		_plot.setGrowWithTime(true);

		goTo(START + HOUR);
		assertEquals(START + HOUR, upper(), "after one step");
		goTo(START + 2 * HOUR);
		assertEquals(START + 2 * HOUR, upper(), "after another step");
		assertEquals(start, lower(), "the start doesn't move");
	}

	@Test
	public void periodIsRightWhileDrawing() {
		// not only once the drawing has finished
		final long[] drawn = new long[1];
		_plot.setRenderer(new ColourStandardXYItemRenderer(null, null, _plot) {
			private static final long serialVersionUID = 1L;

			@Override
			public java.awt.Paint getItemPaint(final int row, final int column) {
				drawn[0] = upper();
				return java.awt.Color.RED;
			}
		});
		_plot.setGrowWithTime(true);

		goTo(START + 2 * HOUR);
		assertEquals(START + 2 * HOUR, drawn[0]);
	}

	@Test
	public void centringNeedsAFixedDuration() {
		_plot.setGrowWithTime(true);
		_chart.setCentreWindow(true);

		// this used to fail, and the plot stayed blank
		goTo(START + HOUR);
		assertEquals(START + HOUR, upper(), "grows as usual");

		_chart.setFixedDuration(new Duration(2, Duration.HOURS));
		_chart.setDisplayFixedDuration(true);
		goTo(START + 3 * HOUR);
		assertEquals(START + 2 * HOUR, lower(), "centred, start");
		assertEquals(START + 4 * HOUR, upper(), "centred, end");

		_chart.setCentreWindow(false);
		goTo(START + 3 * HOUR);
		assertEquals(START + HOUR, lower(), "not centred, start");
		assertEquals(START + 3 * HOUR, upper(), "not centred, end");
	}

	@Test
	public void timeBeforeTheZoomedPeriodStillDraws() {
		_plot.setGrowWithTime(true);
		_plot.getDomainAxis().setRange(START + 3 * HOUR, START + 4 * HOUR);

		goTo(START + HOUR);
		assertTrue(lower() < upper());
	}

	@Test
	public void allDataReturnsWhenGrowingStops() {
		_plot.setGrowWithTime(true);
		goTo(START + HOUR);
		_plot.setGrowWithTime(false);
		draw();
		assertTrue(upper() >= START + 6 * HOUR);
	}

	@Test
	public void lineWidthAppliesToEveryLine() {
		_chart.setDataLineWidth(5);

		for (int i = 0; i < 2; i++) {
			final BasicStroke stroke = (BasicStroke) _plot.getRenderer().getItemStroke(i, 0);
			assertEquals(5, stroke.getLineWidth(), "line " + i);
		}
	}
}
