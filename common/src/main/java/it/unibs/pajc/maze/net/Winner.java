package it.unibs.pajc.maze.net;

public record Winner(String playerId) implements Message {
	public Winner {
		Protocol.validateId(playerId);
	}
	
	@Override
	public String toLine() {
		return "WINNER " + playerId;
	}
}
