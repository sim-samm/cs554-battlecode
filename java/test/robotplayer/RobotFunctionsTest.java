package robotplayer;

import static org.junit.Assert.fail;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.withSettings;

import org.junit.Test;

import battlecode.common.Direction;
import battlecode.common.GameActionException;
import battlecode.common.MapLocation;
import battlecode.common.RobotController;
import battlecode.common.RobotInfo;
import battlecode.common.Team;
import battlecode.common.UnitType;

public class RobotFunctionsTest {

    /*
     * All tests below are extracted from SoldierFunctionsTest.java
     * 
     * 
     */

    /**
     * Helper method to create a mock RobotInfo with fields set via reflection.
     * With mockito-inline, we can mock final classes and fields.
     */
    private RobotInfo createMockRobotInfo(MapLocation location, UnitType type, Team team) {
        RobotInfo robot = mock(RobotInfo.class, withSettings().lenient());
        try {
            // Use reflection to set final fields - mockito-inline allows this
            java.lang.reflect.Field locationField = RobotInfo.class.getDeclaredField("location");
            locationField.setAccessible(true);
            locationField.set(robot, location);
            
            java.lang.reflect.Field typeField = RobotInfo.class.getDeclaredField("type");
            typeField.setAccessible(true);
            typeField.set(robot, type);
            
            java.lang.reflect.Field teamField = RobotInfo.class.getDeclaredField("team");
            teamField.setAccessible(true);
            teamField.set(robot, team);
        } catch (Exception e) {
            fail("Could not set RobotInfo fields via reflection: " + e.getMessage());
        }
        return robot;
    }

    /**
     * Test: attackNearestEnemy_ExploresWhenNoEnemies
     * Verifies that attackNearestEnemy moves randomly when no enemies are found.
     */
    @Test
    public void testAttackNearestEnemy_ExploresWhenNoEnemies() throws GameActionException {
        RobotController rc = mock(RobotController.class);
        when(rc.getTeam()).thenReturn(Team.A);
        
        // No enemies nearby
        RobotInfo[] enemies = new RobotInfo[0];
        when(rc.senseNearbyRobots(-1, Team.A.opponent())).thenReturn(enemies);
        
        // Mock movement ready
        when(rc.isMovementReady()).thenReturn(true);
        when(rc.canMove(any(Direction.class))).thenReturn(true);
        
        // Create directions array
        Direction[] directions = {
            Direction.NORTH, Direction.NORTHEAST, Direction.EAST, Direction.SOUTHEAST,
            Direction.SOUTH, Direction.SOUTHWEST, Direction.WEST, Direction.NORTHWEST
        };
        
        // Call the method
        RobotFunctions.attackNearestEnemy(rc, directions);
        
        // Verify it tried to sense enemies
        verify(rc, times(1)).senseNearbyRobots(-1, Team.A.opponent());
        // Verify it checked if movement is ready
        verify(rc, atLeastOnce()).isMovementReady();
        // Verify it attempted to move (exploration)
        verify(rc, atLeastOnce()).canMove(any(Direction.class));
        verify(rc, times(1)).move(any(Direction.class));
    }



        /**
     * Test: attackNearestEnemy_AttacksWhenEnemyInRange
     * Verifies that attackNearestEnemy attacks when an enemy is in attack range.
     */
    @Test
    public void testAttackNearestEnemy_AttacksWhenEnemyInRange() throws GameActionException {
        RobotController rc = mock(RobotController.class);
        MapLocation soldierLoc = new MapLocation(10, 10);
        MapLocation enemyLoc = new MapLocation(11, 10);
        when(rc.getLocation()).thenReturn(soldierLoc);
        when(rc.getTeam()).thenReturn(Team.A);
        
        // Create mock enemy
        RobotInfo enemy = createMockRobotInfo(enemyLoc, UnitType.SOLDIER, Team.B);
        when(enemy.getLocation()).thenReturn(enemyLoc);
        RobotInfo[] enemies = {enemy};
        when(rc.senseNearbyRobots(-1, Team.A.opponent())).thenReturn(enemies);
        
        // Enemy is in attack range
        when(rc.canAttack(enemyLoc)).thenReturn(true);
        
        // Create directions array
        Direction[] directions = {
            Direction.NORTH, Direction.NORTHEAST, Direction.EAST, Direction.SOUTHEAST,
            Direction.SOUTH, Direction.SOUTHWEST, Direction.WEST, Direction.NORTHWEST
        };
        
        // Call the method
        RobotFunctions.attackNearestEnemy(rc, directions);
        
        // Verify it sensed enemies
        verify(rc, times(1)).senseNearbyRobots(-1, Team.A.opponent());
        // Verify it checked if it can attack
        verify(rc, times(1)).canAttack(enemyLoc);
        // Verify it attacked
        verify(rc, times(1)).attack(enemyLoc);
        // Verify it did not move (enemy in range)
        verify(rc, never()).move(any(Direction.class));
    }

