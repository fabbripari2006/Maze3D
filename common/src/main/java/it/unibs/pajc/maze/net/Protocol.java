package it.unibs.pajc.maze.net;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import it.unibs.pajc.maze.model.PlayerInput;

public class Protocol {
	
	private static final String ERROR = "ERROR";
	private static final String WINNER = "WINNER";
	private static final String STATE = "STATE";
	private static final String SETUP = "SETUP";
	private static final String MAZE = "MAZE";
	private static final String WELCOME = "WELCOME";
	private static final String BYE = "BYE";
	private static final String INPUT = "INPUT";
	private static final String HELLO = "HELLO";
	
	private static final Map<String, Integer> ARGS_FOR_EACH_COMMAND = Map.of(
			HELLO, 2,
			INPUT, 4,
			BYE, 1,
			WELCOME, 2,
			MAZE, 4,
			SETUP, 6,
			WINNER, 2,
			ERROR, 2
			);
	
	private Protocol() {

	}

	public static String serialize(Message msg) {
		return msg.toLine();
	}
	
	public static Message parse(String s) throws IllegalArgumentException {
		if(s == null) throw new IllegalArgumentException("La stringa di cui bisogna fare il parse è null");
		String sTrimmed = s.trim();
		if(sTrimmed.isEmpty()) throw new IllegalArgumentException("Riga vuota");
		
		int spaceIndex = sTrimmed.indexOf(" ");
		String firstWord = (spaceIndex != -1) ? sTrimmed.substring(0, spaceIndex) : sTrimmed;
		
		String [] words;
		if(firstWord.equals(ERROR)) words = sTrimmed.split("\\s+", 2);
		else words = sTrimmed.split("\\s+");
		
		Integer nArgs = ARGS_FOR_EACH_COMMAND.get(words[0]);
		if(nArgs != null) checkArgs(words, nArgs);
		
		return switch(words[0]) {
		case HELLO -> new Hello(words[1]);
		case INPUT -> new Input(new PlayerInput(
				Double.parseDouble(words[1]),
				Double.parseDouble(words[2]),
				Double.parseDouble(words[3])
				));
		case BYE -> new Bye();
		case WELCOME -> new Welcome(words[1]);
		case MAZE -> new MazeData(
				words[1],
				Integer.parseInt(words[2]),
				Integer.parseInt(words[3])
				);
		case SETUP -> new Setup(
				Double.parseDouble(words[1]),
				Double.parseDouble(words[2]),
				Double.parseDouble(words[3]),
				Integer.parseInt(words[4]),
				Integer.parseInt(words[5])
				);
		case STATE -> {
			List<PlayerState> players = new ArrayList<>();
			if(words.length<2 || Integer.parseInt(words[1])<0) throw new IllegalArgumentException("Comando STATE non valido");
			int nPlayers = Integer.parseInt(words[1]);
			
			checkArgs(words, nPlayers*4 + 2);
			
			for(int i=0; i<nPlayers; i++) {
				players.add(new PlayerState(
						words[i*4 + 2],
						Double.parseDouble(words[i*4 + 3]),
						Double.parseDouble(words[i*4 + 4]),
						Double.parseDouble(words[i*4 + 5])
						));
			}
			
			yield new State(players);
		}
		case WINNER -> new Winner(words[1]);
		case ERROR -> new ErrorMessage(words[1]);

		default -> throw new IllegalArgumentException("Comando non valido");
		};
	}
	
	private static void checkArgs(String [] words, int expectedWords) {
		if(words.length != expectedWords) 
			throw new IllegalArgumentException("Il numero di parole non coincide col numero atteso di argomenti del comando");
	}
	
	static void validateId(String playerId) throws IllegalArgumentException {
		if(playerId == null) throw new IllegalArgumentException("Nome vuoto non valido");
		if(!playerId.matches("\\S+")) throw new IllegalArgumentException("Nome con caratteri non validi");
	}
	
	static String cleanErrorMessage(String msg) throws IllegalArgumentException {
		if(msg == null) throw new IllegalArgumentException("Messaggio di errore vuoto non valido");
		
		String cleanMsg = msg;
		if(msg.contains("\n")) cleanMsg = cleanMsg.replace("\n", " ");
		if(msg.contains("\r")) cleanMsg = cleanMsg.replace("\r", " ");
		cleanMsg = cleanMsg.trim();
		
		if(cleanMsg.isBlank()) throw new IllegalArgumentException("Messaggio di errore vuoto non valido");
		
		return cleanMsg;
	}
	
	static void validateCoordinate(double x, double y) throws IllegalArgumentException {
		if(x<0 || y<0) throw new IllegalArgumentException("Coordinate non valide");
	}
	
	static void validateDimensions(int x, int y) {
		if(x<1 || y<1) throw new IllegalArgumentException("Dimensioni non valide");
	}
}
