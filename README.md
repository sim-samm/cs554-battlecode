# CS554/654 Software Engineering Battlecode Project
#### Lee Hoang, Simeon Sammons, Jingjie Lu, Marc Chenard
#### Fall 2025, Portland State University

🎮 "We're not saying we'll win, but our robots are *very* optimistic." 🤺

### Project Structure:
• `java/src/` Currently contains implementations of different robot types

### Useful Resources:
• [2025 Battlecode Specifications](https://releases.battlecode.org/specs/battlecode25/3.1.0/specs.pdf)
• [Battlecode API Information](https://releases.battlecode.org/javadoc/battlecode25/3.1.0/battlecode/common/package-summary.html)


### Sprint 1 Minimum Requirements:
• Robots: Implement and use at least two different robot types (Soldier, Splasher, Mopper) 

### Current File Structure:
## Project Structure
```
cs554-battlecode/
│
├── java/                          # Main Java project directory
│   ├── src/                       # Bot source code
│   │   ├── examplefuncsplayer/    # Example functional player
│   │   ├── funcsplasher/          # Splash-based strategy bot
│   │   └── mopperplayer/          # Mopper strategy implementation
│   │
│   ├── test/                      # Unit tests for bots
│   │   ├── examplefuncsplayer/
│   │   ├── funcsplasher/
│   │   └── mopperplayer/
│   │
│   ├── gradle/                    # Gradle wrapper configuration
│   ├── build.gradle               # Build configuration
│   └── gradlew                    # Gradle wrapper script
│
├── LICENSE
└── README.md
```

**Key Directories:**
- **`src/`** - Contains our bot implementations (each subdirectory is a different bot/player)
- **`test/`** - Unit tests for each corresponding bot
- **`gradle/`** - Gradle wrapper configuration for build consistency


### Disclaimer: This project makes use of code found in the Battlecode 2025 Scaffold
