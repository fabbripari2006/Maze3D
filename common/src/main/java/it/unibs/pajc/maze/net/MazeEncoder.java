package it.unibs.pajc.maze.net;

import it.unibs.pajc.maze.model.Direction;
import it.unibs.pajc.maze.model.Maze;

public class MazeEncoder {

	private MazeEncoder() {

	}

	public static String encode(Maze maze) {
		int width = maze.getWidth();
		int height = maze.getHeight();
		StringBuilder sb = new StringBuilder();

		for (int y = 0; y < height; y++) {
			for (int x = 0; x < width; x++) {
				int wallValue = 0;

				for (Direction d : Direction.values()) {
					if (maze.hasWall(x, y, d))
						wallValue += bitOf(d);
				}

				sb.append(Integer.toHexString(wallValue).toUpperCase());

			}
		}

		return sb.toString();
	}

	public static Maze decode(String hex, int width, int height) throws IllegalArgumentException {
		if (hex.length() != width * height)
			throw new IllegalArgumentException("Lunghezza dati errata: attesa " + width * height + ", trovata " + hex.length());

		Maze maze = new Maze(width, height);

		for (int y = 0; y < height; y++) {
			for (int x = 0; x < width; x++) {
				char c = hex.charAt(y * width + x);
				int wallValue = Character.digit(c, 16);
				if(wallValue == -1) throw new IllegalArgumentException("Carattere non esadecimale");

				for (Direction d : Direction.values()) {
					if ((wallValue & bitOf(d)) == 0)
						maze.destroyWall(x, y, d);
				}
			}
		}

		return maze;
	}

	private static int bitOf(Direction d) {
		return switch (d) {
		case NORTH -> 1;
		case EAST -> 2;
		case SOUTH -> 4;
		case WEST -> 8;
		};
	}
}
