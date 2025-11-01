package robotplayer;

import static org.junit.Assert.assertEquals;
import org.junit.Test;

public class MopperFunctionsTest {
    @Test
	public void testSanity() {
		assertEquals(2, 1+1);
	}

    @Test
    public void testConstants() {
        assertEquals(10, MopperFunctions.ATTACK_COOLDOWN_LIMIT);
        assertEquals(10, MopperFunctions.MOVEMENT_COOLDOWN_LIMIT);
    }
}
