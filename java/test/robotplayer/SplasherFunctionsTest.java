package robotplayer;

import static org.junit.Assert.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import org.junit.Test;
import org.junit.Before;

import battlecode.common.*;

/**
 * Test file for Splasher targeting logic acceptance tests.
 * Tests verify that the Splasher prioritizes enemy paint override within r²=2,
 * with proper tiebreaker handling for SRP proximity and empty tile maximization.
 */
public class SplasherFunctionsTest {

    @Before
    public void setUp() {
        // Reset any static variables if needed
    }

    /**
     * Helper method to create a mock MapInfo with paint type.
     * Similar to SoldierFunctionsTest pattern.
     */
    private MapInfo createMockMapInfo(MapLocation location, PaintType paint) {
        MapInfo mapInfo = mock(MapInfo.class);
        when(mapInfo.getMapLocation()).thenReturn(location);
        when(mapInfo.getPaint()).thenReturn(paint);
        return mapInfo;
    }

    /**
     * Acceptance Test #1: Prioritization of Enemy Override Count (R2 Core Logic)
     * 
     * Verifies that the system selects the target location that yields the greatest
     * enemy paint disruption, prioritizing this count over all other factors.
     * 
     * Given: Two viable attack locations:
     * - Location L_A: Achieves 4 enemy paint overrides in r²=2
     * - Location L_B: Achieves 2 enemy paint overrides in r²=2, but maximizes overall coverage
     * When: The Splasher's targeting logic executes the local scan
     * Then: Location L_A is selected as the primary target
     */
    @Test
    public void testFindBestAttackTarget_PrioritizesEnemyOverrideCount() throws GameActionException {
        // Create mock RobotController
        RobotController rc = mock(RobotController.class);
        
        // Mock Splasher location and basic state
        MapLocation splasherLoc = new MapLocation(10, 10);
        when(rc.getLocation()).thenReturn(splasherLoc);
        when(rc.isActionReady()).thenReturn(true);
        when(rc.getPaint()).thenReturn(100); // >= 50 for attack cost
        when(rc.getTeam()).thenReturn(Team.A);
        
        // Create two candidate attack locations within micro range (r²=8)
        MapLocation L_A = new MapLocation(12, 10); // distance r²=4 from Splasher
        MapLocation L_B = new MapLocation(11, 11);  // distance r²=2 from Splasher
        
        // CRITICAL: Mock getAllLocationsWithinRadiusSquared to return candidate locations
        MapLocation[] candidateLocations = {L_A, L_B};
        when(rc.getAllLocationsWithinRadiusSquared(eq(splasherLoc), eq(8))).thenReturn(candidateLocations);
        
        // Mock canAttack to return true for both locations
        when(rc.canAttack(L_A)).thenReturn(true);
        when(rc.canAttack(L_B)).thenReturn(true);
        
        // Mock senseNearbyMapInfos for L_A with r²=2: 4 enemy-painted tiles
        MapInfo[] tiles_L_A_r2 = {
            createMockMapInfo(new MapLocation(12, 10), PaintType.ENEMY_PRIMARY),
            createMockMapInfo(new MapLocation(12, 9), PaintType.ENEMY_SECONDARY),
            createMockMapInfo(new MapLocation(11, 10), PaintType.ENEMY_PRIMARY),
            createMockMapInfo(new MapLocation(13, 10), PaintType.ENEMY_SECONDARY)
        };
        when(rc.senseNearbyMapInfos(eq(L_A), eq(2))).thenReturn(tiles_L_A_r2);
        
        // Mock senseNearbyMapInfos for L_A with r²=4: some empty tiles (needed when L_A is selected)
        MapInfo[] tiles_L_A_r4 = new MapInfo[10];
        for (int i = 0; i < 10; i++) {
            tiles_L_A_r4[i] = createMockMapInfo(new MapLocation(12 + i % 4, 10 + i / 4), PaintType.EMPTY);
        }
        when(rc.senseNearbyMapInfos(eq(L_A), eq(4))).thenReturn(tiles_L_A_r4);
        
        // Mock senseNearbyMapInfos for L_B with r²=2: 2 enemy-painted tiles
        MapInfo[] tiles_L_B_r2 = {
            createMockMapInfo(new MapLocation(11, 11), PaintType.ENEMY_PRIMARY),
            createMockMapInfo(new MapLocation(10, 11), PaintType.ENEMY_SECONDARY)
        };
        when(rc.senseNearbyMapInfos(eq(L_B), eq(2))).thenReturn(tiles_L_B_r2);
        
        // Mock senseNearbyMapInfos for L_B with r²=4: 20 tiles total (to show it maximizes coverage)
        MapInfo[] tiles_L_B_r4 = new MapInfo[20];
        for (int i = 0; i < 20; i++) {
            tiles_L_B_r4[i] = createMockMapInfo(new MapLocation(11 + i % 5, 11 + i / 5), PaintType.EMPTY);
        }
        when(rc.senseNearbyMapInfos(eq(L_B), eq(4))).thenReturn(tiles_L_B_r4);
        
        // Call the method
        MapLocation result = SplasherFunctions.findBestAttackTarget(rc);
        
        // Verify L_A is selected (has 4 enemy paint overrides vs L_B's 2)
        assertEquals("Should select L_A with 4 enemy paint overrides over L_B with 2", L_A, result);
        
        // Verify getAllLocationsWithinRadiusSquared was called
        verify(rc, atLeastOnce()).getAllLocationsWithinRadiusSquared(eq(splasherLoc), eq(8));
    }

