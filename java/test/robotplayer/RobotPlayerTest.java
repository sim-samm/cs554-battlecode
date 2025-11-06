package robotplayer;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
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
        
        // Mock chips >= 1000 to allow production (auto-save won't trigger)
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
        when(rc.getPaint()).thenReturn(1000);
        when(rc.isActionReady()).thenReturn(true);
        
        // Calculate expected sequence based on location hash = 0 and round numbers
        // Location (0, 0): locationHash = ((0 * 73856093) ^ (0 * 19349663)) % 3 = 0
        // Round 1: baseCounter = 1 * 3 = 3, spawnIndex = (3 + 0) % 3 = 0 → SPLASHER
        // After increment: globalSpawnCounter = 4, spawnIndex = 4 % 3 = 1 → SOLDIER
        // After increment: globalSpawnCounter = 5, spawnIndex = 5 % 3 = 2 → MOPPER
        // Round 2: baseCounter = 2 * 3 = 6, but globalSpawnCounter is already 6, spawnIndex = 6 % 3 = 0 → SPLASHER
        // After increment: globalSpawnCounter = 7, spawnIndex = 7 % 3 = 1 → SOLDIER
        // After increment: globalSpawnCounter = 8, spawnIndex = 8 % 3 = 2 → MOPPER
        
        // Expected sequence: SPLASHER, SOLDIER, MOPPER, SPLASHER, SOLDIER, MOPPER
        UnitType[] expectedSequence = {
            UnitType.SPLASHER,
            UnitType.SOLDIER,
            UnitType.MOPPER,
            UnitType.SPLASHER,
            UnitType.SOLDIER,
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
        
        // Mock chips >= 1000 to allow production (auto-save won't trigger)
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
        
        // First: cannot build SPLASHER (index 0), can build SOLDIER (index 1)
        when(rc.canBuildRobot(eq(UnitType.SPLASHER), any(MapLocation.class))).thenReturn(false);
        when(rc.canBuildRobot(eq(UnitType.SOLDIER), any(MapLocation.class))).thenReturn(true);
        when(rc.canBuildRobot(eq(UnitType.MOPPER), any(MapLocation.class))).thenReturn(false);
        
        // Call runTower - should try SPLASHER first, fail, then try SOLDIER and succeed
        RobotPlayer.runTower(rc);
        
        // Verify it tried SPLASHER (failed) and then SOLDIER (succeeded)
        verify(rc, atLeastOnce()).canBuildRobot(eq(UnitType.SPLASHER), any(MapLocation.class));
        verify(rc, atLeastOnce()).canBuildRobot(eq(UnitType.SOLDIER), any(MapLocation.class));
        verify(rc, times(1)).buildRobot(eq(UnitType.SOLDIER), any(MapLocation.class));
    }

}
