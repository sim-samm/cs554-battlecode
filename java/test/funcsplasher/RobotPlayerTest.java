package funcsplasher;

import static org.junit.Assert.*;
import org.junit.Test;

public class RobotPlayerTest {

	@Test
	public void testSanity() {
		assertEquals(2, 1+1);
	}

	@Test
	public void testSplasherConstants() {
		// Test that our constants are properly defined
		assertEquals(50, RobotPlayer.SPLASHER_ATTACK_COST);
		assertEquals(50, RobotPlayer.SPLASHER_ATTACK_COOLDOWN);
		assertEquals(2, RobotPlayer.SPLASHER_ATTACK_RANGE);
		assertEquals(100, RobotPlayer.SPLASHER_DAMAGE);
		assertEquals(20, RobotPlayer.SPLASHER_VISION_RADIUS_SQUARED);
		assertEquals(300, RobotPlayer.SPLASHER_PAINT_CAPACITY);
		assertEquals(50, RobotPlayer.LOW_PAINT_THRESHOLD);
		assertEquals(17500, RobotPlayer.BYTECODE_LIMIT);
		assertEquals(10, RobotPlayer.MOVEMENT_COOLDOWN);
		assertEquals(10, RobotPlayer.COOLDOWN_LIMIT);
	}

}
