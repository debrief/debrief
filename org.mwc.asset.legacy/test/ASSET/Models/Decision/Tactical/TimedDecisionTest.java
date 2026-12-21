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

package ASSET.Models.Decision.Tactical;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import ASSET.ParticipantType;
import ASSET.Models.Movement.SimpleDemandedStatus;
import ASSET.Models.Vessels.Surface;
import ASSET.Participants.DemandedStatus;
import ASSET.Participants.Status;
import ASSET.Scenario.ScenarioActivityMonitor;
import MWC.GenericData.Duration;
import MWC.GenericData.WorldLocation;
import MWC.GenericData.WorldSpeed;

/**
 * Pins how Wait and DeferredBirth hold a participant for a period and then hand
 * back the demanded status they started with.
 */
public class TimedDecisionTest {

	private static Status status(final long time) {
		final Status stat = new Status(12, time);
		stat.setSpeed(new WorldSpeed(6, WorldSpeed.Kts));
		stat.setCourse(45);
		stat.setLocation(new WorldLocation(1, 2, 0));
		return stat;
	}

	private static ScenarioActivityMonitor monitorFor(final ParticipantType part) {
		return new ScenarioActivityMonitor() {
			@Override
			public void createParticipant(final ParticipantType newPart) {
			}

			@Override
			public void detonationAt(final int id, final WorldLocation loc, final double power) {
			}

			@Override
			public Integer[] getListOfParticipants() {
				return null;
			}

			@Override
			public ParticipantType getThisParticipant(final int id) {
				return part;
			}
		};
	}

	@Test
	public void testWait() {
		final Wait wait = new Wait(new Duration(10, Duration.SECONDS), "w");
		assertEquals(-1, wait._expiryTime);
		final DemandedStatus original = new SimpleDemandedStatus(0, status(0));

		// while waiting: stationary at the current position, original remembered
		DemandedStatus res = wait.decide(status(1000), null, original, null, null, 1000);
		assertEquals(11000, wait._expiryTime);
		assertEquals("w:Still waiting", wait.getActivity());
		assertEquals(SimpleDemandedStatus.class, res.getClass());
		assertEquals(0, ((SimpleDemandedStatus) res).getSpeed(), 1e-9, "stationary");
		assertEquals(1000, res.getTime());

		// a non-simple demanded status gets the current status, at its speed
		res = wait.decide(status(5000), null, null, null, null, 5000);
		assertEquals(new WorldSpeed(6, WorldSpeed.Kts).getValueIn(WorldSpeed.M_sec), ((SimpleDemandedStatus) res).getSpeed(),
				1e-9, "current speed kept");

		// expired: the first demanded status comes back, once
		res = wait.decide(status(11000), null, res, null, null, 11000);
		assertSame(original, res);
		assertEquals("w:", wait.getActivity());
		assertNull(wait.decide(status(12000), null, null, null, null, 12000));

		// restart clears the timer
		wait.restart();
		assertEquals(-1, wait._expiryTime);
		wait.decide(status(20000), null, original, null, null, 20000);
		assertEquals(30000, wait._expiryTime);

		final Duration other = new Duration(3, Duration.MINUTES);
		wait.setDuration(other);
		assertSame(other, wait.getDuration());
		assertTrue(wait.hasEditor());
		assertSame(wait.getInfo(), wait.getInfo());
		assertEquals(Wait.WaitInfo.class, wait.getInfo().getClass());
		assertEquals("$Date$", wait.getVersion());
	}

	@Test
	public void testDeferredBirth() {
		final DeferredBirth birth = new DeferredBirth(new Duration(10, Duration.SECONDS), "b");
		final DemandedStatus original = new SimpleDemandedStatus(0, status(0));

		// without a monitor nothing happens at all
		assertNull(birth.decide(status(1000), null, original, null, null, 1000));
		assertEquals(-1, birth._expiryTime);

		final Surface part = new Surface(12);
		part.setStatus(status(0));
		part.setAlive(true);
		final ScenarioActivityMonitor monitor = monitorFor(part);

		// while waiting: the participant is put to sleep, no demanded status
		assertNull(birth.decide(status(1000), null, original, null, monitor, 1000));
		assertEquals(11000, birth._expiryTime);
		assertFalse(part.getAlive());
		assertEquals("b:Still waiting", birth.getActivity());

		// expired: woken, its clock moved to now, original returned
		final DemandedStatus res = birth.decide(status(11000), null, null, null, monitor, 11000);
		assertSame(original, res);
		assertTrue(part.getAlive());
		assertEquals(11000, part.getStatus().getTime());
		assertEquals("b:", birth.getActivity());

		birth.restart();
		assertEquals(-1, birth._expiryTime);
		assertTrue(birth.hasEditor());
		assertEquals(DeferredBirth.WaitInfo.class, birth.getInfo().getClass());
		assertEquals("$Date$", birth.getVersion());
	}
}
