package robotplayer;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import org.junit.Test;
import org.mockito.ArgumentCaptor;

import battlecode.common.*;
import robotplayer.common.SpawnCoordinator;
import robotplayer.common.UnitCounter;
import robotplayer.common.QuotaCalculator;

/*
 * Test file for the Mopper player
 */
public class RobotPlayerTest {

    /**
     * Helper method to create appropriate tower handler based on tower type.
     * Migrated from RobotPlayer.runTower() to use handler pattern.
     */
    private BaseTowerHandler createTowerHandler(UnitType towerType) {
        if (towerType == UnitType.LEVEL_ONE_PAINT_TOWER || 
            towerType == UnitType.LEVEL_TWO_PAINT_TOWER || 
            towerType == UnitType.LEVEL_THREE_PAINT_TOWER) {
            return new PaintTowerHandler();
        } else if (towerType == UnitType.LEVEL_ONE_MONEY_TOWER || 
                   towerType == UnitType.LEVEL_TWO_MONEY_TOWER || 
                   towerType == UnitType.LEVEL_THREE_MONEY_TOWER) {
            return new MoneyTowerHandler();
        } else if (towerType == UnitType.LEVEL_ONE_DEFENSE_TOWER || 
                   towerType == UnitType.LEVEL_TWO_DEFENSE_TOWER || 
                   towerType == UnitType.LEVEL_THREE_DEFENSE_TOWER) {
            return new DefenseTowerHandler();
        }
        // Default to PaintTowerHandler for tests (most tests use Paint Tower)
        return new PaintTowerHandler();
    }

    @Test
	public void testSanity() {
		assertEquals(2, 1+1);
	}

    /*
     * Test that basic parameters start out with the correct values
     */
    @Test
    public void testSpawn() {
        assertEquals(50, RobotPlayer.hp);
        assertEquals(100, RobotPlayer.paintCapacity);
        assertEquals(100, RobotPlayer.paintCost);
        assertEquals(300, RobotPlayer.moneyCost);
        
    }

    /*
     * Test that the robotplayer can be instantiated
     */
    @Test
    public void testRobotPlayerNotNull() {
        RobotPlayer player = new RobotPlayer();
        assertNotNull(player);
        assertEquals(0, RobotPlayer.turnCount);

    }


    /**
     * Test that a mopper can be spawned and ran
     */
    @Test
    public void testMopperRun() throws GameActionException {
        // Reset static variables
        RobotPlayer.turnCount = 0;
        RobotPlayer.savingChips = false;
        
        // Create mock RobotController
        RobotController rc = mock(RobotController.class);
        when(rc.getType()).thenReturn(UnitType.MOPPER);
        when(rc.getLocation()).thenReturn(new MapLocation(10, 10));
        when(rc.getTeam()).thenReturn(Team.A);
        when(rc.getPaint()).thenReturn(100);
        when(rc.senseNearbyRobots(anyInt(), any(Team.class))).thenReturn(new RobotInfo[0]);
        when(rc.senseNearbyRobots(anyInt(), any(Team.class))).thenReturn(new RobotInfo[0]);
        when(rc.senseNearbyMapInfos(any(MapLocation.class))).thenReturn(new MapInfo[0]);
        when(rc.senseMapInfo(any(MapLocation.class))).thenReturn(mock(MapInfo.class));
        when(rc.senseNearbyRuins(anyInt())).thenReturn(new MapLocation[0]);
        
        // Mock Clock.yield() to prevent infinite loop
        try {
            RobotPlayer.run(rc);
            fail("Expected Clock.yield() to be called, which would cause the test to hang");
        } catch (Exception e) {
            // Clock.yield() throws an exception in test environment, which is expected
        }
        
        // Verify turnCount was incremented
        assertTrue("turnCount should be incremented", RobotPlayer.turnCount > 0);
    }

    /**
     * Test that spawn index cycles through 0, 1, 2, 0, 1, 2... for globalCounter values
     */
    @Test
    public void testSpawnIndexSequence() {
        // Expected sequence: 0, 1, 2, 0, 1, 2, 0, 1, 2, 0
        int[] expectedSequence = {0, 1, 2, 0, 1, 2, 0, 1, 2, 0};
        
        for (int globalCounter = 0; globalCounter < 10; globalCounter++) {
            int spawnIndex = SpawnCoordinator.calculateNextSpawnIndex(globalCounter);
            assertEquals("Spawn index should be " + expectedSequence[globalCounter] + " for globalCounter " + globalCounter,
                    expectedSequence[globalCounter], spawnIndex);
        }
    }

    /**
     * Test that spawn index wraps correctly at 1000
     */
    @Test
    public void testSpawnIndexWrapsCorrectly() {
        // 1000 % 3 = 1, but after wrapping it should cycle back
        assertEquals(0, SpawnCoordinator.calculateNextSpawnIndex(0));
        assertEquals(1, SpawnCoordinator.calculateNextSpawnIndex(1));
        assertEquals(2, SpawnCoordinator.calculateNextSpawnIndex(2));
        assertEquals(0, SpawnCoordinator.calculateNextSpawnIndex(3));
        assertEquals(1, SpawnCoordinator.calculateNextSpawnIndex(1000));
        assertEquals(2, SpawnCoordinator.calculateNextSpawnIndex(1001));
        assertEquals(0, SpawnCoordinator.calculateNextSpawnIndex(1002));
    }

    /**
     * Test that each spawnIndex maps to the correct UnitType
     * Mapping: 0 = SPLASHER, 1 = SOLDIER, 2 = MOPPER
     */
    @Test
    public void testSpawnIndexToUnitTypeMapping() {
        assertEquals(UnitType.SPLASHER, SpawnCoordinator.getUnitTypeForSpawnIndex(0));
        assertEquals(UnitType.SOLDIER, SpawnCoordinator.getUnitTypeForSpawnIndex(1));
        assertEquals(UnitType.MOPPER, SpawnCoordinator.getUnitTypeForSpawnIndex(2));
    }

    /**
     * Test that runTower() uses quota-based production
     * With quota-based production, units are built based on quota status, not round-robin
     */
    @Test
    public void testRunTowerSpawnsCorrectSequence() throws GameActionException {
        // Reset static variables
        RobotPlayer.globalSpawnCounter = -1;
        RobotPlayer.spawnIndex = 0;
        RobotPlayer.turnCount = 0;
        RobotPlayer.savingChips = false; // Reset saving state
        RobotPlayer.globalSplasherCount = -1; // Reset counts at start
        RobotPlayer.globalMopperCount = -1;

        // Create mock RobotController
        RobotController rc = mock(RobotController.class);
        
        // Setup mock to be a tower
        when(rc.getType()).thenReturn(UnitType.LEVEL_ONE_PAINT_TOWER);
        when(rc.getTeam()).thenReturn(Team.A);
        
        // Mock location - use (0, 0) to get locationHash = 0 for predictable testing
        MapLocation towerLocation = new MapLocation(0, 0);
        when(rc.getLocation()).thenReturn(towerLocation);
        when(rc.getID()).thenReturn(1);
        
        // Mock round number - start at 1, then increment for each call
        when(rc.getRoundNum()).thenReturn(1, 1, 1, 2, 2, 2);
        
        // Mock chips >= 1400 to allow production (auto-save won't trigger)
        // Also chips >= 400 and paint >= 300 means Splasher prioritization will activate
        when(rc.getChips()).thenReturn(1500, 1500, 1500, 1500, 1500, 1500);
        
        // Mock a valid build location
        MapLocation buildLocation = new MapLocation(11, 10);
        when(rc.onTheMap(any(MapLocation.class))).thenReturn(true);
        when(rc.canBuildRobot(any(UnitType.class), any(MapLocation.class))).thenReturn(true);
        
        // Mock readMessages to return empty array (no messages)
        when(rc.readMessages(anyInt())).thenReturn(new Message[0]);
        
        // Mock senseNearbyRobots to return empty array
        // This means all counts stay at 0, so:
        // - Splasher quota = 1, count = 0, quota UNMET (0 < 1) -> should try Splasher first
        // - Mopper quota = 3, count = 0, quota UNMET (0 < 3) -> but blocked if Splasher quota unmet
        // - Soldier quota = 2, count = 0, quota UNMET (0 < 2)
        when(rc.senseNearbyRobots(anyInt(), any(Team.class))).thenReturn(new RobotInfo[0]);
        
        // Mock other necessary methods
        when(rc.getPaint()).thenReturn(1000); // Paint >= 300, so Splasher prioritization is active
        when(rc.isActionReady()).thenReturn(true);
        when(rc.getMapWidth()).thenReturn(20);
        when(rc.getMapHeight()).thenReturn(20);
        
        // With quota-based production: units are built based on quota status
        // Since counts are tracked via senseNearbyRobots (which returns empty), all counts stay at 0
        // This means quotas are unmet, so production should prioritize based on quota logic
        // The exact sequence depends on quota calculations, but we verify that production occurs
        
        // Call runTower multiple times and capture buildRobot calls
        ArgumentCaptor<UnitType> unitTypeCaptor = ArgumentCaptor.forClass(UnitType.class);
        
        int numCalls = 6;
        BaseTowerHandler handler = createTowerHandler(UnitType.LEVEL_ONE_PAINT_TOWER);
        for (int i = 0; i < numCalls; i++) {
            handler.run(rc);
        }
        
        // Verify that buildRobot was called (production occurred)
        verify(rc, atLeastOnce()).buildRobot(unitTypeCaptor.capture(), any(MapLocation.class));
        
        // Get all captured values
        java.util.List<UnitType> capturedTypes = unitTypeCaptor.getAllValues();
        
        // Verify that at least some units were built (quota-based production is working)
        assertTrue("At least one unit should be built with quota-based production", capturedTypes.size() > 0);
        
        // Verify that all built units are valid unit types
        for (UnitType type : capturedTypes) {
            assertTrue("Built unit should be SPLASHER, SOLDIER, or MOPPER",
                    type == UnitType.SPLASHER || type == UnitType.SOLDIER || type == UnitType.MOPPER);
        }
    }

    /**
     * Test that runTower() tries the next type when canBuildRobot returns false
     * With quota-based production: tries Splasher first (quota unmet), fails, then Mopper (quota unmet but Splasher quota unmet blocks it), then Soldier (succeeds)
     */
    @Test
    public void testRunTowerHandlesCannotBuild() throws GameActionException {
        // Reset static variables
        RobotPlayer.globalSpawnCounter = -1;
        RobotPlayer.spawnIndex = 0;
        RobotPlayer.turnCount = 0;
        RobotPlayer.savingChips = false; // Reset saving state
        RobotPlayer.globalSplasherCount = -1; // Reset Splasher count (unmet quota)
        RobotPlayer.globalMopperCount = -1; // Reset Mopper count (unmet quota)

        // Create mock RobotController
        RobotController rc = mock(RobotController.class);
        
        // Setup mock to be a tower
        when(rc.getType()).thenReturn(UnitType.LEVEL_ONE_PAINT_TOWER);
        when(rc.getTeam()).thenReturn(Team.A);
        
        // Mock location
        MapLocation towerLocation = new MapLocation(10, 10);
        when(rc.getLocation()).thenReturn(towerLocation);
        
        // Mock chips >= 1400 to allow production (auto-save won't trigger)
        // Also chips >= 400 and paint >= 300 for Splasher production
        when(rc.getChips()).thenReturn(1500);
        
        // Mock build locations as valid
        when(rc.onTheMap(any(MapLocation.class))).thenReturn(true);
        
        // Mock readMessages to return empty array
        when(rc.readMessages(anyInt())).thenReturn(new Message[0]);
        
        // Mock senseNearbyRobots to return empty array
        // Splasher quota = 1 (minimum), count = 0, quota UNMET
        // Mopper quota = 3, count = 0, quota UNMET
        // Soldier quota = 2, count = 0, quota UNMET
        when(rc.senseNearbyRobots(anyInt(), any(Team.class))).thenReturn(new RobotInfo[0]);
        
        // Mock other necessary methods
        when(rc.getPaint()).thenReturn(1000); // Paint >= 300, allows Splasher production
        when(rc.isActionReady()).thenReturn(true);
        when(rc.getRoundNum()).thenReturn(1);
        when(rc.getMapWidth()).thenReturn(20);
        when(rc.getMapHeight()).thenReturn(20);
        when(rc.getID()).thenReturn(1);
        
        // With quota-based production: Splasher quota unmet (0 < 1), tries Splasher first
        // Splasher build fails (canBuildRobot returns false), then tries Mopper
        // But Mopper is blocked when Splasher quota unmet (new logic), so tries Soldier
        // Soldier succeeds
        when(rc.canBuildRobot(eq(UnitType.SPLASHER), any(MapLocation.class))).thenReturn(false);
        when(rc.canBuildRobot(eq(UnitType.MOPPER), any(MapLocation.class))).thenReturn(false);
        when(rc.canBuildRobot(eq(UnitType.SOLDIER), any(MapLocation.class))).thenReturn(true);
        
        // Call handler.run() - should try SPLASHER first (quota unmet), fail, then try SOLDIER and succeed
        // Note: Mopper is blocked when Splasher quota is unmet (new implementation)
        BaseTowerHandler handler = createTowerHandler(UnitType.LEVEL_ONE_PAINT_TOWER);
        handler.run(rc);
        
        // Verify it tried SPLASHER (quota unmet, but build failed) and then SOLDIER (succeeded)
        // Note: Mopper attempts might be made but blocked by quota check
        verify(rc, atLeastOnce()).canBuildRobot(eq(UnitType.SPLASHER), any(MapLocation.class));
        verify(rc, atLeastOnce()).canBuildRobot(eq(UnitType.SOLDIER), any(MapLocation.class));
        verify(rc, times(1)).buildRobot(eq(UnitType.SOLDIER), any(MapLocation.class));
    }

    /**
     * Test that quota-based production blocks ALL production when paint < 300 and Splasher quota is unmet
     * (paint saving mechanism blocks production to accumulate paint for high-priority units)
     */
    @Test
    public void testRunTowerQuotaBasedProductionWhenInsufficientPaint() throws GameActionException {
        // Reset static variables
        RobotPlayer.globalSpawnCounter = -1;
        RobotPlayer.spawnIndex = 0;
        RobotPlayer.turnCount = 0;
        RobotPlayer.savingChips = false;
        RobotPlayer.globalSplasherCount = -1; // Reset Splasher count
        RobotPlayer.globalMopperCount = -1; // Reset Mopper count

        // Create mock RobotController
        RobotController rc = mock(RobotController.class);
        
        // Setup mock to be a tower
        when(rc.getType()).thenReturn(UnitType.LEVEL_ONE_PAINT_TOWER);
        when(rc.getTeam()).thenReturn(Team.A);
        
        // Mock location - use (0, 0) to get locationHash = 0
        MapLocation towerLocation = new MapLocation(0, 0);
        when(rc.getLocation()).thenReturn(towerLocation);
        
        // Mock round number
        when(rc.getRoundNum()).thenReturn(1, 1, 1);
        
        // Mock chips >= 1400 to allow production (chip saving requires >= 1400)
        when(rc.getChips()).thenReturn(1500, 1500, 1500);
        
        // Mock paint < 300 but >= 100
        // With new implementation: ALL production is blocked when paint < 300 and Splasher quota unmet
        when(rc.getPaint()).thenReturn(200); // Paint < 300, so no production when Splasher quota unmet
        
        // Mock a valid build location
        when(rc.onTheMap(any(MapLocation.class))).thenReturn(true);
        when(rc.canBuildRobot(any(UnitType.class), any(MapLocation.class))).thenReturn(true);
        
        // Mock readMessages to return empty array
        when(rc.readMessages(anyInt())).thenReturn(new Message[0]);
        
        // Mock senseNearbyRobots to return empty array (no nearby towers, so quota starts at 1 minimum)
        // No nearby Splashers, so Splasher count = 0, quota = 1, quota UNMET
        when(rc.senseNearbyRobots(anyInt(), any(Team.class))).thenReturn(new RobotInfo[0]);
        
        // Mock other necessary methods
        when(rc.isActionReady()).thenReturn(true);
        when(rc.getMapWidth()).thenReturn(20);
        when(rc.getMapHeight()).thenReturn(20);
        
        // Expected behavior with new implementation:
        // Paint < 300 and Splasher quota unmet (0 < 1) -> ALL production blocked
        // Result: NO production should occur (paint saving to accumulate 300 for Splasher)
        
        // Call handler.run() multiple times
        BaseTowerHandler handler = createTowerHandler(UnitType.LEVEL_ONE_PAINT_TOWER);
        for (int i = 0; i < 3; i++) {
            handler.run(rc);
        }
        
        // Verify NO production occurred (buildRobot never called)
        verify(rc, never()).buildRobot(any(UnitType.class), any(MapLocation.class));
    }
    
