package robotplayer;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import org.junit.Before;
import org.junit.Test;

import battlecode.common.*;

/**
 * Test suite for PaintTowerHandler.
 * Tests upgrade decision logic, indicator updates, and integration with BaseTowerHandler.
 */
public class PaintTowerHandlerTest {

    private RobotController rc;
    private MapLocation towerLocation;
    private PaintTowerHandler handler;

    @Before
    public void setUp() {
        rc = mock(RobotController.class);
        towerLocation = new MapLocation(10, 10);
        handler = new PaintTowerHandler();
        
        // Reset static fields
        RobotPlayer.savingChips = false;
        RobotPlayer.hasBroadcastedTowerType = false;
        RobotPlayer.globalPaintTowerCount = 1;
        
        // Common mock setup
        when(rc.getLocation()).thenReturn(towerLocation);
        when(rc.getID()).thenReturn(1);
    }

    /**
     * Test: Given a Paint Tower with chips >= AUTONOMOUS_UPGRADE_THRESHOLD (10000),
     * when runTowerSpecificLogic is called, then it ignores saving state and attempts upgrade.
     */
    @Test
    public void testShouldRespectSavingState_highThresholdOverride() throws GameActionException {
        // Given: Tower at level 1 with chips >= 10000 and savingChips is true
        when(rc.getType()).thenReturn(UnitType.LEVEL_ONE_PAINT_TOWER);
        when(rc.getChips()).thenReturn(10000); // >= AUTONOMOUS_UPGRADE_THRESHOLD
        when(rc.canUpgradeTower(towerLocation)).thenReturn(true);
        RobotPlayer.savingChips = true;

        // When: runTowerSpecificLogic is called
        handler.runTowerSpecificLogic(rc);

        // Then: Upgrade is attempted (ignores saving state)
        verify(rc, atLeastOnce()).upgradeTower(towerLocation);
        verify(rc, atLeastOnce()).broadcastMessage(3333); // TOWER_BUILT message
    }

    /**
     * Test: Given a Paint Tower with chips >= upgrade cost + buffer,
     * when runTowerSpecificLogic is called, then it can upgrade autonomously.
     */
    @Test
    public void testShouldRespectSavingState_canAffordUpgrade() throws GameActionException {
        // Given: Tower at level 1 with chips >= 3000 (2500 + 500 buffer)
        when(rc.getType()).thenReturn(UnitType.LEVEL_ONE_PAINT_TOWER);
        when(rc.getChips()).thenReturn(3000); // >= upgrade cost + buffer
        when(rc.canUpgradeTower(towerLocation)).thenReturn(true);
        RobotPlayer.savingChips = false;

        // When: runTowerSpecificLogic is called
        handler.runTowerSpecificLogic(rc);

        // Then: Upgrade is attempted
        verify(rc, atLeastOnce()).upgradeTower(towerLocation);
    }

    /**
     * Test: Given a Paint Tower with chips < upgrade cost,
     * when runTowerSpecificLogic is called, then it respects saving state.
     */
    @Test
    public void testShouldRespectSavingState_respectsSavingWhenCannotAfford() throws GameActionException {
        // Given: Tower at level 1 with chips < 3000 and savingChips is true
        when(rc.getType()).thenReturn(UnitType.LEVEL_ONE_PAINT_TOWER);
        when(rc.getChips()).thenReturn(1000); // < upgrade cost + buffer
        RobotPlayer.savingChips = true;

        // When: runTowerSpecificLogic is called
        handler.runTowerSpecificLogic(rc);

        // Then: No upgrade is attempted, only indicator is updated
        verify(rc, never()).upgradeTower(any());
        verify(rc, atLeastOnce()).setIndicatorString(anyString());
    }

