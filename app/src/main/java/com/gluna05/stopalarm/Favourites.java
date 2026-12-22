package com.gluna05.stopalarm;

import java.util.ArrayList;
import java.util.List;

/** Favourite stops of the user. They are saved as text, one stop in each row. */
public class Favourites {

	private List<Stop> stops = new ArrayList<>();

	public Favourites(String text) {
		for (String row : text.split("\n")) {
			String[] parts = row.split(";");
			if (parts.length == 3) {
				double lat = Double.parseDouble(parts[1]);
				double lon = Double.parseDouble(parts[2]);
				stops.add(new Stop(parts[0], lat, lon));
			}
		}
	}

	public List<Stop> getStops() {
		return stops;
	}

	/** Position of the stop in the list, or -1 if it is not a favourite. */
	private int find(Stop stop) {
		for (int i = 0; i < stops.size(); i++) {
			Stop s = stops.get(i);
			if (s.getName().equals(stop.getName()) && s.getLat() == stop.getLat() && s.getLon() == stop.getLon()) {
				return i;
			}
		}
		return -1;
	}

	public boolean contains(Stop stop) {
		return find(stop) != -1;
	}

	public void add(Stop stop) {
		if (!contains(stop)) stops.add(stop);
	}

	public void remove(Stop stop) {
		int position = find(stop);
		if (position != -1) stops.remove(position);
	}

	public String toText() {
		String text = "";
		for (Stop s : stops) {
			text += s.getName() + ";" + s.getLat() + ";" + s.getLon() + "\n";
		}
		return text;
	}
}
