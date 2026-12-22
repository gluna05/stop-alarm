package com.gluna05.stopalarm;

import static org.junit.Assert.*;

import org.junit.Test;

import java.io.ByteArrayInputStream;
import java.io.FileInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

public class LineReaderTest {

	@Test
	public void testRead() throws IOException {
		String text = "L;MB1;Can Graner;Soler i Sauret\nS;Riera Bonet;41.40;2.02\nS;Bonavista;41.41;2.03\n";
		List<Line> lines = LineReader.read(new ByteArrayInputStream(text.getBytes(StandardCharsets.UTF_8)));

		assertEquals(1, lines.size());
		assertEquals(2, lines.get(0).getStops().size());
		assertEquals("Bonavista", lines.get(0).getStops().get(1).getName());
		assertEquals(41.41, lines.get(0).getStops().get(1).getLat(), 0.0001);
	}

	@Test
	public void testMatches() {
		Line line = new Line("MB1", "Can Graner", "Soler i Sauret");
		assertTrue(line.matches("mb1"));
		assertTrue(line.matches("soler"));
		assertFalse(line.matches("L80"));
	}

	/** Every line of the real file must have stops. */
	@Test
	public void testRealFile() throws IOException {
		List<Line> lines = LineReader.read(new FileInputStream("src/main/res/raw/lines.txt"));
		assertTrue(lines.size() > 100);
		for (Line line : lines) {
			assertTrue(line.getStops().size() > 1);
		}
	}
}
