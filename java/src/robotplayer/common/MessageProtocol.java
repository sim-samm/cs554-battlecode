package robotplayer.common;

import static robotplayer.tower.MessageConstants.*;

/**
 * Utility class for message protocol encoding and decoding.
 * Provides static methods to encode/decode count messages and check message types.
 * 
 * This is a utility class and cannot be instantiated.
 */
public final class MessageProtocol {
    
    /**
     * Private constructor to prevent instantiation.
     * This is a utility class and should not be instantiated.
     */
    private MessageProtocol() {
        throw new AssertionError("Utility class cannot be instantiated");
    }
    
    /**
     * Encode a count message by adding count to base value.
     * @param base Base message value (e.g., SPLASHER_BASE = 4000)
     * @param count Count value to encode
     * @return Encoded message value (base + count)
     */
    public static int encodeCountMessage(int base, int count) {
        return base + count;
    }
    
    /**
     * Decode a count message by subtracting base from message value.
     * @param messageValue Encoded message value
     * @param base Base message value (e.g., SPLASHER_BASE = 4000)
     * @return Decoded count value (messageValue - base)
     */
    public static int decodeCountMessage(int messageValue, int base) {
        return messageValue - base;
    }
    
    /**
     * Check if a message value is a control message (SAVE_CHIPS, STOP_SAVING, TOWER_BUILT).
     * @param value Message value to check
     * @return true if value is a control message
     */
    public static boolean isControlMessage(int value) {
        return value == SAVE_CHIPS || value == STOP_SAVING || value == TOWER_BUILT;
    }
    
    /**
     * Check if a message value is a count update message (4000-8999).
     * @param value Message value to check
     * @return true if value is in count update range
     */
    public static boolean isCountUpdateMessage(int value) {
        return value >= COUNT_UPDATE_MIN && value < COUNT_UPDATE_MAX;
    }
    
    /**
     * Check if a message value is a spawn counter message (0-999).
     * @param value Message value to check
     * @return true if value is in spawn counter range
     */
    public static boolean isSpawnCounterMessage(int value) {
        return value >= SPAWN_COUNTER_MIN && value < SPAWN_COUNTER_MAX;
    }
}

