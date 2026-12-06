package it.unibs.pajc.maze.client;

import java.util.List;
import java.util.Optional;

import it.unibs.pajc.maze.model.Maze;
import it.unibs.pajc.maze.model.PlayerInput;
import it.unibs.pajc.maze.model.PlayerView;
import it.unibs.pajc.maze.net.PlayerState;

public interface GameSession {
    Maze getMaze();
    PlayerView getLocalPlayer();
    List<PlayerState> getOtherPlayers();
    void update(PlayerInput input, double dt);
    boolean isOver();
    Optional<String> getWinnerId();
    void close();
    boolean isConnectionLost();
}