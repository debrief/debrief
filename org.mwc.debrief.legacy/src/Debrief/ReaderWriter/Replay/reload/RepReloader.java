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
package Debrief.ReaderWriter.Replay.reload;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import Debrief.ReaderWriter.Replay.ImportReplay;
import Debrief.ReaderWriter.Replay.reload.SourceLink.Kind;
import Debrief.Wrappers.FixWrapper;
import Debrief.Wrappers.SensorContactWrapper;
import Debrief.Wrappers.SensorWrapper;
import Debrief.Wrappers.TMAContactWrapper;
import Debrief.Wrappers.TMAWrapper;
import Debrief.Wrappers.TacticalDataWrapper;
import Debrief.Wrappers.TrackWrapper;
import Debrief.Wrappers.DynamicTrackShapes.DynamicTrackShapeSetWrapper;
import Debrief.Wrappers.Extensions.PlatformStates;
import Debrief.Wrappers.Extensions.PlatformStates.StateKey;
import Debrief.Wrappers.Track.TrackSegment;
import MWC.GUI.Editable;
import MWC.GUI.Layer;
import MWC.GUI.Layers;
import MWC.GenericData.HiResDate;
import MWC.GenericData.WorldDistance;
import MWC.TacticalData.NarrativeEntry;
import MWC.Utilities.ReaderWriter.ImportProblems;
import MWC.Utilities.ReaderWriter.PlainImporter;
import MWC.Utilities.ReaderWriter.PlainImporter.MonitorProvider;

/**
 * loads a REP file again into the plot it was first loaded into, keeping how
 * things look (#1793). It works in three steps: read the file into a scratch copy,
 * plan the changes, then apply them. The plot isn't touched until the plan is
 * complete, so a file that can't be reloaded leaves it as it was.
 *
 * Applying keeps the existing tracks and sensors, and swaps their data, so the
 * tote, XY plots and formatting carry on working.
 */
public final class RepReloader {

	/** why a file can't be reloaded. Nothing in the plot has changed */
	public static final class ReloadException extends Exception {
		private static final long serialVersionUID = 1L;

		public ReloadException(final String message) {
			super(message);
		}
	}

	/** the file, as read into a scratch copy of the plot */
	public static final class Scratch {
		private final Layers _layers;
		/** stand-in tracks, so that sensors and solutions find a host, and who they stand for */
		private final Map<TrackWrapper, TrackWrapper> _standIns;
		/** sensors, before they're given to a track */
		private final List<SensorWrapper> _sensors;
		private final ImportProblems _problems;

		private Scratch(final Layers layers, final Map<TrackWrapper, TrackWrapper> standIns,
				final List<SensorWrapper> sensors, final ImportProblems problems) {
			_layers = layers;
			_standIns = standIns;
			_sensors = sensors;
			_problems = problems;
		}

		/** lines that were skipped, as on import */
		public ImportProblems getProblems() {
			return _problems;
		}

		/** whether the file gave anything at all */
		private boolean hasData() {
			if (!_sensors.isEmpty()) {
				return true;
			}
			for (final Layer layer : topLayers(_layers)) {
				if (!_standIns.containsKey(layer)) {
					return true;
				}
				final TrackWrapper standIn = (TrackWrapper) layer;
				if (standIn.numFixes() > 0 || standIn.getSolutions().size() > 0
						|| standIn.getDynamicShapes().size() > 0 || PlatformStates.of(standIn).hasReadings()) {
					return true;
				}
			}
			return false;
		}
	}

	/** the changes a reload will make */
	public static final class ReloadPlan {
		private final RepSource _source;
		private final Layers _plot;
		private final ImportProblems _problems;
		private final List<Runnable> _steps = new ArrayList<>();
		private final List<String> _removed = new ArrayList<>();
		private final List<SourceLink> _links = new ArrayList<>();
		private boolean _applied;

		private ReloadPlan(final RepSource source, final Layers plot, final ImportProblems problems) {
			_source = source;
			_plot = plot;
			_problems = problems;
		}

		/**
		 * make the changes, firing one event at the end. Call it on the UI thread
		 */
		public void apply() {
			if (_applied) {
				throw new IllegalStateException("A reload can only be applied once");
			}
			_applied = true;
			_plot.suspendFiringExtended(true);
			try {
				for (final Runnable step : _steps) {
					step.run();
				}
				_source.setLinks(_links);
			} finally {
				_plot.suspendFiringExtended(false);
			}
			_plot.fireExtended();
		}

