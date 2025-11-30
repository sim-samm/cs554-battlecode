package robotplayer;

import battlecode.common.*;
import org.junit.Before;
import org.junit.Test;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

/**
 * Test suite for PaintTowerHandler (migrated from PaintTowerFunctionsTest).
 * Tests upgrade logic and saving state respect in the new handler-based architecture.
 */
public class PaintTowerFunctionsTest {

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

    @Test
    public void testRunPaintTower_upgradesWhenEnoughChips() throws Exception {
        // Given: Tower at level 1 with sufficient chips (>= 3000 for L1->L2 upgrade)
        when(rc.getType()).thenReturn(UnitType.LEVEL_ONE_PAINT_TOWER);
        when(rc.getChips()).thenReturn(3000); // >= 3000 (2500 + 500 buffer)
        when(rc.canUpgradeTower(towerLocation)).thenReturn(true);
        RobotPlayer.savingChips = false;

        // When: runTowerSpecificLogic is called
        handler.runTowerSpecificLogic(rc);

        // Then: Upgrade is attempted and indicator is updated
        verify(rc, atLeastOnce()).upgradeTower(towerLocation);
        verify(rc, atLeastOnce()).setIndicatorString(anyString());
    }

    @Test
    public void testRunPaintTower_respectsSaveSignal() throws Exception {
        // Given: Tower at level 1 with chips < upgrade threshold and saving state active
        when(rc.getType()).thenReturn(UnitType.LEVEL_ONE_PAINT_TOWER);
        when(rc.getChips()).thenReturn(2000); // < 3000 required, so respects saving state
        RobotPlayer.savingChips = true;

        // When: runTowerSpecificLogic is called (first call sets savingTurns, second respects it)
        handler.runTowerSpecificLogic(rc);
        handler.runTowerSpecificLogic(rc);

        // Then: No upgrade is attempted, only indicator is updated
        verify(rc, never()).upgradeTower(towerLocation);
        verify(rc, atLeastOnce()).setIndicatorString(anyString());
    }
}