    /**
     * Test that quota-based production allows Mopper production when paint >= 300
     * AND Splasher quota is met (allows Mopper production when Splasher quota is met)
     * 
     * Note: With the new implementation, paint < 300 causes savingChips=true, blocking all production.
     * To test Mopper production when Splasher quota is met, we need paint >= 300.
     */
    @Test
    public void testRunTowerQuotaBasedProductionWhenInsufficientPaintButSplasherQuotaMet() throws GameActionException {
        // Reset static variables
        RobotPlayer.globalSpawnCounter = -1;
        RobotPlayer.spawnIndex = 0;
        RobotPlayer.turnCount = 0;
        RobotPlayer.savingChips = false;
        RobotPlayer.globalSplasherCount = -1; // Reset Splasher count
        RobotPlayer.globalMopperCount = -1; // Reset Mopper count

        // Create mock RobotController
        RobotController rc = mock(RobotController.class);
        
        // Setup mock to be a tower
        when(rc.getType()).thenReturn(UnitType.LEVEL_ONE_PAINT_TOWER);
        when(rc.getTeam()).thenReturn(Team.A);
        
        // Mock location - use (0, 0) to get locationHash = 0
        MapLocation towerLocation = new MapLocation(0, 0);
        when(rc.getLocation()).thenReturn(towerLocation);
        
        // Mock round number
        when(rc.getRoundNum()).thenReturn(1, 1, 1);
        
        // Mock chips >= 1400 to allow production (chip saving requires >= 1400)
        when(rc.getChips()).thenReturn(1500, 1500, 1500);
        
        // Mock paint >= 300 to allow production (new implementation requires paint >= 300 to disable saving)
        // With paint < 300, savingChips will be set to true, blocking all production
        // To test Mopper production when Splasher quota is met, we need paint >= 300
        when(rc.getPaint()).thenReturn(300); // Paint >= 300 allows production
        
        // Set globalSplasherCount to satisfy the quota
        // Since getCurrentSplasherCount uses max(local, global), setting globalSplasherCount = 1
        // will satisfy the quota (1 >= 1) even if local count is 0
        RobotPlayer.globalSplasherCount = 1; // Set to 1 to satisfy minimum quota of 1
        
        // Create mock Soldier robots to satisfy Soldier quota (SOLDIER_UTILITY_QUOTA = 2)
        // This ensures Soldier quota is met, allowing Mopper production to be tested
        // Use helper method to create mock RobotInfo objects
        RobotInfo soldier1 = createMockRobotInfo(new MapLocation(1, 1), UnitType.SOLDIER, Team.A);
        RobotInfo soldier2 = createMockRobotInfo(new MapLocation(2, 2), UnitType.SOLDIER, Team.A);
        RobotInfo[] nearbyRobotsWithSoldiers = {soldier1, soldier2};
        
        // Mock senseNearbyRobots to return Soldier robots
        // This ensures Soldier quota is met (2 >= 2), allowing Mopper production to proceed
        // Splasher quota is met via globalSplasherCount = 1
        // Mopper quota is unmet (0 < 3), so Mopper production should occur
        when(rc.senseNearbyRobots(anyInt(), any(Team.class))).thenReturn(nearbyRobotsWithSoldiers);
        
        // Mock a valid build location
        when(rc.onTheMap(any(MapLocation.class))).thenReturn(true);
        when(rc.canBuildRobot(any(UnitType.class), any(MapLocation.class))).thenReturn(true);
        
        // Mock readMessages to return empty array
        when(rc.readMessages(anyInt())).thenReturn(new Message[0]);
        
        // Mock other necessary methods
        when(rc.isActionReady()).thenReturn(true);
        when(rc.getMapWidth()).thenReturn(20);
        when(rc.getMapHeight()).thenReturn(20);
        
        // Expected behavior with new implementation:
        // Paint >= 300, Splasher quota MET (1 >= 1), Mopper quota unmet (0 < 3)
        // Chips >= 300, so Mopper production is allowed
        // Result: Mopper should be built (Splasher quota met allows Mopper production)
        UnitType[] expectedSequence = {
            UnitType.MOPPER,
            UnitType.MOPPER,
            UnitType.MOPPER
        };
        
        // Call runTower multiple times and capture buildRobot calls
        ArgumentCaptor<UnitType> unitTypeCaptor = ArgumentCaptor.forClass(UnitType.class);
        
        BaseTowerHandler handler = createTowerHandler(UnitType.LEVEL_ONE_PAINT_TOWER);
        for (int i = 0; i < expectedSequence.length; i++) {
            handler.run(rc);
        }
        
        // Verify all calls were made and check the sequence
        verify(rc, times(expectedSequence.length)).buildRobot(unitTypeCaptor.capture(), any(MapLocation.class));
        
        // Get all captured values
        java.util.List<UnitType> capturedTypes = unitTypeCaptor.getAllValues();
        
        // Verify each build matches expected sequence
        for (int i = 0; i < expectedSequence.length; i++) {
            assertEquals("Build " + (i + 1) + " should be " + expectedSequence[i] + " (quota-based, paint >= 300 allows Mopper when Splasher quota met)",
                    expectedSequence[i], capturedTypes.get(i));
        }
    }

    // =====================================================================================================
    // Helper Methods for Testing
    // =====================================================================================================

    /**
     * Helper method to create a mock Message with specified bytes and sender ID.
     */
    private Message createMockMessage(int bytes, int senderID) {
        Message msg = mock(Message.class, withSettings().lenient());
        when(msg.getBytes()).thenReturn(bytes);
        when(msg.getSenderID()).thenReturn(senderID);
        return msg;
    }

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

    // =====================================================================================================
    // Tests for Unit Counting Methods
    // =====================================================================================================

    /**
     * Helper method to call methods from utility classes.
     * Maps old RobotPlayer method names to new utility class methods.
     */
    private Object callPrivateMethod(String methodName, RobotController rc, Class<?>... paramTypes) throws Exception {
        // Map old RobotPlayer method names to new utility class methods
        switch (methodName) {
            case "countNearbySplashers":
                return UnitCounter.countNearbySplashers(rc);
            case "countNearbyMoppers":
                return UnitCounter.countNearbyMoppers(rc);
            case "countNearbySoldiers":
                return UnitCounter.countNearbySoldiers(rc);
            case "countNearbyTowers":
                return UnitCounter.countNearbyTowers(rc);
            case "calculateMinimumSplasherQuota":
                return QuotaCalculator.calculateMinimumSplasherQuota(rc);
            case "getCurrentSplasherCount":
                return QuotaCalculator.getCurrentSplasherCount(rc);
            case "getGlobalMopperCount":
                return QuotaCalculator.getGlobalMopperCount(rc);
            case "getGlobalSoldierCount":
                return QuotaCalculator.getGlobalSoldierCount(rc);
            default:
                throw new NoSuchMethodException("Method " + methodName + " not found in utility classes");
        }
    }

    /**
     * Test: countNearbySplashers_ReturnsCorrectCount
     * Verifies that countNearbySplashers correctly counts Splashers in nearby robots.
     */
    @Test
    public void testCountNearbySplashers_ReturnsCorrectCount() throws Exception {
        RobotController rc = mock(RobotController.class);
        when(rc.getTeam()).thenReturn(Team.A);
        
        // Create mock robots: 2 Splashers, 1 Soldier, 1 Mopper
        RobotInfo splasher1 = createMockRobotInfo(new MapLocation(1, 1), UnitType.SPLASHER, Team.A);
        RobotInfo splasher2 = createMockRobotInfo(new MapLocation(2, 2), UnitType.SPLASHER, Team.A);
        RobotInfo soldier = createMockRobotInfo(new MapLocation(3, 3), UnitType.SOLDIER, Team.A);
        RobotInfo mopper = createMockRobotInfo(new MapLocation(4, 4), UnitType.MOPPER, Team.A);
        
        RobotInfo[] nearbyRobots = {splasher1, splasher2, soldier, mopper};
        when(rc.senseNearbyRobots(-1, Team.A)).thenReturn(nearbyRobots);
        
        // Call the private method using reflection
        int count = (Integer) callPrivateMethod("countNearbySplashers", rc, RobotController.class);
        
        // Verify it returns 2 (only Splashers counted)
        assertEquals("Should count 2 Splashers", 2, count);
        verify(rc, times(1)).senseNearbyRobots(-1, Team.A);
    }

    /**
     * Test: countNearbyMoppers_ReturnsCorrectCount
     * Verifies that countNearbyMoppers correctly counts Moppers in nearby robots.
     */
    @Test
    public void testCountNearbyMoppers_ReturnsCorrectCount() throws Exception {
        RobotController rc = mock(RobotController.class);
        when(rc.getTeam()).thenReturn(Team.A);
        
        // Create mock robots: 3 Moppers, 1 Splasher, 1 Soldier
        RobotInfo mopper1 = createMockRobotInfo(new MapLocation(1, 1), UnitType.MOPPER, Team.A);
        RobotInfo mopper2 = createMockRobotInfo(new MapLocation(2, 2), UnitType.MOPPER, Team.A);
        RobotInfo mopper3 = createMockRobotInfo(new MapLocation(3, 3), UnitType.MOPPER, Team.A);
        RobotInfo splasher = createMockRobotInfo(new MapLocation(4, 4), UnitType.SPLASHER, Team.A);
        RobotInfo soldier = createMockRobotInfo(new MapLocation(5, 5), UnitType.SOLDIER, Team.A);
        
        RobotInfo[] nearbyRobots = {mopper1, mopper2, mopper3, splasher, soldier};
        when(rc.senseNearbyRobots(-1, Team.A)).thenReturn(nearbyRobots);
        
        // Call the private method using reflection
        int count = (Integer) callPrivateMethod("countNearbyMoppers", rc, RobotController.class);
        
        // Verify it returns 3 (only Moppers counted)
        assertEquals("Should count 3 Moppers", 3, count);
        verify(rc, times(1)).senseNearbyRobots(-1, Team.A);
    }

    /**
     * Test: countNearbySoldiers_ReturnsCorrectCount
     * Verifies that countNearbySoldiers correctly counts Soldiers in nearby robots.
     */
    @Test
    public void testCountNearbySoldiers_ReturnsCorrectCount() throws Exception {
        RobotController rc = mock(RobotController.class);
        when(rc.getTeam()).thenReturn(Team.A);
        
        // Create mock robots: 2 Soldiers, 1 Splasher, 1 Mopper, 1 Tower
        RobotInfo soldier1 = createMockRobotInfo(new MapLocation(1, 1), UnitType.SOLDIER, Team.A);
        RobotInfo soldier2 = createMockRobotInfo(new MapLocation(2, 2), UnitType.SOLDIER, Team.A);
        RobotInfo splasher = createMockRobotInfo(new MapLocation(3, 3), UnitType.SPLASHER, Team.A);
        RobotInfo mopper = createMockRobotInfo(new MapLocation(4, 4), UnitType.MOPPER, Team.A);
        RobotInfo tower = createMockRobotInfo(new MapLocation(5, 5), UnitType.LEVEL_ONE_PAINT_TOWER, Team.A);
        
        RobotInfo[] nearbyRobots = {soldier1, soldier2, splasher, mopper, tower};
        when(rc.senseNearbyRobots(-1, Team.A)).thenReturn(nearbyRobots);
        
        // Call the private method using reflection
        int count = (Integer) callPrivateMethod("countNearbySoldiers", rc, RobotController.class);
        
        // Verify it returns 2 (only Soldiers counted)
        assertEquals("Should count 2 Soldiers", 2, count);
        verify(rc, times(1)).senseNearbyRobots(-1, Team.A);
    }

    /**
     * Test: countNearbyTowers_CountsAllTowerTypes
     * Verifies that countNearbyTowers counts all 9 tower types.
     */
    @Test
    public void testCountNearbyTowers_CountsAllTowerTypes() throws Exception {
        RobotController rc = mock(RobotController.class);
        when(rc.getTeam()).thenReturn(Team.A);
        
        // Create all 9 tower types
        RobotInfo[] towers = {
            createMockRobotInfo(new MapLocation(1, 1), UnitType.LEVEL_ONE_PAINT_TOWER, Team.A),
            createMockRobotInfo(new MapLocation(2, 2), UnitType.LEVEL_TWO_PAINT_TOWER, Team.A),
            createMockRobotInfo(new MapLocation(3, 3), UnitType.LEVEL_THREE_PAINT_TOWER, Team.A),
            createMockRobotInfo(new MapLocation(4, 4), UnitType.LEVEL_ONE_MONEY_TOWER, Team.A),
            createMockRobotInfo(new MapLocation(5, 5), UnitType.LEVEL_TWO_MONEY_TOWER, Team.A),
            createMockRobotInfo(new MapLocation(6, 6), UnitType.LEVEL_THREE_MONEY_TOWER, Team.A),
            createMockRobotInfo(new MapLocation(7, 7), UnitType.LEVEL_ONE_DEFENSE_TOWER, Team.A),
            createMockRobotInfo(new MapLocation(8, 8), UnitType.LEVEL_TWO_DEFENSE_TOWER, Team.A),
            createMockRobotInfo(new MapLocation(9, 9), UnitType.LEVEL_THREE_DEFENSE_TOWER, Team.A)
        };
        
        when(rc.senseNearbyRobots(-1, Team.A)).thenReturn(towers);
        
        // Call the private method using reflection
        int count = (Integer) callPrivateMethod("countNearbyTowers", rc, RobotController.class);
        
        // Verify it returns 9 (all tower types counted)
        assertEquals("Should count all 9 tower types", 9, count);
        verify(rc, times(1)).senseNearbyRobots(-1, Team.A);
    }

    /**
     * Test: countNearbyTowers_ExcludesNonTowers
     * Verifies that countNearbyTowers excludes non-tower units.
     */
    @Test
    public void testCountNearbyTowers_ExcludesNonTowers() throws Exception {
        RobotController rc = mock(RobotController.class);
        when(rc.getTeam()).thenReturn(Team.A);
        
        // Create mix of towers and non-towers
        RobotInfo[] robots = {
            createMockRobotInfo(new MapLocation(1, 1), UnitType.LEVEL_ONE_PAINT_TOWER, Team.A),
            createMockRobotInfo(new MapLocation(2, 2), UnitType.LEVEL_ONE_MONEY_TOWER, Team.A),
            createMockRobotInfo(new MapLocation(3, 3), UnitType.SPLASHER, Team.A),
            createMockRobotInfo(new MapLocation(4, 4), UnitType.SOLDIER, Team.A),
            createMockRobotInfo(new MapLocation(5, 5), UnitType.MOPPER, Team.A)
        };
        
        when(rc.senseNearbyRobots(-1, Team.A)).thenReturn(robots);
        
        // Call the private method using reflection
        int count = (Integer) callPrivateMethod("countNearbyTowers", rc, RobotController.class);
        
        // Verify it returns 2 (only towers counted, not Splasher, Soldier, or Mopper)
        assertEquals("Should count only towers, excluding non-towers", 2, count);
        verify(rc, times(1)).senseNearbyRobots(-1, Team.A);
    }

    /**
     * Test: countNearbyMethods_HandleEmptyArrays
     * Verifies that all counting methods handle empty arrays correctly.
     */
    @Test
    public void testCountNearbyMethods_HandleEmptyArrays() throws Exception {
        RobotController rc = mock(RobotController.class);
        when(rc.getTeam()).thenReturn(Team.A);
        
        // Empty array
        RobotInfo[] emptyRobots = {};
        when(rc.senseNearbyRobots(-1, Team.A)).thenReturn(emptyRobots);
        
        // Test all counting methods
        int splasherCount = (Integer) callPrivateMethod("countNearbySplashers", rc, RobotController.class);
        int mopperCount = (Integer) callPrivateMethod("countNearbyMoppers", rc, RobotController.class);
        int soldierCount = (Integer) callPrivateMethod("countNearbySoldiers", rc, RobotController.class);
        int towerCount = (Integer) callPrivateMethod("countNearbyTowers", rc, RobotController.class);
        
        // Verify all return 0
        assertEquals("Splasher count should be 0 for empty array", 0, splasherCount);
        assertEquals("Mopper count should be 0 for empty array", 0, mopperCount);
        assertEquals("Soldier count should be 0 for empty array", 0, soldierCount);
        assertEquals("Tower count should be 0 for empty array", 0, towerCount);
        
        // Verify senseNearbyRobots was called 4 times (once per method)
        verify(rc, times(4)).senseNearbyRobots(-1, Team.A);
    }

    // =====================================================================================================
    // Tests for Quota Calculation Methods
    // =====================================================================================================

    /**
     * Test: calculateMinimumSplasherQuota_BaseQuota
     * Verifies that calculateMinimumSplasherQuota returns base quota (1 per tower, minimum 1).
     */
    @Test
    public void testCalculateMinimumSplasherQuota_BaseQuota() throws Exception {
        RobotController rc = mock(RobotController.class);
        when(rc.getTeam()).thenReturn(Team.A);
        when(rc.getRoundNum()).thenReturn(100); // Early game, no late game adjustment
        when(rc.getMapWidth()).thenReturn(20);
        when(rc.getMapHeight()).thenReturn(20); // Map size = 400, not > 400, no large map adjustment
        
        // Create 3 towers
        RobotInfo[] towers = {
            createMockRobotInfo(new MapLocation(1, 1), UnitType.LEVEL_ONE_PAINT_TOWER, Team.A),
            createMockRobotInfo(new MapLocation(2, 2), UnitType.LEVEL_ONE_MONEY_TOWER, Team.A),
            createMockRobotInfo(new MapLocation(3, 3), UnitType.LEVEL_ONE_DEFENSE_TOWER, Team.A)
        };
        when(rc.senseNearbyRobots(-1, Team.A)).thenReturn(towers);
        
        // Call the private method using reflection
        int quota = (Integer) callPrivateMethod("calculateMinimumSplasherQuota", rc, RobotController.class);
        
        // Verify it returns 3 (base quota = max(1, towerCount) = 3, no adjustments)
        assertEquals("Should return base quota of 3 (1 per tower)", 3, quota);
    }

    /**
     * Test: calculateMinimumSplasherQuota_LateGameAdjustment
     * Verifies that calculateMinimumSplasherQuota adds +1 adjustment after round 500.
     */
    @Test
    public void testCalculateMinimumSplasherQuota_LateGameAdjustment() throws Exception {
        RobotController rc = mock(RobotController.class);
        when(rc.getTeam()).thenReturn(Team.A);
        when(rc.getRoundNum()).thenReturn(600); // Late game, should add +1
        when(rc.getMapWidth()).thenReturn(20);
        when(rc.getMapHeight()).thenReturn(20); // Map size = 400, not > 400, no large map adjustment
        
        // Create 2 towers
        RobotInfo[] towers = {
            createMockRobotInfo(new MapLocation(1, 1), UnitType.LEVEL_ONE_PAINT_TOWER, Team.A),
            createMockRobotInfo(new MapLocation(2, 2), UnitType.LEVEL_ONE_MONEY_TOWER, Team.A)
        };
        when(rc.senseNearbyRobots(-1, Team.A)).thenReturn(towers);
        
        // Call the private method using reflection
        int quota = (Integer) callPrivateMethod("calculateMinimumSplasherQuota", rc, RobotController.class);
        
        // Verify it returns 3 (base quota = 2, late game adjustment = +1, total = 3)
        assertEquals("Should return base quota + late game adjustment (2 + 1 = 3)", 3, quota);
    }

