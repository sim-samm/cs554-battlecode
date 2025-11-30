package robotplayer;

import battlecode.common.*;

import java.util.Random;

/**
 * COMBINED CODE THAT INCLUDES MODIFIED CODE FOR ALL THREE ROBOTS
 */

/**
 * RobotPlayer is the class that describes your main robot strategy.
 * The run() method inside this class is like your main function: this is what we'll call once your robot
 * is created!
 */
public class RobotPlayer {
    /**
     * We will use this variable to count the number of turns this robot has been alive.
     * You can use static variables like this to save any information you want. Keep in mind that even though
     * these variables are static, in Battlecode they aren't actually shared between your robots.
     */
    static int turnCount = 0;

    /**
     * Counter to track which robot type to spawn next in round-robin fashion.
     * 0 = SOLDIER, 1 = MOPPER, 2 = SPLASHER
     * Note: This is per-tower, but we'll use messages to coordinate globally
     */
    static int spawnIndex = 0;
    
    /**
     * Global spawn counter tracked via messages.
     * Towers broadcast the next spawn index after building.
     */
    public static int globalSpawnCounter = -1;

    /**
     * Tower saving state: tracks whether tower should halt production to save chips.
     * Set to true when receiving SAVE_CHIPS message (value 1111).
     * Set to false when chips >= 1400 (buffer safety mechanism - protects 1000 chips needed for construction).
     * Note: Static variables in Battlecode are NOT shared between robots - each robot has its own copy.
     */
    public static boolean savingChips = false;

    /**
     * Last round when TOWER_BUILT message was relayed by this tower.
     * Used for deduplication to prevent multiple relays in the same round (conserves message budget).
     * Note: Static variables in Battlecode are NOT shared between robots - each robot has its own copy.
     */
    public static int lastTowerBuiltRound = -1;

    /**
     * Best estimate of global Splasher count from messages.
     * Messages with values 4000-4999 contain Splasher count updates.
     * Each tower maintains its own estimate based on received messages.
     * Note: Static variables in Battlecode are NOT shared between robots - each robot has its own copy.
     */
    public static int globalSplasherCount = -1;

    /**
     * Best estimate of global Mopper count from messages.
     * Messages with values 5000-5999 contain Mopper count updates.
     * Each tower maintains its own estimate based on received messages.
     * Note: Static variables in Battlecode are NOT shared between robots - each robot has its own copy.
     */
    public static int globalMopperCount = -1;

    /**
     * Best estimate of global Money Tower count from messages.
     * Messages with values 6000-6999 contain Money Tower count updates.
     * Each robot maintains its own estimate based on received messages.
     * Note: Static variables in Battlecode are NOT shared between robots - each robot has its own copy.
     * Initialized to 1 to reflect the starting Money Tower (Level 2) that each team begins with.
     */
    public static int globalMoneyTowerCount = 1;

    /**
     * Best estimate of global Paint Tower count from messages.
     * Messages with values 7000-7999 contain Paint Tower count updates.
     * Each robot maintains its own estimate based on received messages.
     * Note: Static variables in Battlecode are NOT shared between robots - each robot has its own copy.
     * Initialized to 1 to reflect the starting Paint Tower (Level 2) that each team begins with.
     */
    public static int globalPaintTowerCount = 1;

    /**
     * Best estimate of global Defense Tower count from messages.
     * Messages with values 8000-8999 contain Defense Tower count updates.
     * Each robot maintains its own estimate based on received messages.
     * Note: Static variables in Battlecode are NOT shared between robots - each robot has its own copy.
     * Initialized to 0 as teams start with no Defense Towers.
     */
    public static int globalDefenseTowerCount = 0;

    /**
     * Flag to track if this tower has already broadcasted its type count.
     * Used to ensure newly built towers broadcast their type count on first turn.
     * Note: Static variables in Battlecode are NOT shared between robots - each robot has its own copy.
     */
    public static boolean hasBroadcastedTowerType = false;

    /**
     * Get the current global Money Tower count.
     * @return Best estimate of global Money Tower count (defaults to 1, reflecting starting state)
     */
    public static int getGlobalMoneyTowerCount() {
        return globalMoneyTowerCount;
    }

    /**
     * Get the current global Paint Tower count.
     * @return Best estimate of global Paint Tower count (defaults to 1, reflecting starting state)
     */
    public static int getGlobalPaintTowerCount() {
        return globalPaintTowerCount;
    }

    /**
     * Get the current global Defense Tower count.
     * @return Best estimate of global Defense Tower count (defaults to 0, reflecting starting state)
     */
    public static int getGlobalDefenseTowerCount() {
        return globalDefenseTowerCount;
    }

    /**
     * Set the global Money Tower count.
     * Used by SoldierTowerCountManager to update counts after tower completion.
     * @param count The new count value
     */
    public static void setGlobalMoneyTowerCount(int count) {
        globalMoneyTowerCount = count;
    }

    /**
     * Set the global Paint Tower count.
     * Used by SoldierTowerCountManager to update counts after tower completion.
     * @param count The new count value
     */
    public static void setGlobalPaintTowerCount(int count) {
        globalPaintTowerCount = count;
    }

    /**
     * Set the global Defense Tower count.
     * Used by SoldierTowerCountManager to update counts after tower completion.
     * @param count The new count value
     */
    public static void setGlobalDefenseTowerCount(int count) {
        globalDefenseTowerCount = count;
    }

    /**
     * Mopper utility quota - minimum number of Moppers to maintain for cleanup and paint transfer.
     * Moppers should only be built if count falls below this threshold.
     */
    private static final int MOPPER_UTILITY_QUOTA = 3;
    
    /**
     * Soldier utility quota - minimum number of Soldiers to maintain for tower building.
     * Soldiers should only be built if count falls below this threshold.
     */
    private static final int SOLDIER_UTILITY_QUOTA = 2;


    /*
     * STATS for the mopper
     */
    static int hp = 50;
    static int paintCapacity = 100;
    static int paintCost = 100;
    static int moneyCost = 300;

    // Attack stats
    static int attackCost = 0;
    static float attackRadius = 2^(1/2); // Needs to be a float since mopper has an attack radius of sqrt(2)
    static int attackDamage = 10;
    static int attackCooldown = 30;

    /**
     * A random number generator.
     * We will use this RNG to make some random moves. The Random class is provided by the java.util.Random
     * import at the top of this file. Here, we *seed* the RNG with a constant number (6147); this makes sure
     * we get the same sequence of numbers every time this code is run. This is very useful for debugging!
     */
    public static final Random rng = new Random(6147);


    /**
     * run() is the method that is called when a robot is instantiated in the Battlecode world.
     * It is like the main function for your robot. If this method returns, the robot dies!
     *
     * @param rc  The RobotController object. You use it to perform actions from this robot, and to get
     *            information on its current status. Essentially your portal to interacting with the world.
     **/
    @SuppressWarnings("unused")
    public static void run(RobotController rc) throws GameActionException {
        // Hello world! Standard output is very useful for debugging.
        // Everything you say here will be directly viewable in your terminal when you run a match!

        // You can also use indicators to save debug notes in replays.
        //rc.setIndicatorString("Mopper is active and ready to mop up the field!");

        while (true) {
            // This code runs during the entire lifespan of the robot, which is why it is in an infinite
            // loop. If we ever leave this loop and return from run(), the robot dies! At the end of the
            // loop, we call Clock.yield(), signifying that we've done everything we want to do.

            turnCount += 1;  // We have now been alive for one more turn!

            // Try/catch blocks stop unhandled exceptions, which cause your robot to explode.
            try {
                // The same run() function is called for every robot on your team, even if they are
                // different types. Here, we separate the control depending on the UnitType, so we can
                // use different strategies on different robots. If you wish, you are free to rewrite
                // this into a different control structure!
                switch (rc.getType()){
                    case SOLDIER: 
                        UnitHandler handler = UnitHandlerFactory.create(rc);
                        if (handler != null) {
                            handler.run(rc);
                        }
                        break; 
                    case MOPPER: runMopper(rc); break;
                    case SPLASHER: runSplasher(rc); break;
                    case LEVEL_ONE_PAINT_TOWER:
                    case LEVEL_TWO_PAINT_TOWER:
                    case LEVEL_THREE_PAINT_TOWER:
                        UnitHandler towerHandler = UnitHandlerFactory.create(rc);
                        if (towerHandler != null) {
                            towerHandler.run(rc);
                        }
                        break;
                    case LEVEL_ONE_MONEY_TOWER:
                    case LEVEL_TWO_MONEY_TOWER:
                    case LEVEL_THREE_MONEY_TOWER:
                        UnitHandler moneyTowerHandler = UnitHandlerFactory.create(rc);
                        if (moneyTowerHandler != null) {
                            moneyTowerHandler.run(rc);
                        }
                        break;
                    default: runTower(rc); break;
                    }
                //}
			// switch (rc.getType()){
    		// 		case SOLDIER: runSoldier(rc); break; 
    		// 		case MOPPER: runMopper(rc); break;
    		// 		case SPLASHER: runSplasher(rc); break;
    		// 		// Defense towers
    		// 		case LEVEL_ONE_DEFENSE_TOWER:
    		// 		case LEVEL_TWO_DEFENSE_TOWER:
    		// 		case LEVEL_THREE_DEFENSE_TOWER:
        	// 			runDefenseTower(rc);
        	// 			break;
    		// 		// Other towers (money and paint)
    		// 		case LEVEL_ONE_MONEY_TOWER:
    		// 		case LEVEL_TWO_MONEY_TOWER:
    		// 		case LEVEL_THREE_MONEY_TOWER:
    		// 		case LEVEL_ONE_PAINT_TOWER:
    		// 		case LEVEL_TWO_PAINT_TOWER:
    		// 		case LEVEL_THREE_PAINT_TOWER:
        	// 			runResourceTower(rc);
        	// 			break;
    		// 		default: 
        	// 			runTower(rc); 
        	// 			break;
			// }
		    }
             	catch (GameActionException e) {
                // Oh no! It looks like we did something illegal in the Battlecode world. You should
                // handle GameActionExceptions judiciously, in case unexpected events occur in the game
                // world. Remember, uncaught exceptions cause your robot to explode!
                System.out.println("GameActionException");
                e.printStackTrace();

            	} catch (Exception e) {
                // Oh no! It looks like our code tried to do something bad. This isn't a
                // GameActionException, so it's more likely to be a bug in our code.
                System.out.println("Exception");
                e.printStackTrace();

            	} finally {
                // Signify we've done everything we want to do, thereby ending our turn.
                // This will make our code wait until the next turn, and then perform this loop again.
                Clock.yield();
            }
            // End of loop: go back to the top. Clock.yield() has ended, so it's time for another turn!
        }

        // Your code should never reach here (unless it's intentional)! Self-destruction imminent...
    }

