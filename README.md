# Team Robobo: Battlecode 2025 bot

**Lee Hoang, Simeon Sammons, Jingjie Lu, Marc Chenard**
CS 554/654 Software Engineering, Portland State University, Fall 2025

A Java bot for [Battlecode 2025](https://battlecode.org), MIT's yearly AI programming competition. Each team writes the code that controls a whole army of robots (soldiers, moppers and splashers, plus money, paint and defense towers), and the bots play each other with no human input.

The course was about the software engineering process as much as the bot. We worked in four sprints with requirements, a task board (GitHub issues), feature branches, reviewed pull requests, unit tests with a coverage target (70% line coverage, JaCoCo) and static analysis (PMD). Roles rotated between project manager, tester and engineer, so everyone did each job.

## What the bot does

- **Soldiers** find ruins, build towers and fight. Their logic is split into small parts: movement, combat, tower building, tower priority and messaging.
- **Moppers and splashers** clean up enemy paint and cover ground.
- **Towers** produce units, save resources and upgrade themselves.

Code is in [`java/src/robotplayer`](java/src/robotplayer), tests in [`java/test/robotplayer`](java/test/robotplayer).

## How we worked

- **Sprints:** four, each with minimum requirements and goals set by the course.
- **Planning:** requirements became GitHub issues, one per feature, then feature branches and reviewed pull requests.
- **Roles:** project manager, tester and engineer, rotated through the term.

## Credits

Started from the official [Battlecode 2025 Java scaffold](https://play.battlecode.org/bc25java/quick_start). See the [game specs](https://releases.battlecode.org/specs/battlecode25/3.1.0/specs.pdf) and [API docs](https://releases.battlecode.org/javadoc/battlecode25/3.1.0/battlecode/common/package-summary.html).
