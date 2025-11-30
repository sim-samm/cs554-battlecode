package robotplayer.tower;

/**
 * Handles receiving and updating count messages (4000-8999).
 */
public class TowerCountUpdater {
    
    /**
     * Handle count update messages (4000-8999) using CountType enum.
     * @param msgValue Message value
     * @param senderID ID of the message sender
     * @param towerID ID of the tower
     * @param roundNum Current round number
     */
    public void handleCountUpdateMessage(int msgValue, int senderID, int towerID, int roundNum) {
        CountType countType = CountType.fromMessageValue(msgValue);
        if (countType != null) {
            countType.updateGlobalCount(msgValue, senderID, towerID, roundNum);
        }
    }
}