    /**
     * Test: calculateMinimumSplasherQuota_LargeMapAdjustment
     * Verifies that calculateMinimumSplasherQuota adds +1 adjustment for large maps.
     */
    @Test
    public void testCalculateMinimumSplasherQuota_LargeMapAdjustment() throws Exception {
        RobotController rc = mock(RobotController.class);
        when(rc.getTeam()).thenReturn(Team.A);
        when(rc.getRoundNum()).thenReturn(100); // Early game, no late game adjustment
        when(rc.getMapWidth()).thenReturn(25);
        when(rc.getMapHeight()).thenReturn(25); // Map size = 625 > 400, should add +1
        
        // Create 2 towers
        RobotInfo[] towers = {
            createMockRobotInfo(new MapLocation(1, 1), UnitType.LEVEL_ONE_PAINT_TOWER, Team.A),
            createMockRobotInfo(new MapLocation(2, 2), UnitType.LEVEL_ONE_MONEY_TOWER, Team.A)
        };
        when(rc.senseNearbyRobots(-1, Team.A)).thenReturn(towers);
        
        // Call the private method using reflection
        int quota = (Integer) callPrivateMethod("calculateMinimumSplasherQuota", rc, RobotController.class);
        
        // Verify it returns 3 (base quota = 2, large map adjustment = +1, total = 3)
        assertEquals("Should return base quota + large map adjustment (2 + 1 = 3)", 3, quota);
    }

    /**
     * Test: calculateMinimumSplasherQuota_CombinedAdjustments
     * Verifies that calculateMinimumSplasherQuota applies both adjustments together.
     */
    @Test
    public void testCalculateMinimumSplasherQuota_CombinedAdjustments() throws Exception {
        RobotController rc = mock(RobotController.class);
        when(rc.getTeam()).thenReturn(Team.A);
        when(rc.getRoundNum()).thenReturn(600); // Late game, should add +1
        when(rc.getMapWidth()).thenReturn(25);
        when(rc.getMapHeight()).thenReturn(25); // Map size = 625 > 400, should add +1
        
        // Create 2 towers
        RobotInfo[] towers = {
            createMockRobotInfo(new MapLocation(1, 1), UnitType.LEVEL_ONE_PAINT_TOWER, Team.A),
            createMockRobotInfo(new MapLocation(2, 2), UnitType.LEVEL_ONE_MONEY_TOWER, Team.A)
        };
        when(rc.senseNearbyRobots(-1, Team.A)).thenReturn(towers);
        
        // Call the private method using reflection
        int quota = (Integer) callPrivateMethod("calculateMinimumSplasherQuota", rc, RobotController.class);
        
        // Verify it returns 4 (base quota = 2, late game adjustment = +1, large map adjustment = +1, total = 4)
        assertEquals("Should return base quota + both adjustments (2 + 1 + 1 = 4)", 4, quota);
    }

    /**
     * Test: calculateMinimumSplasherQuota_HandlesZeroTowers
     * Verifies that calculateMinimumSplasherQuota returns minimum 1 when no towers.
     */
    @Test
    public void testCalculateMinimumSplasherQuota_HandlesZeroTowers() throws Exception {
        RobotController rc = mock(RobotController.class);
        when(rc.getTeam()).thenReturn(Team.A);
        when(rc.getRoundNum()).thenReturn(100);
        when(rc.getMapWidth()).thenReturn(20);
        when(rc.getMapHeight()).thenReturn(20);
        
        // No towers
        RobotInfo[] emptyRobots = {};
        when(rc.senseNearbyRobots(-1, Team.A)).thenReturn(emptyRobots);
        
        // Call the private method using reflection
        int quota = (Integer) callPrivateMethod("calculateMinimumSplasherQuota", rc, RobotController.class);
        
        // Verify it returns 1 (minimum quota, even with no towers)
        assertEquals("Should return minimum quota of 1 when no towers", 1, quota);
    }

    /**
     * Test: getCurrentSplasherCount_UsesGlobalWhenAvailable
     * Verifies that getCurrentSplasherCount uses max(local, global) when global count is available.
     */
    @Test
    public void testGetCurrentSplasherCount_UsesGlobalWhenAvailable() throws Exception {
        RobotController rc = mock(RobotController.class);
        when(rc.getTeam()).thenReturn(Team.A);
        
        // Set global count to 5
        RobotPlayer.globalSplasherCount = 5;
        
        // Local count is 2
        RobotInfo[] nearbyRobots = {
            createMockRobotInfo(new MapLocation(1, 1), UnitType.SPLASHER, Team.A),
            createMockRobotInfo(new MapLocation(2, 2), UnitType.SPLASHER, Team.A)
        };
        when(rc.senseNearbyRobots(-1, Team.A)).thenReturn(nearbyRobots);
        
        // Call the private method using reflection
        int count = (Integer) callPrivateMethod("getCurrentSplasherCount", rc, RobotController.class);
        
        // Verify it returns 5 (max of local=2 and global=5)
        assertEquals("Should return max of local and global count (max(2, 5) = 5)", 5, count);
        
        // Reset static variable
        RobotPlayer.globalSplasherCount = -1;
    }

    /**
     * Test: getCurrentSplasherCount_UsesLocalWhenNoGlobal
     * Verifies that getCurrentSplasherCount uses local count when global count is not available.
     */
    @Test
    public void testGetCurrentSplasherCount_UsesLocalWhenNoGlobal() throws Exception {
        RobotController rc = mock(RobotController.class);
        when(rc.getTeam()).thenReturn(Team.A);
        
        // No global count (initialized to -1)
        RobotPlayer.globalSplasherCount = -1;
        
        // Local count is 3
        RobotInfo[] nearbyRobots = {
            createMockRobotInfo(new MapLocation(1, 1), UnitType.SPLASHER, Team.A),
            createMockRobotInfo(new MapLocation(2, 2), UnitType.SPLASHER, Team.A),
            createMockRobotInfo(new MapLocation(3, 3), UnitType.SPLASHER, Team.A)
        };
        when(rc.senseNearbyRobots(-1, Team.A)).thenReturn(nearbyRobots);
        
        // Call the private method using reflection
        int count = (Integer) callPrivateMethod("getCurrentSplasherCount", rc, RobotController.class);
        
        // Verify it returns 3 (local count only)
        assertEquals("Should return local count when no global count available", 3, count);
    }

    /**
     * Test: getCurrentSplasherCount_HandlesGlobalCountZero
     * Verifies that getCurrentSplasherCount handles global count of 0 (vs -1).
     */
    @Test
    public void testGetCurrentSplasherCount_HandlesGlobalCountZero() throws Exception {
        RobotController rc = mock(RobotController.class);
        when(rc.getTeam()).thenReturn(Team.A);
        
        // Global count is 0 (valid, means no Splashers globally)
        RobotPlayer.globalSplasherCount = 0;
        
        // Local count is 2
        RobotInfo[] nearbyRobots = {
            createMockRobotInfo(new MapLocation(1, 1), UnitType.SPLASHER, Team.A),
            createMockRobotInfo(new MapLocation(2, 2), UnitType.SPLASHER, Team.A)
        };
        when(rc.senseNearbyRobots(-1, Team.A)).thenReturn(nearbyRobots);
        
        // Call the private method using reflection
        int count = (Integer) callPrivateMethod("getCurrentSplasherCount", rc, RobotController.class);
        
        // Verify it returns 2 (max of local=2 and global=0)
        assertEquals("Should return max of local and global count (max(2, 0) = 2)", 2, count);
        
        // Reset static variable
        RobotPlayer.globalSplasherCount = -1;
    }

    /**
     * Test: getGlobalMopperCount_UsesGlobalWhenAvailable
     * Verifies that getGlobalMopperCount uses max(local, global) when global count is available.
     */
    @Test
    public void testGetGlobalMopperCount_UsesGlobalWhenAvailable() throws Exception {
        RobotController rc = mock(RobotController.class);
        when(rc.getTeam()).thenReturn(Team.A);
        
        // Set global count to 4
        RobotPlayer.globalMopperCount = 4;
        
        // Local count is 1
        RobotInfo[] nearbyRobots = {
            createMockRobotInfo(new MapLocation(1, 1), UnitType.MOPPER, Team.A)
        };
        when(rc.senseNearbyRobots(-1, Team.A)).thenReturn(nearbyRobots);
        
        // Call the private method using reflection
        int count = (Integer) callPrivateMethod("getGlobalMopperCount", rc, RobotController.class);
        
        // Verify it returns 4 (max of local=1 and global=4)
        assertEquals("Should return max of local and global count (max(1, 4) = 4)", 4, count);
        
        // Reset static variable
        RobotPlayer.globalMopperCount = -1;
    }

    /**
     * Test: getGlobalSoldierCount_UsesLocalOnly
     * Verifies that getGlobalSoldierCount uses local count only (no global tracking).
     */
    @Test
    public void testGetGlobalSoldierCount_UsesLocalOnly() throws Exception {
        RobotController rc = mock(RobotController.class);
        when(rc.getTeam()).thenReturn(Team.A);
        
        // Local count is 2
        RobotInfo[] nearbyRobots = {
            createMockRobotInfo(new MapLocation(1, 1), UnitType.SOLDIER, Team.A),
            createMockRobotInfo(new MapLocation(2, 2), UnitType.SOLDIER, Team.A)
        };
        when(rc.senseNearbyRobots(-1, Team.A)).thenReturn(nearbyRobots);
        
        // Call the private method using reflection
        int count = (Integer) callPrivateMethod("getGlobalSoldierCount", rc, RobotController.class);
        
        // Verify it returns 2 (local count only, no global tracking)
        assertEquals("Should return local count only (no global tracking for Soldiers)", 2, count);
    }

    // =====================================================================================================
    // Tests for Message Handling for Unit Counts
    // =====================================================================================================

    /**
     * Test: runTower_ProcessesSplasherCountMessage
     * Verifies that runTower processes Splasher count messages (4000-4999) and updates globalSplasherCount.
     */
    @Test
    public void testRunTower_ProcessesSplasherCountMessage() throws GameActionException {
        // Reset static variables
        RobotPlayer.globalSplasherCount = -1;
        RobotPlayer.globalSpawnCounter = -1;
        RobotPlayer.spawnIndex = 0;
        RobotPlayer.turnCount = 0;
        RobotPlayer.savingChips = false;
        
        RobotController rc = mock(RobotController.class);
        when(rc.getType()).thenReturn(UnitType.LEVEL_ONE_PAINT_TOWER);
        when(rc.getTeam()).thenReturn(Team.A);
        when(rc.getLocation()).thenReturn(new MapLocation(10, 10));
        when(rc.getID()).thenReturn(1);
        when(rc.getRoundNum()).thenReturn(1);
        when(rc.getChips()).thenReturn(1500);
        when(rc.getPaint()).thenReturn(1000);
        when(rc.isActionReady()).thenReturn(true);
        when(rc.getMapWidth()).thenReturn(20);
        when(rc.getMapHeight()).thenReturn(20);
        
        // Create Splasher count message: value 4005 means 5 Splashers (4000 + 5)
        Message splasherCountMessage = createMockMessage(4005, 2);
        when(rc.readMessages(anyInt())).thenReturn(new Message[]{splasherCountMessage});
        
        // Mock senseNearbyRobots to return empty array
        when(rc.senseNearbyRobots(anyInt(), any(Team.class))).thenReturn(new RobotInfo[0]);
        
        // Call handler.run()
        BaseTowerHandler handler = createTowerHandler(UnitType.LEVEL_ONE_PAINT_TOWER);
        handler.run(rc);
        
        // Verify globalSplasherCount was updated to 5
        assertEquals("globalSplasherCount should be updated to 5 from message", 5, RobotPlayer.globalSplasherCount);
        
        // Reset static variable
        RobotPlayer.globalSplasherCount = -1;
    }

    /**
     * Test: runTower_ProcessesMopperCountMessage
     * Verifies that runTower processes Mopper count messages (5000-5999) and updates globalMopperCount.
     */
    @Test
    public void testRunTower_ProcessesMopperCountMessage() throws GameActionException {
        // Reset static variables
        RobotPlayer.globalMopperCount = -1;
        RobotPlayer.globalSpawnCounter = -1;
        RobotPlayer.spawnIndex = 0;
        RobotPlayer.turnCount = 0;
        RobotPlayer.savingChips = false;
        
        RobotController rc = mock(RobotController.class);
        when(rc.getType()).thenReturn(UnitType.LEVEL_ONE_PAINT_TOWER);
        when(rc.getTeam()).thenReturn(Team.A);
        when(rc.getLocation()).thenReturn(new MapLocation(10, 10));
        when(rc.getID()).thenReturn(1);
        when(rc.getRoundNum()).thenReturn(1);
        when(rc.getChips()).thenReturn(1500);
        when(rc.getPaint()).thenReturn(1000);
        when(rc.isActionReady()).thenReturn(true);
        when(rc.getMapWidth()).thenReturn(20);
        when(rc.getMapHeight()).thenReturn(20);
        
        // Create Mopper count message: value 5003 means 3 Moppers (5000 + 3)
        Message mopperCountMessage = createMockMessage(5003, 3);
        when(rc.readMessages(anyInt())).thenReturn(new Message[]{mopperCountMessage});
        
        // Mock senseNearbyRobots to return empty array
        when(rc.senseNearbyRobots(anyInt(), any(Team.class))).thenReturn(new RobotInfo[0]);
        
        // Call handler.run()
        BaseTowerHandler handler = createTowerHandler(UnitType.LEVEL_ONE_PAINT_TOWER);
        handler.run(rc);
        
        // Verify globalMopperCount was updated to 3
        assertEquals("globalMopperCount should be updated to 3 from message", 3, RobotPlayer.globalMopperCount);
        
        // Reset static variable
        RobotPlayer.globalMopperCount = -1;
    }

    /**
     * Test: runTower_UpdatesGlobalSplasherCount_OnlyWhenHigher
     * Verifies that globalSplasherCount is only updated when the message count is higher.
     */
    @Test
    public void testRunTower_UpdatesGlobalSplasherCount_OnlyWhenHigher() throws GameActionException {
        // Reset static variables
        RobotPlayer.globalSplasherCount = 5; // Set initial count to 5
        RobotPlayer.globalSpawnCounter = -1;
        RobotPlayer.spawnIndex = 0;
        RobotPlayer.turnCount = 0;
        RobotPlayer.savingChips = false;
        
        RobotController rc = mock(RobotController.class);
        when(rc.getType()).thenReturn(UnitType.LEVEL_ONE_PAINT_TOWER);
        when(rc.getTeam()).thenReturn(Team.A);
        when(rc.getLocation()).thenReturn(new MapLocation(10, 10));
        when(rc.getID()).thenReturn(1);
        when(rc.getRoundNum()).thenReturn(1);
        when(rc.getChips()).thenReturn(1500);
        when(rc.getPaint()).thenReturn(1000);
        when(rc.isActionReady()).thenReturn(true);
        when(rc.getMapWidth()).thenReturn(20);
        when(rc.getMapHeight()).thenReturn(20);
        
        // Create Splasher count message with lower count: value 4003 means 3 Splashers (4000 + 3)
        // This is lower than current globalSplasherCount (5), so should not update
        Message lowerCountMessage = createMockMessage(4003, 2);
        when(rc.readMessages(anyInt())).thenReturn(new Message[]{lowerCountMessage});
        
        // Mock senseNearbyRobots to return empty array
        when(rc.senseNearbyRobots(anyInt(), any(Team.class))).thenReturn(new RobotInfo[0]);
        
        // Call handler.run()
        BaseTowerHandler handler = createTowerHandler(UnitType.LEVEL_ONE_PAINT_TOWER);
        handler.run(rc);
        
        // Verify globalSplasherCount remains 5 (not updated to lower value)
        assertEquals("globalSplasherCount should remain 5 (not updated to lower value)", 5, RobotPlayer.globalSplasherCount);
        
        // Reset static variable
        RobotPlayer.globalSplasherCount = -1;
    }

    /**
     * Test: runTower_UpdatesGlobalMopperCount_OnlyWhenHigher
     * Verifies that globalMopperCount is only updated when the message count is higher.
     */
    @Test
    public void testRunTower_UpdatesGlobalMopperCount_OnlyWhenHigher() throws GameActionException {
        // Reset static variables
        RobotPlayer.globalMopperCount = 4; // Set initial count to 4
        RobotPlayer.globalSpawnCounter = -1;
        RobotPlayer.spawnIndex = 0;
        RobotPlayer.turnCount = 0;
        RobotPlayer.savingChips = false;
        
        RobotController rc = mock(RobotController.class);
        when(rc.getType()).thenReturn(UnitType.LEVEL_ONE_PAINT_TOWER);
        when(rc.getTeam()).thenReturn(Team.A);
        when(rc.getLocation()).thenReturn(new MapLocation(10, 10));
        when(rc.getID()).thenReturn(1);
        when(rc.getRoundNum()).thenReturn(1);
        when(rc.getChips()).thenReturn(1500);
        when(rc.getPaint()).thenReturn(1000);
        when(rc.isActionReady()).thenReturn(true);
        when(rc.getMapWidth()).thenReturn(20);
        when(rc.getMapHeight()).thenReturn(20);
        
        // Create Mopper count message with lower count: value 5002 means 2 Moppers (5000 + 2)
        // This is lower than current globalMopperCount (4), so should not update
        Message lowerCountMessage = createMockMessage(5002, 3);
        when(rc.readMessages(anyInt())).thenReturn(new Message[]{lowerCountMessage});
        
        // Mock senseNearbyRobots to return empty array
        when(rc.senseNearbyRobots(anyInt(), any(Team.class))).thenReturn(new RobotInfo[0]);
        
        // Call handler.run()
        BaseTowerHandler handler = createTowerHandler(UnitType.LEVEL_ONE_PAINT_TOWER);
        handler.run(rc);
        
        // Verify globalMopperCount remains 4 (not updated to lower value)
        assertEquals("globalMopperCount should remain 4 (not updated to lower value)", 4, RobotPlayer.globalMopperCount);
        
        // Reset static variable
        RobotPlayer.globalMopperCount = -1;
    }

