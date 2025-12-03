package robotplayer.tower;

import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

import org.junit.Before;
import org.junit.Test;

import battlecode.common.*;

/**
 * Test suite for DefenseTowerTargetSelector.
 * Tests target selection logic with different enemy types and priorities.
 */
public class DefenseTowerTargetSelectorTest {

    private DefenseTowerTargetSelector selector;
    private RobotController rc;
    private MapLocation towerLoc;

    /**
     * Helper method to create a mock RobotInfo with fields set via reflection.
     */
    private RobotInfo createMockRobotInfo(MapLocation location, UnitType type, Team team, int health) {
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
            
            java.lang.reflect.Field healthField = RobotInfo.class.getDeclaredField("health");
            healthField.setAccessible(true);
            healthField.set(robot, health);
        } catch (Exception e) {
            fail("Could not set RobotInfo fields via reflection: " + e.getMessage());
        }
        return robot;
    }

    @Before
    public void setUp() {
        selector = new DefenseTowerTargetSelector();
        rc = mock(RobotController.class);
        towerLoc = new MapLocation(10, 10);
    }

    /**
     * Test: Given empty enemies array,
     * when selectBestTarget() is called, then it returns null.
     */
    @Test
    public void testSelectBestTarget_EmptyEnemies() {
        // Given: Empty enemies array
        RobotInfo[] enemies = new RobotInfo[0];
        int attackRangeSquared = 16;
        
        // When: selectBestTarget is called
        RobotInfo result = selector.selectBestTarget(rc, enemies, towerLoc, attackRangeSquared);
        
        // Then: Returns null
        assertNull("Should return null for empty enemies", result);
    }

    /**
     * Test: Given enemies with different health,
     * when selectBestTarget() is called, then it selects the lowest health enemy.
     */
    @Test
    public void testSelectBestTarget_LowestHealth() {
        // Given: Enemies with different health
        MapLocation enemy1Loc = new MapLocation(12, 10); // Health: 50, Distance: 4
        MapLocation enemy2Loc = new MapLocation(11, 10); // Health: 100, Distance: 1
        RobotInfo enemy1 = createMockRobotInfo(enemy1Loc, UnitType.SOLDIER, Team.B, 50);
        RobotInfo enemy2 = createMockRobotInfo(enemy2Loc, UnitType.SOLDIER, Team.B, 100);
        RobotInfo[] enemies = {enemy1, enemy2};
        int attackRangeSquared = 16;
        
        // When: selectBestTarget is called
        RobotInfo result = selector.selectBestTarget(rc, enemies, towerLoc, attackRangeSquared);
        
        // Then: Returns lowest health enemy (enemy1 with 50 health)
        assertNotNull("Should return a target", result);
        assertEquals("Should select lowest health enemy", enemy1Loc, result.location);
    }

    /**
     * Test: Given enemies with same health but different distances,
     * when selectBestTarget() is called, then it selects the closest enemy.
     */
    @Test
    public void testSelectBestTarget_ClosestEnemy() {
        // Given: Enemies with same health but different distances
        MapLocation enemy1Loc = new MapLocation(12, 10); // Health: 100, Distance: 4
        MapLocation enemy2Loc = new MapLocation(11, 10); // Health: 100, Distance: 1
        RobotInfo enemy1 = createMockRobotInfo(enemy1Loc, UnitType.SOLDIER, Team.B, 100);
        RobotInfo enemy2 = createMockRobotInfo(enemy2Loc, UnitType.SOLDIER, Team.B, 100);
        RobotInfo[] enemies = {enemy1, enemy2};
        int attackRangeSquared = 16;
        
        // When: selectBestTarget is called
        RobotInfo result = selector.selectBestTarget(rc, enemies, towerLoc, attackRangeSquared);
        
        // Then: Returns closest enemy (enemy2 with distance 1)
        assertNotNull("Should return a target", result);
        assertEquals("Should select closest enemy", enemy2Loc, result.location);
    }

    /**
     * Test: Given enemies out of range,
     * when selectBestTarget() is called, then it returns null.
     */
    @Test
    public void testSelectBestTarget_EnemiesOutOfRange() {
        // Given: Enemies out of range
        MapLocation enemyLoc = new MapLocation(20, 20); // Distance squared: 200 > 16
        RobotInfo enemy = createMockRobotInfo(enemyLoc, UnitType.SOLDIER, Team.B, 100);
        RobotInfo[] enemies = {enemy};
        int attackRangeSquared = 16;
        
        // When: selectBestTarget is called
        RobotInfo result = selector.selectBestTarget(rc, enemies, towerLoc, attackRangeSquared);
        
        // Then: Returns null
        assertNull("Should return null for enemies out of range", result);
    }

    /**
     * Test: Given tower enemies,
     * when selectBestTarget() is called, then it filters them out.
     */
    @Test
    public void testSelectBestTarget_FiltersTowers() {
        // Given: Mix of robots and towers
        MapLocation enemyLoc = new MapLocation(12, 10);
        MapLocation towerLoc = new MapLocation(11, 10);
        RobotInfo enemy = createMockRobotInfo(enemyLoc, UnitType.SOLDIER, Team.B, 100);
        RobotInfo tower = createMockRobotInfo(towerLoc, UnitType.LEVEL_ONE_MONEY_TOWER, Team.B, 200);
        RobotInfo[] enemies = {enemy, tower};
        int attackRangeSquared = 16;
        
        // When: selectBestTarget is called
        RobotInfo result = selector.selectBestTarget(rc, enemies, towerLoc, attackRangeSquared);
        
        // Then: Returns only the robot, not the tower
        assertNotNull("Should return a target", result);
        assertEquals("Should select robot, not tower", enemyLoc, result.location);
    }

    /**
     * Test: Given only tower enemies,
     * when selectBestTarget() is called, then it returns null.
     */
    @Test
    public void testSelectBestTarget_OnlyTowers() {
        // Given: Only towers
        MapLocation tower1Loc = new MapLocation(12, 10);
        MapLocation tower2Loc = new MapLocation(11, 10);
        RobotInfo tower1 = createMockRobotInfo(tower1Loc, UnitType.LEVEL_ONE_PAINT_TOWER, Team.B, 200);
        RobotInfo tower2 = createMockRobotInfo(tower2Loc, UnitType.LEVEL_ONE_DEFENSE_TOWER, Team.B, 200);
        RobotInfo[] enemies = {tower1, tower2};
        int attackRangeSquared = 16;
        
        // When: selectBestTarget is called
        RobotInfo result = selector.selectBestTarget(rc, enemies, towerLoc, attackRangeSquared);
        
        // Then: Returns null (towers are filtered out)
        assertNull("Should return null when only towers present", result);
    }

    /**
     * Test: Given enemies at boundary,
     * when selectBestTarget() is called, then it includes boundary enemies.
     */
    @Test
    public void testSelectBestTarget_BoundaryEnemies() {
        // Given: Enemy exactly at range boundary
        MapLocation enemyLoc = new MapLocation(14, 10); // Distance squared: 16 (exactly at boundary)
        RobotInfo enemy = createMockRobotInfo(enemyLoc, UnitType.SOLDIER, Team.B, 100);
        RobotInfo[] enemies = {enemy};
        int attackRangeSquared = 16;
        
        // When: selectBestTarget is called
        RobotInfo result = selector.selectBestTarget(rc, enemies, towerLoc, attackRangeSquared);
        
        // Then: Returns boundary enemy (boundary is included)
        assertNotNull("Should return boundary enemy", result);
        assertEquals("Should return boundary enemy location", enemyLoc, result.location);
    }

    /**
     * Test: Given multiple enemies with health and distance tradeoff,
     * when selectBestTarget() is called, then it selects based on score (health * 100 + distance).
     */
    @Test
    public void testSelectBestTarget_ScoreCalculation() {
        // Given: Enemies with different health and distance
        // Enemy1: health=50, distance=4 -> score = 50*100 + 4 = 5004
        // Enemy2: health=60, distance=1 -> score = 60*100 + 1 = 6001
        MapLocation enemy1Loc = new MapLocation(12, 10);
        MapLocation enemy2Loc = new MapLocation(11, 10);
        RobotInfo enemy1 = createMockRobotInfo(enemy1Loc, UnitType.SOLDIER, Team.B, 50);
        RobotInfo enemy2 = createMockRobotInfo(enemy2Loc, UnitType.SOLDIER, Team.B, 60);
        RobotInfo[] enemies = {enemy1, enemy2};
        int attackRangeSquared = 16;
        
        // When: selectBestTarget is called
        RobotInfo result = selector.selectBestTarget(rc, enemies, towerLoc, attackRangeSquared);
        
        // Then: Returns enemy with lower score (enemy1: 5004 < 6001)
        assertNotNull("Should return a target", result);
        assertEquals("Should select enemy with lower score", enemy1Loc, result.location);
    }

    /**
     * Test: Given enemies of different types (SOLDIER, MOPPER, SPLASHER),
     * when selectBestTarget() is called, then it selects based on health and distance.
     */
    @Test
    public void testSelectBestTarget_DifferentUnitTypes() {
        // Given: Enemies of different types
        MapLocation soldierLoc = new MapLocation(12, 10); // Health: 50
        MapLocation mopperLoc = new MapLocation(11, 10); // Health: 100
        MapLocation splasherLoc = new MapLocation(13, 10); // Health: 150
        RobotInfo soldier = createMockRobotInfo(soldierLoc, UnitType.SOLDIER, Team.B, 50);
        RobotInfo mopper = createMockRobotInfo(mopperLoc, UnitType.MOPPER, Team.B, 100);
        RobotInfo splasher = createMockRobotInfo(splasherLoc, UnitType.SPLASHER, Team.B, 150);
        RobotInfo[] enemies = {soldier, mopper, splasher};
        int attackRangeSquared = 16;
        
        // When: selectBestTarget is called
        RobotInfo result = selector.selectBestTarget(rc, enemies, towerLoc, attackRangeSquared);
        
        // Then: Returns lowest health enemy (soldier with 50 health)
        assertNotNull("Should return a target", result);
        assertEquals("Should select lowest health enemy", soldierLoc, result.location);
    }
}

