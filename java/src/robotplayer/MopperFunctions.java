package robotplayer;

// Battlecode stuff
import battlecode.common.*;

// this class is entirely for mopper related functions.
// it inherits from RobotFunctions to get the bug zero movement function
public class MopperFunctions extends RobotFunctions {
    static final int MOVEMENT_COOLDOWN_LIMIT = 10;
    static final int ATTACK_COOLDOWN_LIMIT = 10;
        /*
     * Find the nearest tile with enemy paint and return its location
     * Otherwise, return the location of an enemy robot or no location (move randomly)
     */
    public static MapLocation findEnemyTile(RobotController rc) throws GameActionException {
        // sense nearby tiles in the vision radius
        MapInfo[] tiles = rc.senseNearbyMapInfos(-1);

        // check for nearby enemy robots
        RobotInfo[] enemyRobots = rc.senseNearbyRobots(-1, rc.getTeam().opponent());

        // the location to return
        MapLocation enemyLoc = null;

        // for each sensed tile, get location and paint value
        for (MapInfo tile: tiles) {
            MapLocation loc = tile.getMapLocation();
            PaintType paint = tile.getPaint();

            // get the direction toward the tile if the tile has enemy paint
            // try to move there if possible
            if (paint == PaintType.ENEMY_PRIMARY || paint == PaintType.ENEMY_SECONDARY) {
                enemyLoc = loc;
                return enemyLoc; // tile with enemy paint
            } 
        }

        // at this point, no tile with enemy paint was found. check for enemy robots
        for (RobotInfo enemyRobot : enemyRobots) {
            MapLocation tempEnemyLoc = enemyRobot.getLocation();

            // if the mopper is next to an enemy robot, return its location
            if (tempEnemyLoc.isAdjacentTo(rc.getLocation())) {
                enemyLoc = tempEnemyLoc;
                return enemyLoc; // tile with enemy
            }
        }

        // no enemy bot or tile with enemy paint was found.
        // return null, which informs the bot to move in a random direction otherwise
        return null;
    }

    /**
     * Move the mopper toward a tile with enemy paint or an enemy robot.
     * Move randomly if no enemies are found.
     * Ensure cooldown conditions are respected.
     * 
     * Parameters:
     * - rc (RobotController)
     * - dir (Direction): A non-random direction. Required if randomDir is null.
     * - randomDir (Direction): A random direction. Required if dir is null.
     */
    public static void moveTowardEnemyTile(RobotController rc, Direction dir, Direction randomDir) throws GameActionException {

        // Define a local variable storing the direction to move in
        Direction moveTo = null;

        // check the robot's movement cooldown
        // if it is too high, return
        if (rc.getMovementCooldownTurns() >= MOVEMENT_COOLDOWN_LIMIT) {
            return;
        }
        
        // check if movement is ready
        if (!rc.isMovementReady()) {
            System.out.println("Mopper: Unable to move, movement is not ready");
            return;
        }

        // if direction is null, use a random direction
        // otherwise, use the specified direction
        if (dir == null) {
            System.out.println("Mopper: No enemy found, moving randomly");
            moveTo = randomDir;
        } else { // 
            System.out.println("Mopper: Moving in direction");
                        
            if (!rc.canMove(dir)) { // Ensure the mopper doesn't get stuck on ruins

                // check alternate paths (left, right, reverse)
                Direction leftDir = dir.rotateLeft();
                Direction rightDir = dir.rotateRight();
                Direction reverseDir = dir.opposite();

                if (rc.canMove(leftDir)) { // move left
                    moveTo = leftDir;
                } else if (rc.canMove(rightDir)) { // move right
                    moveTo = rightDir;
                } else if (rc.canMove(reverseDir)) { // try moving in the opposite direction
                    moveTo = reverseDir;
                }
            } else { // mopper can move in the original direction.
                moveTo = dir;
            }
        }

        // move if allowed
        if (rc.canMove(moveTo)) {
            rc.move(moveTo);
        }
    }


