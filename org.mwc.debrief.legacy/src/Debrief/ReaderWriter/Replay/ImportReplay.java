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
package Debrief.ReaderWriter.Replay;

import java.awt.Color;
import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.text.ParseException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.StringTokenizer;
import java.util.Set;
import java.util.Vector;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.swing.SwingUtilities;

import Debrief.GUI.Frames.Application;
import Debrief.ReaderWriter.Replay.ImportReplay.ProvidesModeSelector.ImportSettings;
import Debrief.ReaderWriter.Replay.RepSettings.Setting;
import Debrief.Wrappers.CompositeTrackWrapper;
import Debrief.Wrappers.DynamicShapeLayer;
import Debrief.Wrappers.FixWrapper;
import Debrief.Wrappers.IDynamicShapeWrapper;
import Debrief.Wrappers.SensorContactWrapper;
import Debrief.Wrappers.SensorWrapper;
import Debrief.Wrappers.ShapeWrapper;
import Debrief.Wrappers.TMAContactWrapper;
import Debrief.Wrappers.TMAWrapper;
import Debrief.Wrappers.TrackWrapper;
import Debrief.Wrappers.DynamicTrackShapes.DynamicTrackShapeSetWrapper;
import Debrief.Wrappers.DynamicTrackShapes.DynamicTrackShapeWrapper;
import Debrief.Wrappers.Extensions.PlatformStates;
import Debrief.Wrappers.Extensions.PlatformStates.Reading;
import Debrief.Wrappers.Extensions.PlatformStates.StateKey;
import Debrief.Wrappers.Track.LightweightTrackWrapper;
import Debrief.Wrappers.Track.PlanningSegment;
import Debrief.Wrappers.Track.TrackSegment;
import MWC.GUI.BaseLayer;
import MWC.GUI.Editable;
import MWC.GUI.ExportLayerAsSingleItem;
import MWC.GUI.Layer;
import MWC.GUI.Layers;
import MWC.GUI.Layers.INewItemListener;
import MWC.GUI.PlainWrapper;
import MWC.GUI.Plottable;
import MWC.GUI.ToolParent;
import MWC.GUI.Properties.DebriefColors;
import MWC.GUI.Properties.LineStylePropertyEditor;
import MWC.GUI.Shapes.PlainShape;
import MWC.GUI.Shapes.Symbols.SymbolFactory;
import MWC.GenericData.HiResDate;
import MWC.GenericData.Watchable;
import MWC.TacticalData.NarrativeEntry;
import MWC.TacticalData.NarrativeWrapper;
import MWC.Utilities.ReaderWriter.ExtensibleLineImporter;
import MWC.Utilities.ReaderWriter.ImportProblems;
import MWC.Utilities.ReaderWriter.PlainImporter;
import MWC.Utilities.ReaderWriter.PlainImporterBase;
import MWC.Utilities.ReaderWriter.PlainLineImporter;
import MWC.Utilities.ReaderWriter.PlainLineImporter.ImportRequiresFinalisation;
import MWC.Utilities.ReaderWriter.ReaderMonitor;
import MWC.Utilities.TextFormatting.DebriefFormatDateTime;

/**
 * class to read in a complete replay file. The class knows of the types of data
 * in Replay format, and users the correct import filters accordingly.
 */

public class ImportReplay extends PlainImporterBase {

	final static class doublet {
		public final String label;

		public final Color color;

		public doublet(final String theLabel, final Color theColor) {
			label = theLabel;
			color = theColor;
		}
	}

	/**
	 * interface which we use to implement class capable of formatting a set of
	 * layers once they've been read in
	 */
	public static interface LayersFormatter {
		public void formatLayers(List<Layer> newLayers);
	}

	/**
	 * interface for class that is able to retrieve the import mode from the user
	 *
	 * @author ianmayo
	 * @see ImportReplay.TRACK_IMPORT_MODE
	 */
	public static interface ProvidesModeSelector {
		public static class ImportSettings {
			/**
			 * whether to use DR/OTG
			 *
			 */
			public final String importMode;

			/**
			 * frequency to resample incoming data
			 *
			 */
			public final Long sampleFrequency;

			public ImportSettings(final String mode, final Long freq) {
				importMode = mode;
				sampleFrequency = freq;

				if (ImportReplay.IMPORT_AS_DR.equals(mode)) {
					if (freq != null) {
						// this isn't allowed, throw a wobbly
						throw new RuntimeException(
								"Resample frequency not supported for DR import, since essential data would be lost");
					}
				}
			}

		}

		/**
		 * find out the sample frequency for adding this data
		 *
		 * @param trackName
		 * @return
		 */
		public Long getSelectedImportFrequency(final String trackName);

		/**
		 * find out how the user wants to import the new REP file
		 *
		 * @param trackName
		 * @return
		 */
		public ImportSettings getSelectedImportMode(final String trackName);
	}

	/**
	 * interface for helpers that may be able to provide extra REP file importers
	 *
	 */
	public static interface RepImportHelper {
		/**
		 * provide an importer, if there is a suitable one
		 *
		 * @param line line we're trying to import
		 * @return a matching importer, if there is one.
		 */
		public ExtensibleLineImporter canImport(final String line);
	}

	public static interface Runner {
		void run(Runnable runnable);
	}

	private static Vector<PlainLineImporter> _coreImporters;

	private static ArrayList<ExtensibleLineImporter> _extensionImporters;

	static private Vector<doublet> colors; // list of Replay colours

	static public final String NARRATIVE_LAYER = NarrativeEntry.NARRATIVE_LAYER;

	static public final String ANNOTATION_LAYER = "Annotations";

	/**
	 * the prefs provider
	 *
	 */
	private static ToolParent _myParent;

	/**
	 * the property name we use for importing tracks (DR/ATG)
	 *
	 */
	public final static String TRACK_IMPORT_MODE = "TRACK_IMPORT_MODE";

	public final static String RESAMPLE_FREQUENCY = "RESAMPLE_FREQUENCY";

	/**
	 * the property values for importing modes
	 *
	 */
	public final static String IMPORT_AS_DR = "DR_IMPORT";

	public final static String IMPORT_AS_OTG = "OTG_IMPORT";

	public final static String ASK_THE_AUDIENCE = "ASK_AUDIENCE";

	private final static void addElementsToExistingLayer(final Layer layerToAddTo, final Editable newItems) {
		// special handling. If we're adding a track to a track, we'll add the
		// individual
		// elements, not the segments
		if (layerToAddTo instanceof LightweightTrackWrapper && newItems instanceof LightweightTrackWrapper) {
			final LightweightTrackWrapper track = (TrackWrapper) newItems;
			final Enumeration<Editable> positions = track.getPositionIterator();
			while (positions.hasMoreElements()) {
				layerToAddTo.add(positions.nextElement());
			}
		} else {
			final Enumeration<Editable> tempElements = ((Layer) newItems).elements();
			while (tempElements.hasMoreElements()) {
				final Editable elem = tempElements.nextElement();
				layerToAddTo.add(elem);
			}
		}
	}

	/**
	 * provide an extra set of importers
	 *
	 * @param importers
	 */
	public static void addExtraImporters(final List<ExtensibleLineImporter> importers) {
		// do we have a holder?
		if (_extensionImporters == null) {
			_extensionImporters = new ArrayList<ExtensibleLineImporter>();
		}

		// now add the new ones
		for (final ExtensibleLineImporter importer : importers) {
			_extensionImporters.add(importer);
		}
	}