		/** lines that were skipped, and data that found no home */
		public ImportProblems getProblems() {
			return _problems;
		}

		/** the items that are no longer in the file, so are taken out of the plot */
		public List<String> getRemoved() {
			return Collections.unmodifiableList(_removed);
		}

		public RepSource getSource() {
			return _source;
		}

		private void link(final Kind kind, final Editable item, final Layer host, final String name,
				final String hostName) {
			_links.add(new SourceLink(kind, item, host, name, hostName, null));
		}

		private void step(final Runnable step) {
			_steps.add(step);
		}
	}

	/** when the plot holds the same track name, the file is matched in this case */
	static String lower(final String name) {
		return name == null ? "" : name.toLowerCase(Locale.ROOT);
	}

	static boolean contains(final Layer layer, final Editable item) {
		final Enumeration<Editable> items = layer.elements();
		while (items.hasMoreElements()) {
			if (items.nextElement() == item) {
				return true;
			}
		}
		return false;
	}

	/** whether this item is still in the plot, or the user has deleted it */
	static boolean isPresent(final Layers layers, final SourceLink link) {
		switch (link.getKind()) {
		case TRACK:
		case LAYER:
			return topLayers(layers).contains(link.getItem());
		case SENSOR:
			return isTrackPresent(layers, link) && contains(((TrackWrapper) link.getHost()).getSensors(), link.getItem());
		case SOLUTION:
			return isTrackPresent(layers, link)
					&& contains(((TrackWrapper) link.getHost()).getSolutions(), link.getItem());
		case SHAPES:
			return isTrackPresent(layers, link)
					&& contains(((TrackWrapper) link.getHost()).getDynamicShapes(), link.getItem());
		case STATES:
			return isTrackPresent(layers, link);
		case ELEMENT:
			return topLayers(layers).contains(link.getHost()) && contains(link.getHost(), link.getItem());
		default:
			return false;
		}
	}

	private static boolean isTrackPresent(final Layers layers, final SourceLink link) {
		return topLayers(layers).contains(link.getHost());
	}

	/** the top-level layers, as a set that compares them by identity */
	static Set<Layer> topLayers(final Layers layers) {
		final Set<Layer> res = LoadRecorder.identitySet();
		final Enumeration<Editable> items = layers.elements();
		while (items.hasMoreElements()) {
			res.add((Layer) items.nextElement());
		}
		return res;
	}

	/** the top-level layers in order */
	private static List<Layer> layerList(final Layers layers) {
		final List<Layer> res = new ArrayList<>();
		final Enumeration<Editable> items = layers.elements();
		while (items.hasMoreElements()) {
			res.add((Layer) items.nextElement());
		}
		return res;
	}

	/**
	 * read the file into a scratch copy of the plot. The plot isn't changed
	 *
	 * @param source   the file
	 * @param plot     the plot it was loaded into
	 * @param provider progress display, or null
	 * @throws ReloadException if the file is missing or can't be read
	 */
	public static Scratch read(final RepSource source, final Layers plot, final MonitorProvider provider)
			throws ReloadException {
		final File file = new File(source.getPath());
		if (!file.isFile()) {
			throw new ReloadException("Can't find " + source.getPath());
		}

		// stand-ins for the tracks this file didn't create, so its sensors,
		// solutions and state values find their host
		final Layers scratch = new Layers();
		final Map<TrackWrapper, TrackWrapper> standIns = new IdentityHashMap<>();
		final Set<String> ownTracks = new java.util.HashSet<>();
		for (final SourceLink link : source.getLinks()) {
			if (link.getKind() == Kind.TRACK) {
				ownTracks.add(lower(link.getNameInFile()));
			}
		}
		for (final Layer layer : layerList(plot)) {
			if (layer instanceof TrackWrapper && !source.holds(layer)) {
				addStandIn(scratch, standIns, layer.getName(), (TrackWrapper) layer, ownTracks);
			}
		}
		for (final SourceLink link : source.getLinks()) {
			if (link.getHost() instanceof TrackWrapper && link.getHostNameInFile() != null) {
				addStandIn(scratch, standIns, link.getHostNameInFile(), (TrackWrapper) link.getHost(), ownTracks);
			}
		}

		// read it without asking anything, and without showing anything
		final ImportReplay importer = new ImportReplay(runnable -> {
			// problems are reported by the caller
		});
		importer.setLayers(scratch);
		importer.setFixedImportSettings(source.getAnswers());
		importer.clearPendingSensorList();
		try (InputStream is = new FileInputStream(file)) {
			importer.importThis(file.getPath(), is, provider == null ? new SilentProvider() : provider);
		} catch (final IOException | PlainImporter.ImportException e) {
			throw new ReloadException("Couldn't read " + source.getFileName()
					+ (e.getMessage() == null ? "" : ": " + e.getMessage()));
		} catch (final RuntimeException e) {
			MWC.Utilities.Errors.Trace.trace(e, "Reloading " + source.getPath());
			throw new ReloadException("Couldn't read " + source.getFileName() + ": " + e);
		}

		final Scratch res = new Scratch(scratch, standIns, new ArrayList<>(importer.getPendingSensors()),
				importer.getImportProblems());
		if (!res.hasData()) {
			throw new ReloadException(source.getFileName() + " holds no data that Debrief can read");
		}
		return res;
	}

