package it.unibs.pajc.maze.client;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import it.unibs.pajc.maze.model.Maze;
import it.unibs.pajc.maze.model.PlayerInput;
import it.unibs.pajc.maze.model.PlayerSnapshot;
import it.unibs.pajc.maze.model.PlayerView;
import it.unibs.pajc.maze.net.Bye;
import it.unibs.pajc.maze.net.ErrorMessage;
import it.unibs.pajc.maze.net.Hello;
import it.unibs.pajc.maze.net.Input;
import it.unibs.pajc.maze.net.MazeData;
import it.unibs.pajc.maze.net.MazeEncoder;
import it.unibs.pajc.maze.net.Message;
import it.unibs.pajc.maze.net.PlayerState;
import it.unibs.pajc.maze.net.Protocol;
import it.unibs.pajc.maze.net.Setup;
import it.unibs.pajc.maze.net.State;
import it.unibs.pajc.maze.net.Welcome;
import it.unibs.pajc.maze.net.Winner;

public class RemoteSession implements GameSession {
	
	private final Socket socket;
	private final BufferedReader in;
	private final PrintWriter out;
	private final Maze maze;
	private volatile PlayerSnapshot localPlayer;
	private volatile List<PlayerState> otherPlayers = List.of();
	private volatile String winnerId = null;
	private volatile boolean connectionLost = false;
	private volatile boolean closing = false;
	private PlayerInput lastInput = PlayerInput.NONE;

	private RemoteSession(Socket socket, BufferedReader in, PrintWriter out, Maze maze, PlayerSnapshot start) {
	    this.socket = socket;
	    this.in = in;
	    this.out = out;
	    this.maze = maze;
	    this.localPlayer = start;
	}

	public static RemoteSession connect(String host, int port, String id) throws IOException {
		Socket socket = new Socket();
	    try {
	    	socket.connect(new InetSocketAddress(host, port), 3000);
	        socket.setSoTimeout(5000);  
	        
	        BufferedReader in = new BufferedReader(
	                new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
	        PrintWriter out = new PrintWriter(
	                new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true);

	        out.println(Protocol.serialize(new Hello(id)));

	        Message first = readMessage(in);
	        if (first instanceof ErrorMessage e) throw new IOException(e.msg());
	        if (!(first instanceof Welcome)) throw new IOException("Risposta inattesa dal server");

	        if (!(readMessage(in) instanceof MazeData md)) throw new IOException("Atteso MAZE");
	        Maze maze = MazeEncoder.decode(md.mazeEncoded(), md.width(), md.height());

	        if (!(readMessage(in) instanceof Setup s)) throw new IOException("Atteso SETUP");
	        PlayerSnapshot start = new PlayerSnapshot(id, s.x(), s.y(), s.angle(), s.treasureX(), s.treasureY());

	        RemoteSession session = new RemoteSession(socket, in, out, maze, start);
	        socket.setSoTimeout(0);                                     // da qui in poi nessun limite
	        session.startReader();
	        return session;
	        
	    } catch (IOException | RuntimeException e) {
	        try { 
	        	socket.close(); 
	        } catch (IOException ignored) {} 
	        throw e;
	    }
	}
	
	private static Message readMessage(BufferedReader in) throws IOException {
	    String line = in.readLine();
	    if (line == null) throw new IOException("Connessione chiusa dal server");
	    return Protocol.parse(line);
	}
	
	private void startReader() {
		Thread t = new Thread(this::readLoop);
	    t.setDaemon(true);
	    t.start();
	}
	
	private void readLoop() {		
		try {
			String line;
			while((line = in.readLine()) != null) {
				Message msg;
				try {
					msg = Protocol.parse(line);
				} catch(IllegalArgumentException e) {
					continue;
				}
				
				if(msg instanceof State s) handleState(s);
				else if (msg instanceof Winner w) winnerId = w.playerId();
	            else if (msg instanceof ErrorMessage err) System.err.println("Server: " + err.msg());
			}
			
		} catch (IOException e) {
			//socket chiusa o caduta
		} finally {
			if (!closing) connectionLost = true;
		}
	}

	private void handleState(State s) {
		PlayerSnapshot old = localPlayer;
	    List<PlayerState> others = new ArrayList<>();
	    for (PlayerState ps : s.players()) {
	        if (ps.playerId().equals(old.id())) {
	            localPlayer = new PlayerSnapshot(old.id(), ps.x(), ps.y(), ps.angle(), old.treasureX(), old.treasureY());
	        } else {
	            others.add(ps);
	        }
	    }
	    otherPlayers = List.copyOf(others);
	}
	
	private synchronized void send(Message m) {
	    out.println(Protocol.serialize(m));
	}

	@Override
	public Maze getMaze() {
		return maze;
	}

	@Override
	public PlayerView getLocalPlayer() {
		return localPlayer;
	}

	@Override
	public List<PlayerState> getOtherPlayers() {
		return otherPlayers;
	}

	@Override
	public void update(PlayerInput input, double dt) {
		if (connectionLost) return;
		if (input.equals(lastInput)) return;
	    lastInput = input;
	    send(new Input(input));
	}

	@Override
	public boolean isOver() {
		return winnerId != null;
	}

	@Override
	public Optional<String> getWinnerId() {
		return Optional.ofNullable(winnerId);
	}
	
	@Override
	public boolean isConnectionLost() {
		return connectionLost;
	}

	@Override
	public void close() {
		closing = true;
	    send(new Bye());
	    try { 
	    	socket.close(); 
	    } catch (IOException ignored) { }
	}
}