    /**
     * Calculate the next spawn index from the global counter.
     * @param globalCounter The global spawn counter
     * @return The spawn index (0, 1, or 2)
     */
    public static int calculateNextSpawnIndex(int globalCounter) {
        return globalCounter % 3;
    }

    /**
     * Get the UnitType for a given spawn index.
     * Mapping: 0 = SPLASHER, 1 = SOLDIER, 2 = MOPPER
     * @param spawnIndex The spawn index (0, 1, or 2)
     * @return The UnitType corresponding to the spawn index
     */
    public static UnitType getUnitTypeForSpawnIndex(int spawnIndex) {
        switch (spawnIndex) {
            case 0:
                return UnitType.SPLASHER;
            case 1:
                return UnitType.SOLDIER;
            case 2:
                return UnitType.MOPPER;
            default:
                // Should not happen, but return SPLASHER as default
                return UnitType.SPLASHER;
        }
    }

    /**
     * Get the name string for a given spawn index.
     * @param spawnIndex The spawn index (0, 1, or 2)
     * @return The name string for the spawn index
     */
    private static String getTypeNameForSpawnIndex(int spawnIndex) {
        switch (spawnIndex) {
            case 0:
                return "SPLASHER";
            case 1:
                return "SOLDIER";
            case 2:
                return "MOPPER";
            default:
                return "UNKNOWN";
        }
    }

    /**
     * Count nearby allied Splashers within sensor range.
     * @param rc The RobotController instance
     * @return Count of nearby allied Splashers
     */
    private static int countNearbySplashers(RobotController rc) throws GameActionException {
        int count = 0;
        RobotInfo[] nearbyRobots = rc.senseNearbyRobots(-1, rc.getTeam());
        for (RobotInfo robot : nearbyRobots) {
            if (robot.type == UnitType.SPLASHER) {
                count++;
            }
        }
        return count;
    }

    /**
     * Count nearby allied Moppers within sensor range.
     * @param rc The RobotController instance
     * @return Count of nearby allied Moppers
     */
    private static int countNearbyMoppers(RobotController rc) throws GameActionException {
        int count = 0;
        RobotInfo[] nearbyRobots = rc.senseNearbyRobots(-1, rc.getTeam());
        for (RobotInfo robot : nearbyRobots) {
            if (robot.type == UnitType.MOPPER) {
                count++;
            }
        }
        return count;
    }
    
    /**
     * Count nearby allied Soldiers within sensor range.
     * @param rc The RobotController instance
     * @return Count of nearby allied Soldiers
     */
    private static int countNearbySoldiers(RobotController rc) throws GameActionException {
        int count = 0;
        RobotInfo[] nearbyRobots = rc.senseNearbyRobots(-1, rc.getTeam());
        for (RobotInfo robot : nearbyRobots) {
            if (robot.type == UnitType.SOLDIER) {
                count++;
            }
        }
        return count;
    }

    /**
     * Count nearby allied towers.
     * @param rc The RobotController instance
     * @return Count of nearby allied towers
     */
    private static int countNearbyTowers(RobotController rc) throws GameActionException {
        int count = 0;
        RobotInfo[] nearbyRobots = rc.senseNearbyRobots(-1, rc.getTeam());
        for (RobotInfo robot : nearbyRobots) {
            UnitType type = robot.type;
            boolean isTower = type == UnitType.LEVEL_ONE_PAINT_TOWER ||
                            type == UnitType.LEVEL_TWO_PAINT_TOWER ||
                            type == UnitType.LEVEL_THREE_PAINT_TOWER ||
                            type == UnitType.LEVEL_ONE_MONEY_TOWER ||
                            type == UnitType.LEVEL_TWO_MONEY_TOWER ||
                            type == UnitType.LEVEL_THREE_MONEY_TOWER ||
                            type == UnitType.LEVEL_ONE_DEFENSE_TOWER ||
                            type == UnitType.LEVEL_TWO_DEFENSE_TOWER ||
                            type == UnitType.LEVEL_THREE_DEFENSE_TOWER;
            if (isTower) {
                count++;
            }
        }
        return count;
    }

    /**
     * Count nearby Money towers (all levels).
     * @param rc The RobotController instance
     * @return Count of nearby Money towers
     */
    private static int countNearbyMoneyTowers(RobotController rc) throws GameActionException {
        int count = 0;
        RobotInfo[] nearbyRobots = rc.senseNearbyRobots(-1, rc.getTeam());
        for (RobotInfo robot : nearbyRobots) {
            UnitType type = robot.type;
            if (type == UnitType.LEVEL_ONE_MONEY_TOWER ||
                type == UnitType.LEVEL_TWO_MONEY_TOWER ||
                type == UnitType.LEVEL_THREE_MONEY_TOWER) {
                count++;
            }
        }
        return count;
    }

    /**
     * Count nearby Paint towers (all levels).
     * @param rc The RobotController instance
     * @return Count of nearby Paint towers
     */
    private static int countNearbyPaintTowers(RobotController rc) throws GameActionException {
        int count = 0;
        RobotInfo[] nearbyRobots = rc.senseNearbyRobots(-1, rc.getTeam());
        for (RobotInfo robot : nearbyRobots) {
            UnitType type = robot.type;
            if (type == UnitType.LEVEL_ONE_PAINT_TOWER ||
                type == UnitType.LEVEL_TWO_PAINT_TOWER ||
                type == UnitType.LEVEL_THREE_PAINT_TOWER) {
                count++;
            }
        }
        return count;
    }

    /**
     * Count nearby Defense towers (all levels).
     * @param rc The RobotController instance
     * @return Count of nearby Defense towers
     */
    private static int countNearbyDefenseTowers(RobotController rc) throws GameActionException {
        int count = 0;
        RobotInfo[] nearbyRobots = rc.senseNearbyRobots(-1, rc.getTeam());
        for (RobotInfo robot : nearbyRobots) {
            UnitType type = robot.type;
            if (type == UnitType.LEVEL_ONE_DEFENSE_TOWER ||
                type == UnitType.LEVEL_TWO_DEFENSE_TOWER ||
                type == UnitType.LEVEL_THREE_DEFENSE_TOWER) {
                count++;
            }
        }
        return count;
    }

    /**
     * Calculate the minimum Splasher quota based on tower count and game state.
     * Quota formula: 1-2 Splashers per tower, with dynamic adjustments for late game and large maps.
     * @param rc The RobotController instance
     * @return Minimum number of Splashers that should be maintained
     */
    private static int calculateMinimumSplasherQuota(RobotController rc) throws GameActionException {
        int towerCount = countNearbyTowers(rc);
        // Base quota: at least 1 per tower, minimum 1
        int baseQuota = Math.max(1, towerCount);
        
        // Dynamic adjustments
        int dynamicAdjustment = 0;
        int roundNum = rc.getRoundNum();
        
        // Late game boost: increase quota after round 500
        if (roundNum > 500) {
            dynamicAdjustment += 1;
        }
        
        // Large map boost: increase quota for larger maps
        int mapWidth = rc.getMapWidth();
        int mapHeight = rc.getMapHeight();
        int mapSize = mapWidth * mapHeight;
        int largeMapThreshold = 400; // Adjust based on typical map sizes
        if (mapSize > largeMapThreshold) {
            dynamicAdjustment += 1;
        }
        
        return baseQuota + dynamicAdjustment;
    }