	private static void addStandIn(final Layers scratch, final Map<TrackWrapper, TrackWrapper> standIns,
			final String name, final TrackWrapper forTrack, final Set<String> ownTracks) {
		if (name == null || ownTracks.contains(lower(name)) || scratch.findLayer(name) != null) {
			return;
		}
		final TrackWrapper standIn = new TrackWrapper();
		standIn.setName(name);
		scratch.addThisLayer(standIn);
		standIns.put(standIn, forTrack);
	}

	/** no progress display */
	private static final class SilentProvider implements MonitorProvider {
		@Override
		public void done() {
			// nothing to show
		}

		@Override
		public void init(final String fileName, final int length) {
			// nothing to show
		}

		@Override
		public void progress(final int progress) {
			// nothing to show
		}
	}

	/**
	 * read the file, plan the changes and make them. For tests, and the caller that
	 * is already on the UI thread
	 */
	public static ReloadPlan reload(final RepSource source, final Layers plot, final RepSourceRegistry registry)
			throws ReloadException {
		final ReloadPlan plan = plan(source, read(source, plot, null), plot, registry);
		plan.apply();
		return plan;
	}

	/**
	 * work out the changes, without making them
	 *
	 * @throws ReloadException if the reload would mix this file's positions with
	 *                         another's
	 */
	public static ReloadPlan plan(final RepSource source, final Scratch scratch, final Layers plot,
			final RepSourceRegistry registry) throws ReloadException {
		final ReloadPlan plan = new ReloadPlan(source, plot, scratch.getProblems());
		checkRefusals(source, scratch, registry);

		// the plot's tracks, by the names this file uses for them
		final Map<String, TrackWrapper> hosts = new HashMap<>();
		for (final Map.Entry<TrackWrapper, TrackWrapper> entry : scratch._standIns.entrySet()) {
			hosts.put(lower(entry.getKey().getName()), entry.getValue());
		}

		// tracks the file holds, in order
		final Map<String, TrackWrapper> fileTracks = new LinkedHashMap<>();
		final Map<String, Layer> fileLayers = new LinkedHashMap<>();
		for (final Layer layer : layerList(scratch._layers)) {
			if (scratch._standIns.containsKey(layer)) {
				continue;
			}
			if (layer instanceof TrackWrapper) {
				fileTracks.put(layer.getName(), (TrackWrapper) layer);
			} else {
				fileLayers.put(lower(layer.getName()), layer);
			}
		}

		// scratch tracks whose children and values are planned below, with the
		// plot track that will hold them
		final Map<TrackWrapper, TrackWrapper> childHosts = new IdentityHashMap<>(scratch._standIns);

		planTracks(source, plot, plan, hosts, fileTracks, childHosts);
		planChildren(source, plot, plan, hosts, childHosts, scratch);
		planStates(source, plot, plan, childHosts);
		planLayers(source, plot, plan, fileLayers);
		return plan;
	}

