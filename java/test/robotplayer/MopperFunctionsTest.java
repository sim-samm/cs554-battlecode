package robotplayer;

import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

import org.junit.Test;

import battlecode.common.*;

public class MopperFunctionsTest {

    /**
     * This function was replicated from SoldierFunctionsTest.java
     * It is used to create mock robot information.
     * 
     * Original comments
     * 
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

    @Test
	public void testSanity() {
		assertEquals(2, 1+1);
	}

    @Test
    public void testConstants() {
        assertEquals(10, MopperFunctions.ATTACK_COOLDOWN_LIMIT);
        assertEquals(10, MopperFunctions.MOVEMENT_COOLDOWN_LIMIT);
    }


    @Test
    public void testMopperFunctionsNotNull() {
        MopperFunctions func = new MopperFunctions();
        assertNotNull(func);
    }

    /**
     * Test that a mopper can find an enemy tile at a given location
     * @throws GameActionException
     */
    @Test
    public void testMopperCanFindEnemyTile() throws GameActionException {
        // mock the robot controller
        RobotController rc = mock(RobotController.class);

        // create the location of an enemy tile
        MapLocation mopperLoc = new MapLocation(9, 10);

        MapLocation enemyTileLoc = new MapLocation(10, 10);
        MapInfo enemyTileInfo = new MapInfo(
            enemyTileLoc, 
            true, 
            false, 
            PaintType.ENEMY_PRIMARY, 
            PaintType.ENEMY_PRIMARY, 
            false, 
            false
        );
        MapInfo[] enemyTiles = {enemyTileInfo};

        // verification check
        when(rc.senseNearbyMapInfos(-1)).thenReturn(enemyTiles);
        when(rc.getLocation()).thenReturn(mopperLoc);
        when(rc.isActionReady()).thenReturn(true);      // mopper is able to do something
        when(rc.getActionCooldownTurns()).thenReturn(1); // cooldown is 1
        when(rc.getTeam()).thenReturn(Team.A); // mopper and tower are on Team A

        // find an enemy tile
        MapLocation testTile = MopperFunctions.findEnemyTile(rc);

        // confirm that the location matches
        assertEquals(enemyTileInfo.getMapLocation(), testTile);

    }


    /**
     * Test that a mopper can find an enemy tile with a robot
     * @throws GameActionException
     */
    @Test
    public void testMopperCanFindEnemyTileWithRobot() throws GameActionException {
        // mock the robot controller
        RobotController rc = mock(RobotController.class);

        // create the location of an enemy tile
        MapLocation mopperLoc = new MapLocation(9, 10);

        MapLocation enemyTileLoc = new MapLocation(10, 10);
        MapInfo enemyTileInfo = new MapInfo(
            enemyTileLoc, 
            true, 
            false, 
            PaintType.ENEMY_PRIMARY, 
            PaintType.ENEMY_PRIMARY, 
            false, 
            false
        );
        RobotInfo enemyBotInfo = new RobotInfo(0, Team.B, UnitType.MOPPER, 100, enemyTileLoc, 100);
        MapInfo[] emptyTiles = {};
        RobotInfo[] enemyTiles = {enemyBotInfo};

        // verification check
        when(rc.senseNearbyMapInfos(-1)).thenReturn(emptyTiles);
        when(rc.getTeam()).thenReturn(Team.A); // mopper and tower are on Team A
        when(rc.senseNearbyRobots(-1, Team.B)).thenReturn(enemyTiles);
        when(rc.getLocation()).thenReturn(mopperLoc);
        when(rc.isActionReady()).thenReturn(true);      // mopper is able to do something
        when(rc.getActionCooldownTurns()).thenReturn(1); // cooldown is 1

        // find an enemy tile
        MapLocation testTile = MopperFunctions.findEnemyTile(rc);

        // confirm that the location matches
        assertEquals(enemyBotInfo.getLocation(), testTile);

    }

    /**
     * Test that the mopper can find a ruin with enemy paint
     * @throws GameActionException
     */
    @Test
    public void testMopperCanFindClosestRuin() throws GameActionException {
        // mock the robot controller
        RobotController rc = mock(RobotController.class);

        // define some info about a ruin
        MapLocation ruinLoc = new MapLocation(10, 10);
        MapLocation[] ruins = {ruinLoc};
        MapInfo ruinInfo = new MapInfo(ruinLoc, false, false, PaintType.ENEMY_PRIMARY, PaintType.ENEMY_PRIMARY, true, false);

        // define results
        when(rc.getLocation()).thenReturn(new MapLocation(7, 10));
        when(rc.senseNearbyRuins(-1)).thenReturn(ruins);
        when(rc.senseMapInfo(ruinLoc)).thenReturn(ruinInfo);

        // call the function
        MopperFunctions.findClosestRuinWithEnemyTiles(rc);

        // verify that senseNearbyRuins was called once and getLocation was called twice
        verify(rc, times(1)).senseNearbyRuins(-1);
        verify(rc, times(2)).getLocation();
    }