    /**
     * Test: Given a Paint Tower at level 3,
     * when runTowerSpecificLogic is called, then no upgrade is attempted.
     */
    @Test
    public void testAttemptUpgrade_maxLevelNoUpgrade() throws GameActionException {
        // Given: Tower at level 3 (max level)
        when(rc.getType()).thenReturn(UnitType.LEVEL_THREE_PAINT_TOWER);
        when(rc.getChips()).thenReturn(10000);

        // When: runTowerSpecificLogic is called
        handler.runTowerSpecificLogic(rc);

        // Then: No upgrade is attempted
        verify(rc, never()).upgradeTower(any());
        verify(rc, atLeastOnce()).setIndicatorString(contains("Max level"));
    }

    /**
     * Test: Given a Paint Tower at level 1 with sufficient chips and canUpgradeTower returns true,
     * when runTowerSpecificLogic is called, then upgradeTower is executed and TOWER_BUILT message is broadcast.
     */
    @Test
    public void testAttemptUpgrade_successfulUpgrade() throws GameActionException {
        // Given: Tower at level 1 with sufficient chips and can upgrade
        when(rc.getType()).thenReturn(UnitType.LEVEL_ONE_PAINT_TOWER);
        when(rc.getChips()).thenReturn(3000); // >= 3000 (2500 + 500)
        when(rc.canUpgradeTower(towerLocation)).thenReturn(true);
        RobotPlayer.savingChips = false;

        // When: runTowerSpecificLogic is called
        handler.runTowerSpecificLogic(rc);

        // Then: Upgrade is executed and messages are broadcast
        verify(rc, times(1)).upgradeTower(towerLocation);
        verify(rc, atLeastOnce()).broadcastMessage(3333); // TOWER_BUILT
        verify(rc, atLeastOnce()).broadcastMessage(anyInt()); // Paint tower count
        verify(rc, atLeastOnce()).setIndicatorString(contains("Upgraded"));
    }

    /**
     * Test: Given a Paint Tower with saving state active and cannot afford upgrade,
     * when runTowerSpecificLogic is called, then upgrade is blocked.
     */
    @Test
    public void testAttemptUpgrade_respectsSavingState() throws GameActionException {
        // Given: Tower at level 1 with chips < upgrade cost and savingChips is true
        when(rc.getType()).thenReturn(UnitType.LEVEL_ONE_PAINT_TOWER);
        when(rc.getChips()).thenReturn(2000); // < 3000 required
        RobotPlayer.savingChips = true;

        // When: runTowerSpecificLogic is called
        handler.runTowerSpecificLogic(rc);

        // Then: No upgrade is attempted
        verify(rc, never()).upgradeTower(any());
        verify(rc, atLeastOnce()).setIndicatorString(anyString());
    }

    /**
     * Test: Given a Paint Tower at level 1 with chips < upgrade cost,
     * when runTowerSpecificLogic is called, then indicator shows "Need X more chips".
     */
    @Test
    public void testUpdatePaintIndicator_insufficientChips() throws GameActionException {
        // Given: Tower at level 1 with insufficient chips
        when(rc.getType()).thenReturn(UnitType.LEVEL_ONE_PAINT_TOWER);
        when(rc.getChips()).thenReturn(1000); // < 3000 required
        RobotPlayer.savingChips = false;

        // When: runTowerSpecificLogic is called
        handler.runTowerSpecificLogic(rc);

        // Then: Indicator shows "Need X more chips"
        verify(rc, atLeastOnce()).setIndicatorString(argThat(s -> s.contains("Need") && s.contains("more chips")));
    }

    /**
     * Test: Given a Paint Tower at level 1 with chips < upgrade cost and saving state active,
     * when runTowerSpecificLogic is called, then indicator shows saving state.
     */
    @Test
    public void testUpdatePaintIndicator_savingState() throws GameActionException {
        // Given: Tower at level 1 with insufficient chips and saving state active
        when(rc.getType()).thenReturn(UnitType.LEVEL_ONE_PAINT_TOWER);
        when(rc.getChips()).thenReturn(2000); // < upgrade cost (3000), so respects saving
        RobotPlayer.savingChips = true;

        // When: runTowerSpecificLogic is called (first call sets savingTurns)
        handler.runTowerSpecificLogic(rc);
        
        // Second call should show saving turns
        handler.runTowerSpecificLogic(rc);

        // Then: Indicator is updated (may show "Need X more chips" or saving state)
        verify(rc, atLeast(2)).setIndicatorString(anyString());
    }