	private static void checkRefusals(final RepSource source, final Scratch scratch, final RepSourceRegistry registry)
			throws ReloadException {
		for (final Map.Entry<TrackWrapper, TrackWrapper> entry : scratch._standIns.entrySet()) {
			if (entry.getKey().numFixes() > 0) {
				throw new ReloadException(source.getFileName() + " holds positions for " + entry.getValue().getName()
						+ ", which also has positions from another file or from the plot. Debrief can't tell them apart, so it can't reload this file.");
			}
		}
		if (registry != null) {
			for (final SourceLink link : source.getLinks()) {
				if (link.getKind() == Kind.TRACK && registry.appendedByOther(source, (TrackWrapper) link.getItem())) {
					throw new ReloadException(((TrackWrapper) link.getItem()).getName()
							+ " also has positions from another file. Debrief can't tell them apart, so it can't reload "
							+ source.getFileName() + ".");
				}
			}
		}
	}

	private static void planTracks(final RepSource source, final Layers plot, final ReloadPlan plan,
			final Map<String, TrackWrapper> hosts, final Map<String, TrackWrapper> fileTracks,
			final Map<TrackWrapper, TrackWrapper> childHosts) {
		final Set<Layer> present = topLayers(plot);
		for (final SourceLink link : source.getLinks()) {
			if (link.getKind() != Kind.TRACK) {
				continue;
			}
			final TrackWrapper track = (TrackWrapper) link.getItem();
			final TrackWrapper fromFile = fileTracks.remove(link.getNameInFile());
			if (fromFile == null) {
				if (present.contains(track)) {
					plan.step(() -> plot.removeThisLayer(track));
					plan._removed.add("Track " + track.getName());
				}
			} else if (present.contains(track)) {
				hosts.put(lower(link.getNameInFile()), track);
				childHosts.put(fromFile, track);
				plan.step(() -> replaceTrack(track, fromFile));
				plan.link(Kind.TRACK, track, null, link.getNameInFile(), null);
			} else {
				// the user deleted it. The file still holds it, so it comes back
				fileTracks.put(link.getNameInFile(), fromFile);
			}
		}

		// tracks that are new, or that come back
		for (final Map.Entry<String, TrackWrapper> entry : fileTracks.entrySet()) {
			final TrackWrapper track = entry.getValue();
			hosts.put(lower(entry.getKey()), track);
			plan.step(() -> plot.addThisLayer(track));
			plan.link(Kind.TRACK, track, null, entry.getKey(), null);
			// its solutions and shapes come with it
			for (final Editable item : Collections.list(track.getSolutions().elements())) {
				plan.link(Kind.SOLUTION, item, track, item.getName(), entry.getKey());
			}
			for (final Editable item : Collections.list(track.getDynamicShapes().elements())) {
				plan.link(Kind.SHAPES, item, track, item.getName(), entry.getKey());
			}
			final List<StateKey> keys = PlatformStates.of(track).keys();
			if (!keys.isEmpty()) {
				plan._links.add(new SourceLink(Kind.STATES, track, track, entry.getKey(), entry.getKey(), keys));
			}
		}
	}

	/** swap a track's positions for the file's, keeping how they look */
	private static void replaceTrack(final TrackWrapper track, final TrackWrapper fromFile) {
		final Map<Long, FixWrapper> oldFixes = new HashMap<>();
		final Enumeration<Editable> fixes = track.getPositionIterator();
		while (fixes.hasMoreElements()) {
			final FixWrapper fix = (FixWrapper) fixes.nextElement();
			oldFixes.put(fix.getDateTimeGroup().getMicros(), fix);
		}
		final List<Editable> oldSegments = Collections.list(track.getSegments().elements());
		track.replacePositions(fromFile);

		// if the legs are the same, they keep their names and looks
		final List<Editable> newSegments = Collections.list(track.getSegments().elements());
		if (oldSegments.size() == newSegments.size()) {
			for (int i = 0; i < oldSegments.size(); i++) {
				final TrackSegment old = (TrackSegment) oldSegments.get(i);
				final TrackSegment segment = (TrackSegment) newSegments.get(i);
				segment.setName(old.getName());
				segment.setVisible(old.getVisible());
				segment.setLineStyle(old.getLineStyle());
			}
		}

		// new positions follow the track's intervals, if the user has set them
		final HiResDate labels = track.getLabelFrequency();
		if (labels != null && labels.getMicros() != 0) {
			track.setLabelFrequency(labels);
		}
		final HiResDate symbols = track.getSymbolFrequency();
		if (symbols != null && symbols.getMicros() != 0) {
			track.setSymbolFrequency(symbols);
		}
		final HiResDate arrows = track.getArrowFrequency();
		if (arrows != null && arrows.getMicros() != 0) {
			track.setArrowFrequency(arrows);
		}

		// positions at the same time look as they did
		final Enumeration<Editable> newFixes = track.getPositionIterator();
		while (newFixes.hasMoreElements()) {
			final FixWrapper fix = (FixWrapper) newFixes.nextElement();
			final FixWrapper old = oldFixes.get(fix.getDateTimeGroup().getMicros());
			if (old != null) {
				FormatCopier.copyFix(old, fix);
			}
		}
	}