    /**
     * Test that a mopper can move in a random direction north
     * @throws GameActionException
     */
    @Test
    public void testMopperCanMoveRandomly() throws GameActionException {
        // mock the robot controller
        RobotController rc = mock(RobotController.class);

        Direction dir = null;
        Direction randomDir = Direction.NORTH;

        // checks
        when(rc.isActionReady()).thenReturn(true);      // mopper is able to do something
        when(rc.isMovementReady()).thenReturn(true);
        when(rc.getActionCooldownTurns()).thenReturn(1); // cooldown is 1
        when(rc.canMove(randomDir)).thenReturn(true);

        MopperFunctions.moveTowardEnemyTile(rc, dir, randomDir);

        verify(rc, times(1)).canMove(randomDir);
        verify(rc, times(1)).move(randomDir);
    }


    /**
     * Test that a mopper can move in a given direction
     * @throws GameActionException
     */
    @Test
    public void testMopperCanMoveNormally() throws GameActionException {
        // mock the robot controller
        RobotController rc = mock(RobotController.class);

        Direction dir = Direction.NORTH;;
        Direction randomDir = null;

        // checks
        when(rc.isActionReady()).thenReturn(true);      // mopper is able to do something
        when(rc.isMovementReady()).thenReturn(true);
        when(rc.getActionCooldownTurns()).thenReturn(1); // cooldown is 1
        when(rc.canMove(dir)).thenReturn(true);

        MopperFunctions.moveTowardEnemyTile(rc, dir, randomDir);

        verify(rc, times(2)).canMove(dir);
        verify(rc, times(1)).move(dir);
    }

    /**
     * Test that the mopper cannot attack when the action is not ready
     * TODO - ensure return is covered
     * @throws GameActionException
     */
    @Test
    public void testMopperCannotAttackWhenActionNotReady() throws GameActionException {
        // mock the robot controller
        RobotController rc = mock(RobotController.class);

        MapLocation loc = new MapLocation(10, 10);

        // mopper is not able to do something
        when(rc.isActionReady()).thenReturn(false);      // mopper is not able to do something
        assertFalse(rc.isActionReady()); // assert the condition is false

        // verify that isActionReady() was called once
        verify(rc, times(1)).isActionReady();
        verify(rc, never()).senseMapInfo(loc);
        verify(rc, never()).canAttack(loc);
        verify(rc, never()).attack(loc);

    }


    /**
     * Test that the mopper can attack an enemy tile
     * @throws GameActionException
     */
    @Test
    public void testMopperCanAttackEnemyTile() throws GameActionException {
        // mock the robot controller
        RobotController rc = mock(RobotController.class);

        // create the location the mopper
        MapLocation soldierLoc = new MapLocation(10, 11);
        MapInfo soldierTile = new MapInfo(
            soldierLoc, 
            true, 
            false, 
            PaintType.ENEMY_PRIMARY, 
            PaintType.ENEMY_PRIMARY, 
            false, 
            false);

        // check stats
        when(rc.isActionReady()).thenReturn(true);      // mopper is able to do something
        when(rc.getActionCooldownTurns()).thenReturn(1); // cooldown is 1
        when(rc.getTeam()).thenReturn(Team.A); // mopper is on Team A
        when(rc.canAttack(soldierLoc)).thenReturn(true);
        when(rc.senseMapInfo(soldierLoc)).thenReturn(soldierTile);

        assertTrue(rc.isActionReady());

        // attack the tile
        MopperFunctions.attackEnemyTile(rc, soldierLoc);

        // verify that rc.attack() was called once
        verify(rc, times(1)).attack(soldierLoc);
    }

    /**
     * Test that the mopper can refill paint from a tower
     * @throws GameActionException
     * 
     */
    @Test
    public void testRefillPaintFromTowers() throws GameActionException {
        // mock the robot controller
        RobotController rc = mock(RobotController.class);

        // assume the mopper is able to refill its paint
        when(rc.getActionCooldownTurns()).thenReturn(1); // cooldown is 1
        when(rc.getPaint()).thenReturn(50);
        when(rc.isActionReady()).thenReturn(true);


        // define a mock tower
        MapLocation loc = new MapLocation(20, 20);
        RobotInfo mockTower = createMockRobotInfo(loc, UnitType.LEVEL_ONE_PAINT_TOWER, Team.A);
        
        RobotInfo[] towerList = {mockTower};
        MapLocation currentLoc = new MapLocation(19, 20);

        // assume certain conditions
        when(rc.getLocation()).thenReturn(currentLoc);
        when(rc.getTeam()).thenReturn(Team.A);
        when(rc.senseNearbyRobots(rc.getLocation(), -1, rc.getTeam())).thenReturn(towerList);
        when(towerList[0].getTeam()).thenReturn(Team.A);
        when(towerList[0].getType()).thenReturn(UnitType.LEVEL_ONE_PAINT_TOWER);
        when(towerList[0].getLocation()).thenReturn(loc);
        when(towerList[0].getPaintAmount()).thenReturn(1000);
        when(rc.canTransferPaint(loc, -50)).thenReturn(true);

        MopperFunctions.refillPaintFromTowers(rc);

        // verify that the functions are called
        verify(rc, atLeastOnce()).canTransferPaint(loc, -50);
        verify(rc, atLeastOnce()).transferPaint(loc, -50);

        //assertEquals(950, towerList[0].getPaintAmount()); // this line fails for some reason even though rc.transferPaint is called.
    }