	/**
	 * function to initialise the list of importers
	 */
	private synchronized static void checkImporters() {
		if (_coreImporters == null) {
			// create the array of import handlers, by
			_coreImporters = new Vector<PlainLineImporter>(0, 1);

			// adding handler we (currently) know of
			_coreImporters.addElement(new ImportCircle());
			_coreImporters.addElement(new ImportRectangle());
			_coreImporters.addElement(new ImportLine());
			_coreImporters.addElement(new ImportVector());
			_coreImporters.addElement(new ImportEllipse());
			_coreImporters.addElement(new ImportEllipse2());
			_coreImporters.addElement(new ImportPeriodText());
			_coreImporters.addElement(new ImportTimeText());
			_coreImporters.addElement(new ImportFixFormatter());
			_coreImporters.addElement(new ImportNameAtEndFormatter());
			_coreImporters.addElement(new ImportInterpolateFormatter());
			_coreImporters.addElement(new ImportHideLayerFormatter());
			_coreImporters.addElement(new ImportTrackSplitFormatter());
			_coreImporters.addElement(new ImportLabel());
			_coreImporters.addElement(new ImportWheel());
			_coreImporters.addElement(new ImportBearing());
			_coreImporters.addElement(new ImportNarrative());
			_coreImporters.addElement(new ImportNarrative2());
			_coreImporters.addElement(new ImportSensor());
			_coreImporters.addElement(new ImportSensor2());
			_coreImporters.addElement(new ImportSensor3());
			_coreImporters.addElement(new ImportTMA_Pos());
			_coreImporters.addElement(new ImportTMA_RngBrg());
			_coreImporters.addElement(new ImportPolygon());
			_coreImporters.addElement(new ImportPolyline());
			// note that we don't rely on ImportFix for importing Replay fixes, since
			// they are handled by the ImportReplay method. We are including it in
			// this list so that we can use it as an exporter
			_coreImporters.addElement(new ImportFix());
			_coreImporters.addElement(new ImportPlanningLegOrigin());
			_coreImporters.addElement(ImportPlanningLeg.rangeSpeed());
			_coreImporters.addElement(ImportPlanningLeg.rangeTime());
			_coreImporters.addElement(ImportPlanningLeg.speedTime());

			_coreImporters.addElement(new ImportDynamicRectangle());
			_coreImporters.addElement(new ImportDynamicCircle());
			_coreImporters.addElement(new ImportDynamicPolygon());

			_coreImporters.addElement(new ImportSensorArc());

			_coreImporters.addElement(new ImportCreateNewTrackSegment());

			// state values for a platform, such as pitch (#1415)
			_coreImporters.addElement(new ImportState());
		}
	}

	/**
	 * format a date using our format
	 */
	public static String formatThis(final HiResDate val) {
		final String res = DebriefFormatDateTime.toStringHiRes(val);
		return res;
	}

	/**
	 * utility method to extract a label from a composite end of line block that
	 * optionally includes a comment ;SENSOR2: 20090722 041434.000 NONSUCH @B NULL
	 * 59.3 300.8 49.96 NULL LABEL // COMMENT
	 */
	final public static String getComment(final String content) {
		final String res;
		if (content != null && content.contains("//")) {
			final String[] strings = content.trim().split("//");
			if (strings.length > 1) {
				res = strings[1].trim();
			} else {
				res = null;
			}
		} else {
			res = null;
		}

		return res;
	}

	/**
	 * utility method to extract a label from a composite end of line block that
	 * optionally includes a comment ;SENSOR2: 20090722 041434.000 NONSUCH @B NULL
	 * 59.3 300.8 49.96 NULL LABEL // COMMENT
	 */
	final public static String getLabel(final String content) {
		final String res;
		if (content != null) {
			if (content.contains("//")) {
				final String[] strings = content.trim().split("//");
				if (strings.length > 0) {
					final String first = strings[0].trim();
					if (first.length() > 0) {
						res = first;
					} else {
						res = null;
					}
				} else {
					res = null;
				}
			} else {
				final String txt = content.trim();
				if (txt.length() > 0) {
					res = txt;
				} else {
					res = null;
				}
			}
		} else {
			res = null;
		}

		return res;
	}

	/**
	 * initialise the tool, so that it knows where to get its prefs details
	 *
	 * @param theParent
	 */
	public static void initialise(final ToolParent theParent) {
		_myParent = theParent;
	}

	private synchronized static void initialiseColours() {
		// create a list of colours
		if (colors == null) {
			colors = new Vector<doublet>(0, 1);
			colors.addElement(new doublet("@", Color.white));
			colors.addElement(new doublet("A", DebriefColors.BLUE));
			colors.addElement(new doublet("B", DebriefColors.GREEN));
			colors.addElement(new doublet("C", DebriefColors.RED));

			colors.addElement(new doublet("D", DebriefColors.YELLOW));
			colors.addElement(new doublet("E", DebriefColors.MAGENTA));
			colors.addElement(new doublet("F", DebriefColors.ORANGE));
			colors.addElement(new doublet("G", DebriefColors.PURPLE));
			colors.addElement(new doublet("H", DebriefColors.CYAN));
			colors.addElement(new doublet("I", DebriefColors.BROWN));
			colors.addElement(new doublet("J", DebriefColors.LIGHT_GREEN));
			colors.addElement(new doublet("K", DebriefColors.PINK));
			colors.addElement(new doublet("L", DebriefColors.GOLD));
			colors.addElement(new doublet("M", DebriefColors.LIGHT_GRAY));
			colors.addElement(new doublet("N", DebriefColors.GRAY));
			colors.addElement(new doublet("O", DebriefColors.DARK_GRAY));
			colors.addElement(new doublet("P", DebriefColors.WHITE));
			colors.addElement(new doublet("Q", DebriefColors.BLACK));
			colors.addElement(new doublet("R", DebriefColors.MEDIUM_BLUE));
			colors.addElement(new doublet("S", DebriefColors.DARK_BLUE));
		}
	}

	public final static void injectContent(final Layers from, final Layers destination, final boolean performAdd) {
		final Enumeration<Editable> tempElements = from.elements();
		// now add to the plot's layers object
		while (tempElements.hasMoreElements()) {
			final Editable l = tempElements.nextElement();
			final Layer existingLayer = destination.findLayer(l.getName());
			if (existingLayer == null) {
				final Layer layerToAdd = (Layer) l;
				if (performAdd) {
					destination.addThisLayer(layerToAdd);
				} else {
					destination.removeThisLayer(layerToAdd);
				}
			} else {
				// get elements in the templayer for an already existing layer and add to it.
				if (performAdd) {
					addElementsToExistingLayer(existingLayer, l);
				} else {
					if (l instanceof Layer) {
						// dont directly delete a layer, may be there were some elements previously
						// existing
						final Enumeration<Editable> elements = ((Layer) l).elements();
						final Layer destLayer = destination.findLayer(l.getName());
						while (elements.hasMoreElements()) {
							destination.removeThisEditable(destLayer, elements.nextElement());
						}
						// in case no more elements are left delete the layer
						if (destLayer.elements() == null || !destLayer.elements().hasMoreElements()) {
							destination.removeThisLayer(destLayer);
						}
					}
				}
			}
		}
		destination.fireExtended();
	}

	final public static boolean isContentImportable(final String content) {
		if (content == null || content.isEmpty()) {
			return false;
		}
		boolean proceed = true;
		// comments don't tell us anything (nor do settings, which are written as
		// comments), so look past them
		final String[] lines = Arrays.stream(content.split("\\r?\\n")).filter(line -> !line.startsWith(";;"))
				.toArray(String[]::new);
		if (lines.length == 0) {
			return false;
		}
		int lineCount = 0;
		final int maxLines = Math.min(6, lines.length);
		while (lineCount < maxLines && proceed) {
			final String line = lines[lineCount];
			if (line.startsWith(";")) {
				final StringTokenizer lineTokens = new StringTokenizer(line);
				if (lineTokens.hasMoreTokens()) {
					final String firstWord = lineTokens.nextToken();
					final String regex = "^;[A-Z1-9_]{3,40}+:$";
					final Pattern pattern = Pattern.compile(regex);
					final Matcher match = pattern.matcher(firstWord);
					if (!match.matches()) {
						proceed = false;
					}
				}
			} else {
				final StringTokenizer lineTokens = new StringTokenizer(line);
				if (lineTokens.hasMoreTokens()) {
					final String firstWord = lineTokens.nextToken();
					if (!(firstWord.matches("\\d{6}+") || firstWord.matches("\\d{8}+"))) {
						proceed = false;
					}
				}

			}
			lineCount++;
		}
		return proceed;
	}

	static public Color replayColorFor(final int index) {
		Color res = null;

		// check we have the colours
		initialiseColours();

		final int theIndex = index % colors.size();

		res = colors.elementAt(theIndex).color;

		return res;
	}

	static public Color replayColorFor(final String theSym) {
		Color res = null;
		final String colorVal = theSym.substring(1, 2);

		final String upperSym = colorVal.toUpperCase();

		// check we have the colours
		initialiseColours();

		// step through our list of colours
		final java.util.Enumeration<doublet> iter = colors.elements();
		while (iter.hasMoreElements()) {
			final doublet db = iter.nextElement();
			if (db.label.equals(upperSym)) {
				res = db.color;
				break;
			}
		}

		// if label not found, make it RED
		if (res == null) {
			res = Color.red;
		}

		return res;
	}

	public static String replayFillStyleFor(final String theSym) {
		String res = null;
		if (theSym.length() >= 5) {
			res = theSym.substring(4, 5);
		}
		return res;
	}

