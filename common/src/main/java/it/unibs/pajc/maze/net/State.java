package it.unibs.pajc.maze.net;

import java.util.List;

public record State(List<PlayerState> players) implements Message {
	public State {
		players = List.copyOf(players);
	}
	
	@Override
	public String toLine() {
		StringBuilder sb = new StringBuilder();
		sb.append("STATE ");
		sb.append(players.size());
		for(PlayerState ps : players) sb.append(" " + ps.toFields());
		return sb.toString();
	}
}