    /**
     * Get the current Splasher count using local sensing and message-based estimates.
     * Combines nearby Splashers with global count from messages for best estimate.
     * @param rc The RobotController instance
     * @return Best estimate of current Splasher count
     */
    private static int getCurrentSplasherCount(RobotController rc) throws GameActionException {
        int nearbyCount = countNearbySplashers(rc);
        
        // If we have a global count from messages, use the maximum of local and global
        // This ensures we don't underestimate due to sensing limitations
        if (globalSplasherCount >= 0) {
            return Math.max(nearbyCount, globalSplasherCount);
        }
        
        // If no global count available, use local count
        return nearbyCount;
    }

    /**
     * Get the current global Mopper count using local sensing and message-based estimates.
     * Combines nearby Moppers with global count from messages for best estimate.
     * @param rc The RobotController instance
     * @return Best estimate of current global Mopper count
     */
    private static int getGlobalMopperCount(RobotController rc) throws GameActionException {
        int nearbyCount = countNearbyMoppers(rc);
        
        // If we have a global count from messages, use the maximum of local and global
        // This ensures we don't underestimate due to sensing limitations
        if (globalMopperCount >= 0) {
            return Math.max(nearbyCount, globalMopperCount);
        }
        
        // If no global count available, use local count
        return nearbyCount;
    }
    
    /**
     * Get the current global Soldier count using local sensing and message-based estimates.
     * Combines nearby Soldiers with global count from messages for best estimate.
     * @param rc The RobotController instance
     * @return Best estimate of current global Soldier count
     */
    private static int getGlobalSoldierCount(RobotController rc) throws GameActionException {
        int nearbyCount = countNearbySoldiers(rc);
        
        // If we have a global count from messages, use the maximum of local and global
        // This ensures we don't underestimate due to sensing limitations
        // Note: Currently no message-based Soldier count tracking, using local count only
        return nearbyCount;
    }

    /**
     * Calculate spawn index based on messages, location hash, and round number.
     * Updates globalSpawnCounter static variable.
     * @param rc RobotController instance
     * @param maxCounterFromMessages Maximum counter value from messages, or -1 if none
     * @param towerLoc Location of the tower
     * @param roundNum Current round number
     * @return The calculated spawn index (0, 1, or 2)
     */
    private static int calculateSpawnIndex(RobotController rc, int maxCounterFromMessages, MapLocation towerLoc, int roundNum) {
        // Use location-based offset to ensure different towers spawn different types on same round
        // This creates a distributed round-robin pattern across towers
        // Use a better hash function to ensure different towers get different offsets
        // Multiply by larger primes to reduce collisions
        int locationHash = ((towerLoc.x * 73856093) ^ (towerLoc.y * 19349663)) % 3;
        if (locationHash < 0) locationHash = -locationHash; // Ensure positive
        
        // Always use location-based offset to prevent all towers from syncing to same counter
        // This ensures different towers spawn different types on the same round
        // Strategy: Counter only advances after successful builds, not based on round number
        // This prevents counter from advancing when production is blocked
        int towerOffset = locationHash; // Each tower gets a unique offset (0, 1, or 2)
        
        // Determine base counter - prioritize messages, then use previous counter, only initialize if needed
        if (maxCounterFromMessages >= 0) {
            // We have messages - use the maximum counter from other towers
            // Round to nearest multiple of 3 to maintain alignment, then add location offset
            int messageBase = (maxCounterFromMessages / 3) * 3;
            globalSpawnCounter = messageBase + towerOffset;
            spawnIndex = calculateNextSpawnIndex(globalSpawnCounter);
        } else if (globalSpawnCounter >= 0) {
            // We have a previous counter - use it (it already includes location offset)
            // Counter is frozen when production is blocked, only advances after successful builds
            // Just recalculate spawn index from it
            spawnIndex = calculateNextSpawnIndex(globalSpawnCounter);
        } else {
            // First spawn - initialize counter with round number + location offset
            int baseCounter = roundNum * 3;
            spawnIndex = calculateNextSpawnIndex(baseCounter + towerOffset);
            globalSpawnCounter = baseCounter + towerOffset;
        }
        
        return spawnIndex;
    }

    /**
     * Build indicator string showing paint/chip status and quotas.
     * @param rc RobotController instance
     * @return Formatted indicator string
     */
    private static String buildIndicatorString(RobotController rc) throws GameActionException {
        int currentChipsForIndicator = rc.getChips();
        int currentPaintForIndicator = rc.getPaint();
        int splasherQuotaForIndicator = calculateMinimumSplasherQuota(rc);
        int splasherCountForIndicator = getCurrentSplasherCount(rc);
        int soldierCountForIndicator = getGlobalSoldierCount(rc);
        int mopperCountForIndicator = getGlobalMopperCount(rc);
        return String.format("Chips: %d | Paint: %d | Splasher: %d/%d | Soldier: %d/%d | Mopper: %d/%d | Saving: %s",
            currentChipsForIndicator, currentPaintForIndicator,
            splasherCountForIndicator, splasherQuotaForIndicator,
            soldierCountForIndicator, SOLDIER_UTILITY_QUOTA,
            mopperCountForIndicator, MOPPER_UTILITY_QUOTA,
            savingChips);
    }

    /**
     * Handle new tower broadcast for Level 1 towers.
     * Broadcasts tower type count immediately to propagate the update to all towers.
     * @param rc RobotController instance
     * @param towerID ID of the tower
     * @param roundNum Current round number
     */
    private static void handleNewTowerBroadcast(RobotController rc, int towerID, int roundNum) throws GameActionException {
        // New Tower Self-Broadcast: If this is a newly built tower (Level 1) and we haven't broadcasted yet,
        // broadcast our type count immediately to propagate the update to all towers
        // This ensures newly built towers immediately inform all other towers of their existence
        if (!hasBroadcastedTowerType) {
            UnitType towerType = rc.getType();
            int towerCountMessageValue = -1;
            boolean isNewTower = false;
            
            // Check if this is a Level 1 tower (newly built, not starting tower)
            if (towerType == UnitType.LEVEL_ONE_MONEY_TOWER) {
                isNewTower = true;
                // Get current count and add 1 for broadcast (this tower is now part of the count)
                // Use max to ensure we don't go below 1 (starting state)
                int currentMoneyCount = Math.max(globalMoneyTowerCount, 1);
                towerCountMessageValue = 6000 + (currentMoneyCount + 1);
            } else if (towerType == UnitType.LEVEL_ONE_PAINT_TOWER) {
                isNewTower = true;
                // Get current count and add 1 for broadcast (this tower is now part of the count)
                // Use max to ensure we don't go below 1 (starting state)
                int currentPaintCount = Math.max(globalPaintTowerCount, 1);
                towerCountMessageValue = 7000 + (currentPaintCount + 1);
            } else if (towerType == UnitType.LEVEL_ONE_DEFENSE_TOWER) {
                isNewTower = true;
                // Get current count and add 1 for broadcast (this tower is now part of the count)
                int currentDefenseCount = Math.max(globalDefenseTowerCount, 0);
                towerCountMessageValue = 8000 + (currentDefenseCount + 1);
            }
            
            // Broadcast if this is a newly built tower
            if (isNewTower && towerCountMessageValue >= 6000 && towerCountMessageValue < 9000) {
                try {
                    rc.broadcastMessage(towerCountMessageValue);
                    hasBroadcastedTowerType = true;
                    System.out.println("[TOWER_SELF_BROADCAST] Tower #" + towerID + " (newly built " + towerType + ") broadcasted type count update (value: " + towerCountMessageValue + ") at round " + roundNum);
                } catch (Exception e) {
                    System.out.println("[TOWER_SELF_BROADCAST] Tower #" + towerID + " failed to broadcast type count: " + e.getMessage());
                }
            } else {
                // Not a newly built tower (Level 2 or 3 starting tower) - mark as broadcasted to skip check
                hasBroadcastedTowerType = true;
            }
        }
    }

    /**
     * Handle SAVE_CHIPS message (1111).
     * @param rc RobotController instance
     */
    private static void handleSaveChipsMessage(RobotController rc) {
        if (!savingChips) {
            savingChips = true;
            try {
                rc.broadcastMessage(1111);
            } catch (Exception e) {
                // Silent fail - message propagation is best-effort
            }
        }
    }

    /**
     * Handle STOP_SAVING message (2222).
     */
    private static void handleStopSavingMessage() {
        if (savingChips) {
            savingChips = false;
        }
    }

    /**
     * Handle TOWER_BUILT message (3333).
     * @param rc RobotController instance
     * @param roundNum Current round number
     */
    private static void handleTowerBuiltMessage(RobotController rc, int roundNum) {
        int currentChipsForTowerBuilt = rc.getChips();
        boolean shouldRelay = (lastTowerBuiltRound != roundNum);
        
        if (savingChips) {
            savingChips = false;
        }
        
        if (shouldRelay) {
            try {
                rc.broadcastMessage(3333);
                lastTowerBuiltRound = roundNum;
            } catch (Exception e) {
                // Silent fail - message propagation is best-effort
            }
        }
        
        if (currentChipsForTowerBuilt >= 1000) {
            try {
                rc.broadcastMessage(2222);
            } catch (Exception e) {
                // Silent fail - message propagation is best-effort
            }
        }
    }

