package it.unibs.pajc.maze.net;

public record Bye() implements Message {
	
	@Override
	public String toLine() {
		return "BYE";
	}
}
