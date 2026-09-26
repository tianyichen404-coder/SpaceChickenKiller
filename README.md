# SPACE CHICKEN KILLER

**Development Test Build**

A Java/libGDX 2D space PvE game developed for our COMP380 group project. This repository contains the current playable Training Level test build for teammate feedback.

## In development: Normal Level 1 prototype

Open **START GAME > LEVEL SELECT > LEVEL 1 — FIRST CONTACT**. This is a separate classic vertical shooter: WASD movement inside a fixed 1600x900 view, an always-upward ship, automatic forward fire, scrolling space, five authored waves and the Iron Beak boss. Left Shift uses radial barrage; ESC pauses. Mouse aiming is not used in Normal. Saved movement, ability and pause bindings are respected; Normal Auto Fire is always on independently of the other modes' setting.

Training remains available from Level Select, and Roguelike remains under Game Mode. Normal does not use expedition upgrades, Run Coins, rerolls or permanent progression. This prototype does not create a new release or version tag. See [Normal Level 1 architecture and test guide](docs/normal-level-1.md).

Run `gradlew.bat build` for both modes' deterministic checks, `gradlew.bat lwjgl3:normalRenderSmoke` for the Normal desktop/navigation check, or `gradlew.bat lwjgl3:run` to play. The smoke task requires a graphical desktop and writes screenshots to `build/screenshots`.

## Latest: Roguelike Systems Update (v0.3.1)

Open **GAME MODE > ROGUELIKE EXPEDITION** for a run, or choose **START GAME > TRAINING LEVEL** for the guided normal-progression training mission.

v0.3.1 adds 35 rarity-based Roguelike upgrades, Run Coin pickups and upgrade-card rerolls, a four-phase Brood Commander, shared Heart pickup art, and phase-aware Training Auto Fire. See the full [v0.3.1 release notes](docs/release-notes/v0.3.1.md).

The expedition uses the blue-white player interceptor, three distinct chicken spacecraft, an armored Brood Commander, and a teal/violet nebula with gentle parallax. Transparent source PNGs are in `assets/art/v0.3.0/`; [generation prompts and asset mapping](docs/art/v0.3.0-prompts.json) are included. Training now reuses the relevant ship art.

### Previous update: Fleet Art Update (v0.3.0)

The original fleet-art release notes remain available at [v0.3.0](docs/release-notes/v0.3.0.md).

Validation: `gradlew.bat core:rogueTest lwjgl3:jar` builds the game and runs the deterministic combat checks. `lwjgl3:rogueRenderSmoke` exercises the desktop screens and saves screenshots to `build/screenshots` (runs against the packaged JAR; requires a display; use Xvfb on Linux CI).

## Current Features

- Main Menu, Character Select, Level Select, and Settings pages
- Training Level with guided WASD movement and mouse aiming lessons
- Stationary and moving training enemies, plus a ranged training shooter
- Health system with three Hearts, temporary invulnerability, and visible blinking
- Item-drop tutorial and Heart pickup/recovery
- Default Character Ability: radial concentric projectile barrage
- Ability cooldown system
- Pause Menu, Restart Level, and Pause Settings
- Camera Lock ON/OFF and rebindable controls
- Training completion sequence

## Testing Shortcut

> **Temporary development/testing shortcut:** press **F8** to skip or fast-forward the current Training Level step. It is included so testers can quickly reach later tutorial sections and will be removed before release.

**SPACE remains the normal Shoot key by default.** Debug-skipped runs do not permanently claim the one-time Training completion reward.

## Training / Roguelike Default Controls

| Control | Action |
| --- | --- |
| W / A / S / D | Move Up / Left / Down / Right |
| Mouse Click | Aim / turn ship |
| SPACE | Shoot |
| Left Shift | Ability (or your saved binding) |
| ESC | Pause |

Controls can be rebound from **Settings**.

## How to Run

This is a Java/libGDX development build.

**Requirements**

- JDK 21
- Gradle Wrapper (included)

On Windows, from the repository root:

```bat
gradlew.bat lwjgl3:run
```

The confirmed desktop launcher task is `lwjgl3:run`. You can also open the Gradle project in NetBeans or another Java IDE and run the LWJGL3 desktop target.

## What to Test

Please pay special attention to:

- Tutorial progression getting stuck and F8 skip behavior
- Movement, aiming, and continuous firing
- Training enemy behavior
- Hearts losing/restoring correctly and invulnerability blinking
- Heart pickup and item-drop guidance
- Ability tutorial, radial barrage, and Ability cooldown
- Camera Lock ON/OFF and key rebinding
- Pause, Resume, Restart, and Pause Settings
- UI overlap, alignment, clarity, FPS/performance issues, crashes, or soft locks
- Anything visually confusing

## Reporting Bugs

Use this format when possible:

**Where:**
Example: `Training Level — Ability Tutorial`

**What happened:**
Describe the bug.

**What should happen:**
Describe the expected behavior.

**Steps to reproduce:**
1.
2.
3.

**Screenshot / video:**
Attach if possible.

**Settings:**
Mention Camera Lock, key rebinding, or other relevant settings.

## Project Status

This is an early playable development/test build. Training, the expedition and the first Normal level reuse the spacecraft art. Bullets and effects are procedural. Animation, audio and balance are still in development; Normal currently has only Level 1 and no campaign progression.

## Built With

- Java
- libGDX
- Gradle
