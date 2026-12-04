package it.unibs.pajc.maze.server;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import it.unibs.pajc.maze.model.Game;
import it.unibs.pajc.maze.model.Player;
import it.unibs.pajc.maze.model.PlayerInput;
import it.unibs.pajc.maze.net.MazeData;
import it.unibs.pajc.maze.net.MazeEncoder;
import it.unibs.pajc.maze.net.Message;
import it.unibs.pajc.maze.net.PlayerState;
import it.unibs.pajc.maze.net.State;

public class GameServer {

	private final Game game;
	private final Map<String, ClientHandler> clients;
	private final Map<String, PlayerInput> inputs;
	private final Object lock = new Object();
	private final String mazeEncoded;
	
	public GameServer(Game game) {
		this.game = game;
		this.clients = new LinkedHashMap<>();
		this.inputs = new HashMap<>();
		this.mazeEncoded = MazeEncoder.encode(game.getMaze());
	}
	
	public Player join(String id) throws IllegalStateException {
		synchronized(lock) {
			if(game.isOver()) throw new IllegalStateException("Game over, impossibile aggiungere il giocatore");
			Player player = game.addPlayer(id);
			inputs.put(id, PlayerInput.NONE);
			return player;
		}
	}
	
	public void register(String id, ClientHandler handler) {
		synchronized(lock) {
			clients.put(id, handler);
		}
	}
	
	public void onInput(String id, PlayerInput input) {
		synchronized(lock) {
			if(inputs.containsKey(id)) inputs.replace(id, input);
		}
	}
	
	public void leave(String id) {
		ClientHandler h;

		synchronized(lock) {
			game.removePlayer(id);
			inputs.remove(id);
			h = clients.remove(id);
		}

		if(h != null) h.close();
	}
	
	public MazeData getMazeData() {
		return new MazeData(mazeEncoded, game.getMaze().getWidth(), game.getMaze().getHeight());
	}
	
	public void broadcast(Message m) {
		Map<String, ClientHandler> handlers;
		List<String> fallenClients = new ArrayList<>();
		
		synchronized(lock) {
			handlers = new LinkedHashMap<>(clients);
		}
		
		for (Map.Entry<String, ClientHandler> entry : handlers.entrySet()) {
			try {
				entry.getValue().send(m);
			} catch (IOException e) {
				System.out.println("Invio fallito a " + entry.getKey());
				fallenClients.add(entry.getKey());
			}
		}
		
		for (String id : fallenClients) {
			leave(id);
		}
	}
	
	public void tick(double dt) {
		synchronized(lock) {
			for(Player p : game.getPlayers()) {
				String id = p.getId();
				game.update(id, inputs.get(id), dt);
			}
		}
	}
	
	public State snapshot() {
		synchronized(lock) {
			List<PlayerState> players = new ArrayList<>();
			
			for(Player p : game.getPlayers()) 
				players.add(new PlayerState(p.getId(), round(p.getX()), round(p.getY()), round(p.getAngle())));
			
			return new State(players);
		}
	}
	
	private double round(double v) {
		return Math.round(v * 1000) / 1000.0;
	}
	
	public String getWinnerId() {
		synchronized(lock) {
			String winnerId = null;
			if(game.getWinnerId().isPresent()) winnerId = game.getWinnerId().get();
			return winnerId;
		}
	}
}