	/** a sensor, solution or set of shapes from the file, and the plot track for it */
	private static final class FileChild {
		final Editable item;
		final TrackWrapper host;

		FileChild(final Editable item, final TrackWrapper host) {
			this.item = item;
			this.host = host;
		}
	}

	private static void planChildren(final RepSource source, final Layers plot, final ReloadPlan plan,
			final Map<String, TrackWrapper> hosts, final Map<TrackWrapper, TrackWrapper> childHosts,
			final Scratch scratch) {
		final Map<String, FileChild> solutions = childrenInFile(childHosts, Kind.SOLUTION);
		final Map<String, FileChild> shapes = childrenInFile(childHosts, Kind.SHAPES);
		final Map<String, FileChild> sensors = sensorsInFile(plot, plan, hosts, childHosts, scratch);

		for (final SourceLink link : source.getLinks()) {
			final Map<String, FileChild> fromFile;
			switch (link.getKind()) {
			case SENSOR:
				fromFile = sensors;
				break;
			case SOLUTION:
				fromFile = solutions;
				break;
			case SHAPES:
				fromFile = shapes;
				break;
			default:
				continue;
			}
			planChild(source, plot, plan, link, fromFile);
		}

		addChildren(plan, sensors, Kind.SENSOR);
		addChildren(plan, solutions, Kind.SOLUTION);
		addChildren(plan, shapes, Kind.SHAPES);
	}

	/** the TMA solutions or dynamic shapes in the file, by track and name */
	private static Map<String, FileChild> childrenInFile(final Map<TrackWrapper, TrackWrapper> childHosts,
			final Kind kind) {
		final Map<String, FileChild> children = new LinkedHashMap<>();
		for (final Map.Entry<TrackWrapper, TrackWrapper> entry : childHosts.entrySet()) {
			final TrackWrapper fromFile = entry.getKey();
			for (final Editable item : Collections.list(childList(fromFile, kind).elements())) {
				children.put(RepSource.sensorKey(fromFile.getName(), item.getName()),
						new FileChild(item, entry.getValue()));
			}
		}
		return children;
	}

	/** the sensors in the file, by track and name, with the plot track each goes on */
	private static Map<String, FileChild> sensorsInFile(final Layers plot, final ReloadPlan plan,
			final Map<String, TrackWrapper> hosts, final Map<TrackWrapper, TrackWrapper> childHosts,
			final Scratch scratch) {
		final Map<String, FileChild> sensors = new LinkedHashMap<>();
		for (final SensorWrapper sensor : scratch._sensors) {
			final String trackName = sensor.getTrackName();
			final TrackWrapper host = sensorHost(plot, hosts, childHosts, sensor);
			if (host == null) {
				plan._problems.add("Sensor " + sensor.getName() + " not loaded: track \"" + trackName
						+ "\" isn't in the plot.");
			} else {
				sensors.put(RepSource.sensorKey(trackName, sensor.getName()), new FileChild(sensor, host));
			}
		}
		return sensors;
	}