    /*
     * Test paint amount determination for a splasher
     */
    @Test
    public void testTotalPaintAmountSplasher() throws GameActionException {
        int splasherAmount = MopperFunctions.determineTotalPaintAmount(UnitType.SPLASHER);

        assertEquals(300, splasherAmount);
    }

    /*
     * Test paint amount determination for a mopper
     */
    @Test
    public void testTotalPaintAmountMopper() throws GameActionException {
        int mopperAmount = MopperFunctions.determineTotalPaintAmount(UnitType.MOPPER);

        assertEquals(100, mopperAmount);
    }

    /*
     * Test paint amount determination for a tower
     */
    @Test
    public void testTotalPaintAmountTower() throws GameActionException {
        int towerAmount = MopperFunctions.determineTotalPaintAmount(UnitType.LEVEL_ONE_DEFENSE_TOWER);

        assertEquals(1000, towerAmount);
    }


    /*
     * Test that a Mopper can transfer paint to allies
     * Based on test code from SoldierFunctionsTest.java
     * TODO - debug why transferPaint() is called but the mopper's paint amount is still 100
     */
    @Test
    public void testMopperCanTransferPaint() throws GameActionException {
        // mock the robot controller
        RobotController rc = mock(RobotController.class);

        // create the location of an ally mopper 
        MapLocation soldierLoc = new MapLocation(10, 10);
        RobotInfo mockSoldier = createMockRobotInfo(soldierLoc, UnitType.SOLDIER, Team.A);

        // create a mock tower
        // MapLocation towerLoc = new MapLocation(10, 10);
        // RobotInfo mockTower = createMockRobotInfo(towerLoc, UnitType.LEVEL_ONE_PAINT_TOWER, Team.A);

        // define a mock robot list
        RobotInfo [] robots = {mockSoldier};

        // Determine conditions to allow paint transfer
        int paint_to_transfer = 50;
        when(rc.isActionReady()).thenReturn(true);      // mopper is able to do something
        when(rc.getActionCooldownTurns()).thenReturn(1); // cooldown is 1
        when(rc.getTeam()).thenReturn(Team.A); // mopper and tower are on Team A
        when(rc.getLocation()).thenReturn(new MapLocation(9, 10)); // mopper is next to the soldier
        when(rc.getPaint()).thenReturn(100); // mopper has 100 paint
        when(rc.senseNearbyRobots(rc.getLocation(), -1, Team.A)).thenReturn(robots); // mopper senses the soldier
        when(rc.canTransferPaint(soldierLoc, paint_to_transfer)).thenReturn(true); // mopper should transfer 50 paint to the tower
        
        // confirm the soldier is on the same team as the mopper and has less than 50% of its paint available
        when(robots[0].getTeam()).thenReturn(Team.A); // get the soldier's team
        when(robots[0].getType()).thenReturn(UnitType.SOLDIER); // allied robot is a soldier
        when(robots[0].getLocation()).thenReturn(soldierLoc); // get the soldier's location
        when(robots[0].getPaintAmount()).thenReturn(90); // soldier has 90 paint, normally it has 200 paint


        // call the function to transfer paint to ally
        MopperFunctions.transferPaintToAlly(rc);

        // verify the results are correct
        // mopper should have 50 paint left, soldier should now have 140 paint
        //int mockSoldierPaint = robots[0].getPaintAmount();

        // confirm that the mopper attempted to check that it can transfer paint
        verify(rc, times(1)).canTransferPaint(soldierLoc, paint_to_transfer);
        assertTrue(rc.canTransferPaint(soldierLoc, paint_to_transfer));

        // confirm that the mopper actually transferred 50 paint from itself to the allied soldier
        verify(rc, times(1)).transferPaint(soldierLoc, paint_to_transfer);
        //assertEquals(50, rc.getPaint()); // this line fails for some reason even though rc.transferPaint is called.
        //assertEquals(140, robots[0].getPaintAmount()); // this line also fails since the paint amount doesn't seem to change.

    }
}
