package it.unibs.pajc.maze.net;

public record Hello(String playerId) implements Message {
	public Hello {
		Protocol.validateId(playerId);
	}
	
	@Override
	public String toLine() {
		return "HELLO " + playerId;
	}
}