	/** the plot track a sensor from the file goes on, or null if there isn't one */
	private static TrackWrapper sensorHost(final Layers plot, final Map<String, TrackWrapper> hosts,
			final Map<TrackWrapper, TrackWrapper> childHosts, final SensorWrapper sensor) {
		final TrackWrapper fileHost = sensor.getHost();
		if (fileHost != null) {
			final TrackWrapper host = childHosts.get(fileHost);
			if (host != null) {
				return host;
			}
			// on a track that's new in the file
			final TrackWrapper newTrack = hosts.get(lower(fileHost.getName()));
			if (newTrack != null) {
				return newTrack;
			}
		}
		final TrackWrapper host = hosts.get(lower(sensor.getTrackName()));
		if (host != null) {
			return host;
		}
		final Layer named = plot.findLayer(sensor.getTrackName());
		return named instanceof TrackWrapper ? (TrackWrapper) named : null;
	}

	/** replace, remove or restore one sensor, solution or shapes item the file loaded before */
	private static void planChild(final RepSource source, final Layers plot, final ReloadPlan plan,
			final SourceLink link, final Map<String, FileChild> fromFile) {
		final String key = RepSource.sensorKey(link.getHostNameInFile(), link.getNameInFile());
		final FileChild match = fromFile.remove(key);
		final TrackWrapper host = (TrackWrapper) link.getHost();
		final boolean present = isPresent(plot, link);
		if (match == null) {
			if (present) {
				plan.step(() -> host.removeElement(link.getItem()));
				plan._removed.add(describe(link.getKind()) + link.getItem().getName() + " on " + host.getName());
			}
		} else if (present) {
			final Editable item = link.getItem();
			final WorldDistance range = source.getSensorRange(link.getHostNameInFile(), link.getNameInFile());
			plan.step(() -> replaceChild(item, match.item, range));
			plan.link(link.getKind(), item, host, link.getNameInFile(), link.getHostNameInFile());
		} else {
			// deleted by hand, so it comes back
			fromFile.put(key, match);
		}
	}

	private static String describe(final Kind kind) {
		switch (kind) {
		case SENSOR:
			return "Sensor ";
		case SOLUTION:
			return "TMA solution ";
		default:
			return "Dynamic shapes ";
		}
	}

	private static void addChildren(final ReloadPlan plan, final Map<String, FileChild> children, final Kind kind) {
		for (final Map.Entry<String, FileChild> entry : children.entrySet()) {
			final FileChild child = entry.getValue();
			final String hostName = entry.getKey().substring(0, entry.getKey().indexOf('\u0000'));
			final String name = child.item.getName();
			// a track that is new in the file already holds its solutions and shapes
			if (kind != Kind.SENSOR && contains(childList(child.host, kind), child.item)) {
				continue;
			}
			plan.step(() -> child.host.add(child.item));
			final String nameInFile = kind == Kind.SENSOR ? ((SensorWrapper) child.item).getTrackName() : hostName;
			plan.link(kind, child.item, child.host, name, nameInFile);
		}
	}

	private static Layer childList(final TrackWrapper track, final Kind kind) {
		return kind == Kind.SOLUTION ? track.getSolutions() : track.getDynamicShapes();
	}

	/** swap a sensor's, solution's or shape set's contents for the file's */
	private static void replaceChild(final Editable item, final Editable fromFile, final WorldDistance range) {
		if (item instanceof TacticalDataWrapper) {
			((TacticalDataWrapper) item).replaceItems((TacticalDataWrapper) fromFile);
			if (item instanceof TMAWrapper) {
				for (final Editable cut : Collections.list(((TMAWrapper) item).elements())) {
					((TMAContactWrapper) cut).setTMATrack((TMAWrapper) item);
				}
			}
			if (range != null && item instanceof SensorWrapper) {
				for (final Editable cut : Collections.list(((SensorWrapper) item).elements())) {
					final SensorContactWrapper contact = (SensorContactWrapper) cut;
					if (contact.getRange() == null) {
						contact.setRange(new WorldDistance(range));
					}
				}
			}
		} else if (item instanceof DynamicTrackShapeSetWrapper) {
			final DynamicTrackShapeSetWrapper shapes = (DynamicTrackShapeSetWrapper) item;
			final List<Editable> contents = Collections.list(fromFile instanceof Layer ? ((Layer) fromFile).elements()
					: Collections.emptyEnumeration());
			shapes.removeAllElements();
			contents.forEach(shapes::add);
		}
	}

