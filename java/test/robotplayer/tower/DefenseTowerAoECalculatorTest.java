package robotplayer.tower;

import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

import org.junit.Before;
import org.junit.Test;

import battlecode.common.*;

/**
 * Test suite for DefenseTowerAoECalculator.
 * Tests AoE attack center point calculation with various enemy configurations.
 */
public class DefenseTowerAoECalculatorTest {

    private DefenseTowerAoECalculator calculator;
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
        calculator = new DefenseTowerAoECalculator();
        towerLoc = new MapLocation(10, 10);
    }

    /**
     * Test: Given empty enemies array,
     * when findOptimalCenter() is called, then it returns null.
     */
    @Test
    public void testFindOptimalCenter_EmptyEnemies() {
        // Given: Empty enemies array
        RobotInfo[] enemies = new RobotInfo[0];
        int attackRangeSquared = 16;
        
        // When: findOptimalCenter is called
        MapLocation result = calculator.findOptimalCenter(towerLoc, enemies, attackRangeSquared);
        
        // Then: Returns null
        assertNull("Should return null for empty enemies", result);
    }

    /**
     * Test: Given enemies within range,
     * when findOptimalCenter() is called, then it returns the centroid.
     */
    @Test
    public void testFindOptimalCenter_EnemiesInRange() {
        // Given: Enemies within range
        MapLocation enemy1Loc = new MapLocation(12, 10); // Distance squared: 4
        MapLocation enemy2Loc = new MapLocation(10, 12); // Distance squared: 4
        RobotInfo enemy1 = createMockRobotInfo(enemy1Loc, UnitType.SOLDIER, Team.B);
        RobotInfo enemy2 = createMockRobotInfo(enemy2Loc, UnitType.SOLDIER, Team.B);
        RobotInfo[] enemies = {enemy1, enemy2};
        int attackRangeSquared = 16;
        
        // When: findOptimalCenter is called
        MapLocation result = calculator.findOptimalCenter(towerLoc, enemies, attackRangeSquared);
        
        // Then: Returns centroid (11, 11)
        assertNotNull("Should return centroid", result);
        assertEquals("Centroid X should be 11", 11, result.x);
        assertEquals("Centroid Y should be 11", 11, result.y);
    }

    /**
     * Test: Given enemies out of range,
     * when findOptimalCenter() is called, then it returns null.
     */
    @Test
    public void testFindOptimalCenter_EnemiesOutOfRange() {
        // Given: Enemies out of range
        MapLocation enemy1Loc = new MapLocation(20, 20); // Distance squared: 200 > 16
        RobotInfo enemy1 = createMockRobotInfo(enemy1Loc, UnitType.SOLDIER, Team.B);
        RobotInfo[] enemies = {enemy1};
        int attackRangeSquared = 16;
        
        // When: findOptimalCenter is called
        MapLocation result = calculator.findOptimalCenter(towerLoc, enemies, attackRangeSquared);
        
        // Then: Returns null (no enemies in range)
        assertNull("Should return null when no enemies in range", result);
    }

    /**
     * Test: Given some enemies in range and some out,
     * when findOptimalCenter() is called, then it calculates centroid of only in-range enemies.
     */
    @Test
    public void testFindOptimalCenter_MixedRange() {
        // Given: Mix of enemies in and out of range
        MapLocation enemy1Loc = new MapLocation(12, 10); // In range, distance squared: 4
        MapLocation enemy2Loc = new MapLocation(20, 20); // Out of range, distance squared: 200
        RobotInfo enemy1 = createMockRobotInfo(enemy1Loc, UnitType.SOLDIER, Team.B);
        RobotInfo enemy2 = createMockRobotInfo(enemy2Loc, UnitType.SOLDIER, Team.B);
        RobotInfo[] enemies = {enemy1, enemy2};
        int attackRangeSquared = 16;
        
        // When: findOptimalCenter is called
        MapLocation result = calculator.findOptimalCenter(towerLoc, enemies, attackRangeSquared);
        
        // Then: Returns centroid of only in-range enemy (12, 10)
        assertNotNull("Should return centroid of in-range enemies", result);
        assertEquals("Centroid X should be 12", 12, result.x);
        assertEquals("Centroid Y should be 10", 10, result.y);
    }

    /**
     * Test: Given centroid is out of range,
     * when findOptimalCenter() is called, then it returns closest enemy location.
     */
    @Test
    public void testFindOptimalCenter_CentroidOutOfRange() {
        // Given: Enemies where centroid would be out of range
        // Place enemies such that centroid is far from tower
        MapLocation enemy1Loc = new MapLocation(14, 10); // Distance squared: 16 (at edge)
        MapLocation enemy2Loc = new MapLocation(15, 10); // Distance squared: 25 (out of range)
        RobotInfo enemy1 = createMockRobotInfo(enemy1Loc, UnitType.SOLDIER, Team.B);
        RobotInfo enemy2 = createMockRobotInfo(enemy2Loc, UnitType.SOLDIER, Team.B);
        RobotInfo[] enemies = {enemy1, enemy2};
        int attackRangeSquared = 16; // Only enemy1 is in range
        
        // When: findOptimalCenter is called
        MapLocation result = calculator.findOptimalCenter(towerLoc, enemies, attackRangeSquared);
        
        // Then: Returns closest enemy location (enemy1 at 14, 10)
        assertNotNull("Should return closest enemy", result);
        assertEquals("Should return closest enemy X", 14, result.x);
        assertEquals("Should return closest enemy Y", 10, result.y);
    }

    /**
     * Test: Given single enemy in range,
     * when findOptimalCenter() is called, then it returns that enemy's location.
     */
    @Test
    public void testFindOptimalCenter_SingleEnemy() {
        // Given: Single enemy in range
        MapLocation enemyLoc = new MapLocation(12, 10);
        RobotInfo enemy = createMockRobotInfo(enemyLoc, UnitType.SOLDIER, Team.B);
        RobotInfo[] enemies = {enemy};
        int attackRangeSquared = 16;
        
        // When: findOptimalCenter is called
        MapLocation result = calculator.findOptimalCenter(towerLoc, enemies, attackRangeSquared);
        
        // Then: Returns enemy location
        assertNotNull("Should return enemy location", result);
        assertEquals("Should return enemy X", 12, result.x);
        assertEquals("Should return enemy Y", 10, result.y);
    }

    /**
     * Test: Given multiple enemies forming a cluster,
     * when findOptimalCenter() is called, then it returns centroid of the cluster.
     */
    @Test
    public void testFindOptimalCenter_EnemyCluster() {
        // Given: Cluster of enemies
        MapLocation enemy1Loc = new MapLocation(11, 11);
        MapLocation enemy2Loc = new MapLocation(12, 11);
        MapLocation enemy3Loc = new MapLocation(11, 12);
        RobotInfo enemy1 = createMockRobotInfo(enemy1Loc, UnitType.SOLDIER, Team.B);
        RobotInfo enemy2 = createMockRobotInfo(enemy2Loc, UnitType.SOLDIER, Team.B);
        RobotInfo enemy3 = createMockRobotInfo(enemy3Loc, UnitType.SOLDIER, Team.B);
        RobotInfo[] enemies = {enemy1, enemy2, enemy3};
        int attackRangeSquared = 16;
        
        // When: findOptimalCenter is called
        MapLocation result = calculator.findOptimalCenter(towerLoc, enemies, attackRangeSquared);
        
        // Then: Returns centroid (11, 11) - rounded
        assertNotNull("Should return centroid", result);
        // Centroid: (11+12+11)/3 = 11.33 -> 11, (11+11+12)/3 = 11.33 -> 11
        assertEquals("Centroid X should be approximately 11", 11, result.x);
        assertEquals("Centroid Y should be approximately 11", 11, result.y);
    }

    /**
     * Test: Given enemies at exact range boundary,
     * when findOptimalCenter() is called, then it includes boundary enemies.
     */
    @Test
    public void testFindOptimalCenter_BoundaryEnemies() {
        // Given: Enemy exactly at range boundary
        MapLocation enemyLoc = new MapLocation(14, 10); // Distance squared: 16 (exactly at boundary)
        RobotInfo enemy = createMockRobotInfo(enemyLoc, UnitType.SOLDIER, Team.B);
        RobotInfo[] enemies = {enemy};
        int attackRangeSquared = 16;
        
        // When: findOptimalCenter is called
        MapLocation result = calculator.findOptimalCenter(towerLoc, enemies, attackRangeSquared);
        
        // Then: Returns enemy location (boundary is included)
        assertNotNull("Should return boundary enemy location", result);
        assertEquals("Should return boundary enemy X", 14, result.x);
        assertEquals("Should return boundary enemy Y", 10, result.y);
    }

    /**
     * Test: Given enemies forming a line,
     * when findOptimalCenter() is called, then it returns centroid along the line.
     */
    @Test
    public void testFindOptimalCenter_EnemiesInLine() {
        // Given: Enemies in a line
        MapLocation enemy1Loc = new MapLocation(12, 10);
        MapLocation enemy2Loc = new MapLocation(13, 10);
        MapLocation enemy3Loc = new MapLocation(14, 10);
        RobotInfo enemy1 = createMockRobotInfo(enemy1Loc, UnitType.SOLDIER, Team.B);
        RobotInfo enemy2 = createMockRobotInfo(enemy2Loc, UnitType.SOLDIER, Team.B);
        RobotInfo enemy3 = createMockRobotInfo(enemy3Loc, UnitType.SOLDIER, Team.B);
        RobotInfo[] enemies = {enemy1, enemy2, enemy3};
        int attackRangeSquared = 16;
        
        // When: findOptimalCenter is called
        MapLocation result = calculator.findOptimalCenter(towerLoc, enemies, attackRangeSquared);
        
        // Then: Returns centroid along the line
        assertNotNull("Should return centroid", result);
        // Centroid: (12+13+14)/3 = 13, (10+10+10)/3 = 10
        assertEquals("Centroid X should be 13", 13, result.x);
        assertEquals("Centroid Y should be 10", 10, result.y);
    }
}

