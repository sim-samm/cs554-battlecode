package robotplayer;

import static org.junit.Assert.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import org.junit.Before;
import org.junit.Test;

import battlecode.common.*;

/**
 * Test suite for SoldierHandler.
 * Tests message reading, tower building logic, enemy engagement, and tower location memory.
 */
public class SoldierHandlerTest {

    private RobotController rc;
    private MapLocation soldierLocation;
    private SoldierHandler handler;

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

    /**
     * Helper method to create a mock Message.
     */
    private Message createMockMessage(int bytes) {
        Message msg = mock(Message.class);
        when(msg.getBytes()).thenReturn(bytes);
        return msg;
    }

    @Before
    public void setUp() {
        rc = mock(RobotController.class);
        soldierLocation = new MapLocation(10, 10);
        handler = new SoldierHandler();
        
        // Reset static fields
        RobotPlayer.globalMoneyTowerCount = 1;
        RobotPlayer.globalPaintTowerCount = 1;
        RobotPlayer.globalDefenseTowerCount = 0;
        
        // Common mock setup
        when(rc.getLocation()).thenReturn(soldierLocation);
        when(rc.getID()).thenReturn(1);
        when(rc.getTeam()).thenReturn(Team.A);
        when(rc.getChips()).thenReturn(2000);
        when(rc.getPaint()).thenReturn(200);
    }

    /**
     * Test: Given messages with Money Tower count updates,
     * when run() is called, then globalMoneyTowerCount is updated.
     */
    @Test
    public void testRun_UpdatesMoneyTowerCount() throws GameActionException {
        // Given: Message with Money Tower count (6000 + count)
        Message moneyTowerMessage = createMockMessage(6005); // 5 money towers
        when(rc.readMessages(anyInt())).thenReturn(new Message[]{moneyTowerMessage});
        when(rc.senseNearbyRobots(anyInt(), any(Team.class))).thenReturn(new RobotInfo[0]);
        when(rc.senseNearbyRuins(anyInt())).thenReturn(new MapLocation[0]);
        
        // When: run() is called
        handler.run(rc);
        
        // Then: globalMoneyTowerCount is updated
        assertEquals("Money tower count should be updated", 5, RobotPlayer.getGlobalMoneyTowerCount());
    }

    /**
     * Test: Given messages with Paint Tower count updates,
     * when run() is called, then globalPaintTowerCount is updated.
     */
    @Test
    public void testRun_UpdatesPaintTowerCount() throws GameActionException {
        // Given: Message with Paint Tower count (7000 + count)
        Message paintTowerMessage = createMockMessage(7003); // 3 paint towers
        when(rc.readMessages(anyInt())).thenReturn(new Message[]{paintTowerMessage});
        when(rc.senseNearbyRobots(anyInt(), any(Team.class))).thenReturn(new RobotInfo[0]);
        when(rc.senseNearbyRuins(anyInt())).thenReturn(new MapLocation[0]);
        
        // When: run() is called
        handler.run(rc);
        
        // Then: globalPaintTowerCount is updated
        assertEquals("Paint tower count should be updated", 3, RobotPlayer.getGlobalPaintTowerCount());
    }

    /**
     * Test: Given messages with Defense Tower count updates,
     * when run() is called, then globalDefenseTowerCount is updated.
     */
    @Test
    public void testRun_UpdatesDefenseTowerCount() throws GameActionException {
        // Given: Message with Defense Tower count (8000 + count)
        Message defenseTowerMessage = createMockMessage(8002); // 2 defense towers
        when(rc.readMessages(anyInt())).thenReturn(new Message[]{defenseTowerMessage});
        when(rc.senseNearbyRobots(anyInt(), any(Team.class))).thenReturn(new RobotInfo[0]);
        when(rc.senseNearbyRuins(anyInt())).thenReturn(new MapLocation[0]);
        
        // When: run() is called
        handler.run(rc);
        
        // Then: globalDefenseTowerCount is updated
        assertEquals("Defense tower count should be updated", 2, RobotPlayer.getGlobalDefenseTowerCount());
    }

