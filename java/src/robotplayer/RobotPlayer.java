package robotplayer;

import battlecode.common.*;

import java.util.HashSet;
import java.util.Random;
import java.util.Set;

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
    static int globalSpawnCounter = -1;

    /**
     * Tower saving state: tracks whether tower should halt production to save chips.
     * Set to true when receiving SAVE_CHIPS message (value 1111).
     * Set to false when chips >= 1400 (buffer safety mechanism - protects 1000 chips needed for construction).
     * Note: Static variables in Battlecode are NOT shared between robots - each robot has its own copy.
     */
    static boolean savingChips = false;

    /**
     * Last round when TOWER_BUILT message was relayed by this tower.
     * Used for deduplication to prevent multiple relays in the same round (conserves message budget).
     * Note: Static variables in Battlecode are NOT shared between robots - each robot has its own copy.
     */
    static int lastTowerBuiltRound = -1;

    /**
     * Best estimate of global Splasher count from messages.
     * Messages with values 4000-4999 contain Splasher count updates.
     * Each tower maintains its own estimate based on received messages.
     * Note: Static variables in Battlecode are NOT shared between robots - each robot has its own copy.
     */
    static int globalSplasherCount = -1;

    /**
     * Best estimate of global Mopper count from messages.
     * Messages with values 5000-5999 contain Mopper count updates.
     * Each tower maintains its own estimate based on received messages.
     * Note: Static variables in Battlecode are NOT shared between robots - each robot has its own copy.
     */
    static int globalMopperCount = -1;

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

    /**
     * Soldier memory: Known locations of allied towers.
     * This set persists across turns for each soldier, allowing it to remember
     * which ruin locations are occupied by allied towers, even if they're out of sensor range.
     * Note: Static variables in Battlecode are NOT shared between robots - each robot has its own copy.
     */
    static Set<MapLocation> knownAlliedTowerLocations = new HashSet<>();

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
    static final Random rng = new Random(6147);

    /** Array containing all the possible movement directions. */
    static final Direction[] directions = {
        Direction.NORTH,
        Direction.NORTHEAST,
        Direction.EAST,
        Direction.SOUTHEAST,
        Direction.SOUTH,
        Direction.SOUTHWEST,
        Direction.WEST,
        Direction.NORTHWEST,
    };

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
                    case SOLDIER: runSoldier(rc); break; 
                    case MOPPER: runMopper(rc); break;
                    case SPLASHER: runSplasher(rc); break; 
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
     * Run a single turn for towers.
     * This code is wrapped inside the infinite loop in run(), so it is called once per turn.
     */
    public static void runTower(RobotController rc) throws GameActionException{
        // Global chip visualization - log every 5 rounds to visualize resource drainage
        int currentRound = rc.getRoundNum();
        if (currentRound % 5 == 0) {
            int globalChips = rc.getChips();
            System.out.println("[GLOBAL_CHIPS] Round " + currentRound + ": Team has " + globalChips + " total chips");
        }
        
        // Try multiple directions to find a valid build location
        boolean built = false;
        
        // Log tower status occasionally for debugging
        if (turnCount % 20 == 0) {
            System.out.println("Tower paint: " + rc.getPaint() + ", Action ready: " + rc.isActionReady());
        }
        
        // Read messages to get global spawn counter from other towers
        Message[] messages = rc.readMessages(-1);
        int towerID = rc.getID();
        MapLocation towerLoc = rc.getLocation();
        int roundNum = rc.getRoundNum();
        
        // Log message reading
        if (messages.length > 0) {
            System.out.println("[MESSAGE] Tower #" + towerID + " at " + towerLoc + " read " + messages.length + " message(s) at round " + roundNum);
        } else {
            // Log empty messages periodically to avoid spam
            if (roundNum % 50 == 0) {
                System.out.println("[MESSAGE] Tower #" + towerID + " readMessages() returned empty array (no messages received) at round " + roundNum);
            }
        }
        
        int maxCounterFromMessages = -1;
        for (Message m : messages) {
            // Messages with values 0-999 are global spawn counter updates
            int msgValue = m.getBytes();
            int senderID = m.getSenderID();
            
            // Log each message received
            System.out.println("[MESSAGE] Tower #" + towerID + " received message from #" + senderID + " with value: " + msgValue + " at round " + roundNum);
            
            // Check for SAVE_CHIPS signal (value 1111)
            if (msgValue == 1111) {
                System.out.println("[SAVE_CHIPS_FLOW] Tower #" + towerID + " @ Round " + roundNum + " RECEIVED SAVE_CHIPS message (value: 1111) from sender #" + senderID + " at " + towerLoc);
                boolean previousSavingState = savingChips;
                int currentChips = rc.getChips();
                System.out.println("[SAVE_CHIPS_FLOW] Tower #" + towerID + " message processing | previousSavingState=" + previousSavingState + " | currentChips=" + currentChips);
                
                if (!savingChips) {
                    savingChips = true;
                    System.out.println("[SAVE_CHIPS] Tower #" + towerID + " received SAVE_CHIPS (value: 1111) from #" + senderID + " at round " + roundNum + " - setting savingChips=true");
                    System.out.println("[SAVE_CHIPS] Tower #" + towerID + " savingChips flag changed: " + previousSavingState + " -> " + savingChips);
                    System.out.println("[SAVE_CHIPS_FLOW] Tower #" + towerID + " state change | savingChips: " + previousSavingState + " -> " + savingChips);
                    
                    // Rebroadcast SAVE_CHIPS to all other towers using broadcastMessage for wide propagation
                    try {
                        System.out.println("[SAVE_CHIPS_FLOW] Tower #" + towerID + " attempting to REBROADCAST SAVE_CHIPS (value: 1111) to all towers");
                        rc.broadcastMessage(1111);
                        int bytecodeAfterBroadcast = Clock.getBytecodeNum();
                        int bytecodeLimit = GameConstants.ROBOT_BYTECODE_LIMIT;
                        System.out.println("[SAVE_CHIPS] Tower #" + towerID + " rebroadcasted SAVE_CHIPS (value: 1111) to all towers - Bytecode: " + bytecodeAfterBroadcast + "/" + bytecodeLimit);
                        System.out.println("[SAVE_CHIPS_FLOW] Tower #" + towerID + " ✓ SUCCESSFULLY REBROADCAST SAVE_CHIPS");
                    } catch (Exception e) {
                        System.out.println("[SAVE_CHIPS] Tower #" + towerID + " failed to rebroadcast SAVE_CHIPS: " + e.getMessage());
                        System.out.println("[SAVE_CHIPS_FLOW] Tower #" + towerID + " ✗ FAILED to rebroadcast SAVE_CHIPS | exception: " + e.getMessage());
                    }
                } else {
                    System.out.println("[SAVE_CHIPS] Tower #" + towerID + " received SAVE_CHIPS (value: 1111) from #" + senderID + " at round " + roundNum + " (already saving)");
                    System.out.println("[SAVE_CHIPS_FLOW] Tower #" + towerID + " state unchanged | savingChips=" + savingChips + " (already true, no rebroadcast)");
                }
            }
            
            // Check for STOP_SAVING signal (value 2222) - indicates towers should resume production
            if (msgValue == 2222) {
                if (savingChips) {
                    boolean previousSavingState = savingChips;
                    savingChips = false;
                    System.out.println("[SAVE_CHIPS] Tower #" + towerID + " received STOP_SAVING (value: 2222) from #" + senderID + " at round " + roundNum + " - setting savingChips=false");
                    System.out.println("[SAVE_CHIPS] Tower #" + towerID + " savingChips flag changed: " + previousSavingState + " -> " + savingChips);
                } else {
                    System.out.println("[SAVE_CHIPS] Tower #" + towerID + " received STOP_SAVING (value: 2222) from #" + senderID + " at round " + roundNum + " (already not saving)");
                }
            }
            
            // Check for TOWER_BUILT signal (value 3333) - indicates tower construction was successful
            // When received, towers rebroadcast it to all towers and unconditionally reset saving state
            // This leverages tower-to-tower broadcast (80 unit radius, no paint connection required)
            if (msgValue == 3333) {
                System.out.println("[TOWER_BUILT_FLOW] Tower #" + towerID + " @ Round " + roundNum + " RECEIVED TOWER_BUILT message (value: 3333) from sender #" + senderID + " at " + towerLoc);
                int currentChipsForTowerBuilt = rc.getChips();
                
                // Deduplication: Only relay if this is a new message (not already relayed this round)
                boolean shouldRelay = (lastTowerBuiltRound != roundNum);
                System.out.println("[TOWER_BUILT_FLOW] Tower #" + towerID + " message processing | shouldRelay=" + shouldRelay + " | lastTowerBuiltRound=" + lastTowerBuiltRound + " | currentRound=" + roundNum + " | chips=" + currentChipsForTowerBuilt);
                
                // Precedence Logic: TOWER_BUILT unconditionally resets savingChips = false when received
                // This takes precedence over SAVE_CHIPS messages, even if both are received this turn
                boolean previousSavingState = savingChips;
                if (savingChips) {
                    savingChips = false;
                    System.out.println("[TOWER_BUILT] Tower #" + towerID + " received TOWER_BUILT (value: 3333) from #" + senderID + " at round " + roundNum + " - unconditionally setting savingChips=false (precedence over SAVE_CHIPS)");
                    System.out.println("[SAVE_CHIPS] Tower #" + towerID + " savingChips flag changed: " + previousSavingState + " -> " + savingChips);
                    System.out.println("[TOWER_BUILT_FLOW] Tower #" + towerID + " state change | savingChips: " + previousSavingState + " -> " + savingChips + " (TOWER_BUILT takes precedence)");
                } else {
                    System.out.println("[TOWER_BUILT] Tower #" + towerID + " received TOWER_BUILT (value: 3333) from #" + senderID + " at round " + roundNum + " (already not saving)");
                    System.out.println("[TOWER_BUILT_FLOW] Tower #" + towerID + " state unchanged | savingChips=" + savingChips + " (already false)");
                }
                
                // Tower Relay Logic: Immediately rebroadcast TOWER_BUILT to propagate to all towers
                if (shouldRelay) {
                    try {
                        System.out.println("[TOWER_BUILT_FLOW] Tower #" + towerID + " attempting to REBROADCAST TOWER_BUILT (value: 3333) to all towers");
                        rc.broadcastMessage(3333);
                        lastTowerBuiltRound = roundNum;
                        int bytecodeAfterBroadcast = Clock.getBytecodeNum();
                        int bytecodeLimit = GameConstants.ROBOT_BYTECODE_LIMIT;
                        System.out.println("[TOWER_BUILT] Tower #" + towerID + " relayed TOWER_BUILT (value: 3333) to all towers - Bytecode: " + bytecodeAfterBroadcast + "/" + bytecodeLimit);
                        System.out.println("[TOWER_BUILT_FLOW] Tower #" + towerID + " ✓ SUCCESSFULLY REBROADCAST TOWER_BUILT | lastTowerBuiltRound updated to " + lastTowerBuiltRound);
                    } catch (Exception e) {
                        System.out.println("[TOWER_BUILT] Tower #" + towerID + " failed to relay TOWER_BUILT: " + e.getMessage());
                        System.out.println("[TOWER_BUILT_FLOW] Tower #" + towerID + " ✗ FAILED to rebroadcast TOWER_BUILT | exception: " + e.getMessage());
                    }
                } else {
                    System.out.println("[TOWER_BUILT] Tower #" + towerID + " skipping relay (already relayed TOWER_BUILT this round)");
                    System.out.println("[TOWER_BUILT_FLOW] Tower #" + towerID + " skipping rebroadcast | already relayed this round (deduplication)");
                }
                
                // When TOWER_BUILT is received AND chips >= 1000, broadcast STOP_SAVING to all towers
                if (currentChipsForTowerBuilt >= 1000) {
                    try {
                        System.out.println("[TOWER_BUILT_FLOW] Tower #" + towerID + " chips >= 1000, broadcasting STOP_SAVING (value: 2222)");
                        rc.broadcastMessage(2222);
                        int bytecodeAfterBroadcast = Clock.getBytecodeNum();
                        int bytecodeLimit = GameConstants.ROBOT_BYTECODE_LIMIT;
                        System.out.println("[TOWER_BUILT] Tower #" + towerID + " broadcasted STOP_SAVING (value: 2222) after TOWER_BUILT with chips " + currentChipsForTowerBuilt + " >= 1000 - Bytecode: " + bytecodeAfterBroadcast + "/" + bytecodeLimit);
                        System.out.println("[TOWER_BUILT_FLOW] Tower #" + towerID + " ✓ SUCCESSFULLY broadcasted STOP_SAVING after TOWER_BUILT");
                    } catch (Exception e) {
                        System.out.println("[TOWER_BUILT] Tower #" + towerID + " failed to broadcast STOP_SAVING after TOWER_BUILT: " + e.getMessage());
                        System.out.println("[TOWER_BUILT_FLOW] Tower #" + towerID + " ✗ FAILED to broadcast STOP_SAVING | exception: " + e.getMessage());
                    }
                } else {
                    System.out.println("[TOWER_BUILT] Tower #" + towerID + " received TOWER_BUILT but chips " + currentChipsForTowerBuilt + " < 1000 - not broadcasting STOP_SAVING");
                    System.out.println("[TOWER_BUILT_FLOW] Tower #" + towerID + " chips < 1000 (" + currentChipsForTowerBuilt + "), NOT broadcasting STOP_SAVING");
                }
            }
            
            // Check for Splasher count updates (values 4000-4999)
            if (msgValue >= 4000 && msgValue < 5000) {
                int splasherCountFromMessage = msgValue - 4000; // Decode count from message value
                if (splasherCountFromMessage > globalSplasherCount) {
                    globalSplasherCount = splasherCountFromMessage;
                    System.out.println("[SPLASHER_COUNT] Tower #" + towerID + " updated global Splasher count from message: " + globalSplasherCount + " (from #" + senderID + " at round " + roundNum + ")");
                }
            }
            
            // Check for Mopper count updates (values 5000-5999)
            if (msgValue >= 5000 && msgValue < 6000) {
                int mopperCountFromMessage = msgValue - 5000; // Decode count from message value
                if (mopperCountFromMessage > globalMopperCount) {
                    globalMopperCount = mopperCountFromMessage;
                    System.out.println("[MOPPER_COUNT] Tower #" + towerID + " updated global Mopper count from message: " + globalMopperCount + " (from #" + senderID + " at round " + roundNum + ")");
                }
            }
            
            if (msgValue >= 0 && msgValue < 1000) {
                if (msgValue > maxCounterFromMessages) {
                    maxCounterFromMessages = msgValue;
                }
            }
        }
        
        // Broadcast local Splasher count periodically for coordination
        // Use message values 4000-4999 to encode Splasher count (4000 + count)
        if (roundNum % 10 == 0) { // Broadcast every 10 rounds to avoid message spam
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
        
        // Broadcast local Mopper count periodically for coordination
        // Use message values 5000-5999 to encode Mopper count (5000 + count)
        if (roundNum % 10 == 0) { // Broadcast every 10 rounds to avoid message spam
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
        
        // Use location-based offset to ensure different towers spawn different types on same round
        // This creates a distributed round-robin pattern across towers
        // Use a better hash function to ensure different towers get different offsets
        // Multiply by larger primes to reduce collisions
        int locationHash = ((towerLoc.x * 73856093) ^ (towerLoc.y * 19349663)) % 3;
        if (locationHash < 0) locationHash = -locationHash; // Ensure positive
        
        // ============================================================================================
        // P3.2: QUOTA-BASED FORCED SAVING (HIGHEST PRIORITY - OVERRIDES MACRO-SAVING)
        // ============================================================================================
        // Quota check must occur BEFORE macro-saving check to ensure Splasher production is prioritized
        int currentChips = rc.getChips();
        int currentPaint = rc.getPaint();
        int currentSplasherQuota = calculateMinimumSplasherQuota(rc);
        int currentSplasherCount = getCurrentSplasherCount(rc);
        boolean quotaSavingNeeded = (currentSplasherCount < currentSplasherQuota) && ((currentChips < 400) || (currentPaint < 300));
        
        // Log quota check details every turn for diagnosis
        System.out.println("[SPLASHER_QUOTA_CHECK] Tower #" + towerID + " @ Round " + roundNum + 
                          " | Splasher Count: " + currentSplasherCount + 
                          " | Quota: " + currentSplasherQuota + 
                          " | Chips: " + currentChips + 
                          " | QuotaSavingNeeded: " + quotaSavingNeeded);
        System.out.println("[QUOTA_DIAG] Tower #" + towerID + " @ Round " + roundNum + " quota calculation | splasherCount=" + currentSplasherCount + " | splasherQuota=" + currentSplasherQuota + " | chips=" + currentChips + " | paint=" + currentPaint + " | quotaSavingNeeded=" + quotaSavingNeeded);
        
        if (quotaSavingNeeded) {
            // Force saving state to ensure we can afford a Splasher (400 chips minimum)
            boolean previousSavingState = savingChips;
            System.out.println("[QUOTA_DIAG] Tower #" + towerID + " quota-based saving TRIGGERED | previousSavingState=" + previousSavingState);
            
            if (!savingChips) {
                savingChips = true;
                System.out.println("[SPLASHER_QUOTA] Tower #" + towerID + " activating quota-based saving (Splasher count: " + currentSplasherCount + " < quota: " + currentSplasherQuota + ", chips: " + currentChips + " < 400)");
                System.out.println("[SAVE_CHIPS] Tower #" + towerID + " savingChips flag changed: " + previousSavingState + " -> " + savingChips);
                System.out.println("[QUOTA_DIAG] Tower #" + towerID + " state change | savingChips: " + previousSavingState + " -> " + savingChips + " (quota-based)");
                
                // Broadcast SAVE_CHIPS signal to propagate quota-based saving state
                try {
                    System.out.println("[SAVE_CHIPS_FLOW] Tower #" + towerID + " attempting to BROADCAST SAVE_CHIPS (value: 1111) for quota-based saving");
                    rc.broadcastMessage(1111);
                    int bytecodeAfterBroadcast = Clock.getBytecodeNum();
                    int bytecodeLimit = GameConstants.ROBOT_BYTECODE_LIMIT;
                    System.out.println("[SPLASHER_QUOTA] Tower #" + towerID + " broadcasted SAVE_CHIPS (value: 1111) for quota-based saving - Bytecode: " + bytecodeAfterBroadcast + "/" + bytecodeLimit);
                    System.out.println("[SAVE_CHIPS_FLOW] Tower #" + towerID + " ✓ SUCCESSFULLY BROADCAST SAVE_CHIPS for quota-based saving");
                } catch (Exception e) {
                    System.out.println("[SPLASHER_QUOTA] Tower #" + towerID + " failed to broadcast SAVE_CHIPS for quota-based saving: " + e.getMessage());
                    System.out.println("[SAVE_CHIPS_FLOW] Tower #" + towerID + " ✗ FAILED to broadcast SAVE_CHIPS for quota-based saving | exception: " + e.getMessage());
                }
            } else {
                System.out.println("[SPLASHER_QUOTA] Tower #" + towerID + " quota-based saving already active (Splasher count: " + currentSplasherCount + " < quota: " + currentSplasherQuota + ", chips: " + currentChips + " < 400)");
                System.out.println("[QUOTA_DIAG] Tower #" + towerID + " state unchanged | savingChips=" + savingChips + " (already true)");
            }
        }
        
        // ============================================================================================
        // MACRO-SAVING CHECK (SECONDARY PRIORITY - EVALUATES EVEN IF QUOTA SAVING IS ACTIVE)
        // ============================================================================================
        // Auto-disable saving if chips >= 1400 AND paint >= 300 (buffer safety mechanism - protects 1000 chips needed for construction)
        // Broadcast STOP_SAVING signal to all towers when resuming production
        // IMPORTANT: This check runs even when quotaSavingNeeded is true to prevent permanent saving with high chips
        // If chips >= 1400 AND paint >= 300, disable saving even if quota saving was triggered
        if (currentChips >= 1400 && currentPaint >= 300) {
                System.out.println("[SAVE_CHIPS_FLOW] Tower #" + towerID + " @ Round " + roundNum + " chips >= 1400 (" + currentChips + ") AND paint >= 300 (" + currentPaint + "), checking if should disable saving");
                if (savingChips) {
                    boolean previousSavingState = savingChips;
                    savingChips = false;
                    System.out.println("[SAVE_CHIPS] Tower #" + towerID + " has enough chips with buffer (" + currentChips + " >= 1400) AND paint (" + currentPaint + " >= 300) - setting savingChips=false");
                    System.out.println("[SAVE_CHIPS] Tower #" + towerID + " savingChips flag changed: " + previousSavingState + " -> " + savingChips);
                    System.out.println("[SAVE_CHIPS_FLOW] Tower #" + towerID + " state change | savingChips: " + previousSavingState + " -> " + savingChips + " (auto-disable, chips >= 1400 AND paint >= 300)");
                    
                    // Broadcast STOP_SAVING signal to all other towers
                    try {
                        System.out.println("[SAVE_CHIPS_FLOW] Tower #" + towerID + " attempting to BROADCAST STOP_SAVING (value: 2222) after auto-disable");
                        rc.broadcastMessage(2222);
                        int bytecodeAfterBroadcast = Clock.getBytecodeNum();
                        int bytecodeLimit = GameConstants.ROBOT_BYTECODE_LIMIT;
                        System.out.println("[SAVE_CHIPS] Tower #" + towerID + " broadcasted STOP_SAVING (value: 2222) to all towers - Bytecode: " + bytecodeAfterBroadcast + "/" + bytecodeLimit);
                        System.out.println("[SAVE_CHIPS_FLOW] Tower #" + towerID + " ✓ SUCCESSFULLY BROADCAST STOP_SAVING after auto-disable");
                    } catch (Exception e) {
                        System.out.println("[SAVE_CHIPS] Tower #" + towerID + " failed to broadcast STOP_SAVING: " + e.getMessage());
                        System.out.println("[SAVE_CHIPS_FLOW] Tower #" + towerID + " ✗ FAILED to broadcast STOP_SAVING | exception: " + e.getMessage());
                    }
                } else {
                    System.out.println("[SAVE_CHIPS_FLOW] Tower #" + towerID + " state unchanged | savingChips=" + savingChips + " (already false)");
                }
        } else {
            // Auto-save: If chips < 1400 OR paint < 300, and savingChips == false, enable saving
            // This ensures towers save chips even when soldiers cannot send messages
            // Buffer of 1400 protects the 1000 chips needed for tower construction
            // Paint threshold of 300 ensures we can afford Splashers
            if (currentChips < 1400 || currentPaint < 300) {
                System.out.println("[SAVE_CHIPS_FLOW] Tower #" + towerID + " @ Round " + roundNum + " chips < 1400 (" + currentChips + ") OR paint < 300 (" + currentPaint + "), checking if should enable auto-saving");
                if (!savingChips) {
                    boolean previousSavingState = savingChips;
                    savingChips = true;
                    System.out.println("[SAVE_CHIPS] Tower #" + towerID + " auto-saving chips (" + currentChips + " < 1400) OR paint (" + currentPaint + " < 300) - setting savingChips=true");
                    System.out.println("[SAVE_CHIPS] Tower #" + towerID + " savingChips flag changed: " + previousSavingState + " -> " + savingChips);
                    System.out.println("[SAVE_CHIPS_FLOW] Tower #" + towerID + " state change | savingChips: " + previousSavingState + " -> " + savingChips + " (auto-enable, chips < 1400 OR paint < 300)");
                    
                    // Broadcast SAVE_CHIPS to all other towers to propagate the state
                    try {
                        System.out.println("[SAVE_CHIPS_FLOW] Tower #" + towerID + " attempting to BROADCAST SAVE_CHIPS (value: 1111) after auto-saving");
                        rc.broadcastMessage(1111);
                        int bytecodeAfterBroadcast = Clock.getBytecodeNum();
                        int bytecodeLimit = GameConstants.ROBOT_BYTECODE_LIMIT;
                        System.out.println("[SAVE_CHIPS] Tower #" + towerID + " broadcasted SAVE_CHIPS (value: 1111) after auto-saving - Bytecode: " + bytecodeAfterBroadcast + "/" + bytecodeLimit);
                        System.out.println("[SAVE_CHIPS_FLOW] Tower #" + towerID + " ✓ SUCCESSFULLY BROADCAST SAVE_CHIPS after auto-saving");
                    } catch (Exception e) {
                        System.out.println("[SAVE_CHIPS] Tower #" + towerID + " failed to broadcast SAVE_CHIPS after auto-saving: " + e.getMessage());
                        System.out.println("[SAVE_CHIPS_FLOW] Tower #" + towerID + " ✗ FAILED to broadcast SAVE_CHIPS after auto-saving | exception: " + e.getMessage());
                    }
                } else {
                    System.out.println("[SAVE_CHIPS_FLOW] Tower #" + towerID + " state unchanged | savingChips=" + savingChips + " (already true)");
                }
                
                // Log chip status periodically when saving or when chips are low
                if (roundNum % 50 == 0) {
                    System.out.println("[SAVE_CHIPS] Tower #" + towerID + " checking savingChips flag: value=" + savingChips + ", chips: " + currentChips + " < 1400 OR paint: " + currentPaint + " < 300");
                }
            } else {
                // Chips >= 1400 AND paint >= 300, but savingChips is already false
                System.out.println("[SAVE_CHIPS_FLOW] Tower #" + towerID + " state unchanged | savingChips=" + savingChips + " (already false, chips >= 1400 AND paint >= 300)");
            }
        }
        
        // Always use location-based offset to prevent all towers from syncing to same counter
        // This ensures different towers spawn different types on the same round
        // Strategy: Counter only advances after successful builds, not based on round number
        // This prevents counter from advancing when production is blocked
        int towerOffset = locationHash; // Each tower gets a unique offset (0, 1, or 2)
        
        System.out.println("[SPAWN_INDEX] Tower #" + towerID + " @ Round " + roundNum + " calculating spawn index | locationHash=" + locationHash + " | towerOffset=" + towerOffset + " | maxCounterFromMessages=" + maxCounterFromMessages + " | globalSpawnCounter=" + globalSpawnCounter);
        
        // Determine base counter - prioritize messages, then use previous counter, only initialize if needed
        if (maxCounterFromMessages >= 0) {
            // We have messages - use the maximum counter from other towers
            // Round to nearest multiple of 3 to maintain alignment, then add location offset
            int messageBase = (maxCounterFromMessages / 3) * 3;
            globalSpawnCounter = messageBase + towerOffset;
            spawnIndex = calculateNextSpawnIndex(globalSpawnCounter);
            UnitType mappedType = getUnitTypeForSpawnIndex(spawnIndex);
            System.out.println("[SPAWN_INDEX] Tower #" + towerID + " calculated from messages | maxCounterFromMessages: " + maxCounterFromMessages + 
                              " | messageBase: " + messageBase + " | towerOffset: " + towerOffset + 
                              " | spawnIndex: " + spawnIndex + " | globalSpawnCounter: " + globalSpawnCounter + 
                              " | maps to: " + mappedType);
        } else if (globalSpawnCounter >= 0) {
            // We have a previous counter - use it (it already includes location offset)
            // Counter is frozen when production is blocked, only advances after successful builds
            // Just recalculate spawn index from it
            spawnIndex = calculateNextSpawnIndex(globalSpawnCounter);
            UnitType mappedType = getUnitTypeForSpawnIndex(spawnIndex);
            System.out.println("[SPAWN_INDEX] Tower #" + towerID + " using previous counter | globalSpawnCounter: " + globalSpawnCounter + 
                              " | spawnIndex: " + spawnIndex + " | maps to: " + mappedType);
        } else {
            // First spawn - initialize counter with round number + location offset
            int baseCounter = roundNum * 3;
            spawnIndex = calculateNextSpawnIndex(baseCounter + towerOffset);
            globalSpawnCounter = baseCounter + towerOffset;
            UnitType mappedType = getUnitTypeForSpawnIndex(spawnIndex);
            System.out.println("[SPAWN_INDEX] Tower #" + towerID + " first spawn | roundNum: " + roundNum + 
                              " | baseCounter: " + baseCounter + " | towerOffset: " + towerOffset + 
                              " | spawnIndex: " + spawnIndex + " | globalSpawnCounter: " + globalSpawnCounter + 
                              " | maps to: " + mappedType);
        }
        
        // Log what unit type spawnIndex maps to (redundant but kept for clarity)
        UnitType mappedType = getUnitTypeForSpawnIndex(spawnIndex);
        System.out.println("[SPAWN_INDEX] Tower #" + towerID + " spawnIndex " + spawnIndex + " maps to: " + mappedType + " (0=SPLASHER, 1=SOLDIER, 2=MOPPER)");
        
        // Quota-based production with paint saving mechanism
        // Skip production if saving chips for construction
        System.out.println("[PRODUCTION_BLOCKING] Tower #" + towerID + " @ Round " + roundNum + " production decision | savingChips=" + savingChips + " | chips=" + currentChips + " | paint=" + currentPaint);
        
        if (!savingChips) {
            // Log production decision with full context
            // Re-read paint to get current value (may have changed since quota check)
            currentPaint = rc.getPaint();
            System.out.println("[PRODUCTION] Tower #" + towerID + " attempting production @ Round " + roundNum + 
                              " | savingChips=false | chips: " + currentChips + " | paint: " + currentPaint);
            System.out.println("[PRODUCTION_BLOCKING] Tower #" + towerID + " production check PASSED | savingChips=false, proceeding with production logic");
            
            // ============================================================================================
            // P2: PAINT SAVING MECHANISM
            // ============================================================================================
            // Pause production if paint < 300 (Splasher requirement)
            // Exception: Allow Mopper production ONLY if paint >= 100 AND Mopper quota unmet AND Splasher quota is met
            // Block Mopper production when Splasher quota unmet to force paint saving for high-priority units
            if (currentPaint < 300) {
                int splasherQuota = calculateMinimumSplasherQuota(rc);
                int globalSplasherCount = getCurrentSplasherCount(rc);
                boolean splasherQuotaMet = globalSplasherCount >= splasherQuota;
                
                // Check Mopper quota - only allow Mopper production if Splasher quota is met OR emergency case
                int globalMopperCount = getGlobalMopperCount(rc);
                if (currentPaint >= 100 && globalMopperCount < MOPPER_UTILITY_QUOTA && splasherQuotaMet) {
                    System.out.println("[PAINT_SHORTAGE] Tower #" + towerID + " paint: " + currentPaint + " < 300, but Mopper quota unmet (" + globalMopperCount + " < " + MOPPER_UTILITY_QUOTA + ") and Splasher quota met - allowing Mopper production");
                    // Allow Mopper production (will be handled in quota-based production below)
                } else {
                    if (currentPaint >= 100 && !splasherQuotaMet) {
                        System.out.println("[PAINT_SHORTAGE] Tower #" + towerID + " paint: " + currentPaint + " < 300, Splasher quota unmet (" + globalSplasherCount + " < " + splasherQuota + ") - blocking ALL production to save paint");
                    } else {
                        System.out.println("[PAINT_SHORTAGE] Tower #" + towerID + " pausing production - paint: " + currentPaint + " < 300 (Splasher requirement)");
                    }
                    return; // Exit early, accumulate paint
                }
            }
            
            // ============================================================================================
            // P2: COMBINED RESOURCE CHECKS AND P3: QUOTA-BASED PRODUCTION
            // ============================================================================================
            // Priority 1: Splasher (if quota unmet AND chips >= 400 AND paint >= 300) - HIGHEST PRIORITY
            // Priority 2: Soldier (if quota unmet AND chips >= 250 AND paint >= 200) - P4.1 SOLDIER QUOTA SYSTEM
            // Priority 3: Mopper (if quota unmet AND chips >= 300 AND paint >= 100) - LOWEST PRIORITY
            
            // Priority 1: Splasher production
            System.out.println("[PRODUCTION_BLOCKING] Tower #" + towerID + " checking Splasher production | chips=" + currentChips + " (need >=400) | paint=" + currentPaint + " (need >=300)");
            if (currentChips >= 400 && currentPaint >= 300) {
                int splasherQuota = calculateMinimumSplasherQuota(rc);
                int globalSplasherCount = getCurrentSplasherCount(rc);
                
                System.out.println("[QUOTA_CHECK] Tower #" + towerID + " | Splasher quota: " + splasherQuota + " | current count: " + globalSplasherCount);
                System.out.println("[QUOTA_DIAG] Tower #" + towerID + " Splasher production check | quota=" + splasherQuota + " | count=" + globalSplasherCount + " | quotaMet=" + (globalSplasherCount >= splasherQuota));
                
                if (globalSplasherCount < splasherQuota) {
                    System.out.println("[QUOTA_PRODUCTION] Tower #" + towerID + " attempting to build SPLASHER (quota unmet: " + globalSplasherCount + " < " + splasherQuota + ")");
                    // Try to build Splasher
                    for (int i = 0; i < directions.length && !built; i++) {
                        Direction dir = directions[(rng.nextInt(directions.length) + i) % directions.length];
                        MapLocation nextLoc = rc.getLocation().add(dir);
                        
                        if (!rc.onTheMap(nextLoc)) {
                            continue;
                        }
                        
                        if (rc.canBuildRobot(UnitType.SPLASHER, nextLoc)) {
                            // Defensive resource check: re-check resources immediately before buildRobot()
                            int chipsBeforeBuild = rc.getChips();
                            int paintBeforeBuild = rc.getPaint();
                            System.out.println("[DEFENSIVE_CHECK] Tower #" + towerID + " re-checking resources before SPLASHER build | chips=" + chipsBeforeBuild + " | paint=" + paintBeforeBuild);
                            
                            try {
                                rc.buildRobot(UnitType.SPLASHER, nextLoc);
                                System.out.println("[QUOTA_PRODUCTION] ✓ BUILT A SPLASHER at " + nextLoc + " (quota-based production, chips: " + currentChips + ", paint: " + currentPaint + ")");
                                built = true;
                                // Increment global spawn counter after successful build
                                globalSpawnCounter++;
                                // Broadcast updated counter to other towers
                                try {
                                    int counterValue = globalSpawnCounter % 1000; // Ensure value is in range 0-999
                                    rc.broadcastMessage(counterValue);
                                    System.out.println("[SPAWN_INDEX] Tower #" + towerID + " broadcasted updated globalSpawnCounter: " + globalSpawnCounter + " (value: " + counterValue + ") after SPLASHER build");
                                } catch (Exception e) {
                                    System.out.println("[SPAWN_INDEX] Tower #" + towerID + " failed to broadcast counter after SPLASHER build: " + e.getMessage());
                                }
                                break;
                            } catch (GameActionException e) {
                                // Exception handling: log exception type and bytecode penalty
                                GameActionExceptionType exceptionType = e.getType();
                                int bytecodeAfterException = Clock.getBytecodeNum();
                                int bytecodeLimit = GameConstants.ROBOT_BYTECODE_LIMIT;
                                System.out.println("[EXCEPTION] Tower #" + towerID + " buildRobot(SPLASHER) failed | exceptionType=" + exceptionType + " | bytecode=" + bytecodeAfterException + "/" + bytecodeLimit + " | penalty=500");
                                System.out.println("[EXCEPTION] Tower #" + towerID + " NOT incrementing spawn counter due to exception");
                                // Do NOT increment spawn counter or broadcast on exception
                                // Continue to next location
                            }
                        }
                    }
                    
                    if (!built) {
                        System.out.println("[QUOTA_PRODUCTION] ✗ Failed to build SPLASHER (no valid location)");
                    }
                } else {
                    System.out.println("[QUOTA_CHECK] Tower #" + towerID + " Splasher quota met (" + globalSplasherCount + " >= " + splasherQuota + ") - skipping Splasher production");
                }
            }
            
            // Priority 2: Soldier production (P4.1 SOLDIER QUOTA SYSTEM - runs BEFORE Mopper)
            // Soldiers are prioritized for tower building when quota unmet
            // Allow Soldier production at paint >= 200 even if paint < 300 (if Splasher quota met)
            System.out.println("[SPAWN_DIAG] Tower #" + towerID + " @ Round " + roundNum + " checking Soldier production (P4.1) | built=" + built + " | chips=" + currentChips + " (need >=250) | paint=" + currentPaint + " (need >=200)");
            
            if (!built && currentChips >= 250 && currentPaint >= 200) {
                int globalSoldierCount = getGlobalSoldierCount(rc);
                
                System.out.println("[SPAWN_DIAG] Tower #" + towerID + " Soldier production (P4.1): resource check PASSED | globalSoldierCount=" + globalSoldierCount + " | quota=" + SOLDIER_UTILITY_QUOTA);
                System.out.println("[QUOTA_CHECK] Tower #" + towerID + " | Soldier quota: " + SOLDIER_UTILITY_QUOTA + " | current count: " + globalSoldierCount);
                
                if (globalSoldierCount < SOLDIER_UTILITY_QUOTA) {
                    System.out.println("[SPAWN_DIAG] Tower #" + towerID + " Soldier production (P4.1): quota check PASSED | globalSoldierCount=" + globalSoldierCount + " < quota=" + SOLDIER_UTILITY_QUOTA);
                    System.out.println("[QUOTA_PRODUCTION] Tower #" + towerID + " attempting to build SOLDIER (P4.1 quota unmet: " + globalSoldierCount + " < " + SOLDIER_UTILITY_QUOTA + ")");
                    // Try to build Soldier
                    int buildAttempts = 0;
                    for (int i = 0; i < directions.length && !built; i++) {
                        Direction dir = directions[(rng.nextInt(directions.length) + i) % directions.length];
                        MapLocation nextLoc = rc.getLocation().add(dir);
                        buildAttempts++;
                        
                        if (!rc.onTheMap(nextLoc)) {
                            System.out.println("[SPAWN_DIAG] Tower #" + towerID + " Soldier build attempt #" + buildAttempts + ": location " + nextLoc + " is off map");
                            continue;
                        }
                        
                        boolean canBuild = rc.canBuildRobot(UnitType.SOLDIER, nextLoc);
                        System.out.println("[SPAWN_DIAG] Tower #" + towerID + " Soldier build attempt #" + buildAttempts + ": location " + nextLoc + " | canBuildRobot=" + canBuild);
                        
                        if (canBuild) {
                            // Defensive resource check: re-check resources immediately before buildRobot()
                            int chipsBeforeBuild = rc.getChips();
                            int paintBeforeBuild = rc.getPaint();
                            System.out.println("[DEFENSIVE_CHECK] Tower #" + towerID + " re-checking resources before SOLDIER build | chips=" + chipsBeforeBuild + " | paint=" + paintBeforeBuild);
                            
                            try {
                                rc.buildRobot(UnitType.SOLDIER, nextLoc);
                                System.out.println("[QUOTA_PRODUCTION] ✓ BUILT A SOLDIER at " + nextLoc + " (P4.1 quota-based production, chips: " + currentChips + ", paint: " + currentPaint + ")");
                                System.out.println("[SPAWN_DIAG] Tower #" + towerID + " ✓ SUCCESSFULLY BUILT SOLDIER at " + nextLoc + " after " + buildAttempts + " attempts");
                                built = true;
                                // Increment global spawn counter after successful build
                                globalSpawnCounter++;
                                // Broadcast updated counter to other towers
                                try {
                                    int counterValue = globalSpawnCounter % 1000; // Ensure value is in range 0-999
                                    rc.broadcastMessage(counterValue);
                                    System.out.println("[SPAWN_INDEX] Tower #" + towerID + " broadcasted updated globalSpawnCounter: " + globalSpawnCounter + " (value: " + counterValue + ") after SOLDIER build");
                                } catch (Exception e) {
                                    System.out.println("[SPAWN_INDEX] Tower #" + towerID + " failed to broadcast counter after SOLDIER build: " + e.getMessage());
                                }
                                break;
                            } catch (GameActionException e) {
                                // Exception handling: log exception type and bytecode penalty
                                GameActionExceptionType exceptionType = e.getType();
                                int bytecodeAfterException = Clock.getBytecodeNum();
                                int bytecodeLimit = GameConstants.ROBOT_BYTECODE_LIMIT;
                                System.out.println("[EXCEPTION] Tower #" + towerID + " buildRobot(SOLDIER) failed | exceptionType=" + exceptionType + " | bytecode=" + bytecodeAfterException + "/" + bytecodeLimit + " | penalty=500");
                                System.out.println("[EXCEPTION] Tower #" + towerID + " NOT incrementing spawn counter due to exception");
                                // Do NOT increment spawn counter or broadcast on exception
                                // Continue to next location
                            }
                        }
                    }
                    
                    if (!built) {
                        System.out.println("[QUOTA_PRODUCTION] ✗ Failed to build SOLDIER (P4.1) (no valid location)");
                        System.out.println("[SPAWN_DIAG] Tower #" + towerID + " ✗ FAILED to build SOLDIER after " + buildAttempts + " attempts - no valid location found");
                    }
                } else {
                    System.out.println("[QUOTA_CHECK] Tower #" + towerID + " Soldier quota met (" + globalSoldierCount + " >= " + SOLDIER_UTILITY_QUOTA + ") - skipping Soldier production (P4.1)");
                    System.out.println("[SPAWN_DIAG] Tower #" + towerID + " Soldier production (P4.1): quota check FAILED | globalSoldierCount=" + globalSoldierCount + " >= quota=" + SOLDIER_UTILITY_QUOTA + " | BLOCKING production");
                }
            } else {
                if (built) {
                    System.out.println("[SPAWN_DIAG] Tower #" + towerID + " Soldier production (P4.1): SKIPPED - already built another unit this turn");
                } else if (currentChips < 250) {
                    System.out.println("[SPAWN_DIAG] Tower #" + towerID + " Soldier production (P4.1): resource check FAILED | chips=" + currentChips + " < 250 | BLOCKING production");
                } else if (currentPaint < 200) {
                    System.out.println("[SPAWN_DIAG] Tower #" + towerID + " Soldier production (P4.1): resource check FAILED | paint=" + currentPaint + " < 200 | BLOCKING production");
                }
            }
            
            // Priority 3: Mopper production (only if neither Splasher nor Soldier were built AND quota unmet AND Splasher quota is met)
            // Block Mopper production when Splasher quota unmet to prioritize high-priority units
            System.out.println("[PRODUCTION_BLOCKING] Tower #" + towerID + " checking Mopper production | built=" + built + " | chips=" + currentChips + " (need >=300) | paint=" + currentPaint + " (need >=100)");
            if (!built && currentChips >= 300 && currentPaint >= 100) {
                int splasherQuota = calculateMinimumSplasherQuota(rc);
                int globalSplasherCount = getCurrentSplasherCount(rc);
                boolean splasherQuotaMet = globalSplasherCount >= splasherQuota;
                
                System.out.println("[QUOTA_DIAG] Tower #" + towerID + " Mopper production check | splasherQuota=" + splasherQuota + " | splasherCount=" + globalSplasherCount + " | splasherQuotaMet=" + splasherQuotaMet);
                
                // Only allow Mopper production if Splasher quota is met (to avoid defaulting to cheap units)
                if (splasherQuotaMet) {
                    int globalMopperCount = getGlobalMopperCount(rc);
                    
                    System.out.println("[QUOTA_CHECK] Tower #" + towerID + " | Mopper quota: " + MOPPER_UTILITY_QUOTA + " | current count: " + globalMopperCount);
                    System.out.println("[QUOTA_DIAG] Tower #" + towerID + " Mopper quota check | quota=" + MOPPER_UTILITY_QUOTA + " | count=" + globalMopperCount + " | quotaMet=" + (globalMopperCount >= MOPPER_UTILITY_QUOTA));
                    
                    if (globalMopperCount < MOPPER_UTILITY_QUOTA) {
                        System.out.println("[QUOTA_PRODUCTION] Tower #" + towerID + " attempting to build MOPPER (quota unmet: " + globalMopperCount + " < " + MOPPER_UTILITY_QUOTA + ", Splasher quota met)");
                        // Try to build Mopper
                        for (int i = 0; i < directions.length && !built; i++) {
                            Direction dir = directions[(rng.nextInt(directions.length) + i) % directions.length];
                            MapLocation nextLoc = rc.getLocation().add(dir);
                            
                            if (!rc.onTheMap(nextLoc)) {
                                continue;
                            }
                            
                            if (rc.canBuildRobot(UnitType.MOPPER, nextLoc)) {
                                // Defensive resource check: re-check resources immediately before buildRobot()
                                int chipsBeforeBuild = rc.getChips();
                                int paintBeforeBuild = rc.getPaint();
                                System.out.println("[DEFENSIVE_CHECK] Tower #" + towerID + " re-checking resources before MOPPER build | chips=" + chipsBeforeBuild + " | paint=" + paintBeforeBuild);
                                
                                try {
                                    rc.buildRobot(UnitType.MOPPER, nextLoc);
                                    System.out.println("[QUOTA_PRODUCTION] ✓ BUILT A MOPPER at " + nextLoc + " (quota-based production, chips: " + currentChips + ", paint: " + currentPaint + ")");
                                    built = true;
                                    // Increment global spawn counter after successful build
                                    globalSpawnCounter++;
                                    // Broadcast updated counter to other towers
                                    try {
                                        int counterValue = globalSpawnCounter % 1000; // Ensure value is in range 0-999
                                        rc.broadcastMessage(counterValue);
                                        System.out.println("[SPAWN_INDEX] Tower #" + towerID + " broadcasted updated globalSpawnCounter: " + globalSpawnCounter + " (value: " + counterValue + ") after MOPPER build");
                                    } catch (Exception e) {
                                        System.out.println("[SPAWN_INDEX] Tower #" + towerID + " failed to broadcast counter after MOPPER build: " + e.getMessage());
                                    }
                                    break;
                                } catch (GameActionException e) {
                                    // Exception handling: log exception type and bytecode penalty
                                    GameActionExceptionType exceptionType = e.getType();
                                    int bytecodeAfterException = Clock.getBytecodeNum();
                                    int bytecodeLimit = GameConstants.ROBOT_BYTECODE_LIMIT;
                                    System.out.println("[EXCEPTION] Tower #" + towerID + " buildRobot(MOPPER) failed | exceptionType=" + exceptionType + " | bytecode=" + bytecodeAfterException + "/" + bytecodeLimit + " | penalty=500");
                                    System.out.println("[EXCEPTION] Tower #" + towerID + " NOT incrementing spawn counter due to exception");
                                    // Do NOT increment spawn counter or broadcast on exception
                                    // Continue to next location
                                }
                            }
                        }
                        
                        if (!built) {
                            System.out.println("[QUOTA_PRODUCTION] ✗ Failed to build MOPPER (no valid location)");
                        }
                    } else {
                        System.out.println("[QUOTA_CHECK] Tower #" + towerID + " Mopper quota met (" + globalMopperCount + " >= " + MOPPER_UTILITY_QUOTA + ") - skipping Mopper production");
                    }
                } else {
                    System.out.println("[QUOTA_CHECK] Tower #" + towerID + " blocking Mopper production - Splasher quota unmet (" + globalSplasherCount + " < " + splasherQuota + ")");
                }
            }
            
            if (!built) {
                System.out.println("[PRODUCTION] Tower #" + towerID + " @ Round " + roundNum + " NO PRODUCTION | " +
                                  "chips: " + currentChips + " | paint: " + currentPaint + 
                                  " | quota/resource checks failed");
                System.out.println("[PRODUCTION_BLOCKING] Tower #" + towerID + " production BLOCKED | reason: quota/resource checks failed | chips=" + currentChips + " | paint=" + currentPaint);
            }
        } else {
            // Production halted due to chip saving
            int haltChips = rc.getChips();
            int haltPaint = rc.getPaint();
            System.out.println("[PRODUCTION] Tower #" + towerID + " @ Round " + roundNum + " SKIPPED production | " +
                              "savingChips=true | chips: " + haltChips + " | paint: " + haltPaint + 
                              " | spawnIndex: " + spawnIndex + " | globalSpawnCounter: " + globalSpawnCounter);
            System.out.println("[PRODUCTION_BLOCKING] Tower #" + towerID + " production BLOCKED | reason: savingChips=true | chips=" + haltChips + " | paint=" + haltPaint + " | spawnIndex=" + spawnIndex);
            if (turnCount % 20 == 0) {
                System.out.println("[SAVE_CHIPS] Tower #" + towerID + " production HALTED - saving chips for construction (chips: " + haltChips + " < 1400, savingChips=true)");
            }
        }

        // Set indicator string showing paint/chip status and quotas
        int currentChipsForIndicator = rc.getChips();
        int currentPaintForIndicator = rc.getPaint();
        int splasherQuotaForIndicator = calculateMinimumSplasherQuota(rc);
        int splasherCountForIndicator = getCurrentSplasherCount(rc);
        int soldierCountForIndicator = getGlobalSoldierCount(rc);
        int mopperCountForIndicator = getGlobalMopperCount(rc);
        String indicator = String.format("Chips: %d | Paint: %d | Splasher: %d/%d | Soldier: %d/%d | Mopper: %d/%d | Saving: %s",
            currentChipsForIndicator, currentPaintForIndicator,
            splasherCountForIndicator, splasherQuotaForIndicator,
            soldierCountForIndicator, SOLDIER_UTILITY_QUOTA,
            mopperCountForIndicator, MOPPER_UTILITY_QUOTA,
            savingChips);
        rc.setIndicatorString(indicator);
        
        // TODO: can we attack other bots?
    }

    //-----------------------start of the new version (calling new functions) of runSoldier call <-----------------

public static void runSoldier(RobotController rc) throws GameActionException {
    System.out.println("DEBUG: runSoldier called for robot at " + rc.getLocation());
    
    // Update memory of known allied towers by scanning nearby robots
    // This should be done first each turn to keep memory current
    System.out.println("DEBUG: runSoldier - Updating known allied tower locations");
    SoldierFunctions.updateKnownAlliedTowers(rc, knownAlliedTowerLocations);
    
    // Find the closest visible ruin using distance squared comparison
    // Pass memory set to avoid re-checking known towers
    MapLocation targetLoc = SoldierFunctions.findClosestRuin(rc, knownAlliedTowerLocations);
    
    System.out.println("DEBUG: runSoldier found targetLoc: " + targetLoc);
    
    // Validate target location: check if it's occupied by an allied tower
    // This prevents soldiers from getting stuck targeting ruins that have been claimed
    if (targetLoc != null) {
        System.out.println("DEBUG: runSoldier validating targetLoc " + targetLoc + " for allied tower");
        if (SoldierFunctions.isOccupiedByAlliedTower(rc, targetLoc)) {
            System.out.println("DEBUG: runSoldier - Target ruin at " + targetLoc + " is occupied by allied tower. Transitioning to exploration.");
            targetLoc = null; // Clear target to force transition to exploration/attack mode
        } else {
            System.out.println("DEBUG: runSoldier - Target ruin at " + targetLoc + " is valid, proceeding with construction");
            // Send SAVE_CHIPS signal early when we start working on a pattern and chips < 1400
            // This ensures towers stop production early enough for chips to accumulate (buffer threshold)
            int currentChips = rc.getChips();
            if (currentChips < 1400) {
                System.out.println("[SAVE_CHIPS] Soldier #" + rc.getID() + " found target ruin at " + targetLoc + " with chips " + currentChips + " < 1400 - sending SAVE_CHIPS signal");
                SoldierFunctions.broadcastSaveChipsSignal(rc);
            }
        }
    } else {
        System.out.println("DEBUG: runSoldier - No targetLoc found, will attack enemies");
    }
    
    if (targetLoc != null) {
        // Use the closest ruin location as the target
        // NEW: Use smart movement to approach the ruin
        System.out.println("DEBUG: runSoldier - Moving toward target " + targetLoc);
        SoldierFunctions.moveToObjective(rc, targetLoc, directions);

        // Check again if target is still valid BEFORE marking/working on pattern
        // This prevents soldiers from continuing to work on ruins that were just claimed
        System.out.println("DEBUG: runSoldier - Re-validating targetLoc " + targetLoc + " before pattern work");
        if (SoldierFunctions.isOccupiedByAlliedTower(rc, targetLoc)) {
            System.out.println("DEBUG: runSoldier - Target ruin at " + targetLoc + " became occupied by allied tower. Breaking out.");
            targetLoc = null; // Clear target to break out of construction logic
        } else {
            System.out.println("DEBUG: runSoldier - Target still valid, marking pattern");
            // Mark the pattern we need to draw to build a tower here if we haven't already.
            MapLocation shouldBeMarked = targetLoc.subtract(rc.getLocation().directionTo(targetLoc));
            if (rc.senseMapInfo(shouldBeMarked).getMark() == PaintType.EMPTY && rc.canMarkTowerPattern(UnitType.LEVEL_ONE_PAINT_TOWER, targetLoc)) {
                rc.markTowerPattern(UnitType.LEVEL_ONE_PAINT_TOWER, targetLoc);
                System.out.println("DEBUG: runSoldier - Marked tower pattern at " + targetLoc);
            }
            
            // Check one more time before painting (pattern might have been marked earlier)
            System.out.println("DEBUG: runSoldier - Final validation before painting");
            if (!SoldierFunctions.isOccupiedByAlliedTower(rc, targetLoc)) {
                System.out.println("DEBUG: runSoldier - Target still valid, painting pattern");
                // Send periodic SAVE_CHIPS signal while painting pattern is in progress and chips < 1400
                // This ensures towers continue to save chips while we're working on the pattern (buffer threshold)
                int currentChips = rc.getChips();
                if (currentChips < 1400) {
                    System.out.println("[SAVE_CHIPS] Soldier #" + rc.getID() + " painting pattern at " + targetLoc + " with chips " + currentChips + " < 1400 - sending periodic SAVE_CHIPS signal");
                    SoldierFunctions.broadcastSaveChipsSignal(rc);
                }
                // Fill in any spots in the pattern with the appropriate paint.
                for (MapInfo patternTile : rc.senseNearbyMapInfos(targetLoc, 8)) {
                    if (patternTile.getMark() != patternTile.getPaint() && patternTile.getMark() != PaintType.EMPTY) {
                        boolean useSecondaryColor = patternTile.getMark() == PaintType.ALLY_SECONDARY;
                        if (rc.canAttack(patternTile.getMapLocation()))
                            rc.attack(patternTile.getMapLocation(), useSecondaryColor);
                    }
                }
                // NEW: Monitor chips and complete tower when painting is complete and chips >= 1000.
                // This continuously polls rc.getChips() after painting is complete to know the precise
                // moment the team has 1000 chips required for finalization.
                SoldierFunctions.monitorChipsAndCompleteTower(rc, targetLoc);
            } else {
                System.out.println("DEBUG: runSoldier - Target ruin at " + targetLoc + " became occupied during pattern work. Stopping.");
                targetLoc = null;
            }
        }
    }
    
    // If targetLoc is null (either from start or cleared during checks), engage enemies
    if (targetLoc == null) {
        System.out.println("DEBUG: runSoldier - No valid target, attacking enemies or exploring");
        // NEW: If no ruin, prioritize enemy engagement or exploration
        SoldierFunctions.attackNearestEnemy(rc, directions);

        // Optionally, move toward a strategic location (e.g., center of map or rally point)
        // moveToObjective(rc, new MapLocation(10, 10));
    } else {
        System.out.println("DEBUG: runSoldier - Completed construction work for turn");
    }

}
//-----------------------end of the new version (calling new functions) of runSoldier call <-----------------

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

        // Attempt to find an enemy tile and move there.
        // Attack the enemy tile if it is in range
        // if no enemy tile exists, move randomly.
        MapLocation enemyLoc = MopperFunctions.findEnemyTile(rc);
        Direction dir = null;                                               // placeholder direction variable - determine where to move the bot

        if (enemyLoc == null) { 
            dir = directions[rng.nextInt(directions.length)];                                            // no enemy robot or enemy paint tile found in vision radius, move randomly
            MopperFunctions.moveTowardEnemyTile(rc, null, dir);                              // move randomly
        } else {                                                            // found an enemy tile - move toward it and attack adjacent enemies
            dir = rc.getLocation().directionTo(enemyLoc);                   // get the direction toward the enemy tile

            if (enemyLoc.isAdjacentTo(rc.getLocation())) {                  // enemy tile is adjacent to current location
                RobotInfo enemyBot = rc.senseRobotAtLocation(enemyLoc);     // check if there is an enemy bot
                if (enemyBot != null) {                                     // enemy bot found
                    // there is an enemy robot, check team and type
                    Team enemyBotTeam = enemyBot.getTeam();                 // ensure the enemyBot is an opponent
                    UnitType enemyBotType = enemyBot.getType();             // confirm the enemyBot is a robot (not a tower)


                    if (enemyBotTeam == rc.getTeam().opponent() && 
                    (enemyBotType == UnitType.MOPPER || enemyBotType == UnitType.SOLDIER || enemyBotType == UnitType.SPLASHER)) {
                        // mop swing if possible, otherwise, do a standard attack
                        if (rc.canMopSwing(dir)){
                            if (rc.isActionReady()) {                       // do not mop swing if action is not ready
                                rc.mopSwing(dir);
                                System.out.println("Mop Swing! Booyah!");
                            }
                        } else {                                            // mop swing not possible
                            //System.out.println("Standard Mopper attack");
                            MopperFunctions.attackEnemyTile(rc, enemyLoc);                  // standard mopper attack
                        }
                    } else {                                                // enemy bot is a tower or bot is an ally
                        // move randomly
                        dir = directions[rng.nextInt(directions.length)];
                        MopperFunctions.moveTowardEnemyTile(rc, null, dir);                  // move randomly
                    }
                } else {                                                    // no enemy bot found, move toward enemy loc
                    MopperFunctions.attackEnemyTile(rc, enemyLoc);                          // standard mopper attack
                }
            } else {
                // at this point, the enemy tile is not adjacent to the current location
                
                MopperFunctions.moveTowardEnemyTile(rc, dir, null);                               // move toward the enemy tile
            }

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
        
        // Find and attack the best target
        MapLocation bestTarget = SplasherFunctions.findBestAttackTarget(rc);
        if (bestTarget != null && SplasherFunctions.shouldAttack(rc, bestTarget)) {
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
    trySpawnUnits(rc);
    
    // Handle communication
    handleTowerCommunication(rc);
    
    // Passive resource generation happens automatically
    String towerType = rc.getType().toString().contains("MONEY") ? "Money" : "Paint";
    int level = getTowerLevel(rc);
    rc.setIndicatorString(towerType + " Tower L" + level + " | Paint: " + rc.getPaint() + 
                         " | Chips: " + rc.getChips());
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
    Direction dir = directions[rng.nextInt(directions.length)];
    MapLocation spawnLoc = rc.getLocation().add(dir);
    
    // Simple spawn priority: Soldiers > Splashers > Moppers
    // You can make this more sophisticated based on game state
    int chips = rc.getChips();
    int paint = rc.getPaint();
    
    // Soldiers: Good all-around unit
    if (chips >= 250 && paint >= 200 && rc.canBuildRobot(UnitType.SOLDIER, spawnLoc)) {
        rc.buildRobot(UnitType.SOLDIER, spawnLoc);
        System.out.println("Spawned SOLDIER at " + spawnLoc);
        return;
    }
    
    // Splashers: Area control
    if (chips >= 400 && paint >= 300 && rc.canBuildRobot(UnitType.SPLASHER, spawnLoc)) {
        rc.buildRobot(UnitType.SPLASHER, spawnLoc);
        System.out.println("Spawned SPLASHER at " + spawnLoc);
        return;
    }
    
    // Moppers: Support and paint transfer
    if (chips >= 300 && paint >= 100 && rc.canBuildRobot(UnitType.MOPPER, spawnLoc)) {
        rc.buildRobot(UnitType.MOPPER, spawnLoc);
        System.out.println("Spawned MOPPER at " + spawnLoc);
        return;
    }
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
