# Normal Level 1 prototype

Based on published **v0.3.1** (`e8fd49b826b723a957cadf3148cd0d56be508b35`). Development branch: `codex/normal-level-1`. No release, tag, permanent progression or future level is created.

## Play

**MAIN MENU → START GAME → LEVEL SELECT → LEVEL 1 / FIRST CONTACT**

- WASD moves freely, with normalized diagonal speed. The entire 80-pixel player sprite stays inside the 1600×900 logical screen.
- The ship always faces up. Twin forward lasers fire automatically; mouse movement and combat clicks do not aim or rotate it. Normal Auto Fire is always on and does not change saved settings for other modes.
- Left Shift casts four staggered radial projectile rings from the cast position, with an 18-second cooldown. Saved movement/ability/pause bindings are respected.
- ESC (or the saved pause key) pauses. Resume, Restart Level and Return to Level Select are available. Losing window focus/minimizing through the application pause callback also pauses combat.
- Five health points, 1.2 seconds of hit protection. Destroyed Tanks drop a Heart that scrolls down and restores one health. At full health the Heart is still consumed, matching v0.3.1.
- Defeating Iron Beak freezes combat, clears projectiles and shows **LEVEL COMPLETE**, with Continue to Level Select and Retry. No future levels are unlocked.

## Architecture and file ownership

All gameplay classes live in `core/src/main/java/com/spacechickenkiller/game/`.

| Added class | Responsibility |
| --- | --- |
| `NormalLevelDefinition` | Immutable level title, background, boss name/health and authored wave list; `level1()` is the only level factory |
| `NormalWave` | Immutable, time-sorted top-entry spawn records: delay, lane, formation depth, enemy role and path |
| `NormalLevelController` | Graphics-free Normal state, movement, automatic weapons, ability, wave timing, collisions, health, pause and completion |
| `NormalEnemy` | Scout/Gunner/Tank/Boss stats and Normal-only movement paths |
| `NormalProjectile` | Independent bullet position, velocity, lifetime and ownership |
| `NormalLevelArt` | Owns reused textures, fixed-facing sprite drawing and the scrolling nebula |
| `NormalLevelScreen` | Fixed viewport, input, HUD, pause/result panels, screen navigation and resource disposal |

`NormalLevelController` never reads `RogueRun`, `PlayerProgress`, expedition upgrades or currencies. There is no random spawn loop. New levels can supply another `NormalLevelDefinition`, authored `NormalWave` sequence, background and boss configuration; additional path/attack types belong in Normal classes, not in the render method. Only Level 1 is exposed by this prototype.

The original `RadialBarrageAbility` operates on Training-specific enemies, so Normal implements its own four-ring barrage with the same basic cadence. Neither that helper nor Training/Roguelike combat code is changed.

## Movement, rendering and scrolling

- Movement is 430 logical pixels per second. Input vectors are normalized and sprite centers clamped to x=40…1560, y=40…860. A smaller 18-pixel collision radius makes near misses forgiving.
- The model's update API has movement and ability inputs, with **no aim coordinate or facing angle**. Standard lasers use vx=0 and positive vy, regardless of movement direction.
- The player artwork already points upward and is drawn with a non-rotating `SpriteBatch.draw` overload. Chicken artwork uses a constant 180° rotation to face downward.
- A `FitViewport(1600, 900)` keeps the camera centered at (800, 450). Different window shapes letterbox; player motion never changes the camera. No shake, arena camera or mouse-facing logic is imported.
- The existing nebula moves downward at 28 pixels/second. Alternating vertically mirrored tiles meet at identical edge pixels. Three star depths scroll downward at different speeds. A dark tint keeps bullets readable.
- Background, cooldown, enemy and projectile clocks all stop while paused, defeated or complete. The simulation uses at most 1/120-second substeps for reliable fast-projectile collisions.

## Authored Level 1

| Encounter | Composition | Movement |
| --- | --- | --- |
| Wave 1 — Scout Patrol | 3 Scouts | Staggered downward passes |
| Wave 2 — V Formation | 5 Scouts | Symmetric V with three depth rows |
| Wave 3 — Crossfire | 2 Gunners + 3 Scouts | Gunners stop/strafe/shoot; Scouts cross diagonally or curve |
| Wave 4 — Armored Escort | 1 Tank + 4 Scouts | Tank holds upper screen; escorts pass and cross |
| Wave 5 — Last Defense | 1 Tank + 2 Gunners + 4 Scouts | Mixed timed formation and curved/crossing passes |
| Boss — Iron Beak | 1 boss, 1,100 HP | Top entry, upper-screen horizontal sweep |

Every enemy starts with its **entire sprite above y=900**. No spawn comes from the sides or bottom. Scouts fly through; Gunners and Tanks hold for finite intervals, then leave downward. A wave ends after all its scheduled enemies have entered and been destroyed or left the screen, preventing escaped enemies from blocking progress. There is a 1.8-second inter-wave breather. Old hostile bullets are cleared before the next encounter.

Iron Beak enters from the top, stays around y=705 and sweeps 920 pixels horizontally. Its independent attack timer alternates every five seconds between a seven-shot sweeping fan and faster paired, aimed three-shot bursts. The HUD displays its name, health and current pattern. There is no reuse of the Roguelike boss state machine.

## Menu changes

- `LevelSelectPage.java`: replaces only the disabled Level 1 card with the playable First Contact card.
- `MenuHubScreen.java`: adds `launchNormalLevel()` and `atLevelSelect()` for Normal entry/return. The existing Training/Expedition launch method is unchanged.
- No changes to `TutorialBattleScreen`, tutorial controllers, `RogueRun`, `RogueBattleScreen`, `RogueArt`, `GameModePage`, `GameSettings` or progression saves.
- No artwork files are changed or added.

## Validation and support files

Added:

- `core/src/test/java/com/spacechickenkiller/game/NormalLevelTest.java`
- `lwjgl3/src/test/java/com/spacechickenkiller/game/NormalRenderSmoke.java`
- `.github/workflows/normal-level-checks.yml`
- `tools/check-desktop-launch.sh` and `tools/check-desktop-launch.ps1`
- This document

Modified build/docs files: `core/build.gradle` (adds `normalTest` to `check`), `lwjgl3/build.gradle` (adds `normalRenderSmoke`) and `README.md`.

`normalTest` checks diagonal movement/bounds, forward autofire, all top entries, formations, complete authored progression including escape handling, both boss patterns, projectile-driven victory/defeat, pause, ability cooldown and full-health pickup consumption. It runs alongside the existing `rogueTest` during `build`.

`normalRenderSmoke` uses the packaged JAR in a real LWJGL window. It clicks Main Menu → Level Select → Level 1, sends WASD/mouse input, checks the fixed camera/upward bullets, pauses/resizes/resumes, casts barrage, advances the authored level to its boss, defeats it by projectile collision, checks completion/return, launches Training and Roguelike, and checks defeat/retry/return. Screenshots are saved under `build/screenshots`. The original `rogueRenderSmoke` is also run unchanged.

The CI workflow has only read permission and no release/publish job. Windows executes the requested `gradlew.bat build` and `gradlew.bat lwjgl3:run`. Both Windows and Linux startup helpers wait for a visible game window, close it normally and require the run task to exit successfully. Linux uses Mesa/Xvfb for reproducible rendering.

These are automated gameplay and native-window checks, not a human balance/play-feel review. The first prototype intentionally leaves audio, advanced boss presentation, ratings, shops and campaign saves out of scope.
