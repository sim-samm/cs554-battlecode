#!/bin/bash

# Script to build two branches and run a match between them
# Usage: ./scrimmage-branches.sh <branch1> <branch2> <map> [--skip-build]
# Example: ./scrimmage-branches.sh main refactor/paint-tower DefaultSmall
# Example: ./scrimmage-branches.sh main refactor/paint-tower DefaultSmall --skip-build

set -e  # Exit on error

# Parse arguments
SKIP_BUILD=false
if [ $# -eq 4 ] && [ "$4" = "--skip-build" ]; then
    SKIP_BUILD=true
elif [ $# -ne 3 ]; then
    echo "Usage: $0 <branch1> <branch2> <map> [--skip-build]"
    echo "Example: $0 main refactor/paint-tower DefaultSmall"
    echo "Example: $0 main refactor/paint-tower DefaultSmall --skip-build"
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
if [ "$SKIP_BUILD" = true ]; then
    echo "Build: SKIPPED (using existing builds)"
fi
echo "=========================================="
echo ""
echo "Team A: $BRANCH1"
echo "Team B: $BRANCH2"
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

# Build branch 1 (Team A)
if [ "$SKIP_BUILD" = false ]; then
    echo "=========================================="
    echo "Building Team A: $BRANCH1..."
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

    # Ensure a clean build - clean both the branch-specific directory and default build
    echo "Cleaning previous builds..."
    ./gradlew clean -PbuildDirName="$BUILD_DIR1" --quiet 2>/dev/null || true
    rm -rf "build-$BUILD_DIR1" 2>/dev/null || true
    rm -rf build/classes build/tests build/generated 2>/dev/null || true

    # Build with clean
    ./gradlew clean build -PbuildDirName="$BUILD_DIR1" --quiet
    # Verify build output exists
    if [ ! -f "build-$BUILD_DIR1/classes/robotplayer/RobotPlayer.class" ]; then
        echo "Warning: RobotPlayer.class not found after first build, rebuilding..."
        ./gradlew clean -PbuildDirName="$BUILD_DIR1" --quiet
        rm -rf "build-$BUILD_DIR1" 2>/dev/null || true
        ./gradlew build -PbuildDirName="$BUILD_DIR1"
        if [ ! -f "build-$BUILD_DIR1/classes/robotplayer/RobotPlayer.class" ]; then
            echo "Error: Build still incomplete after rebuild"
            exit 1
        fi
    fi
    echo "✓ Built Team A ($BRANCH1) -> build-$BUILD_DIR1/ (verified RobotPlayer.class exists)"
    echo ""

    # Build branch 2 (Team B)
    echo "=========================================="
    echo "Building Team B: $BRANCH2..."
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

    # Ensure a clean build - clean both the branch-specific directory and default build
    echo "Cleaning previous builds..."
    ./gradlew clean -PbuildDirName="$BUILD_DIR2" --quiet 2>/dev/null || true
    rm -rf "build-$BUILD_DIR2" 2>/dev/null || true
    rm -rf build/classes build/tests build/generated 2>/dev/null || true

    # Build with clean
    ./gradlew clean build -PbuildDirName="$BUILD_DIR2" --quiet
    # Verify build output exists
    if [ ! -f "build-$BUILD_DIR2/classes/robotplayer/RobotPlayer.class" ]; then
        echo "Warning: RobotPlayer.class not found after first build, rebuilding..."
        ./gradlew clean -PbuildDirName="$BUILD_DIR2" --quiet
        rm -rf "build-$BUILD_DIR2" 2>/dev/null || true
        ./gradlew build -PbuildDirName="$BUILD_DIR2"
        if [ ! -f "build-$BUILD_DIR2/classes/robotplayer/RobotPlayer.class" ]; then
            echo "Error: Build still incomplete after rebuild"
            exit 1
        fi
    fi
    echo "✓ Built Team B ($BRANCH2) -> build-$BUILD_DIR2/ (verified RobotPlayer.class exists)"
    echo ""
else
    echo "Skipping builds (--skip-build flag set)"
    echo "Verifying existing builds..."
    
    # Verify that builds exist
    if [ ! -f "build-$BUILD_DIR1/classes/robotplayer/RobotPlayer.class" ]; then
        echo "Error: Build for $BRANCH1 not found at build-$BUILD_DIR1/classes/robotplayer/RobotPlayer.class"
        echo "Please run without --skip-build first to create the builds."
        exit 1
    fi
    if [ ! -f "build-$BUILD_DIR2/classes/robotplayer/RobotPlayer.class" ]; then
        echo "Error: Build for $BRANCH2 not found at build-$BUILD_DIR2/classes/robotplayer/RobotPlayer.class"
        echo "Please run without --skip-build first to create the builds."
        exit 1
    fi
    echo "✓ Existing builds verified"
    echo ""
fi

# Switch back to branch 1 before running the match (matching the working flow)
if [ "$SKIP_BUILD" = false ]; then
    echo "Switching back to $BRANCH1 to run match..."
    if ! git checkout "$BRANCH1" 2>/dev/null; then
        echo "Error: Could not checkout branch $BRANCH1"
        exit 1
    fi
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
echo "Running match: $BRANCH1 (Team A) vs $BRANCH2 (Team B) on $MAP"
echo "=========================================="
echo ""

# Create context directory if it doesn't exist
mkdir -p context

# Generate output filename with timestamp (sanitize branch names for filename)
TIMESTAMP=$(date +%Y%m%d_%H%M%S)
OUTPUT_FILE="context/branch_results_${BUILD_DIR1}_vs_${BUILD_DIR2}_${MAP}_${TIMESTAMP}.txt"

echo "Match output will be saved to: $OUTPUT_FILE"
echo ""

# Write header to output file
{
    echo "=========================================="
    echo "Branch Scrimmage Results"
    echo "=========================================="
    echo "Date: $(date)"
    echo "Team A: $BRANCH1"
    echo "Team B: $BRANCH2"
    echo "Map: $MAP"
    echo "=========================================="
    echo ""
} > "$OUTPUT_FILE"

# Final verification right before match (after any Gradle configuration evaluation)
# This helps diagnose if Gradle is cleaning directories during configuration
echo "Final verification before match..."
if [ ! -f "$CLASS_LOC1/robotplayer/RobotPlayer.class" ] || [ ! -f "$CLASS_LOC2/robotplayer/RobotPlayer.class" ]; then
    echo "ERROR: Build directories missing right before match!"
    echo "This suggests Gradle cleaned them during configuration evaluation."
    echo ""
    echo "CLASS_LOC1: $CLASS_LOC1"
    if [ -d "$CLASS_LOC1" ]; then
        ls -la "$CLASS_LOC1" 2>&1 | head -10
    else
        echo "Directory does not exist"
    fi
    echo ""
    echo "CLASS_LOC2: $CLASS_LOC2"
    if [ -d "$CLASS_LOC2" ]; then
        ls -la "$CLASS_LOC2" 2>&1 | head -10
    else
        echo "Directory does not exist"
    fi
    exit 1
fi
echo "✓ Build directories verified before match"
echo ""

# Run the match and append output to file
# Exclude build and all compilation tasks to prevent any interference with branch-specific builds
# This ensures Gradle doesn't compile, clean, or manage any output directories
# Dependencies are already cached, so we only need the runtime classpath
./gradlew run -x build -x compileJava -x compileScala -x classes -x processResources \
    -PteamA=robotplayer \
    -PteamB=robotplayer \
    -Pmaps="$MAP" \
    -PclassLocationA="$CLASS_LOC1" \
    -PclassLocationB="$CLASS_LOC2" \
    >> "$OUTPUT_FILE" 2>&1

MATCH_EXIT_CODE=$?

# Parse winner from output file
WINNER_INFO=""
if [ -f "$OUTPUT_FILE" ]; then
    # Look for winner line in the output (format: "[server] robotplayer (A) wins" or "[server] robotplayer (B) wins")
    WINNER_LINE=$(grep -E "\[server\].*wins|wins \(round" "$OUTPUT_FILE" | tail -1)
    
    if echo "$WINNER_LINE" | grep -q "(A)"; then
        WINNER_TEAM="A"
        WINNER_BRANCH="$BRANCH1"
    elif echo "$WINNER_LINE" | grep -q "(B)"; then
        WINNER_TEAM="B"
        WINNER_BRANCH="$BRANCH2"
    fi
    
    if [ -n "$WINNER_TEAM" ]; then
        WINNER_INFO="  Winner: Team $WINNER_TEAM ($WINNER_BRANCH)"
    fi
fi

echo ""
echo "=========================================="
if [ $MATCH_EXIT_CODE -eq 0 ]; then
    echo "✓ Match complete!"
    echo "  Team A: $BRANCH1"
    echo "  Team B: $BRANCH2"
    if [ -n "$WINNER_INFO" ]; then
        echo "$WINNER_INFO"
    fi
    echo "  Results saved to: $OUTPUT_FILE"
    echo "  Replay saved to: matches/"
else
    echo "✗ Match failed (exit code: $MATCH_EXIT_CODE)"
    echo "  Check output file for details: $OUTPUT_FILE"
fi
echo "=========================================="

