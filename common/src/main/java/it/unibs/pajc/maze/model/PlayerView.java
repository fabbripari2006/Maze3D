package it.unibs.pajc.maze.model;

public interface PlayerView {
    String getId();
    double getX(); 
    double getY(); 
    double getAngle();
    double getDirX(); 
    double getDirY();
    int getCellX(); 
    int getCellY();
    int getTreasureX(); 
    int getTreasureY();
}