package robotplayer;

import battlecode.common.*;

/**
 * Interface defining the contract for all unit handlers.
 * Each unit type (Soldier, Mopper, Splasher, Tower) will implement this interface
 * to provide polymorphic behavior.
 */
public interface UnitHandler {
    /**
     * Runs a single turn for the unit.
     * This method is called once per turn by the main RobotPlayer.run() loop.
     * 
     * @param rc The RobotController instance for interacting with the game world
     * @throws GameActionException If a game action fails
     */
    void run(RobotController rc) throws GameActionException;
}

