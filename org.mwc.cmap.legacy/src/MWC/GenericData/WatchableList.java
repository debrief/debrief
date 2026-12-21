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

package MWC.GenericData;

import static MWC.Utilities.Errors.Testing.Checks.assertEquals;
import static MWC.Utilities.Errors.Testing.Checks.assertTrue;

import java.util.Collection;

// Copyright MWC 1999, Debrief 3 Project

import MWC.GUI.Editable;

public interface WatchableList extends ColoredWatchable, Editable {
	/**********************************************************************
	 * embedded class for testing watchable lists. Used in support of JUnit testing
	 *********************************************************************/
	public abstract class TestWatchables {
		/**
		 * test an instance of this class
		 *
		 */
		public final void doTest() {
			// test without dates
			final WatchableList noDates = getNullDates();

			// test filter list to
			noDates.filterListTo(new HiResDate(2000), new HiResDate(3000));
			assertTrue(noDates.getVisible(), "item wasn't filtered");

			// test get items between
			Collection<Editable> coll = noDates.getItemsBetween(new HiResDate(2000), new HiResDate(3000));
			assertTrue(coll.size() == 1, "all items were returned");

			// test get nearest to
			MWC.GenericData.Watchable[] nearest = noDates.getNearestTo(new HiResDate(3000, 0));
			assertEquals(1, nearest.length, "return itself when no DTG present");

			// test get start DTG
			assertEquals(null, noDates.getStartDTG(), "no start DTG");

			// test get end DTG
			assertEquals(null, noDates.getEndDTG(), "no end DTG");

			// test start date only
			final WatchableList startOnly = getStartDateOnly(new HiResDate(2500));

			// test filter list to
			startOnly.filterListTo(new HiResDate(2000), new HiResDate(3000));
			assertTrue(startOnly.getVisible(), "item was filtered");
			startOnly.filterListTo(new HiResDate(4000), new HiResDate(5000));
			assertTrue(!startOnly.getVisible(), "item wasn't filtered");
			startOnly.filterListTo(new HiResDate(1000), new HiResDate(2000));
			assertTrue(!startOnly.getVisible(), "item wasn't filtered");
			startOnly.filterListTo(new HiResDate(2000), new HiResDate(3000));
			assertTrue(startOnly.getVisible(), "item was filtered");

			// test get items between
			coll = startOnly.getItemsBetween(new HiResDate(2000), new HiResDate(3000));
			assertTrue(coll != null, "items were returned");
			if (coll != null)
				assertTrue(coll.size() == 1, "items were returned");
			coll = startOnly.getItemsBetween(new HiResDate(4000), new HiResDate(6000));
			assertTrue(coll == null, "no items were returned");
			coll = startOnly.getItemsBetween(new HiResDate(1000), new HiResDate(2000));
			assertTrue(coll == null, "no items were returned");

			// test get nearest to
			nearest = startOnly.getNearestTo(new HiResDate(3000));
			assertEquals(nearest[0], startOnly, "nearest item found");
			assertEquals(nearest.length, 1, "nearest item found");

			// test get start DTG
			assertEquals(2500, startOnly.getStartDTG().getDate().getTime(), "no start DTG");

			// test get end DTG
			assertEquals(null, startOnly.getEndDTG(), "no end DTG");

			// test with dates
			final WatchableList withDates = getBothDates(new HiResDate(2500), new HiResDate(2700));

			// test filter list to
			withDates.filterListTo(new HiResDate(2000), new HiResDate(3000));
			assertTrue(withDates.getVisible(), "item was filtered");
			withDates.filterListTo(new HiResDate(4000), new HiResDate(5000));
			assertTrue(!withDates.getVisible(), "item wasn't filtered");
			withDates.filterListTo(new HiResDate(1000), new HiResDate(2000));
			assertTrue(!withDates.getVisible(), "item wasn't filtered");
			withDates.filterListTo(new HiResDate(2000), new HiResDate(3000));
			assertTrue(withDates.getVisible(), "item was filtered");

			// test get items between
			coll = withDates.getItemsBetween(new HiResDate(2000), new HiResDate(3000));
			assertTrue(coll != null, "items were returned");
			if (coll != null)
				assertTrue(coll.size() == 1, "items were returned");
			coll = withDates.getItemsBetween(new HiResDate(4000), new HiResDate(6000));
			assertTrue(coll == null, "no items were returned");
			coll = withDates.getItemsBetween(new HiResDate(1000), new HiResDate(2000));
			assertTrue(coll == null, "no items were returned");

			// test get nearest to
			nearest = withDates.getNearestTo(new HiResDate(2600));
			assertEquals(nearest.length, 1, "nearest item found");
			assertEquals(nearest[0], withDates, "nearest item found");
			nearest = withDates.getNearestTo(new HiResDate(1100));
			assertEquals(nearest.length, 0, "nearest item found");
			nearest = withDates.getNearestTo(new HiResDate(5100));
			assertEquals(nearest.length, 0, "nearest item found");

			// test get start DTG
			assertEquals(2500, withDates.getStartDTG().getDate().getTime(), "start DTG");

			// test get end DTG
			assertEquals(2700, withDates.getEndDTG().getDate().getTime(), "end DTG");
		}

