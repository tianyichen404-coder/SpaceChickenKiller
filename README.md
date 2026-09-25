# SPACE CHICKEN KILLER

**Development Test Build**

A Java/libGDX 2D space PvE game developed for our COMP380 group project. This repository contains the current playable Training Level test build for teammate feedback.

## Fleet Art Update (v0.3.0)

Open **LEVEL SELECT > ROGUELIKE EXPEDITION** for a new run. The original **START GAME** training shortcut remains available.

Survive five minutes, collect experience, choose random upgrades and defeat the Brood Commander. Expeditions reset their upgrades on restart and do not modify training rewards. See [controls and release notes](docs/release-notes/v0.3.0.md).

The expedition now uses a blue-white player interceptor, three distinct chicken spacecraft, an armored Brood Commander, and a teal/violet nebula with gentle parallax. Transparent source PNGs are in `assets/art/v0.3.0/`; [generation prompts and asset mapping](docs/art/v0.3.0-prompts.json) are included. Original training visuals are retained.

Validation: `gradlew.bat core:rogueTest lwjgl3:jar` builds the game and runs the deterministic combat checks. `lwjgl3:rogueRenderSmoke` exercises the desktop screens and saves screenshots to `build/screenshots` (runs against the packaged JAR; requires a display; use Xvfb on Linux CI).

## Current Features

- Main Menu, Character Select, Level Select, and Settings pages
- Training Level with guided WASD movement, mouse aiming, and hold-to-fire lessons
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

## Default Controls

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

This is an early playable development/test build. The expedition has its first integrated spacecraft and nebula art set. Training still uses its original prototype visuals; bullets and effects are procedural. Animation, audio, balance and normal campaign levels are still in development.

## Built With

- Java
- libGDX
- Gradle

