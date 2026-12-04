package it.unibs.pajc.maze.server;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.Random;

import it.unibs.pajc.maze.model.Game;
import it.unibs.pajc.maze.model.Maze;
import it.unibs.pajc.maze.model.MazeGenerator;
import it.unibs.pajc.maze.net.Winner;

public class ServerApp {
    private static final int STATE_EVERY_TICKS = 3;
	private static final int TICK_MS = 16;
	private static final int PORT = 1234;
	private static final int HEIGHT = 15;
	private static final int WIDTH = 15;

	public static void main(String[] args) {
        Maze maze = MazeGenerator.generateMaze(WIDTH, HEIGHT, new Random());
        Game game = new Game(maze, new Random());
        GameServer gameServer = new GameServer(game);
        
        try (ServerSocket server = new ServerSocket()){
            server.setReuseAddress(true);
            server.bind(new InetSocketAddress(PORT));
            
            Thread loop = new Thread(() -> {
            	long last = System.nanoTime();
            	double dt;
            	int tickCounter = 0;
            	
            	while(true) {
            		try {
            			long now = System.nanoTime();
                		dt = (now - last) / 1E9;
                		last = now;
                		gameServer.tick(dt);
                		String winner = gameServer.getWinnerId();
                		tickCounter++;
                		boolean winnerAnnounced = false;
                		
                		if(winner != null && !winnerAnnounced) {
                			gameServer.broadcast(gameServer.snapshot());
                			gameServer.broadcast(new Winner(winner));
                			winnerAnnounced = true;
                			break;
                		}
                		
                		if(tickCounter % STATE_EVERY_TICKS == 0) {
                			gameServer.broadcast(gameServer.snapshot());
                		}
                		
                		try {
    						Thread.sleep(TICK_MS);
    					} catch (InterruptedException e) {
    						break;
    					}
                		
            		} catch(RuntimeException e) {
            			System.err.println("Errore nel loop di gioco: " + e.getMessage());
            			continue;
            		}
            	}
            });
            loop.setDaemon(true);
            loop.start();
            
            while(!server.isClosed()) {
            	try {
            		Socket handler = server.accept();
            		Thread clientThread = new Thread(new ClientHandler(handler, gameServer));   
            		clientThread.start();
            	} catch(IOException e) {
            		System.err.println("Errore nell'avvio del thread del client");
            		server.close();
            	}
            }
        	
        } catch (IOException e) {
            System.err.println("Errore Server (Verifica che la porta " + PORT + " sia libera): " + e.getMessage());
		}
    }
}