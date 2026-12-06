package it.unibs.pajc.maze.client;

import java.util.List;
import java.util.Optional;

import it.unibs.pajc.maze.model.Game;
import it.unibs.pajc.maze.model.Maze;
import it.unibs.pajc.maze.model.Player;
import it.unibs.pajc.maze.model.PlayerInput;
import it.unibs.pajc.maze.model.PlayerView;
import it.unibs.pajc.maze.net.PlayerState;

public class LocalSession implements GameSession {
	
	private final Game game;
	private final Player player;
	
	public LocalSession(Game game, Player player) {
		this.game = game;
		this.player = player;
	}

	@Override
	public Maze getMaze() {
		return game.getMaze();
	}

	@Override
	public PlayerView getLocalPlayer() {
		return player;
	}

	@Override
	public List<PlayerState> getOtherPlayers() {
		return List.of();
	}

	@Override
	public void update(PlayerInput input, double dt) {
		game.update(player.getId(), input, dt);
	}

	@Override
	public boolean isOver() {
		return game.isOver();
	}

	@Override
	public Optional<String> getWinnerId() {
		return game.getWinnerId();
	}

	@Override
	public void close() {};
	
	@Override
	public boolean isConnectionLost() {
		return false;
	}
}
