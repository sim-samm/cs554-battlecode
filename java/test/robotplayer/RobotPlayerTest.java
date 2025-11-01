package robotplayer;

import static org.junit.Assert.assertEquals;
import org.junit.Test;

/*
 * Test file for the Mopper player
 */
public class RobotPlayerTest {

    @Test
	public void testSanity() {
		assertEquals(2, 1+1);
	}

    /*
     * Tests TBD
     */
    @Test
    public void testSpawn() {
        assertEquals(50, RobotPlayer.hp);
        assertEquals(100, RobotPlayer.paintCapacity);
        assertEquals(100, RobotPlayer.paintCost);
        assertEquals(300, RobotPlayer.moneyCost);
        
    }

}
