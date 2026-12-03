package it.unibs.pajc.maze.net;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import it.unibs.pajc.maze.model.Maze;
import it.unibs.pajc.maze.model.MazeGenerator;
import it.unibs.pajc.maze.model.MazePrinter;
import it.unibs.pajc.maze.model.PlayerInput;

class ProtocolTest {

	// ---- helper ----

	private static void assertRoundtrip(Message m) {
		assertEquals(m, Protocol.parse(Protocol.serialize(m)), "Giro completo fallito per " + m);
	}

	// ---- serialize: righe esatte ----

	@Test
	void serializeSimpleMessages() {
		assertEquals("HELLO mario", Protocol.serialize(new Hello("mario")));
		assertEquals("WELCOME mario", Protocol.serialize(new Welcome("mario")));
		assertEquals("WINNER anna", Protocol.serialize(new Winner("anna")));
		assertEquals("BYE", Protocol.serialize(new Bye()));
		assertEquals("ERROR qualcosa non va", Protocol.serialize(new ErrorMessage("qualcosa non va")));
	}

	@Test
	void serializeInput() {
		assertEquals("INPUT 1.0 0.0 -1.0", Protocol.serialize(new Input(new PlayerInput(1, 0, -1))));
	}

	@Test
	void serializeMazeData() {
		assertEquals("MAZE F 1 1", Protocol.serialize(new MazeData("F", 1, 1)));
	}

	@Test
	void serializeSetup() {
		assertEquals("SETUP 0.5 0.5 1.5 3 4", Protocol.serialize(new Setup(0.5, 0.5, 1.5, 3, 4)));
	}

	@Test
	void serializeStateWithPlayers() {
		State s = new State(List.of(
				new PlayerState("a", 1.5, 2.5, 0.0),
				new PlayerState("b", 3.5, 1.5, 3.0)));
		assertEquals("STATE 2 a 1.5 2.5 0.0 b 3.5 1.5 3.0", Protocol.serialize(s));
	}

	@Test
	void serializeEmptyState() {
		assertEquals("STATE 0", Protocol.serialize(new State(List.of())));
	}

	@Test
	void serializedLinesHaveNoNewlineOrTrailingSpace() {
		Message[] messages = {
				new Hello("a"), new Welcome("a"), new Winner("a"), new Bye(),
				new Input(PlayerInput.NONE), new MazeData("F", 1, 1),
				new Setup(0.5, 0.5, 0, 0, 0), new State(List.of()),
				new State(List.of(new PlayerState("a", 1, 2, 3)))
		};
		for (Message m : messages) {
			String line = Protocol.serialize(m);
			assertFalse(line.contains("\n") || line.contains("\r"), "A capo in: " + line);
			assertEquals(line.trim(), line, "Spazi ai bordi in: " + line);
		}
	}

	// ---- parse: righe valide ----

	@Test
	void parseSimpleMessages() {
		assertEquals(new Hello("mario"), Protocol.parse("HELLO mario"));
		assertEquals(new Welcome("mario"), Protocol.parse("WELCOME mario"));
		assertEquals(new Winner("anna"), Protocol.parse("WINNER anna"));
		assertEquals(new Bye(), Protocol.parse("BYE"));
	}

	@Test
	void parseInput() {
		assertEquals(new Input(new PlayerInput(1, 0, -1)), Protocol.parse("INPUT 1.0 0.0 -1.0"));
		assertEquals(new Input(PlayerInput.NONE), Protocol.parse("INPUT 0 0 0"));
	}

	@Test
	void parseMazeData() {
		assertEquals(new MazeData("93C6", 2, 2), Protocol.parse("MAZE 93C6 2 2"));
	}

	@Test
	void parseSetup() {
		assertEquals(new Setup(0.5, 0.5, 1.5, 3, 4), Protocol.parse("SETUP 0.5 0.5 1.5 3 4"));
	}

