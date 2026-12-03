package it.unibs.pajc.maze.net;

public record ErrorMessage(String msg) implements Message {
	public ErrorMessage {
		msg = Protocol.cleanErrorMessage(msg);
	}
	
	@Override
	public String toLine() {
		return "ERROR " + msg;
	}
}