    /**
     * Handle control messages (SAVE_CHIPS, STOP_SAVING, TOWER_BUILT).
     * @param rc RobotController instance
     * @param msgValue Message value
     * @param roundNum Current round number
     */
    private static void handleControlMessage(RobotController rc, int msgValue, int roundNum) throws GameActionException {
        if (msgValue == 1111) {
            handleSaveChipsMessage(rc);
        } else if (msgValue == 2222) {
            handleStopSavingMessage();
        } else if (msgValue == 3333) {
            handleTowerBuiltMessage(rc, roundNum);
        }
    }

    /**
     * Update a global count from a message if the new value is higher.
     * @param msgValue Message value
     * @param baseValue Base value to subtract from message (e.g., 4000 for Splasher)
     * @param currentGlobalCount Current global count
     * @param senderID ID of the message sender
     * @param towerID ID of the tower
     * @param roundNum Current round number
     * @param countType Type name for logging
     * @return New global count value, or current if not updated
     */
    private static int updateGlobalCountFromMessage(int msgValue, int baseValue, int currentGlobalCount, 
                                                    int senderID, int towerID, int roundNum, String countType) {
        int countFromMessage = msgValue - baseValue;
        if (countFromMessage > currentGlobalCount) {
            System.out.println("[" + countType + "_COUNT] Tower #" + towerID + " updated global " + countType + " count from message: " + countFromMessage + " (from #" + senderID + " at round " + roundNum + ")");
            return countFromMessage;
        }
        return currentGlobalCount;
    }

    /**
     * Message range configuration for count updates.
     * Format: {min, max, base} for each range
     */
    private static final int[][] COUNT_UPDATE_RANGES = {
        {4000, 5000, 4000},  // Splasher: min, max, base
        {5000, 6000, 5000},  // Mopper: min, max, base
        {6000, 7000, 6000},  // Money Tower: min, max, base
        {7000, 8000, 7000},  // Paint Tower: min, max, base
        {8000, 9000, 8000}   // Defense Tower: min, max, base
    };

    /**
     * Global count type names for count updates.
     */
    private static final String[] COUNT_TYPE_NAMES = {
        "SPLASHER", "MOPPER", "TOWER", "TOWER", "TOWER"
    };

    /**
     * Update global count for a specific range.
     * @param rangeIndex Index in the ranges array
     * @param msgValue Message value
     * @param base Base value to subtract
     * @param senderID Sender ID
     * @param towerID Tower ID
     * @param roundNum Round number
     * @param countType Type name for logging
     */
    private static void updateGlobalCountForRange(int rangeIndex, int msgValue, int base, 
                                                 int senderID, int towerID, int roundNum, String countType) {
        switch (rangeIndex) {
            case 0: // Splasher
                globalSplasherCount = updateGlobalCountFromMessage(msgValue, base, globalSplasherCount, senderID, towerID, roundNum, countType);
                break;
            case 1: // Mopper
                globalMopperCount = updateGlobalCountFromMessage(msgValue, base, globalMopperCount, senderID, towerID, roundNum, countType);
                break;
            case 2: // Money Tower
                globalMoneyTowerCount = updateGlobalCountFromMessage(msgValue, base, globalMoneyTowerCount, senderID, towerID, roundNum, countType);
                break;
            case 3: // Paint Tower
                globalPaintTowerCount = updateGlobalCountFromMessage(msgValue, base, globalPaintTowerCount, senderID, towerID, roundNum, countType);
                break;
            case 4: // Defense Tower
                globalDefenseTowerCount = updateGlobalCountFromMessage(msgValue, base, globalDefenseTowerCount, senderID, towerID, roundNum, countType);
                break;
        }
    }

    /**
     * Handle count update messages (4000-8999) using lookup table.
     * @param msgValue Message value
     * @param senderID ID of the message sender
     * @param towerID ID of the tower
     * @param roundNum Current round number
     */
    private static void handleCountUpdateMessage(int msgValue, int senderID, int towerID, int roundNum) {
        for (int i = 0; i < COUNT_UPDATE_RANGES.length; i++) {
            int min = COUNT_UPDATE_RANGES[i][0];
            int max = COUNT_UPDATE_RANGES[i][1];
            int base = COUNT_UPDATE_RANGES[i][2];
            
            if (msgValue >= min && msgValue < max) {
                updateGlobalCountForRange(i, msgValue, base, senderID, towerID, roundNum, COUNT_TYPE_NAMES[i]);
                return;
            }
        }
    }

    /**
     * Process tower messages and update global state.
     * Handles SAVE_CHIPS (1111), STOP_SAVING (2222), TOWER_BUILT (3333), count updates (4000-8999), and spawn counter (0-999).
     * @param rc RobotController instance
     * @param messages Array of messages to process
     * @param towerID ID of the tower
     * @param roundNum Current round number
     * @return Maximum counter value from messages (0-999), or -1 if none found
     */
    private static int processTowerMessages(RobotController rc, Message[] messages, int towerID, int roundNum) throws GameActionException {
        int maxCounterFromMessages = -1;
        for (Message m : messages) {
            int msgValue = m.getBytes();
            int senderID = m.getSenderID();
            
            // Handle control messages (1111, 2222, 3333)
            handleControlMessage(rc, msgValue, roundNum);
            
            // Handle count update messages (4000-8999)
            if (msgValue >= 4000 && msgValue < 9000) {
                handleCountUpdateMessage(msgValue, senderID, towerID, roundNum);
            }
            
            // Messages with values 0-999 are global spawn counter updates
            if (msgValue >= 0 && msgValue < 1000) {
                if (msgValue > maxCounterFromMessages) {
                    maxCounterFromMessages = msgValue;
                }
            }
        }
        return maxCounterFromMessages;
    }

    /**
     * Broadcast Splasher count periodically for coordination.
     * Uses message values 4000-4999 to encode Splasher count (4000 + count).
     * @param rc RobotController instance
     * @param towerID ID of the tower
     * @param roundNum Current round number
     */
    private static void broadcastSplasherCount(RobotController rc, int towerID, int roundNum) throws GameActionException {
        // Broadcast local Splasher count periodically for coordination
        // Use message values 4000-4999 to encode Splasher count (4000 + count)
        int localSplasherCount = countNearbySplashers(rc);
        int localTowerCount = countNearbyTowers(rc);
        // Aggregate: local Splashers + estimate from global count
        int aggregatedCount = Math.max(localSplasherCount, globalSplasherCount >= 0 ? globalSplasherCount : 0);
        int splasherCountMessageValue = 4000 + aggregatedCount;
        
        // Only broadcast if we have a meaningful count to share
        if (aggregatedCount > 0 || localTowerCount > 0) {
            try {
                // Broadcast to nearby towers who can relay it
                RobotInfo[] nearbyTowers = rc.senseNearbyRobots(-1, rc.getTeam());
                for (RobotInfo tower : nearbyTowers) {
                    if (rc.canSendMessage(tower.location, splasherCountMessageValue)) {
                        rc.sendMessage(tower.location, splasherCountMessageValue);
                    }
                }
                // Also broadcast globally if we have significant updates
                if (aggregatedCount > (globalSplasherCount >= 0 ? globalSplasherCount : 0)) {
                    rc.broadcastMessage(splasherCountMessageValue);
                    System.out.println("[SPLASHER_COUNT] Tower #" + towerID + " broadcasted Splasher count: " + aggregatedCount + " (local: " + localSplasherCount + ") at round " + roundNum);
                }
            } catch (Exception e) {
                System.out.println("[SPLASHER_COUNT] Tower #" + towerID + " failed to broadcast Splasher count: " + e.getMessage());
            }
        }
    }

    /**
     * Broadcast Mopper count periodically for coordination.
     * Uses message values 5000-5999 to encode Mopper count (5000 + count).
     * @param rc RobotController instance
     * @param towerID ID of the tower
     * @param roundNum Current round number
     */
    private static void broadcastMopperCount(RobotController rc, int towerID, int roundNum) throws GameActionException {
        // Broadcast local Mopper count periodically for coordination
        // Use message values 5000-5999 to encode Mopper count (5000 + count)
        int localMopperCount = countNearbyMoppers(rc);
        int localTowerCount = countNearbyTowers(rc);
        // Aggregate: local Moppers + estimate from global count
        int aggregatedMopperCount = Math.max(localMopperCount, globalMopperCount >= 0 ? globalMopperCount : 0);
        int mopperCountMessageValue = 5000 + aggregatedMopperCount;
        
        // Only broadcast if we have a meaningful count to share
        if (aggregatedMopperCount > 0 || localTowerCount > 0) {
            try {
                // Broadcast to nearby towers who can relay it
                RobotInfo[] nearbyTowers = rc.senseNearbyRobots(-1, rc.getTeam());
                for (RobotInfo tower : nearbyTowers) {
                    if (rc.canSendMessage(tower.location, mopperCountMessageValue)) {
                        rc.sendMessage(tower.location, mopperCountMessageValue);
                    }
                }
                // Also broadcast globally if we have significant updates
                if (aggregatedMopperCount > (globalMopperCount >= 0 ? globalMopperCount : 0)) {
                    rc.broadcastMessage(mopperCountMessageValue);
                    System.out.println("[MOPPER_COUNT] Tower #" + towerID + " broadcasted Mopper count: " + aggregatedMopperCount + " (local: " + localMopperCount + ") at round " + roundNum);
                }
            } catch (Exception e) {
                System.out.println("[MOPPER_COUNT] Tower #" + towerID + " failed to broadcast Mopper count: " + e.getMessage());
            }
        }
    }