    // New function: Find the closest enemy ruin with tiles
    // The plan is to have the mopper clear tiles around the ruin to prevent the enemy from completing towers
    // on that ruin.
    public static MapLocation findClosestRuinWithEnemyTiles(RobotController rc) throws GameActionException {
        // sense nearby ruins in the vision radius
        MapLocation[] ruins = rc.senseNearbyRuins(-1);
        MapLocation closestRuin = null;

        // find the closest ruin.
        int closestRuinDistance = 1000000;

        for (MapLocation ruin: ruins) {
            // get distance
            int dist = ruin.distanceSquaredTo(rc.getLocation());

            if (dist < closestRuinDistance) {
                closestRuinDistance = dist;
                closestRuin = ruin;
            }
        }

        // check adjacent tiles next to the ruin
        if (closestRuin != null) {

            MapInfo closestRuinInfo = rc.senseMapInfo(closestRuin);
            closestRuinInfo.getPaint();
    
            MapLocation sLeft = closestRuin.translate(-1, 0);
            MapLocation sRight = closestRuin.translate(1, 0);
            MapLocation sUp = closestRuin.translate(0, 1);
            MapLocation sDown = closestRuin.translate(0, -1);
            MapLocation diagLeftUp = closestRuin.translate(-1, 1);
            MapLocation diagLeftDown = closestRuin.translate(-1, -1);
            MapLocation diagRightUp = closestRuin.translate(1, 1);
            MapLocation diagRightDown = closestRuin.translate(1, -1);
            MapLocation[] adjLocations = {sLeft, sRight, sUp, sDown, diagLeftUp, diagLeftDown, diagRightUp, diagRightDown};
    
            // find the tile that is close enough and within the direction of the robot.
            for (MapLocation adjTile: adjLocations) {
                
                boolean isCloseEnough = adjTile.isWithinDistanceSquared(rc.getLocation(), 3);
                if (isCloseEnough) {
                    MapInfo adjTileInfo = rc.senseMapInfo(adjTile);
                    PaintType adjTilePaint = adjTileInfo.getPaint();
                    if (adjTilePaint.isEnemy()) {
                        return adjTile;
                    }
                } else {
                    return null;
                }
            }
        }

        // at this point, we know the closest ruin with enemy tiles.
        // 
        return null;
    }

    /*
     * Mopper: Attack an enemy tile 
     * This attack removes paint from the tile.
     */
    public static void attackEnemyTile(RobotController rc, MapLocation loc) throws GameActionException {

        // check if attack cooldown is not exceeded
        if (rc.getActionCooldownTurns() >= ATTACK_COOLDOWN_LIMIT) {
            return;
        }

        // check if action is ready
        if (!rc.isActionReady()) {
            return;
        }

        // assume attack cooldown is not exceeded
        if (rc.canAttack(loc)) {                    // if the mopper can attack the tile, it will only attack a tile with paint
            MapInfo tile = rc.senseMapInfo(loc);    // get the info about the tile
            

            // if the tile has enemy paint, attack that tile
            // mop away the enemy paint 
            if (tile.getPaint() == PaintType.ENEMY_PRIMARY || tile.getPaint() == PaintType.ENEMY_SECONDARY) {
                System.out.println("Mopper is attacking enemy tile!!!");
                rc.attack(loc);
            }

            
        }

    }

    // =====================================================================================================
    // The functions below deal with paint transfers.

