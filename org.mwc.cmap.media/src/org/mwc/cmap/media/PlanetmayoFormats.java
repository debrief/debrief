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

package org.mwc.cmap.media;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;

import org.eclipse.nebula.widgets.formattedtext.DateTimeFormatter;
import org.mwc.cmap.media.utility.DateUtils;

import MWC.Utilities.TextFormatting.GMTDateFormat;

public class PlanetmayoFormats {
	private static final String DATE_FORMAT_PATTERN = "yyyy-MM-dd HH:mm:ss";
	private static final String TIME_FORMAT_PATTERN = "HH:mm:ss";
	private static final String FILE_NAME_FORMAT_PATTERN = "yyyyMMdd_HHmmss";

	private static SimpleDateFormat DATE_FORMAT = new GMTDateFormat(DATE_FORMAT_PATTERN);
	private static SimpleDateFormat TIME_FORMAT = new GMTDateFormat(TIME_FORMAT_PATTERN);
	private static SimpleDateFormat FILE_NAME_FORMAT = new GMTDateFormat(FILE_NAME_FORMAT_PATTERN);
	/** made on first use: only the test harness view needs it */
	private static DateTimeFormatter DATE_TIME_FORMATTER;

	private static final String[] supportedImageFormats = { "png", "jpg", "jpeg", "tif", "tiff" };

	/**
	 * file types the Media Player opens. The Open dialog, dropping a file on the
	 * player or a plot, and the Navigator's "View in media player" item all use
	 * this one list (#5366).
	 */
	private static final String[] supportedMediaFormats = { "avi", "vob", "mp4", "mov", "mpeg", "mpg", "flv", "wmv",
			"mp3", "wma", "wav" };

	private static PlanetmayoFormats instance;

	static {
	}

	public static PlanetmayoFormats getInstance() {
		if (instance == null) {
			synchronized (PlanetmayoFormats.class) {
				if (instance == null) {
					instance = new PlanetmayoFormats();
				}
			}
		}
		return instance;
	}

	public String encodeDateInFileName(final Date date, final String extension) {
		if (date == null) {
			throw new IllegalArgumentException("date can't be null");
		}
		return getFilenameFormat().format(date) + "." + extension;
	}

	public SimpleDateFormat getDateFormat() {
		return DATE_FORMAT;
	}

	public synchronized DateTimeFormatter getDateTimeFormatter() {
		if (DATE_TIME_FORMATTER == null) {
			DATE_TIME_FORMATTER = new DateTimeFormatter(DATE_FORMAT_PATTERN);
		}
		return DATE_TIME_FORMATTER;
	}

	private SimpleDateFormat getFilenameFormat() {
		return FILE_NAME_FORMAT;
	}

	public String[] getSupportedImageFormats() {
		return supportedImageFormats.clone();
	}

	public SimpleDateFormat getTimeFormat() {
		return TIME_FORMAT;
	}

	/** filters for the Media Player's Open dialog: each media type, then "*.*" */
	public String[] getMediaFileFilters() {
		final String[] res = new String[supportedMediaFormats.length + 1];
		for (int i = 0; i < supportedMediaFormats.length; i++) {
			res[i] = "*." + supportedMediaFormats[i];
		}
		res[supportedMediaFormats.length] = "*.*";
		return res;
	}

	/** whether the Media Player handles this file, judged by its extension */
	public boolean isSupportedMedia(final String fileName) {
		final int dot = fileName == null ? -1 : fileName.lastIndexOf('.');
		if (dot <= 0) {
			return false;
		}
		final String extension = fileName.substring(dot + 1);
		for (final String format : supportedMediaFormats) {
			if (format.equalsIgnoreCase(extension)) {
				return true;
			}
		}
		return false;
	}

	public boolean isSupportedImage(String imageName) {
		if (imageName == null) {
			return false;
		}
		imageName = imageName.toLowerCase();
		for (final String supportedFormat : supportedImageFormats) {
			if (imageName.endsWith(supportedFormat)) {
				return true;
			}
		}
		return false;
	}

	public Date parseDateFromFileName(String fileName) {
		final int extensionIndex = fileName.lastIndexOf('.');
		if (extensionIndex != -1) {
			fileName = fileName.substring(0, extensionIndex);
		}
		try {
			final StringBuilder fileNameFinal = new StringBuilder();
			final String[] dateTime = fileName.split("_");
			if (dateTime.length > 2) {
				fileNameFinal.append(dateTime[0]).append("_").append(dateTime[1]);
			} else {
				fileNameFinal.append(fileName);
			}
			final Date result = getFilenameFormat().parse(fileNameFinal.toString());
			DateUtils.removeMilliSeconds(result);
			return result;
		} catch (final ParseException ex) {
			return null;
		}
	}
}
