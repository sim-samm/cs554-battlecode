package robotplayer;

import battlecode.common.*;
import org.junit.Test;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

public class PaintTowerFunctionsTest {

    @Test
    public void testRunPaintTower_upgradesWhenEnoughChips() throws Exception {
        // Reset static field before each test to ensure test independence
        // (present in your actual PaintTowerFunctions.java)
        java.lang.reflect.Field field = PaintTowerFunctions.class.getDeclaredField("savingTurns");
        field.setAccessible(true);
        field.setInt(null, 0);

        RobotController rc = mock(RobotController.class);
        MapLocation loc = mock(MapLocation.class);

        when(rc.getType()).thenReturn(UnitType.LEVEL_ONE_PAINT_TOWER); // tower can upgrade
        when(rc.getChips()).thenReturn(2000); // greater than 1500
        when(rc.getLocation()).thenReturn(loc);
        when(rc.canUpgradeTower(loc)).thenReturn(true);

        PaintTowerFunctions.runPaintTowerRobotController(rc, false);

        verify(rc, atLeastOnce()).upgradeTower(loc);
        verify(rc, atLeastOnce()).setIndicatorString(anyString());
    }

    @Test
    public void testRunPaintTower_respectsSaveSignal() throws Exception {
        // Reset static field before test
        java.lang.reflect.Field field = PaintTowerFunctions.class.getDeclaredField("savingTurns");
        field.setAccessible(true);
        field.setInt(null, 0);

        RobotController rc = mock(RobotController.class);
        MapLocation loc = mock(MapLocation.class);

        when(rc.getType()).thenReturn(UnitType.LEVEL_ONE_PAINT_TOWER);
        when(rc.getChips()).thenReturn(2000);
        when(rc.getLocation()).thenReturn(loc);
        when(rc.canUpgradeTower(loc)).thenReturn(true);

        // Passing true triggers saving logic, upgrade should not happen on this call
        PaintTowerFunctions.runPaintTowerRobotController(rc, true);

        verify(rc, never()).upgradeTower(loc);
        verify(rc, atLeastOnce()).setIndicatorString(anyString());
    }
}
