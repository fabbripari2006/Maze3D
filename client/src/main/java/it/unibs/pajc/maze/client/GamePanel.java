package it.unibs.pajc.maze.client;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

import javax.swing.AbstractAction;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.Timer;

import it.unibs.pajc.maze.model.Direction;
import it.unibs.pajc.maze.model.Game;
import it.unibs.pajc.maze.model.Maze;
import it.unibs.pajc.maze.model.PlayerView;
import it.unibs.pajc.maze.net.PlayerState;

public class GamePanel extends JPanel {

	private static final String TOGGLE_MAP = "toggleMap";

	private static final int MINIMAP_SIZE = 200;

	private static final long serialVersionUID = 1L;

	private final InputHandler inputHandler = new InputHandler();
	private final GameSession session;
	private long lastTick;
	private Timer timer;
	private final BufferedImage image;
	private final Raycaster raycaster;
	private boolean showMap = true;
	
	public GamePanel(GameSession session) {
		this.session = session;
		this.image = new BufferedImage(400, 300, BufferedImage.TYPE_INT_RGB);
		this.raycaster = new Raycaster(session.getMaze());
		inputHandler.install(this);		
		getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke("released M"), TOGGLE_MAP);
		getActionMap().put(TOGGLE_MAP, new AbstractAction() {
			
			@Override
			public void actionPerformed(ActionEvent e) {
				showMap = !showMap;
				}
		});
		
		timer = new Timer(16, e -> {
			long now = System.nanoTime();
			double dt = (now - lastTick) / 1E9; 
			lastTick = now;
			if(!session.isConnectionLost()) session.update(inputHandler.current(), dt); 
			repaint();
		});
		lastTick = System.nanoTime();
		timer.start();
		