	static public int replayLineStyleFor(final String theSym) {
		int res = 0;
		final String theStyle = theSym.substring(0, 1);

		if (theStyle.equals("@")) {
			res = MWC.GUI.CanvasType.SOLID;
		} else if (theStyle.equals("A")) {
			res = MWC.GUI.CanvasType.DOTTED;
		} else if (theStyle.equals("B")) {
			res = MWC.GUI.CanvasType.DOT_DASH;
		} else if (theStyle.equals("C")) {
			res = MWC.GUI.CanvasType.SHORT_DASHES;
		} else if (theStyle.equals("D")) {
			res = MWC.GUI.CanvasType.LONG_DASHES;
		} else if (theStyle.equals("E")) {
			res = MWC.GUI.CanvasType.UNCONNECTED;
		}

		return res;
	}

	private static int replayLineThicknesFor(final String theSym) {
		int res = 0;
		final String theThicknes = theSym.substring(0, 1);

		try {
			res = Integer.parseInt(theThicknes);
		} catch (final NumberFormatException e) {
			// ignore; res = 0
		}

		return res;
	}

	static public String replaySymbolFor(final Color theCol, final String theSymbol) {
		String res = null;

		// step through our list of colours
		final java.util.Enumeration<doublet> iter = colors.elements();
		while (iter.hasMoreElements()) {
			final doublet db = iter.nextElement();
			if (db.color.equals(theCol)) {
				res = db.label;
				continue;
			}
		}

		String symTxt;
		if (theSymbol == null) {
			symTxt = "@";
		} else {
			symTxt = SymbolFactory.findIdForSymbolType(theSymbol);
		}

		// label not found, make it RED
		if (res == null) {
			res = "A";
		}

		res = symTxt + res;

		return res;

	}

	static public String replaySymbolForLineStyle(final int style) {
		switch (style) {
		case MWC.GUI.CanvasType.DOTTED:
			return "A";

		case MWC.GUI.CanvasType.DOT_DASH:
			return "B";

		case MWC.GUI.CanvasType.SHORT_DASHES:
			return "C";

		case MWC.GUI.CanvasType.LONG_DASHES:
			return "D";

		case MWC.GUI.CanvasType.UNCONNECTED:
			return "E";

		default:
			break;
		}
		return "@";
	}

	public final static String replayTrackSymbolFor(final String theSym) {
		String res = null;
		final String symbolVal = theSym.substring(0, 1);

		res = SymbolFactory.createSymbolFromId(symbolVal);

		// did we manage to find it?
		if (res == null) {
			res = SymbolFactory.createSymbolFromId(SymbolFactory.DEFAULT_SYMBOL_TYPE);
		} else if (res == SymbolFactory.UNKNOWN) {
			// a new importer, or this instance?
			final ImportReplay importer = new ImportReplay();
			// In case we have an unknown symbol, we test if it is a SVG
			final String svgSymbol = importer.getSVGSymbol(theSym);
			if (svgSymbol != null) {
				res = SymbolFactory.SVG_FORMAT_PREFIX + ":" + svgSymbol;
			}
		}

		return res;
	}

	/**
	 * the list of formatting objects we know about
	 */
	private final LayersFormatter[] _myFormatters = { new FormatTracks() };

	/**
	 * a list of the sensors we've imported
	 *
	 */
	private final HashMap<TrackWrapper, Vector<SensorWrapper>> _pendingSensors = new HashMap<TrackWrapper, Vector<SensorWrapper>>();

	/**
	 * a list of any exiting tracks that got modified (so we can tell people they've
	 * moved at the end of hte operation
	 */
	private final List<TrackWrapper> _existingTracksThatMoved = new ArrayList<TrackWrapper>();

	/**
	 * remember how the user wants this REP data imported
	 *
	 */
	private ImportSettings _importSettings;

	/*****************************************************************************
	 * member methods
	 ****************************************************************************/

	private final Map<String, Long> _lastImportedItem = new HashMap<String, Long>();

	private final Runner _deferredRunner;

	/**
	 * lines that couldn't be read during the current/last import
	 */
	private ImportProblems _importProblems = new ImportProblems();

	/**
	 * lines that name a track we haven't got, keyed by what they hold and the
	 * track name, so we can tell the user once per track (#3562)
	 */
	private final Map<String, Integer> _missingHosts = new LinkedHashMap<String, Integer>();

	/**
	 * the readings of one state value for one track, waiting for the end of the
	 * file (#1415)
	 */
	private static final class PendingSeries {
		final String units;
		final List<Reading> readings = new ArrayList<Reading>();

		PendingSeries(final String units) {
			this.units = units;
		}
	}

	/**
	 * state values read so far, by track name and then value name. They're stored
	 * once the whole file is read, since the track may come later (#1415)
	 */
	private final Map<String, Map<String, PendingSeries>> _pendingStates = new LinkedHashMap<String, Map<String, PendingSeries>>();

	/** how many STATE lines there were for each track, to report a missing track */
	private final Map<String, Integer> _pendingStateLines = new LinkedHashMap<String, Integer>();

	/** tracks that received positions in this import, to check for gaps (#1362) */
	private final Set<TrackWrapper> _tracksWithNewFixes = new LinkedHashSet<TrackWrapper>();

	/**
	 * the line being read, for error reporting
	 */
	private int _currentLine = -1;

	/**
	 * the settings of the plot we're loading into, from the files loaded so far. If
	 * null, settings lines are ignored, like any other comment (#5467)
	 */
	private RepSettings _plotSettings;

	/** the settings in the file being read */
	private RepSettings _fileSettings = new RepSettings();

	/** the settings in the last file that was read, until someone takes them */
	private RepSettings _loadedSettings;

	/** where the import interval was set in this file, for error reporting */
	private int _intervalLine;
	private String _intervalText;

	/** whether we've met a position in this file */
	private boolean _positionsRead;

	/** whether this file held anything other than comments and settings */
	private boolean _dataRead;

	/** where watch_file was set in this file, for error reporting */
	private int _watchLine;
	private String _watchText;

	/**
	 * answers to use in place of asking the user, when a file is loaded again
	 * (#1793). Null to ask, as usual
	 */
	private ImportSettings _fixedSettings;

	/**
	 * the line importers are shared, so only one file can be read at a time. A file
	 * that is watched is read in the background (#1793)
	 */
	private static final Object IMPORT_LOCK = new Object();

	/**
	 * constructor, initialise Vector with the list of non-Fix items which we will
	 * be reading in
	 */
	public ImportReplay() {
		this(new Runner() {

			@Override
			public void run(final Runnable runnable) {
				SwingUtilities.invokeLater(runnable);
			}
		});
	}

	public ImportReplay(final Runner runner) {
		_deferredRunner = runner;

		_myTypes = new String[] { ".rep", ".dsf", ".dtf" };

		checkImporters();

		initialiseColours();

	}

	@Override
	public final boolean canImportThisFile(final String theFile) {
		boolean res = false;
		String theSuffix = null;
		final int pos = theFile.lastIndexOf(".");
		theSuffix = theFile.substring(pos, theFile.length());

		for (int i = 0; i < _myTypes.length; i++) {
			if (theSuffix.equalsIgnoreCase(_myTypes[i])) {
				res = true;
				break;
			}
		}

		return res;
	}

	public void clearPendingSensorList() {
		_pendingSensors.clear();
	}

	/**
	 * convert the item to text, add it to the block we're building up
	 */
	@Override
	public final void exportThis(final Plottable item) {

		// check it's real
		if (item == null) {
			throw new IllegalArgumentException("duff wrapper");
		}

		checkImporters();

		// just see if it is a track which we are trying to export
		if ((item instanceof Layer) && !(item instanceof ExportLayerAsSingleItem)) {
			// ok, work through the layer
			final Layer tw = (Layer) item;
			// ha-ha! export the points one at a time
			final java.util.Enumeration<Editable> iter = tw.elements();
			while (iter.hasMoreElements()) {
				final Plottable pt = (Plottable) iter.nextElement();
				exportThis(pt);
			}
			// ta-da! done.
		} else {
			// check we have some importers
			if (_coreImporters != null) {
				final Enumeration<PlainLineImporter> iter = _coreImporters.elements();

				// step though our importers, to see if any will 'do the deal;
				while (iter.hasMoreElements()) {
					final PlainLineImporter thisImporter = iter.nextElement();

					if (thisImporter.canExportThis(item)) {
						// export it, add it to the data we're building up
						final String thisLine = thisImporter.exportThis(item);
						addThisToExport(thisLine);

						// ok, we can drop out of the loop
						break;
					}
				}
			}
		}
	}

	@Override
	public final void exportThis(final String val) {
		if (val != null) {
			final java.awt.datatransfer.Clipboard cl = java.awt.Toolkit.getDefaultToolkit().getSystemClipboard();
			final java.awt.datatransfer.StringSelection ss = new java.awt.datatransfer.StringSelection(val);
			cl.setContents(ss, ss);
		}
	}

