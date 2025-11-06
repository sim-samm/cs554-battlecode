# CS554/654 Software Engineering Battlecode Project
#### Lee Hoang, Simeon Sammons, Jingjie Lu, Marc Chenard
#### Fall 2025, Portland State University
#### 🎮 "We're not saying we'll win, but our robots are *very* optimistic." 🤺

### Useful Resources:
• [2025 Battlecode Specifications](https://releases.battlecode.org/specs/battlecode25/3.1.0/specs.pdf)
• [Battlecode API Information](https://releases.battlecode.org/javadoc/battlecode25/3.1.0/battlecode/common/package-summary.html)

### Sprint 1 & Sprint 2 Complete 
### Sprint 3 (Due Nov. 20) • Minimum Requirements
- Robots: Implement and use all three robot types (Soldier, Splasher, Mopper).
- Towers:
    ∗ Build all three tower types (Money, Paint, Defense).
    * Upgrade at least one built tower to Level 2 or Level 3. • Sprint Goals
- Add more unit tests and update the coverage report. Line cover- age should be > 45%.
- Run cyclomatic complexity analysis across the codebase and begin refactoring.

### Project Structure:
```
cs554-battlecode/
│
├── java/                              # Core Java project
│   │
│   ├── src/                           # Source code for all bots
│   │   ├── examplefuncsplayer/        # Example functional bot
│   │   ├── funcsplasher/              # Splash damage strategy bot
│   │   ├── mopperplayer/              # Mopper control strategy bot
│   │   └── robotplayer/               # Shared logic (functions, utilities)
│   │
│   ├── test/                          # Unit tests for each bot
│   │   ├── funcsplasher/
│   │   ├── mopperplayer/
│   │   └── robotplayer/
│   │
│   ├── client/                        # Battlecode Client app bundles
│   │   ├── Battlecode Client.app/
│   │   │   └── Contents/
│   │   │       ├── Info.plist
│   │   │       ├── MacOS/             # Executable binaries
│   │   │       └── Resources/         # App icons and assets
│   │   └── BattlecodeClient.app/      # Alternate build variant
│   │
│   ├── matches/                       # Game replay files (.bc25)
│   │   └── robotplayer-vs-robotplayer-on-DefaultSmall.bc25
│   │
│   ├── build/                         # Gradle build outputs
│   │   ├── classes/                   # Compiled .class files
│   │   ├── generated/                 # Auto-generated source stubs
│   │   ├── libs/                      # Compiled JAR artifacts
│   │   ├── reports/                   # Coverage + test reports
│   │   │   ├── jacoco/                # Code coverage (HTML, XML)
│   │   │   └── tests/                 # Unit test reports (HTML)
│   │   ├── test-results/              # Raw test result files (XML, binary)
│   │   ├── tests/                     # Compiled test classes
│   │   └── tmp/                       # Temporary Gradle state
│   │
│   ├── gradle/                        # Gradle wrapper configs
│   │   └── wrapper/
│   │       └── gradle-wrapper.properties
│   │
│   ├── build.gradle                   # Project build configuration
│   ├── gradle.properties              # Build environment settings
│   ├── gradlew                        # Unix Gradle wrapper script
│   ├── gradlew.bat                    # Windows Gradle wrapper script
│   ├── engine_version.txt             # Battlecode engine version
│   ├── client_version.txt             # Client version tracking
│   └── README.md                      # Local project notes
│
├── LICENSE                            # License information
└── README.md                          # Project overview (this file)
```

### **Key Directories:**
- **`src/`** - Contains our bot implementations (each subdirectory is a different bot/player)
- **`test/`** - Unit tests for each corresponding bot
- **`gradle/`** - Gradle wrapper configuration for build consistency


### Disclaimer: This project makes use of code found in the Battlecode 2025 Scaffold