		setPreferredSize(new Dimension(800, 600));
	}

	@Override
	protected void paintComponent(Graphics g) {
	    super.paintComponent(g);
	    PlayerView player = session.getLocalPlayer();
	    Graphics2D g2 = (Graphics2D) g;
		g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
	    
		raycaster.render(player, image, session.getOtherPlayers());
		g2.drawImage(image, 0, 0, getWidth(), getHeight(), null);
		
		if(showMap) {
			Graphics2D mapG = (Graphics2D) g2.create();
			mapG.translate(10, 10);
			mapG.setColor(new Color(255, 255, 255, 160));
			mapG.fillRect(0, 0, MINIMAP_SIZE, MINIMAP_SIZE);
			drawMap(mapG, MINIMAP_SIZE, player);
			mapG.dispose();
		}
	    
	    g2.setColor(Color.red);
	    g2.setFont(new Font("Monospaced", Font.PLAIN, 14));
	    g2.drawString(String.format("x=%.2f  y=%.2f  angolo=%.0f°",
	    		player.getX(), player.getY(), Math.toDegrees(player.getAngle())), getWidth() - 250, 20);
	    
	    if (session.isOver()) {
	    	String line1 = "VITTORIA!";
	    	String line2 = "GAME OVER!";
	    	String line3 = "Il vincitore è " + session.getWinnerId().orElse("?");

	    	g2.setFont(new Font("SansSerif", Font.BOLD, 48));
	    	FontMetrics fm1 = g2.getFontMetrics();
	    	int x1, y1;
	    	
	    	if(session.getWinnerId().get().equals(player.getId())) {	    		
	    		g2.setColor(Color.green);
	    		x1 = (getWidth() - fm1.stringWidth(line1)) / 2;
	    		y1 = getHeight() / 2;
	    		g2.drawString(line1, x1, y1);
	    	} else {
	    		g2.setColor(Color.red);
	    		x1 = (getWidth() - fm1.stringWidth(line1)) / 2;
	    		y1 = getHeight() / 2;
	    		g2.drawString(line2, x1, y1);
	    	}

	    	g2.setFont(new Font("SansSerif", Font.PLAIN, 24));
	    	FontMetrics fm2 = g2.getFontMetrics();
	    	int x2 = (getWidth() - fm2.stringWidth(line3)) / 2;
	    	int y2 = y1 + fm1.getHeight() / 2 + 10;
	    	g2.drawString(line3, x2, y2);
	    	
	    } else if(session.isConnectionLost()) {
	    	 g2.setColor(Color.red);
	    	 g2.setFont(new Font("SansSerif", Font.BOLD, 40));
	    	 FontMetrics fm = g2.getFontMetrics();
	    	 String line1 = "Connessione persa";
	    	 int y = getHeight() / 2;
	    	 g2.drawString(line1, (getWidth() - fm.stringWidth(line1)) / 2, y);

	    	 g2.setFont(new Font("SansSerif", Font.PLAIN, 24));
	    	 fm = g2.getFontMetrics();
	    	 String line2 = "Chiudi la finestra per tornare al menù";
	    	 g2.drawString(line2, (getWidth() - fm.stringWidth(line2)) / 2, y + 40);
    	}
	}

	private void drawMap(Graphics2D g2, int size, PlayerView player) {
		Maze maze = session.getMaze();
	    int width = maze.getWidth();
	    int height = maze.getHeight();
	    double cellSize = Math.min((double) size / width, (double) size / height);
	    
	    g2.setColor(Color.black);
	    g2.setStroke(new BasicStroke(1.5f));
	    
	    for (int y=0; y<height; y++) {
	        for (int x=0; x<width; x++) {
	            if (maze.hasWall(x, y, Direction.NORTH)) {
	                g2.drawLine(
	                    (int) (x * cellSize), 
	                    (int) (y * cellSize), 
	                    (int) ((x + 1) * cellSize), 
	                    (int) (y * cellSize)
	                );
	            }
	            
	            if (maze.hasWall(x, y, Direction.WEST)) {
	                g2.drawLine(
	                    (int) (x * cellSize), 
	                    (int) (y * cellSize), 
	                    (int) (x * cellSize), 
	                    (int) ((y + 1) * cellSize)
	                );
	            }
	        }
	        
	        g2.drawLine(
                (int) (width * cellSize), 
                (int) (y * cellSize), 
                (int) (width * cellSize), 
                (int) ((y + 1) * cellSize)
            );
	    }
	    
	    for (int x=0; x<width; x++) {
	    	g2.drawLine(
                (int) (x * cellSize), 
                (int) (height * cellSize), 
                (int) ((x + 1) * cellSize), 
                (int) (height * cellSize)
            );
	    }
	    
	    //---------------------------------------------------------------	    
	    // DISEGNO ALTRI GIOCATORI
	    //---------------------------------------------------------------
	    
	    double radius = Math.max(2, Game.RADIUS * cellSize);
	    double centerX;
	    double centerY;
	    
	    List<PlayerState> otherPlayers = new ArrayList<>(session.getOtherPlayers());
	    for(PlayerState p : otherPlayers) {
	    	centerX = p.x() * cellSize;
	    	centerY = p.y() * cellSize;
	    			
	    	Color playerColor = PlayerColors.getColorFromHash(p.playerId());
	    	g2.setColor(playerColor);
		    g2.fillOval(
		    	(int) (centerX - radius), 
		    	(int) (centerY - radius), 
		    	(int) (radius*2), 
		    	(int) (radius*2)
		    );
	    }
	    
	    //---------------------------------------------------------------
	    // DISEGNO GIOCATORE LOCALE
	    //---------------------------------------------------------------
	        
	    centerX = player.getX() * cellSize;
	    centerY = player.getY() * cellSize;
	    
	    g2.setColor(Color.yellow);
	    g2.fillRect(
	    	(int) (player.getTreasureX() * cellSize + cellSize * 0.15), 
	    	(int) (player.getTreasureY() * cellSize + cellSize * 0.15), 
	    	(int) (cellSize*0.7), 
	    	(int) (cellSize*0.7)
	    );
	    
	    g2.setColor(Color.red);
	    g2.fillOval(
	    	(int) (centerX - radius), 
	    	(int) (centerY - radius), 
	    	(int) (radius*2), 
	    	(int) (radius*2)
	    );
	    
	    g2.setStroke(new BasicStroke(1.5f));
	    g2.setColor(Color.blue);
	    g2.drawLine(
	    	(int) centerX, 
	    	(int) centerY, 
	    	(int) (centerX + player.getDirX() * cellSize * 0.9), 
	    	(int) (centerY + player.getDirY() * cellSize * 0.9)
	    );
	}
	
	public void releaseKeys() {
		inputHandler.reset();
	}
	
	public void stop() {
		timer.stop();
		session.close();
	}
}