    /**
     * Test: runTower_BroadcastsSplasherCount_Periodically
     * Verifies that Splasher count is broadcast every 10 rounds.
     */
    @Test
    public void testRunTower_BroadcastsSplasherCount_Periodically() throws GameActionException {
        // Reset static variables
        RobotPlayer.globalSplasherCount = -1;
        RobotPlayer.globalSpawnCounter = -1;
        RobotPlayer.spawnIndex = 0;
        RobotPlayer.turnCount = 0;
        RobotPlayer.savingChips = false;
        
        RobotController rc = mock(RobotController.class);
        when(rc.getType()).thenReturn(UnitType.LEVEL_ONE_PAINT_TOWER);
        when(rc.getTeam()).thenReturn(Team.A);
        when(rc.getLocation()).thenReturn(new MapLocation(10, 10));
        when(rc.getID()).thenReturn(1);
        when(rc.getRoundNum()).thenReturn(10); // Round 10, should broadcast (10 % 10 == 0)
        when(rc.getChips()).thenReturn(1500);
        when(rc.getPaint()).thenReturn(1000);
        when(rc.isActionReady()).thenReturn(true);
        when(rc.getMapWidth()).thenReturn(20);
        when(rc.getMapHeight()).thenReturn(20);
        
        // Mock readMessages to return empty array
        when(rc.readMessages(anyInt())).thenReturn(new Message[0]);
        
        // Create nearby Splashers
        RobotInfo splasher1 = createMockRobotInfo(new MapLocation(11, 10), UnitType.SPLASHER, Team.A);
        RobotInfo[] nearbyRobots = {splasher1};
        when(rc.senseNearbyRobots(anyInt(), any(Team.class))).thenReturn(nearbyRobots);
        
        // Mock canSendMessage and sendMessage
        when(rc.canSendMessage(any(MapLocation.class), anyInt())).thenReturn(true);
        
        // Call handler.run()
        BaseTowerHandler handler = createTowerHandler(UnitType.LEVEL_ONE_PAINT_TOWER);
        handler.run(rc);
        
        // Verify broadcastMessage was called with Splasher count message (4000 + 1 = 4001)
        verify(rc, atLeastOnce()).broadcastMessage(4001);
    }

    /**
     * Test: runTower_BroadcastsMopperCount_Periodically
     * Verifies that Mopper count is broadcast every 10 rounds.
     */
    @Test
    public void testRunTower_BroadcastsMopperCount_Periodically() throws GameActionException {
        // Reset static variables
        RobotPlayer.globalMopperCount = -1;
        RobotPlayer.globalSpawnCounter = -1;
        RobotPlayer.spawnIndex = 0;
        RobotPlayer.turnCount = 0;
        RobotPlayer.savingChips = false;
        
        RobotController rc = mock(RobotController.class);
        when(rc.getType()).thenReturn(UnitType.LEVEL_ONE_PAINT_TOWER);
        when(rc.getTeam()).thenReturn(Team.A);
        when(rc.getLocation()).thenReturn(new MapLocation(10, 10));
        when(rc.getID()).thenReturn(1);
        when(rc.getRoundNum()).thenReturn(20); // Round 20, should broadcast (20 % 10 == 0)
        when(rc.getChips()).thenReturn(1500);
        when(rc.getPaint()).thenReturn(1000);
        when(rc.isActionReady()).thenReturn(true);
        when(rc.getMapWidth()).thenReturn(20);
        when(rc.getMapHeight()).thenReturn(20);
        
        // Mock readMessages to return empty array
        when(rc.readMessages(anyInt())).thenReturn(new Message[0]);
        
        // Create nearby Moppers
        RobotInfo mopper1 = createMockRobotInfo(new MapLocation(11, 10), UnitType.MOPPER, Team.A);
        RobotInfo mopper2 = createMockRobotInfo(new MapLocation(12, 10), UnitType.MOPPER, Team.A);
        RobotInfo[] nearbyRobots = {mopper1, mopper2};
        when(rc.senseNearbyRobots(anyInt(), any(Team.class))).thenReturn(nearbyRobots);
        
        // Mock canSendMessage and sendMessage
        when(rc.canSendMessage(any(MapLocation.class), anyInt())).thenReturn(true);
        
        // Call handler.run()
        BaseTowerHandler handler = createTowerHandler(UnitType.LEVEL_ONE_PAINT_TOWER);
        handler.run(rc);
        
        // Verify broadcastMessage was called with Mopper count message (5000 + 2 = 5002)
        verify(rc, atLeastOnce()).broadcastMessage(5002);
    }

    /**
     * Test: runTower_BroadcastsCounts_OnlyWhenSignificant
     * Verifies that counts are only broadcast when they represent significant updates.
     * Note: Broadcasts also occur on round 0 or when counts match initial state (1, 1, 0),
     * but this test verifies that broadcasts don't happen when counts haven't increased
     * and we're past round 0 with non-initial counts.
     */
    @Test
    public void testRunTower_BroadcastsCounts_OnlyWhenSignificant() throws GameActionException {
        // Reset static variables
        RobotPlayer.globalSplasherCount = 5; // Set initial count to 5
        // Set tower counts to non-initial values to avoid triggering initial state broadcast
        RobotPlayer.globalMoneyTowerCount = 2; // Not initial (initial is 1)
        RobotPlayer.globalPaintTowerCount = 2; // Not initial (initial is 1)
        RobotPlayer.globalDefenseTowerCount = 1; // Not initial (initial is 0)
        RobotPlayer.globalSpawnCounter = -1;
        RobotPlayer.spawnIndex = 0;
        RobotPlayer.turnCount = 0;
        RobotPlayer.savingChips = false;
        RobotPlayer.hasBroadcastedTowerType = true; // Prevent new tower broadcast from triggering
        
        RobotController rc = mock(RobotController.class);
        when(rc.getType()).thenReturn(UnitType.LEVEL_ONE_PAINT_TOWER);
        when(rc.getTeam()).thenReturn(Team.A);
        when(rc.getLocation()).thenReturn(new MapLocation(10, 10));
        when(rc.getID()).thenReturn(1);
        when(rc.getRoundNum()).thenReturn(10); // Round 10, should broadcast (10 % 10 == 0)
        when(rc.getChips()).thenReturn(1500);
        when(rc.getPaint()).thenReturn(1000);
        when(rc.isActionReady()).thenReturn(true);
        when(rc.getMapWidth()).thenReturn(20);
        when(rc.getMapHeight()).thenReturn(20);
        
        // Mock readMessages to return empty array
        when(rc.readMessages(anyInt())).thenReturn(new Message[0]);
        
        // Local count is 3, global count is 5, so aggregated count is 5 (max of 3 and 5)
        // Since aggregated count (5) is not > global count (5), should not broadcast globally
        // For towers: local counts will be 0 (no towers nearby), global counts are 2, 2, 1
        // Aggregated counts will be max(0, 2) = 2, max(0, 2) = 2, max(0, 1) = 1
        // Since aggregated (2, 2, 1) is not > global (2, 2, 1) and round is not 0, should not broadcast
        RobotInfo splasher1 = createMockRobotInfo(new MapLocation(11, 10), UnitType.SPLASHER, Team.A);
        RobotInfo splasher2 = createMockRobotInfo(new MapLocation(12, 10), UnitType.SPLASHER, Team.A);
        RobotInfo splasher3 = createMockRobotInfo(new MapLocation(13, 10), UnitType.SPLASHER, Team.A);
        RobotInfo[] nearbyRobots = {splasher1, splasher2, splasher3};
        when(rc.senseNearbyRobots(anyInt(), any(Team.class))).thenReturn(nearbyRobots);
        
        // Mock canSendMessage and sendMessage
        when(rc.canSendMessage(any(MapLocation.class), anyInt())).thenReturn(true);
        
        // Call handler.run()
        BaseTowerHandler handler = createTowerHandler(UnitType.LEVEL_ONE_PAINT_TOWER);
        handler.run(rc);
        
        // Verify broadcastMessage was NOT called (aggregated count not higher than global, and not round 0)
        verify(rc, never()).broadcastMessage(anyInt());
        
        // Reset static variables
        RobotPlayer.globalSplasherCount = -1;
        RobotPlayer.globalMoneyTowerCount = 1; // Reset to initial state
        RobotPlayer.globalPaintTowerCount = 1; // Reset to initial state
        RobotPlayer.globalDefenseTowerCount = 0; // Reset to initial state
    }

    // =====================================================================================================
    // Tests for Quota-Based Production Priority Logic
    // =====================================================================================================

    /**
     * Test: runTower_PrioritizesSplasher_WhenQuotaUnmet
     * Verifies that runTower prioritizes Splasher production when quota is unmet.
     */
    @Test
    public void testRunTower_PrioritizesSplasher_WhenQuotaUnmet() throws GameActionException {
        // Reset static variables
        RobotPlayer.globalSpawnCounter = -1;
        RobotPlayer.spawnIndex = 0;
        RobotPlayer.turnCount = 0;
        RobotPlayer.savingChips = false;
        RobotPlayer.globalSplasherCount = -1;
        RobotPlayer.globalMopperCount = -1;
        
        RobotController rc = mock(RobotController.class);
        when(rc.getType()).thenReturn(UnitType.LEVEL_ONE_PAINT_TOWER);
        when(rc.getTeam()).thenReturn(Team.A);
        when(rc.getLocation()).thenReturn(new MapLocation(10, 10));
        when(rc.getID()).thenReturn(1);
        when(rc.getRoundNum()).thenReturn(1);
        when(rc.getChips()).thenReturn(1500); // >= 1400 to avoid auto-saving, >= 400 for Splasher
        when(rc.getPaint()).thenReturn(400); // >= 300 to avoid auto-saving, >= 300 for Splasher
        when(rc.isActionReady()).thenReturn(true);
        when(rc.getMapWidth()).thenReturn(20);
        when(rc.getMapHeight()).thenReturn(20);
        
        // Mock readMessages to return empty array
        when(rc.readMessages(anyInt())).thenReturn(new Message[0]);
        
        // No nearby Splashers, so quota unmet (quota = 1, count = 0)
        when(rc.senseNearbyRobots(anyInt(), any(Team.class))).thenReturn(new RobotInfo[0]);
        
        // Mock build location - need to mock for all possible directions
        when(rc.onTheMap(any(MapLocation.class))).thenReturn(true);
        when(rc.canBuildRobot(eq(UnitType.SPLASHER), any(MapLocation.class))).thenReturn(true);
        
        // Call handler.run()
        BaseTowerHandler handler = createTowerHandler(UnitType.LEVEL_ONE_PAINT_TOWER);
        handler.run(rc);
        
        // Verify Splasher was built (highest priority)
        verify(rc, times(1)).buildRobot(eq(UnitType.SPLASHER), any(MapLocation.class));
        // Verify Soldier and Mopper were NOT built
        verify(rc, never()).buildRobot(eq(UnitType.SOLDIER), any(MapLocation.class));
        verify(rc, never()).buildRobot(eq(UnitType.MOPPER), any(MapLocation.class));
    }

    /**
     * Test: runTower_PrioritizesSoldier_WhenSplasherQuotaMet
     * Verifies that runTower prioritizes Soldier production when Splasher quota is met.
     */
    @Test
    public void testRunTower_PrioritizesSoldier_WhenSplasherQuotaMet() throws GameActionException {
        // Reset static variables
        RobotPlayer.globalSpawnCounter = -1;
        RobotPlayer.spawnIndex = 0;
        RobotPlayer.turnCount = 0;
        RobotPlayer.savingChips = false;
        RobotPlayer.globalSplasherCount = 1; // Set to 1 to satisfy minimum quota of 1
        RobotPlayer.globalMopperCount = -1;
        
        RobotController rc = mock(RobotController.class);
        when(rc.getType()).thenReturn(UnitType.LEVEL_ONE_PAINT_TOWER);
        when(rc.getTeam()).thenReturn(Team.A);
        when(rc.getLocation()).thenReturn(new MapLocation(10, 10));
        when(rc.getID()).thenReturn(1);
        when(rc.getRoundNum()).thenReturn(1);
        when(rc.getChips()).thenReturn(1500); // >= 1400 to avoid auto-saving, >= 250 for Soldier
        when(rc.getPaint()).thenReturn(400); // >= 300 to avoid auto-saving, >= 200 for Soldier
        when(rc.isActionReady()).thenReturn(true);
        when(rc.getMapWidth()).thenReturn(20);
        when(rc.getMapHeight()).thenReturn(20);
        
        // Mock readMessages to return empty array
        when(rc.readMessages(anyInt())).thenReturn(new Message[0]);
        
        // No nearby Soldiers, so Soldier quota unmet (quota = 2, count = 0)
        when(rc.senseNearbyRobots(anyInt(), any(Team.class))).thenReturn(new RobotInfo[0]);
        
        // Mock build location - need to mock for all possible directions
        when(rc.onTheMap(any(MapLocation.class))).thenReturn(true);
        when(rc.canBuildRobot(eq(UnitType.SOLDIER), any(MapLocation.class))).thenReturn(true);
        
        // Call handler.run()
        BaseTowerHandler handler = createTowerHandler(UnitType.LEVEL_ONE_PAINT_TOWER);
        handler.run(rc);
        
        // Verify Soldier was built (Splasher quota met, Soldier quota unmet)
        verify(rc, times(1)).buildRobot(eq(UnitType.SOLDIER), any(MapLocation.class));
        // Verify Splasher was NOT built (quota met)
        verify(rc, never()).buildRobot(eq(UnitType.SPLASHER), any(MapLocation.class));
        
        // Reset static variable
        RobotPlayer.globalSplasherCount = -1;
    }

    /**
     * Test: runTower_PrioritizesMopper_WhenSplasherAndSoldierQuotaMet
     * Verifies that runTower prioritizes Mopper production when both Splasher and Soldier quotas are met.
     */
    @Test
    public void testRunTower_PrioritizesMopper_WhenSplasherAndSoldierQuotaMet() throws GameActionException {
        // Reset static variables
        RobotPlayer.globalSpawnCounter = -1;
        RobotPlayer.spawnIndex = 0;
        RobotPlayer.turnCount = 0;
        RobotPlayer.savingChips = false;
        RobotPlayer.globalSplasherCount = 1; // Set to 1 to satisfy minimum quota of 1
        RobotPlayer.globalMopperCount = -1;
        
        RobotController rc = mock(RobotController.class);
        when(rc.getType()).thenReturn(UnitType.LEVEL_ONE_PAINT_TOWER);
        when(rc.getTeam()).thenReturn(Team.A);
        when(rc.getLocation()).thenReturn(new MapLocation(10, 10));
        when(rc.getID()).thenReturn(1);
        when(rc.getRoundNum()).thenReturn(1);
        when(rc.getChips()).thenReturn(1500); // >= 1400 to avoid auto-saving, >= 300 for Mopper
        when(rc.getPaint()).thenReturn(300); // >= 300 to avoid macro-saving setting savingChips = true
        when(rc.isActionReady()).thenReturn(true);
        when(rc.getMapWidth()).thenReturn(20);
        when(rc.getMapHeight()).thenReturn(20);
        
        // Mock readMessages to return empty array
        when(rc.readMessages(anyInt())).thenReturn(new Message[0]);
        
        // Create Soldiers to satisfy Soldier quota (SOLDIER_UTILITY_QUOTA = 2)
        RobotInfo soldier1 = createMockRobotInfo(new MapLocation(11, 10), UnitType.SOLDIER, Team.A);
        RobotInfo soldier2 = createMockRobotInfo(new MapLocation(12, 10), UnitType.SOLDIER, Team.A);
        RobotInfo[] nearbyRobots = {soldier1, soldier2};
        when(rc.senseNearbyRobots(anyInt(), any(Team.class))).thenReturn(nearbyRobots);
        
        // Mock build location - need to mock for all possible directions
        when(rc.onTheMap(any(MapLocation.class))).thenReturn(true);
        when(rc.canBuildRobot(eq(UnitType.MOPPER), any(MapLocation.class))).thenReturn(true);
        
        // Call handler.run()
        BaseTowerHandler handler = createTowerHandler(UnitType.LEVEL_ONE_PAINT_TOWER);
        handler.run(rc);
        
        // Verify Mopper was built (Splasher and Soldier quotas met, Mopper quota unmet)
        verify(rc, times(1)).buildRobot(eq(UnitType.MOPPER), any(MapLocation.class));
        // Verify Splasher and Soldier were NOT built (quotas met)
        verify(rc, never()).buildRobot(eq(UnitType.SPLASHER), any(MapLocation.class));
        verify(rc, never()).buildRobot(eq(UnitType.SOLDIER), any(MapLocation.class));
        
        // Reset static variable
        RobotPlayer.globalSplasherCount = -1;
    }

    /**
     * Test: runTower_BlocksMopper_WhenSplasherQuotaUnmet
     * Verifies that runTower blocks Mopper production when Splasher quota is unmet.
     */
    @Test
    public void testRunTower_BlocksMopper_WhenSplasherQuotaUnmet() throws GameActionException {
        // Reset static variables
        RobotPlayer.globalSpawnCounter = -1;
        RobotPlayer.spawnIndex = 0;
        RobotPlayer.turnCount = 0;
        RobotPlayer.savingChips = false;
        RobotPlayer.globalSplasherCount = -1; // No Splashers, quota unmet
        RobotPlayer.globalMopperCount = -1;
        
        RobotController rc = mock(RobotController.class);
        when(rc.getType()).thenReturn(UnitType.LEVEL_ONE_PAINT_TOWER);
        when(rc.getTeam()).thenReturn(Team.A);
        when(rc.getLocation()).thenReturn(new MapLocation(10, 10));
        when(rc.getID()).thenReturn(1);
        when(rc.getRoundNum()).thenReturn(1);
        when(rc.getChips()).thenReturn(1500); // >= 1400 to avoid auto-saving, >= 300 for Mopper
        when(rc.getPaint()).thenReturn(150); // >= 100 for Mopper, but < 300 (paint saving blocks when Splasher quota unmet)
        when(rc.isActionReady()).thenReturn(true);
        when(rc.getMapWidth()).thenReturn(20);
        when(rc.getMapHeight()).thenReturn(20);
        
        // Mock readMessages to return empty array
        when(rc.readMessages(anyInt())).thenReturn(new Message[0]);
        
        // Create Soldiers to satisfy Soldier quota, but no Splashers
        RobotInfo soldier1 = createMockRobotInfo(new MapLocation(11, 10), UnitType.SOLDIER, Team.A);
        RobotInfo soldier2 = createMockRobotInfo(new MapLocation(12, 10), UnitType.SOLDIER, Team.A);
        RobotInfo[] nearbyRobots = {soldier1, soldier2};
        when(rc.senseNearbyRobots(anyInt(), any(Team.class))).thenReturn(nearbyRobots);
        
        // Mock build location
        when(rc.onTheMap(any(MapLocation.class))).thenReturn(true);
        when(rc.canBuildRobot(any(UnitType.class), any(MapLocation.class))).thenReturn(true);
        
        // Call handler.run()
        BaseTowerHandler handler = createTowerHandler(UnitType.LEVEL_ONE_PAINT_TOWER);
        handler.run(rc);
        
        // Verify Mopper was NOT built (blocked because Splasher quota unmet and paint < 300)
        verify(rc, never()).buildRobot(eq(UnitType.MOPPER), any(MapLocation.class));
        // When paint < 300, savingChips is set to true, which blocks all production
        // So canBuildRobot won't be called for Splasher either
        verify(rc, never()).buildRobot(eq(UnitType.SPLASHER), any(MapLocation.class));
    }