    /**
     * Mopper: Try to get paint from towers if the paint capacity is low
     */
    public static void refillPaintFromTowers(RobotController rc) throws GameActionException {

        // don't try to refill from towers if cooldown is not less than 10
        if (rc.getActionCooldownTurns() >= ATTACK_COOLDOWN_LIMIT) {
            return;
        }

        // check if paint amount is < 100
        if (rc.getPaint() < 100) {

            // do not withdraw paint if cooldown is exceeded
            if (!rc.isActionReady()) {
                return;
            }

            // sense all ally robots near the user
            RobotInfo[] robotInfoList = rc.senseNearbyRobots(rc.getLocation(), -1, rc.getTeam()); 
    
            // check for paint towers
            for (RobotInfo towers: robotInfoList) {
                if (towers.getType() == UnitType.LEVEL_ONE_PAINT_TOWER || 
                    towers.getType() == UnitType.LEVEL_TWO_PAINT_TOWER || 
                    towers.getType() == UnitType.LEVEL_THREE_PAINT_TOWER) {
                    // check if paint can be moved to the robot
                    // TODO: adjust paint amount to transfer
                    if (rc.canTransferPaint(towers.getLocation(), -50)) {
                        rc.transferPaint(towers.getLocation(), -50);
                        System.out.println("Tower refilling robot with 100 paint");
                        break;
                    }
                }
            }
        }

        // end
    }

    public static int determineTotalPaintAmount(UnitType allyType) throws GameActionException{
        int totalPaintAmount = 0;
        if (allyType == UnitType.SOLDIER) {
            totalPaintAmount = 200;
        } else if (allyType == UnitType.SPLASHER) {
            totalPaintAmount = 300;
        } else if (allyType == UnitType.MOPPER) {
            totalPaintAmount = 100;
        } else { // towers can store 1000 paint
            totalPaintAmount = 1000;
        }

        return totalPaintAmount;
    }


    /*
     * Mopper: Transfer paint to a given ally robot
     * Moppers have a paint capacity of 100
     * 
     * TODO - make this function work for towers
     * 
     */
    public static void transferPaintToAlly(RobotController rc) throws GameActionException {
        // check if attack cooldown is not exceeded
        if (rc.getActionCooldownTurns() >= ATTACK_COOLDOWN_LIMIT) {
            return;
        }

        // confirm that the action is ready
        if (!rc.isActionReady()) {
            return;
        }

        // check if the robot has enough paint to transfer
        if (rc.getPaint() < 60) {
            return;
        }

        // sense all ally robots near the user
        RobotInfo[] robotInfoList = rc.senseNearbyRobots(rc.getLocation(), -1, rc.getTeam()); 

        if (robotInfoList.length < 1) {
            return;
        }

        for (RobotInfo info: robotInfoList) {
            
            // get ally location, paint amount, and type
            MapLocation loc = info.getLocation();           // location
            int allyPaintAmount = info.getPaintAmount();    // remaining paint
            UnitType allyType = info.getType();             // robot or tower

            // determine the condition for transferring paint
            // based on the total paint capacity of a specific robot
            int totalPaintAmount = determineTotalPaintAmount(allyType);

            // If the mopper can transfer paint to the location, it will do so
            // only transfer paint if the ally is a robot (not a tower) and the ally has 50% or less paint remaining
            if (allyType == UnitType.SOLDIER || allyType == UnitType.SPLASHER || allyType == UnitType.MOPPER) {
                int paint_to_transfer = 50;
                if (rc.canTransferPaint(loc, paint_to_transfer)){
                    if (allyPaintAmount < (0.5 * totalPaintAmount)) {
                        System.out.println("Transferring paint to ally");
                        System.out.println("Current paint");
                        System.out.println(rc.getPaint());
                        rc.transferPaint(loc, paint_to_transfer);
                        System.out.println("After transfer");
                        System.out.println(rc.getPaint());
                        //break;
                    }
                }
            }

            // if the mopper can transfer paint to a tower, it will do so
            // for now, this applies to paint towers
            if (
                allyType == UnitType.LEVEL_ONE_PAINT_TOWER || 
                allyType == UnitType.LEVEL_TWO_PAINT_TOWER || 
                allyType == UnitType.LEVEL_THREE_PAINT_TOWER) {
                int paint_to_transfer = 50;
                if (rc.canTransferPaint(loc, paint_to_transfer)) {
                    if (allyPaintAmount < (0.5 * totalPaintAmount)) {
                        System.out.println("Transferring paint to tower");
                        rc.transferPaint(loc, paint_to_transfer);
                        break;
                    } else {
                        break;
                    }
                }
            }

        }
        // end loop
    }
}