	@Test
	void parseStateWithPlayers() {
		State expected = new State(List.of(
				new PlayerState("a", 1.5, 2.5, 0.0),
				new PlayerState("b", 3.5, 1.5, 3.0)));
		assertEquals(expected, Protocol.parse("STATE 2 a 1.5 2.5 0.0 b 3.5 1.5 3.0"));
	}

	@Test
	void parseEmptyState() {
		assertEquals(new State(List.of()), Protocol.parse("STATE 0"));
	}

	@Test
	void parseErrorKeepsWholeText() {
		assertEquals(new ErrorMessage("qualcosa non va"), Protocol.parse("ERROR qualcosa non va"));
		assertEquals(new ErrorMessage("testo con   spazi"), Protocol.parse("ERROR   testo con   spazi  "));
	}

	// ---- parse: spazi e formattazione ----

	@Test
	void parseIgnoresSpacesAtTheEdges() {
		assertEquals(new Hello("mario"), Protocol.parse("   HELLO mario   "));
		assertEquals(new Bye(), Protocol.parse("  BYE "));
		assertEquals(new ErrorMessage("ciao"), Protocol.parse("  ERROR ciao"));
	}

	@Test
	void parseAcceptsMultipleSpacesAndTabs() {
		assertEquals(new Hello("mario"), Protocol.parse("HELLO    mario"));
		assertEquals(new Hello("mario"), Protocol.parse("HELLO\tmario"));
		assertEquals(new Input(new PlayerInput(1, 0, -1)), Protocol.parse("INPUT  1.0   0.0\t-1.0"));
	}

	@Test
	void parseAcceptsScientificNotation() {
		assertEquals(new Input(new PlayerInput(1.0E-5, 0, 0)), Protocol.parse("INPUT 1.0E-5 0.0 0.0"));
	}

	// ---- parse: righe non valide ----

	@Test
	void parseNullThrows() {
		assertThrows(IllegalArgumentException.class, () -> Protocol.parse(null));
	}

	@ParameterizedTest
	@ValueSource(strings = { "", "   ", "\t", "\n" })
	void parseEmptyLineThrows(String line) {
		assertThrows(IllegalArgumentException.class, () -> Protocol.parse(line));
	}

	@ParameterizedTest
	@ValueSource(strings = { "CIAO", "CIAO mario", "hello mario", "Hello mario", "ERRORE qualcosa", "HELLOmario", "123" })
	void parseUnknownCommandThrows(String line) {
		assertThrows(IllegalArgumentException.class, () -> Protocol.parse(line));
	}

	@ParameterizedTest
	@ValueSource(strings = {
			"HELLO", "HELLO a b",
			"WELCOME", "WELCOME a b",
			"WINNER", "WINNER a b",
			"BYE ciao",
			"INPUT", "INPUT 1 2", "INPUT 1 2 3 4",
			"MAZE", "MAZE F 1", "MAZE F 1 1 1",
			"SETUP", "SETUP 1 2 3 4", "SETUP 1 2 3 4 5 6",
			"ERROR"
	})
	void parseWrongNumberOfWordsThrows(String line) {
		assertThrows(IllegalArgumentException.class, () -> Protocol.parse(line));
	}

	@ParameterizedTest
	@ValueSource(strings = {
			"INPUT a b c", "INPUT 1,5 0 0",
			"MAZE F x 1", "MAZE F 1 y", "MAZE F 1.5 1",
			"SETUP a 0.5 0 0 0", "SETUP 0.5 0.5 0 1.5 0", "SETUP 0.5 0.5 0 0 z"
	})
	void parseInvalidNumbersThrows(String line) {
		assertThrows(IllegalArgumentException.class, () -> Protocol.parse(line));
	}

	@ParameterizedTest
	@ValueSource(strings = { "MAZE F 0 1", "MAZE F 1 0", "MAZE F -1 1", "MAZE F 1 -1" })
	void parseInvalidMazeSizeThrows(String line) {
		assertThrows(IllegalArgumentException.class, () -> Protocol.parse(line));
	}

