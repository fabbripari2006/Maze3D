package it.unibs.pajc.maze.client;

import java.awt.Color;
import java.util.List;

public final class PlayerColors {
	private static final List<Color> colors = List.of(
			Color.blue,
			Color.cyan,
			Color.green,
			Color.orange,
			Color.pink,
			Color.magenta
		);
	
	public static Color getColorFromHash(String s) {
		int colorIndex = Math.abs(s.hashCode()) % colors.size();
    	Color color = colors.get(colorIndex);
    	return color;
	}
}
