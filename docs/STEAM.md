# Starfall · Windows store handoff

**Status:** private standalone playtest. No Steam account, App ID, depot credentials or Steamworks runtime is required to play. No Steam upload, review or approval is implied. The material below is for the owner to review.

## Proposed Steam copy (English)

**Short description**

Hold the line against an armada of space chickens. Fly two very different ships through five arcade sectors, master each boss in a duel, or chase a daily high score in a free-aim roguelike expedition.

**About this game**

The invasion is coming from above. Your job is to keep every last chicken on the right side of the line.

**Choose when to move.** Pixel pours out twin streams of fire, but banking cuts the guns. Slide into a lane and let go at the right moment. Crimson trades that rhythm for homing volleys: fly close to pick a target and save your missile storm for the crowd.

**Read the sky.** From First Contact to Crown Fall, fight through 25 formations. Watch for solar rails, slip through a narrowing gate and escape the Matriarch's cross. Beat a sector to unlock its boss duel and a new engine trail. Chase a better time or a three-star clear on Story, Standard or Ace.

**Break formation.** In Expedition, turn toward the mouse and fight on all sides. Collect XP and pick a build as you go. Daily Flight gives you a repeatable starting seed and upgrade, with a fresh challenge each UTC day. Beat your own score with each ship.

Single-player, offline. English interface. Keyboard and mouse. Progress and bests are saved locally.

## Windows depot preparation

1. Build the tested commit in a clean Windows x64 checkout (see the [README](../README.md)). Alternatively extract the complete verified playtest archive into a clean directory. The content root is the directory containing the EXE, not the ZIP or its parent.
2. From the repository root, run `python tools/steam-preview.py APP_ID DEPOT_ID --root "path/to/SpaceChickenKiller"` with the two numeric IDs assigned by Steamworks. Omit --root for the default app image. This only writes a local VDF, checks the game files and sets Preview to 1. CI uses dummy IDs to exercise this generator; it does not run SteamCMD.
3. The owner can run the VDF through their authorized SteamPipe environment to review the manifest. Ensure the depot root includes SpaceChickenKiller.exe, app/, runtime/, licenses/ and README.txt. Exclude development files, test saves and caches. Use the executable as the Windows launch option. Keep credentials outside the repository. Prepare a separate release configuration only after owner approval.
4. Before review: check the correct depot is included in both developer and store packages. Test a clean install through the Steam client's Play button on a Windows user without Java. Check first launch, sleep/focus changes, audio device changes, rebinds, full screen on 1366×768 and 1920×1080, sector saves after update, campaign completion, replay and clean exit. Measure minimum specs on hardware before listing them. The reviewed build must be on Steam's default branch.

## Store material and remaining owner decisions

- The screenshot ZIP is ten direct 16:9 gameplay captures: a formation and duel from each sector. Pick at least five representative frames after visual review. Add a representative Expedition shot if promoting that mode. Do not use the separate QA overview as a store screenshot. Prepare final header (920×430), small (462×174), main (1232×706), vertical (748×896) and library art, and a gameplay trailer.
- Confirm the final title, team credits and distribution permissions for the original coursework, art, music, sound effects, fonts, Java runtime, native components and libraries. Preserve the shipped notices. Reconcile attribution and the final license inventory before selling. In particular, confirm clearance of the existing menu, campaign and expedition music and boss loops.
- Document which player-facing assets were made with AI assistance, including previously generated fleet art and new visual/audio content, and review the Steam content survey accordingly. This build does not call a live AI service.
- Confirm price, publisher and support channel. Have players unfamiliar with the controls complete the campaign with both ships. Tune the first and last encounters from their results. Replace playtest labeling in the release candidate and verify the store page accurately describes it. Do not advertise controller support, multiplayer, online leaderboards, achievements, Cloud or Deck verification.
- Local preference keys: `space-chicken-killer-settings`, `space-chicken-killer-progress` (training), `space-chicken-killer-campaign`, `space-chicken-killer-daily`. Keep older saves; back up before migration.

Official references: [Store assets](https://partner.steamgames.com/doc/store/assets/standard) · [Library assets](https://partner.steamgames.com/doc/store/assets/libraryassets) · [SteamPipe builds](https://partner.steamgames.com/doc/sdk/uploading) · [Review](https://partner.steamgames.com/doc/store/review_process) · [Content survey](https://partner.steamgames.com/doc/gettingstarted/contentsurvey).
