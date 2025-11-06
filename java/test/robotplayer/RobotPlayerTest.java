package robotplayer;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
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
     * Test that runTower() calls buildRobot() with the correct sequence
     * Expected sequence: SPLASHER, SOLDIER, MOPPER, SPLASHER...
     */
    @Test
    public void testRunTowerSpawnsCorrectSequence() throws GameActionException {
        // Reset static variables
        RobotPlayer.globalSpawnCounter = -1;
        RobotPlayer.spawnIndex = 0;
        RobotPlayer.turnCount = 0;
        RobotPlayer.savingChips = false; // Reset saving state

        // Create mock RobotController
        RobotController rc = mock(RobotController.class);
        
        // Setup mock to be a tower
        when(rc.getType()).thenReturn(UnitType.LEVEL_ONE_PAINT_TOWER);
        when(rc.getTeam()).thenReturn(Team.A);
        
        // Mock location - use (0, 0) to get locationHash = 0 for predictable testing
        MapLocation towerLocation = new MapLocation(0, 0);
        when(rc.getLocation()).thenReturn(towerLocation);
        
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
        when(rc.senseNearbyRobots(anyInt(), any(Team.class))).thenReturn(new RobotInfo[0]);
        
        // Mock other necessary methods
        when(rc.getPaint()).thenReturn(1000); // Paint >= 300, so Splasher prioritization is active
        when(rc.isActionReady()).thenReturn(true);
        when(rc.getMapWidth()).thenReturn(20);
        when(rc.getMapHeight()).thenReturn(20);
        
        // Calculate expected sequence with P3.3 Splasher prioritization
        // With chips >= 400 and paint >= 300, Splashers are prioritized before round-robin
        // Since the test has sufficient resources, Splashers will be built every time
        // Expected sequence: All SPLASHER (due to prioritization when resources allow)
        UnitType[] expectedSequence = {
            UnitType.SPLASHER,
            UnitType.SPLASHER,
            UnitType.SPLASHER,
            UnitType.SPLASHER,
            UnitType.SPLASHER,
            UnitType.SPLASHER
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
            assertEquals("Build " + (i + 1) + " should be " + expectedSequence[i],
                    expectedSequence[i], capturedTypes.get(i));
        }
    }

    /**
     * Test that runTower() tries the next type when canBuildRobot returns false
     */
    @Test
    public void testRunTowerHandlesCannotBuild() throws GameActionException {
        // Reset static variables
        RobotPlayer.globalSpawnCounter = -1;
        RobotPlayer.spawnIndex = 0;
        RobotPlayer.turnCount = 0;
        RobotPlayer.savingChips = false; // Reset saving state

        // Create mock RobotController
        RobotController rc = mock(RobotController.class);
        
        // Setup mock to be a tower
        when(rc.getType()).thenReturn(UnitType.LEVEL_ONE_PAINT_TOWER);
        when(rc.getTeam()).thenReturn(Team.A);
        
        // Mock location
        MapLocation towerLocation = new MapLocation(10, 10);
        when(rc.getLocation()).thenReturn(towerLocation);
        
        // Mock chips >= 1400 to allow production (auto-save won't trigger)
        when(rc.getChips()).thenReturn(1500);
        
        // Mock build locations as valid
        when(rc.onTheMap(any(MapLocation.class))).thenReturn(true);
        
        // Mock readMessages to return empty array
        when(rc.readMessages(anyInt())).thenReturn(new Message[0]);
        
        // Mock senseNearbyRobots to return empty array
        when(rc.senseNearbyRobots(anyInt(), any(Team.class))).thenReturn(new RobotInfo[0]);
        
        // Mock other necessary methods
        when(rc.getPaint()).thenReturn(1000);
        when(rc.isActionReady()).thenReturn(true);
        when(rc.getRoundNum()).thenReturn(1);
        when(rc.getMapWidth()).thenReturn(20);
        when(rc.getMapHeight()).thenReturn(20);
        
        // First: cannot build SPLASHER (index 0), can build SOLDIER (index 1)
        // With prioritization: tries SPLASHER first (priority), fails, then falls back to round-robin
        // Round-robin will also try SPLASHER (spawnIndex 0), fail, then try SOLDIER (spawnIndex 1), succeed
        when(rc.canBuildRobot(eq(UnitType.SPLASHER), any(MapLocation.class))).thenReturn(false);
        when(rc.canBuildRobot(eq(UnitType.SOLDIER), any(MapLocation.class))).thenReturn(true);
        when(rc.canBuildRobot(eq(UnitType.MOPPER), any(MapLocation.class))).thenReturn(false);
        
        // Call runTower - should try SPLASHER first (priority), fail, then fall back to round-robin
        // Round-robin will try SPLASHER, fail, then try SOLDIER and succeed
        RobotPlayer.runTower(rc);
        
        // Verify it tried SPLASHER (failed - from both priority and round-robin) and then SOLDIER (succeeded)
        verify(rc, atLeastOnce()).canBuildRobot(eq(UnitType.SPLASHER), any(MapLocation.class));
        verify(rc, atLeastOnce()).canBuildRobot(eq(UnitType.SOLDIER), any(MapLocation.class));
        verify(rc, times(1)).buildRobot(eq(UnitType.SOLDIER), any(MapLocation.class));
    }

    /**
     * Test that quota-based production allows Mopper production when paint < 300 but >= 100
     * and Mopper quota is unmet (paint saving mechanism exception)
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
        // But chips < 400 to prevent Splasher production
        // Chips >= 300 allows Mopper production
        when(rc.getChips()).thenReturn(1500, 1500, 1500);
        
        // Mock paint < 300 but >= 100 to allow Mopper production when quota unmet
        // Paint < 300 disables Splasher production, but >= 100 allows Mopper if quota unmet
        when(rc.getPaint()).thenReturn(200); // Paint < 300, so no Splasher production
        
        // Mock a valid build location
        when(rc.onTheMap(any(MapLocation.class))).thenReturn(true);
        when(rc.canBuildRobot(any(UnitType.class), any(MapLocation.class))).thenReturn(true);
        
        // Mock readMessages to return empty array
        when(rc.readMessages(anyInt())).thenReturn(new Message[0]);
        
        // Mock senseNearbyRobots to return empty array (no nearby towers, so quota starts at 0)
        when(rc.senseNearbyRobots(anyInt(), any(Team.class))).thenReturn(new RobotInfo[0]);
        
        // Mock other necessary methods
        when(rc.isActionReady()).thenReturn(true);
        when(rc.getMapWidth()).thenReturn(20);
        when(rc.getMapHeight()).thenReturn(20);
        
        // Expected behavior with new quota-based production:
        // Paint < 300 but >= 100, Mopper quota unmet (globalMopperCount = -1, treated as 0 < 3)
        // Chips >= 300, so Mopper production is allowed
        // Result: Mopper should be built (not Splasher, since paint < 300)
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
            assertEquals("Build " + (i + 1) + " should be " + expectedSequence[i] + " (quota-based, paint < 300 allows Mopper if quota unmet)",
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
