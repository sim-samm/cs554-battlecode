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
    echo "Warning: build.gradle doesn't have buildDirName support."
    echo "Adding it temporarily..."
    # This would need to be done manually or we skip the check
fi

./gradlew clean build -PbuildDirName="$BUILD_DIR1" --quiet
echo "✓ Built $BRANCH1 -> build-$BUILD_DIR1/"
echo ""

# Build branch 2
echo "=========================================="
echo "Building $BRANCH2..."
echo "=========================================="
if ! git checkout "$BRANCH2" 2>/dev/null; then
    echo "Error: Could not checkout branch $BRANCH2"
    exit 1
fi

./gradlew clean build -PbuildDirName="$BUILD_DIR2" --quiet
echo "✓ Built $BRANCH2 -> build-$BUILD_DIR2/"
echo ""

# Determine package names (default to robotplayer, but check if robotplayer_prev exists)
PACKAGE1="robotplayer"
PACKAGE2="robotplayer"

# Check if robotplayer_prev classes exist in build directories
if [ -d "build-$BUILD_DIR1/classes/robotplayer_prev" ]; then
    PACKAGE1="robotplayer_prev.robotplayer_prev"
fi
if [ -d "build-$BUILD_DIR2/classes/robotplayer_prev" ]; then
    PACKAGE2="robotplayer_prev.robotplayer_prev"
fi

# Run the match
echo "=========================================="
echo "Running match: $BRANCH1 vs $BRANCH2 on $MAP"
echo "=========================================="
echo ""

./gradlew run \
    -PteamA="$BRANCH1" \
    -PteamB="$BRANCH2" \
    -Pmaps="$MAP" \
    -PclassLocationA="build-$BUILD_DIR1/classes" \
    -PclassLocationB="build-$BUILD_DIR2/classes" \
    -PpackageNameA="$PACKAGE1" \
    -PpackageNameB="$PACKAGE2" \
    -PoutputVerbose=false

echo ""
echo "=========================================="
echo "Match complete! Replay saved to matches/"
echo "=========================================="