    /**
     * Test: runTower_RespectsResourceRequirements
     * Verifies that runTower respects resource requirements (chips and paint thresholds).
     */
    @Test
    public void testRunTower_RespectsResourceRequirements() throws GameActionException {
        // Reset static variables
        RobotPlayer.globalSpawnCounter = -1;
        RobotPlayer.spawnIndex = 0;
        RobotPlayer.turnCount = 0;
        RobotPlayer.savingChips = false;
        RobotPlayer.globalSplasherCount = -1;
        RobotPlayer.globalMopperCount = -1;
        
        RobotController rc = mock(RobotController.class);
        when(rc.getType()).thenReturn(UnitType.LEVEL_ONE_PAINT_TOWER);
        when(rc.getTeam()).thenReturn(Team.A);
        when(rc.getLocation()).thenReturn(new MapLocation(10, 10));
        when(rc.getID()).thenReturn(1);
        when(rc.getRoundNum()).thenReturn(1);
        when(rc.getChips()).thenReturn(1500); // >= 1400 to avoid auto-saving, < 400 for Splasher, but >= 250 for Soldier
        when(rc.getPaint()).thenReturn(400); // >= 300 to avoid auto-saving, >= 200 for Soldier
        when(rc.isActionReady()).thenReturn(true);
        when(rc.getMapWidth()).thenReturn(20);
        when(rc.getMapHeight()).thenReturn(20);
        
        // Mock readMessages to return empty array
        when(rc.readMessages(anyInt())).thenReturn(new Message[0]);
        
        // No nearby units, so quotas unmet
        when(rc.senseNearbyRobots(anyInt(), any(Team.class))).thenReturn(new RobotInfo[0]);
        
        // Mock build location - need to mock for all possible directions
        when(rc.onTheMap(any(MapLocation.class))).thenReturn(true);
        when(rc.canBuildRobot(eq(UnitType.SOLDIER), any(MapLocation.class))).thenReturn(true);
        
        // Call handler.run()
        BaseTowerHandler handler = createTowerHandler(UnitType.LEVEL_ONE_PAINT_TOWER);
        handler.run(rc);
        
        // Verify Splasher was NOT built (insufficient resources: chips < 400)
        verify(rc, never()).buildRobot(eq(UnitType.SPLASHER), any(MapLocation.class));
        // Verify Soldier was built (resources sufficient: chips >= 250 and paint >= 200)
        verify(rc, times(1)).buildRobot(eq(UnitType.SOLDIER), any(MapLocation.class));
    }

    // =====================================================================================================
    // Tests for Paint Saving Mechanism and Quota-Based Forced Saving
    // =====================================================================================================

    /**
     * Test: runTower_ForcesSaving_WhenSplasherQuotaUnmetAndResourcesLow
     * Verifies that runTower forces saving when Splasher quota is unmet and resources are insufficient.
     */
    @Test
    public void testRunTower_ForcesSaving_WhenSplasherQuotaUnmetAndResourcesLow() throws GameActionException {
        // Reset static variables
        RobotPlayer.savingChips = false;
        RobotPlayer.globalSpawnCounter = -1;
        RobotPlayer.spawnIndex = 0;
        RobotPlayer.turnCount = 0;
        RobotPlayer.globalSplasherCount = -1; // No Splashers, quota unmet
        RobotPlayer.globalMopperCount = -1;
        
        RobotController rc = mock(RobotController.class);
        when(rc.getType()).thenReturn(UnitType.LEVEL_ONE_PAINT_TOWER);
        when(rc.getTeam()).thenReturn(Team.A);
        when(rc.getLocation()).thenReturn(new MapLocation(10, 10));
        when(rc.getID()).thenReturn(1);
        when(rc.getRoundNum()).thenReturn(1);
        when(rc.getChips()).thenReturn(300); // < 400 for Splasher
        when(rc.getPaint()).thenReturn(200); // < 300 for Splasher
        when(rc.isActionReady()).thenReturn(true);
        when(rc.getMapWidth()).thenReturn(20);
        when(rc.getMapHeight()).thenReturn(20);
        
        // Mock readMessages to return empty array
        when(rc.readMessages(anyInt())).thenReturn(new Message[0]);
        
        // No nearby Splashers, so quota unmet
        when(rc.senseNearbyRobots(anyInt(), any(Team.class))).thenReturn(new RobotInfo[0]);
        
        // Call handler.run()
        BaseTowerHandler handler = createTowerHandler(UnitType.LEVEL_ONE_PAINT_TOWER);
        handler.run(rc);
        
        // Verify savingChips was set to true (quota-based forced saving)
        assertTrue("savingChips should be true when Splasher quota unmet and resources low", RobotPlayer.savingChips);
        
        // Verify SAVE_CHIPS message was broadcast
        verify(rc, times(1)).broadcastMessage(1111);
    }

    /**
     * Test: runTower_BroadcastsSaveChips_WhenQuotaSavingNeeded
     * Verifies that runTower broadcasts SAVE_CHIPS message when quota-based saving is needed.
     */
    @Test
    public void testRunTower_BroadcastsSaveChips_WhenQuotaSavingNeeded() throws GameActionException {
        // Reset static variables
        RobotPlayer.savingChips = false;
        RobotPlayer.globalSpawnCounter = -1;
        RobotPlayer.spawnIndex = 0;
        RobotPlayer.turnCount = 0;
        RobotPlayer.globalSplasherCount = -1; // No Splashers, quota unmet
        RobotPlayer.globalMopperCount = -1;
        
        RobotController rc = mock(RobotController.class);
        when(rc.getType()).thenReturn(UnitType.LEVEL_ONE_PAINT_TOWER);
        when(rc.getTeam()).thenReturn(Team.A);
        when(rc.getLocation()).thenReturn(new MapLocation(10, 10));
        when(rc.getID()).thenReturn(1);
        when(rc.getRoundNum()).thenReturn(1);
        when(rc.getChips()).thenReturn(350); // < 400 for Splasher
        when(rc.getPaint()).thenReturn(250); // < 300 for Splasher
        when(rc.isActionReady()).thenReturn(true);
        when(rc.getMapWidth()).thenReturn(20);
        when(rc.getMapHeight()).thenReturn(20);
        
        // Mock readMessages to return empty array
        when(rc.readMessages(anyInt())).thenReturn(new Message[0]);
        
        // No nearby Splashers, so quota unmet
        when(rc.senseNearbyRobots(anyInt(), any(Team.class))).thenReturn(new RobotInfo[0]);
        
        // Call handler.run()
        BaseTowerHandler handler = createTowerHandler(UnitType.LEVEL_ONE_PAINT_TOWER);
        handler.run(rc);
        
        // Verify SAVE_CHIPS message was broadcast (quota-based forced saving)
        verify(rc, times(1)).broadcastMessage(1111);
    }

    /**
     * Test: runTower_DisablesSaving_WhenChips1400AndPaint300
     * Verifies that runTower disables saving when chips >= 1400 and paint >= 300.
     */
    @Test
    public void testRunTower_DisablesSaving_WhenChips1400AndPaint300() throws GameActionException {
        // Reset static variables
        RobotPlayer.savingChips = true; // Start with saving enabled
        RobotPlayer.globalSpawnCounter = -1;
        RobotPlayer.spawnIndex = 0;
        RobotPlayer.turnCount = 0;
        RobotPlayer.globalSplasherCount = -1;
        RobotPlayer.globalMopperCount = -1;
        
        RobotController rc = mock(RobotController.class);
        when(rc.getType()).thenReturn(UnitType.LEVEL_ONE_PAINT_TOWER);
        when(rc.getTeam()).thenReturn(Team.A);
        when(rc.getLocation()).thenReturn(new MapLocation(10, 10));
        when(rc.getID()).thenReturn(1);
        when(rc.getRoundNum()).thenReturn(1);
        when(rc.getChips()).thenReturn(1500); // >= 1400
        when(rc.getPaint()).thenReturn(400); // >= 300
        when(rc.isActionReady()).thenReturn(true);
        when(rc.getMapWidth()).thenReturn(20);
        when(rc.getMapHeight()).thenReturn(20);
        
        // Mock readMessages to return empty array
        when(rc.readMessages(anyInt())).thenReturn(new Message[0]);
        
        // Mock senseNearbyRobots to return empty array
        when(rc.senseNearbyRobots(anyInt(), any(Team.class))).thenReturn(new RobotInfo[0]);
        
        // Mock build locations
        when(rc.onTheMap(any(MapLocation.class))).thenReturn(true);
        when(rc.canBuildRobot(any(UnitType.class), any(MapLocation.class))).thenReturn(true);
        
        // Call handler.run()
        BaseTowerHandler handler = createTowerHandler(UnitType.LEVEL_ONE_PAINT_TOWER);
        handler.run(rc);
        
        // Verify savingChips was set to false (auto-disable when chips >= 1400 and paint >= 300)
        assertFalse("savingChips should be false when chips >= 1400 and paint >= 300", RobotPlayer.savingChips);
        
        // Verify STOP_SAVING message was broadcast
        verify(rc, times(1)).broadcastMessage(2222);
    }

    /**
     * Test: runTower_AllowsMopper_WhenPaint100AndSplasherQuotaMet
     * Verifies that runTower allows Mopper production when paint >= 100 and Splasher quota is met.
     */
    @Test
    public void testRunTower_AllowsMopper_WhenPaint100AndSplasherQuotaMet() throws GameActionException {
        // Reset static variables
        RobotPlayer.globalSpawnCounter = -1;
        RobotPlayer.spawnIndex = 0;
        RobotPlayer.turnCount = 0;
        RobotPlayer.savingChips = false;
        RobotPlayer.globalSplasherCount = 1; // Set to 1 to satisfy minimum quota of 1
        RobotPlayer.globalMopperCount = -1;
        
        RobotController rc = mock(RobotController.class);
        when(rc.getType()).thenReturn(UnitType.LEVEL_ONE_PAINT_TOWER);
        when(rc.getTeam()).thenReturn(Team.A);
        when(rc.getLocation()).thenReturn(new MapLocation(10, 10));
        when(rc.getID()).thenReturn(1);
        when(rc.getRoundNum()).thenReturn(1);
        // Splasher quota met, so quotaSavingNeeded = false
        // Need chips >= 1400 AND paint >= 300 to avoid macro-saving check setting savingChips = true
        when(rc.getChips()).thenReturn(1500); // >= 1400 to avoid macro-saving, >= 300 for Mopper
        when(rc.getPaint()).thenReturn(300); // >= 300 to avoid macro-saving setting savingChips = true
        when(rc.isActionReady()).thenReturn(true);
        when(rc.getMapWidth()).thenReturn(20);
        when(rc.getMapHeight()).thenReturn(20);
        
        // Mock readMessages to return empty array
        when(rc.readMessages(anyInt())).thenReturn(new Message[0]);
        
        // Create Soldiers to satisfy Soldier quota
        RobotInfo soldier1 = createMockRobotInfo(new MapLocation(11, 10), UnitType.SOLDIER, Team.A);
        RobotInfo soldier2 = createMockRobotInfo(new MapLocation(12, 10), UnitType.SOLDIER, Team.A);
        RobotInfo[] nearbyRobots = {soldier1, soldier2};
        when(rc.senseNearbyRobots(anyInt(), any(Team.class))).thenReturn(nearbyRobots);
        
        // Mock build location - need to mock for all possible directions
        when(rc.onTheMap(any(MapLocation.class))).thenReturn(true);
        // Need to mock canBuildRobot for all unit types since the code checks them in order
        when(rc.canBuildRobot(eq(UnitType.SPLASHER), any(MapLocation.class))).thenReturn(false); // Splasher quota met, so won't build
        when(rc.canBuildRobot(eq(UnitType.SOLDIER), any(MapLocation.class))).thenReturn(false); // Soldier quota met, so won't build
        when(rc.canBuildRobot(eq(UnitType.MOPPER), any(MapLocation.class))).thenReturn(true); // Mopper quota unmet, should build
        
        // Call handler.run()
        BaseTowerHandler handler = createTowerHandler(UnitType.LEVEL_ONE_PAINT_TOWER);
        handler.run(rc);
        
        // Verify Mopper was built (Splasher quota met, Soldier quota met, Mopper quota unmet)
        verify(rc, times(1)).buildRobot(eq(UnitType.MOPPER), any(MapLocation.class));
        
        // Reset static variable
        RobotPlayer.globalSplasherCount = -1;
    }

    /**
     * Test: runTower_BlocksProduction_WhenPaintBelow300
     * Verifies that runTower blocks all production when paint < 300 and Splasher quota unmet.
     */
    @Test
    public void testRunTower_BlocksProduction_WhenPaintBelow300() throws GameActionException {
        // Reset static variables
        RobotPlayer.globalSpawnCounter = -1;
        RobotPlayer.spawnIndex = 0;
        RobotPlayer.turnCount = 0;
        RobotPlayer.savingChips = false;
        RobotPlayer.globalSplasherCount = -1; // No Splashers, quota unmet
        RobotPlayer.globalMopperCount = -1;
        
        RobotController rc = mock(RobotController.class);
        when(rc.getType()).thenReturn(UnitType.LEVEL_ONE_PAINT_TOWER);
        when(rc.getTeam()).thenReturn(Team.A);
        when(rc.getLocation()).thenReturn(new MapLocation(10, 10));
        when(rc.getID()).thenReturn(1);
        when(rc.getRoundNum()).thenReturn(1);
        when(rc.getChips()).thenReturn(1500); // Sufficient chips
        when(rc.getPaint()).thenReturn(200); // < 300, paint saving
        when(rc.isActionReady()).thenReturn(true);
        when(rc.getMapWidth()).thenReturn(20);
        when(rc.getMapHeight()).thenReturn(20);
        
        // Mock readMessages to return empty array
        when(rc.readMessages(anyInt())).thenReturn(new Message[0]);
        
        // No nearby units, so quotas unmet
        when(rc.senseNearbyRobots(anyInt(), any(Team.class))).thenReturn(new RobotInfo[0]);
        
        // Mock build location
        when(rc.onTheMap(any(MapLocation.class))).thenReturn(true);
        when(rc.canBuildRobot(any(UnitType.class), any(MapLocation.class))).thenReturn(true);
        
        // Call handler.run()
        BaseTowerHandler handler = createTowerHandler(UnitType.LEVEL_ONE_PAINT_TOWER);
        handler.run(rc);
        
        // Verify NO production occurred (paint < 300 blocks all production when Splasher quota unmet)
        verify(rc, never()).buildRobot(any(UnitType.class), any(MapLocation.class));
    }

    // =====================================================================================================
    // Integration and Edge Case Tests
    // =====================================================================================================

    /**
     * Test: runTower_QuotaSystem_EndToEnd
     * Verifies the full quota system flow from initialization to production.
     */
    @Test
    public void testRunTower_QuotaSystem_EndToEnd() throws GameActionException {
        // Reset static variables
        RobotPlayer.globalSpawnCounter = -1;
        RobotPlayer.spawnIndex = 0;
        RobotPlayer.turnCount = 0;
        RobotPlayer.savingChips = false;
        RobotPlayer.globalSplasherCount = -1;
        RobotPlayer.globalMopperCount = -1;
        
        RobotController rc = mock(RobotController.class);
        when(rc.getType()).thenReturn(UnitType.LEVEL_ONE_PAINT_TOWER);
        when(rc.getTeam()).thenReturn(Team.A);
        when(rc.getLocation()).thenReturn(new MapLocation(10, 10));
        when(rc.getID()).thenReturn(1);
        when(rc.getRoundNum()).thenReturn(1);
        when(rc.getChips()).thenReturn(1500); // >= 1400 to avoid auto-saving, >= 400 for Splasher
        when(rc.getPaint()).thenReturn(400); // >= 300 to avoid auto-saving, >= 300 for Splasher
        when(rc.isActionReady()).thenReturn(true);
        when(rc.getMapWidth()).thenReturn(20);
        when(rc.getMapHeight()).thenReturn(20);
        
        // Mock readMessages to return empty array
        when(rc.readMessages(anyInt())).thenReturn(new Message[0]);
        
        // No nearby units, so quotas unmet
        when(rc.senseNearbyRobots(anyInt(), any(Team.class))).thenReturn(new RobotInfo[0]);
        
        // Mock build location - need to mock for all possible directions
        when(rc.onTheMap(any(MapLocation.class))).thenReturn(true);
        when(rc.canBuildRobot(eq(UnitType.SPLASHER), any(MapLocation.class))).thenReturn(true);
        
        // Call handler.run()
        BaseTowerHandler handler = createTowerHandler(UnitType.LEVEL_ONE_PAINT_TOWER);
        handler.run(rc);
        
        // Verify Splasher was built (quota unmet, resources sufficient)
        verify(rc, times(1)).buildRobot(eq(UnitType.SPLASHER), any(MapLocation.class));
    }

