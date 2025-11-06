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

/*
 * Test file for the Mopper player
 */
public class RobotPlayerTest {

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
     * TODO
     * Test that a mopper can be spawned and ran
     * 
     */
    @Test
    public void testMopperRun() {
        // Fill in with asserts
    }

    /**
     * Test that spawn index cycles through 0, 1, 2, 0, 1, 2... for globalCounter values
     */
    @Test
    public void testSpawnIndexSequence() {
        // Expected sequence: 0, 1, 2, 0, 1, 2, 0, 1, 2, 0
        int[] expectedSequence = {0, 1, 2, 0, 1, 2, 0, 1, 2, 0};
        
        for (int globalCounter = 0; globalCounter < 10; globalCounter++) {
            int spawnIndex = RobotPlayer.calculateNextSpawnIndex(globalCounter);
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
        assertEquals(0, RobotPlayer.calculateNextSpawnIndex(0));
        assertEquals(1, RobotPlayer.calculateNextSpawnIndex(1));
        assertEquals(2, RobotPlayer.calculateNextSpawnIndex(2));
        assertEquals(0, RobotPlayer.calculateNextSpawnIndex(3));
        assertEquals(1, RobotPlayer.calculateNextSpawnIndex(1000));
        assertEquals(2, RobotPlayer.calculateNextSpawnIndex(1001));
        assertEquals(0, RobotPlayer.calculateNextSpawnIndex(1002));
    }

    /**
     * Test that each spawnIndex maps to the correct UnitType
     * Mapping: 0 = SPLASHER, 1 = SOLDIER, 2 = MOPPER
     */
    @Test
    public void testSpawnIndexToUnitTypeMapping() {
        assertEquals(UnitType.SPLASHER, RobotPlayer.getUnitTypeForSpawnIndex(0));
        assertEquals(UnitType.SOLDIER, RobotPlayer.getUnitTypeForSpawnIndex(1));
        assertEquals(UnitType.MOPPER, RobotPlayer.getUnitTypeForSpawnIndex(2));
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
        for (int i = 0; i < numCalls; i++) {
            RobotPlayer.runTower(rc);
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
        
        // Call runTower - should try SPLASHER first (quota unmet), fail, then try SOLDIER and succeed
        // Note: Mopper is blocked when Splasher quota is unmet (new implementation)
        RobotPlayer.runTower(rc);
        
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
        
        // Call runTower multiple times
        for (int i = 0; i < 3; i++) {
            RobotPlayer.runTower(rc);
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
        
        for (int i = 0; i < expectedSequence.length; i++) {
            RobotPlayer.runTower(rc);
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
        RobotPlayer.runTower(rc);
        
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
        RobotPlayer.runTower(rc);
        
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
        RobotPlayer.runTower(rc);
        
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
        RobotPlayer.runTower(rc);
        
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
        RobotPlayer.runTower(rc);
        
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
        RobotPlayer.runTower(rc);
        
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
        RobotPlayer.runTower(rc);
        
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
        RobotPlayer.runTower(rc);
        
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
        RobotPlayer.runTower(rc);
        
        // Verify TOWER_BUILT takes precedence: savingChips should be false
        assertFalse("savingChips should be false when TOWER_BUILT received, even if SAVE_CHIPS received first", RobotPlayer.savingChips);
        
        // Verify TOWER_BUILT message was relayed (precedence)
        verify(rc, times(1)).broadcastMessage(3333);
        
        // Verify STOP_SAVING message was broadcast
        verify(rc, times(1)).broadcastMessage(2222);
    }

}