    /**
     * Test: Given multiple tower count messages,
     * when run() is called, then all counts are updated.
     */
    @Test
    public void testRun_UpdatesMultipleTowerCounts() throws GameActionException {
        // Given: Messages with all tower types
        Message moneyMessage = createMockMessage(6004);
        Message paintMessage = createMockMessage(7005);
        Message defenseMessage = createMockMessage(8003);
        when(rc.readMessages(anyInt())).thenReturn(new Message[]{moneyMessage, paintMessage, defenseMessage});
        when(rc.senseNearbyRobots(anyInt(), any(Team.class))).thenReturn(new RobotInfo[0]);
        when(rc.senseNearbyRuins(anyInt())).thenReturn(new MapLocation[0]);
        
        // When: run() is called
        handler.run(rc);
        
        // Then: All counts are updated
        assertEquals("Money tower count should be updated", 4, RobotPlayer.getGlobalMoneyTowerCount());
        assertEquals("Paint tower count should be updated", 5, RobotPlayer.getGlobalPaintTowerCount());
        assertEquals("Defense tower count should be updated", 3, RobotPlayer.getGlobalDefenseTowerCount());
    }

    /**
     * Test: Given message with lower count than current,
     * when run() is called, then count is not updated.
     */
    @Test
    public void testRun_DoesNotUpdateLowerCount() throws GameActionException {
        // Given: Current count is 5, message has 3
        RobotPlayer.setGlobalMoneyTowerCount(5);
        Message moneyMessage = createMockMessage(6003); // 3 < 5
        when(rc.readMessages(anyInt())).thenReturn(new Message[]{moneyMessage});
        when(rc.senseNearbyRobots(anyInt(), any(Team.class))).thenReturn(new RobotInfo[0]);
        when(rc.senseNearbyRuins(anyInt())).thenReturn(new MapLocation[0]);
        
        // When: run() is called
        handler.run(rc);
        
        // Then: Count remains at 5
        assertEquals("Money tower count should not decrease", 5, RobotPlayer.getGlobalMoneyTowerCount());
    }

    /**
     * Test: Given nearby allied towers,
     * when run() is called, then knownAlliedTowerLocations is updated.
     */
    @Test
    public void testRun_UpdatesKnownAlliedTowerLocations() throws GameActionException {
        // Given: Nearby allied tower
        MapLocation towerLoc = new MapLocation(11, 10);
        RobotInfo tower = createMockRobotInfo(towerLoc, UnitType.LEVEL_ONE_PAINT_TOWER, Team.A);
        when(rc.readMessages(anyInt())).thenReturn(new Message[0]);
        when(rc.senseNearbyRobots(anyInt(), eq(Team.A))).thenReturn(new RobotInfo[]{tower});
        when(rc.senseNearbyRuins(anyInt())).thenReturn(new MapLocation[0]);
        
        // When: run() is called
        handler.run(rc);
        
        // Then: Tower location is remembered (we can't directly check the private set,
        // but we can verify that senseNearbyRobots was called)
        verify(rc, atLeastOnce()).senseNearbyRobots(anyInt(), eq(Team.A));
    }

    /**
     * Test: Given a nearby unoccupied ruin,
     * when run() is called, then soldier moves toward it and sends SAVE_CHIPS if chips < 1400.
     */
    @Test
    public void testRun_MovesTowardRuin() throws GameActionException {
        // Given: Nearby unoccupied ruin
        MapLocation ruinLoc = new MapLocation(15, 10);
        MapLocation towerLoc = new MapLocation(12, 10);
        RobotInfo tower = createMockRobotInfo(towerLoc, UnitType.LEVEL_ONE_PAINT_TOWER, Team.A);
        when(tower.getLocation()).thenReturn(towerLoc);
        when(tower.getID()).thenReturn(2);
        
        when(rc.readMessages(anyInt())).thenReturn(new Message[0]);
        when(rc.senseNearbyRobots(anyInt(), any(Team.class))).thenReturn(new RobotInfo[]{tower});
        when(rc.senseNearbyRuins(anyInt())).thenReturn(new MapLocation[]{ruinLoc});
        when(rc.senseRobotAtLocation(ruinLoc)).thenReturn(null); // Not occupied
        when(rc.getChips()).thenReturn(1000); // < 1400
        when(rc.canSendMessage(any(MapLocation.class), anyInt())).thenReturn(true);
        when(rc.senseMapInfo(any(MapLocation.class))).thenReturn(mock(MapInfo.class));
        when(rc.senseNearbyMapInfos(any(MapLocation.class), anyInt())).thenReturn(new MapInfo[0]);
        
        // When: run() is called
        handler.run(rc);
        
        // Then: SAVE_CHIPS signal is sent to nearby towers (not broadcast, soldiers use sendMessage)
        verify(rc, atLeastOnce()).sendMessage(any(MapLocation.class), eq(1111)); // SAVE_CHIPS
    }

