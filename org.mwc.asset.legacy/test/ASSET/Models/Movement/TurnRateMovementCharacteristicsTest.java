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

package ASSET.Models.Movement;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import org.junit.jupiter.api.Test;

import MWC.GenericData.WorldAcceleration;
import MWC.GenericData.WorldDistance;
import MWC.GenericData.WorldSpeed;

/**
 * Pins the turn-rate behaviour shared by the helo and fixed-wing movement
 * characteristics.
 */
public class TurnRateMovementCharacteristicsTest {

	private static final double EPS = 1e-9;

	private static void checkTurnRateBehaviour(final ClimbRateCharacteristics chars, final double turnRate,
			final WorldSpeed climb, final WorldSpeed dive) {
		final MovementCharacteristics moves = (MovementCharacteristics) chars;
		assertEquals(turnRate, moves.calculateTurnRate(0), EPS, "turn rate at rest");
		assertEquals(turnRate, moves.calculateTurnRate(123.4), EPS, "turn rate at speed");
		assertEquals(90 / turnRate, moves.calculateTurnTime(10, -90), EPS, "turn time uses |course change|");
		assertEquals(2 * 50 / Math.toRadians(turnRate), moves.getTurningCircleDiameter(50), 1e-6,
				"turning circle at speed");
		assertEquals(2, moves.getTurningCircleDiameter(0), EPS, "hover turning circle");
		assertSame(climb, chars.getDefaultClimbSpeed(), "climb speed");
		assertSame(dive, chars.getDefaultDiveSpeed(), "dive speed");

		final WorldSpeed newClimb = new WorldSpeed(7, WorldSpeed.Kts);
		final WorldSpeed newDive = new WorldSpeed(9, WorldSpeed.Kts);
		chars.setDefaultClimbSpeed(newClimb);
		chars.setDefaultDiveSpeed(newDive);
		assertSame(newClimb, chars.getDefaultClimbSpeed(), "climb speed set");
		assertSame(newDive, chars.getDefaultDiveSpeed(), "dive speed set");
	}

	private static Object[] sampleArgs() {
		return new Object[] { new WorldAcceleration(1, WorldAcceleration.M_sec_sec),
				new WorldAcceleration(2, WorldAcceleration.M_sec_sec), new WorldSpeed(200, WorldSpeed.Kts),
				new WorldSpeed(20, WorldSpeed.Kts), new WorldSpeed(3, WorldSpeed.M_sec),
				new WorldSpeed(4, WorldSpeed.M_sec), new WorldDistance(3000, WorldDistance.YARDS),
				new WorldDistance(30, WorldDistance.YARDS), new WorldSpeed(5, WorldSpeed.M_sec),
				new WorldSpeed(6, WorldSpeed.M_sec) };
	}

	@Test
	public void testFixedWing() {
		final Object[] a = sampleArgs();
		final FixedWingMovementCharacteristics chars = new FixedWingMovementCharacteristics("fw",
				(WorldAcceleration) a[0], (WorldAcceleration) a[1], 0.5, (WorldSpeed) a[2], (WorldSpeed) a[3],
				(WorldSpeed) a[4], (WorldSpeed) a[5], (WorldDistance) a[6], (WorldDistance) a[7], 3,
				(WorldSpeed) a[8], (WorldSpeed) a[9]);
		assertEquals("fw", chars.getName());
		assertEquals(3, chars.getTurnRate(), EPS);
		checkTurnRateBehaviour(chars, 3, (WorldSpeed) a[8], (WorldSpeed) a[9]);
		chars.setTurnRate(6);
		assertEquals(6, chars.getTurnRate(), EPS);
		checkTurnRateBehaviour(chars, 6, chars.getDefaultClimbSpeed(), chars.getDefaultDiveSpeed());
		chars.setTurnRate(0);
		assertEquals(0, chars.calculateTurnTime(10, 90), EPS, "no turn rate, no turn time");
		assertEquals(2, chars.getTurningCircleDiameter(50), EPS, "no turn rate, hover circle");
	}

	@Test
	public void testFixedWingDeprecatedConstructor() {
		@SuppressWarnings("deprecation")
		final FixedWingMovementCharacteristics chars = new FixedWingMovementCharacteristics("fw", 1, 2, 0.5, 100,
				10, 3, 4, 3000, 30, 2.5, 5, 6);
		assertEquals(2.5, chars.getTurnRate(), EPS);
		assertEquals(5, chars.getDefaultClimbSpeed().getValueIn(WorldSpeed.M_sec), EPS);
		assertEquals(6, chars.getDefaultDiveSpeed().getValueIn(WorldSpeed.M_sec), EPS);
		assertEquals(100, chars.getMaxSpeed().getValueIn(WorldSpeed.M_sec), EPS);
	}

	@Test
	public void testHelo() {
		final Object[] a = sampleArgs();
		final HeloMovementCharacteristics chars = new HeloMovementCharacteristics("helo", (WorldAcceleration) a[0],
				(WorldAcceleration) a[1], 0.5, (WorldSpeed) a[2], (WorldSpeed) a[3], (WorldSpeed) a[4],
				(WorldSpeed) a[5], (WorldDistance) a[6], (WorldDistance) a[7], 4, (WorldSpeed) a[8],
				(WorldSpeed) a[9]);
		assertEquals("helo", chars.getName());
		assertEquals(4, chars.getTurnRate(), EPS);
		checkTurnRateBehaviour(chars, 4, (WorldSpeed) a[8], (WorldSpeed) a[9]);
		chars.setTurnRate(0);
		assertEquals(0, chars.calculateTurnTime(10, 90), EPS, "no turn rate, no turn time");
	}

	@Test
	public void testHeloGenerateDebug() {
		final HeloMovementCharacteristics chars = HeloMovementCharacteristics.generateDebug("h", 1, 2, 0.5, 100, 10,
				3, 4, 3000, 30, 2.5, 5, 6);
		assertEquals(2.5, chars.getTurnRate(), EPS);
		assertEquals(5, chars.getDefaultClimbSpeed().getValueIn(WorldSpeed.M_sec), EPS);
		assertEquals(6, chars.getDefaultDiveSpeed().getValueIn(WorldSpeed.M_sec), EPS);
	}

	@Test
	public void testSampleChars() {
		for (final MovementCharacteristics moves : new MovementCharacteristics[] {
				HeloMovementCharacteristics.getSampleChars(), FixedWingMovementCharacteristics.getSampleChars() }) {
			assertEquals("merlin", moves.getName());
			assertEquals(3, moves.calculateTurnRate(10), EPS);
			assertEquals(60, ((ClimbRateCharacteristics) moves).getDefaultDiveSpeed().getValueIn(WorldSpeed.Kts),
					EPS);
		}
		assertEquals(HeloMovementCharacteristics.class, HeloMovementCharacteristics.getSampleChars().getClass());
		assertEquals(FixedWingMovementCharacteristics.class,
				FixedWingMovementCharacteristics.getSampleChars().getClass());
	}
}