    /**
     * Test: attackNearestEnemy_MovesTowardEnemyWhenOutOfRange
     * Verifies that attackNearestEnemy moves toward an enemy when found but out of attack range.
     */
    @Test
    public void testAttackNearestEnemy_MovesTowardEnemyWhenOutOfRange() throws GameActionException {
        RobotController rc = mock(RobotController.class);
        MapLocation soldierLoc = new MapLocation(10, 10);
        MapLocation enemyLoc = new MapLocation(15, 15);
        when(rc.getLocation()).thenReturn(soldierLoc);
        when(rc.getTeam()).thenReturn(Team.A);
        
        // Create mock enemy
        RobotInfo enemy = createMockRobotInfo(enemyLoc, UnitType.SOLDIER, Team.B);
        when(enemy.getLocation()).thenReturn(enemyLoc);
        RobotInfo[] enemies = {enemy};
        when(rc.senseNearbyRobots(-1, Team.A.opponent())).thenReturn(enemies);
        
        // Enemy is out of attack range
        when(rc.canAttack(enemyLoc)).thenReturn(false);
        
        // Movement is ready
        when(rc.isMovementReady()).thenReturn(true);
        Direction dirToEnemy = soldierLoc.directionTo(enemyLoc);
        when(rc.canMove(dirToEnemy)).thenReturn(true);
        
        // Create directions array
        Direction[] directions = {
            Direction.NORTH, Direction.NORTHEAST, Direction.EAST, Direction.SOUTHEAST,
            Direction.SOUTH, Direction.SOUTHWEST, Direction.WEST, Direction.NORTHWEST
        };
        
        // Call the method
        RobotFunctions.attackNearestEnemy(rc, directions);
        
        // Verify it sensed enemies
        verify(rc, times(1)).senseNearbyRobots(-1, Team.A.opponent());
        // Verify it checked if it can attack
        verify(rc, times(1)).canAttack(enemyLoc);
        // Verify it moved toward the enemy
        verify(rc, times(1)).isMovementReady();
        verify(rc, times(1)).canMove(dirToEnemy);
        verify(rc, times(1)).move(dirToEnemy);
    }


    /**
     * Abstracted out of SoldierFunctionsTest.java
     * Original comments
     * Test: attackNearestEnemy_HandlesBlockedMovement
     * Verifies that attackNearestEnemy tries alternative directions when random exploration is blocked.
     */
    @Test
    public void testAttackNearestEnemy_HandlesBlockedMovement() throws GameActionException {
        RobotController rc = mock(RobotController.class);
        when(rc.getTeam()).thenReturn(Team.A);
        
        // No enemies nearby
        RobotInfo[] enemies = new RobotInfo[0];
        when(rc.senseNearbyRobots(-1, Team.A.opponent())).thenReturn(enemies);
        
        // Movement is ready
        when(rc.isMovementReady()).thenReturn(true);
        
        // First direction is blocked, but second works
        Direction[] directions = {
            Direction.NORTH, Direction.NORTHEAST, Direction.EAST, Direction.SOUTHEAST,
            Direction.SOUTH, Direction.SOUTHWEST, Direction.WEST, Direction.NORTHWEST
        };
        when(rc.canMove(Direction.NORTH)).thenReturn(false);
        when(rc.canMove(Direction.NORTHEAST)).thenReturn(true);
        
        // Call the method
        RobotFunctions.attackNearestEnemy(rc, directions);
        
        // Verify it tried multiple directions
        verify(rc, atLeastOnce()).canMove(any(Direction.class));
        // Verify it eventually moved
        verify(rc, times(1)).move(any(Direction.class));
    }
}
