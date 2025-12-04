package robotplayer.tower;

import static org.junit.Assert.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import org.junit.Before;
import org.junit.Test;

import battlecode.common.*;
import robotplayer.common.GameConstants;

/**
 * Test suite for DefenseTowerAttackManager.
 * Tests single-block and AoE attack execution, and attack range.
 */
public class DefenseTowerAttackManagerTest {

    private DefenseTowerAttackManager manager;
    private RobotController rc;
    private MapLocation towerLoc;

    /**
     * Helper method to create a mock RobotInfo with fields set via reflection.
     */
    private RobotInfo createMockRobotInfo(MapLocation location, UnitType type, Team team) {
        RobotInfo robot = mock(RobotInfo.class, withSettings().lenient());
        try {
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

    @Before
    public void setUp() {
        manager = new DefenseTowerAttackManager();
        rc = mock(RobotController.class);
        towerLoc = new MapLocation(10, 10);
        when(rc.getLocation()).thenReturn(towerLoc);
    }

    /**
     * Test: Given action is not ready,
     * when executeSingleBlockAttack() is called, then it returns false.
     */
    @Test
    public void testExecuteSingleBlockAttack_ActionNotReady() throws GameActionException {
        // Given: Action not ready
        when(rc.isActionReady()).thenReturn(false);
        RobotInfo[] enemies = new RobotInfo[0];
        
        // When: executeSingleBlockAttack is called
        boolean result = manager.executeSingleBlockAttack(rc, enemies);
        
        // Then: Returns false
        assertFalse("Should return false when action not ready", result);
        verify(rc, never()).attack(any(MapLocation.class));
    }

    /**
     * Test: Given no enemies,
     * when executeSingleBlockAttack() is called, then it returns false.
     */
    @Test
    public void testExecuteSingleBlockAttack_NoEnemies() throws GameActionException {
        // Given: Action ready but no enemies
        when(rc.isActionReady()).thenReturn(true);
        RobotInfo[] enemies = new RobotInfo[0];
        
        // When: executeSingleBlockAttack is called
        boolean result = manager.executeSingleBlockAttack(rc, enemies);
        
        // Then: Returns false
        assertFalse("Should return false when no enemies", result);
        verify(rc, never()).attack(any(MapLocation.class));
    }

    /**
     * Test: Given valid target and can attack,
     * when executeSingleBlockAttack() is called, then it attacks and returns true.
     */
    @Test
    public void testExecuteSingleBlockAttack_SuccessfulAttack() throws GameActionException {
        // Given: Valid target and can attack
        when(rc.isActionReady()).thenReturn(true);
        MapLocation enemyLoc = new MapLocation(12, 10);
        RobotInfo enemy = createMockRobotInfo(enemyLoc, UnitType.SOLDIER, Team.B);
        RobotInfo[] enemies = {enemy};
        when(rc.canAttack(enemyLoc)).thenReturn(true);
        
        // When: executeSingleBlockAttack is called
        boolean result = manager.executeSingleBlockAttack(rc, enemies);
        
        // Then: Attacks and returns true
        assertTrue("Should return true on successful attack", result);
        verify(rc, times(1)).attack(enemyLoc);
    }

    /**
     * Test: Given target but cannot attack,
     * when executeSingleBlockAttack() is called, then it returns false.
     */
    @Test
    public void testExecuteSingleBlockAttack_CannotAttack() throws GameActionException {
        // Given: Target but cannot attack
        when(rc.isActionReady()).thenReturn(true);
        MapLocation enemyLoc = new MapLocation(12, 10);
        RobotInfo enemy = createMockRobotInfo(enemyLoc, UnitType.SOLDIER, Team.B);
        RobotInfo[] enemies = {enemy};
        when(rc.canAttack(enemyLoc)).thenReturn(false);
        
        // When: executeSingleBlockAttack is called
        boolean result = manager.executeSingleBlockAttack(rc, enemies);
        
        // Then: Returns false
        assertFalse("Should return false when cannot attack", result);
        verify(rc, never()).attack(any(MapLocation.class));
    }

    /**
     * Test: Given action is not ready,
     * when executeAoEAttack() is called, then it returns false.
     */
    @Test
    public void testExecuteAoEAttack_ActionNotReady() throws GameActionException {
        // Given: Action not ready
        when(rc.isActionReady()).thenReturn(false);
        RobotInfo[] enemies = new RobotInfo[0];
        
        // When: executeAoEAttack is called
        boolean result = manager.executeAoEAttack(rc, enemies);
        
        // Then: Returns false
        assertFalse("Should return false when action not ready", result);
        verify(rc, never()).attack(any(MapLocation.class));
    }

    /**
     * Test: Given no enemies,
     * when executeAoEAttack() is called, then it returns false.
     */
    @Test
    public void testExecuteAoEAttack_NoEnemies() throws GameActionException {
        // Given: Action ready but no enemies
        when(rc.isActionReady()).thenReturn(true);
        RobotInfo[] enemies = new RobotInfo[0];
        
        // When: executeAoEAttack is called
        boolean result = manager.executeAoEAttack(rc, enemies);
        
        // Then: Returns false
        assertFalse("Should return false when no enemies", result);
        verify(rc, never()).attack(any(MapLocation.class));
    }

    /**
     * Test: Given enemies and valid AoE center,
     * when executeAoEAttack() is called, then it attacks and returns true.
     */
    @Test
    public void testExecuteAoEAttack_SuccessfulAttack() throws GameActionException {
        // Given: Enemies and valid AoE center
        when(rc.isActionReady()).thenReturn(true);
        MapLocation enemy1Loc = new MapLocation(12, 10);
        MapLocation enemy2Loc = new MapLocation(10, 12);
        RobotInfo enemy1 = createMockRobotInfo(enemy1Loc, UnitType.SOLDIER, Team.B);
        RobotInfo enemy2 = createMockRobotInfo(enemy2Loc, UnitType.SOLDIER, Team.B);
        RobotInfo[] enemies = {enemy1, enemy2};
        
        // AoE center would be at (11, 11) - centroid
        MapLocation aoECenter = new MapLocation(11, 11);
        when(rc.canAttack(aoECenter)).thenReturn(true);
        
        // When: executeAoEAttack is called
        boolean result = manager.executeAoEAttack(rc, enemies);
        
        // Then: Attacks and returns true
        assertTrue("Should return true on successful AoE attack", result);
        verify(rc, times(1)).attack(any(MapLocation.class));
    }

    /**
     * Test: Given enemies but cannot attack AoE center,
     * when executeAoEAttack() is called, then it returns false.
     */
    @Test
    public void testExecuteAoEAttack_CannotAttack() throws GameActionException {
        // Given: Enemies but cannot attack AoE center
        when(rc.isActionReady()).thenReturn(true);
        MapLocation enemyLoc = new MapLocation(12, 10);
        RobotInfo enemy = createMockRobotInfo(enemyLoc, UnitType.SOLDIER, Team.B);
        RobotInfo[] enemies = {enemy};
        when(rc.canAttack(any(MapLocation.class))).thenReturn(false);
        
        // When: executeAoEAttack is called
        boolean result = manager.executeAoEAttack(rc, enemies);
        
        // Then: Returns false
        assertFalse("Should return false when cannot attack", result);
        verify(rc, never()).attack(any(MapLocation.class));
    }

    /**
     * Test: Given RobotController,
     * when getAttackRangeSquared() is called, then it returns DEFENSE_TOWER_ATTACK_RANGE_SQUARED.
     */
    @Test
    public void testGetAttackRangeSquared() {
        // When: getAttackRangeSquared is called
        int result = manager.getAttackRangeSquared(rc);
        
        // Then: Returns correct range squared
        assertEquals("Should return DEFENSE_TOWER_ATTACK_RANGE_SQUARED", 
                     GameConstants.DEFENSE_TOWER_ATTACK_RANGE_SQUARED, result);
    }

    /**
     * Test: Given multiple enemies with optimal AoE center,
     * when executeAoEAttack() is called, then it calculates and attacks optimal center.
     */
    @Test
    public void testExecuteAoEAttack_MultipleEnemies() throws GameActionException {
        // Given: Multiple enemies forming a cluster
        when(rc.isActionReady()).thenReturn(true);
        MapLocation enemy1Loc = new MapLocation(11, 11);
        MapLocation enemy2Loc = new MapLocation(12, 11);
        MapLocation enemy3Loc = new MapLocation(11, 12);
        RobotInfo enemy1 = createMockRobotInfo(enemy1Loc, UnitType.SOLDIER, Team.B);
        RobotInfo enemy2 = createMockRobotInfo(enemy2Loc, UnitType.SOLDIER, Team.B);
        RobotInfo enemy3 = createMockRobotInfo(enemy3Loc, UnitType.SOLDIER, Team.B);
        RobotInfo[] enemies = {enemy1, enemy2, enemy3};
        
        // AoE center would be centroid of cluster
        MapLocation aoECenter = new MapLocation(11, 11);
        when(rc.canAttack(aoECenter)).thenReturn(true);
        
        // When: executeAoEAttack is called
        boolean result = manager.executeAoEAttack(rc, enemies);
        
        // Then: Attacks optimal center
        assertTrue("Should return true on successful AoE attack", result);
        verify(rc, times(1)).attack(any(MapLocation.class));
    }
}