	/**
	 * some importers may need to finalize, if there is end of import processing to
	 * conduct. Trigger that here
	 */
	private void finaliseImporters() {
		if (_extensionImporters != null) {
			for (final ExtensibleLineImporter importer : _extensionImporters) {
				if (importer instanceof PlainLineImporter.ImportRequiresFinalisation) {
					final PlainLineImporter.ImportRequiresFinalisation fin = (ImportRequiresFinalisation) importer;
					fin.finalise();
				}
			}
		}
		if (_coreImporters != null) {
			for (final PlainLineImporter importer : _coreImporters) {
				if (importer instanceof PlainLineImporter.ImportRequiresFinalisation) {
					final PlainLineImporter.ImportRequiresFinalisation fin = (ImportRequiresFinalisation) importer;
					fin.finalise();
				}
			}
		}
	}

	private PlainLineImporter getImporterFor(final String rawString) {
		PlainLineImporter res = null;

		// trim any leading whitespace
		final String theLine = rawString.trim();

		// check it's not an empty line
		if (theLine.length() > 0) {
			// so, determine if this is a comment
			if (theLine.charAt(0) == ';') {
				// get the type for this comment
				final StringTokenizer st = new StringTokenizer(theLine);
				final String type = st.nextToken();

				// do we have any extension importers?
				if (_extensionImporters != null) {
					for (final ExtensibleLineImporter importer : _extensionImporters) {
						final String thisType = importer.getYourType();
						if (thisType.equals(type)) {
							// ok, we also have to initialise it with this layers object
							importer.setLayers(getLayers());

							// remember it
							res = importer;

							// done
							break;
						}
					}
				}

				// did it work?
				if (res == null) {
					// nope, try the core ones

					// look through types of import handler
					final Enumeration<PlainLineImporter> iter = _coreImporters.elements();

					// cycle through my types
					while (iter.hasMoreElements()) {
						final PlainLineImporter thisImporter = iter.nextElement();

						// get the handler correct type?
						final String thisType = thisImporter.getYourType();

						if (thisType == null) {
							MWC.Utilities.Errors.Trace.trace("null returned by: " + thisImporter);
							return null;
						}

						// does this one fit?
						if (thisType.equals(type)) {
							res = thisImporter;
							break;
						}
					}
				}
			} else {
				res = new ImportFix();
			}
		}

		// done
		return res;
	}

	/**
	 * @return the lines that couldn't be read (and were skipped) in the last import
	 */
	public ImportProblems getImportProblems() {
		return _importProblems;
	}

	public Vector<SensorWrapper> getPendingSensors() {

		final Vector<SensorWrapper> res = new Vector<SensorWrapper>();
		final Iterator<TrackWrapper> tIter = _pendingSensors.keySet().iterator();
		while (tIter.hasNext()) {
			final TrackWrapper trackWrapper = tIter.next();
			res.addAll(_pendingSensors.get(trackWrapper));
		}
		return res;
	}

	/**
	 * ImporterReplays examines the symbol to see if a SVG Icon is specified.
	 *
	 * @param thisOne
	 * @return the name of the layer to use
	 */
	final private String getSVGSymbol(final String sym) {
		// what are we looking for?
		final String SYMBOL_PREFIX = "SYMBOL";

		// check the symbology
		return getThisSymProperty(sym, SYMBOL_PREFIX);
	}

	/**
	 * utility method to extract formatted property values from a symbology line,
	 * such as: ;TEXT: CA[LAYER=Special_Layer,SYMBOL=missile] 21.42 0 0 N 21.88 0 0
	 * W Other layer
	 *
	 * @param symbology
	 * @param property_name
	 * @return
	 */
	final String getThisSymProperty(final String symbology, final String property_name) {
		final int indexFirstBracket = symbology.indexOf('[');
		final int indexLastBracket = symbology.indexOf(']');
		if (indexFirstBracket < 0 || indexLastBracket < 0) {
			return null;
		}
		final String regexp = "(?<NAME>.*?)\\=(?<VALUE>[^,]*),?";
		final Matcher m = Pattern.compile(regexp).matcher(symbology.substring(indexFirstBracket + 1, indexLastBracket));

		// did we find any?
		while (m.find()) {
			// get the name of this property
			final String property = m.group("NAME");

			// does it match?
			if (property.equals(property_name)) {
				// yes, get the value
				final String value = m.group("VALUE");

				// done, return it.
				return value;
			}
		}
		return null;
	}

	private void handleException(final Exception e, final int lineCount, final String line, final String fName,
			final String message) {
		// produce the error message
		_deferredRunner.run(new Runnable() {

			@Override
			public void run() {
				// produce the error message
				MWC.Utilities.Errors.Trace.trace(e);
				// show the message dialog
				readError(fName, lineCount, message, line);
			}
		});
	}

	/**
	 * import data from this stream
	 */
	private final void importRep(final String fName, final InputStream is, final int numLines,
			final MonitorProvider provider) {
		synchronized (IMPORT_LOCK) {
			importRepLocked(fName, is, numLines, provider);
		}
	}

	private final void importRepLocked(final String fName, final InputStream is, final int numLines,
			final MonitorProvider provider) {
		// declare linecounter
		int lineCounter = 0;
		final Reader reader;
		BufferedReader br = null;
		String thisLine = null;
		try {
			reader = new InputStreamReader(is);
			final String nameToUse;
			if (fName != null) {
				nameToUse = fName;
			} else {
				nameToUse = "Pasted REP content";
			}
			br = provider == null ? new ReaderMonitor(reader, numLines, nameToUse)
					: new ReaderMonitor(reader, numLines, nameToUse, provider);
			// check stream is valid
			if (is.available() > 0) {

				resetForImport();

				thisLine = br.readLine();

				// loop through the lines
				while (thisLine != null) {
					// keep line counter
					lineCounter++;
					_currentLine = lineCounter;

					// catch import problems. A malformed line is skipped (and reported
					// at the end), the rest of the file is still loaded
					try {
						readLine(thisLine);
					} catch (final ParseException | NumberFormatException | NoSuchElementException
							| IndexOutOfBoundsException e) {
						_importProblems.add(lineCounter, "Couldn't read line (" + e.getMessage() + ")",
								thisLine.trim());
					}

					// read another line
					thisLine = br.readLine();
				}
				_currentLine = -1;

				finishImport(nameToUse);
			}
		} catch (final java.lang.NumberFormatException e) {

			handleException(e, lineCounter, thisLine, fName, "Number format error:" + e);
			throw new PlainImporter.ImportException(null, null);
		} catch (final IOException e) {
			handleException(e, lineCounter, thisLine, fName, "Unknown read error:" + e);
			throw new PlainImporter.ImportException(null, null);
		} catch (final java.util.NoSuchElementException e) {
			handleException(e, lineCounter, thisLine, fName, "Missing field error");
			throw new PlainImporter.ImportException(null, null);
		} finally {
			try {
				br.close();
			} catch (final IOException e) {
				MWC.Utilities.Errors.Trace.trace(e);
			}
		}
	}

	/** forget what the last import read */
	private void resetForImport() {
		_fileSettings = new RepSettings();
		_loadedSettings = null;
		_positionsRead = false;
		_dataRead = false;

		// clear the output list
		_newLayers.clear();
		_existingTracksThatMoved.clear();

		// clear the input settings, unless we've been given them
		_importSettings = _fixedSettings;
		_lastImportedItem.clear();

		// start a fresh list of problems
		_importProblems = new ImportProblems();
		_missingHosts.clear();
		_tracksWithNewFixes.clear();
		_pendingStates.clear();
		_pendingStateLines.clear();
	}

	/** apply the settings, store and format what was read, and report problems */
	private void finishImport(final String nameToUse) {
		applyFileSettings();

		// see if any importers need to finalise
		finaliseImporters();

		// now that every track is loaded, store the state values
		storePendingStates();

		// lastly have a go at formatting these tracks
		for (int k = 0; k < _myFormatters.length; k++) {
			_myFormatters[k].formatLayers(_newLayers);
		}

		// see if there is any formatting to be done
		// lastly - see if the layers object has some formatters
		final Iterator<INewItemListener> newIiter = getLayers().getNewItemListeners().iterator();
		while (newIiter.hasNext()) {
			final INewItemListener newI = newIiter.next();
			newI.fileComplete();
		}

		// see if we've modified any existing tracks
		final Iterator<TrackWrapper> tIter = _existingTracksThatMoved.iterator();
		while (tIter.hasNext()) {
			final TrackWrapper track = tIter.next();
			track.sortOutRelativePositions();
		}

		reportProblems(nameToUse);
	}

