package it.unibs.pajc.maze.net;

public record Welcome(String playerId) implements Message {
	public Welcome {
		Protocol.validateId(playerId);
	}
	
	@Override
	public String toLine() {
		return "WELCOME " + playerId;
	}
}