	@ParameterizedTest
	@ValueSource(strings = { "SETUP -0.5 0.5 0 0 0", "SETUP 0.5 -0.5 0 0 0", "SETUP 0.5 0.5 0 -1 0", "SETUP 0.5 0.5 0 0 -1" })
	void parseNegativeSetupValuesThrows(String line) {
		assertThrows(IllegalArgumentException.class, () -> Protocol.parse(line));
	}

	@ParameterizedTest
	@ValueSource(strings = {
			"STATE",                          // manca il conteggio
			"STATE x",                        // conteggio non numerico
			"STATE -1",                       // conteggio negativo
			"STATE 1",                        // dichiara 1 giocatore, ne mancano i dati
			"STATE 2 a 1 2 3",                // dichiara 2, ne manda 1
			"STATE 1 a 1 2 3 b 4 5 6",        // dichiara 1, ne manda 2
			"STATE 1 a 1 2",                  // giocatore incompleto
			"STATE 1 a x 2 3"                 // numero non valido
	})
	void parseInvalidStateThrows(String line) {
		assertThrows(IllegalArgumentException.class, () -> Protocol.parse(line));
	}

	// ---- giro completo ----

	@Test
	void roundtripSimpleMessages() {
		assertRoundtrip(new Hello("mario"));
		assertRoundtrip(new Welcome("mario"));
		assertRoundtrip(new Winner("anna"));
		assertRoundtrip(new Bye());
	}

	@Test
	void roundtripInput() {
		assertRoundtrip(new Input(PlayerInput.NONE));
		assertRoundtrip(new Input(new PlayerInput(1, 0, -1)));
		assertRoundtrip(new Input(new PlayerInput(0.7071067811865475, -0.7071067811865475, 1)));
		assertRoundtrip(new Input(new PlayerInput(1.0E-5, 123456789.123, -0.1)));
	}

	@Test
	void roundtripMazeData() {
		assertRoundtrip(new MazeData("F", 1, 1));
		assertRoundtrip(new MazeData("93C6", 2, 2));
	}

	@Test
	void roundtripSetup() {
		assertRoundtrip(new Setup(0.5, 0.5, 0, 0, 0));
		assertRoundtrip(new Setup(12.3456789, 7.000001, 6.283, 12, 8));
	}

	@Test
	void roundtripState() {
		assertRoundtrip(new State(List.of()));
		assertRoundtrip(new State(List.of(new PlayerState("a", 1.5, 2.5, 0.0))));
		assertRoundtrip(new State(List.of(
				new PlayerState("a", 1.5, 2.5, 0.0),
				new PlayerState("b", 3.25, 1.125, 3.14),
				new PlayerState("c", 0.2, 0.2, 6.2))));
	}

	@Test
	void roundtripErrorMessage() {
		assertRoundtrip(new ErrorMessage("x"));
		assertRoundtrip(new ErrorMessage("qualcosa non va"));
		assertRoundtrip(new ErrorMessage("testo   con spazi    interni"));
	}

	@Test
	void roundtripWithEncodedMaze() {
		Maze maze = MazeGenerator.generateMaze(8, 5, new Random(3));
		MazeData data = new MazeData(MazeEncoder.encode(maze), 8, 5);

		MazeData parsed = (MazeData) Protocol.parse(Protocol.serialize(data));
		assertEquals(data, parsed);

		Maze copy = MazeEncoder.decode(parsed.mazeEncoded(), parsed.width(), parsed.height());
		assertEquals(MazePrinter.toAscii(maze), MazePrinter.toAscii(copy));
	}

	// ---- ErrorMessage: pulizia del testo ----

	@Test
	void errorMessageReplacesNewlines() {
		assertEquals("a b", new ErrorMessage("a\nb").msg());
		assertEquals("a b", new ErrorMessage("a\rb").msg());
		assertFalse(Protocol.serialize(new ErrorMessage("riga1\r\nriga2")).contains("\n"));
		assertFalse(Protocol.serialize(new ErrorMessage("riga1\r\nriga2")).contains("\r"));
	}