	/** keep the file's settings for the plot, apart from those that belong to the file */
	private void applyFileSettings() {
		// a file with nothing in it can't be watched
		if (Boolean.TRUE.equals(_fileSettings.get(Setting.WATCH_FILE)) && !_dataRead) {
			_fileSettings.remove(Setting.WATCH_FILE);
			_importProblems.add(_watchLine, "watch_file has no effect in a file with no data", _watchText);
		}

		// the settings are good for the next file too, apart from those that
		// belong to the file
		if (_plotSettings != null) {
			_plotSettings.putAll(_fileSettings);
			_plotSettings.remove(Setting.WATCH_FILE);
			if (IMPORT_AS_DR.equals(_plotSettings.get(Setting.IMPORT_MODE))) {
				_plotSettings.remove(Setting.IMPORT_INTERVAL);
			}
			_loadedSettings = _fileSettings;
		}
	}

	/** tell the user about data we couldn't attach, gaps, and lines we had to skip */
	private void reportProblems(final String nameToUse) {
		// data we couldn't attach, and gaps in the positions we did load
		reportMissingHosts();
		for (final TrackWrapper track : _tracksWithNewFixes) {
			for (final String gap : TrackGaps.describe(track)) {
				_importProblems.add(gap);
			}
		}

		// lastly, tell the user about any lines we had to skip
		if (!_importProblems.isEmpty()) {
			final ImportProblems problems = _importProblems;
			_deferredRunner.run(new Runnable() {
				@Override
				public void run() {
					problems.report("Import REP file", nameToUse);
				}
			});
		}
	}

	@Override
	public final void importThis(final String fName, final InputStream is) {
		final int numLines = countLinesFor(fName);
		importRep(fName, is, numLines, null);
	}

	@Override
	public final void importThis(final String fName, final InputStream is, final MonitorProvider provider) {
		final int numLines = countLinesFor(fName);
		importRep(fName, is, numLines, provider);
	}

	public final void importThis(final String text, final int numLines) {
		final InputStream stream = new ByteArrayInputStream(text.getBytes());
		importRep(null, stream, numLines, null);
	}

	public final void importThis(final String text, final int numLines, final MonitorProvider provider) {
		final InputStream stream = new ByteArrayInputStream(text.getBytes());
		importRep(null, stream, numLines, provider);
	}

	/**
	 * Returns true if the symbology indicates to create a new segment.
	 *
	 * @param symbology Symbology of the track
	 * @return true if the symbology indicates to create a new segment.
	 */
	final private boolean isSymNewSegment(final String symbology) {
		return symbology.indexOf("NEW_SEGMENT") >= 0;
	}

	private void proccessShapeWrapper(final PlainLineImporter thisOne, final Object thisObject) {
		final ShapeWrapper shapeWrapper = (ShapeWrapper) thisObject;
		final String symbology = thisOne.getSymbology();
		if (symbology != null && !symbology.isEmpty() && symbology.length() > 2) {
			shapeWrapper.getShape().setLineStyle(ImportReplay.replayLineStyleFor(symbology.substring(2)));
			if (symbology.length() > 3) {
				shapeWrapper.getShape().setLineWidth(ImportReplay.replayLineThicknesFor(symbology.substring(3)));
			}
			if (symbology.length() >= 5) {
				final PlainShape shape = shapeWrapper.getShape();
				final String fillType = symbology.substring(4, 5);
				if ("1".equals(fillType)) {
					shape.setFilled(true);
				} else if ("2".equals(fillType)) {
					shape.setFilled(true);
					shape.setSemiTransparent(true);
				} else {
					shape.setFilled(false);
					shape.setSemiTransparent(false);
				}
			}
		}
	}

	private HiResDate processContactWrapper(final TMAContactWrapper sw) {
		final HiResDate res = sw.getTime();

		TMAWrapper thisWrapper = null;

		// do we have a sensor capable of handling this contact?
		final String solutionName = sw.getSolutionName();

		String trackName = sw.getTrackName();
		Object val = getLayerFor(trackName);

		// if we failed to get the trackname, try shortening it -
		// it may have been mangled by BabelFish (which keeps the first 6 chars)
		if (val == null && trackName.length() > 6) {
			val = getLayerFor(trackName = trackName.substring(0, 6));
		}

		// did we get anything?
		// is this indeed a sensor?
		if (val == null || !(val instanceof TrackWrapper)) {
			noteMissingHost("TMA solution", sw.getTrackName());
			return res;
		}

		// so, we've found a track - see if it holds this solution
		final TrackWrapper theTrack = (TrackWrapper) val;
		final Enumeration<Editable> iter = theTrack.getSolutions().elements();

		// step through this track's solutions
		if (iter != null) {
			while (iter.hasMoreElements()) {
				final TMAWrapper sensorw = (TMAWrapper) iter.nextElement();

				// is this our sensor?
				if (sensorw.getName().equals(solutionName)) {
					// cool, drop out
					thisWrapper = sensorw;
					break;
				}
			} // looping through the sensors
		} // whether there are any sensors

		// did we find it?
		if (thisWrapper == null) {
			// then create it
			thisWrapper = new TMAWrapper(solutionName);

			// set it's colour to the colour of the first data point
			thisWrapper.setColor(sw.getColor());

			// also set it's name
			thisWrapper.setTrackName(sw.getTrackName());

			theTrack.add(thisWrapper);
		}

		// so, we now have the wrapper. have a look to see if the colour
		// of this data item is the same
		// as the sensor - in which case we will erase the colour for
		// this data item so that it
		// always takes the colour of it's parent
		if (sw.getColor().equals(thisWrapper.getColor())) {
			// clear the colour - so it takes it form it's parent
			sw.setColor(null);
		}

		// lastly inform the sensor contact of it's parent
		sw.setTMATrack(thisWrapper);

		// now add the new contact to this sensor
		thisWrapper.add(sw);

		return res;
	}

	private HiResDate processDynamicShapeWrapper(final DynamicTrackShapeWrapper sw) {
		final HiResDate res = null;

		DynamicTrackShapeSetWrapper thisShape = null;

		// do we have a sensor capable of handling this contact?
		final String sensorName = sw.getSensorName();
		final String trackName = sw.getTrackName();
		Object val = getLayerFor(trackName);

		// if we failed to get the trackname, try shortening it -
		// it may have been mangled by BabelFish
		if (val == null && trackName.length() > 6) {
			val = getLayerFor(trackName.substring(0, 6));
		}

		// did we get anything?
		// is this indeed a sensor?
		if (val == null || !(val instanceof TrackWrapper)) {
			noteMissingHost("dynamic shape", trackName);
			MWC.Utilities.Errors.Trace.trace(
					"Dynamic shapes can only be added to top level tracks. " + "Dynamic data ignored: " + sensorName);
			return res;
		}

		// so, we've found a track - see if it holds this shape
		final TrackWrapper theTrack = (TrackWrapper) val;
		final Enumeration<Editable> iter = theTrack.getDynamicShapes().elements();

		// step through this track' shape
		if (iter != null) {
			while (iter.hasMoreElements()) {
				final DynamicTrackShapeSetWrapper shape = (DynamicTrackShapeSetWrapper) iter.nextElement();

				// is this our sensor?
				if (shape.getName().equals(sensorName)) {
					// cool, drop out
					thisShape = shape;
					break;
				}
			} // looping through the sensors
		} // whether there are any sensors

		// did we find it?
		if (thisShape == null) {
			// then create it
			thisShape = new DynamicTrackShapeSetWrapper(sensorName);

			theTrack.add(thisShape);
		}

		// now add the new contact to this sensor
		thisShape.add(sw);

		return res;
	}

