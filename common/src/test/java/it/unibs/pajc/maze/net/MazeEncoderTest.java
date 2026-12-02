package it.unibs.pajc.maze.net;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Random;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import it.unibs.pajc.maze.model.Direction;
import it.unibs.pajc.maze.model.Maze;
import it.unibs.pajc.maze.model.MazeGenerator;

class MazeEncoderTest {

	// ---- helper ----

	private static Maze openMaze(int w, int h) {
		Maze maze = new Maze(w, h);
		for (int y = 0; y < h; y++) {
			for (int x = 0; x < w; x++) {
				if (x + 1 < w) maze.destroyWall(x, y, Direction.EAST);
				if (y + 1 < h) maze.destroyWall(x, y, Direction.SOUTH);
			}
		}
		return maze;
	}

	private static void assertSameMaze(Maze expected, Maze actual) {
		assertEquals(expected.getWidth(), actual.getWidth());
		assertEquals(expected.getHeight(), actual.getHeight());
		for (int y = 0; y < expected.getHeight(); y++) {
			for (int x = 0; x < expected.getWidth(); x++) {
				for (Direction d : Direction.values()) {
					assertEquals(expected.hasWall(x, y, d), actual.hasWall(x, y, d),
							"Muro diverso in (" + x + "," + y + ") " + d);
				}
			}
		}
	}

	// ---- encode ----

	@Test
	void encodeClosedCellIsF() {
		assertEquals("F", MazeEncoder.encode(new Maze(1, 1)));
	}

	@Test
	void encodeUsesOneCharPerCell() {
		assertEquals(5 * 3, MazeEncoder.encode(new Maze(5, 3)).length());
	}

	@Test
	void encodeAllClosedMazeIsAllF() {
		assertEquals("FFFFFF", MazeEncoder.encode(new Maze(3, 2)));
	}

	@Test
	void encodeOpenEastWall() {
		Maze maze = new Maze(2, 1);
		maze.destroyWall(0, 0, Direction.EAST);
		// (0,0): nord+sud+ovest = 1+4+8 = D ; (1,0): nord+est+sud = 1+2+4 = 7
		assertEquals("D7", MazeEncoder.encode(maze));
	}

	@Test
	void encodeReadsRowByRow() {
		// (0,0)=9, (1,0)=3, (0,1)=C, (1,1)=6: riga 0 prima della riga 1
		assertEquals("93C6", MazeEncoder.encode(openMaze(2, 2)));
	}

	@Test
	void encodeUsesUpperCase() {
		String s = MazeEncoder.encode(openMaze(6, 6));
		assertEquals(s.toUpperCase(), s);
	}

	// ---- decode ----

	@Test
	void decodeClosedCell() {
		Maze maze = MazeEncoder.decode("F", 1, 1);
		for (Direction d : Direction.values()) {
			assertTrue(maze.hasWall(0, 0, d));
		}
	}

	@Test
	void decodeOpenEastWallOpensBothFaces() {
		Maze maze = MazeEncoder.decode("D7", 2, 1);
		assertFalse(maze.hasWall(0, 0, Direction.EAST));
		assertFalse(maze.hasWall(1, 0, Direction.WEST));
		assertTrue(maze.hasWall(0, 0, Direction.NORTH));
		assertTrue(maze.hasWall(1, 0, Direction.EAST));
	}

	@Test
	void decodeReadsRowByRow() {
		Maze maze = MazeEncoder.decode("93C6", 2, 2);
		assertSameMaze(openMaze(2, 2), maze);
	}

	@Test
	void decodeWrongLengthThrows() {
		assertThrows(IllegalArgumentException.class, () -> MazeEncoder.decode("FFF", 2, 2));
		assertThrows(IllegalArgumentException.class, () -> MazeEncoder.decode("FFFFF", 2, 2));
		assertThrows(IllegalArgumentException.class, () -> MazeEncoder.decode("", 2, 2));
	}

	@Test
	void decodeInvalidCharacterThrows() {
		assertThrows(IllegalArgumentException.class, () -> MazeEncoder.decode("G", 1, 1));
		assertThrows(IllegalArgumentException.class, () -> MazeEncoder.decode("F-", 2, 1));
	}

	@Test
	void decodeInvalidSizeThrows() {
		assertThrows(IllegalArgumentException.class, () -> MazeEncoder.decode("", 0, 0));
		assertThrows(IllegalArgumentException.class, () -> MazeEncoder.decode("F", -1, -1));
	}

	// ---- roundtrip ----

	@ParameterizedTest
	@CsvSource({ "1,1", "2,1", "1,2", "2,2", "5,3", "7,4", "3,9", "20,20", "50,50" })
	void roundtripKeepsTheMaze(int w, int h) {
		for (long seed = 0; seed < 10; seed++) {
			Maze original = MazeGenerator.generateMaze(w, h, new Random(seed));
			Maze copy = MazeEncoder.decode(MazeEncoder.encode(original), w, h);
			assertSameMaze(original, copy);
		}
	}

	@Test
	void roundtripOnFullyOpenMaze() {
		Maze original = openMaze(6, 4);
		assertSameMaze(original, MazeEncoder.decode(MazeEncoder.encode(original), 6, 4));
	}

	@Test
	void roundtripOnFullyClosedMaze() {
		Maze original = new Maze(6, 4);
		assertSameMaze(original, MazeEncoder.decode(MazeEncoder.encode(original), 6, 4));
	}
}