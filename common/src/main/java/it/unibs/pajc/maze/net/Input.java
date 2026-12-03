package it.unibs.pajc.maze.net;

import it.unibs.pajc.maze.model.PlayerInput;

public record Input(PlayerInput input) implements Message {
	@Override
	public String toLine() {
		return "INPUT " + 
				Double.toString(input.forward()) + " " +
				Double.toString(input.strafe()) + " " +
				Double.toString(input.turn());
	}
}
