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
    static int globalSpawnCounter = -1;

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
     * Count unit types (Soldiers, Splashers, Moppers) from nearby allied units.
     * Excludes towers from the count.
     * @param rc The RobotController
     * @return Array with [soldiers, splashers, moppers] counts
     */
    public static int[] countUnitTypes(RobotController rc) throws GameActionException {
        // Check bytecode limit early
        if (Clock.getBytecodeNum() > 19000) {
            // Return zero counts if approaching bytecode limit
            return new int[]{0, 0, 0};
        }
        
        RobotInfo[] nearbyRobots = rc.senseNearbyRobots(-1, rc.getTeam());
        if (nearbyRobots == null) {
            return new int[]{0, 0, 0};
        }
        
        int soldiers = 0;
        int splashers = 0;
        int moppers = 0;
        
        for (RobotInfo robot : nearbyRobots) {
            if (robot == null) {
                continue;
            }
            // Only count mobile units, exclude towers
            UnitType type = robot.type;
            if (type == UnitType.SOLDIER) {
                soldiers++;
            } else if (type == UnitType.SPLASHER) {
                splashers++;
            } else if (type == UnitType.MOPPER) {
                moppers++;
            }
            // Skip towers and other unit types
        }
        
        return new int[]{soldiers, splashers, moppers};
    }

    /**
     * Determines if combat units should be prioritized based on unit composition.
     * Uses combination threshold: ratio check, absolute cap, and minimum thresholds.
     * @param counts Array with [soldiers, splashers, moppers] counts
     * @return true if combat units should be prioritized, false otherwise
     */
    public static boolean shouldPrioritizeCombatUnits(int[] counts) {
        if (counts.length != 3) {
            return false;
        }
        
        int soldiers = counts[0];
        int splashers = counts[1];
        int moppers = counts[2];
        
        // Minimum threshold: don't prioritize if already enough combat units
        // Prevents over-spawning combat units when we have sufficient combat units
        final int MIN_COMBAT_UNITS_THRESHOLD = 8; // Total soldiers + splashers
        if (soldiers + splashers >= MIN_COMBAT_UNITS_THRESHOLD) {
            // If we have enough combat units, only prioritize if ratio is severely imbalanced
            // Ratio check: moppers > 2 * (soldiers + splashers)
            // Note: When we have enough combat units, we ignore the absolute cap
            // This prevents prioritizing when we have sufficient combat units (e.g., 10+10 soldiers+splashers)
            boolean ratioImbalanced = moppers > 2 * (soldiers + splashers);
            return ratioImbalanced;
        }
        
        // When we don't have enough combat units, check both ratio and absolute cap
        // Primary ratio check: moppers > 2 * (soldiers + splashers)
        boolean ratioImbalanced = moppers > 2 * (soldiers + splashers);
        
        // Absolute maximum cap for Moppers (failsafe) - only applies when we don't have enough combat units
        // This prevents runaway mopper spawning when combat units are low
        final int MAX_MOPPERS = 15;
        if (moppers > MAX_MOPPERS) {
            return true;
        }
        
        // Return based on ratio check
        return ratioImbalanced;
    }

    /**
     * Determines which unit type to spawn based on composition and available resources.
     * Always prefers Soldiers when imbalanced (simplest approach).
     * @param rc The RobotController
     * @param counts Array with [soldiers, splashers, moppers] counts
     * @return UnitType to spawn, or null if none affordable or composition is balanced
     */
    public static UnitType getPrioritizedUnitType(RobotController rc, int[] counts) throws GameActionException {
        // If composition is balanced, return null to use round-robin
        if (!shouldPrioritizeCombatUnits(counts)) {
            return null;
        }
        
        int chips = rc.getChips();
        int paint = rc.getPaint();
        
        // Always prefer Soldiers (250 chips, 200 paint) when imbalanced
        // Soldiers are cheaper and help retain chips for macro goals (1,000 chip Tower construction)
        if (chips >= 250 && paint >= 200) {
            return UnitType.SOLDIER;
        }
        
        // Fallback to Splashers (400 chips, 300 paint) if Soldiers unaffordable
        if (chips >= 400 && paint >= 300) {
            return UnitType.SPLASHER;
        }
        
        // Cannot afford either combat unit
        return null;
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
     * Run a single turn for towers.
     * This code is wrapped inside the infinite loop in run(), so it is called once per turn.
     */
    public static void runTower(RobotController rc) throws GameActionException{
        // Try multiple directions to find a valid build location
        boolean built = false;
        
        // Log tower status occasionally for debugging
        if (turnCount % 20 == 0) {
            System.out.println("Tower paint: " + rc.getPaint() + ", Action ready: " + rc.isActionReady());
        }
        
        // Check local unit composition before deciding spawn priority
        int[] unitCounts = countUnitTypes(rc);
        boolean shouldPrioritize = shouldPrioritizeCombatUnits(unitCounts);
        UnitType prioritizedType = null;
        
        // Debug logging to understand composition
        if (turnCount % 50 == 0) {
            System.out.println("Tower composition check - Soldiers: " + unitCounts[0] + 
                             ", Splashers: " + unitCounts[1] + ", Moppers: " + unitCounts[2] +
                             ", Should prioritize: " + shouldPrioritize);
        }
        
        // Only prioritize when composition is severely imbalanced
        // Otherwise, allow round-robin to ensure variety (including Splashers)
        // Use round-robin even when slightly imbalanced to ensure all unit types spawn
        if (shouldPrioritize) {
            // Get prioritized unit type based on composition
            prioritizedType = getPrioritizedUnitType(rc, unitCounts);
            if (turnCount % 50 == 0 && prioritizedType != null) {
                System.out.println("Prioritizing unit type: " + prioritizedType + " due to imbalanced composition");
            }
            // If prioritized unit is unaffordable, allow round-robin to try other types
            // This ensures Splashers can spawn when balanced
            if (prioritizedType == null) {
                if (turnCount % 50 == 0) {
                    System.out.println("Prioritized unit unaffordable, allowing round-robin for variety");
                }
            }
        } else {
            // Composition is balanced - definitely use round-robin
            if (turnCount % 50 == 0) {
                System.out.println("Composition balanced, using round-robin (should spawn Splashers)");
            }
        }
        
        // Read messages to get global spawn counter from other towers
        Message[] messages = rc.readMessages(-1);
        int maxCounterFromMessages = -1;
        for (Message m : messages) {
            // Messages with values 0-999 are global spawn counter updates
            int msgValue = m.getBytes();
            if (msgValue >= 0 && msgValue < 1000) {
                if (msgValue > maxCounterFromMessages) {
                    maxCounterFromMessages = msgValue;
                }
            }
        }
        
        // Use location-based offset to ensure different towers spawn different types on same round
        // This creates a distributed round-robin pattern across towers
        MapLocation towerLoc = rc.getLocation();
        // Use a better hash function to ensure different towers get different offsets
        // Multiply by larger primes to reduce collisions
        int locationHash = ((towerLoc.x * 73856093) ^ (towerLoc.y * 19349663)) % 3;
        if (locationHash < 0) locationHash = -locationHash; // Ensure positive
        int roundNum = rc.getRoundNum();
        
        // Always use location-based offset to prevent all towers from syncing to same counter
        // This ensures different towers spawn different types on the same round
        // Strategy: Use round number * 3 to advance base counter, then add location offset
        // This creates a distributed round-robin where each tower maintains its own sequence
        int towerOffset = locationHash; // Each tower gets a unique offset (0, 1, or 2)
        
        // Determine base counter
        if (maxCounterFromMessages >= 0) {
            // We have messages - use the maximum counter, but round to nearest multiple of 3
            // Then add location offset to maintain diversity
            int messageBase = (maxCounterFromMessages / 3) * 3;
            int roundBase = roundNum * 3;
            int baseCounter = Math.max(messageBase, roundBase);
            spawnIndex = calculateNextSpawnIndex(baseCounter + towerOffset);
            globalSpawnCounter = baseCounter + towerOffset;
        } else if (globalSpawnCounter >= 0) {
            // We have a previous counter - use it (it already includes location offset)
            // Just recalculate spawn index from it
            spawnIndex = calculateNextSpawnIndex(globalSpawnCounter);
        } else {
            // First spawn - use round number + location offset
            int baseCounter = roundNum * 3;
            spawnIndex = calculateNextSpawnIndex(baseCounter + towerOffset);
            globalSpawnCounter = baseCounter + towerOffset;
        }
        
        // If we have a prioritized type (composition is imbalanced), try to build it first
        // But if prioritized build fails, fall back to round-robin to ensure variety
        // Also, allow round-robin occasionally even when imbalanced to ensure Splashers spawn
        if (prioritizedType != null) {
            String typeName = prioritizedType.toString();
            
            // Only prioritize on every Nth turn to allow round-robin variety
            // This ensures Splashers can spawn even when composition is imbalanced
            // Use turnCount to determine when to prioritize vs round-robin
            // Prioritize 70% of the time when imbalanced, allow round-robin 30% for variety
            boolean shouldUsePriority = (turnCount % 10) < 7; // Prioritize 7 out of 10 turns
            
            if (shouldUsePriority) {
                // Try all 8 directions to find a valid build spot for prioritized type
                for (int i = 0; i < directions.length && !built; i++) {
                    Direction dir = directions[(rng.nextInt(directions.length) + i) % directions.length];
                    MapLocation nextLoc = rc.getLocation().add(dir);
                    
                    // Check if location is on the map and passable
                    if (!rc.onTheMap(nextLoc)) {
                        continue;
                    }
                    
                    // Try to build the prioritized robot type
                    if (rc.canBuildRobot(prioritizedType, nextLoc)) {
                        rc.buildRobot(prioritizedType, nextLoc);
                        System.out.println("BUILT A " + typeName + " at " + nextLoc + " (prioritized due to imbalanced composition)");
                        built = true;
                        
                        // Increment global counter for this tower (maintains location offset)
                        globalSpawnCounter = (globalSpawnCounter + 1) % 1000;
                        spawnIndex = calculateNextSpawnIndex(globalSpawnCounter);
                        
                        // Broadcast updated counter to all nearby towers
                        RobotInfo[] nearbyTowers = rc.senseNearbyRobots(-1, rc.getTeam());
                        for (RobotInfo tower : nearbyTowers) {
                            if (tower.type == UnitType.LEVEL_ONE_PAINT_TOWER || 
                                tower.type == UnitType.LEVEL_TWO_PAINT_TOWER ||
                                tower.type == UnitType.LEVEL_THREE_PAINT_TOWER) {
                                if (rc.canSendMessage(tower.location, globalSpawnCounter)) {
                                    rc.sendMessage(tower.location, globalSpawnCounter);
                                }
                            }
                        }
                        
                        break; // Exit the direction loop since we successfully built
                    }
                }
            } else {
                // Skip priority this turn, allow round-robin for variety
                if (turnCount % 50 == 0) {
                    System.out.println("Skipping priority this turn to allow round-robin variety (Splashers should spawn)");
                }
            }
        }
        
        // If prioritized build failed or no priority, fall back to round-robin spawning
        // This ensures variety even when composition is imbalanced (if prioritized unit unaffordable)
        // Round-robin spawning: try to build each robot type in sequence
        // 0 = SPLASHER, 1 = SOLDIER, 2 = MOPPER
        // Try up to 3 types (one full cycle) to find one we can afford/build
        if (!built) {
            // Debug: log when we're using round-robin
            if (turnCount % 50 == 0) {
                int chips = rc.getChips();
                int paint = rc.getPaint();
                System.out.println("Using round-robin spawning (prioritizedType was null or build failed)");
                System.out.println("Resources - Chips: " + chips + ", Paint: " + paint);
                System.out.println("Current spawnIndex: " + spawnIndex + " (0=SPLASHER, 1=SOLDIER, 2=MOPPER)");
            }
        }
        for (int typeAttempt = 0; typeAttempt < 3 && !built; typeAttempt++) {
            UnitType typeToBuild = getUnitTypeForSpawnIndex(spawnIndex);
            String typeName = getTypeNameForSpawnIndex(spawnIndex);
            
            // Debug: log what we're trying to build
            if (turnCount % 50 == 0 && typeAttempt == 0) {
                System.out.println("Round-robin attempt: trying to build " + typeName + " (spawnIndex: " + spawnIndex + ")");
            }
            
            // Check resource requirements before trying to build
            int chips = rc.getChips();
            int paint = rc.getPaint();
            boolean canAfford = false;
            if (typeToBuild == UnitType.SPLASHER) {
                canAfford = (chips >= 400 && paint >= 300);
            } else if (typeToBuild == UnitType.SOLDIER) {
                canAfford = (chips >= 250 && paint >= 200);
            } else if (typeToBuild == UnitType.MOPPER) {
                canAfford = (chips >= 300 && paint >= 100);
            }
            
            // Try all 8 directions to find a valid build spot for this type
            boolean canBuildThisType = false;
            if (canAfford) {
                for (int i = 0; i < directions.length && !built; i++) {
                    Direction dir = directions[(rng.nextInt(directions.length) + i) % directions.length];
                    MapLocation nextLoc = rc.getLocation().add(dir);
                    
                    // Check if location is on the map and passable
                    if (!rc.onTheMap(nextLoc)) {
                        continue;
                    }
                    
                    // Try to build the current robot type
                    if (rc.canBuildRobot(typeToBuild, nextLoc)) {
                        rc.buildRobot(typeToBuild, nextLoc);
                        System.out.println("BUILT A " + typeName + " at " + nextLoc + " (round-robin index: " + spawnIndex + ", global counter: " + globalSpawnCounter + ")");
                        built = true;
                        canBuildThisType = true;
                        
                        // Increment global counter for this tower (maintains location offset)
                        // Each tower tracks its own counter, preventing synchronization
                        globalSpawnCounter = (globalSpawnCounter + 1) % 1000;
                        spawnIndex = calculateNextSpawnIndex(globalSpawnCounter);
                        
                        // Broadcast updated counter to all nearby towers
                        RobotInfo[] nearbyTowers = rc.senseNearbyRobots(-1, rc.getTeam());
                        for (RobotInfo tower : nearbyTowers) {
                            if (tower.type == UnitType.LEVEL_ONE_PAINT_TOWER || 
                                tower.type == UnitType.LEVEL_TWO_PAINT_TOWER ||
                                tower.type == UnitType.LEVEL_THREE_PAINT_TOWER) {
                                if (rc.canSendMessage(tower.location, globalSpawnCounter)) {
                                    rc.sendMessage(tower.location, globalSpawnCounter);
                                }
                            }
                        }
                        
                        break; // Exit the direction loop since we successfully built
                    }
                }
            } else {
                // Can't afford this type - log it
                if (turnCount % 50 == 0) {
                    System.out.println("Cannot afford " + typeName + " - Need: " + 
                                     (typeToBuild == UnitType.SPLASHER ? "400 chips, 300 paint" :
                                      typeToBuild == UnitType.SOLDIER ? "250 chips, 200 paint" :
                                      "300 chips, 100 paint") +
                                     ", Have: " + chips + " chips, " + paint + " paint");
                }
            }
            
            // If we couldn't build this type at any location, move to next type
            if (!canBuildThisType) {
                spawnIndex = (spawnIndex + 1) % 3;
                // Only log failures occasionally to avoid memory issues
                if (turnCount % 10 == 0 && canAfford) {
                    System.out.println("Cannot build " + typeName + " (can afford but canBuildRobot failed) - Paint: " + rc.getPaint() + 
                                     ", Action ready: " + rc.isActionReady() + ", trying next type");
                }
            }
        }
        
        if (!built && turnCount % 50 == 0) {
            System.out.println("Failed to build any robot this turn (next type: " + spawnIndex + ")");
        }

        // TODO: can we attack other bots?
    }

    //-----------------------start of the new version (calling new functions) of runSoldier call <-----------------

public static void runSoldier(RobotController rc) throws GameActionException {
    System.out.println("runSoldier called for robot at " + rc.getLocation());
    // Find the closest visible ruin using distance squared comparison
    MapLocation targetLoc = SoldierFunctions.findClosestRuin(rc);
    
    if (targetLoc != null) {
        // Use the closest ruin location as the target
        // NEW: Use smart movement to approach the ruin
        SoldierFunctions.moveToObjective(rc, targetLoc, directions);

        // Mark the pattern we need to draw to build a tower here if we haven't already.
        MapLocation shouldBeMarked = targetLoc.subtract(rc.getLocation().directionTo(targetLoc));
        if (rc.senseMapInfo(shouldBeMarked).getMark() == PaintType.EMPTY && rc.canMarkTowerPattern(UnitType.LEVEL_ONE_PAINT_TOWER, targetLoc)) {
            rc.markTowerPattern(UnitType.LEVEL_ONE_PAINT_TOWER, targetLoc);
            System.out.println("Trying to build a tower at " + targetLoc);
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
        // NEW: If no ruin, prioritize enemy engagement
        SoldierFunctions.attackNearestEnemy(rc);

        // Optionally, move toward a strategic location (e.g., center of map or rally point)
        // moveToObjective(rc, new MapLocation(10, 10));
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
 * Prioritizes unit types based on current game state and unit composition.
 */


private static void trySpawnUnits(RobotController rc) throws GameActionException {
    // Only spawn if action is ready
    if (!rc.isActionReady()) {
        return;
    }
    
    // Check local unit composition to determine spawn priority
    int[] unitCounts = countUnitTypes(rc);
    boolean shouldPrioritize = shouldPrioritizeCombatUnits(unitCounts);
    UnitType prioritizedType = null;
    
    if (shouldPrioritize) {
        // Get prioritized unit type based on composition
        prioritizedType = getPrioritizedUnitType(rc, unitCounts);
    }
    
    // Try to spawn in a random direction
    Direction dir = directions[rng.nextInt(directions.length)];
    MapLocation spawnLoc = rc.getLocation().add(dir);
    
    // If we have a prioritized type (composition is imbalanced), try to build it first
    if (prioritizedType != null && rc.canBuildRobot(prioritizedType, spawnLoc)) {
        rc.buildRobot(prioritizedType, spawnLoc);
        System.out.println("Spawned " + prioritizedType + " at " + spawnLoc + " (prioritized due to imbalanced composition)");
        return;
    }
    
    // Fall back to simple priority: Soldiers > Splashers > Moppers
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