    /**
     * Acceptance Test #2: Tiebreaker - Secondary Priority (Maximizing General Spread R9)
     * 
     * Verifies that if the core priority (R2) results in a tie, the Splasher utilizes
     * the next established tiebreaker: maximizing the overall paint spread across empty tiles.
     * 
     * Given: Two viable attack locations where r²=2 enemy paint override count is equal:
     * - Location L_A: Achieves 3 enemy paint overrides and affects 15 empty tiles in r²=4
     * - Location L_B: Achieves 3 enemy paint overrides and affects 5 empty tiles in r²=4
     * When: The Splasher's targeting logic executes the local scan
     * Then: Location L_A is selected (maximizes empty tile coverage)
     */
    @Test
    public void testFindBestAttackTarget_TiebreakerMaximizesEmptyTiles() throws GameActionException {
        // Create mock RobotController
        RobotController rc = mock(RobotController.class);
        
        // Mock Splasher location and basic state
        MapLocation splasherLoc = new MapLocation(10, 10);
        when(rc.getLocation()).thenReturn(splasherLoc);
        when(rc.isActionReady()).thenReturn(true);
        when(rc.getPaint()).thenReturn(100);
        when(rc.getTeam()).thenReturn(Team.A);
        
        // Create two candidate locations with equal enemy paint override (3 each)
        MapLocation L_A = new MapLocation(12, 10);
        MapLocation L_B = new MapLocation(11, 11);
        
        // Mock getAllLocationsWithinRadiusSquared to return both locations
        MapLocation[] candidateLocations = {L_A, L_B};
        when(rc.getAllLocationsWithinRadiusSquared(eq(splasherLoc), eq(8))).thenReturn(candidateLocations);
        
        // Mock canAttack for both locations
        when(rc.canAttack(L_A)).thenReturn(true);
        when(rc.canAttack(L_B)).thenReturn(true);
        
        // Both locations return 3 enemy-painted tiles in r²=2
        MapInfo[] tiles_L_A_r2 = {
            createMockMapInfo(new MapLocation(12, 10), PaintType.ENEMY_PRIMARY),
            createMockMapInfo(new MapLocation(12, 9), PaintType.ENEMY_SECONDARY),
            createMockMapInfo(new MapLocation(11, 10), PaintType.ENEMY_PRIMARY)
        };
        when(rc.senseNearbyMapInfos(eq(L_A), eq(2))).thenReturn(tiles_L_A_r2);
        
        MapInfo[] tiles_L_B_r2 = {
            createMockMapInfo(new MapLocation(11, 11), PaintType.ENEMY_PRIMARY),
            createMockMapInfo(new MapLocation(10, 11), PaintType.ENEMY_SECONDARY),
            createMockMapInfo(new MapLocation(11, 10), PaintType.ENEMY_PRIMARY)
        };
        when(rc.senseNearbyMapInfos(eq(L_B), eq(2))).thenReturn(tiles_L_B_r2);
        
        // L_A returns 15 empty/neutral tiles in r²=4
        MapInfo[] tiles_L_A_r4 = new MapInfo[15];
        for (int i = 0; i < 15; i++) {
            tiles_L_A_r4[i] = createMockMapInfo(new MapLocation(12 + i % 5, 10 + i / 5), PaintType.EMPTY);
        }
        when(rc.senseNearbyMapInfos(eq(L_A), eq(4))).thenReturn(tiles_L_A_r4);
        
        // L_B returns 5 empty/neutral tiles in r²=4
        MapInfo[] tiles_L_B_r4 = new MapInfo[5];
        for (int i = 0; i < 5; i++) {
            tiles_L_B_r4[i] = createMockMapInfo(new MapLocation(11 + i % 3, 11 + i / 3), PaintType.EMPTY);
        }
        when(rc.senseNearbyMapInfos(eq(L_B), eq(4))).thenReturn(tiles_L_B_r4);
        
        // Ensure no SRP information is available (no SRP centers detected)
        // This is implicit - we don't provide any SRP locations
        
        // Call the method (without SRP parameter, should use null)
        MapLocation result = SplasherFunctions.findBestAttackTarget(rc);
        
        // Verify L_A is selected (maximizes empty tile coverage when enemy counts are tied)
        assertEquals("Should select L_A with 15 empty tiles over L_B with 5 when enemy paint counts are equal", 
                     L_A, result);
    }

