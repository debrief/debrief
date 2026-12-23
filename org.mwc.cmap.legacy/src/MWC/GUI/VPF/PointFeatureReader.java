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
	 * the node table of one tile at a time, opened as the rows reach it
	 */
	private static final class NodeTables {
		private final String _nodeTable;
		private String _openFolder;
		private DcwRecordFile _nodes;
		private int _coordCol = -1;
		private final List<Object> _row = new ArrayList<Object>();

		NodeTables(final String nodeTable) {
			_nodeTable = nodeTable;
		}

		void close() {
			if (_nodes != null) {
				_nodes.close();
				_nodes = null;
			}
		}

		/**
		 * @return the position of this node in this tile folder, or null
		 */
		WorldLocation position(final String folder, final int node) throws FormatException {
			if (!folder.equals(_openFolder)) {
				close();
				_openFolder = folder;
				final String path = tableFile(folder, _nodeTable);
				if (path != null) {
					_nodes = new DcwRecordFile(path);
					_coordCol = _nodes.whatColumn("coordinate");
				}
			}
			if (_nodes == null || _coordCol < 0 || !_nodes.getRow(_row, node)) {
				return null;
			}
			final Object coords = _row.get(_coordCol);
			if (!(coords instanceof CoordFloatString)) {
				return null;
			}
			final CoordFloatString point = (CoordFloatString) coords;
			return new WorldLocation(point.getYasFloat(0), point.getXasFloat(0), 0);
		}
	}

	/**
	 * @return the column naming each row's node, and the node table it is in, or
	 *         null if there isn't one
	 */
	private static String[] nodeColumn(final DcwRecordFile table) {
		for (final String[] option : NODE_COLUMNS) {
			if (table.whatColumn(option[0]) >= 0) {
				return option;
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
			final String[] node = nodeColumn(table);
			if (node != null) {
				readRows(table, table.whatColumn(node[0]), new NodeTables(node[1]), coveragePath,
						cat != null && cat.isTiledCoverage() ? cat : null, res);
			}
		} finally {
			table.close();
		}
		return res;
	}

	private static void readRows(final DcwRecordFile table, final int nodeCol, final NodeTables nodes,
			final String coveragePath, final CoverageAttributeTable tiles, final List<WorldLocation> res)
			throws FormatException {
		final int tileCol = table.whatColumn("tile_id");
		final List<Object> row = new ArrayList<Object>();
		try {
			while (table.parseRow(row)) {
				final String folder = tileFolder(coveragePath, tiles, tileCol, row);
				final WorldLocation loc = folder == null ? null
						: nodes.position(folder, ((Number) row.get(nodeCol)).intValue());
				if (loc != null) {
					res.add(loc);
				}
			}
		} finally {
			nodes.close();
		}
	}

	/**
	 * @return the folder holding this row's tile, or null if its tile is unknown
	 */
	private static String tileFolder(final String coveragePath, final CoverageAttributeTable tiles,
			final int tileCol, final List<Object> row) {
		if (tiles == null || tileCol < 0) {
			return coveragePath;
		}
		final TileDirectory tile = tiles.getTileWithID(((Number) row.get(tileCol)).intValue());
		return tile == null ? null : new File(coveragePath, tile.toString()).getPath();
	}

	private PointFeatureReader() {
	}
}
