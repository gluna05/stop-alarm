package com.gluna05.stopalarm;

import java.util.ArrayList;
import java.util.List;

/** A bus line in one direction, with its stops in order. */
public class Line {

	private String number;
	private String destination;
	private String company;
	private List<Stop> stops = new ArrayList<>();

	public Line(String number, String destination, String company) {
		this.number = number;
		this.destination = destination;
		this.company = company;
	}

	public List<Stop> getStops() {
		return stops;
	}

	/** The text can be the number, the destination or the company. */
	public boolean matches(String text) {
		String all = number + " " + destination + " " + company;
		return all.toLowerCase().contains(text.trim().toLowerCase());
	}

	@Override
	public String toString() {
		return number + " → " + destination + "\n" + company;
	}
}