    /**
     * Acceptance Test #3: Tiebreaker - Highest Strategic Priority (SRP Proximity R1)
     * 
     * Verifies that in the case of a tie based purely on paint dynamics, proximity to
     * a known high-value disruption target (Enemy SRP) is used as the ultimate tiebreaker.
     * 
     * Given: Two candidate locations with identical paint metrics:
     * - Location L_A: 3 enemy paint in r²=2, 10 empty tiles in r²=4, 4 units from Enemy SRP
     * - Location L_B: 3 enemy paint in r²=2, 10 empty tiles in r²=4, 10 units from Enemy SRP
     * When: The Splasher's targeting logic executes with SRP information
     * Then: Location L_A is selected (closer to Enemy SRP)
     * 
     * NOTE: This test requires the overloaded method signature:
     * findBestAttackTarget(RobotController rc, MapLocation[] enemySRPs)
     * to be implemented in SplasherFunctions. Currently ignored until that method exists.
     */
    @Test
    public void testFindBestAttackTarget_TiebreakerSRPProximity() throws GameActionException {
        // Create mock RobotController
        RobotController rc = mock(RobotController.class);
        
        // Mock Splasher location and basic state
        MapLocation splasherLoc = new MapLocation(10, 10);
        when(rc.getLocation()).thenReturn(splasherLoc);
        when(rc.isActionReady()).thenReturn(true);
        when(rc.getPaint()).thenReturn(100);
        when(rc.getTeam()).thenReturn(Team.A);
        
        // Create two candidate locations with identical paint metrics
        MapLocation L_A = new MapLocation(12, 10);
        MapLocation L_B = new MapLocation(11, 11);
        
        // Create enemy SRP center at (14, 10)
        MapLocation enemySRP = new MapLocation(14, 10);
        // Distance from L_A: 4 units (r²=16)
        // Distance from L_B: 10 units (r²=100)
        
        // Mock getAllLocationsWithinRadiusSquared to return both locations
        MapLocation[] candidateLocations = {L_A, L_B};
        when(rc.getAllLocationsWithinRadiusSquared(eq(splasherLoc), eq(8))).thenReturn(candidateLocations);
        
        // Mock canAttack for both locations
        when(rc.canAttack(L_A)).thenReturn(true);
        when(rc.canAttack(L_B)).thenReturn(true);
        
        // Both locations return identical paint configurations: 3 enemy-painted tiles in r²=2
        MapInfo[] tiles_r2 = {
            createMockMapInfo(new MapLocation(12, 10), PaintType.ENEMY_PRIMARY),
            createMockMapInfo(new MapLocation(12, 9), PaintType.ENEMY_SECONDARY),
            createMockMapInfo(new MapLocation(11, 10), PaintType.ENEMY_PRIMARY)
        };
        when(rc.senseNearbyMapInfos(eq(L_A), eq(2))).thenReturn(tiles_r2);
        when(rc.senseNearbyMapInfos(eq(L_B), eq(2))).thenReturn(tiles_r2);
        
        // Both locations return 10 empty/neutral tiles in r²=4
        MapInfo[] tiles_r4 = new MapInfo[10];
        for (int i = 0; i < 10; i++) {
            tiles_r4[i] = createMockMapInfo(new MapLocation(12 + i % 4, 10 + i / 4), PaintType.EMPTY);
        }
        when(rc.senseNearbyMapInfos(eq(L_A), eq(4))).thenReturn(tiles_r4);
        when(rc.senseNearbyMapInfos(eq(L_B), eq(4))).thenReturn(tiles_r4);
        
        // Call the method with SRP information provided via parameter
        MapLocation[] enemySRPs = {enemySRP};
        MapLocation result = SplasherFunctions.findBestAttackTarget(rc, enemySRPs);
        
        // Verify L_A is selected (closer to enemy SRP when all paint metrics are tied)
        assertEquals("Should select L_A (4 units from SRP) over L_B (10 units) when paint metrics are identical", 
                     L_A, result);
    }
}

