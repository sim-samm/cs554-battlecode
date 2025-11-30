package robotplayer.tower;

import robotplayer.RobotPlayer;

import static robotplayer.tower.MessageConstants.*;

/**
 * Enum representing count types for message protocol.
 * Serves as single source of truth for message integer to unit/tower type mapping.
 */
public enum CountType {
    SPLASHER(SPLASHER_BASE, SPLASHER_MIN, SPLASHER_MAX, "SPLASHER"),
    MOPPER(MOPPER_BASE, MOPPER_MIN, MOPPER_MAX, "MOPPER"),
    MONEY_TOWER(MONEY_TOWER_BASE, MONEY_TOWER_MIN, MONEY_TOWER_MAX, "TOWER"),
    PAINT_TOWER(PAINT_TOWER_BASE, PAINT_TOWER_MIN, PAINT_TOWER_MAX, "TOWER"),
    DEFENSE_TOWER(DEFENSE_TOWER_BASE, DEFENSE_TOWER_MIN, DEFENSE_TOWER_MAX, "TOWER");
    
    private final int baseValue;
    private final int minValue;
    private final int maxValue;
    private final String countTypeName;
    
    CountType(int baseValue, int minValue, int maxValue, String countTypeName) {
        this.baseValue = baseValue;
        this.minValue = minValue;
        this.maxValue = maxValue;
        this.countTypeName = countTypeName;
    }
    
    public int getBaseValue() {
        return baseValue;
    }
    
    public int getMinValue() {
        return minValue;
    }
    
    public int getMaxValue() {
        return maxValue;
    }
    
    public String getCountTypeName() {
        return countTypeName;
    }
    
    /**
     * Update the corresponding global count in RobotPlayer.
     * @param msgValue Message value
     * @param senderID Sender ID
     * @param towerID Tower ID
     * @param roundNum Round number
     * @return New global count value, or current if not updated
     */
    public int updateGlobalCount(int msgValue, int senderID, int towerID, int roundNum) {
        int countFromMessage = msgValue - baseValue;
        int currentGlobalCount = getCurrentGlobalCount();
        
        if (countFromMessage > currentGlobalCount) {
            System.out.println("[" + countTypeName + "_COUNT] Tower #" + towerID + 
                             " updated global " + countTypeName + " count from message: " + 
                             countFromMessage + " (from #" + senderID + " at round " + roundNum + ")");
            setGlobalCount(countFromMessage);
            return countFromMessage;
        }
        return currentGlobalCount;
    }
    
    /**
     * Get the current global count for this count type.
     */
    private int getCurrentGlobalCount() {
        switch (this) {
            case SPLASHER:
                return RobotPlayer.globalSplasherCount;
            case MOPPER:
                return RobotPlayer.globalMopperCount;
            case MONEY_TOWER:
                return RobotPlayer.globalMoneyTowerCount;
            case PAINT_TOWER:
                return RobotPlayer.globalPaintTowerCount;
            case DEFENSE_TOWER:
                return RobotPlayer.globalDefenseTowerCount;
            default:
                return -1;
        }
    }
    
    /**
     * Set the global count for this count type.
     */
    private void setGlobalCount(int count) {
        switch (this) {
            case SPLASHER:
                RobotPlayer.globalSplasherCount = count;
                break;
            case MOPPER:
                RobotPlayer.globalMopperCount = count;
                break;
            case MONEY_TOWER:
                RobotPlayer.globalMoneyTowerCount = count;
                break;
            case PAINT_TOWER:
                RobotPlayer.globalPaintTowerCount = count;
                break;
            case DEFENSE_TOWER:
                RobotPlayer.globalDefenseTowerCount = count;
                break;
        }
    }
    
    /**
     * Determine the CountType from a message value.
     * Uses MessageConstants for all boundary checks (no hardcoded numbers).
     * @param msgValue Message value to check
     * @return Appropriate CountType enum or null if out of range
     */
    public static CountType fromMessageValue(int msgValue) {
        if (msgValue >= COUNT_UPDATE_MIN && msgValue < COUNT_UPDATE_MAX) {
            for (CountType type : values()) {
                if (msgValue >= type.minValue && msgValue < type.maxValue) {
                    return type;
                }
            }
        }
        return null;
    }
}

