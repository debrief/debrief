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

package Debrief.ReaderWriter.XML;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Color;
import java.awt.Font;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.Enumeration;
import java.util.List;

import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;

import org.junit.jupiter.api.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

import Debrief.ReaderWriter.XML.dynamic.DynamicShapeLayerHandler;
import Debrief.Wrappers.CompositeTrackWrapper;
import Debrief.Wrappers.DynamicShapeLayer;
import Debrief.Wrappers.DynamicShapeWrapper;
import Debrief.Wrappers.FixWrapper;
import Debrief.Wrappers.LabelWrapper;
import Debrief.Wrappers.ShapeWrapper;
import Debrief.Wrappers.TMAContactWrapper;
import Debrief.Wrappers.TMAWrapper;
import Debrief.Wrappers.TrackWrapper;
import Debrief.Wrappers.Track.PlanningSegment;
import Debrief.Wrappers.Track.TrackSegment;
import MWC.GUI.BaseLayer;
import MWC.GUI.Editable;
import MWC.GUI.Layer;
import MWC.GUI.Layers;
import MWC.GUI.Properties.LocationPropertyEditor;
import MWC.GUI.Properties.TimeFrequencyPropertyEditor;
import MWC.GUI.Shapes.ArcShape;
import MWC.GUI.Shapes.CircleShape;
import MWC.GUI.Shapes.Symbols.SymbolScalePropertyEditor;
import MWC.GenericData.HiResDate;
import MWC.GenericData.WorldDistance;
import MWC.GenericData.WorldLocation;
import MWC.GenericData.WorldSpeed;
import MWC.TacticalData.Fix;
import MWC.TacticalData.NarrativeEntry;
import MWC.TacticalData.NarrativeWrapper;
import MWC.Utilities.ReaderWriter.XML.LayerHandlerExtension;
import MWC.Utilities.ReaderWriter.XML.MWCXMLReader;
import MWC.Utilities.ReaderWriter.XML.MWCXMLReaderWriter;

/**
 * Settings the user can change are still there after a plot is saved and
 * reopened.
 */
public class SavedSettingsTest {

	private static final long START = 1000000000L;
	private static final long MINUTE = 60000L;

	private static FixWrapper fixAt(final int minute) {
		return new FixWrapper(new Fix(new HiResDate(START + minute * MINUTE),
				new WorldLocation(50 + minute / 60d, 1, 0), 0, 5));
	}

	private static Editable first(final Layer layer) {
		final Enumeration<Editable> items = layer.elements();
		return items.nextElement();
	}

	private static List<LayerHandlerExtension> extensions(final Layers layers) {
		final LayerHandlerExtension dynamicShapes = new DynamicShapeLayerHandler();
		dynamicShapes.setLayers(layers);
		return List.of(dynamicShapes);
	}

	/** save these items as part of a plot, and reopen them */
	private static Layers saveAndReopen(final Layer... items) throws Exception {
		final Layers layers = new Layers();
		for (final Layer item : items) {
			layers.addThisLayer(item);
		}
		final Document doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().newDocument();
		final Element session = doc.createElement("session");
		DebriefLayersHandler.exportThis(layers, session, doc, extensions(layers));
		doc.appendChild(session.getFirstChild());
		final ByteArrayOutputStream file = new ByteArrayOutputStream();
		TransformerFactory.newInstance().newTransformer().transform(new DOMSource(doc), new StreamResult(file));

		final Layers reopened = new Layers();
		final DebriefLayersHandler handler = new DebriefLayersHandler(reopened);
		for (final LayerHandlerExtension extension : extensions(reopened)) {
			handler.addHandler((MWCXMLReader) extension);
		}
		new MWCXMLReaderWriter().importThis("test.dpf", new ByteArrayInputStream(file.toByteArray()), handler);
		return reopened;
	}

	private static TrackSegment segment(final String name, final int startMinute) {
		final TrackSegment res = new TrackSegment(TrackSegment.ABSOLUTE);
		res.addFixSilent(fixAt(startMinute));
		res.addFixSilent(fixAt(startMinute + 1));
		res.setName(name);
		return res;
	}