	private HiResDate processReplayFix(final ReplayFix rf) {
		final HiResDate res = rf.theFix.getTime();

		// do we have a target layer?
		final String targetLayer = targetLayerFor(rf.theSymbology);

		if (targetLayer != null) {
			// does this exist?
			final Layer target = getLayerFor(targetLayer, true);

			final BaseLayer folder;
			if (target == null) {
				// ok, generate the layer
				folder = new BaseLayer();
				folder.setName(targetLayer);
				addLayer(folder);
			} else if (target instanceof BaseLayer) {
				folder = (BaseLayer) target;
			} else {
				// ok, slight renaming needed
				folder = new BaseLayer();
				folder.setName(targetLayer + "_1");
				addLayer(folder);
			}

			// ok, does it contain the track
			final LightweightTrackWrapper track;
			final Editable found = folder.find(rf.theTrackName);
			if (found != null && found instanceof LightweightTrackWrapper) {
				track = (LightweightTrackWrapper) found;
			} else {
				final Color thisColor = replayColorFor(rf.theSymbology);
				track = new LightweightTrackWrapper(rf.theTrackName, true, true, thisColor,
						LineStylePropertyEditor.SOLID);

				// set the sym type for the track
				final String theSymType = replayTrackSymbolFor(rf.theSymbology);
				track.setSymbolType(theSymType);
				folder.add(track);
			}

			// create the wrapper for this annotation
			final FixWrapper thisFix = new FixWrapper(rf.theFix);
			track.add(thisFix);
		} else {

			// ok, are we re-sampling the data?
			if (_importSettings != null) {
				// ok, we're processing this one. Remember it.

				// are we in OTG mode?
				if (ImportReplay.IMPORT_AS_OTG.equals(_importSettings.importMode)) {
					final Long lastTime = _lastImportedItem.get(rf.theTrackName);

					final Long sampleFreq = _importSettings.sampleFrequency;

					final boolean isMax = (Long.MAX_VALUE == sampleFreq);

					// ok, are we due to import this one? Measure the gap either way, since
					// some systems write their fixes newest first (#5095)
					if (lastTime == null || (!isMax && Math.abs(res.getDate().getTime() - lastTime) >= sampleFreq)) {
						// ok, carry on
					} else {
						return null;
					}
				}
			}

			final long thisTime = res.getDate().getTime();
			_lastImportedItem.put(rf.theTrackName, thisTime);

			// find the track name
			final String theTrack = rf.theTrackName;
			final Color thisColor = replayColorFor(rf.theSymbology);

			// create the wrapper for this annotation
			final FixWrapper thisFix = new FixWrapper(rf.theFix);

			// overwrite the label, if there's one there
			if (rf.label != null) {
				thisFix.setLabel(rf.label);
				thisFix.setUserLabelSupplied(true);
			} else {
				thisFix.resetName();
			}
			if (rf.comment != null) {
				thisFix.setComment(rf.comment);
			}

			// keep track of the wrapper for this track
			// is there a layer for this track?
			TrackWrapper trkWrapper = (TrackWrapper) getLayerFor(theTrack);

			// is this the first fix of a new track?
			boolean isNewTrack = false;

			// have we found the layer?
			if (trkWrapper != null) {
				// ok, remember that we've changed this track
				if (!_existingTracksThatMoved.contains(trkWrapper)) {
					_existingTracksThatMoved.add(trkWrapper);

					// ok, this must be the first fix for this new track

					// ask the user if he wants it resampled.
					if (_importSettings == null) {
						// no need to ask if a setting tells us
						_importSettings = importSettingsForExistingTrack();
					}
					if (_myParent instanceof ProvidesModeSelector && _importSettings == null) {
						final ProvidesModeSelector selector = (ProvidesModeSelector) _myParent;
						final Long freq = selector.getSelectedImportFrequency(theTrack);
						if (freq == null) {
							// ok, skip the data
							_importSettings = new ImportSettings(ImportReplay.IMPORT_AS_OTG, Long.MAX_VALUE);
						} else {
							_importSettings = new ImportSettings(ImportReplay.IMPORT_AS_OTG, freq);
						}
					}
				}
			} else {
				// ok, see if we're importing it as DR or ATG (or ask the audience)
				String importMode = importModeForNewTrack();
				final String freqStr = importIntervalForNewTrack();

				final Long importFreq;
				if (freqStr != null && freqStr.length() > 0 && !freqStr.equals("null")) {
					importFreq = Long.valueOf(freqStr);
				} else {
					importFreq = null;
				}

				// catch a missing import mode
				if (importMode == null || importFreq == null) {
					// belt & braces it is then...
					importMode = ImportReplay.ASK_THE_AUDIENCE;
				}

				if (_fixedSettings != null) {
					// we've been told the answers, don't ask
					_importSettings = _fixedSettings;
					importMode = _fixedSettings.importMode;
				} else if (importMode.equals(ImportReplay.ASK_THE_AUDIENCE)) {
					if (_myParent instanceof ProvidesModeSelector) {
						final ProvidesModeSelector selector = (ProvidesModeSelector) _myParent;
						_importSettings = selector.getSelectedImportMode(theTrack);
						if (_importSettings != null) {
							importMode = _importSettings.importMode;
						} else {
							importMode = null;
						}
					}
				} else {
					// don't pass a frequency for DR import, since it will be ignored
					final Long theFreq;
					if (importMode.equals(IMPORT_AS_DR)) {
						theFreq = null;
					} else {
						theFreq = importFreq;
					}

					// create the artificial import settings
					_importSettings = new ImportSettings(importMode, theFreq);
				}

				TrackSegment initialLayer = null;

				// has the user cancelled?
				if (importMode == null) {
					// and drop out of the whole affair
					throw new RuntimeException("User cancelled import");
				} else if (importMode.equals(ImportReplay.IMPORT_AS_OTG)) {
					initialLayer = new TrackSegment(TrackSegment.ABSOLUTE);
				} else if (importMode.equals(ImportReplay.IMPORT_AS_DR)) {
					initialLayer = new TrackSegment(TrackSegment.RELATIVE);
				}

				// now create the wrapper
				trkWrapper = new TrackWrapper();
				isNewTrack = true;

				// give it the data container
				trkWrapper.add(initialLayer);

				// get the colour for this track
				trkWrapper.setColor(thisColor);
				trkWrapper.setSymbolColor(thisColor);

				// set the sym type for the track
				final String theSymType = replayTrackSymbolFor(rf.theSymbology);
				trkWrapper.setSymbolType(theSymType);

				// store the track-specific data
				trkWrapper.setName(theTrack);

				// add our new layer to the Layers object
				addLayer(trkWrapper);

				// see if there is any formatting to be done
				// lastly - see if the layers object has some formatters
				final Iterator<INewItemListener> newIiter = getLayers().getNewItemListeners().iterator();
				while (newIiter.hasNext()) {
					final INewItemListener newI = newIiter.next();
					newI.newItem(trkWrapper, null, null);
				}
			}

			// https://github.com/debrief/debrief/issues/4932
			// We should only read the style and thickness from the regular symbology
			// and not from the extended.

			final String regSymbology;
			if (rf.theSymbology == null) {
				regSymbology = null;
			} else {
				final int endOfRegularSym = rf.theSymbology.indexOf('[');
				if (endOfRegularSym >= 0) {
					regSymbology = rf.theSymbology.substring(0, endOfRegularSym);
				} else {
					// We are not using extended symbology then
					regSymbology = rf.theSymbology;
				}
			}

			// The first fix sets the track's line style. Later fixes with a different
			// style keep their own, so phases can be drawn differently (#4463).
			// Line thickness applies to the whole track, so the last value wins.
			if (regSymbology != null && regSymbology.length() > 2) {
				final int lineStyle = ImportReplay.replayLineStyleFor(regSymbology.substring(2));
				if (isNewTrack) {
					trkWrapper.setLineStyle(lineStyle);
				} else if (lineStyle != trkWrapper.getLineStyle()) {
					thisFix.setLineStyle(lineStyle);
				}
				if (regSymbology.length() > 3) {
					trkWrapper.setLineThickness(ImportReplay.replayLineThicknesFor(regSymbology.substring(3)));
				}
			}

			// Let's check if we have to split the track into another segment.
			if (isSymNewSegment(rf.theSymbology)) {
				final TrackSegment newSegment;
				final String importMode = _importSettings.importMode;

				// split the track then.
				if (importMode.equals(ImportReplay.IMPORT_AS_OTG)) {
					newSegment = new TrackSegment(TrackSegment.ABSOLUTE);
				} else if (importMode.equals(ImportReplay.IMPORT_AS_DR)) {
					newSegment = new TrackSegment(TrackSegment.RELATIVE);
				} else {
					newSegment = null;
				}

				if (newSegment != null) {
					newSegment.setName("Positions");
					trkWrapper.add(newSegment);
				}
			}

			// ok, are we

			// add the fix to the track
			trkWrapper.addFix(thisFix);
			_tracksWithNewFixes.add(trkWrapper);

			// let's also tell the fix about it's track
			thisFix.setTrackWrapper(trkWrapper);

			// also, see if this fix is specifying a different colour to use
			if (thisColor != trkWrapper.getColor()) {
				// give this fix it's unique colour
				thisFix.setColor(thisColor);
			}

			// lastly - see if the layers object has some formatters
			final Iterator<INewItemListener> newIiter = getLayers().getNewItemListeners().iterator();
			while (newIiter.hasNext()) {
				final Layers.INewItemListener newI = newIiter.next();
				newI.newItem(trkWrapper, thisFix, rf.theSymbology);
			}
		}
		return res;

	}