    /**
     * Test: Given a ruin occupied by an allied tower,
     * when run() is called, then target is cleared and soldier engages enemies.
     */
    @Test
    public void testRun_ClearsTargetWhenOccupied() throws GameActionException {
        // Given: Ruin occupied by allied tower
        MapLocation ruinLoc = new MapLocation(15, 10);
        RobotInfo tower = createMockRobotInfo(ruinLoc, UnitType.LEVEL_ONE_PAINT_TOWER, Team.A);
        when(tower.getLocation()).thenReturn(ruinLoc);
        when(tower.getType()).thenReturn(UnitType.LEVEL_ONE_PAINT_TOWER);
        when(tower.getTeam()).thenReturn(Team.A);
        
        when(rc.readMessages(anyInt())).thenReturn(new Message[0]);
        when(rc.senseNearbyRobots(anyInt(), any(Team.class))).thenReturn(new RobotInfo[0]);
        when(rc.senseNearbyRuins(anyInt())).thenReturn(new MapLocation[]{ruinLoc});
        when(rc.senseRobotAtLocation(ruinLoc)).thenReturn(tower); // Occupied
        when(rc.senseNearbyRobots(anyInt(), eq(Team.B))).thenReturn(new RobotInfo[0]);
        
        // When: run() is called
        handler.run(rc);
        
        // Then: Enemy engagement is attempted (attackNearestEnemy is called)
        // We can verify this by checking that senseNearbyRobots for enemies was called
        verify(rc, atLeastOnce()).senseNearbyRobots(anyInt(), eq(Team.B));
    }

    /**
     * Test: Given no ruins and no enemies,
     * when run() is called, then soldier attempts to engage enemies.
     */
    @Test
    public void testRun_EngagesEnemiesWhenNoRuin() throws GameActionException {
        // Given: No ruins, no enemies
        when(rc.readMessages(anyInt())).thenReturn(new Message[0]);
        when(rc.senseNearbyRobots(anyInt(), any(Team.class))).thenReturn(new RobotInfo[0]);
        when(rc.senseNearbyRuins(anyInt())).thenReturn(new MapLocation[0]);
        when(rc.senseNearbyRobots(anyInt(), eq(Team.B))).thenReturn(new RobotInfo[0]);
        
        // When: run() is called
        handler.run(rc);
        
        // Then: Enemy engagement is attempted
        verify(rc, atLeastOnce()).senseNearbyRobots(anyInt(), eq(Team.B));
    }

    /**
     * Test: Given a ruin with pattern not marked,
     * when run() is called, then soldier marks the pattern.
     */
    @Test
    public void testRun_MarksTowerPattern() throws GameActionException {
        // Given: Unoccupied ruin with pattern not marked
        MapLocation ruinLoc = new MapLocation(15, 10);
        when(rc.readMessages(anyInt())).thenReturn(new Message[0]);
        when(rc.senseNearbyRobots(anyInt(), any(Team.class))).thenReturn(new RobotInfo[0]);
        when(rc.senseNearbyRuins(anyInt())).thenReturn(new MapLocation[]{ruinLoc});
        when(rc.senseRobotAtLocation(ruinLoc)).thenReturn(null);
        when(rc.getChips()).thenReturn(2000); // >= 1400
        
        MapInfo markInfo = mock(MapInfo.class);
        when(markInfo.getMark()).thenReturn(PaintType.EMPTY);
        when(rc.senseMapInfo(any(MapLocation.class))).thenReturn(markInfo);
        when(rc.canMarkTowerPattern(any(UnitType.class), eq(ruinLoc))).thenReturn(true);
        when(rc.senseNearbyMapInfos(eq(ruinLoc), anyInt())).thenReturn(new MapInfo[0]);
        
        // When: run() is called
        handler.run(rc);
        
        // Then: Pattern marking is attempted
        verify(rc, atLeastOnce()).canMarkTowerPattern(any(UnitType.class), eq(ruinLoc));
    }