    /**
     * Send message to nearby towers.
     * @param rc RobotController instance
     * @param messageValue Message value to send
     */
    private static void sendToNearbyTowers(RobotController rc, int messageValue) throws GameActionException {
        RobotInfo[] nearbyTowers = rc.senseNearbyRobots(-1, rc.getTeam());
        if (nearbyTowers != null) {
            for (RobotInfo tower : nearbyTowers) {
                if (tower != null && tower.location != null && rc.canSendMessage(tower.location, messageValue)) {
                    rc.sendMessage(tower.location, messageValue);
                }
            }
        }
    }

    /**
     * Determine if a tower count should be broadcast.
     * Broadcasts occur on round 0, when counts match initial state, or when aggregated count increases.
     * @param roundNum Current round number
     * @param aggregatedCount Aggregated count
     * @param globalCount Global count for comparison
     * @param initialCount Initial count for this tower type (1 for Money/Paint, 0 for Defense)
     * @return true if should broadcast
     */
    private static boolean shouldBroadcastTowerCount(int roundNum, int aggregatedCount, int globalCount, int initialCount) {
        // Broadcast on round 0
        if (roundNum == 0) {
            return true;
        }
        
        // Broadcast when counts match initial state (for initial propagation)
        if (aggregatedCount == initialCount && globalCount == initialCount) {
            return true;
        }
        
        // Broadcast when aggregated count is greater than global count (significant update)
        int effectiveGlobalCount = (globalCount >= 0) ? globalCount : 0;
        return aggregatedCount > effectiveGlobalCount;
    }

    /**
     * Broadcast a single tower count type.
     * @param rc RobotController instance
     * @param towerID ID of the tower
     * @param roundNum Current round number
     * @param messageValue Message value to broadcast
     * @param aggregatedCount Aggregated count to broadcast
     * @param localCount Local count for logging
     * @param globalCount Global count for comparison
     * @param minValue Minimum valid message value
     * @param maxValue Maximum valid message value
     * @param towerTypeName Name of tower type for logging
     * @param initialCount Initial count for this tower type (1 for Money/Paint, 0 for Defense)
     */
    private static void broadcastSingleTowerCount(RobotController rc, int towerID, int roundNum, int messageValue, 
                                                  int aggregatedCount, int localCount, int globalCount, 
                                                  int minValue, int maxValue, String towerTypeName, int initialCount) {
        try {
            sendToNearbyTowers(rc, messageValue);
            
            if (messageValue >= minValue && messageValue < maxValue) {
                if (shouldBroadcastTowerCount(roundNum, aggregatedCount, globalCount, initialCount)) {
                    rc.broadcastMessage(messageValue);
                    System.out.println("[TOWER_COUNT] Tower #" + towerID + " broadcasted " + towerTypeName + " Tower count: " + aggregatedCount + " (local: " + localCount + ") at round " + roundNum);
                }
            }
        } catch (Exception e) {
            System.out.println("[TOWER_COUNT] Tower #" + towerID + " failed to broadcast " + towerTypeName + " Tower count: " + e.getMessage());
        }
    }

    /**
     * Broadcast tower counts (Money, Paint, Defense) periodically for coordination.
     * Uses message values 6000-6999 for Money, 7000-7999 for Paint, 8000-8999 for Defense.
     * @param rc RobotController instance
     * @param towerID ID of the tower
     * @param roundNum Current round number
     */
    private static void broadcastTowerCounts(RobotController rc, int towerID, int roundNum) throws GameActionException {
        // Broadcast local tower counts periodically for coordination
        int localMoneyTowerCount = countNearbyMoneyTowers(rc);
        int localPaintTowerCount = countNearbyPaintTowers(rc);
        int localDefenseTowerCount = countNearbyDefenseTowers(rc);
        
        // Aggregate: local counts + estimates from global counts
        int aggregatedMoneyCount = Math.max(localMoneyTowerCount, globalMoneyTowerCount >= 0 ? globalMoneyTowerCount : 0);
        int aggregatedPaintCount = Math.max(localPaintTowerCount, globalPaintTowerCount >= 0 ? globalPaintTowerCount : 0);
        int aggregatedDefenseCount = Math.max(localDefenseTowerCount, globalDefenseTowerCount >= 0 ? globalDefenseTowerCount : 0);
        
        int moneyTowerMessageValue = 6000 + aggregatedMoneyCount;
        int paintTowerMessageValue = 7000 + aggregatedPaintCount;
        int defenseTowerMessageValue = 8000 + aggregatedDefenseCount;
        
        // Broadcast Money Tower count (initial count = 1)
        broadcastSingleTowerCount(rc, towerID, roundNum, moneyTowerMessageValue, aggregatedMoneyCount, 
                                 localMoneyTowerCount, globalMoneyTowerCount, 6000, 7000, "Money", 1);
        
        // Broadcast Paint Tower count (initial count = 1)
        broadcastSingleTowerCount(rc, towerID, roundNum, paintTowerMessageValue, aggregatedPaintCount, 
                                 localPaintTowerCount, globalPaintTowerCount, 7000, 8000, "Paint", 1);
        
        // Broadcast Defense Tower count (initial count = 0)
        broadcastSingleTowerCount(rc, towerID, roundNum, defenseTowerMessageValue, aggregatedDefenseCount, 
                                 localDefenseTowerCount, globalDefenseTowerCount, 8000, 9000, "Defense", 0);
    }

    /**
     * Check if quota-based saving is needed.
     * @param rc RobotController instance
     * @return true if quota saving is needed
     */
    private static boolean isQuotaSavingNeeded(RobotController rc) throws GameActionException {
        int currentChips = rc.getChips();
        int currentPaint = rc.getPaint();
        int currentSplasherQuota = calculateMinimumSplasherQuota(rc);
        int currentSplasherCount = getCurrentSplasherCount(rc);
        return (currentSplasherCount < currentSplasherQuota) && ((currentChips < 400) || (currentPaint < 300));
    }

    /**
     * Enable saving and broadcast SAVE_CHIPS message.
     * @param rc RobotController instance
     */
    private static void enableSaving(RobotController rc) {
        if (!savingChips) {
            savingChips = true;
            try {
                rc.broadcastMessage(1111);
            } catch (Exception e) {
                // Silent fail - message propagation is best-effort
            }
        }
    }

    /**
     * Disable saving and broadcast STOP_SAVING message.
     * @param rc RobotController instance
     */
    private static void disableSaving(RobotController rc) {
        if (savingChips) {
            savingChips = false;
            try {
                rc.broadcastMessage(2222);
            } catch (Exception e) {
                // Silent fail - message propagation is best-effort
            }
        }
    }

    /**
     * Manage tower saving state based on quota and macro-saving logic.
     * Updates savingChips static variable.
     * @param rc RobotController instance
     */
    private static void manageTowerSaving(RobotController rc) throws GameActionException {
        // P3.2: QUOTA-BASED FORCED SAVING (HIGHEST PRIORITY - OVERRIDES MACRO-SAVING)
        if (isQuotaSavingNeeded(rc)) {
            enableSaving(rc);
        }
        
        // MACRO-SAVING CHECK (SECONDARY PRIORITY - EVALUATES EVEN IF QUOTA SAVING IS ACTIVE)
        int currentChips = rc.getChips();
        int currentPaint = rc.getPaint();
        
        if (currentChips >= 1400 && currentPaint >= 300) {
            disableSaving(rc);
        } else if (currentChips < 1400 || currentPaint < 300) {
            enableSaving(rc);
        }
    }

    /**
     * Check paint saving mechanism and determine if production should continue.
     * @param rc RobotController instance
     * @return true if production should continue, false if should exit early to accumulate paint
     */
    private static boolean checkPaintSavingAndReturn(RobotController rc) throws GameActionException {
        // ============================================================================================
        // P2: PAINT SAVING MECHANISM
        // ============================================================================================
        // Pause production if paint < 300 (Splasher requirement)
        // Exception: Allow Mopper production ONLY if paint >= 100 AND Mopper quota unmet AND Splasher quota is met
        // Block Mopper production when Splasher quota unmet to force paint saving for high-priority units
        int currentPaint = rc.getPaint();
        if (currentPaint < 300) {
            int splasherQuota = calculateMinimumSplasherQuota(rc);
            int globalSplasherCount = getCurrentSplasherCount(rc);
            boolean splasherQuotaMet = globalSplasherCount >= splasherQuota;
            
            // Check Mopper quota - only allow Mopper production if Splasher quota is met OR emergency case
            int globalMopperCount = getGlobalMopperCount(rc);
            if (currentPaint >= 100 && globalMopperCount < MOPPER_UTILITY_QUOTA && splasherQuotaMet) {
                // Allow Mopper production (will be handled in quota-based production below)
                return true;
            } else {
                return false; // Exit early, accumulate paint
            }
        }
        return true;
    }