    /**
     * Test: Given a Paint Tower at level 3,
     * when runTowerSpecificLogic is called, then indicator shows "Max level".
     */
    @Test
    public void testUpdatePaintIndicator_maxLevel() throws GameActionException {
        // Given: Tower at level 3
        when(rc.getType()).thenReturn(UnitType.LEVEL_THREE_PAINT_TOWER);
        when(rc.getChips()).thenReturn(10000);

        // When: runTowerSpecificLogic is called
        handler.runTowerSpecificLogic(rc);

        // Then: Indicator shows "Max level"
        verify(rc, atLeastOnce()).setIndicatorString(argThat(s -> s.contains("Max level")));
    }

    /**
     * Test: Given a Paint Tower at level 2 with chips >= upgrade cost and no saving state,
     * when runTowerSpecificLogic is called, then indicator shows "Ready to upgrade".
     */
    @Test
    public void testUpdatePaintIndicator_readyToUpgrade() throws GameActionException {
        // Given: Tower at level 2 with sufficient chips and no saving state
        when(rc.getType()).thenReturn(UnitType.LEVEL_TWO_PAINT_TOWER);
        when(rc.getChips()).thenReturn(5500); // >= 5500 (5000 + 500) for L2->L3
        when(rc.canUpgradeTower(towerLocation)).thenReturn(true);
        RobotPlayer.savingChips = false;

        // When: runTowerSpecificLogic is called
        handler.runTowerSpecificLogic(rc);

        // Then: Indicator shows "Ready to upgrade"
        verify(rc, atLeastOnce()).setIndicatorString(argThat(s -> s.contains("Ready to upgrade")));
    }

    /**
     * Test: Given a Paint Tower with sufficient chips,
     * when runTowerSpecificLogic is called, then upgrade decision flow executes correctly.
     */
    @Test
    public void testRunTowerSpecificLogic_upgradeFlow() throws GameActionException {
        // Given: Tower at level 1 with sufficient chips
        when(rc.getType()).thenReturn(UnitType.LEVEL_ONE_PAINT_TOWER);
        when(rc.getChips()).thenReturn(3000);
        when(rc.canUpgradeTower(towerLocation)).thenReturn(true);
        RobotPlayer.savingChips = false;

        // When: runTowerSpecificLogic is called
        handler.runTowerSpecificLogic(rc);

        // Then: Indicator is updated and upgrade is attempted
        verify(rc, atLeastOnce()).setIndicatorString(anyString());
        verify(rc, times(1)).upgradeTower(towerLocation);
    }

    /**
     * Test: Given a Paint Tower with saving state active and insufficient chips,
     * when runTowerSpecificLogic is called, then saving state is respected in full flow.
     */
    @Test
    public void testRunTowerSpecificLogic_savingStateRespected() throws GameActionException {
        // Given: Tower at level 1 with insufficient chips and saving state active
        when(rc.getType()).thenReturn(UnitType.LEVEL_ONE_PAINT_TOWER);
        when(rc.getChips()).thenReturn(2000); // < 3000 required
        RobotPlayer.savingChips = true;

        // When: runTowerSpecificLogic is called multiple times
        handler.runTowerSpecificLogic(rc);
        handler.runTowerSpecificLogic(rc);

        // Then: No upgrade is attempted, only indicator updates
        verify(rc, never()).upgradeTower(any());
        verify(rc, atLeast(2)).setIndicatorString(anyString());
    }