	private HiResDate processSensorContactWrapper(final SensorContactWrapper sw) {
		final HiResDate res = sw.getTime();

		SensorWrapper thisSensor = null;

		// do we have a sensor capable of handling this contact?
		final String sensorName = sw.getSensorName();
		String trackName = sw.getTrackName();
		Object val = getLayerFor(trackName);

		// if we failed to get the trackname, try shortening it -
		// it may have been mangled by BabelFish
		if (val == null) {
			if (trackName.length() > 6) {
				final String tmpTrackName = trackName.substring(0, 6);
				val = getLayerFor(tmpTrackName);

				if (val != null) {
					// ok, adopt this track name
					trackName = tmpTrackName;
				}
			}
		}

		// so, we've found a track - see if it holds this sensor
		// SPECIAL HANDLING: it may actually still be a null. This is ok,
		// because post-load we invite the user to select
		// the parent track for these "null" tracks.
		final TrackWrapper theTrack = (TrackWrapper) val;

		Vector<SensorWrapper> thisTrackSensors = _pendingSensors.get(theTrack);

		if (thisTrackSensors == null) {
			thisTrackSensors = new Vector<SensorWrapper>();
			_pendingSensors.put(theTrack, thisTrackSensors);
		}

		final Iterator<SensorWrapper> iter = thisTrackSensors.iterator();

		// step through this track' sensors
		if (iter != null) {
			while (iter.hasNext()) {
				final SensorWrapper sensorw = iter.next();

				// is this our sensor?
				if (sensorw.getName().equals(sensorName)) {
					// cool, drop out
					thisSensor = sensorw;
					break;
				}
			} // looping through the sensors
		} // whether there are any sensors

		// did we find it?
		if (thisSensor == null) {
			// then create it
			thisSensor = new SensorWrapper(sensorName);

			// set it's colour to the colour of the first data point
			thisSensor.setColor(sw.getColor());

			// also set it's name
			thisSensor.setTrackName(sw.getTrackName());

			// oh, and the track
			thisSensor.setHost(theTrack);

			// ok, now remember it
			thisTrackSensors.add(thisSensor);
		}

		// so, we now have the wrapper. have a look to see if the colour
		// of this data item is the same
		// as the sensor - in which case we will erase the colour for
		// this data item so that it always takes the colour of it's parent
		if (sw.getColor().equals(thisSensor.getColor())) {
			// clear the colour - so it takes it form it's parent
			sw.setColor(null);
		}

		// now add the new contact to this sensor
		thisSensor.add(sw);

		return res;
	}

	/**
	 * parse this line
	 *
	 * @param theLine the line to parse
	 * @throws ParseException
	 */
	public HiResDate readLine(final String theLine) throws IOException, ParseException {
		HiResDate res = null;

		// ok, trim any leading/trailing whitespace
		final String line = theLine.trim();

		// is this line invalid
		if (line.length() <= 0) {
			return null;
		}

		// is it a setting for the plot?
		if (_plotSettings != null && RepSettings.isSettingLine(line)) {
			readSetting(line);
			return null;
		}

		// what type of item is this?
		final PlainLineImporter thisOne = getImporterFor(line);

		// check that we have found an importer
		if (thisOne == null) {
			// just check it wasn't a comment
			if (line.startsWith(";;")) {
				// don't bother, it's just a comment
			} else {
				MWC.Utilities.Errors.Trace.trace("Annotation type not recognised for:" + line, false);
				_importProblems.add(_currentLine, "Line type not recognised", line);
			}
			return null;
		}

		// now read it in.
		final Object thisObject = thisOne.readThisLine(line);

		// the line importers return null if they can't read the line. Extension
		// importers store their data themselves, and always return null
		if (thisObject == null && !(thisOne instanceof ExtensibleLineImporter)) {
			final String type = thisOne.getYourType() == null ? "" : thisOne.getYourType().trim();
			_importProblems.add(_currentLine, "Couldn't read " + (type.isEmpty() ? "position" : type) + " line", line);
			return null;
		}
		_dataRead = true;

		// see if we are going to do any special processing

		// is this a fix?
		if (thisObject instanceof ReplayFix) {
			_positionsRead = true;
			res = processReplayFix((ReplayFix) thisObject);
		} else if (thisObject instanceof IDynamicShapeWrapper) {
			proccessShapeWrapper(thisOne, thisObject);
			final IDynamicShapeWrapper thisWrapper = (IDynamicShapeWrapper) thisObject;
			final String trackName = thisWrapper.getTrackName();
			DynamicShapeLayer dsl = (DynamicShapeLayer) getLayerFor(trackName);
			if (dsl == null) {
				dsl = new DynamicShapeLayer();
				dsl.setName(trackName);
				addLayer(dsl);
			}
			addToLayer(thisWrapper, dsl);
		} else if (thisObject instanceof SensorContactWrapper) {
			res = processSensorContactWrapper((SensorContactWrapper) thisObject);
		} else if (thisObject instanceof CompositeTrackWrapper) {
			// ok, add this new track
			addLayer((Layer) thisObject);
		} else if (thisObject instanceof PlanningSegment) {
			final PlanningSegment ps = (PlanningSegment) thisObject;

			final String trackName = ps.getParentName();
			final Layer track = getLayerFor(trackName, false);
			if (track == null) {
				noteMissingHost("planning leg", trackName);
				Application.logError2(ToolParent.INFO,
						"Failed to find track origin for planning segment. Track titled:" + trackName, null);
			} else {
				if (track instanceof CompositeTrackWrapper) {
					final CompositeTrackWrapper comp = (CompositeTrackWrapper) track;
					comp.add(ps);
				} else {
					Application.logError2(ToolParent.INFO,
							"Track for this leg isn't planning leg. Track titled:" + trackName, null);
				}
			}
		} else if (thisObject instanceof DynamicTrackShapeWrapper) {
			res = processDynamicShapeWrapper((DynamicTrackShapeWrapper) thisObject);
		} else if (thisObject instanceof TMAContactWrapper) {
			res = processContactWrapper((TMAContactWrapper) thisObject);
		} else if (thisObject instanceof ImportState.StateLine) {
			final ImportState.StateLine state = (ImportState.StateLine) thisObject;
			res = state.getTime();
			keepState(state, line);
		} else if (thisObject instanceof NarrativeEntry) {
			final NarrativeEntry entry = (NarrativeEntry) thisObject;

			// remember the dtg
			res = entry.getDTG();

			// have we got a narrative wrapper?
			Layer dest = getLayerFor(NARRATIVE_LAYER);
			if (dest == null) {
				dest = new NarrativeWrapper(NARRATIVE_LAYER);
				addLayer(dest);
			}

			// ok, can we provide a track color for it?
			final String source = entry.getTrackName();
			final Layer host = getLayerFor(source);
			if (host instanceof TrackWrapper) {
				final TrackWrapper tw = (TrackWrapper) host;
				entry.setColor(tw.getColor());
			}

			addToLayer(entry, dest);
		} else if (thisObject instanceof INewItemListener) {
			getLayers().addNewItemListener((INewItemListener) thisObject);
		}

		// ////////
		// PlainWrapper is our "fallback" operator, so it's important to leave it
		// to last
		// ////////
		else if (thisObject instanceof PlainWrapper) {

			// create the wrapper for this annotation
			final PlainWrapper thisWrapper = (PlainWrapper) thisObject;

			// remember the dtg
			if (thisWrapper instanceof Watchable) {
				final Watchable wat = (Watchable) thisWrapper;
				res = wat.getTime();
			}

			if (thisObject instanceof ShapeWrapper) {
				proccessShapeWrapper(thisOne, thisObject);
			}

			// see if the shape symbology specifies a layer
			String targetLayer = targetLayerFor(thisOne.getSymbology());

			if (targetLayer == null) {
				targetLayer = ANNOTATION_LAYER;
			}

			// ok, get that layer
			Layer dest = getLayerFor(targetLayer);

			// does it exist?
			if (dest == null) {
				// nope, create it
				dest = createLayer(targetLayer);
				addLayer(dest);
			}

			addToLayer(thisWrapper, dest);

		} else if (thisObject instanceof TrackSplitOrder) {

			/**
			 * This has been disabled intentionally due this:
			 * https://github.com/debrief/debrief/pull/4934#issuecomment-669393732
			 */

			// Ok, we need to find out where we need to split the track.

			/*
			 * final TrackSplitOrder trackSplitOrder = (TrackSplitOrder) thisObject; //
			 * Let's get the track first.
			 *
			 * final TrackWrapper track = (TrackWrapper)
			 * getLayerFor(trackSplitOrder.getTrackName()); final Watchable[] nearest =
			 * track.getNearestTo(trackSplitOrder.getDTG());
			 *
			 * if (nearest.length >= 1 && nearest[0] instanceof FixWrapper) {
			 * track.splitTrack((FixWrapper) nearest[0],
			 * nearest[0].getTime().greaterThanOrEqualTo(trackSplitOrder.getDTG())); }
			 */

		}

		return res;
	}

	/** a setting from this file, or else from one loaded into the plot earlier */
	private Object currentSetting(final Setting setting) {
		final Object res = _fileSettings.get(setting);
		return res != null || _plotSettings == null ? res : _plotSettings.get(setting);
	}