    /**
     * Update spawn counter and broadcast after successful unit build.
     * @param rc RobotController instance
     * @param towerID ID of the tower
     * @param unitTypeName Name of unit type for logging
     */
    private static void updateSpawnCounterAfterBuild(RobotController rc, int towerID, String unitTypeName) {
        globalSpawnCounter++;
        try {
            int counterValue = globalSpawnCounter % 1000; // Ensure value is in range 0-999
            rc.broadcastMessage(counterValue);
            System.out.println("[SPAWN_INDEX] Tower #" + towerID + " broadcasted updated globalSpawnCounter: " + globalSpawnCounter + " (value: " + counterValue + ") after " + unitTypeName + " build");
        } catch (Exception e) {
            System.out.println("[SPAWN_INDEX] Tower #" + towerID + " failed to broadcast counter after " + unitTypeName + " build: " + e.getMessage());
        }
    }

    /**
     * Handle build exception with detailed logging.
     * @param rc RobotController instance
     * @param towerID ID of the tower
     * @param unitTypeName Name of unit type for logging
     * @param e The exception that occurred
     */
    private static void handleBuildException(RobotController rc, int towerID, String unitTypeName, GameActionException e) {
        GameActionExceptionType exceptionType = e.getType();
        int bytecodeAfterException = Clock.getBytecodeNum();
        int bytecodeLimit = GameConstants.ROBOT_BYTECODE_LIMIT;
        System.out.println("[EXCEPTION] Tower #" + towerID + " buildRobot(" + unitTypeName + ") failed | exceptionType=" + exceptionType + " | bytecode=" + bytecodeAfterException + "/" + bytecodeLimit + " | penalty=500");
        System.out.println("[EXCEPTION] Tower #" + towerID + " NOT incrementing spawn counter due to exception");
    }

    /**
     * Attempt to build a unit at a specific location.
     * Handles validation, building, and exception handling for a single location.
     * @param rc RobotController instance
     * @param towerID ID of the tower
     * @param unitType UnitType to build
     * @param unitTypeName Name of unit type for logging
     * @param nextLoc Location to attempt building at
     * @param buildAttempts Current attempt number for logging
     * @param currentChips Current chip count for logging
     * @param currentPaint Current paint count for logging
     * @param enableDiagnostics Whether to enable detailed diagnostic logging
     * @return true if unit was built successfully, false otherwise
     */
    private static boolean attemptBuildAtLocation(RobotController rc, int towerID, UnitType unitType, String unitTypeName,
                                                  MapLocation nextLoc, int buildAttempts, int currentChips, int currentPaint,
                                                  boolean enableDiagnostics) throws GameActionException {
        if (!rc.onTheMap(nextLoc)) {
            if (enableDiagnostics) {
                System.out.println("[SPAWN_DIAG] Tower #" + towerID + " " + unitTypeName + " build attempt #" + buildAttempts + ": location " + nextLoc + " is off map");
            }
            return false;
        }
        
        if (!rc.canBuildRobot(unitType, nextLoc)) {
            if (enableDiagnostics) {
                System.out.println("[SPAWN_DIAG] Tower #" + towerID + " " + unitTypeName + " build attempt #" + buildAttempts + ": location " + nextLoc + " | canBuildRobot=false");
            }
            return false;
        }
        
        // Defensive resource check: re-check resources immediately before buildRobot()
        int chipsBeforeBuild = rc.getChips();
        int paintBeforeBuild = rc.getPaint();
        if (enableDiagnostics) {
            System.out.println("[DEFENSIVE_CHECK] Tower #" + towerID + " re-checking resources before " + unitTypeName + " build | chips=" + chipsBeforeBuild + " | paint=" + paintBeforeBuild);
        }
        
        try {
            rc.buildRobot(unitType, nextLoc);
            System.out.println("[QUOTA_PRODUCTION] ✓ BUILT A " + unitTypeName + " at " + nextLoc + " (quota-based production, chips: " + currentChips + ", paint: " + currentPaint + ")");
            if (enableDiagnostics) {
                System.out.println("[SPAWN_DIAG] Tower #" + towerID + " ✓ SUCCESSFULLY BUILT " + unitTypeName + " at " + nextLoc + " after " + buildAttempts + " attempts");
            }
            
            updateSpawnCounterAfterBuild(rc, towerID, unitTypeName);
            return true;
        } catch (GameActionException e) {
            handleBuildException(rc, towerID, unitTypeName, e);
            return false;
        }
    }

    /**
     * Generic method to attempt building a unit at a valid location.
     * Tries all directions until a valid build location is found.
     * @param rc RobotController instance
     * @param towerID ID of the tower
     * @param unitType UnitType to build
     * @param unitTypeName Name of unit type for logging
     * @param currentChips Current chip count for logging
     * @param currentPaint Current paint count for logging
     * @param enableDiagnostics Whether to enable detailed diagnostic logging (for Soldier)
     * @return true if unit was built successfully, false otherwise
     */
    private static boolean tryBuildUnit(RobotController rc, int towerID, UnitType unitType, String unitTypeName, 
                                        int currentChips, int currentPaint, boolean enableDiagnostics) throws GameActionException {
        int buildAttempts = 0;
        for (int i = 0; i < BaseUnitHandler.directions.length; i++) {
            Direction dir = BaseUnitHandler.directions[(rng.nextInt(BaseUnitHandler.directions.length) + i) % BaseUnitHandler.directions.length];
            MapLocation nextLoc = rc.getLocation().add(dir);
            buildAttempts++;
            
            if (attemptBuildAtLocation(rc, towerID, unitType, unitTypeName, nextLoc, buildAttempts, currentChips, currentPaint, enableDiagnostics)) {
                return true;
            }
        }
        
        System.out.println("[QUOTA_PRODUCTION] ✗ Failed to build " + unitTypeName + " (no valid location)");
        if (enableDiagnostics) {
            System.out.println("[SPAWN_DIAG] Tower #" + towerID + " ✗ FAILED to build " + unitTypeName + " after " + buildAttempts + " attempts - no valid location found");
        }
        return false;
    }

    /**
     * Attempt to build a Splasher if quota is unmet and resources are available.
     * @param rc RobotController instance
     * @param towerID ID of the tower
     * @param currentChips Current chip count
     * @param currentPaint Current paint count
     * @return true if a Splasher was built, false otherwise
     */
    private static boolean attemptSplasherProduction(RobotController rc, int towerID, int currentChips, int currentPaint) throws GameActionException {
        // Priority 1: Splasher (if quota unmet AND chips >= 400 AND paint >= 300) - HIGHEST PRIORITY
        if (currentChips >= 400 && currentPaint >= 300) {
            int splasherQuota = calculateMinimumSplasherQuota(rc);
            int globalSplasherCount = getCurrentSplasherCount(rc);
            
            if (globalSplasherCount < splasherQuota) {
                System.out.println("[QUOTA_PRODUCTION] Tower #" + towerID + " attempting to build SPLASHER (quota unmet: " + globalSplasherCount + " < " + splasherQuota + ")");
                return tryBuildUnit(rc, towerID, UnitType.SPLASHER, "SPLASHER", currentChips, currentPaint, false);
            }
        }
        return false;
    }

    /**
     * Attempt to build a Soldier if quota is unmet and resources are available.
     * @param rc RobotController instance
     * @param towerID ID of the tower
     * @param currentChips Current chip count
     * @param currentPaint Current paint count
     * @param roundNum Current round number
     * @return true if a Soldier was built, false otherwise
     */
    private static boolean attemptSoldierProduction(RobotController rc, int towerID, int currentChips, int currentPaint, int roundNum) throws GameActionException {
        // Priority 2: Soldier production (P4.1 SOLDIER QUOTA SYSTEM - runs BEFORE Mopper)
        System.out.println("[SPAWN_DIAG] Tower #" + towerID + " @ Round " + roundNum + " checking Soldier production (P4.1) | chips=" + currentChips + " (need >=250) | paint=" + currentPaint + " (need >=200)");
        
        if (currentChips >= 250 && currentPaint >= 200) {
            int globalSoldierCount = getGlobalSoldierCount(rc);
            
            System.out.println("[SPAWN_DIAG] Tower #" + towerID + " Soldier production (P4.1): resource check PASSED | globalSoldierCount=" + globalSoldierCount + " | quota=" + SOLDIER_UTILITY_QUOTA);
            
            if (globalSoldierCount < SOLDIER_UTILITY_QUOTA) {
                System.out.println("[SPAWN_DIAG] Tower #" + towerID + " Soldier production (P4.1): quota check PASSED | globalSoldierCount=" + globalSoldierCount + " < quota=" + SOLDIER_UTILITY_QUOTA);
                System.out.println("[QUOTA_PRODUCTION] Tower #" + towerID + " attempting to build SOLDIER (P4.1 quota unmet: " + globalSoldierCount + " < " + SOLDIER_UTILITY_QUOTA + ")");
                return tryBuildUnit(rc, towerID, UnitType.SOLDIER, "SOLDIER", currentChips, currentPaint, true);
            } else {
                System.out.println("[SPAWN_DIAG] Tower #" + towerID + " Soldier production (P4.1): quota check FAILED | globalSoldierCount=" + globalSoldierCount + " >= quota=" + SOLDIER_UTILITY_QUOTA + " | BLOCKING production");
            }
        } else {
            if (currentChips < 250) {
                System.out.println("[SPAWN_DIAG] Tower #" + towerID + " Soldier production (P4.1): resource check FAILED | chips=" + currentChips + " < 250 | BLOCKING production");
            } else if (currentPaint < 200) {
                System.out.println("[SPAWN_DIAG] Tower #" + towerID + " Soldier production (P4.1): resource check FAILED | paint=" + currentPaint + " < 200 | BLOCKING production");
            }
        }
        return false;
    }

