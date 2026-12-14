# Space Chicken Killer · Starfall

**0.6.0 · Windows x64 private playtest** | Single player | Keyboard + mouse | English

A flock of chicken spacecraft is closing on the defense line. Intercept their formations in five handcrafted sectors, challenge the commanders in individual duels, or fly into a free-aim roguelike expedition. This branch continues the COMP380 team project from [v0.5.1](https://github.com/tianyichen404-coder/SpaceChickenKiller/releases/tag/v0.5.1).

**Play:** Extract the entire win64 ZIP into a new folder, then run `SpaceChickenKiller.exe`. Keep `app`, `runtime` and `licenses` alongside it. No Java installation or network connection required. See [the included flight guide](docs/STARFALL.txt).

| Where to go | What to do |
| --- | --- |
| Start Game | Choose a planet with the mouse or arrows and Enter. Tab changes difficulty. Clear each sector to open the next, unlock a trail, and enable the B shortcut for boss practice. |
| Character | Choose Pixel or Crimson. Scroll to equip an earned engine trail. Click an equipped trail again to return to stock. |
| Game Mode → Training | Learn movement, aiming, pickups and the ability with Pixel. |
| Game Mode → Roguelike Expedition | Aim with the mouse, collect XP, choose upgrades, and survive until the commander arrives. |
| Game Mode → Daily Flight | Retry today's UTC expedition with a fixed seed and starter upgrade. Personal bests are local, per ship. |
| Settings | Rebind controls, adjust music and effects, toggle auto fire, flashes, shake and fullscreen. |

Defaults: **WASD** move, **Left Shift** ability, **Esc** pause. Hold **Space** if auto fire is off. In the campaign, release sideways movement to resume Pixel's fire. Crimson's volleys track nearby enemies. Story gives two breach saves. Standard and Ace require a clean defense line. Records are separate by difficulty and by mission or duel.

## Build and verify

Use JDK 21 and the included wrapper. From the repository root on Windows:

```powershell
.\gradlew.bat build lwjgl3:jar
.\gradlew.bat lwjgl3:run
```

- `build` runs the deterministic gameplay suites. `core:campaignTest` checks all sectors, phase gates, dodge geometry, breach saves, daily openings and both ships' firepower. The firepower test suppresses player damage; it is not a human difficulty study.
- `lwjgl3:normalRenderSmoke` and `lwjgl3:rogueRenderSmoke` exercise the packaged JAR on a desktop with isolated saves. `lwjgl3:playtestCapture` writes ten 1920×1080 gameplay PNGs to `build/gameplay`. Use a sufficiently large desktop or a 2048×1152 Xvfb display. Screenshots from scripted QA states in `build/screenshots` are for testing only.
- For a clean Windows build run `./tools/package-starfall.ps1` after building the JAR. Use PowerShell 7 and Python 3.11+. It creates an app image, checks the ZIP, and writes SHA-256 in `build/playtest`. The validation runner installs software GL only on the host, never inside the ZIP.
- The [playtest workflow](.github/workflows/starfall-playtest.yml) is separate from the historical v0.5.1 publishing workflow. Ordinary commits do not stage releases. Keep older tags intact; reconcile legacy build filenames before promoting a new version.
- [Steam handoff and store copy](docs/STEAM.md) · [v0.5.1 notes](docs/release-notes/v0.5.1.md) · [original Normal design](docs/normal-level-1.md)

For a bug report include build, screen or sector, ship, difficulty, what you did, expected and actual result, and any changed bindings. For Daily Flight include the displayed UTC date.
