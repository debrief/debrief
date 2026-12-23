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

import java.io.File;
import java.util.ArrayList;
import java.util.List;

import com.bbn.openmap.io.FormatException;
import com.bbn.openmap.layer.vpf.CoordFloatString;
import com.bbn.openmap.layer.vpf.CoverageAttributeTable;
import com.bbn.openmap.layer.vpf.DcwRecordFile;
import com.bbn.openmap.layer.vpf.TileDirectory;

import MWC.GenericData.WorldLocation;

/**
 * reads the positions of a VPF point feature (wells, spot heights and the
 * like). The version of OpenMap we use only draws lines, areas and text, so we
 * read the points ourselves: the feature table gives the tile and the node in
 * that tile, and the node table gives the position.
 */
final class PointFeatureReader {

	/**
	 * the columns of a point feature table that can name its node
	 */
	private static final String[][] NODE_COLUMNS = { { "end_id", "end" }, { "cnd_id", "cnd" } };

	/**
	 * find a VPF table, whose name may or may not end in a dot
	 */
	private static String tableFile(final String folder, final String name) {
		for (final String candidate : new String[] { name, name + ".", name.toUpperCase(),
				name.toUpperCase() + "." }) {
			final File file = new File(folder, candidate);
			if (file.isFile()) {
				return file.getPath();
			}
		}
		return null;
	}

	/**
	 * @param coveragePath the folder holding the coverage
	 * @param cat          the library's coverage table, for the tiles
	 * @param feature      the feature class, such as "elevp"
	 * @return the positions, or an empty list if this isn't a point feature with
	 *         data
	 */
	static List<WorldLocation> read(final String coveragePath, final CoverageAttributeTable cat,
			final String feature) throws FormatException {
		final List<WorldLocation> res = new ArrayList<WorldLocation>();
		final String tablePath = tableFile(coveragePath, feature + ".pft");
		if (tablePath == null) {
			return res;
		}

		final DcwRecordFile table = new DcwRecordFile(tablePath);
		try {
			int nodeCol = -1;
			String nodeTable = null;
			for (final String[] option : NODE_COLUMNS) {
				nodeCol = table.whatColumn(option[0]);
				if (nodeCol >= 0) {
					nodeTable = option[1];
					break;
				}
			}
			if (nodeCol < 0) {
				return res;
			}
			final int tileCol = table.whatColumn("tile_id");

			String openTile = null;
			DcwRecordFile nodes = null;
			int coordCol = -1;
			final List<Object> row = new ArrayList<Object>();
			final List<Object> nodeRow = new ArrayList<Object>();
			try {
				while (table.parseRow(row)) {
					String tileFolder = coveragePath;
					if (tileCol >= 0 && cat != null && cat.isTiledCoverage()) {
						final TileDirectory tile = cat.getTileWithID(((Number) row.get(tileCol)).intValue());
						if (tile == null) {
							continue;
						}
						tileFolder = new File(coveragePath, tile.toString()).getPath();
					}
					if (!tileFolder.equals(openTile)) {
						if (nodes != null) {
							nodes.close();
							nodes = null;
						}
						openTile = tileFolder;
						final String nodePath = tableFile(tileFolder, nodeTable);
						if (nodePath != null) {
							nodes = new DcwRecordFile(nodePath);
							coordCol = nodes.whatColumn("coordinate");
						}
					}
					if (nodes == null || coordCol < 0) {
						continue;
					}
					if (nodes.getRow(nodeRow, ((Number) row.get(nodeCol)).intValue())) {
						final Object coords = nodeRow.get(coordCol);
						if (coords instanceof CoordFloatString) {
							final CoordFloatString point = (CoordFloatString) coords;
							res.add(new WorldLocation(point.getYasFloat(0), point.getXasFloat(0), 0));
						}
					}
				}
			} finally {
				if (nodes != null) {
					nodes.close();
				}
			}
		} finally {
			table.close();
		}
		return res;
	}

	private PointFeatureReader() {
	}
}