	private static void planStates(final RepSource source, final Layers plot, final ReloadPlan plan,
			final Map<TrackWrapper, TrackWrapper> childHosts) {
		// the values this file gave each track last time
		final Map<TrackWrapper, List<StateKey>> oldKeys = new IdentityHashMap<>();
		for (final SourceLink link : source.getLinks()) {
			if (link.getKind() == Kind.STATES && isPresent(plot, link)) {
				oldKeys.computeIfAbsent((TrackWrapper) link.getHost(), k -> new ArrayList<>()).addAll(link.getStateKeys());
			}
		}
		final Map<TrackWrapper, TrackWrapper> fileValues = new IdentityHashMap<>();
		for (final Map.Entry<TrackWrapper, TrackWrapper> entry : childHosts.entrySet()) {
			fileValues.put(entry.getValue(), entry.getKey());
			oldKeys.putIfAbsent(entry.getValue(), new ArrayList<>());
		}
		for (final Map.Entry<TrackWrapper, List<StateKey>> entry : oldKeys.entrySet()) {
			final TrackWrapper track = entry.getKey();
			final TrackWrapper fromFile = fileValues.get(track);
			final List<StateKey> newKeys = fromFile == null ? Collections.emptyList()
					: PlatformStates.of(fromFile).keys();
			if (entry.getValue().isEmpty() && newKeys.isEmpty()) {
				continue;
			}
			final List<StateKey> old = entry.getValue();
			plan.step(() -> {
				final PlatformStates values = PlatformStates.of(track);
				old.forEach(values::remove);
				if (fromFile != null) {
					PlatformStates.of(fromFile).copyInto(values);
				}
			});
			if (!newKeys.isEmpty()) {
				plan._links.add(new SourceLink(Kind.STATES, track, track, track.getName(), track.getName(), newKeys));
			}
		}
	}

	/**
	 * what an annotation is matched by: its type and name. Narrative entries all
	 * share one key, since they're replaced, not matched
	 */
	private static String annotationKey(final Editable item) {
		if (item instanceof NarrativeEntry) {
			return NarrativeEntry.class.getName();
		}
		return item.getClass().getName() + "\u0000" + item.getName();
	}

	/** the plot layers a file put things in before, with what it put there */
	private static final class OldLayers {
		final Map<Layer, List<Editable>> items = new LinkedHashMap<>();
		final Map<Layer, String> names = new IdentityHashMap<>();
		final Set<Layer> own = LoadRecorder.identitySet();

		OldLayers(final RepSource source, final Layers plot) {
			for (final SourceLink link : source.getLinks()) {
				if (link.getKind() == Kind.LAYER) {
					final Layer layer = (Layer) link.getItem();
					own.add(layer);
					names.put(layer, link.getNameInFile());
					items.computeIfAbsent(layer, k -> new ArrayList<>());
				} else if (link.getKind() == Kind.ELEMENT) {
					names.putIfAbsent(link.getHost(), link.getHostNameInFile());
					final List<Editable> list = items.computeIfAbsent(link.getHost(), k -> new ArrayList<>());
					if (isPresent(plot, link)) {
						list.add(link.getItem());
					}
				}
			}
		}
	}

	private static void planLayers(final RepSource source, final Layers plot, final ReloadPlan plan,
			final Map<String, Layer> fileLayers) {
		final Set<Layer> present = topLayers(plot);
		final OldLayers old = new OldLayers(source, plot);
		for (final Map.Entry<Layer, List<Editable>> entry : old.items.entrySet()) {
			planOldLayer(plot, plan, fileLayers, present, old, entry.getKey(), entry.getValue());
		}

		// layers that are new in the file
		for (final Layer fromFile : fileLayers.values()) {
			planNewLayer(plot, plan, fromFile);
		}
	}

