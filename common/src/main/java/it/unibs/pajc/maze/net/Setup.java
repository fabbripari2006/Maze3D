package it.unibs.pajc.maze.net;

public record Setup(double x, double y, double angle, int treasureX, int treasureY) implements Message {
	public Setup {
		Protocol.validateCoordinate(x, y);
		Protocol.validateCoordinate(treasureX, treasureY);
	}

	@Override
	public String toLine() {
		return "SETUP " + 
				Double.toString(x) + " " +
				Double.toString(y) + " " +
				Double.toString(angle) + " " +
				treasureX + " " +
				treasureY;
	}
}
