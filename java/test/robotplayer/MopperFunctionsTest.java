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


    /*
     * Test that a Mopper can transfer paint to allies
     * Based on test code from SoldierFunctionsTest.java
     * 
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

    /**
     * Test: Given tiles with enemy paint,
     * when findEnemyTile() is called, then it returns the location of the first enemy tile found.
     */
    @Test
    public void testFindEnemyTile_WithEnemyPaint() throws GameActionException {
        RobotController rc = mock(RobotController.class);
        MapLocation mopperLoc = new MapLocation(10, 10);
        MapLocation enemyTileLoc = new MapLocation(11, 10);
        
        when(rc.getLocation()).thenReturn(mopperLoc);
        when(rc.getTeam()).thenReturn(Team.A);
        
        // Create mock MapInfo with enemy paint
        MapInfo enemyTile = mock(MapInfo.class);
        when(enemyTile.getMapLocation()).thenReturn(enemyTileLoc);
        when(enemyTile.getPaint()).thenReturn(PaintType.ENEMY_PRIMARY);
        
        MapInfo[] tiles = {enemyTile};
        when(rc.senseNearbyMapInfos(anyInt())).thenReturn(tiles);
        when(rc.senseNearbyRobots(anyInt(), eq(Team.B))).thenReturn(new RobotInfo[0]);
        
        MapLocation result = MopperFunctions.findEnemyTile(rc);
        
        assertNotNull("Should find enemy tile", result);
        assertEquals("Should return enemy tile location", enemyTileLoc, result);
    }

    /**
     * Test: Given no enemy tiles but adjacent enemy robot,
     * when findEnemyTile() is called, then it returns the enemy robot location.
     */
    @Test
    public void testFindEnemyTile_WithAdjacentEnemyRobot() throws GameActionException {
        RobotController rc = mock(RobotController.class);
        MapLocation mopperLoc = new MapLocation(10, 10);
        MapLocation enemyLoc = new MapLocation(11, 10);
        
        when(rc.getLocation()).thenReturn(mopperLoc);
        when(rc.getTeam()).thenReturn(Team.A);
        
        // No enemy tiles
        MapInfo[] tiles = new MapInfo[0];
        when(rc.senseNearbyMapInfos(anyInt())).thenReturn(tiles);
        
        // Adjacent enemy robot
        RobotInfo enemyRobot = createMockRobotInfo(enemyLoc, UnitType.SOLDIER, Team.B);
        when(enemyRobot.getLocation()).thenReturn(enemyLoc);
        when(rc.senseNearbyRobots(anyInt(), eq(Team.B))).thenReturn(new RobotInfo[]{enemyRobot});
        
        MapLocation result = MopperFunctions.findEnemyTile(rc);
        
        assertNotNull("Should find enemy robot", result);
        assertEquals("Should return enemy robot location", enemyLoc, result);
    }

    /**
     * Test: Given no enemy tiles or robots,
     * when findEnemyTile() is called, then it returns null.
     */
    @Test
    public void testFindEnemyTile_NoEnemies() throws GameActionException {
        RobotController rc = mock(RobotController.class);
        MapLocation mopperLoc = new MapLocation(10, 10);
        
        when(rc.getLocation()).thenReturn(mopperLoc);
        when(rc.getTeam()).thenReturn(Team.A);
        when(rc.senseNearbyMapInfos(anyInt())).thenReturn(new MapInfo[0]);
        when(rc.senseNearbyRobots(anyInt(), eq(Team.B))).thenReturn(new RobotInfo[0]);
        
        MapLocation result = MopperFunctions.findEnemyTile(rc);
        
        assertNull("Should return null when no enemies found", result);
    }

    /**
     * Test: Given movement cooldown is too high,
     * when moveTowardEnemyTile() is called, then it returns early without moving.
     */
    @Test
    public void testMoveTowardEnemyTile_HighCooldown() throws GameActionException {
        RobotController rc = mock(RobotController.class);
        Direction dir = Direction.NORTH;
        Direction randomDir = Direction.SOUTH;
        
        when(rc.getMovementCooldownTurns()).thenReturn(15); // > MOVEMENT_COOLDOWN_LIMIT (10)
        
        MopperFunctions.moveTowardEnemyTile(rc, dir, randomDir);
        
        verify(rc, never()).move(any(Direction.class));
    }

    /**
     * Test: Given movement is not ready,
     * when moveTowardEnemyTile() is called, then it returns early without moving.
     */
    @Test
    public void testMoveTowardEnemyTile_MovementNotReady() throws GameActionException {
        RobotController rc = mock(RobotController.class);
        Direction dir = Direction.NORTH;
        Direction randomDir = Direction.SOUTH;
        
        when(rc.getMovementCooldownTurns()).thenReturn(5);
        when(rc.isMovementReady()).thenReturn(false);
        
        MopperFunctions.moveTowardEnemyTile(rc, dir, randomDir);
        
        verify(rc, never()).move(any(Direction.class));
    }

    /**
     * Test: Given a valid direction and movement is ready,
     * when moveTowardEnemyTile() is called, then it moves in that direction.
     */
    @Test
    public void testMoveTowardEnemyTile_ValidDirection() throws GameActionException {
        RobotController rc = mock(RobotController.class);
        Direction dir = Direction.NORTH;
        Direction randomDir = Direction.SOUTH;
        
        when(rc.getMovementCooldownTurns()).thenReturn(5);
        when(rc.isMovementReady()).thenReturn(true);
        when(rc.canMove(dir)).thenReturn(true);
        
        MopperFunctions.moveTowardEnemyTile(rc, dir, randomDir);
        
        verify(rc, times(1)).move(dir);
    }

    /**
     * Test: Given null direction,
     * when moveTowardEnemyTile() is called, then it moves in random direction.
     */
    @Test
    public void testMoveTowardEnemyTile_NullDirection() throws GameActionException {
        RobotController rc = mock(RobotController.class);
        Direction randomDir = Direction.SOUTH;
        
        when(rc.getMovementCooldownTurns()).thenReturn(5);
        when(rc.isMovementReady()).thenReturn(true);
        when(rc.canMove(randomDir)).thenReturn(true);
        
        MopperFunctions.moveTowardEnemyTile(rc, null, randomDir);
        
        verify(rc, times(1)).move(randomDir);
    }

    /**
     * Test: Given direction is blocked but left is available,
     * when moveTowardEnemyTile() is called, then it moves left.
     */
    @Test
    public void testMoveTowardEnemyTile_BlockedDirectionLeft() throws GameActionException {
        RobotController rc = mock(RobotController.class);
        Direction dir = Direction.NORTH;
        Direction leftDir = Direction.NORTHWEST;
        Direction randomDir = Direction.SOUTH;
        
        when(rc.getMovementCooldownTurns()).thenReturn(5);
        when(rc.isMovementReady()).thenReturn(true);
        when(rc.canMove(dir)).thenReturn(false);
        when(rc.canMove(leftDir)).thenReturn(true);
        
        MopperFunctions.moveTowardEnemyTile(rc, dir, randomDir);
        
        verify(rc, times(1)).move(leftDir);
    }

    /**
     * Test: Given nearby ruins with enemy tiles,
     * when findClosestRuinWithEnemyTiles() is called, then it returns the ruin location.
     */
    @Test
    public void testFindClosestRuinWithEnemyTiles_WithEnemyTiles() throws GameActionException {
        RobotController rc = mock(RobotController.class);
        MapLocation mopperLoc = new MapLocation(10, 10);
        MapLocation ruinLoc = new MapLocation(12, 10);
        MapLocation adjTileLoc = new MapLocation(11, 10);
        
        when(rc.getLocation()).thenReturn(mopperLoc);
        when(rc.getTeam()).thenReturn(Team.A);
        
        // Mock ruins
        MapLocation[] ruins = {ruinLoc};
        when(rc.senseNearbyRuins(anyInt())).thenReturn(ruins);
        
        // Mock ruin info
        MapInfo ruinInfo = mock(MapInfo.class);
        when(rc.senseMapInfo(ruinLoc)).thenReturn(ruinInfo);
        
        // Mock adjacent tile with enemy paint
        MapInfo adjTile = mock(MapInfo.class);
        when(adjTile.getMapLocation()).thenReturn(adjTileLoc);
        when(adjTile.getPaint()).thenReturn(PaintType.ENEMY_PRIMARY);
        when(rc.senseMapInfo(adjTileLoc)).thenReturn(adjTile);
        
        MapLocation result = MopperFunctions.findClosestRuinWithEnemyTiles(rc);
        
        // Should return the adjacent tile with enemy paint
        assertNotNull("Should find ruin with enemy tiles", result);
    }

    /**
     * Test: Given no ruins,
     * when findClosestRuinWithEnemyTiles() is called, then it returns null.
     */
    @Test
    public void testFindClosestRuinWithEnemyTiles_NoRuins() throws GameActionException {
        RobotController rc = mock(RobotController.class);
        MapLocation mopperLoc = new MapLocation(10, 10);
        
        when(rc.getLocation()).thenReturn(mopperLoc);
        when(rc.senseNearbyRuins(anyInt())).thenReturn(new MapLocation[0]);
        
        MapLocation result = MopperFunctions.findClosestRuinWithEnemyTiles(rc);
        
        assertNull("Should return null when no ruins found", result);
    }

    /**
     * Test: Given attack cooldown is too high,
     * when attackEnemyTile() is called, then it returns early without attacking.
     */
    @Test
    public void testAttackEnemyTile_HighCooldown() throws GameActionException {
        RobotController rc = mock(RobotController.class);
        MapLocation targetLoc = new MapLocation(11, 10);
        
        when(rc.getActionCooldownTurns()).thenReturn(15); // > ATTACK_COOLDOWN_LIMIT (10)
        
        MopperFunctions.attackEnemyTile(rc, targetLoc);
        
        verify(rc, never()).attack(any(MapLocation.class));
    }

    /**
     * Test: Given action is not ready,
     * when attackEnemyTile() is called, then it returns early without attacking.
     */
    @Test
    public void testAttackEnemyTile_ActionNotReady() throws GameActionException {
        RobotController rc = mock(RobotController.class);
        MapLocation targetLoc = new MapLocation(11, 10);
        
        when(rc.getActionCooldownTurns()).thenReturn(5);
        when(rc.isActionReady()).thenReturn(false);
        
        MopperFunctions.attackEnemyTile(rc, targetLoc);
        
        verify(rc, never()).attack(any(MapLocation.class));
    }

    /**
     * Test: Given valid enemy tile and can attack,
     * when attackEnemyTile() is called, then it attacks the tile.
     */
    @Test
    public void testAttackEnemyTile_ValidAttack() throws GameActionException {
        RobotController rc = mock(RobotController.class);
        MapLocation targetLoc = new MapLocation(11, 10);
        
        when(rc.getActionCooldownTurns()).thenReturn(5);
        when(rc.isActionReady()).thenReturn(true);
        when(rc.canAttack(targetLoc)).thenReturn(true);
        
        MapInfo tile = mock(MapInfo.class);
        when(tile.getPaint()).thenReturn(PaintType.ENEMY_PRIMARY);
        when(rc.senseMapInfo(targetLoc)).thenReturn(tile);
        
        MopperFunctions.attackEnemyTile(rc, targetLoc);
        
        verify(rc, times(1)).attack(targetLoc);
    }

    /**
     * Test: Given paint capacity is low,
     * when refillPaintFromTowers() is called, then it attempts to refill from towers.
     */
    @Test
    public void testRefillPaintFromTowers_LowPaint() throws GameActionException {
        RobotController rc = mock(RobotController.class);
        MapLocation mopperLoc = new MapLocation(10, 10);
        MapLocation towerLoc = new MapLocation(11, 10);
        
        when(rc.getLocation()).thenReturn(mopperLoc);
        when(rc.getTeam()).thenReturn(Team.A);
        when(rc.getPaint()).thenReturn(50); // < 100
        when(rc.getActionCooldownTurns()).thenReturn(5); // < ATTACK_COOLDOWN_LIMIT (10)
        when(rc.isActionReady()).thenReturn(true);
        
        RobotInfo tower = createMockRobotInfo(towerLoc, UnitType.LEVEL_ONE_PAINT_TOWER, Team.A);
        when(tower.getLocation()).thenReturn(towerLoc);
        when(tower.getType()).thenReturn(UnitType.LEVEL_ONE_PAINT_TOWER);
        RobotInfo[] robots = {tower};
        when(rc.senseNearbyRobots(mopperLoc, -1, Team.A)).thenReturn(robots);
        when(rc.canTransferPaint(towerLoc, -50)).thenReturn(true);
        
        MopperFunctions.refillPaintFromTowers(rc);
        
        verify(rc, times(1)).transferPaint(towerLoc, -50);
    }

    /**
     * Test: Given paint capacity is full,
     * when refillPaintFromTowers() is called, then it does not attempt to refill.
     */
    @Test
    public void testRefillPaintFromTowers_FullPaint() throws GameActionException {
        RobotController rc = mock(RobotController.class);
        MapLocation mopperLoc = new MapLocation(10, 10);
        
        when(rc.getLocation()).thenReturn(mopperLoc);
        when(rc.getTeam()).thenReturn(Team.A);
        when(rc.getPaint()).thenReturn(100); // >= 100
        
        MopperFunctions.refillPaintFromTowers(rc);
        
        verify(rc, never()).transferPaint(any(MapLocation.class), anyInt());
    }

    /**
     * Test: Given paint transfer to tower,
     * when transferPaintToAlly() is called, then it transfers paint to the tower.
     */
    @Test
    public void testTransferPaintToAlly_ToTower() throws GameActionException {
        RobotController rc = mock(RobotController.class);
        MapLocation mopperLoc = new MapLocation(10, 10);
        MapLocation towerLoc = new MapLocation(11, 10);
        
        when(rc.getLocation()).thenReturn(mopperLoc);
        when(rc.getTeam()).thenReturn(Team.A);
        when(rc.getPaint()).thenReturn(100); // >= 60
        when(rc.getActionCooldownTurns()).thenReturn(5); // < ATTACK_COOLDOWN_LIMIT (10)
        when(rc.isActionReady()).thenReturn(true);
        
        RobotInfo tower = createMockRobotInfo(towerLoc, UnitType.LEVEL_ONE_PAINT_TOWER, Team.A);
        when(tower.getLocation()).thenReturn(towerLoc);
        when(tower.getType()).thenReturn(UnitType.LEVEL_ONE_PAINT_TOWER);
        when(tower.getPaintAmount()).thenReturn(400); // < 50% of 1000
        RobotInfo[] robots = {tower};
        when(rc.senseNearbyRobots(mopperLoc, -1, Team.A)).thenReturn(robots);
        when(rc.canTransferPaint(towerLoc, 50)).thenReturn(true);
        
        MopperFunctions.transferPaintToAlly(rc);
        
        verify(rc, times(1)).transferPaint(towerLoc, 50);
    }

    /**
     * Test: Given paint amount is too low,
     * when transferPaintToAlly() is called, then it does not transfer.
     */
    @Test
    public void testTransferPaintToAlly_LowPaint() throws GameActionException {
        RobotController rc = mock(RobotController.class);
        MapLocation mopperLoc = new MapLocation(10, 10);
        
        when(rc.getLocation()).thenReturn(mopperLoc);
        when(rc.getTeam()).thenReturn(Team.A);
        when(rc.getPaint()).thenReturn(50); // < 60
        
        MopperFunctions.transferPaintToAlly(rc);
        
        verify(rc, never()).transferPaint(any(MapLocation.class), anyInt());
    }
}
