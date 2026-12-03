package it.unibs.pajc.maze.net;

public record PlayerState(String playerId, double x, double y, double angle) {
	public PlayerState {
		Protocol.validateId(playerId);
	}
	
	public String toFields() {
		return playerId + " " +
				Double.toString(x) + " " +
				Double.toString(y) + " " +
				Double.toString(angle);
	}
}