	/** the import interval to use, or null. DR tracks don't have one */
	private Long intervalSetting() {
		return IMPORT_AS_DR.equals(currentSetting(Setting.IMPORT_MODE)) ? null
				: (Long) currentSetting(Setting.IMPORT_INTERVAL);
	}

	/** the import settings from the interval setting, or null if there isn't one */
	private ImportSettings importSettingsForExistingTrack() {
		final Long interval = intervalSetting();
		return interval == null ? null : new ImportSettings(IMPORT_AS_OTG, interval);
	}

	/**
	 * the import mode for a new track. Settings in the REP file take the place of
	 * the preference
	 */
	private String importModeForNewTrack() {
		final String mode = (String) currentSetting(Setting.IMPORT_MODE);
		if (mode != null) {
			return mode;
		}
		// only OTG has an interval. No parent is probably a headless test
		return intervalSetting() != null || _myParent == null ? IMPORT_AS_OTG
				: _myParent.getProperty(TRACK_IMPORT_MODE);
	}

	/** the import interval for a new track: all positions, if just the mode is set */
	private String importIntervalForNewTrack() {
		final Long interval = intervalSetting();
		if (interval != null) {
			return interval.toString();
		}
		return currentSetting(Setting.IMPORT_MODE) != null || _myParent == null ? "0"
				: _myParent.getProperty(RESAMPLE_FREQUENCY);
	}

	/** read a ;;DEBRIEF_SETTING: line. If it's wrong, say so and carry on */
	private void readSetting(final String line) {
		final RepSettings single = new RepSettings();
		final Setting setting;
		try {
			setting = single.read(line);
		} catch (final IllegalArgumentException e) {
			_importProblems.add(_currentLine, e.getMessage(), line);
			return;
		}

		if (setting.isForImport() && _positionsRead) {
			_importProblems.add(_currentLine, setting.getName() + " must come before the first position", line);
			return;
		}

		_fileSettings.putAll(single);
		if (setting == Setting.WATCH_FILE) {
			_watchLine = _currentLine;
			_watchText = line;
		}
		if (setting == Setting.IMPORT_INTERVAL) {
			_intervalLine = _currentLine;
			_intervalText = line;
		}

		// DR tracks can't be resampled
		if (setting.isForImport() && IMPORT_AS_DR.equals(currentSetting(Setting.IMPORT_MODE))
				&& _fileSettings.get(Setting.IMPORT_INTERVAL) != null) {
			_fileSettings.remove(Setting.IMPORT_INTERVAL);
			_importProblems.add(_intervalLine, "import_interval can't be used with DR import", _intervalText);
		}
	}

	/**
	 * act on ;;DEBRIEF_SETTING: lines, rather than treating them as comments
	 *
	 * @param settings the settings of the plot that files are loaded into. Those for
	 *                 importing are used, and those in each file are added. Null to
	 *                 ignore settings
	 */
	public void setPlotSettings(final RepSettings settings) {
		_plotSettings = settings;
	}

	/**
	 * the settings in the file that was just loaded, for the caller to apply to its
	 * plot. They're only given once, so that they can't be applied to another plot
	 *
	 * @return the settings, may be null
	 */
	public RepSettings takeLoadedSettings() {
		final RepSettings res = _loadedSettings;
		_loadedSettings = null;
		return res;
	}

	/**
	 * the answers used for the last file: how its positions were imported. Keep
	 * them to load the file again without asking (#1793)
	 *
	 * @return the answers, or null if the file had no positions
	 */
	public ImportSettings getImportSettings() {
		return _importSettings;
	}

	/**
	 * use these answers in place of asking the user, as when a file is loaded again
	 * (#1793)
	 *
	 * @param settings the answers, or null to ask as usual
	 */
	public void setFixedImportSettings(final ImportSettings settings) {
		_fixedSettings = settings;
	}

	/** hold the values on a STATE line until the whole file is read (#1415) */
	private void keepState(final ImportState.StateLine state, final String line) {
		for (final String fault : state.getFaults()) {
			_importProblems.add(_currentLine, "State value not loaded, " + fault, line);
		}
		final String trackName = state.getTrackName();
		_pendingStateLines.merge(trackName, 1, Integer::sum);
		final Map<String, PendingSeries> track = _pendingStates.computeIfAbsent(trackName,
				k -> new LinkedHashMap<String, PendingSeries>());
		final long time = state.getTime().getDate().getTime();
		for (final ImportState.StateValue value : state.getValues()) {
			final PendingSeries series = track.computeIfAbsent(value.getName(), k -> new PendingSeries(value.getUnits()));
			if (series.units.equals(value.getUnits())) {
				series.readings.add(new Reading(time, value.getValue()));
			} else {
				_importProblems.add(_currentLine, "State value not loaded, " + value.getName() + " is in \""
						+ value.getUnits() + "\", but earlier lines for " + trackName + " use \"" + series.units + "\"",
						line);
			}
		}
	}

	/**
	 * store the state values that have been read, now that the tracks are loaded.
	 * An import of a whole file does this itself. Call it after giving lines to
	 * {@link #readLine(String)} one at a time (#1415)
	 */
	public void storePendingStates() {
		for (final Map.Entry<String, Map<String, PendingSeries>> entry : _pendingStates.entrySet()) {
			final String trackName = entry.getKey();
			Layer layer = getLayerFor(trackName);
			// a name may have been shortened, as for sensor lines
			if (layer == null && trackName.length() > 6) {
				layer = getLayerFor(trackName.substring(0, 6));
			}
			if (!(layer instanceof LightweightTrackWrapper)) {
				noteMissingHost("state", trackName, _pendingStateLines.getOrDefault(trackName, 1));
				continue;
			}
			final LightweightTrackWrapper track = (LightweightTrackWrapper) layer;
			final PlatformStates states = PlatformStates.of(track);
			for (final Map.Entry<String, PendingSeries> series : entry.getValue().entrySet()) {
				final PendingSeries pending = series.getValue();
				final StateKey key = new StateKey(series.getKey(), pending.units);
				if (!states.merge(key, pending.readings)) {
					final int n = pending.readings.size();
					_importProblems.add(n + " " + key.getName() + " reading" + (n == 1 ? "" : "s") + " for "
							+ track.getName() + " not loaded: they're in \"" + pending.units
							+ "\", but the plot already holds " + key.getName() + " in \""
							+ states.unitsOf(key.getName()) + "\"");
				}
			}
		}
		_pendingStates.clear();
		_pendingStateLines.clear();
	}

	/** count a line we dropped because its track isn't loaded */
	private void noteMissingHost(final String what, final String trackName) {
		noteMissingHost(what, trackName, 1);
	}

	/** count lines we dropped because their track isn't loaded */
	private void noteMissingHost(final String what, final String trackName, final int lines) {
		_missingHosts.merge(what + "\u0000" + trackName, lines, Integer::sum);
	}

	/** one problem per missing track, saying how many lines it cost */
	private void reportMissingHosts() {
		for (final Map.Entry<String, Integer> entry : _missingHosts.entrySet()) {
			final String[] parts = entry.getKey().split("\u0000", 2);
			final int n = entry.getValue();
			_importProblems.add(n + " " + parts[0] + " line" + (n == 1 ? "" : "s") + " not loaded: track \"" + parts[1]
					+ "\" isn't in the plot. Load that track first, then this file.");
		}
		_missingHosts.clear();
	}

	/**
	 * actually store the sensor data in its parent object
	 *
	 */
	public void storePendingSensors() {
		// ok, actually add the sensors to their parents now
		final Iterator<TrackWrapper> tIter = _pendingSensors.keySet().iterator();
		while (tIter.hasNext()) {
			final TrackWrapper trackWrapper = tIter.next();
			final Iterator<SensorWrapper> iter = _pendingSensors.get(trackWrapper).iterator();
			while (iter.hasNext()) {
				final SensorWrapper thisS = iter.next();

				// find the track
				final TrackWrapper parent = thisS.getHost();

				// now formally add the sensor, if we can
				if (parent != null) {
					parent.add(thisS);
				} else {
					// SPECIAL HANDLING - the user may have declined
					// to assign the sensor to a track, in which case
					// we just skip the assignent
					Application.logError2(ToolParent.INFO, "Not storing sensor, track not found", null);
				}
			}
		}

	}

	/**
	 * examine the sybmology, to see if a target layer is specified. If it isn't
	 * just put it into the annotations layer
	 *
	 * @param thisOne
	 * @return the name of the layer to use
	 */
	final private String targetLayerFor(final String sym) {
		// what are we looking for?
		final String LAYER_PREFIX = "LAYER";

		// check the symbology
		return getThisSymProperty(sym, LAYER_PREFIX);
	}

}