	@Test
	public void compositeTrack() throws Exception {
		final CompositeTrackWrapper track = new CompositeTrackWrapper(new HiResDate(START), new WorldLocation(50, 1, 0));
		track.setName("Plan");
		final PlanningSegment leg = new PlanningSegment("Leg 1", 45, new WorldSpeed(12, WorldSpeed.Kts),
				new WorldDistance(2, WorldDistance.NM));
		leg.setDepthSilent(new WorldDistance(40, WorldDistance.METRES));
		track.add(leg);
		track.setSymbolFrequency(new HiResDate(0, TimeFrequencyPropertyEditor._10_MINS));
		track.setLabelFrequency(new HiResDate(0, TimeFrequencyPropertyEditor.SHOW_ALL_FREQUENCY));
		track.setArrowFrequency(new HiResDate(0, TimeFrequencyPropertyEditor._30_MINS));
		((FixWrapper) leg.first()).setSymbolScale(SymbolScalePropertyEditor.HUGE);

		final CompositeTrackWrapper res = (CompositeTrackWrapper) saveAndReopen(track).findLayer("Plan");

		assertEquals(TimeFrequencyPropertyEditor._10_MINS, res.getSymbolFrequency().getMicros());
		assertEquals(TimeFrequencyPropertyEditor.SHOW_ALL_FREQUENCY, res.getLabelFrequency().getMicros());
		assertEquals(TimeFrequencyPropertyEditor._30_MINS, res.getArrowFrequency().getMicros());
		final PlanningSegment resLeg = (PlanningSegment) res.getSegments().first();
		assertEquals(40, resLeg.getDepth().getValueIn(WorldDistance.METRES), 0.001);
		assertEquals(40, ((FixWrapper) resLeg.first()).getLocation().getDepth(), 0.001);
		assertEquals(SymbolScalePropertyEditor.HUGE, ((FixWrapper) resLeg.first()).getSymbolScale());
		assertEquals(SymbolScalePropertyEditor.SMALL, ((FixWrapper) resLeg.last()).getSymbolScale());
	}

	@Test
	public void dynamicShapes() throws Exception {
		final DynamicShapeLayer layer = new DynamicShapeLayer();
		layer.setName("Moving");
		final DynamicShapeWrapper shape = new DynamicShapeWrapper("Area",
				new CircleShape(new WorldLocation(50, 1, 0), new WorldDistance(1, WorldDistance.NM)), Color.red,
				new HiResDate(START), "Moving");
		shape.setEndDTG(new HiResDate(START + MINUTE));
		shape.setVisible(false);
		shape.setLabelVisible(false);
		shape.setLabelColor(Color.green);
		shape.setLabelLocation(LocationPropertyEditor.TOP);
		layer.add(shape);

		final DynamicShapeWrapper res = (DynamicShapeWrapper) first(saveAndReopen(layer).findLayer("Moving"));

		assertEquals(START + MINUTE, res.getEndDTG().getDate().getTime());
		assertFalse(res.getVisible(), "still hidden");
		assertFalse(res.getLabelVisible(), "label still hidden");
		assertEquals(Color.green, res.getLabelColor());
		assertEquals(Color.red, res.getShape().getColor());
		assertEquals(LocationPropertyEditor.TOP, res.getLabelLocation().intValue());
	}

	@Test
	public void layerAndShapes() throws Exception {
		final BaseLayer layer = new BaseLayer();
		layer.setName("Drawing");
		layer.setBuffered(true);
		final ArcShape arc = new ArcShape(new WorldLocation(50, 1, 0), new WorldDistance(1, WorldDistance.NM), 10, 90,
				true, true);
		arc.setFilled(true);
		arc.setSemiTransparent(true);
		final ShapeWrapper shape = new ShapeWrapper("Arc", arc, Color.red, null);
		shape.setFont(new Font("Arial", Font.BOLD | Font.ITALIC, 14));
		layer.add(shape);
		final BaseLayer labels = new BaseLayer();
		labels.setName("Labels");
		final LabelWrapper label = new LabelWrapper("Wreck", new WorldLocation(50, 1, 0), Color.red);
		label.setEndDTG(new HiResDate(START));
		labels.add(label);

		final Layers reopened = saveAndReopen(layer, labels);

		final BaseLayer resLayer = (BaseLayer) reopened.findLayer("Drawing");
		assertTrue(resLayer.isBuffered(), "still buffered");
		assertFalse(((BaseLayer) reopened.findLayer("Labels")).isBuffered(), "still not buffered");
		final ShapeWrapper resShape = (ShapeWrapper) first(resLayer);
		assertTrue(((ArcShape) resShape.getShape()).getFilled(), "still filled");
		assertTrue(((ArcShape) resShape.getShape()).getSemiTransparent(), "still semi transparent");
		assertEquals(Font.BOLD | Font.ITALIC, resShape.getFont().getStyle());
		final LabelWrapper resLabel = (LabelWrapper) first(reopened.findLayer("Labels"));
		assertEquals(START, resLabel.getEndDTG().getDate().getTime());
	}

