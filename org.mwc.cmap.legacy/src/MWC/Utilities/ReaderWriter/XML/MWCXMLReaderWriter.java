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
/*
 *    Debrief - the Open Source Maritime Analysis Application
 *    http://debrief.info
 *
 *    (C) 2000-2014, PlanetMayo Ltd
 *
 *    This library is free software; you can redistribute it and/or
 *    modify it under the terms of the Eclipse Public License v1.0
 *    (http://www.eclipse.org/legal/epl-v10.html)
 *
 *    This library is distributed in the hope that it will be useful,
 *    but WITHOUT ANY WARRANTY; without even the implied warranty of
 *    MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.
 */

package MWC.Utilities.ReaderWriter.XML;

import java.awt.Component;
import java.io.IOException;
import java.io.InputStream;
import java.io.InterruptedIOException;

import javax.swing.ProgressMonitorInputStream;
import javax.xml.parsers.ParserConfigurationException;
import javax.xml.parsers.SAXParser;

import org.xml.sax.InputSource;
import org.xml.sax.SAXException;
import org.xml.sax.SAXNotRecognizedException;
import org.xml.sax.SAXNotSupportedException;
import org.xml.sax.SAXParseException;

import MWC.GUI.Layers;
import MWC.GUI.Plottable;
import MWC.Utilities.ReaderWriter.ImportProblems;
import MWC.Utilities.ReaderWriter.PlainImporter;

/**
 * @author IAN MAYO
 * @version 1
 */
public class MWCXMLReaderWriter extends MWCXMLReader implements PlainImporter {
	protected class ModifiedProgressMonitorInputStream extends ProgressMonitorInputStream {
		private int override_nread = 0;

		public ModifiedProgressMonitorInputStream(final Component parentComponent, final Object message,
				final InputStream in) {
			super(parentComponent, message, in);
		}

		@Override
		public int read(final byte b[], final int off, final int len) throws IOException {
			final int nr = in.read(b, off, len);
			// no pop-up in a test run: on a Mac, starting AWT there can deadlock (see
			// ReaderMonitor.defaultProvider)
			if (nr > 0 && !Boolean.getBoolean("buildMode"))
				getProgressMonitor().setProgress(override_nread += nr);
			if (getProgressMonitor().isCanceled()) {
				_importCancelled = true;
				final InterruptedIOException exc = new InterruptedIOException("progress");
				throw exc;
			}
			return nr;
		}
	}

	/**
	 * utility class to create & configure our SAXParser for us. The parser is
	 * hardened against XML External Entity attacks: DOCTYPE declarations are
	 * rejected and external entities/DTDs are never loaded (see
	 * {@link SafeXMLFactory}).
	 *
	 * @return a configured parser
	 */
	static protected SAXParser getConfiguredParser() {
		SAXParser res = null;

		try {
			res = SafeXMLFactory.newSAXParser();
		} catch (final SAXException e) {
			System.err.println("could not set parser feature");
		} catch (final ParserConfigurationException e) {
			e.printStackTrace();
		}

		return res;

	}

	/**
	 * do an import using the indicated handler
	 *
	 * @throws SAXException
	 */
	static public void importThis(final MWCXMLReader theHandler, final String name, final InputStream is)
			throws SAXException {
		final MWCXMLReaderWriter xr = new MWCXMLReaderWriter();

		xr.importThis(name, is, theHandler);
	}

	/**
	 * flag which gets set when the user has cancelled the import process
	 */
	protected boolean _importCancelled;

	/**
	 * problems (malformed attributes) found during the last import
	 */
	private ImportProblems _importProblems = new ImportProblems();

	/**
	 * name of the file being imported, for problem reports
	 */
	private String _sourceName;

	/**
	 * the cleaning reader for the import in progress, if any, so its repairs can
	 * be reported
	 */
	private XmlCleaningReader _cleaningReader;

	/**
	 * @return the problems (malformed attributes, which were skipped) found during
	 *         the last import
	 */
	public ImportProblems getImportProblems() {
		return _importProblems;
	}

	/** Creates new XMLReaderWriter */
	public MWCXMLReaderWriter() {
		super("");
	}

	@Override
	public boolean canHandleThis(final String type) {
		// hey! we can't really handle anything!
		return false;
	}

	// ///////////////////////////////////////////////////////////////////
	//
	// ////////////////////////////////////////////////////////////////////

	/**
	 * read in this whole file
	 */
	@Override
	public boolean canImportThisFile(final String theFile) {
		boolean res = false;
		String theSuffix = null;
		final int pos = theFile.lastIndexOf(".");
		theSuffix = theFile.substring(pos, theFile.length()).toUpperCase();

		if (theSuffix.equals(".XML") | theSuffix.equals(".DPF"))
			res = true;

		return res;
	}