    /**
     * Attempt to build a Mopper if quota is unmet and resources are available.
     * @param rc RobotController instance
     * @param towerID ID of the tower
     * @param currentChips Current chip count
     * @param currentPaint Current paint count
     * @return true if a Mopper was built, false otherwise
     */
    private static boolean attemptMopperProduction(RobotController rc, int towerID, int currentChips, int currentPaint) throws GameActionException {
        // Priority 3: Mopper production (only if neither Splasher nor Soldier were built AND quota unmet AND Splasher quota is met)
        if (currentChips >= 300 && currentPaint >= 100) {
            int splasherQuota = calculateMinimumSplasherQuota(rc);
            int globalSplasherCount = getCurrentSplasherCount(rc);
            boolean splasherQuotaMet = globalSplasherCount >= splasherQuota;
            
            // Only allow Mopper production if Splasher quota is met
            if (splasherQuotaMet) {
                int globalMopperCount = getGlobalMopperCount(rc);
                
                if (globalMopperCount < MOPPER_UTILITY_QUOTA) {
                    System.out.println("[QUOTA_PRODUCTION] Tower #" + towerID + " attempting to build MOPPER (quota unmet: " + globalMopperCount + " < " + MOPPER_UTILITY_QUOTA + ", Splasher quota met)");
                    return tryBuildUnit(rc, towerID, UnitType.MOPPER, "MOPPER", currentChips, currentPaint, false);
                }
            }
        }
        return false;
    }

    /**
     * Attempt unit production in priority order.
     * @param rc RobotController instance
     * @param towerID ID of the tower
     * @param roundNum Current round number
     * @return true if a unit was built
     */
    private static boolean attemptUnitProduction(RobotController rc, int towerID, int roundNum) throws GameActionException {
        int currentChips = rc.getChips();
        int currentPaint = rc.getPaint();
        
        if (attemptSplasherProduction(rc, towerID, currentChips, currentPaint)) {
            return true;
        }
        if (attemptSoldierProduction(rc, towerID, currentChips, currentPaint, roundNum)) {
            return true;
        }
        return attemptMopperProduction(rc, towerID, currentChips, currentPaint);
    }

    /**
     * Delegate to tower-specific handlers.
     * @param rc RobotController instance
     */
    private static void delegateToTowerHandlers(RobotController rc) throws GameActionException {
        UnitType t = rc.getType();
        if (t == UnitType.LEVEL_ONE_DEFENSE_TOWER || t == UnitType.LEVEL_TWO_DEFENSE_TOWER || t == UnitType.LEVEL_THREE_DEFENSE_TOWER) {
            DefenseTowerFunctions.runDefenseTower(rc);
        }
        // Money towers are now handled via MoneyTowerHandler through UnitHandlerFactory
        // No longer need to call MoneyTowerFunctions.runMoneyTower() here
    }

    /**
     * Run a single turn for towers.
     * This code is wrapped inside the infinite loop in run(), so it is called once per turn.
     */
    public static void runTower(RobotController rc) throws GameActionException{
        int towerID = rc.getID();
        MapLocation towerLoc = rc.getLocation();
        int roundNum = rc.getRoundNum();
        
        // Phase 1: Message Processing
        handleNewTowerBroadcast(rc, towerID, roundNum);
        Message[] messages = rc.readMessages(-1);
        int maxCounterFromMessages = processTowerMessages(rc, messages, towerID, roundNum);
        
        // Phase 2: Broadcasting (periodic)
        if (roundNum % 10 == 0) {
            broadcastSplasherCount(rc, towerID, roundNum);
            broadcastMopperCount(rc, towerID, roundNum);
            broadcastTowerCounts(rc, towerID, roundNum);
        }
        
        // Phase 3: Saving Management
        manageTowerSaving(rc);
        
        // Calculate spawn index (updates globalSpawnCounter)
        calculateSpawnIndex(rc, maxCounterFromMessages, towerLoc, roundNum);
        
        // Phase 4: Production
        if (!savingChips) {
            if (!checkPaintSavingAndReturn(rc)) {
                // Early exit for paint saving
                String indicator = buildIndicatorString(rc);
                rc.setIndicatorString(indicator);
                delegateToTowerHandlers(rc);
                return;
            }
            attemptUnitProduction(rc, towerID, roundNum);
        }
        
        // Phase 5: Finalization
        String indicator = buildIndicatorString(rc);
        rc.setIndicatorString(indicator);
        delegateToTowerHandlers(rc);
        
        // TODO: can we attack other bots?
    }


    // MOPPER CHANGES
    // =====================================================================================================

    /**
     * Run a single turn for a Mopper.
     * This code is wrapped inside the infinite loop in run(), so it is called once per turn.
     */
    public static void runMopper(RobotController rc) throws GameActionException{

        // first, try to refill paint from towers
        MopperFunctions.refillPaintFromTowers(rc);

        // transfer paint to an ally if possible
        MopperFunctions.transferPaintToAlly(rc);

        // sense enemy robots and try to do a mop swing
        RobotInfo[] enemyRobots = rc.senseNearbyRobots(-1, rc.getTeam().opponent());
        for (RobotInfo enemyRobot: enemyRobots) {

            // get information about the enemy robot
            Team enemyBotTeam = rc.getTeam().opponent();
            UnitType enemyBotType = enemyRobot.getType();
            boolean isEnemyBotARobot = (enemyBotType == UnitType.MOPPER || enemyBotType == UnitType.SOLDIER || enemyBotType == UnitType.SPLASHER);
            MapLocation enemyBotLocation = enemyRobot.getLocation();
            // only mop swing at enemy robots
            if (isEnemyBotARobot && enemyBotTeam == enemyRobot.getTeam()) {
                if (enemyBotLocation.isAdjacentTo(rc.getLocation())) {
                    if (rc.canMopSwing(rc.getLocation().directionTo(enemyBotLocation))) {
                        System.out.println("Mop Swing! Booyah!");
                        rc.mopSwing(rc.getLocation().directionTo(enemyBotLocation));
                    }
                }
            }

        }

        // try to attack the current tile if possible
        PaintType paintOnCurrentTile = rc.senseMapInfo(rc.getLocation()).getPaint();
        if (paintOnCurrentTile.isEnemy()) {
            if (rc.canAttack(rc.getLocation())) {
                System.out.println("MOPPER: Attacking current tile");
                rc.attack(rc.getLocation());
            }
        }

        // try to attack adjacent tiles if possible
        MapInfo [] enemyTiles = rc.senseNearbyMapInfos(rc.getLocation());
        for (MapInfo enemyTile: enemyTiles) {
            PaintType enemyPaint = enemyTile.getPaint();
            if (enemyPaint.isEnemy()) {
                if (rc.canAttack(enemyTile.getMapLocation())) {
                    System.out.println("MOPPER: Attacking adjacent tiles");
                    rc.attack(enemyTile.getMapLocation());
                }
            }
        }

        // Attempt to find an enemy tile and move there.
        // Attack the enemy tile if it is in range
        // if no enemy tile exists, move randomly.
        MapLocation enemyLoc = MopperFunctions.findEnemyTile(rc);

        // check for a closest ruin
        MapLocation closestRuin = MopperFunctions.findClosestRuinWithEnemyTiles(rc);
        
        Direction dir = null;                                               // placeholder direction variable - determine where to move the bot

        // rewritten movement logic
        if (enemyLoc == null && closestRuin == null) { // no enemy tile or ruin found
            MopperFunctions.attackNearestEnemy(rc, BaseUnitHandler.directions); // attack the nearest enemy
        } else if (enemyLoc != null && closestRuin == null) { // found enemy tile but no ruin
            MopperFunctions.moveToObjective(rc, enemyLoc, BaseUnitHandler.directions); // move toward the enemy
        } else if (enemyLoc == null && closestRuin != null) { // found ruin but no enemy tile
            MopperFunctions.moveToObjective(rc, closestRuin, BaseUnitHandler.directions); // move toward the closest ruin
        } else if (enemyLoc != null && closestRuin != null) { // found ruin and enemy tile.
            // pick the closer location
            int enemyDist = enemyLoc.distanceSquaredTo(rc.getLocation());
            int ruinDist = closestRuin.distanceSquaredTo(rc.getLocation());

            // choose the enemy tile if closer
            if (enemyDist < ruinDist) {
                MopperFunctions.moveToObjective(rc, enemyLoc, BaseUnitHandler.directions); // 
            } else if (ruinDist < enemyDist) { // choose the ruin if closer
                MopperFunctions.moveToObjective(rc, closestRuin, BaseUnitHandler.directions);
            } else { // both are at the same distance
                // always move toward the enemy
                MopperFunctions.moveToObjective(rc, enemyLoc, BaseUnitHandler.directions);
            }

            // move/attack randomly after doing the above
            MopperFunctions.attackNearestEnemy(rc, BaseUnitHandler.directions);
        }

        // We can also move our code into different methods or classes to better organize it!
        updateEnemyRobots(rc);
    }

