package com.gluna05.stopalarm;

import static org.junit.Assert.*;

import org.junit.Test;

public class FavouritesTest {

	@Test
	public void testAddAndRemove() {
		Favourites favourites = new Favourites("");
		Stop stop = new Stop("Bonavista", 41.41, 2.02);

		favourites.add(stop);
		favourites.add(stop);
		assertEquals(1, favourites.getStops().size());
		assertTrue(favourites.contains(stop));

		favourites.remove(stop);
		assertFalse(favourites.contains(stop));
	}

	@Test
	public void testSaveAndLoad() {
		Favourites favourites = new Favourites("");
		favourites.add(new Stop("Bonavista", 41.41443257, 2.02211395));
		favourites.add(new Stop("Riera Bonet", 41.40480676, 2.02772181));

		Favourites loaded = new Favourites(favourites.toText());
		assertEquals(2, loaded.getStops().size());
		assertTrue(loaded.contains(new Stop("Riera Bonet", 41.40480676, 2.02772181)));
	}
}
