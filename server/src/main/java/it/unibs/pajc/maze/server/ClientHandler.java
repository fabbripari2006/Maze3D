package it.unibs.pajc.maze.server;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

import it.unibs.pajc.maze.model.Player;
import it.unibs.pajc.maze.net.Bye;
import it.unibs.pajc.maze.net.ErrorMessage;
import it.unibs.pajc.maze.net.Hello;
import it.unibs.pajc.maze.net.Input;
import it.unibs.pajc.maze.net.Message;
import it.unibs.pajc.maze.net.Protocol;
import it.unibs.pajc.maze.net.Setup;
import it.unibs.pajc.maze.net.Welcome;

public class ClientHandler implements Runnable {
	
	private final Socket socket;
	private final GameServer server;
	private final BufferedReader in;
	private final PrintWriter out;
	private String id = null;
	
	public ClientHandler(Socket socket, GameServer server) throws IOException {
		this.socket = socket;
		this.server = server;
		this.in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
		this.out = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true);
	}

	public synchronized void send(Message m) throws IOException {
		out.println(Protocol.serialize(m));
		if(out.checkError()) throw new IOException();
	}
	
	public void close() {
		try {
			socket.close();
		} catch (IOException e) {
			//niente da fare
		}
	}

	@Override
	public void run() {
		try {
			String firstLine = in.readLine();
			if(firstLine == null) return;
			
			Message firstCommand;
			try {
				firstCommand = Protocol.parse(firstLine);
			} catch(IllegalArgumentException e) {
				send(new ErrorMessage("prima riga non valida"));
				return;
			}
			
			if(!(firstCommand instanceof Hello hello)) {
				send(new ErrorMessage("atteso Hello"));
				return;
			}
			
			String requestedId = hello.playerId();
			
			Player player = null;
			try {
				player = server.join(requestedId);
			} catch (IllegalArgumentException e) {
				send(new ErrorMessage("id già in uso"));
				return;
			} catch (IllegalStateException e) {
				send(new ErrorMessage(e.getMessage()));
				return;
			}
			
			this.id = requestedId;
			send(new Welcome(id));
			send(server.getMazeData());
			send(new Setup(player.getX(), player.getY(), player.getAngle(), player.getTreasureX(), player.getTreasureY()));
			
			server.register(id, this);
			
			String line;
			while((line = in.readLine()) != null) {
				Message parsedLine = null;
				
				try {
					parsedLine = Protocol.parse(line);
				} catch(IllegalArgumentException e) {
					send(new ErrorMessage("errore nel parsing del comando"));
					continue;
				}
				
				if(parsedLine instanceof Input) server.onInput(id, ((Input) parsedLine).input());
				else if(parsedLine instanceof Bye) break;
				else {
					send(new ErrorMessage("comando non valido"));
				}
			}
			
		} catch (IOException e) {
			System.out.println("Client " + id + " disconnesso: " + e.getMessage());
		} catch (IllegalArgumentException e) {
			System.err.println("Errore con il client " + id + ": " + e);
		} finally {
			if(id != null) server.leave(id);
			close();
		}
	}
}