		/**
		 * get an example of this kind of list with both dates set
		 *
		 * @return
		 */
		public abstract WatchableList getBothDates(HiResDate startDate, HiResDate endDate);

		/**
		 * get an example of this kind of list with no dates set
		 *
		 * @return
		 */
		public abstract WatchableList getNullDates();

		/**
		 * get an example of this kind of list with only start date set
		 *
		 * @return
		 */
		public abstract WatchableList getStartDateOnly(HiResDate startDate);
	}

	/**
	 * the name of the property change event to fire should this object get filtered
	 *
	 */
	public static final String FILTERED_PROPERTY = "WATCHABLE_FILTERED";

	/**
	 * the time threshold around a Watchable to decide if it is visible or not
	 * (value in micros)
	 */
	public static final long TIME_THRESHOLD = 120000000; // 2 minutes

	/**
	 * static instance of "null return" for getNearestTo(), when no items found
	 *
	 */
	public static final Watchable[] EMPTY_WATCHABLE_LIST = new Watchable[] {};

	/**
	 * filter the list to the specified time period
	 */
	public void filterListTo(HiResDate start, HiResDate end);

	/**
	 * find out the total area covered by this list
	 */
	public MWC.GenericData.WorldArea getBounds();

	/**
	 * get the end DTG of this list
	 *
	 * @return the end DTG, or -1 if not time-related
	 */
	public HiResDate getEndDTG();

	/**
	 * return the set of items which fall inside the indicated period. If an items
	 * has an "alive" period which overlaps this period then it will be returned. If
	 * the item has no time set, then return it as being valid
	 */
	public Collection<Editable> getItemsBetween(HiResDate start, HiResDate end);

	/**
	 * get the name of this list
	 *
	 * @return the name of this list
	 */
	@Override
	public String getName();

	/**
	 * get the watchable in this list nearest to the specified DTG. If the watchable
	 * list has start/finish times, only return a fix if the DTG supplied is during
	 * the "live" period of the watchables. If not DTG is present, or an invalid DTG
	 * is requested ,return all valid points
	 *
	 * @param DTG to search for
	 * @return the nearest Watchable, or EMPTY_WATCHABLE_LIST if empty
	 */
	public Watchable[] getNearestTo(HiResDate DTG);

	/**
	 * find out the symbol to use for plotting this list in Snail mode
	 */
	public MWC.GUI.Shapes.Symbols.PlainSymbol getSnailShape();

	/**
	 * get the start DTG of this list
	 *
	 * @return the start DTG, or -1 if not time-related
	 */
	public HiResDate getStartDTG();

	/**
	 * find out if this object is visible
	 *
	 * @return yes/no for visible
	 */
	public boolean getVisible();
}