	/** each platform decides if it buffers Chart Features, but it can be turned off */
	@Test
	public void chartFeaturesBuffering() throws Exception {
		final BaseLayer platformDefault = new BaseLayer();
		platformDefault.setName(Layers.CHART_FEATURES);
		final BaseLayer chart = new BaseLayer();
		chart.setName(Layers.CHART_FEATURES);

		chart.setBuffered(true);
		assertEquals(platformDefault.isBuffered(),
				((BaseLayer) saveAndReopen(chart).findLayer(Layers.CHART_FEATURES)).isBuffered(), "not stored");

		chart.setBuffered(false);
		assertFalse(((BaseLayer) saveAndReopen(chart).findLayer(Layers.CHART_FEATURES)).isBuffered(), "still off");
	}

	@Test
	public void narrativeEntry() throws Exception {
		final NarrativeWrapper narrative = new NarrativeWrapper("Narratives");
		final NarrativeEntry hidden = new NarrativeEntry("Track", "Type", new HiResDate(START), "Hidden");
		hidden.setVisible(false);
		narrative.add(hidden);
		narrative.add(new NarrativeEntry("Track", "Type", new HiResDate(START + MINUTE), "Shown"));

		final Enumeration<Editable> res = saveAndReopen(narrative).findLayer("Narratives").elements();

		assertFalse(((NarrativeEntry) res.nextElement()).getVisible(), "still hidden");
		assertTrue(((NarrativeEntry) res.nextElement()).getVisible(), "still visible");
	}

	@Test
	public void track() throws Exception {
		final TrackWrapper track = new TrackWrapper();
		track.setName("Track");
		track.setColor(Color.blue);
		track.add(segment("a", 0));
		track.add(segment("b", 10));
		// (adding the legs changes their names)
		int ctr = 1;
		for (final Editable leg : track.getSegments().getData()) {
			((TrackSegment) leg).setName("Leg " + ctr++);
		}
		final FixWrapper fix = (FixWrapper) ((TrackSegment) track.getSegments().first()).first();
		fix.setSymbolScale(SymbolScalePropertyEditor.HUGE);
		track.setSnailSymbolSize(SymbolScalePropertyEditor.LARGE);
		track.getDynamicShapes().setVisible(false);
		track.getDynamicShapes().setLineThickness(2);
		track.getSensors().setLineThickness(3);
		track.getSolutions().setLineThickness(4);
		final TMAWrapper solutions = new TMAWrapper("Solution");
		final TMAContactWrapper contact = new TMAContactWrapper();
		contact.setDTG(new HiResDate(START));
		contact.buildSetOrigin(new WorldLocation(50, 1, 0));
		contact.setLabel("Contact");
		contact.setVectorVisible(true);
		solutions.add(contact);
		track.add(solutions);

		final TrackWrapper res = (TrackWrapper) saveAndReopen(track).findLayer("Track");

		ctr = 1;
		for (final Editable leg : res.getSegments().getData()) {
			assertEquals("Leg " + ctr++, ((TrackSegment) leg).getName());
		}
		final TrackSegment firstLeg = (TrackSegment) res.getSegments().first();
		assertEquals(SymbolScalePropertyEditor.HUGE, ((FixWrapper) firstLeg.first()).getSymbolScale());
		assertEquals(SymbolScalePropertyEditor.SMALL, ((FixWrapper) firstLeg.last()).getSymbolScale());
		assertEquals(SymbolScalePropertyEditor.LARGE, res.getSnailSymbolSize());
		assertFalse(res.getDynamicShapes().getVisible(), "folder still hidden");
		assertEquals(2, res.getDynamicShapes().getLineThickness());
		assertEquals(3, res.getSensors().getLineThickness());
		assertEquals(4, res.getSolutions().getLineThickness());
		final TMAContactWrapper resContact = (TMAContactWrapper) first((Layer) first(res.getSolutions()));
		assertTrue(resContact.getVectorVisible(), "vector still showing");
	}
}
