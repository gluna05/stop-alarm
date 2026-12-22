package com.gluna05.stopalarm;

import static org.junit.Assert.*;

import org.junit.Test;

public class TripTest {

	@Test
	public void testHasArrived() {
		assertTrue(Trip.hasArrived(499, 500));
		assertFalse(Trip.hasArrived(501, 500));
	}

	@Test
	public void testWaitTime() {
		assertEquals(60, Trip.waitTime(20000, 500));
		assertEquals(3, Trip.waitTime(550, 500));
	}

	/** Simulates trips at different speeds and checks that the alarm is never late. */
	@Test
	public void testTrips() {
		int radius = 500;

		for (int speed = 5; speed <= 33; speed++) {
			float distance = 15000;
			while (!Trip.hasArrived(distance, radius)) {
				distance -= speed * Trip.waitTime(distance, radius);
			}
			assertTrue(distance > 400);
		}
	}
}
