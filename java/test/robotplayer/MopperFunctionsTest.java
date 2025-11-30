package robotplayer;

import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

import org.junit.Test;

import battlecode.common.*;

public class MopperFunctionsTest {

    /**
     * This function was replicated from SoldierFunctionsTest.java
     * It is used to create mock robot information.
     * 
     * Original comments
     * 
     * Helper method to create a mock RobotInfo with fields set via reflection.
     * With mockito-inline, we can mock final classes and fields.
     */
    private RobotInfo createMockRobotInfo(MapLocation location, UnitType type, Team team) {
        RobotInfo robot = mock(RobotInfo.class, withSettings().lenient());
        try {
            // Use reflection to set final fields - mockito-inline allows this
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

    @Test
	public void testSanity() {
		assertEquals(2, 1+1);
	}

    @Test
    public void testConstants() {
        assertEquals(10, MopperFunctions.ATTACK_COOLDOWN_LIMIT);
        assertEquals(10, MopperFunctions.MOVEMENT_COOLDOWN_LIMIT);
    }


    @Test
    public void testMopperFunctionsNotNull() {
        MopperFunctions func = new MopperFunctions();
        assertNotNull(func);
    }


    /*
     * Test that a Mopper can transfer paint to allies
     * Based on test code from SoldierFunctionsTest.java
     * 
     */
    @Test
    public void testMopperCanTransferPaint() throws GameActionException {
        // mock the robot controller
        RobotController rc = mock(RobotController.class);

        // create the location of an ally soldier
        MapLocation soldierLoc = new MapLocation(10, 10);
        RobotInfo mockSoldier = createMockRobotInfo(soldierLoc, UnitType.SOLDIER, Team.A);

        // define a mock robot list
        RobotInfo [] robots = {mockSoldier};

        // Determine conditions to allow paint transfer
        int paint_to_transfer = 50;
        
        // Use mutable variables to track paint amounts that can be updated by transferPaint
        int[] mopperPaint = {100}; // mopper starts with 100 paint
        int[] soldierPaint = {90}; // soldier starts with 90 paint
        
        when(rc.isActionReady()).thenReturn(true);      // mopper is able to do something
        when(rc.getActionCooldownTurns()).thenReturn(1); // cooldown is 1
        when(rc.getTeam()).thenReturn(Team.A); // mopper and soldier are on Team A
        when(rc.getLocation()).thenReturn(new MapLocation(9, 10)); // mopper is next to the soldier (distance 1, within range)
        when(rc.getPaint()).thenAnswer(invocation -> mopperPaint[0]); // mopper's paint amount
        when(rc.senseNearbyRobots(2, Team.A)).thenReturn(robots); // mopper senses the soldier within range 2
        when(rc.canTransferPaint(soldierLoc, paint_to_transfer)).thenReturn(true); // mopper can transfer 50 paint to the soldier
        
        // Mock transferPaint to actually update paint amounts
        doAnswer(invocation -> {
            MapLocation loc = invocation.getArgument(0);
            int amount = invocation.getArgument(1);
            if (loc.equals(soldierLoc)) {
                mopperPaint[0] -= amount; // mopper loses paint
                soldierPaint[0] += amount; // soldier gains paint
            }
            return null;
        }).when(rc).transferPaint(soldierLoc, paint_to_transfer);
        
        // confirm the soldier is on the same team as the mopper and has less than 50% of its paint available
        when(robots[0].getTeam()).thenReturn(Team.A); // get the soldier's team
        when(robots[0].getType()).thenReturn(UnitType.SOLDIER); // allied robot is a soldier
        when(robots[0].getLocation()).thenReturn(soldierLoc); // get the soldier's location
        when(robots[0].getPaintAmount()).thenAnswer(invocation -> soldierPaint[0]); // soldier's paint amount (updates after transfer)

        // call the function to transfer paint to ally
        MopperFunctions.transferPaintToAlly(rc);

        // verify the results are correct
        // confirm that the mopper attempted to check that it can transfer paint
        verify(rc, times(1)).canTransferPaint(soldierLoc, paint_to_transfer);
        assertTrue(rc.canTransferPaint(soldierLoc, paint_to_transfer));

        // confirm that the mopper actually transferred 50 paint from itself to the allied soldier
        verify(rc, times(1)).transferPaint(soldierLoc, paint_to_transfer);
        assertEquals(50, mopperPaint[0]); // mopper should have 50 paint left (100 - 50)
        assertEquals(140, soldierPaint[0]); // soldier should now have 140 paint (90 + 50)
    }
}