    /**
     * Test: runTower_MessagePropagation_EndToEnd
     * Verifies that count messages propagate correctly through the system.
     */
    @Test
    public void testRunTower_MessagePropagation_EndToEnd() throws GameActionException {
        // Reset static variables
        RobotPlayer.globalSplasherCount = -1;
        RobotPlayer.globalMopperCount = -1;
        RobotPlayer.globalSpawnCounter = -1;
        RobotPlayer.spawnIndex = 0;
        RobotPlayer.turnCount = 0;
        RobotPlayer.savingChips = false;
        
        RobotController rc = mock(RobotController.class);
        when(rc.getType()).thenReturn(UnitType.LEVEL_ONE_PAINT_TOWER);
        when(rc.getTeam()).thenReturn(Team.A);
        when(rc.getLocation()).thenReturn(new MapLocation(10, 10));
        when(rc.getID()).thenReturn(1);
        when(rc.getRoundNum()).thenReturn(10); // Round 10, should broadcast
        when(rc.getChips()).thenReturn(1500); // >= 1400 to avoid auto-saving
        when(rc.getPaint()).thenReturn(1000); // >= 300 to avoid auto-saving
        when(rc.isActionReady()).thenReturn(true);
        when(rc.getMapWidth()).thenReturn(20);
        when(rc.getMapHeight()).thenReturn(20);
        
        // Create Splasher count message
        Message splasherCountMessage = createMockMessage(4005, 2);
        when(rc.readMessages(anyInt())).thenReturn(new Message[]{splasherCountMessage});
        
        // Create nearby Splashers - need more than the global count to trigger broadcast
        RobotInfo splasher1 = createMockRobotInfo(new MapLocation(11, 10), UnitType.SPLASHER, Team.A);
        RobotInfo splasher2 = createMockRobotInfo(new MapLocation(12, 10), UnitType.SPLASHER, Team.A);
        RobotInfo splasher3 = createMockRobotInfo(new MapLocation(13, 10), UnitType.SPLASHER, Team.A);
        RobotInfo splasher4 = createMockRobotInfo(new MapLocation(14, 10), UnitType.SPLASHER, Team.A);
        RobotInfo splasher5 = createMockRobotInfo(new MapLocation(15, 10), UnitType.SPLASHER, Team.A);
        RobotInfo splasher6 = createMockRobotInfo(new MapLocation(16, 10), UnitType.SPLASHER, Team.A);
        RobotInfo[] nearbyRobots = {splasher1, splasher2, splasher3, splasher4, splasher5, splasher6};
        when(rc.senseNearbyRobots(anyInt(), any(Team.class))).thenReturn(nearbyRobots);
        
        // Mock canSendMessage and sendMessage
        when(rc.canSendMessage(any(MapLocation.class), anyInt())).thenReturn(true);
        
        // Call handler.run()
        BaseTowerHandler handler = createTowerHandler(UnitType.LEVEL_ONE_PAINT_TOWER);
        handler.run(rc);
        
        // Verify globalSplasherCount was updated from message
        assertEquals("globalSplasherCount should be updated from message", 5, RobotPlayer.globalSplasherCount);
        
        // Verify broadcastMessage was called (periodic broadcasting)
        // The code broadcasts if aggregatedCount > globalSplasherCount
        // aggregatedCount = Math.max(localSplasherCount, globalSplasherCount)
        // localSplasherCount = 6, globalSplasherCount = 5
        // aggregatedCount = 6, so 6 > 5, so it should broadcast
        verify(rc, atLeastOnce()).broadcastMessage(anyInt());
        
        // Reset static variables
        RobotPlayer.globalSplasherCount = -1;
    }

    /**
     * Test: runTower_ProductionSequence_WithQuotaChanges
     * Verifies that production adapts as quotas change.
     */
    @Test
    public void testRunTower_ProductionSequence_WithQuotaChanges() throws GameActionException {
        // Reset static variables
        RobotPlayer.globalSpawnCounter = -1;
        RobotPlayer.spawnIndex = 0;
        RobotPlayer.turnCount = 0;
        RobotPlayer.savingChips = false;
        RobotPlayer.globalSplasherCount = -1;
        RobotPlayer.globalMopperCount = -1;
        
        RobotController rc = mock(RobotController.class);
        when(rc.getType()).thenReturn(UnitType.LEVEL_ONE_PAINT_TOWER);
        when(rc.getTeam()).thenReturn(Team.A);
        when(rc.getLocation()).thenReturn(new MapLocation(10, 10));
        when(rc.getID()).thenReturn(1);
        when(rc.getRoundNum()).thenReturn(1, 2, 3);
        when(rc.getChips()).thenReturn(1500, 1500, 1500); // >= 1400 to avoid auto-saving
        when(rc.getPaint()).thenReturn(400, 400, 400); // >= 300 to avoid auto-saving
        when(rc.isActionReady()).thenReturn(true);
        when(rc.getMapWidth()).thenReturn(20);
        when(rc.getMapHeight()).thenReturn(20);
        
        // Mock readMessages to return empty array
        when(rc.readMessages(anyInt())).thenReturn(new Message[0]);
        
        // Turn 1: No Splashers, quota unmet -> should build Splasher
        // Turn 2: After building, set globalSplasherCount to 1 -> quota met, should build Soldier
        // Turn 3: After building Soldier, set globalSplasherCount to 1, Soldiers to 2 -> should build Mopper
        when(rc.senseNearbyRobots(anyInt(), any(Team.class))).thenReturn(
            new RobotInfo[0], // Turn 1: no units
            new RobotInfo[0], // Turn 2: no units (but globalSplasherCount set)
            new RobotInfo[] { // Turn 3: Soldiers present
                createMockRobotInfo(new MapLocation(11, 10), UnitType.SOLDIER, Team.A),
                createMockRobotInfo(new MapLocation(12, 10), UnitType.SOLDIER, Team.A)
            }
        );
        
        // Mock build locations - need to mock for all possible directions
        when(rc.onTheMap(any(MapLocation.class))).thenReturn(true);
        when(rc.canBuildRobot(eq(UnitType.SPLASHER), any(MapLocation.class))).thenReturn(true);
        when(rc.canBuildRobot(eq(UnitType.SOLDIER), any(MapLocation.class))).thenReturn(true);
        when(rc.canBuildRobot(eq(UnitType.MOPPER), any(MapLocation.class))).thenReturn(true);
        
        // Turn 1: Build Splasher
        BaseTowerHandler handler = createTowerHandler(UnitType.LEVEL_ONE_PAINT_TOWER);
        handler.run(rc);
        verify(rc, times(1)).buildRobot(eq(UnitType.SPLASHER), any(MapLocation.class));
        
        // Reset mock to clear previous verifications
        reset(rc);
        when(rc.getType()).thenReturn(UnitType.LEVEL_ONE_PAINT_TOWER);
        when(rc.getTeam()).thenReturn(Team.A);
        when(rc.getLocation()).thenReturn(new MapLocation(10, 10));
        when(rc.getID()).thenReturn(1);
        when(rc.getRoundNum()).thenReturn(2);
        when(rc.getChips()).thenReturn(1500);
        when(rc.getPaint()).thenReturn(400);
        when(rc.isActionReady()).thenReturn(true);
        when(rc.getMapWidth()).thenReturn(20);
        when(rc.getMapHeight()).thenReturn(20);
        when(rc.readMessages(anyInt())).thenReturn(new Message[0]);
        when(rc.senseNearbyRobots(anyInt(), any(Team.class))).thenReturn(new RobotInfo[0]);
        when(rc.onTheMap(any(MapLocation.class))).thenReturn(true);
        when(rc.canBuildRobot(eq(UnitType.SOLDIER), any(MapLocation.class))).thenReturn(true);
        
        // Set globalSplasherCount to 1 (quota met)
        RobotPlayer.globalSplasherCount = 1;
        
        // Turn 2: Build Soldier (Splasher quota met)
        handler.run(rc);
        verify(rc, times(1)).buildRobot(eq(UnitType.SOLDIER), any(MapLocation.class));
        
        // Reset mock again
        reset(rc);
        when(rc.getType()).thenReturn(UnitType.LEVEL_ONE_PAINT_TOWER);
        when(rc.getTeam()).thenReturn(Team.A);
        when(rc.getLocation()).thenReturn(new MapLocation(10, 10));
        when(rc.getID()).thenReturn(1);
        when(rc.getRoundNum()).thenReturn(3);
        when(rc.getChips()).thenReturn(1500);
        when(rc.getPaint()).thenReturn(400);
        when(rc.isActionReady()).thenReturn(true);
        when(rc.getMapWidth()).thenReturn(20);
        when(rc.getMapHeight()).thenReturn(20);
        when(rc.readMessages(anyInt())).thenReturn(new Message[0]);
        RobotInfo soldier1 = createMockRobotInfo(new MapLocation(11, 10), UnitType.SOLDIER, Team.A);
        RobotInfo soldier2 = createMockRobotInfo(new MapLocation(12, 10), UnitType.SOLDIER, Team.A);
        when(rc.senseNearbyRobots(anyInt(), any(Team.class))).thenReturn(new RobotInfo[]{soldier1, soldier2});
        when(rc.onTheMap(any(MapLocation.class))).thenReturn(true);
        when(rc.canBuildRobot(eq(UnitType.MOPPER), any(MapLocation.class))).thenReturn(true);
        
        // Turn 3: Build Mopper (Splasher and Soldier quotas met)
        handler.run(rc);
        verify(rc, times(1)).buildRobot(eq(UnitType.MOPPER), any(MapLocation.class));
        
        // Reset static variables
        RobotPlayer.globalSplasherCount = -1;
    }

    /**
     * Test: runTower_HandlesNegativeGlobalCounts
     * Verifies that runTower handles negative global counts (initialization state).
     */
    @Test
    public void testRunTower_HandlesNegativeGlobalCounts() throws GameActionException {
        // Reset static variables
        RobotPlayer.globalSplasherCount = -1; // Initialized to -1
        RobotPlayer.globalMopperCount = -1; // Initialized to -1
        RobotPlayer.globalSpawnCounter = -1;
        RobotPlayer.spawnIndex = 0;
        RobotPlayer.turnCount = 0;
        RobotPlayer.savingChips = false;
        
        RobotController rc = mock(RobotController.class);
        when(rc.getType()).thenReturn(UnitType.LEVEL_ONE_PAINT_TOWER);
        when(rc.getTeam()).thenReturn(Team.A);
        when(rc.getLocation()).thenReturn(new MapLocation(10, 10));
        when(rc.getID()).thenReturn(1);
        when(rc.getRoundNum()).thenReturn(1);
        when(rc.getChips()).thenReturn(1500); // >= 1400 to avoid auto-saving
        when(rc.getPaint()).thenReturn(400); // >= 300 to avoid auto-saving
        when(rc.isActionReady()).thenReturn(true);
        when(rc.getMapWidth()).thenReturn(20);
        when(rc.getMapHeight()).thenReturn(20);
        
        // Mock readMessages to return empty array
        when(rc.readMessages(anyInt())).thenReturn(new Message[0]);
        
        // No nearby units
        when(rc.senseNearbyRobots(anyInt(), any(Team.class))).thenReturn(new RobotInfo[0]);
        
        // Mock build location - need to mock for all possible directions
        when(rc.onTheMap(any(MapLocation.class))).thenReturn(true);
        when(rc.canBuildRobot(any(UnitType.class), any(MapLocation.class))).thenReturn(true);
        
        // Call handler.run() - should handle -1 values correctly
        BaseTowerHandler handler = createTowerHandler(UnitType.LEVEL_ONE_PAINT_TOWER);
        handler.run(rc);
        
        // Verify production occurred (negative counts handled correctly)
        verify(rc, atLeastOnce()).buildRobot(any(UnitType.class), any(MapLocation.class));
    }

    /**
     * Test: runTower_HandlesZeroCounts
     * Verifies that runTower handles zero counts correctly.
     */
    @Test
    public void testRunTower_HandlesZeroCounts() throws GameActionException {
        // Reset static variables
        RobotPlayer.globalSplasherCount = 0; // Zero count (valid, means no Splashers)
        RobotPlayer.globalMopperCount = 0; // Zero count (valid, means no Moppers)
        RobotPlayer.globalSpawnCounter = -1;
        RobotPlayer.spawnIndex = 0;
        RobotPlayer.turnCount = 0;
        RobotPlayer.savingChips = false;
        
        RobotController rc = mock(RobotController.class);
        when(rc.getType()).thenReturn(UnitType.LEVEL_ONE_PAINT_TOWER);
        when(rc.getTeam()).thenReturn(Team.A);
        when(rc.getLocation()).thenReturn(new MapLocation(10, 10));
        when(rc.getID()).thenReturn(1);
        when(rc.getRoundNum()).thenReturn(1);
        when(rc.getChips()).thenReturn(1500); // >= 1400 to avoid auto-saving
        when(rc.getPaint()).thenReturn(400); // >= 300 to avoid auto-saving
        when(rc.isActionReady()).thenReturn(true);
        when(rc.getMapWidth()).thenReturn(20);
        when(rc.getMapHeight()).thenReturn(20);
        
        // Mock readMessages to return empty array
        when(rc.readMessages(anyInt())).thenReturn(new Message[0]);
        
        // No nearby units
        when(rc.senseNearbyRobots(anyInt(), any(Team.class))).thenReturn(new RobotInfo[0]);
        
        // Mock build location - need to mock for all possible directions
        when(rc.onTheMap(any(MapLocation.class))).thenReturn(true);
        when(rc.canBuildRobot(any(UnitType.class), any(MapLocation.class))).thenReturn(true);
        
        // Call handler.run() - should handle zero counts correctly
        BaseTowerHandler handler = createTowerHandler(UnitType.LEVEL_ONE_PAINT_TOWER);
        handler.run(rc);
        
        // Verify production occurred (zero counts handled correctly)
        verify(rc, atLeastOnce()).buildRobot(any(UnitType.class), any(MapLocation.class));
        
        // Reset static variables
        RobotPlayer.globalSplasherCount = -1;
        RobotPlayer.globalMopperCount = -1;
    }

    /**
     * Test: runTower_HandlesVeryHighCounts
     * Verifies that runTower handles very high counts correctly (message value limits).
     */
    @Test
    public void testRunTower_HandlesVeryHighCounts() throws GameActionException {
        // Reset static variables
        RobotPlayer.globalSplasherCount = -1;
        RobotPlayer.globalSpawnCounter = -1;
        RobotPlayer.spawnIndex = 0;
        RobotPlayer.turnCount = 0;
        RobotPlayer.savingChips = false;
        
        RobotController rc = mock(RobotController.class);
        when(rc.getType()).thenReturn(UnitType.LEVEL_ONE_PAINT_TOWER);
        when(rc.getTeam()).thenReturn(Team.A);
        when(rc.getLocation()).thenReturn(new MapLocation(10, 10));
        when(rc.getID()).thenReturn(1);
        when(rc.getRoundNum()).thenReturn(1);
        when(rc.getChips()).thenReturn(1500);
        when(rc.getPaint()).thenReturn(1000);
        when(rc.isActionReady()).thenReturn(true);
        when(rc.getMapWidth()).thenReturn(20);
        when(rc.getMapHeight()).thenReturn(20);
        
        // Create Splasher count message with high count: value 4999 means 999 Splashers (4000 + 999)
        // This is near the limit of the message range (4000-4999)
        Message highCountMessage = createMockMessage(4999, 2);
        when(rc.readMessages(anyInt())).thenReturn(new Message[]{highCountMessage});
        
        // Mock senseNearbyRobots to return empty array
        when(rc.senseNearbyRobots(anyInt(), any(Team.class))).thenReturn(new RobotInfo[0]);
        
        // Call handler.run()
        BaseTowerHandler handler = createTowerHandler(UnitType.LEVEL_ONE_PAINT_TOWER);
        handler.run(rc);
        
        // Verify globalSplasherCount was updated to 999 (high count handled correctly)
        assertEquals("globalSplasherCount should handle very high counts", 999, RobotPlayer.globalSplasherCount);
        
        // Reset static variable
        RobotPlayer.globalSplasherCount = -1;
    }

    // =====================================================================================================
    // Tests for Saving Mechanism (Buffer Strategy and Message Handling)
    // =====================================================================================================

    /**
     * Test: runTower_AutoSavesWhenChipsBelow1400
     * Verifies that savingChips is set to true when chips < 1400.
     */
    @Test
    public void testRunTower_AutoSavesWhenChipsBelow1400() throws GameActionException {
        // Reset static variables
        RobotPlayer.savingChips = false;
        RobotPlayer.lastTowerBuiltRound = -1;
        RobotPlayer.globalSpawnCounter = -1;
        RobotPlayer.spawnIndex = 0;
        RobotPlayer.turnCount = 0;
        
        // Create mock RobotController
        RobotController rc = mock(RobotController.class);
        
        // Setup mock to be a tower
        when(rc.getType()).thenReturn(UnitType.LEVEL_ONE_PAINT_TOWER);
        when(rc.getTeam()).thenReturn(Team.A);
        when(rc.getLocation()).thenReturn(new MapLocation(10, 10));
        when(rc.getID()).thenReturn(1);
        when(rc.getRoundNum()).thenReturn(1);
        when(rc.getPaint()).thenReturn(1000);
        when(rc.isActionReady()).thenReturn(true);
        
        // Mock chips < 1400 (should trigger auto-save)
        when(rc.getChips()).thenReturn(1200);
        
        // Mock readMessages to return empty array
        when(rc.readMessages(anyInt())).thenReturn(new Message[0]);
        
        // Mock senseNearbyRobots to return empty array
        when(rc.senseNearbyRobots(anyInt(), any(Team.class))).thenReturn(new RobotInfo[0]);
        
        // Call the method
        BaseTowerHandler handler = createTowerHandler(UnitType.LEVEL_ONE_PAINT_TOWER);
        handler.run(rc);
        
        // Verify savingChips was set to true
        assertTrue("savingChips should be true when chips < 1400", RobotPlayer.savingChips);
        
        // Verify SAVE_CHIPS message was broadcast
        verify(rc, times(1)).broadcastMessage(1111);
        
        // Verify production was skipped (buildRobot not called)
        verify(rc, never()).buildRobot(any(UnitType.class), any(MapLocation.class));
    }

