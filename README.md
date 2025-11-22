# CS554/654 Software Engineering Battlecode Project
#### Lee Hoang, Simeon Sammons, Jingjie Lu, Marc Chenard
#### Fall 2025, Portland State University
#### 🎮 We are Team Robobo 🤺

### Useful Resources:
• [2025 Battlecode Specifications](https://releases.battlecode.org/specs/battlecode25/3.1.0/specs.pdf)
• [Battlecode API Information](https://releases.battlecode.org/javadoc/battlecode25/3.1.0/battlecode/common/package-summary.html)

### Sprint 1, 2, and 3 Complete ✅
### Sprint 4 (Deadline: Decemeber 4th) 
#### Sprint 4 Minimum Requirements:
- Robots: Implement and use all three robot types (Soldier, Splasher, Mopper). ✅
- Build all three tower types (Money, Paint, Defense). ✅
- **Perform at least two tower upgrades in total, with at least one tower reaching level 3** ⏳
#### Sprint 4 Goals:
- Add more unit tests and generate a coverage report. Line coverage should be > 70%. ⏳
- Sprint 4 demo tasks including a class diagram and a solution overview ⏳

### Current Project Structure:
```
cs554-battlecode/
│
├── java/ # Core Java project
│   │
│   ├── src/ # Source code for all bots
│   │   └── robotplayer/ # Main robot logic and utilities
│   │       ├── DefenseTowerFunctions.java
│   │       ├── MoneyTowerFunctions.java
│   │       ├── PaintTowerFunctions.java
│   │       ├── MopperFunctions.java
│   │       ├── SplasherFunctions.java
│   │       ├── SoldierFunctions.java
│   │       ├── RobotFunctions.java
│   │       ├── RobotPlayer.java
│   │       └── soldier/ # Soldier-specific subpackage
│   │           ├── SoldierCombat.java
│   │           ├── SoldierConstants.java
│   │           ├── SoldierMessaging.java
│   │           ├── SoldierMovement.java
│   │           ├── SoldierRuinFinder.java
│   │           ├── SoldierTowerBuilder.java
│   │           ├── SoldierTowerCountManager.java
│   │           ├── SoldierTowerMemory.java
│   │           ├── SoldierTowerPriority.java
│   │           └── SoldierTowerUtils.java
│   │
│   ├── test/ # Unit tests
│   │   └── robotplayer/
│   │       ├── MopperFunctionsTest.java
│   │       ├── SplasherFunctionsTest.java
│   │       ├── PaintTowerFunctionsTest.java
│   │       ├── SoldierFunctionsTest.java
│   │       ├── RobotFunctionsTest.java
│   │       └── RobotPlayerTest.java
│   │
│   ├── client/ # Battlecode Client app bundles
│   │   ├── Battlecode Client.app/
│   │   │   └── Contents/
│   │   │       ├── Info.plist
│   │   │       ├── MacOS/ # Executable
│   │   │       └── Resources/ # Icons and assets
│   │   └── BattlecodeClient.app/ # Alternate naming variant
│   │       └── Contents/ (same structure as above)
│   │
│   ├── matches/ # Game replay files (.bc25)
│   │   └── (currently empty – add replays here)
│   │
│   ├── build/ # Gradle build outputs
│   │   ├── classes/ # Compiled .class files (main + soldier subpackage)
│   │   ├── tests/ # Compiled test classes
│   │   ├── libs/ # Final JAR
│   │   │   └── java.jar
│   │   ├── generated/ # Auto-generated sources/headers (annotation processing)
│   │   ├── jacoco/ # Code coverage data + HTML report
│   │   ├── reports/
│   │   │   ├── pmd/ # PMD static analysis reports (main.html, main.xml, etc.)
│   │   │   └── tests/ # JUnit test HTML reports
│   │   ├── test-results/ # Raw XML + binary test results
│   │   └── tmp/ # Temporary compile/jar/pmd/test files
│   │
│   ├── gradle/ # Gradle wrapper
│   │   └── wrapper/
│   │       └── gradle-wrapper.properties
│   │
│   ├── build.gradle # Main Gradle build script
│   ├── gradle.properties # Gradle properties
│   ├── gradlew # Unix/Mac Gradle wrapper script
│   ├── gradlew.bat # Windows Gradle wrapper script
│   ├── engine_version.txt # Battlecode engine version
│   ├── client_version.txt # Client version
│   ├── pmd-cyclomatic.xml # PMD ruleset (cyclomatic complexity)
│   └── README.md # Local java folder notes
│
├── LICENSE # Project license
└── README.md # Project overview (this file)
```

### **Key Directories:**
- **`src/`** - Contains our bot implementations (each subdirectory is a different bot/player)
- **`test/`** - Unit tests for each corresponding bot
- **`gradle/`** - Gradle wrapper configuration for build consistency


### Disclaimer: This project makes use of code found in the Battlecode 2025 Scaffold
