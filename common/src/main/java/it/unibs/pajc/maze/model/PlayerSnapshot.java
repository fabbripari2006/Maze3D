package it.unibs.pajc.maze.model;

public record PlayerSnapshot(String id, double x, double y, double angle, int treasureX, int treasureY) implements PlayerView {

	@Override
	public String getId() {
		return id;
	}

	@Override
	public double getX() {
		return x;
	}

	@Override
	public double getY() {
		return y;
	}

	@Override
	public double getAngle() {
		return angle;
	}

	@Override
	public double getDirX() {
		return Math.cos(angle);
	}

	@Override
	public double getDirY() {
		return Math.sin(angle);
	}

	@Override
	public int getCellX() {
		return (int) Math.floor(x);
	}

	@Override
	public int getCellY() {
		return (int) Math.floor(y);
	}

	@Override
	public int getTreasureX() {
		return treasureX;
	}

	@Override
	public int getTreasureY() {
		return treasureY;
	}

}