    // =====================================================================================================

    // =============================================================================================
    // SPLASHER CODE BEGINS HERE


    /**
     * Run a single turn for a Splasher.
     * This code is wrapped inside the infinite loop in run(), so it is called once per turn.
     */
    public static void runSplasher(RobotController rc) throws GameActionException{
        // Check for zero paint penalty (lose 20 health per turn)
        if (rc.getPaint() == 0) {
            System.out.println("Splasher has zero paint - losing health!");
        }
        
        // Calculate and display clumping penalty
        int clumpingPenalty = SplasherFunctions.calculateClumpingPenalty(rc);
        
        // Manage paint resources first
        SplasherFunctions.managePaintResources(rc);
        
        // Update team communication
        SplasherFunctions.updateTeamCommunication(rc);
        
        // Find and attack the best target - only if it's actually worth it
	// i.e. it's not just painting our existing paint/territory
        MapLocation bestTarget = SplasherFunctions.findBestAttackTarget(rc);
        if (bestTarget != null 
	    && SplasherFunctions.shouldAttack(rc, bestTarget)
	    && SplasherFunctions.isWorthAttacking(rc, bestTarget)) {	//New check added
            rc.attack(bestTarget);
            System.out.println("Splasher attacked target at " + bestTarget);
        }
        
        // Move toward strategic positions or enemies
        SplasherFunctions.moveTowardTarget(rc, bestTarget);
        
        // Update indicators with comprehensive status
        String indicator = "Splasher - Paint: " + rc.getPaint() + "/" + SplasherFunctions.SPLASHER_PAINT_CAPACITY;
        if (clumpingPenalty > 0) {
            indicator += ", Clump: " + clumpingPenalty;
        }
        if (rc.getActionCooldownTurns() > 0) {
            indicator += ", Action CD: " + rc.getActionCooldownTurns();
        }
        if (rc.getMovementCooldownTurns() > 0) {
            indicator += ", Move CD: " + rc.getMovementCooldownTurns();
        }
        
        // Add bytecode awareness
        indicator += ", Bytecode: " + Clock.getBytecodeNum() + "/" + SplasherFunctions.BYTECODE_LIMIT;
        rc.setIndicatorString(indicator);
    }

    
    // =====================================================================================================


    public static void updateEnemyRobots(RobotController rc) throws GameActionException{
        // Sensing methods can be passed in a radius of -1 to automatically 
        // use the largest possible value.
        RobotInfo[] enemyRobots = rc.senseNearbyRobots(-1, rc.getTeam().opponent());
        if (enemyRobots.length != 0){
            rc.setIndicatorString("There are nearby enemy robots! Scary!");
            // Save an array of locations with enemy robots in them for possible future use.
            MapLocation[] enemyLocations = new MapLocation[enemyRobots.length];
            for (int i = 0; i < enemyRobots.length; i++){
                enemyLocations[i] = enemyRobots[i].getLocation();
            }
            RobotInfo[] allyRobots = rc.senseNearbyRobots(-1, rc.getTeam());
            // Occasionally try to tell nearby allies how many enemy robots we see.
            if (rc.getRoundNum() % 20 == 0){
                for (RobotInfo ally : allyRobots){
                    if (rc.canSendMessage(ally.location, enemyRobots.length)){
                        rc.sendMessage(ally.location, enemyRobots.length);
                    }
                }
            }
        }
    }

// =============================================================================================
// TOWER CODE BEGINS HERE

/**
 * Run a single turn for a Defense Tower.
 * Defense towers actively attack enemies and provide buffs to allied towers.
 */

public static void runDefenseTower(RobotController rc) throws GameActionException {
    DefenseTowerFunctions.runDefenseTower(rc);
    
    // Also handle standard tower tasks like communication
    handleTowerCommunication(rc);
}

/**
 * Run a single turn for Money and Paint generating towers.
 * These towers focus on resource generation and unit spawning.
 */

public static void runResourceTower(RobotController rc) throws GameActionException {
    // Spawn units if we have resources
    //trySpawnUnits(rc);
    
    // Handle communication
    //handleTowerCommunication(rc);
    
    // Passive resource generation happens automatically
    //String towerType = rc.getType().toString().contains("MONEY") ? "Money" : "Paint";
    //int level = getTowerLevel(rc);
    //rc.setIndicatorString(towerType + " Tower L" + level + " | Paint: " + rc.getPaint() + 
    //                     " | Chips: " + rc.getChips());
    // Delegate to the unified tower core to preserve message/order semantics and spawning logic.
    // runTower will also invoke MoneyTowerFunctions for money towers, so we only need to
    // run the paint-specific logic here for paint towers.
    runTower(rc);

    UnitType t = rc.getType();
    if (t == UnitType.LEVEL_ONE_PAINT_TOWER || t == UnitType.LEVEL_TWO_PAINT_TOWER || t == UnitType.LEVEL_THREE_PAINT_TOWER) {
        // Pass the current savingChips flag as the received save signal
        PaintTowerFunctions.runPaintTowerRobotController(rc, savingChips);}
}

/**
 * Attempts to spawn units from a tower.
 * Prioritizes unit types based on current game state.
 */


    /**
     * Attempt to spawn a specific unit type at a location if resources are available.
     * @param rc RobotController instance
     * @param unitType UnitType to spawn
     * @param unitTypeName Name of unit type for logging
     * @param spawnLoc Location to spawn at
     * @param requiredChips Required chip count
     * @param requiredPaint Required paint count
     * @return true if unit was spawned successfully, false otherwise
     */
    private static boolean trySpawnUnitType(RobotController rc, UnitType unitType, String unitTypeName, 
                                           MapLocation spawnLoc, int requiredChips, int requiredPaint) throws GameActionException {
        int chips = rc.getChips();
        int paint = rc.getPaint();
        
        if (chips >= requiredChips && paint >= requiredPaint && rc.canBuildRobot(unitType, spawnLoc)) {
            rc.buildRobot(unitType, spawnLoc);
            System.out.println("Spawned " + unitTypeName + " at " + spawnLoc);
            return true;
        }
        return false;
    }

    /**
     * Attempts to spawn units from a tower.
     * Prioritizes unit types based on current game state.
     */
    private static void trySpawnUnits(RobotController rc) throws GameActionException {
        // Only spawn if action is ready
        if (!rc.isActionReady()) {
            return;
        }
        
        // Try to spawn in a random direction
        Direction dir = BaseUnitHandler.directions[rng.nextInt(BaseUnitHandler.directions.length)];
        MapLocation spawnLoc = rc.getLocation().add(dir);
        
        // Simple spawn priority: Soldiers > Splashers > Moppers
        if (trySpawnUnitType(rc, UnitType.SOLDIER, "SOLDIER", spawnLoc, 250, 200)) {
            return;
        }
        
        if (trySpawnUnitType(rc, UnitType.SPLASHER, "SPLASHER", spawnLoc, 400, 300)) {
            return;
        }
        
        trySpawnUnitType(rc, UnitType.MOPPER, "MOPPER", spawnLoc, 300, 100);
    }

/**
 * Handles message reading and broadcasting for all tower types.
 */

private static void handleTowerCommunication(RobotController rc) throws GameActionException {
    // Read incoming messages
    Message[] messages = rc.readMessages(-1);
    for (Message m : messages) {
        System.out.println("Tower received message from #" + m.getSenderID() + ": " + m.getBytes());
        
        // You can process messages here based on content
        // For example, coordinate attacks, request units, etc.
    }
    
    // Towers can broadcast to other nearby towers
    // Example: Share enemy position information
    RobotInfo[] enemies = rc.senseNearbyRobots(-1, rc.getTeam().opponent());
    if (enemies.length > 0 && rc.getRoundNum() % 10 == 0) {
        // Broadcast to nearby towers that enemies are present
        RobotInfo[] nearbyTowers = rc.senseNearbyRobots(-1, rc.getTeam());
        for (RobotInfo tower : nearbyTowers) {
            if (rc.canSendMessage(tower.location, enemies.length)) {
                rc.sendMessage(tower.location, enemies.length);
            }
        }
    }
}

/**
 * Helper method to get tower level from UnitType.
 */


private static int getTowerLevel(RobotController rc) {
    String typeName = rc.getType().toString();
    if (typeName.contains("THREE")) return 3;
    if (typeName.contains("TWO")) return 2;
    return 1;
}
}