	@Test
	void errorMessageIsTrimmed() {
		assertEquals("ciao", new ErrorMessage("  ciao  ").msg());
		assertEquals("ciao", new ErrorMessage("ciao\n").msg());
	}

	@Test
	void errorMessageNullOrBlankThrows() {
		assertThrows(IllegalArgumentException.class, () -> new ErrorMessage(null));
		assertThrows(IllegalArgumentException.class, () -> new ErrorMessage(""));
		assertThrows(IllegalArgumentException.class, () -> new ErrorMessage("   "));
		assertThrows(IllegalArgumentException.class, () -> new ErrorMessage("\n"));
	}

	// ---- validazione degli id ----

	@ParameterizedTest
	@ValueSource(strings = { "mario", "a", "Mario_99", "giocatore-1" })
	void validIdsAreAccepted(String id) {
		assertDoesNotThrow(() -> Protocol.validateId(id));
		assertDoesNotThrow(() -> new Hello(id));
	}

	@ParameterizedTest
	@ValueSource(strings = { "", " ", "   ", "mario rossi", " mario", "mario ", "mario\n", "a\tb", "a\rb" })
	void invalidIdsAreRejected(String id) {
		assertThrows(IllegalArgumentException.class, () -> Protocol.validateId(id));
	}

	@Test
	void nullIdIsRejected() {
		assertThrows(IllegalArgumentException.class, () -> Protocol.validateId(null));
	}

	@Test
	void everyMessageWithAnIdValidatesIt() {
		assertThrows(IllegalArgumentException.class, () -> new Hello("mario rossi"));
		assertThrows(IllegalArgumentException.class, () -> new Welcome(null));
		assertThrows(IllegalArgumentException.class, () -> new Winner(""));
		assertThrows(IllegalArgumentException.class, () -> new PlayerState("a b", 0, 0, 0));
	}

	// ---- validazione di dimensioni e coordinate ----

	@Test
	void validateDimensionsNeedsAtLeastOne() {
		assertDoesNotThrow(() -> Protocol.validateDimensions(1, 1));
		assertThrows(IllegalArgumentException.class, () -> Protocol.validateDimensions(0, 1));
		assertThrows(IllegalArgumentException.class, () -> Protocol.validateDimensions(1, 0));
		assertThrows(IllegalArgumentException.class, () -> Protocol.validateDimensions(-3, 5));
	}

	@Test
	void validateCoordinateAllowsZeroButNotNegative() {
		assertDoesNotThrow(() -> Protocol.validateCoordinate(0, 0));
		assertDoesNotThrow(() -> Protocol.validateCoordinate(2.5, 0.1));
		assertThrows(IllegalArgumentException.class, () -> Protocol.validateCoordinate(-0.1, 0));
		assertThrows(IllegalArgumentException.class, () -> Protocol.validateCoordinate(0, -0.1));
	}

	@Test
	void setupAcceptsTreasureInCellZero() {
		assertDoesNotThrow(() -> new Setup(0.5, 0.5, 0, 0, 0));
	}

	@Test
	void mazeDataRejectsNullAndBadSize() {
		assertThrows(IllegalArgumentException.class, () -> new MazeData(null, 1, 1));
		assertThrows(IllegalArgumentException.class, () -> new MazeData("F", 0, 1));
		assertThrows(IllegalArgumentException.class, () -> new MazeData("F", 1, -1));
	}

	// ---- State: lista immutabile ----

	@Test
	void stateCopiesTheList() {
		PlayerState ps = new PlayerState("a", 1, 2, 3);
		List<PlayerState> source = new ArrayList<>(List.of(ps));
		State state = new State(source);

		source.clear();

		assertEquals(1, state.players().size());
		assertThrows(UnsupportedOperationException.class, () -> state.players().add(ps));
	}
}