	protected void doImport(final InputSource is, final MWCXMLReader theHandler) throws PlainImporter.ImportException {
		// collect any malformed attributes, so we can tell the user at the end
		_importProblems = new ImportProblems();
		try {

			// Create SAX 2 parser...
			final SAXParser spf = getConfiguredParser();

			// put our plot handler into the chain
			theHandler.handleThis(spf.getXMLReader(), this);

			// start parsing
			MWCXMLReader.startCollectingProblems(_importProblems);
			try {
				spf.parse(is, theHandler);
			} finally {
				MWCXMLReader.stopCollectingProblems();
			}

			if (_cleaningReader != null && _cleaningReader.getRepairs() > 0) {
				_importProblems.add("Repaired " + _cleaningReader.getRepairs()
						+ " characters that XML does not allow (control characters, stray '&', or text saved in"
						+ " another encoding). Save the plot to keep the repaired version.");
			}

			// the rest of the data loaded, but let the user know what was skipped
			_importProblems.report("Import XML file", _sourceName != null ? _sourceName : "XML file");
		} catch (final SAXParseException se) {
			if (_importCancelled == true) {
				System.out.println("CANCELLED");
			} else {
				final int line = se.getLineNumber();
				final int col = se.getColumnNumber();
				final String msg = "Trouble reading input file at line:" + line + ", column:" + col;
				// MWC.Utilities.Errors.Trace.trace(se, msg);
				// MWC.GUI.Dialogs.DialogFactory.showMessage("Open Debrief file", msg);
				throw new ImportException(msg, se);
			}
		} catch (final SAXNotRecognizedException sre) {
			MWC.Utilities.Errors.Trace.trace(sre,
					"Unknown trouble with SAX parsing (not recognised):" + sre.getMessage());
			throw new ImportException("Unknown trouble with SAX parsing (not recognised): " + sre.getMessage(), sre);
		} catch (final SAXNotSupportedException spe) {
			MWC.Utilities.Errors.Trace.trace(spe, "Unknown trouble with SAX parsing (not supported)");
			throw new ImportException("Unknown trouble with SAX parsing (not supported): " + spe.getMessage(), spe);
		} catch (final SAXException spe) {
			MWC.Utilities.Errors.Trace.trace(spe, "Unknown trouble with SAX parsing (not supported)");
			throw new ImportException("Unknown trouble with SAX parsing (not supported): " + spe.getMessage(), spe);
		} catch (final IOException e) {
			MWC.Utilities.Errors.Trace.trace(e, "Errors parsing XML document");
			throw new ImportException("Parse Error: " + e.getMessage(), e);
		} catch (final RuntimeException e) {
			MWC.Utilities.Errors.Trace.trace(e, "Errors parsing XML document");
			throw new ImportException("Parse Error: " + e.getMessage(), e);
		}
	}

	@Override
	public void endExport(final Plottable item) {

	}

	/**
	 * export this item using this format
	 */
	@Override
	public void exportThis(final MWC.GUI.Plottable item) {
	}

	/**
	 * export this item using this format
	 */
	@Override
	public void exportThis(final String comment) {

	}

	@Override
	public void importThis(final String fName, final InputStream is) {
		// null implementation!
		throw new RuntimeException("importThis method not implemented!");
	}

	/**
	 * handle the import of XML data into an existing session
	 *
	 * @throws SAXException
	 */
	@Override
	public void importThis(final String fName, final InputStream is, final Layers theData) throws ImportException {
		if (theData == null) {
			importThis(fName, is);
		} else {
			// create a handler
			final MWCXMLReader handler = new LayersHandler(theData);

			// do the import
			importThis(fName, is, handler);

			//
			theData.fireModified(null);

		}
	}

	/**
	 * handle the import of XML data into an existing session
	 */
	@Override
	public void importThis(final String fName, final InputStream is, final Layers theData,
			final MonitorProvider provider) {
		if (theData == null) {
			importThis(fName, is);
		} else {
			// create a handler
			final MWCXMLReader handler = new LayersHandler(theData);

			// do the import
			importThis(fName, is, handler);

			//
			theData.fireModified(null);

		}
	}

	@Override

	public void importThis(final String fName, final InputStream is, final MonitorProvider provider) {
		importThis(fName, is);
	}

	/**
	 * handle the import of XML data into an existing session
	 *
	 * @throws SAXException
	 */
	public void importThis(final String fName, final InputStream is, final MWCXMLReader reader)
			throws PlainImporter.ImportException {

		// create progress monitor for this stream
		final ProgressMonitorInputStream po = new ModifiedProgressMonitorInputStream(null, "Opening " + fName, is);

		// initialise cancelled flag
		_importCancelled = false;

		// import the datafile into this set of layers. Read it through a cleaning
		// reader, so characters that XML forbids don't stop the plot opening
		// (#5112, #5012)
		_sourceName = fName;
		final XmlCleaningReader cleaned;
		try {
			cleaned = new XmlCleaningReader(po);
		} catch (final IOException e) {
			throw new ImportException("Parse Error: " + e.getMessage(), e);
		}
		_cleaningReader = cleaned;
		try {
			doImport(new InputSource(cleaned), reader);
		} finally {
			_cleaningReader = null;
		}

	}

	/**
	 * signal problem importing data
	 */
	@Override
	public void readError(final String fName, final int line, final String msg, final String thisLine) {

	}

	@Override
	public void startExport(final Plottable item) {

	}

}