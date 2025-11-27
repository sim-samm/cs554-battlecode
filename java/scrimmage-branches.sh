#!/bin/bash

# Script to build two branches and run a match between them
# Usage: ./scrimmage-branches.sh <branch1> <branch2> <map>
# Example: ./scrimmage-branches.sh main refactor/paint-tower DefaultSmall

set -e  # Exit on error

# Check arguments
if [ $# -ne 3 ]; then
    echo "Usage: $0 <branch1> <branch2> <map>"
    echo "Example: $0 main refactor/paint-tower DefaultSmall"
    exit 1
fi

BRANCH1=$1
BRANCH2=$2
MAP=$3

# Sanitize branch names for build directory names (replace / with -)
BUILD_DIR1=$(echo "$BRANCH1" | tr '/' '-')
BUILD_DIR2=$(echo "$BRANCH2" | tr '/' '-')

echo "=========================================="
echo "Scrimmage Setup: $BRANCH1 vs $BRANCH2"
echo "Map: $MAP"
echo "=========================================="
echo ""

# Save current branch and stash changes
CURRENT_BRANCH=$(git branch --show-current)
HAS_STASH=false
if ! git diff-index --quiet HEAD --; then
    echo "Stashing current changes..."
    git stash push -m "Auto-stash for scrimmage script"
    HAS_STASH=true
fi

# Function to restore original state
restore_state() {
    echo ""
    echo "Restoring original branch..."
    git checkout "$CURRENT_BRANCH" 2>/dev/null || true
    if [ "$HAS_STASH" = true ]; then
        echo "Restoring stashed changes..."
        git stash pop 2>/dev/null || true
    fi
}

# Trap to ensure we restore state on exit
trap restore_state EXIT

# Build branch 1
echo "=========================================="
echo "Building $BRANCH1..."
echo "=========================================="
if ! git checkout "$BRANCH1" 2>/dev/null; then
    echo "Error: Could not checkout branch $BRANCH1"
    exit 1
fi

# Check if build.gradle has the buildDirName support
if ! grep -q "buildDirName" build.gradle; then
    echo "Error: build.gradle on branch $BRANCH1 doesn't have buildDirName support."
    echo "Please add the buildDirName support to build.gradle on this branch."
    echo "See build.gradle lines 17-23 for the required code."
    exit 1
fi

./gradlew clean build -PbuildDirName="$BUILD_DIR1" --quiet
# Verify build output exists
if [ ! -f "build-$BUILD_DIR1/classes/robotplayer/RobotPlayer.class" ]; then
    echo "Error: Build failed - RobotPlayer.class not found in build-$BUILD_DIR1/classes/robotplayer/"
    echo "Rebuilding to ensure complete build..."
    ./gradlew clean build -PbuildDirName="$BUILD_DIR1"
    if [ ! -f "build-$BUILD_DIR1/classes/robotplayer/RobotPlayer.class" ]; then
        echo "Error: Build still incomplete after rebuild"
        exit 1
    fi
fi
echo "✓ Built $BRANCH1 -> build-$BUILD_DIR1/ (verified RobotPlayer.class exists)"
echo ""

# Build branch 2
echo "=========================================="
echo "Building $BRANCH2..."
echo "=========================================="
if ! git checkout "$BRANCH2" 2>/dev/null; then
    echo "Error: Could not checkout branch $BRANCH2"
    exit 1
fi

# Check if build.gradle has the buildDirName support
if ! grep -q "buildDirName" build.gradle; then
    echo "Error: build.gradle on branch $BRANCH2 doesn't have buildDirName support."
    echo "Please add the buildDirName support to build.gradle on this branch."
    echo "See build.gradle lines 17-23 for the required code."
    exit 1
fi

./gradlew clean build -PbuildDirName="$BUILD_DIR2" --quiet
# Verify build output exists
if [ ! -f "build-$BUILD_DIR2/classes/robotplayer/RobotPlayer.class" ]; then
    echo "Error: Build failed - RobotPlayer.class not found in build-$BUILD_DIR2/classes/robotplayer/"
    echo "Rebuilding to ensure complete build..."
    ./gradlew clean build -PbuildDirName="$BUILD_DIR2"
    if [ ! -f "build-$BUILD_DIR2/classes/robotplayer/RobotPlayer.class" ]; then
        echo "Error: Build still incomplete after rebuild"
        exit 1
    fi
fi
echo "✓ Built $BRANCH2 -> build-$BUILD_DIR2/ (verified RobotPlayer.class exists)"
echo ""

# Switch back to branch 1 before running the match (matching the working flow)
echo "Switching back to $BRANCH1 to run match..."
if ! git checkout "$BRANCH1" 2>/dev/null; then
    echo "Error: Could not checkout branch $BRANCH1"
    exit 1
fi

# Use relative paths for class locations (matching the working flow)
CLASS_LOC1="build-$BUILD_DIR1/classes"
CLASS_LOC2="build-$BUILD_DIR2/classes"

# Verify build directories and class files exist
if [ ! -d "$CLASS_LOC1" ]; then
    echo "Error: Build directory not found: $CLASS_LOC1"
    exit 1
fi
if [ ! -f "$CLASS_LOC1/robotplayer/RobotPlayer.class" ]; then
    echo "Error: RobotPlayer.class not found in $CLASS_LOC1/robotplayer/"
    exit 1
fi
if [ ! -d "$CLASS_LOC2" ]; then
    echo "Error: Build directory not found: $CLASS_LOC2"
    exit 1
fi
if [ ! -f "$CLASS_LOC2/robotplayer/RobotPlayer.class" ]; then
    echo "Error: RobotPlayer.class not found in $CLASS_LOC2/robotplayer/"
    exit 1
fi

# Run the match
# Note: We're now on branch 1, so the run task will build branch 1 to default build/
# but we override class locations to use the pre-built branch-specific directories
echo "=========================================="
echo "Running match: $BRANCH1 vs $BRANCH2 on $MAP"
echo "=========================================="
echo ""

./gradlew run \
    -PteamA=robotplayer \
    -PteamB=robotplayer \
    -Pmaps="$MAP" \
    -PclassLocationA="$CLASS_LOC1" \
    -PclassLocationB="$CLASS_LOC2" \
    --quiet

echo ""
echo "=========================================="
echo "Match complete! Replay saved to matches/"
echo "=========================================="

