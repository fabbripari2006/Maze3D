package it.unibs.pajc.maze.net;

public sealed interface Message permits Bye, ErrorMessage, Hello, Input, MazeData, Setup, State, Welcome, Winner {

	String toLine();
}