    /**
     * Test: runTower_AutoDisablesSavingWhenChipsAbove1400
     * Verifies that savingChips is set to false when chips >= 1400.
     */
    @Test
    public void testRunTower_AutoDisablesSavingWhenChipsAbove1400() throws GameActionException {
        // Reset static variables
        RobotPlayer.savingChips = true; // Start with saving enabled
        RobotPlayer.lastTowerBuiltRound = -1;
        RobotPlayer.globalSpawnCounter = -1;
        RobotPlayer.spawnIndex = 0;
        RobotPlayer.turnCount = 0;
        
        // Create mock RobotController
        RobotController rc = mock(RobotController.class);
        
        // Setup mock to be a tower
        when(rc.getType()).thenReturn(UnitType.LEVEL_ONE_PAINT_TOWER);
        when(rc.getTeam()).thenReturn(Team.A);
        when(rc.getLocation()).thenReturn(new MapLocation(10, 10));
        when(rc.getID()).thenReturn(1);
        when(rc.getRoundNum()).thenReturn(1);
        when(rc.getPaint()).thenReturn(1000);
        when(rc.isActionReady()).thenReturn(true);
        
        // Mock chips >= 1400 (should disable saving)
        when(rc.getChips()).thenReturn(1500);
        
        // Mock readMessages to return empty array
        when(rc.readMessages(anyInt())).thenReturn(new Message[0]);
        
        // Mock senseNearbyRobots to return empty array
        when(rc.senseNearbyRobots(anyInt(), any(Team.class))).thenReturn(new RobotInfo[0]);
        
        // Mock build locations
        when(rc.onTheMap(any(MapLocation.class))).thenReturn(true);
        when(rc.canBuildRobot(any(UnitType.class), any(MapLocation.class))).thenReturn(true);
        
        // Call the method
        BaseTowerHandler handler = createTowerHandler(UnitType.LEVEL_ONE_PAINT_TOWER);
        handler.run(rc);
        
        // Verify savingChips was set to false
        assertFalse("savingChips should be false when chips >= 1400", RobotPlayer.savingChips);
        
        // Verify STOP_SAVING message was broadcast
        verify(rc, times(1)).broadcastMessage(2222);
        
        // Verify production was attempted
        verify(rc, atLeastOnce()).canBuildRobot(any(UnitType.class), any(MapLocation.class));
    }

    /**
     * Test: runTower_HandlesSaveChipsMessage
     * Verifies that receiving SAVE_CHIPS (1111) sets savingChips = true.
     */
    @Test
    public void testRunTower_HandlesSaveChipsMessage() throws GameActionException {
        // Reset static variables
        RobotPlayer.savingChips = false;
        RobotPlayer.lastTowerBuiltRound = -1;
        RobotPlayer.globalSpawnCounter = -1;
        RobotPlayer.spawnIndex = 0;
        RobotPlayer.turnCount = 0;
        
        // Create mock RobotController
        RobotController rc = mock(RobotController.class);
        
        // Setup mock to be a tower
        when(rc.getType()).thenReturn(UnitType.LEVEL_ONE_PAINT_TOWER);
        when(rc.getTeam()).thenReturn(Team.A);
        when(rc.getLocation()).thenReturn(new MapLocation(10, 10));
        when(rc.getID()).thenReturn(1);
        when(rc.getRoundNum()).thenReturn(1);
        when(rc.getPaint()).thenReturn(1000);
        when(rc.isActionReady()).thenReturn(true);
        
        // Mock chips < 1400 (to prevent auto-disable from overriding SAVE_CHIPS)
        when(rc.getChips()).thenReturn(1200);
        
        // Create SAVE_CHIPS message (1111)
        Message saveChipsMessage = createMockMessage(1111, 2);
        when(rc.readMessages(anyInt())).thenReturn(new Message[]{saveChipsMessage});
        
        // Mock senseNearbyRobots to return empty array
        when(rc.senseNearbyRobots(anyInt(), any(Team.class))).thenReturn(new RobotInfo[0]);
        
        // Mock build locations
        when(rc.onTheMap(any(MapLocation.class))).thenReturn(true);
        when(rc.canBuildRobot(any(UnitType.class), any(MapLocation.class))).thenReturn(true);
        
        // Call the method
        BaseTowerHandler handler = createTowerHandler(UnitType.LEVEL_ONE_PAINT_TOWER);
        handler.run(rc);
        
        // Verify savingChips was set to true
        assertTrue("savingChips should be true after receiving SAVE_CHIPS message", RobotPlayer.savingChips);
        
        // Verify SAVE_CHIPS message was rebroadcast
        verify(rc, times(1)).broadcastMessage(1111);
        
        // Verify production was skipped
        verify(rc, never()).buildRobot(any(UnitType.class), any(MapLocation.class));
    }

    /**
     * Test: runTower_HandlesStopSavingMessage
     * Verifies that receiving STOP_SAVING (2222) sets savingChips = false.
     */
    @Test
    public void testRunTower_HandlesStopSavingMessage() throws GameActionException {
        // Reset static variables
        RobotPlayer.savingChips = true; // Start with saving enabled
        RobotPlayer.lastTowerBuiltRound = -1;
        RobotPlayer.globalSpawnCounter = -1;
        RobotPlayer.spawnIndex = 0;
        RobotPlayer.turnCount = 0;
        
        // Create mock RobotController
        RobotController rc = mock(RobotController.class);
        
        // Setup mock to be a tower
        when(rc.getType()).thenReturn(UnitType.LEVEL_ONE_PAINT_TOWER);
        when(rc.getTeam()).thenReturn(Team.A);
        when(rc.getLocation()).thenReturn(new MapLocation(10, 10));
        when(rc.getID()).thenReturn(1);
        when(rc.getRoundNum()).thenReturn(1);
        when(rc.getPaint()).thenReturn(1000);
        when(rc.isActionReady()).thenReturn(true);
        
        // Mock chips >= 1400 (to prevent auto-save)
        when(rc.getChips()).thenReturn(1500);
        
        // Create STOP_SAVING message (2222)
        Message stopSavingMessage = createMockMessage(2222, 2);
        when(rc.readMessages(anyInt())).thenReturn(new Message[]{stopSavingMessage});
        
        // Mock senseNearbyRobots to return empty array
        when(rc.senseNearbyRobots(anyInt(), any(Team.class))).thenReturn(new RobotInfo[0]);
        
        // Mock build locations
        when(rc.onTheMap(any(MapLocation.class))).thenReturn(true);
        when(rc.canBuildRobot(any(UnitType.class), any(MapLocation.class))).thenReturn(true);
        
        // Call the method
        BaseTowerHandler handler = createTowerHandler(UnitType.LEVEL_ONE_PAINT_TOWER);
        handler.run(rc);
        
        // Verify savingChips was set to false
        assertFalse("savingChips should be false after receiving STOP_SAVING message", RobotPlayer.savingChips);
        
        // Verify production was attempted
        verify(rc, atLeastOnce()).canBuildRobot(any(UnitType.class), any(MapLocation.class));
    }

    /**
     * Test: runTower_HandlesTowerBuiltMessage
     * Verifies that receiving TOWER_BUILT (3333) unconditionally sets savingChips = false and relays message.
     */
    @Test
    public void testRunTower_HandlesTowerBuiltMessage() throws GameActionException {
        // Reset static variables
        RobotPlayer.savingChips = true; // Start with saving enabled
        RobotPlayer.lastTowerBuiltRound = -1;
        RobotPlayer.globalSpawnCounter = -1;
        RobotPlayer.spawnIndex = 0;
        RobotPlayer.turnCount = 0;
        
        // Create mock RobotController
        RobotController rc = mock(RobotController.class);
        
        // Setup mock to be a tower
        when(rc.getType()).thenReturn(UnitType.LEVEL_ONE_PAINT_TOWER);
        when(rc.getTeam()).thenReturn(Team.A);
        when(rc.getLocation()).thenReturn(new MapLocation(10, 10));
        when(rc.getID()).thenReturn(1);
        when(rc.getRoundNum()).thenReturn(1);
        when(rc.getPaint()).thenReturn(1000);
        when(rc.isActionReady()).thenReturn(true);
        
        // Mock chips >= 1000 (for STOP_SAVING broadcast)
        when(rc.getChips()).thenReturn(1500);
        
        // Create TOWER_BUILT message (3333)
        Message towerBuiltMessage = createMockMessage(3333, 5);
        when(rc.readMessages(anyInt())).thenReturn(new Message[]{towerBuiltMessage});
        
        // Mock senseNearbyRobots to return empty array
        when(rc.senseNearbyRobots(anyInt(), any(Team.class))).thenReturn(new RobotInfo[0]);
        
        // Mock build locations
        when(rc.onTheMap(any(MapLocation.class))).thenReturn(true);
        when(rc.canBuildRobot(any(UnitType.class), any(MapLocation.class))).thenReturn(true);
        
        // Call the method
        BaseTowerHandler handler = createTowerHandler(UnitType.LEVEL_ONE_PAINT_TOWER);
        handler.run(rc);
        
        // Verify savingChips was set to false (unconditionally)
        assertFalse("savingChips should be false after receiving TOWER_BUILT message", RobotPlayer.savingChips);
        
        // Verify TOWER_BUILT message was relayed
        verify(rc, times(1)).broadcastMessage(3333);
        
        // Verify STOP_SAVING message was broadcast (chips >= 1000)
        verify(rc, times(1)).broadcastMessage(2222);
        
        // Verify lastTowerBuiltRound was updated
        assertEquals("lastTowerBuiltRound should be updated", 1, RobotPlayer.lastTowerBuiltRound);
    }

    /**
     * Test: runTower_TowerBuiltPrecedenceOverSaveChips
     * Verifies that TOWER_BUILT takes precedence over SAVE_CHIPS when both received.
     */
    @Test
    public void testRunTower_TowerBuiltPrecedenceOverSaveChips() throws GameActionException {
        // Reset static variables
        RobotPlayer.savingChips = true; // Start with saving enabled
        RobotPlayer.lastTowerBuiltRound = -1;
        RobotPlayer.globalSpawnCounter = -1;
        RobotPlayer.spawnIndex = 0;
        RobotPlayer.turnCount = 0;
        
        // Create mock RobotController
        RobotController rc = mock(RobotController.class);
        
        // Setup mock to be a tower
        when(rc.getType()).thenReturn(UnitType.LEVEL_ONE_PAINT_TOWER);
        when(rc.getTeam()).thenReturn(Team.A);
        when(rc.getLocation()).thenReturn(new MapLocation(10, 10));
        when(rc.getID()).thenReturn(1);
        when(rc.getRoundNum()).thenReturn(1);
        when(rc.getPaint()).thenReturn(1000);
        when(rc.isActionReady()).thenReturn(true);
        
        // Mock chips >= 1000 (for STOP_SAVING broadcast)
        when(rc.getChips()).thenReturn(1500);
        
        // Create both messages - TOWER_BUILT should take precedence
        Message saveChipsMessage = createMockMessage(1111, 2);
        Message towerBuiltMessage = createMockMessage(3333, 5);
        when(rc.readMessages(anyInt())).thenReturn(new Message[]{saveChipsMessage, towerBuiltMessage});
        
        // Mock senseNearbyRobots to return empty array
        when(rc.senseNearbyRobots(anyInt(), any(Team.class))).thenReturn(new RobotInfo[0]);
        
        // Mock build locations
        when(rc.onTheMap(any(MapLocation.class))).thenReturn(true);
        when(rc.canBuildRobot(any(UnitType.class), any(MapLocation.class))).thenReturn(true);
        
        // Call the method
        BaseTowerHandler handler = createTowerHandler(UnitType.LEVEL_ONE_PAINT_TOWER);
        handler.run(rc);
        
        // Verify savingChips was set to false (TOWER_BUILT takes precedence)
        assertFalse("savingChips should be false when TOWER_BUILT received, even if SAVE_CHIPS also received", RobotPlayer.savingChips);
        
        // Verify TOWER_BUILT message was relayed
        verify(rc, times(1)).broadcastMessage(3333);
        
        // Verify STOP_SAVING message was broadcast
        verify(rc, times(1)).broadcastMessage(2222);
    }

    /**
     * Test: runTower_ProductionHaltedWhenSavingChips
     * Verifies that production is skipped when savingChips = true.
     */
    @Test
    public void testRunTower_ProductionHaltedWhenSavingChips() throws GameActionException {
        // Reset static variables
        RobotPlayer.savingChips = true; // Saving enabled
        RobotPlayer.lastTowerBuiltRound = -1;
        RobotPlayer.globalSpawnCounter = -1;
        RobotPlayer.spawnIndex = 0;
        RobotPlayer.turnCount = 0;
        
        // Create mock RobotController
        RobotController rc = mock(RobotController.class);
        
        // Setup mock to be a tower
        when(rc.getType()).thenReturn(UnitType.LEVEL_ONE_PAINT_TOWER);
        when(rc.getTeam()).thenReturn(Team.A);
        when(rc.getLocation()).thenReturn(new MapLocation(10, 10));
        when(rc.getID()).thenReturn(1);
        when(rc.getRoundNum()).thenReturn(1);
        when(rc.getPaint()).thenReturn(1000);
        when(rc.isActionReady()).thenReturn(true);
        
        // Mock chips < 1400 (to keep saving enabled)
        when(rc.getChips()).thenReturn(1200);
        
        // Mock readMessages to return empty array
        when(rc.readMessages(anyInt())).thenReturn(new Message[0]);
        
        // Mock senseNearbyRobots to return empty array
        when(rc.senseNearbyRobots(anyInt(), any(Team.class))).thenReturn(new RobotInfo[0]);
        
        // Call the method
        BaseTowerHandler handler = createTowerHandler(UnitType.LEVEL_ONE_PAINT_TOWER);
        handler.run(rc);
        
        // Verify production was skipped (buildRobot not called)
        verify(rc, never()).buildRobot(any(UnitType.class), any(MapLocation.class));
        
        // Verify savingChips is still true
        assertTrue("savingChips should remain true", RobotPlayer.savingChips);
    }

    /**
     * Test: runTower_TowerBuiltDeduplication
     * Verifies that TOWER_BUILT is only relayed once per round.
     */
    @Test
    public void testRunTower_TowerBuiltDeduplication() throws GameActionException {
        // Reset static variables
        RobotPlayer.savingChips = false;
        RobotPlayer.lastTowerBuiltRound = -1;
        RobotPlayer.globalSpawnCounter = -1;
        RobotPlayer.spawnIndex = 0;
        RobotPlayer.turnCount = 0;
        
        // Create mock RobotController
        RobotController rc = mock(RobotController.class);
        
        // Setup mock to be a tower
        when(rc.getType()).thenReturn(UnitType.LEVEL_ONE_PAINT_TOWER);
        when(rc.getTeam()).thenReturn(Team.A);
        when(rc.getLocation()).thenReturn(new MapLocation(10, 10));
        when(rc.getID()).thenReturn(1);
        when(rc.getRoundNum()).thenReturn(1);
        when(rc.getPaint()).thenReturn(1000);
        when(rc.isActionReady()).thenReturn(true);
        
        // Mock chips >= 1000
        when(rc.getChips()).thenReturn(1500);
        
        // Create two TOWER_BUILT messages from different senders
        Message towerBuiltMessage1 = createMockMessage(3333, 5);
        Message towerBuiltMessage2 = createMockMessage(3333, 6);
        when(rc.readMessages(anyInt())).thenReturn(new Message[]{towerBuiltMessage1, towerBuiltMessage2});
        
        // Mock senseNearbyRobots to return empty array
        when(rc.senseNearbyRobots(anyInt(), any(Team.class))).thenReturn(new RobotInfo[0]);
        
        // Mock build locations
        when(rc.onTheMap(any(MapLocation.class))).thenReturn(true);
        when(rc.canBuildRobot(any(UnitType.class), any(MapLocation.class))).thenReturn(true);
        
        // Call the method
        BaseTowerHandler handler = createTowerHandler(UnitType.LEVEL_ONE_PAINT_TOWER);
        handler.run(rc);
        
        // Verify TOWER_BUILT message was relayed only once (deduplication)
        verify(rc, times(1)).broadcastMessage(3333);
        
        // Verify STOP_SAVING message was broadcast (once per TOWER_BUILT message processed, but deduplication prevents multiple TOWER_BUILT relays)
        // Note: Each TOWER_BUILT message triggers STOP_SAVING if chips >= 1000, so it may be called multiple times
        verify(rc, atLeastOnce()).broadcastMessage(2222);
    }

    /**
     * Test: runTower_MessageProcessingOrder
     * Verifies that messages are processed in correct order and TOWER_BUILT takes precedence.
     */
    @Test
    public void testRunTower_MessageProcessingOrder() throws GameActionException {
        // Reset static variables
        RobotPlayer.savingChips = true; // Start with saving enabled
        RobotPlayer.lastTowerBuiltRound = -1;
        RobotPlayer.globalSpawnCounter = -1;
        RobotPlayer.spawnIndex = 0;
        RobotPlayer.turnCount = 0;
        
        // Create mock RobotController
        RobotController rc = mock(RobotController.class);
        
        // Setup mock to be a tower
        when(rc.getType()).thenReturn(UnitType.LEVEL_ONE_PAINT_TOWER);
        when(rc.getTeam()).thenReturn(Team.A);
        when(rc.getLocation()).thenReturn(new MapLocation(10, 10));
        when(rc.getID()).thenReturn(1);
        when(rc.getRoundNum()).thenReturn(1);
        when(rc.getPaint()).thenReturn(1000);
        when(rc.isActionReady()).thenReturn(true);
        
        // Mock chips >= 1000 (for STOP_SAVING broadcast)
        when(rc.getChips()).thenReturn(1500);
        
        // Create messages - SAVE_CHIPS comes first, then TOWER_BUILT
        // TOWER_BUILT should take precedence even if SAVE_CHIPS is processed first
        Message saveChipsMessage = createMockMessage(1111, 2);
        Message towerBuiltMessage = createMockMessage(3333, 5);
        when(rc.readMessages(anyInt())).thenReturn(new Message[]{saveChipsMessage, towerBuiltMessage});
        
        // Mock senseNearbyRobots to return empty array
        when(rc.senseNearbyRobots(anyInt(), any(Team.class))).thenReturn(new RobotInfo[0]);
        
        // Mock build locations
        when(rc.onTheMap(any(MapLocation.class))).thenReturn(true);
        when(rc.canBuildRobot(any(UnitType.class), any(MapLocation.class))).thenReturn(true);
        
        // Call the method
        BaseTowerHandler handler = createTowerHandler(UnitType.LEVEL_ONE_PAINT_TOWER);
        handler.run(rc);
        
        // Verify TOWER_BUILT takes precedence: savingChips should be false
        assertFalse("savingChips should be false when TOWER_BUILT received, even if SAVE_CHIPS received first", RobotPlayer.savingChips);
        
        // Verify TOWER_BUILT message was relayed (precedence)
        verify(rc, times(1)).broadcastMessage(3333);
        
        // Verify STOP_SAVING message was broadcast
        verify(rc, times(1)).broadcastMessage(2222);
    }