	/** reload a layer the file put things in before */
	private static void planOldLayer(final Layers plot, final ReloadPlan plan, final Map<String, Layer> fileLayers,
			final Set<Layer> present, final OldLayers old, final Layer layer, final List<Editable> oldItems) {
		final String name = old.names.get(layer);
		final Layer fromFile = fileLayers.remove(lower(name));
		if (!present.contains(layer)) {
			// the user deleted the layer. If the file still holds it, it comes back
			if (fromFile != null) {
				fileLayers.put(lower(name), fromFile);
			}
			return;
		}
		if (!LoadRecorder.holdsAnnotations(layer)) {
			// a layer we can't look inside: replace it whole
			plan.step(() -> plot.removeThisLayer(layer));
			if (fromFile == null) {
				plan._removed.add("Layer " + layer.getName());
			} else {
				fileLayers.put(lower(name), fromFile);
			}
			return;
		}
		final List<Editable> newItems = fromFile == null ? Collections.emptyList()
				: Collections.list(fromFile.elements());
		planElements(plan, layer, name, oldItems, newItems);

		if (!old.own.contains(layer)) {
			return;
		}
		if (fromFile != null) {
			plan.link(Kind.LAYER, layer, null, name, null);
		} else if (Collections.list(layer.elements()).size() == oldItems.size()) {
			// a layer the file made, now empty, goes too
			plan.step(() -> plot.removeThisLayer(layer));
			plan._removed.add("Layer " + layer.getName());
		}
	}

	/** add a layer that is new in the file, or its items to a plot layer of that name */
	private static void planNewLayer(final Layers plot, final ReloadPlan plan, final Layer fromFile) {
		final Layer existing = plot.findLayer(fromFile.getName());
		if (existing != null && !(existing instanceof TrackWrapper) && LoadRecorder.holdsAnnotations(existing)
				&& LoadRecorder.holdsAnnotations(fromFile)) {
			planElements(plan, existing, fromFile.getName(), Collections.emptyList(),
					Collections.list(fromFile.elements()));
			return;
		}
		plan.step(() -> plot.addThisLayer(fromFile));
		plan.link(Kind.LAYER, fromFile, null, fromFile.getName(), null);
		if (LoadRecorder.holdsAnnotations(fromFile)) {
			for (final Editable item : Collections.list(fromFile.elements())) {
				plan.link(Kind.ELEMENT, item, fromFile, item.getName(), fromFile.getName());
			}
		}
	}

	/**
	 * match a layer's items from the file to those it held, by type and name. Items
	 * whose names repeat are matched in order, if there are as many as before.
	 * Narrative entries aren't matched: the file's replace them
	 */
	private static void planElements(final ReloadPlan plan, final Layer layer, final String layerName,
			final List<Editable> oldItems, final List<Editable> newItems) {
		final Map<String, List<Editable>> olds = group(oldItems);
		final Map<String, List<Editable>> news = group(newItems);
		int narrativesLost = 0;
		for (final Map.Entry<String, List<Editable>> entry : olds.entrySet()) {
			final List<Editable> before = entry.getValue();
			final List<Editable> after = news.getOrDefault(entry.getKey(), Collections.emptyList());
			final boolean narrative = before.get(0) instanceof NarrativeEntry;
			if (!narrative && before.size() == after.size()) {
				for (int i = 0; i < before.size(); i++) {
					final Editable old = before.get(i);
					final Editable replacement = after.get(i);
					plan.step(() -> {
						FormatCopier.copyAnnotation(old, replacement);
						layer.removeElement(old);
						layer.add(replacement);
					});
				}
			} else {
				for (final Editable old : before) {
					plan.step(() -> layer.removeElement(old));
				}
				for (final Editable replacement : after) {
					plan.step(() -> layer.add(replacement));
				}
				if (narrative) {
					narrativesLost += Math.max(0, before.size() - after.size());
				} else if (after.isEmpty()) {
					for (final Editable old : before) {
						plan._removed.add(old.getName() + " in " + layer.getName());
					}
				}
			}
			for (final Editable replacement : after) {
				plan.link(Kind.ELEMENT, replacement, layer, replacement.getName(), layerName);
			}
			news.remove(entry.getKey());
		}
		if (narrativesLost > 0) {
			plan._removed.add(narrativesLost + " narrative entr" + (narrativesLost == 1 ? "y" : "ies") + " in "
					+ layer.getName());
		}
		for (final List<Editable> added : news.values()) {
			for (final Editable item : added) {
				plan.step(() -> layer.add(item));
				plan.link(Kind.ELEMENT, item, layer, item.getName(), layerName);
			}
		}
	}

	private static Map<String, List<Editable>> group(final List<Editable> items) {
		final Map<String, List<Editable>> res = new LinkedHashMap<>();
		for (final Editable item : items) {
			res.computeIfAbsent(annotationKey(item), k -> new ArrayList<>()).add(item);
		}
		return res;
	}

	private RepReloader() {
	}
}
