package com.gluna05.stopalarm;

/** Decides when the alarm rings and how often we check the GPS. */
public class Trip {

	// 35 m/s = 126 km/h, a bus never goes faster
	private static final int MAX_SPEED = 35;

	public static boolean hasArrived(float distance, int radius) {
		return distance <= radius;
	}

	/** Seconds until the next GPS check. Far from the stop we check less, to save battery. */
	public static int waitTime(float distance, int radius) {
		float seconds = (distance - radius) / MAX_SPEED / 2;

		if (seconds >= 60) return 60;
		if (seconds >= 30) return 30;
		if (seconds >= 10) return 10;
		return 3;
	}
}
