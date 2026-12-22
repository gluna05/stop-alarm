package com.gluna05.stopalarm;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/** Reads lines.txt. Each bus line starts with L and its stops start with S. */
public class LineReader {

	public static List<Line> read(InputStream input) throws IOException {
		List<Line> lines = new ArrayList<>();
		BufferedReader reader = new BufferedReader(new InputStreamReader(input, StandardCharsets.UTF_8));
		Line line = null;

		String row = reader.readLine();
		while (row != null) {
			String[] parts = row.split(";");
			if (parts[0].equals("L")) {
				line = new Line(parts[1], parts[2], parts[3]);
				lines.add(line);
			} else {
				double lat = Double.parseDouble(parts[2]);
				double lon = Double.parseDouble(parts[3]);
				line.getStops().add(new Stop(parts[1], lat, lon));
			}
			row = reader.readLine();
		}
		reader.close();
		return lines;
	}
}