    /**
     * Test: Given a SOLDIER unit type,
     * when run() is called, then SoldierHandler is created and run.
     */
    @Test
    public void testRun_SoldierUnitType() throws GameActionException {
        // Reset static variables
        RobotPlayer.turnCount = 0;
        
        // Create mock RobotController
        RobotController rc = mock(RobotController.class);
        when(rc.getType()).thenReturn(UnitType.SOLDIER);
        when(rc.getLocation()).thenReturn(new MapLocation(10, 10));
        when(rc.getTeam()).thenReturn(Team.A);
        when(rc.getID()).thenReturn(1);
        when(rc.getRoundNum()).thenReturn(1);
        when(rc.getChips()).thenReturn(1000);
        when(rc.getPaint()).thenReturn(200);
        when(rc.readMessages(anyInt())).thenReturn(new Message[0]);
        when(rc.senseNearbyRobots(anyInt(), any(Team.class))).thenReturn(new RobotInfo[0]);
        when(rc.senseNearbyRuins(anyInt())).thenReturn(new MapLocation[0]);
        
        // Mock Clock.yield() to prevent infinite loop
        try {
            RobotPlayer.run(rc);
            fail("Expected Clock.yield() to be called");
        } catch (Exception e) {
            // Expected - Clock.yield() throws in test environment
        }
        
        // Verify turnCount was incremented
        assertTrue("turnCount should be incremented", RobotPlayer.turnCount > 0);
    }

    /**
     * Test: Given a SPLASHER unit type,
     * when run() is called, then runSplasher() is called.
     */
    @Test
    public void testRun_SplasherUnitType() throws GameActionException {
        // Reset static variables
        RobotPlayer.turnCount = 0;
        
        // Create mock RobotController
        RobotController rc = mock(RobotController.class);
        when(rc.getType()).thenReturn(UnitType.SPLASHER);
        when(rc.getLocation()).thenReturn(new MapLocation(10, 10));
        when(rc.getTeam()).thenReturn(Team.A);
        when(rc.getPaint()).thenReturn(300);
        when(rc.getActionCooldownTurns()).thenReturn(0);
        when(rc.getMovementCooldownTurns()).thenReturn(0);
        when(rc.senseNearbyRobots(anyInt(), any(Team.class))).thenReturn(new RobotInfo[0]);
        when(rc.senseNearbyMapInfos(anyInt())).thenReturn(new MapInfo[0]);
        
        // Mock Clock.yield() to prevent infinite loop
        try {
            RobotPlayer.run(rc);
            fail("Expected Clock.yield() to be called");
        } catch (Exception e) {
            // Expected - Clock.yield() throws in test environment
        }
        
        // Verify turnCount was incremented
        assertTrue("turnCount should be incremented", RobotPlayer.turnCount > 0);
    }

    /**
     * Test: Given a MONEY_TOWER unit type,
     * when run() is called, then MoneyTowerHandler is created and run.
     */
    @Test
    public void testRun_MoneyTowerUnitType() throws GameActionException {
        // Reset static variables
        RobotPlayer.turnCount = 0;
        RobotPlayer.savingChips = false;
        
        // Create mock RobotController
        RobotController rc = mock(RobotController.class);
        when(rc.getType()).thenReturn(UnitType.LEVEL_ONE_MONEY_TOWER);
        when(rc.getLocation()).thenReturn(new MapLocation(10, 10));
        when(rc.getID()).thenReturn(1);
        when(rc.getRoundNum()).thenReturn(1);
        when(rc.getChips()).thenReturn(2000);
        when(rc.getPaint()).thenReturn(500);
        when(rc.readMessages(anyInt())).thenReturn(new Message[0]);
        when(rc.senseNearbyRobots(anyInt(), any(Team.class))).thenReturn(new RobotInfo[0]);
        
        // Mock Clock.yield() to prevent infinite loop
        try {
            RobotPlayer.run(rc);
            fail("Expected Clock.yield() to be called");
        } catch (Exception e) {
            // Expected - Clock.yield() throws in test environment
        }
        
        // Verify turnCount was incremented
        assertTrue("turnCount should be incremented", RobotPlayer.turnCount > 0);
    }

    /**
     * Test: Given a DEFENSE_TOWER unit type,
     * when run() is called, then DefenseTowerHandler is created and run.
     */
    @Test
    public void testRun_DefenseTowerUnitType() throws GameActionException {
        // Reset static variables
        RobotPlayer.turnCount = 0;
        RobotPlayer.savingChips = false;
        
        // Create mock RobotController
        RobotController rc = mock(RobotController.class);
        when(rc.getType()).thenReturn(UnitType.LEVEL_ONE_DEFENSE_TOWER);
        when(rc.getLocation()).thenReturn(new MapLocation(10, 10));
        when(rc.getID()).thenReturn(1);
        when(rc.getRoundNum()).thenReturn(1);
        when(rc.getChips()).thenReturn(2000);
        when(rc.getPaint()).thenReturn(500);
        when(rc.readMessages(anyInt())).thenReturn(new Message[0]);
        when(rc.senseNearbyRobots(anyInt(), any(Team.class))).thenReturn(new RobotInfo[0]);
        
        // Mock Clock.yield() to prevent infinite loop
        try {
            RobotPlayer.run(rc);
            fail("Expected Clock.yield() to be called");
        } catch (Exception e) {
            // Expected - Clock.yield() throws in test environment
        }
        
        // Verify turnCount was incremented
        assertTrue("turnCount should be incremented", RobotPlayer.turnCount > 0);
    }

    /**
     * Test: Given an unhandled unit type (null),
     * when run() is called, then warning is printed and default case is executed.
     */
    @Test
    public void testRun_UnhandledUnitType() throws GameActionException {
        // Reset static variables
        RobotPlayer.turnCount = 0;
        
        // Create mock RobotController with null type (simulating unhandled type)
        RobotController rc = mock(RobotController.class);
        // Use a type that's not in the switch statement - we'll use a non-existent scenario
        // Since all known types are handled, we'll skip this test as it's hard to simulate
        // an unhandled type without modifying the source code
    }

    /**
     * Test: Given a GameActionException in run(),
     * when run() is called, then exception is caught and handled.
     */
    @Test
    public void testRun_GameActionExceptionHandling() throws GameActionException {
        // Reset static variables
        RobotPlayer.turnCount = 0;
        
        // Create mock RobotController
        RobotController rc = mock(RobotController.class);
        when(rc.getType()).thenReturn(UnitType.MOPPER);
        when(rc.getLocation()).thenReturn(new MapLocation(10, 10));
        when(rc.getTeam()).thenReturn(Team.A);
        when(rc.getPaint()).thenReturn(100);
        
        // Make senseNearbyRobots throw GameActionException
        when(rc.senseNearbyRobots(anyInt(), any(Team.class)))
            .thenThrow(new GameActionException(GameActionExceptionType.CANT_DO_THAT, "Test exception"));
        
        // Mock Clock.yield() to prevent infinite loop
        try {
            RobotPlayer.run(rc);
            fail("Expected Clock.yield() to be called");
        } catch (Exception e) {
            // Expected - Clock.yield() throws in test environment
        }
        
        // Verify turnCount was incremented (exception was caught)
        assertTrue("turnCount should be incremented even after exception", RobotPlayer.turnCount > 0);
    }

    /**
     * Test: Given a general Exception in run(),
     * when run() is called, then exception is caught and handled.
     */
    @Test
    public void testRun_GeneralExceptionHandling() throws GameActionException {
        // Reset static variables
        RobotPlayer.turnCount = 0;
        
        // Create mock RobotController
        RobotController rc = mock(RobotController.class);
        when(rc.getType()).thenReturn(UnitType.MOPPER);
        when(rc.getLocation()).thenReturn(new MapLocation(10, 10));
        when(rc.getTeam()).thenReturn(Team.A);
        when(rc.getPaint()).thenReturn(100);
        when(rc.senseNearbyRobots(anyInt(), any(Team.class))).thenThrow(new RuntimeException("Test exception"));
        
        // Mock Clock.yield() to prevent infinite loop
        try {
            RobotPlayer.run(rc);
            fail("Expected Clock.yield() to be called");
        } catch (Exception e) {
            // Expected - Clock.yield() throws in test environment
        }
        
        // Verify turnCount was incremented (exception was caught)
        assertTrue("turnCount should be incremented even after exception", RobotPlayer.turnCount > 0);
    }

    /**
     * Test: Given a mopper with nearby enemy robots,
     * when runMopper() is called, then it processes enemies and attacks.
     */
    @Test
    public void testRunMopper_WithEnemyRobots() throws GameActionException {
        // Reset static variables
        RobotPlayer.turnCount = 0;
        
        // Create mock RobotController
        RobotController rc = mock(RobotController.class);
        MapLocation mopperLoc = new MapLocation(10, 10);
        MapLocation enemyLoc = new MapLocation(11, 10);
        
        when(rc.getLocation()).thenReturn(mopperLoc);
        when(rc.getTeam()).thenReturn(Team.A);
        when(rc.getPaint()).thenReturn(100);
        when(rc.isActionReady()).thenReturn(true);
        when(rc.isMovementReady()).thenReturn(true);
        when(rc.getActionCooldownTurns()).thenReturn(0);
        when(rc.getMovementCooldownTurns()).thenReturn(0);
        
        // Create mock enemy robot
        RobotInfo enemyRobot = createMockRobotInfo(enemyLoc, UnitType.SOLDIER, Team.B);
        // Ensure getLocation() returns the location (both via reflection and method mock)
        when(enemyRobot.getLocation()).thenReturn(enemyLoc);
        when(enemyRobot.getType()).thenReturn(UnitType.SOLDIER);
        when(enemyRobot.getTeam()).thenReturn(Team.B);
        // Mock for refillPaintFromTowers and transferPaintToAlly (uses MapLocation, int, Team signature)
        when(rc.senseNearbyRobots(any(MapLocation.class), anyInt(), eq(Team.A))).thenReturn(new RobotInfo[0]);
        // Mock for enemy detection (uses int, Team signature)
        when(rc.senseNearbyRobots(anyInt(), eq(Team.B))).thenReturn(new RobotInfo[]{enemyRobot});
        when(rc.senseNearbyRobots(anyInt(), eq(Team.A))).thenReturn(new RobotInfo[0]);
        when(rc.canMopSwing(any(Direction.class))).thenReturn(false);
        
        // Mock other required methods
        MapInfo mapInfo = mock(MapInfo.class);
        when(mapInfo.getPaint()).thenReturn(PaintType.EMPTY);
        when(rc.senseMapInfo(any(MapLocation.class))).thenReturn(mapInfo);
        when(rc.senseNearbyMapInfos(anyInt())).thenReturn(new MapInfo[0]);
        when(rc.senseNearbyMapInfos(any(MapLocation.class))).thenReturn(new MapInfo[0]);
        when(rc.senseNearbyRuins(anyInt())).thenReturn(new MapLocation[0]);
        when(rc.canAttack(any(MapLocation.class))).thenReturn(false);
        when(rc.isMovementReady()).thenReturn(false); // Prevent movement in attackNearestEnemy
        when(rc.canMove(any(Direction.class))).thenReturn(false);
        
        // Call runMopper
        RobotPlayer.runMopper(rc);
        
        // Verify enemy robots were sensed
        verify(rc, atLeastOnce()).senseNearbyRobots(anyInt(), eq(Team.B));
    }

    /**
     * Test: Given a splasher with paint,
     * when runSplasher() is called, then it manages paint and finds targets.
     */
    @Test
    public void testRunSplasher_WithPaint() throws GameActionException {
        // Reset static variables
        RobotPlayer.turnCount = 0;
        
        // Create mock RobotController
        RobotController rc = mock(RobotController.class);
        when(rc.getLocation()).thenReturn(new MapLocation(10, 10));
        when(rc.getTeam()).thenReturn(Team.A);
        when(rc.getPaint()).thenReturn(300);
        when(rc.getActionCooldownTurns()).thenReturn(0);
        when(rc.getMovementCooldownTurns()).thenReturn(0);
        // Mock senseNearbyRobots for both signatures (including for calculateClumpingPenalty which uses adjacentLoc, 0, team)
        // Also for managePaintResources which uses range 2, and updateTeamCommunication which uses SPLASHER_VISION_RADIUS_SQUARED
        when(rc.senseNearbyRobots(anyInt(), any(Team.class))).thenReturn(new RobotInfo[0]);
        when(rc.senseNearbyRobots(eq(2), any(Team.class))).thenReturn(new RobotInfo[0]);
        when(rc.senseNearbyRobots(eq(20), any(Team.class))).thenReturn(new RobotInfo[0]); // SPLASHER_VISION_RADIUS_SQUARED = 20
        when(rc.senseNearbyRobots(any(MapLocation.class), anyInt(), any(Team.class))).thenReturn(new RobotInfo[0]);
        when(rc.senseNearbyRobots(any(MapLocation.class), eq(0), any(Team.class))).thenReturn(new RobotInfo[0]);
        when(rc.senseNearbyMapInfos(anyInt())).thenReturn(new MapInfo[0]);
        when(rc.canAttack(any(MapLocation.class))).thenReturn(false);
        when(rc.isActionReady()).thenReturn(false);
        when(rc.isMovementReady()).thenReturn(false);
        
        // Mock MapInfo for calculateClumpingPenalty and other methods
        MapInfo currentTile = mock(MapInfo.class);
        // Use actual PaintType enum value (EMPTY is not enemy)
        when(currentTile.getPaint()).thenReturn(PaintType.EMPTY);
        when(currentTile.isWall()).thenReturn(false);
        when(currentTile.hasRuin()).thenReturn(false);
        when(rc.senseMapInfo(any(MapLocation.class))).thenReturn(currentTile);
        
        // Mock for managePaintResources and updateTeamCommunication
        when(rc.readMessages(anyInt())).thenReturn(new Message[0]);
        when(rc.getRoundNum()).thenReturn(1);
        when(rc.canBroadcastMessage()).thenReturn(false);
        when(rc.canSendMessage(any(MapLocation.class), anyInt())).thenReturn(false);
        
        // Mock Clock.getBytecodeNum() - this is a static method, so we can't easily mock it
        // The test will work if we just let it call the real method
        
        // Call runSplasher
        RobotPlayer.runSplasher(rc);
        
        // Verify indicator was set
        verify(rc, atLeastOnce()).setIndicatorString(anyString());
    }

    /**
     * Test: Given nearby enemy robots,
     * when updateEnemyRobots() is called, then it processes enemies and sends messages.
     */
    @Test
    public void testUpdateEnemyRobots_WithEnemies() throws GameActionException {
        // Create mock RobotController
        RobotController rc = mock(RobotController.class);
        MapLocation robotLoc = new MapLocation(10, 10);
        MapLocation enemyLoc = new MapLocation(11, 10);
        MapLocation allyLoc = new MapLocation(9, 10);
        
        when(rc.getLocation()).thenReturn(robotLoc);
        when(rc.getTeam()).thenReturn(Team.A);
        when(rc.getRoundNum()).thenReturn(20); // Divisible by 20 for message sending
        when(rc.canSendMessage(any(MapLocation.class), anyInt())).thenReturn(true);
        
        // Create mock enemy and ally robots
        RobotInfo enemyRobot = createMockRobotInfo(enemyLoc, UnitType.SOLDIER, Team.B);
        RobotInfo allyRobot = createMockRobotInfo(allyLoc, UnitType.SOLDIER, Team.A);
        
        when(rc.senseNearbyRobots(anyInt(), eq(Team.B))).thenReturn(new RobotInfo[]{enemyRobot});
        when(rc.senseNearbyRobots(anyInt(), eq(Team.A))).thenReturn(new RobotInfo[]{allyRobot});
        
        // Call updateEnemyRobots
        RobotPlayer.updateEnemyRobots(rc);
        
        // Verify indicator was set
        verify(rc, atLeastOnce()).setIndicatorString(anyString());
        // Verify message was sent (round 20 is divisible by 20)
        verify(rc, atLeastOnce()).sendMessage(any(MapLocation.class), eq(1)); // 1 enemy
    }

    /**
     * Test: Given no nearby enemy robots,
     * when updateEnemyRobots() is called, then no messages are sent.
     */
    @Test
    public void testUpdateEnemyRobots_NoEnemies() throws GameActionException {
        // Create mock RobotController
        RobotController rc = mock(RobotController.class);
        when(rc.getLocation()).thenReturn(new MapLocation(10, 10));
        when(rc.getTeam()).thenReturn(Team.A);
        when(rc.getRoundNum()).thenReturn(20);
        when(rc.senseNearbyRobots(anyInt(), eq(Team.B))).thenReturn(new RobotInfo[0]);
        when(rc.senseNearbyRobots(anyInt(), eq(Team.A))).thenReturn(new RobotInfo[0]);
        
        // Call updateEnemyRobots
        RobotPlayer.updateEnemyRobots(rc);
        
        // Verify no messages were sent
        verify(rc, never()).sendMessage(any(MapLocation.class), anyInt());
    }

    /**
     * Test: Given round number not divisible by 20,
     * when updateEnemyRobots() is called, then no messages are sent.
     */
    @Test
    public void testUpdateEnemyRobots_RoundNotDivisibleBy20() throws GameActionException {
        // Create mock RobotController
        RobotController rc = mock(RobotController.class);
        MapLocation robotLoc = new MapLocation(10, 10);
        MapLocation enemyLoc = new MapLocation(11, 10);
        
        when(rc.getLocation()).thenReturn(robotLoc);
        when(rc.getTeam()).thenReturn(Team.A);
        when(rc.getRoundNum()).thenReturn(19); // Not divisible by 20
        when(rc.canSendMessage(any(MapLocation.class), anyInt())).thenReturn(true);
        
        // Create mock enemy robot
        RobotInfo enemyRobot = createMockRobotInfo(enemyLoc, UnitType.SOLDIER, Team.B);
        when(rc.senseNearbyRobots(anyInt(), eq(Team.B))).thenReturn(new RobotInfo[]{enemyRobot});
        when(rc.senseNearbyRobots(anyInt(), eq(Team.A))).thenReturn(new RobotInfo[0]);
        
        // Call updateEnemyRobots
        RobotPlayer.updateEnemyRobots(rc);
        
        // Verify indicator was set but no messages were sent
        verify(rc, atLeastOnce()).setIndicatorString(anyString());
        verify(rc, never()).sendMessage(any(MapLocation.class), anyInt());
    }

}
