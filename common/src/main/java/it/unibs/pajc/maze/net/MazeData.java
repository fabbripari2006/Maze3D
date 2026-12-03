package it.unibs.pajc.maze.net;

public record MazeData(String mazeEncoded, int width, int height) implements Message {
	public MazeData {
		Protocol.validateDimensions(width, height);
		if(mazeEncoded == null) throw new IllegalArgumentException("La codifica del labirinto è null");
	}
	
	@Override
	public String toLine() {
		return "MAZE " + mazeEncoded + " " + width + " " + height;
	}
}