    /**
     * Test: Given a PaintTowerHandler instance with mocked dependencies,
     * when run() is called, then all phases execute in sequence.
     */
    @Test
    public void testRun_fullLifecycle() throws GameActionException {
        // Given: Complete handler setup with all dependencies
        when(rc.getType()).thenReturn(UnitType.LEVEL_ONE_PAINT_TOWER);
        when(rc.getID()).thenReturn(1);
        when(rc.getRoundNum()).thenReturn(5);
        when(rc.getChips()).thenReturn(3000);
        when(rc.getPaint()).thenReturn(500);
        when(rc.getLocation()).thenReturn(towerLocation);
        when(rc.readMessages(anyInt())).thenReturn(new Message[0]);
        try {
            doReturn(new RobotInfo[0]).when(rc).senseNearbyRobots(anyInt(), any(Team.class));
        } catch (GameActionException e) {
            // Mock setup - exception won't actually be thrown
        }
        when(rc.canUpgradeTower(towerLocation)).thenReturn(true);
        RobotPlayer.savingChips = false;
        RobotPlayer.globalSplasherCount = 0;
        RobotPlayer.globalMopperCount = 0;

        // When: run() is called
        handler.run(rc);

        // Then: All phases execute
        verify(rc, atLeastOnce()).readMessages(anyInt());
        verify(rc, atLeastOnce()).setIndicatorString(anyString());
        verify(rc, atLeastOnce()).upgradeTower(towerLocation);
    }

    /**
     * Test: Given a PaintTowerHandler with savingChips true,
     * when run() is called, then production is skipped but tower-specific logic still executes.
     */
    @Test
    public void testRun_productionSkippedWhenSaving() throws GameActionException {
        // Given: Handler with saving state active
        when(rc.getType()).thenReturn(UnitType.LEVEL_ONE_PAINT_TOWER);
        when(rc.getID()).thenReturn(1);
        when(rc.getRoundNum()).thenReturn(5);
        when(rc.getChips()).thenReturn(1000);
        when(rc.getPaint()).thenReturn(200);
        when(rc.getLocation()).thenReturn(towerLocation);
        when(rc.readMessages(anyInt())).thenReturn(new Message[0]);
        try {
            doReturn(new RobotInfo[0]).when(rc).senseNearbyRobots(anyInt(), any(Team.class));
        } catch (GameActionException e) {
            // Mock setup - exception won't actually be thrown
        }
        RobotPlayer.savingChips = true;
        RobotPlayer.globalSplasherCount = 0;
        RobotPlayer.globalMopperCount = 0;

        // When: run() is called
        handler.run(rc);

        // Then: Tower-specific logic executes but production is skipped
        verify(rc, atLeastOnce()).setIndicatorString(anyString());
        // Production manager should not be called (we can't easily verify this without mocking the manager)
        // But we can verify that indicator is set, which happens in tower-specific logic
    }

    /**
     * Test: Given a PaintTowerHandler with paint < 300,
     * when run() is called, then production exits early and tower-specific logic executes.
     */
    @Test
    public void testRun_paintSavingEarlyExit() throws GameActionException {
        // Given: Handler with low paint
        when(rc.getType()).thenReturn(UnitType.LEVEL_ONE_PAINT_TOWER);
        when(rc.getID()).thenReturn(1);
        when(rc.getRoundNum()).thenReturn(5);
        when(rc.getChips()).thenReturn(3000);
        when(rc.getPaint()).thenReturn(200); // < 300
        when(rc.getLocation()).thenReturn(towerLocation);
        when(rc.readMessages(anyInt())).thenReturn(new Message[0]);
        try {
            doReturn(new RobotInfo[0]).when(rc).senseNearbyRobots(anyInt(), any(Team.class));
        } catch (GameActionException e) {
            // Mock setup - exception won't actually be thrown
        }
        RobotPlayer.savingChips = false;
        RobotPlayer.globalSplasherCount = 10; // Quota met
        RobotPlayer.globalMopperCount = 5; // Quota met

        // When: run() is called
        handler.run(rc);

        // Then: Indicator is set (early exit path)
        verify(rc, atLeastOnce()).setIndicatorString(anyString());
    }
}