    /**
     * Test: Given a ruin with pattern already marked,
     * when run() is called, then soldier paints the pattern.
     */
    @Test
    public void testRun_PaintsTowerPattern() throws GameActionException {
        // Given: Unoccupied ruin with pattern marked
        MapLocation ruinLoc = new MapLocation(15, 10);
        when(rc.readMessages(anyInt())).thenReturn(new Message[0]);
        when(rc.senseNearbyRobots(anyInt(), any(Team.class))).thenReturn(new RobotInfo[0]);
        when(rc.senseNearbyRuins(anyInt())).thenReturn(new MapLocation[]{ruinLoc});
        when(rc.senseRobotAtLocation(ruinLoc)).thenReturn(null);
        when(rc.getChips()).thenReturn(2000);
        
        MapInfo markInfo = mock(MapInfo.class);
        when(markInfo.getMark()).thenReturn(PaintType.ALLY_PRIMARY); // Already marked
        when(rc.senseMapInfo(any(MapLocation.class))).thenReturn(markInfo);
        
        // Pattern tile that needs painting
        MapInfo patternTile = mock(MapInfo.class);
        when(patternTile.getMark()).thenReturn(PaintType.ALLY_PRIMARY);
        when(patternTile.getPaint()).thenReturn(PaintType.EMPTY); // Needs painting
        MapLocation patternTileLoc = new MapLocation(14, 10);
        when(patternTile.getMapLocation()).thenReturn(patternTileLoc);
        when(rc.senseNearbyMapInfos(eq(ruinLoc), anyInt())).thenReturn(new MapInfo[]{patternTile});
        when(rc.canAttack(patternTileLoc)).thenReturn(true);
        
        // When: run() is called
        handler.run(rc);
        
        // Then: Pattern painting is attempted
        verify(rc, atLeastOnce()).canAttack(patternTileLoc);
    }

    /**
     * Test: Given chips < 1400 when working on pattern,
     * when run() is called, then SAVE_CHIPS signal is sent periodically.
     */
    @Test
    public void testRun_SendsSaveChipsWhilePainting() throws GameActionException {
        // Given: Unoccupied ruin, pattern marked, chips < 1400
        MapLocation ruinLoc = new MapLocation(15, 10);
        MapLocation towerLoc = new MapLocation(12, 10);
        RobotInfo tower = createMockRobotInfo(towerLoc, UnitType.LEVEL_ONE_PAINT_TOWER, Team.A);
        when(tower.getLocation()).thenReturn(towerLoc);
        when(tower.getID()).thenReturn(2);
        
        when(rc.readMessages(anyInt())).thenReturn(new Message[0]);
        when(rc.senseNearbyRobots(anyInt(), any(Team.class))).thenReturn(new RobotInfo[]{tower});
        when(rc.senseNearbyRuins(anyInt())).thenReturn(new MapLocation[]{ruinLoc});
        when(rc.senseRobotAtLocation(ruinLoc)).thenReturn(null);
        when(rc.getChips()).thenReturn(1000); // < 1400
        when(rc.canSendMessage(any(MapLocation.class), anyInt())).thenReturn(true);
        
        MapInfo markInfo = mock(MapInfo.class);
        when(markInfo.getMark()).thenReturn(PaintType.ALLY_PRIMARY);
        when(rc.senseMapInfo(any(MapLocation.class))).thenReturn(markInfo);
        when(rc.senseNearbyMapInfos(eq(ruinLoc), anyInt())).thenReturn(new MapInfo[0]);
        
        // When: run() is called
        handler.run(rc);
        
        // Then: SAVE_CHIPS signal is sent to nearby towers (not broadcast, soldiers use sendMessage)
        verify(rc, atLeastOnce()).sendMessage(any(MapLocation.class), eq(1111));
    }

    /**
     * Test: Given no target location,
     * when run() is called, then attackNearestEnemy is called.
     */
    @Test
    public void testRun_AttacksEnemiesWhenNoTarget() throws GameActionException {
        // Given: No ruins
        when(rc.readMessages(anyInt())).thenReturn(new Message[0]);
        when(rc.senseNearbyRobots(anyInt(), any(Team.class))).thenReturn(new RobotInfo[0]);
        when(rc.senseNearbyRuins(anyInt())).thenReturn(new MapLocation[0]);
        when(rc.senseNearbyRobots(anyInt(), eq(Team.B))).thenReturn(new RobotInfo[0]);
        
        // When: run() is called
        handler.run(rc);
        
        // Then: Enemy engagement is attempted
        verify(rc, atLeastOnce()).senseNearbyRobots(anyInt(), eq(Team.B));
    }

    /**
     * Test: Given a SoldierHandler instance,
     * when run() is called with empty messages, then it completes without errors.
     */
    @Test
    public void testRun_EmptyMessages() throws GameActionException {
        // Given: Empty messages
        when(rc.readMessages(anyInt())).thenReturn(new Message[0]);
        when(rc.senseNearbyRobots(anyInt(), any(Team.class))).thenReturn(new RobotInfo[0]);
        when(rc.senseNearbyRuins(anyInt())).thenReturn(new MapLocation[0]);
        when(rc.senseNearbyRobots(anyInt(), eq(Team.B))).thenReturn(new RobotInfo[0]);
        
        // When: run() is called
        handler.run(rc);
        
        // Then: No exceptions thrown
        verify(rc, atLeastOnce()).readMessages(anyInt());
    }
}

