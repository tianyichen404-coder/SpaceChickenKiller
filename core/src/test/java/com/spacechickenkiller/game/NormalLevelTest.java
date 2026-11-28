package com.spacechickenkiller.game;

import java.util.HashSet;
import java.util.Set;

/** Deterministic behavioral checks. Run with core:normalTest; no window or RogueRun required. */
public final class NormalLevelTest {
    private static int checks;
    public static void main(String[] args) {
        characterArtContract(); defenseLineContract(); mainMenuFlybyContract(); trainingPresentationContract(); movementAndWeapon(); normalManualFire(); crimsonRockets(); missileStorm(); combatPresentation(); authoredLevel(); assaultAndDefenseLine(); laterWaveAssaultProfiles(); waveClearSpawnsBoss(); bossAndCompletion(); pauseAndAbility(); healthAndDefeat();
        System.out.println("NORMAL_LEVEL_TEST_OK: " + checks + " checks");
    }
    private static NormalLevelController fresh() { return new NormalLevelController(NormalLevelDefinition.level1()); }
    private static NormalLevelController fresh(NormalCharacter character) { return new NormalLevelController(NormalLevelDefinition.level1(), character); }
    private static void advance(NormalLevelController c, float seconds, float mx, float my, boolean ability) {
        int frames = Math.round(seconds * 60);
        for (int i = 0; i < frames; i++) c.update(1f / 60, mx, my, ability);
    }
    private static void characterArtContract() {
        require(GameAudio.NORMAL_LEVEL_MUSIC_PATH.equals("audio/music/normal_level/normal_level_loop.wav")
                && GameAudio.NORMAL_BOSS_MUSIC_PATH.equals("audio/music/normal_boss/normal_boss_loop.wav")
                && GameAudio.ROGUELIKE_PRE_BOSS_MUSIC_PATH.equals("audio/music/roguelike_pre_boss/roguelike_pre_boss_loop.wav")
                && GameAudio.ROGUELIKE_BOSS_MUSIC_PATH.equals("audio/music/roguelike_boss/roguelike_boss_loop.wav")
                && GameAudio.BOSS_WARNING_PATH.equals("audio/sfx/boss_warning.wav"),
            "The gameplay BGM and Boss-warning replacement slots retain stable asset paths");
        require(BossWarningOverlay.DURATION == 3f, "Shared Boss warning holds for the authored three seconds");
        require(BossPhaseHudColors.forPhase(1).equals(BossPhaseHudColors.PHASE_1)
                && BossPhaseHudColors.forPhase(2).equals(BossPhaseHudColors.PHASE_2)
                && BossPhaseHudColors.forPhase(3).equals(BossPhaseHudColors.PHASE_3)
                && BossPhaseHudColors.forPhase(4).equals(BossPhaseHudColors.PHASE_4)
                && BossPhaseHudColors.PHASE_1.r == 0x13 / 255f
                && BossPhaseHudColors.PHASE_2.r == 0xDD / 255f
                && BossPhaseHudColors.PHASE_3.g == 0x80 / 255f
                && BossPhaseHudColors.PHASE_4.g == 0x19 / 255f,
            "Normal and Roguelike share the authored four-phase Boss health colors");
        require(NormalLevelScreen.CONTROL_HINT_Y > NormalLevelController.BOTTOM_DEFENSE_LINE_Y
                && NormalLevelScreen.ABILITY_CARD_Y > NormalLevelController.BOTTOM_DEFENSE_LINE_Y + 100f
                && NormalLevelScreen.ABILITY_CARD_X + NormalLevelScreen.ABILITY_CARD_WIDTH <= NormalLevelController.WIDTH - 40f,
            "Normal's control hint and raised ability card remain clear of the Defense Line");
        require(NormalLevelArt.HUD_HEART_SIZE == 52f && NormalLevelArt.HUD_HEART_SPACING == 53f
                && NormalLevelArt.HUD_HEART_X + 4 * NormalLevelArt.HUD_HEART_SPACING + NormalLevelArt.HUD_HEART_SIZE < 1450f
                && NormalLevelArt.HUD_HEART_Y >= 824f && NormalLevelArt.HUD_HEART_Y + NormalLevelArt.HUD_HEART_SIZE <= 884f,
            "Normal's five enlarged HUD hearts remain inside their backing panel and left of PAUSE");
        NormalCharacterArt crimson = NormalCharacterArt.forCharacter(NormalCharacter.CRIMSON);
        require(crimson.idlePath.equals("art/player/crimson/crimson-master-piskel-idle (2).png"),
            "CRIMSON Normal Level and roster resolve the new authoritative idle path");
        require(crimson.idleFrameCount == 2 && NormalCharacterArt.IDLE_FRAME_DURATION == .085f,
            "CRIMSON idle contract is exactly two 40x48 frames at 85ms");
        require(crimson.leftPath.equals(NormalCharacterArt.CRIMSON_BANK_LEFT_RUNTIME_PATH)
                && crimson.rightPath.equals(NormalCharacterArt.CRIMSON_BANK_RIGHT_RUNTIME_PATH)
                && NormalCharacterArt.CRIMSON_THRUSTER_FLAME_PATH.equals(
                    "art/player/crimson/crimson-thruster-flame.png"),
            "CRIMSON Normal and Roguelike share derived bank strips with the approved flame source");
        require(NormalCharacterArt.CRIMSON_PREVIEW_FIRE_INTERVAL == 2f,
            "CRIMSON Character Select preview keeps the authored two-second cadence");
        require(CharacterRoster.CRIMSON_PREVIEW_ROCKETS_PER_VOLLEY == 2,
            "CRIMSON Character Select preview represents the twin-rocket volley");
        require(CharacterRoster.LOCKED_CHARACTER_SLOT_COUNT == 5,
            "Character Select keeps five decorative locked roster positions after the two playable ships");
        require(GameplayProjectileArt.ENEMY_PROJECTILE_DISPLAY_SCALE == 1.6f,
            "All modes share the larger hostile egg-projectile presentation scale without changing combat data");
        CharacterRoster.PreviewVolleyCadence crimsonPreview = new CharacterRoster.PreviewVolleyCadence(
            NormalCharacterArt.CRIMSON_PREVIEW_FIRE_INTERVAL);
        require(crimsonPreview.poll(1f / 60f, true) == 1,
            "CRIMSON hover-entry creates exactly one immediate cosmetic volley");
        require(crimsonPreview.poll(1f / 60f, true) == 0,
            "CRIMSON hover-entry does not double-fire on the following frame");
        CharacterRoster.PreviewVolleyCadence timedCrimsonPreview = new CharacterRoster.PreviewVolleyCadence(
            NormalCharacterArt.CRIMSON_PREVIEW_FIRE_INTERVAL);
        require(timedCrimsonPreview.poll(0f, true) == 1 && timedCrimsonPreview.poll(1.99f, true) == 0
                && timedCrimsonPreview.poll(.02f, true) == 1,
            "CRIMSON Character Select next cosmetic volley waits the full authored interval");
        require(crimsonPreview.poll(0f, false) == 0 && crimsonPreview.poll(0f, true) == 1,
            "Leaving and re-entering CRIMSON resets cadence to one immediate volley");
        CharacterRoster.PreviewVolleyCadence defaultPreview = new CharacterRoster.PreviewVolleyCadence(.18f);
        require(defaultPreview.poll(0f, true) == 1 && defaultPreview.poll(1f / 60f, true) == 0,
            "DEFAULT hover-preview's existing immediate cadence behavior remains unchanged");
        require(NormalCharacterArt.CRIMSON_ROCKET_PATH.equals("art/player/crimson/crimson-rocket.png"),
            "CRIMSON Character Select preview uses the shared rocket artwork path");
        require(CharacterRoster.PIXEL_PREVIEW_BOLT_PATH.equals(GameplayProjectileArt.PIXEL_BOLT_PATH),
            "Pixel Character Select preview shares the gameplay projectile asset contract");
        require(NormalCharacterArt.CRIMSON_MUZZLE_FLASH_PATH.equals("art/player/crimson/crimson-master-piskel-muzzle-flash.png")
                && NormalCharacterArt.CRIMSON_MUZZLE_FLASH_DURATION == .10f,
            "CRIMSON uses the authored short muzzle-flash overlay contract");
        require(crimson.shootPath == null,
            "CRIMSON no longer depends on a full-ship shoot sheet for rocket firing");
        NormalCharacterArt defaults = NormalCharacterArt.forCharacter(NormalCharacter.DEFAULT);
        require(defaults.idleFrameCount == 4 && defaults.idlePath.equals("art/player/pixel/player-idle.png"),
            "DEFAULT preview and gameplay idle contract remain unchanged");
    }
    private static void mainMenuFlybyContract() {
        MainMenuCharacterCycle cycle = new MainMenuCharacterCycle();
        require(cycle.character() == MainMenuCharacterCycle.Character.PIXEL
                && cycle.phase() == MainMenuCharacterCycle.Phase.ENTER,
            "Main Menu flyby begins with exactly one active Pixel presentation");
        cycle.update(MainMenuCharacterCycle.ENTER_SECONDS);
        require(cycle.phase() == MainMenuCharacterCycle.Phase.HOLD,
            "Pixel flyby reaches its display position before holding");
        cycle.update(MainMenuCharacterCycle.HOLD_SECONDS - .01f);
        require(cycle.character() == MainMenuCharacterCycle.Character.PIXEL
                && cycle.phase() == MainMenuCharacterCycle.Phase.HOLD,
            "Pixel remains the sole active menu character for the full five-second hold");
        cycle.update(.01f + MainMenuCharacterCycle.EXIT_SECONDS);
        require(cycle.character() == MainMenuCharacterCycle.Character.CRIMSON
                && cycle.phase() == MainMenuCharacterCycle.Phase.ENTER,
            "Crimson enters only after Pixel has completely exited");
        cycle.update(MainMenuCharacterCycle.ENTER_SECONDS + MainMenuCharacterCycle.HOLD_SECONDS
                + MainMenuCharacterCycle.EXIT_SECONDS);
        require(cycle.character() == MainMenuCharacterCycle.Character.PIXEL
                && cycle.phase() == MainMenuCharacterCycle.Phase.ENTER,
            "Main Menu character flyby alternates continuously back to Pixel");
        CharacterRoster.PreviewVolleyCadence firingDuringTransition = new CharacterRoster.PreviewVolleyCadence(.18f);
        require(firingDuringTransition.poll(0f, true) == 1 && firingDuringTransition.poll(.18f, true) == 1,
            "Menu-only page movement does not pause the shared cosmetic firing cadence");
        CharacterRoster.PreviewVolleyCadence holdOnlyFiring = new CharacterRoster.PreviewVolleyCadence(.18f);
        require(holdOnlyFiring.poll(MainMenuCharacterCycle.ENTER_SECONDS, false) == 0
                && holdOnlyFiring.poll(0f, true) == 1
                && holdOnlyFiring.poll(MainMenuCharacterCycle.EXIT_SECONDS, false) == 0,
            "Menu flyby emits cosmetic volleys only after reaching HOLD and stops before EXIT");
    }
    private static void defenseLineContract() {
        NormalLevelDefinition level = NormalLevelDefinition.level1();
        NormalDefenseLineVisual visual = level.defenseLineVisual;
        require(visual != null && visual.assetPath.equals(NormalDefenseLineVisual.DEFAULT_ASSET_PATH),
            "Every default Normal level inherits the shared Defense Line presentation");
        float height = visual.renderHeight(1600, 160);
        near(visual.bottomForBeam() + visual.beamOffsetFromBottom, NormalLevelController.BOTTOM_DEFENSE_LINE_Y, .001f,
            "Defense Line beam derives from the existing authoritative breach threshold");
        require(visual.renderWidth == NormalLevelController.WIDTH && visual.beamOffsetFromBottom == 160f,
            "Defense Line spans the viewport and retains its lower half outside the map");
        near(height, 160f, .001f, "Defense Line renders at its integer-safe 160px runtime height");
        NormalDefenseLineVisual alternate = new NormalDefenseLineVisual("art/normal/defense/alternate.png", 1200f, .45f);
        NormalLevelDefinition themed = new NormalLevelDefinition("TEST", level.background, "TEST BOSS", level.bossHealth,
            alternate, level.waves.toArray(new NormalWave[0]));
        require(themed.defenseLineVisual == alternate && NormalLevelController.BOTTOM_DEFENSE_LINE_Y == 80f,
            "A future level can override Defense Line art without changing the shared breach position");
    }
    private static void movementAndWeapon() {
        NormalLevelController c = fresh(); c.invulnerable = 1000;
        advance(c, 1, 1, 0, false); near(c.x, 1230, .1f, "WASD speed");
        NormalLevelController diagonal = fresh(); advance(diagonal, 1, 1, 1, false);
        near((float)Math.hypot(diagonal.x - 800, diagonal.y - 145), 430, .1f, "Normalized diagonal movement");
        advance(c, 4, 1, 1, false); near(c.x, 1560, .01f, "Right sprite bound"); near(c.y, 860, .01f, "Top sprite bound");
        advance(c, 5, -1, -1, false); near(c.x, 40, .01f, "Left sprite bound"); near(c.y, 40, .01f, "Bottom sprite bound");
        NormalLevelController fire = fresh();
        require(!fire.isNormalWeaponFiring(), "Fresh visual fire state remains inactive before a real shot");
        fire.update(1f / 120, 0, 0, false);
        require(fire.isNormalWeaponFiring(), "Actual automatic double-shot enables only the visual firing state");
        require(normalShots(fire) == 2, "Standing still fires the existing two-projectile normal volley");
        require(fire.pixelShootEvents == 1 && fire.missileLaunchEvents == 0,
            "One real DEFAULT twin-wing volley emits one Pixel shooting event and no missile event");
        near(fire.projectiles.get(0).x, fire.x + NormalLevelController.PLAYER_LEFT_WING_MUZZLE_X_OFFSET, 0, "Left wing muzzle aligns to player");
        near(fire.projectiles.get(1).x, fire.x + NormalLevelController.PLAYER_RIGHT_WING_MUZZLE_X_OFFSET, 0, "Right wing muzzle aligns to player");
        near(fire.projectiles.get(0).y, fire.y + NormalLevelController.PLAYER_WING_MUZZLE_Y_OFFSET + 920f / 120f, .001f,
            "Wing muzzles share the authored vertical hardpoint before their same-tick projectile travel");
        NormalLevelController banking = fresh();
        advance(banking, .5f, -1, 0, false);
        require(normalShots(banking) == 0 && !banking.isNormalWeaponFiring(), "Horizontal banking suppresses normal automatic fire");
        banking.update(1f / 60, 0, 0, false);
        require(normalShots(banking) == 2, "Releasing horizontal movement resumes one normal volley without a burst");
        NormalLevelController diagonalBanking = fresh(); diagonalBanking.update(1f / 60, 1, 1, false);
        require(normalShots(diagonalBanking) == 0, "Diagonal horizontal movement also suppresses normal fire");
        NormalLevelController bankAbility = fresh(); bankAbility.update(1f / 60, 1, 0, true);
        require(normalShots(bankAbility) == 0 && bankAbility.projectiles.stream().filter(p -> p.ability).count() == 64,
            "Horizontal banking suppresses only normal fire, not Barrage");
        advance(fire, .5f, 0, 0, false);
        require(!fire.projectiles.isEmpty(), "Automatic fire requires no shoot input");
        for (NormalProjectile p : fire.projectiles) { near(p.vx, 0, 0, "No sideways normal shot"); require(p.vy > 0 && !p.hostile, "Upward fire while moving left"); }
        float elapsed = fire.elapsed; fire.update(Float.NaN, 0, 0, false); near(fire.elapsed, elapsed, 0, "Reject invalid delta");
        NormalEnemy defeatedScout = combatTarget(fire, 900, 700, NormalEnemy.Kind.SCOUT);
        defeatedScout.hp = 0; int scoutEvents = fire.scoutDeathEvents; fire.update(1f / 120f, 0, 0, false);
        require(fire.scoutDeathEvents == scoutEvents + 1 && !fire.enemies.contains(defeatedScout),
            "One real Normal Scout removal emits exactly one Scout-death audio event");
        NormalEnemy defeatedGunner = combatTarget(fire, 960, 700, NormalEnemy.Kind.GUNNER);
        defeatedGunner.hp = 0; int gunnerEvents = fire.gunnerDeathEvents; fire.update(1f / 120f, 0, 0, false);
        require(fire.gunnerDeathEvents == gunnerEvents + 1 && !fire.enemies.contains(defeatedGunner),
            "One real Normal Gunner removal emits exactly one Gunner-death audio event");
        NormalEnemy defeatedTank = combatTarget(fire, 1020, 700, NormalEnemy.Kind.TANK);
        defeatedTank.hp = 0; int tankEvents = fire.tankDeathEvents; fire.update(1f / 120f, 0, 0, false);
        require(fire.tankDeathEvents == tankEvents + 1 && !fire.enemies.contains(defeatedTank),
            "One real Normal Tank removal emits exactly one Tank-death audio event");
    }
    private static void normalManualFire() {
        NormalLevelController manual = fresh();
        manual.update(.4f, 0, 0, false, false);
        require(manual.projectiles.stream().noneMatch(p -> !p.hostile),
            "Normal emits no player rounds while Auto Fire is off and Shoot is not held");
        manual.update(.4f, 0, 0, true, false);
        require(manual.projectiles.stream().anyMatch(p -> !p.hostile),
            "Normal's configured Shoot input fires forward while Auto Fire is off");
    }
    private static void trainingPresentationContract() {
        NormalCharacter selectedNormalCharacter = NormalCharacter.CRIMSON;
        require(TrainingCharacterPolicy.resolveForTraining(selectedNormalCharacter) == NormalCharacter.DEFAULT
                && TutorialBattleScreen.trainingCharacter() == NormalCharacter.DEFAULT,
            "Training permanently resolves DEFAULT even when Normal roster selects CRIMSON");
        require(selectedNormalCharacter == NormalCharacter.CRIMSON,
            "Training character resolution is pure and cannot overwrite the Normal roster selection");
        require(TrainingVisualArt.TRAINING_CHARACTER == NormalCharacter.DEFAULT
                && TrainingVisualArt.DEFAULT_IDLE_PATH.equals(NormalCharacterArt.forCharacter(NormalCharacter.DEFAULT).idlePath)
                && TrainingVisualArt.DEFAULT_SHOOT_PATH.equals(NormalCharacterArt.forCharacter(NormalCharacter.DEFAULT).shootPath),
            "Training resolves the exact shared DEFAULT idle and shoot asset contract, never CRIMSON art");
        require(TrainingVisualArt.GAMEPLAY_BACKGROUND_PATH.equals(NormalLevelDefinition.level1().background),
            "Training resolves the same current gameplay background path as Normal Level 1");
        require(NormalLevelController.DEFAULT_SINGLE_PROJECTILE_BASE_DAMAGE == 8f
                && NormalLevelController.DEFAULT_PROJECTILE_SPEED == 920f,
            "Training presentation changes do not alter the shared DEFAULT projectile tuning contract");
        require(!NormalCharacter.DEFAULT.usesMissileStorm()
                && TutorialBattleScreen.trainingCharacter() == NormalCharacter.DEFAULT,
            "Training remains permanently DEFAULT/Pixel-only");
    }
    private static void crimsonRockets() {
        NormalLevelController noTarget = fresh(NormalCharacter.CRIMSON);
        advance(noTarget, .5f, 0, 0, false);
        require(rocketShots(noTarget) == 0, "CRIMSON does not launch targetless rockets or store a volley");

        NormalEnemy target = combatTarget(noTarget, 1180, 620, NormalEnemy.Kind.SCOUT);
        NormalProjectile unlaunched = NormalProjectile.crimsonRocket(noTarget.x, noTarget.y, target);
        near(unlaunched.speed, NormalLevelController.CRIMSON_ROCKET_INITIAL_SPEED, .001f,
            "Rocket begins at its authored launch speed");
        near(unlaunched.headingRadians, (float)Math.PI / 2f, .001f, "Rocket begins pointed forward/upward");
        noTarget.update(1f / 120, 0, 0, false);
        require(rocketShots(noTarget) == NormalLevelController.CRIMSON_ROCKETS_PER_VOLLEY,
            "CRIMSON launches exactly two rockets after finding a valid target");
        require(noTarget.isCrimsonMuzzleFlashActive() && noTarget.isCrimsonRocketVolleyLaunching()
                && noTarget.isNormalWeaponFiring(),
            "Rocket launch exclusively activates the short muzzle-flash presentation signal");
        require(noTarget.missileLaunchEvents == 1,
            "One real CRIMSON twin-volley emits exactly one shared missile-launch audio event");
        NormalLevelController flashExpiry = fresh(NormalCharacter.CRIMSON);
        combatTarget(flashExpiry, 800, 620, NormalEnemy.Kind.TANK);
        flashExpiry.update(1f / 120, 0, 0, false);
        require(flashExpiry.isCrimsonMuzzleFlashActive(), "Fresh CRIMSON volley enables its flash timer");
        flashExpiry.update(.12f, 0, 0, false);
        require(!flashExpiry.isCrimsonMuzzleFlashActive() && flashExpiry.crimsonRocketVolleys == 1,
            "Muzzle flash expires independently without changing the two-second rocket cadence");
        NormalProjectile left = noTarget.projectiles.stream().filter(NormalProjectile::crimsonRocket).findFirst().get();
        NormalProjectile right = noTarget.projectiles.stream().filter(NormalProjectile::crimsonRocket).skip(1).findFirst().get();
        require(left.damage == 4 * NormalLevelController.DEFAULT_SINGLE_PROJECTILE_BASE_DAMAGE &&
                right.damage == NormalLevelController.CRIMSON_ROCKET_DAMAGE,
            "Each rocket uses exactly four times one DEFAULT bullet's base damage");
        near(left.launchX, noTarget.x + NormalLevelController.CRIMSON_LEFT_LAUNCHER_X_OFFSET, 0,
            "Left rocket launches from CRIMSON's left hardpoint");
        near(right.launchX, noTarget.x + NormalLevelController.CRIMSON_RIGHT_LAUNCHER_X_OFFSET, 0,
            "Right rocket launches from CRIMSON's right hardpoint");
        near(left.launchY, noTarget.y + NormalLevelController.CRIMSON_LAUNCHER_Y_OFFSET, 0,
            "Rockets share CRIMSON's authored vertical launcher offset");
        require(left.target == target && right.target == target, "Both rockets acquire the nearest valid front target");
        require(left.speed > NormalLevelController.CRIMSON_ROCKET_INITIAL_SPEED,
            "Rocket accelerates during its short forward launch phase");
        float startingAngle = left.headingRadians;
        noTarget.update(.1f, 0, 0, false);
        near(left.headingRadians, startingAngle, .001f, "Guidance delay keeps the launch heading forward before homing");
        require(left.speed > NormalLevelController.CRIMSON_ROCKET_INITIAL_SPEED,
            "Rocket acceleration continues during launch delay");
        noTarget.update(.1f, 0, 0, false);
        float turn = Math.abs(angleDelta(left.headingRadians, startingAngle));
        require(turn > 0 && turn <= Math.toRadians(NormalLevelController.CRIMSON_ROCKET_TURN_RATE_DEGREES) * .1f + .01f,
            "Rocket homes gradually within its bounded turn rate after launch delay");
        near((float)Math.atan2(left.vy, left.vx), left.headingRadians, .001f,
            "Rocket velocity direction always follows its physical heading");
        near(left.renderRotationDegrees(), (float)Math.toDegrees(left.headingRadians) - 90f, .001f,
            "Rocket render rotation is derived from the same physical heading");
        require(left.x > left.launchX, "Moving target produces a curved pursuit instead of sideways translation");
        require(noTarget.rocketSmoke.size() > 0 && noTarget.rocketSmoke.size() <= NormalLevelController.MAX_CRIMSON_ROCKET_SMOKE,
            "Rocket smoke is bounded presentation-only state");

        NormalEnemy replacement = combatTarget(noTarget, 600, 620, NormalEnemy.Kind.SCOUT);
        target.hp = 0;
        noTarget.update(1f / 60, 0, 0, false);
        require(left.target == replacement, "Rocket retargets after its target dies");
        replacement.hp = 0;
        noTarget.update(1f / 60, 0, 0, false);
        require(left.target == null && noTarget.state == NormalLevelController.State.PLAYING,
            "Rocket continues safely without a replacement target");

        NormalLevelController banking = fresh(NormalCharacter.CRIMSON);
        combatTarget(banking, 800, 620, NormalEnemy.Kind.TANK);
        advance(banking, .5f, -1, 0, false);
        require(banking.crimsonRocketVolleys == 1, "CRIMSON moving left fires its real first rocket volley");
        advance(banking, 1.25f, 1, 0, false);
        require(banking.crimsonRocketVolleys == 1, "CRIMSON moving right continues cooldown without a premature volley");
        advance(banking, .3f, 1, 1, false);
        require(banking.crimsonRocketVolleys == 2, "CRIMSON moving diagonally fires exactly one next volley at 2 seconds");
        banking.update(1f / 120, 0, 0, false);
        require(banking.crimsonRocketVolleys == 2, "Stopping CRIMSON movement does not trigger a duplicate stored volley");

        NormalLevelController bankFlash = fresh(NormalCharacter.CRIMSON);
        combatTarget(bankFlash, 800, 620, NormalEnemy.Kind.TANK);
        bankFlash.update(1f / 120, -1, 0, false);
        require(bankFlash.isCrimsonMuzzleFlashActive() && bankFlash.crimsonRocketVolleys == 1,
            "CRIMSON banking may overlay a muzzle flash on a real rocket volley");

        NormalLevelController cadence = fresh(NormalCharacter.CRIMSON);
        combatTarget(cadence, 800, 620, NormalEnemy.Kind.TANK);
        cadence.update(1f / 120, 0, 0, false);
        advance(cadence, 1.75f, 0, 0, false);
        require(cadence.crimsonRocketVolleys == 1, "CRIMSON waits through its 2.0 second rocket interval");
        advance(cadence, .3f, 0, 0, false);
        require(cadence.crimsonRocketVolleys == 2, "CRIMSON fires the next rocket volley at its authored cadence");

        NormalLevelController bossTargeting = fresh(NormalCharacter.CRIMSON);
        NormalEnemy boss = new NormalEnemy(new NormalWave.Spawn(0, 800, 0, NormalEnemy.Kind.BOSS, NormalEnemy.Path.HOLD), bossTargeting.level.bossHealth);
        boss.age = (boss.entryY - 705) / 125f + .1f; boss.update(0); bossTargeting.enemies.add(boss);
        bossTargeting.update(1f / 120, 0, 0, false);
        require(rocketShots(bossTargeting) == 2 && bossTargeting.projectiles.stream().filter(NormalProjectile::crimsonRocket).allMatch(p -> p.target == boss),
            "Boss is a valid CRIMSON rocket target");

        NormalLevelController stale = fresh(NormalCharacter.CRIMSON);
        NormalProjectile rocket = NormalProjectile.crimsonRocket(stale.x, stale.y, null); stale.projectiles.add(rocket);
        advance(stale, 1.1f, 0, 0, false);
        near(rocket.speed, NormalLevelController.CRIMSON_ROCKET_MAX_SPEED, .001f,
            "Rocket acceleration clamps at its authored maximum speed");
        advance(stale, 5f, 0, 0, false);
        require(!stale.projectiles.contains(rocket), "Rocket lifetime and bounds remove stale targetless rockets");
    }
    private static void missileStorm() {
        require(NormalCharacter.CRIMSON.abilityName().equals("MISSILE STORM")
                && NormalCharacter.CRIMSON.usesMissileStorm(),
            "Normal character ability selection gives only CRIMSON Missile Storm");
        NormalLevelController noTarget = fresh(NormalCharacter.CRIMSON);
        noTarget.update(1f / 120, 0, 0, true);
        require(noTarget.abilityCooldown == 0 && noTarget.projectiles.stream().noneMatch(NormalProjectile::crimsonAbilityRocket),
            "Missile Storm keeps its cooldown ready when no valid enemy exists");

        NormalLevelController storm = fresh(NormalCharacter.CRIMSON);
        NormalEnemy left = combatTarget(storm, 520, 700, NormalEnemy.Kind.TANK);
        NormalEnemy middle = combatTarget(storm, 800, 720, NormalEnemy.Kind.TANK);
        NormalEnemy right = combatTarget(storm, 1080, 700, NormalEnemy.Kind.TANK);
        storm.update(1f / 120, 0, 0, true);
        storm.update(1f / 120, 0, 0, false);
        advance(storm, .94f, 0, 0, false);
        java.util.List<NormalProjectile> rockets = storm.projectiles.stream().filter(NormalProjectile::crimsonAbilityRocket)
            .collect(java.util.stream.Collectors.toList());
        require(rockets.size() == NormalLevelController.CRIMSON_MISSILE_STORM_ROCKET_COUNT
                && storm.missileStormRocketsLaunched == NormalLevelController.CRIMSON_MISSILE_STORM_ROCKET_COUNT,
            "Missile Storm schedules and launches exactly eight distinct ability rockets");
        require(storm.missileLaunchEvents == NormalLevelController.CRIMSON_MISSILE_STORM_ROCKET_COUNT + 1,
            "Missile Storm emits one audio event per ability rocket plus the independent normal twin-volley event");
        require(storm.abilityCooldown > 16f && storm.abilityCooldown <= NormalLevelController.ABILITY_INTERVAL,
            "A valid Missile Storm activation consumes the existing 18-second cooldown once");
        for (int i = 0; i < rockets.size(); i++) {
            NormalProjectile rocket = rockets.get(i);
            near(rocket.damage, NormalLevelController.CRIMSON_MISSILE_STORM_DAMAGE, .001f,
                "Every Missile Storm rocket uses the centralized ability damage value");
            near(rocket.launchX, storm.x + (i % 2 == 0 ? NormalLevelController.CRIMSON_LEFT_LAUNCHER_X_OFFSET
                : NormalLevelController.CRIMSON_RIGHT_LAUNCHER_X_OFFSET), .001f,
                "Missile Storm alternates its shared CRIMSON launcher hardpoints");
            require(rocket.type == NormalProjectile.Type.CRIMSON_ABILITY_ROCKET && rocket.ability,
                "Ability rockets remain explicit CRIMSON ability projectiles instead of normal volley rockets");
        }
        for (NormalProjectile rocket : rockets)
            require(rocket.target == middle, "Every Missile Storm launch prioritizes the nearest living target");
        NormalEnemy replacement = combatTarget(storm, 1320, 700, NormalEnemy.Kind.TANK);
        middle.hp = 0;
        storm.update(1f / 60, 0, 0, false);
        require(rockets.get(0).target != null && rockets.get(0).target != middle
                && (rockets.get(0).target == replacement || rockets.get(0).target == left || rockets.get(0).target == right),
            "Missile Storm rockets retain the shared CRIMSON retargeting behavior after a target dies");
        require(storm.projectiles.stream().filter(p -> p.type == NormalProjectile.Type.CRIMSON_ROCKET).count()
                == NormalLevelController.CRIMSON_ROCKETS_PER_VOLLEY,
            "Missile Storm does not change the ordinary CRIMSON twin-rocket volley");
    }
    private static NormalEnemy combatTarget(NormalLevelController controller, float x, float y, NormalEnemy.Kind kind) {
        NormalWave.Spawn spawn = new NormalWave.Spawn(0, x, 0, kind, NormalEnemy.Path.ASSAULT,
            x, y, 150, 20, 60, 0, 1, NormalEnemy.AssaultMotion.STRAFE);
        NormalEnemy enemy = new NormalEnemy(spawn, controller.level.bossHealth);
        enemy.age = (enemy.entryY - y) / 150f; enemy.update(0); enemy.fireCooldown = 999;
        controller.enemies.add(enemy); return enemy;
    }
    private static void combatPresentation() {
        NormalLevelController controller = fresh();
        NormalEnemy target = combatTarget(controller, 800, 620, NormalEnemy.Kind.SCOUT);
        require(target.displayedHealth() == Math.round(target.maxHp) && target.healthFraction() == 1f,
            "Enemy health presentation starts at current/max and a full bar");
        controller.projectiles.add(new NormalProjectile(target.x, target.y, 0, 0, 8, false, false));
        controller.update(1f / 60, 0, 0, false);
        require(target.hp == target.maxHp - 8 && target.displayedHealth() == Math.round(target.maxHp - 8)
                && target.healthFraction() > 0 && target.healthFraction() < 1,
            "Enemy health presentation updates immediately after real damage");
        require(controller.damageNumbers.size() == 1 && controller.damageNumbers.get(0).damage == 8,
            "One normal damage event creates one actual-damage combat label");
        float beforeRise = controller.damageNumbers.get(0).y;
        controller.update(.1f, 0, 0, false);
        require(controller.damageNumbers.get(0).y > beforeRise && controller.damageNumbers.get(0).alpha() < 1,
            "Damage label rises and fades over its named lifetime");
        target.hp = 5;
        controller.projectiles.add(new NormalProjectile(target.x, target.y, 0, 0, 8, false, false));
        controller.update(1f / 60, 0, 0, false);
        require(controller.damageNumbers.get(controller.damageNumbers.size() - 1).damage == 5,
            "Combat label is clamped to actual remaining health, not nominal weapon damage");
        require(target.hp <= 0 && target.displayedHealth() == 0 && target.healthFraction() == 0,
            "Defeated enemy health display reaches zero before removal");
        require(!controller.enemies.contains(target), "Dead enemy is removed so it cannot retain a world health display");
        advance(controller, NormalLevelController.DAMAGE_NUMBER_LIFETIME + .1f, 0, 0, false);
        require(controller.damageNumbers.isEmpty(), "Expired combat labels are removed from bounded presentation state");
        require(NormalLevelController.CRIMSON_ROCKET_DAMAGE_MULTIPLIER == 4f
                && NormalLevelController.CRIMSON_ROCKET_DAMAGE == 4 * NormalLevelController.DEFAULT_SINGLE_PROJECTILE_BASE_DAMAGE,
            "CRIMSON rocket damage is derived as four times the unchanged DEFAULT bullet base");
        NormalLevelController crimsonHit = fresh();
        NormalEnemy tank = combatTarget(crimsonHit, 800, 620, NormalEnemy.Kind.TANK);
        crimsonHit.projectiles.add(NormalProjectile.crimsonRocket(tank.x, tank.y, tank));
        crimsonHit.update(1f / 60, 0, 0, false);
        require(tank.hp == tank.maxHp
                && tank.tankShield.hp == tank.tankShield.maxHp - NormalLevelController.CRIMSON_ROCKET_DAMAGE
                && crimsonHit.damageNumbers.get(0).damage == NormalLevelController.CRIMSON_ROCKET_DAMAGE,
            "A CRIMSON rocket applies 32 damage to Tank shield and displays it without damaging the hull");
    }
    private static float angleDelta(float current, float previous) {
        float delta = current - previous;
        while (delta > Math.PI) delta -= (float)Math.PI * 2f;
        while (delta < -Math.PI) delta += (float)Math.PI * 2f;
        return delta;
    }
    private static void authoredLevel() {
        NormalLevelDefinition level = NormalLevelDefinition.level1();
        int[] counts = {3, 5, 5, 5, 7}; Set<NormalEnemy.Path> paths = new HashSet<>();
        require(level.waves.size() == 5, "Exactly five authored waves");
        for (int i = 0; i < counts.length; i++) {
            require(level.waves.get(i).spawns.size() == counts[i], "Wave count " + (i + 1));
            for (NormalWave.Spawn spawn : level.waves.get(i).spawns) {
                NormalEnemy enemy = new NormalEnemy(spawn, level.bossHealth);
                require(enemy.y - enemy.size / 2 > NormalLevelController.HEIGHT, "Whole enemy starts above top");
                paths.add(enemy.path);
            }
        }
        require(paths.size() == 1 && paths.contains(NormalEnemy.Path.ASSAULT), "All Level 1 wave enemies use defense-compatible assault movement");
        for (NormalWave wave : level.waves) for (NormalWave.Spawn spawn : wave.spawns)
            require(spawn.path == NormalEnemy.Path.ASSAULT, "Level 1 does not retain fly-through paths");
        NormalWave v = level.waves.get(1);
        for (NormalWave.Spawn spawn : v.spawns) require(spawn.path == NormalEnemy.Path.ASSAULT, "Wave 2 keeps its V as assault scouts");
        require(v.spawns.get(0).topOffset < v.spawns.get(1).topOffset && v.spawns.get(1).topOffset < v.spawns.get(3).topOffset, "V has depth, not a flat row");
        near(v.spawns.get(1).x + v.spawns.get(2).x, 1600, 0, "Symmetric inner V");
        require(v.spawns.get(0).combatY < v.spawns.get(1).combatY && v.spawns.get(1).combatY < v.spawns.get(3).combatY,
            "V combat positions preserve the leading center and raised wings");
    }
    private static void assaultAndDefenseLine() {
        NormalLevelDefinition level = NormalLevelDefinition.level1();
        NormalEnemy first = new NormalEnemy(level.waves.get(0).spawns.get(0), level.bossHealth);
        float entryTime = (first.entryY - first.combatY) / NormalEnemy.ASSAULT_ENTRY_SPEED;
        first.update(entryTime * .5f);
        require(first.assaultState == NormalEnemy.AssaultState.ENTRY && first.y > first.combatY, "Wave 1 scout enters from above");
        first.update(entryTime * .5f + .01f);
        require(first.assaultState == NormalEnemy.AssaultState.COMBAT, "Wave 1 scout establishes a combat position");
        near(first.y, first.combatY, .01f, "Wave 1 scout stops at authored combat Y");
        float heldX = first.x; first.update(1f);
        require(first.assaultState == NormalEnemy.AssaultState.COMBAT && Math.abs(first.x - heldX) > .1f, "Combat state makes a small horizontal move");
        require(first.canShoot(), "Wave 1 scout can fire while holding its combat position");
        first.update(NormalEnemy.ASSAULT_HOLD_TIME);
        require(first.assaultState == NormalEnemy.AssaultState.ADVANCE && first.y < first.combatY, "Assault eventually advances instead of flying through");
        float advancingY = first.y; first.update(1f);
        near(first.y, advancingY - NormalEnemy.ASSAULT_ADVANCE_SPEED, .01f, "Assault advances at the authored defense speed");

        NormalEnemy vLead = new NormalEnemy(level.waves.get(1).spawns.get(0), level.bossHealth);
        float vEntryTime = (vLead.entryY - vLead.combatY) / NormalEnemy.ASSAULT_ENTRY_SPEED;
        vLead.update(vEntryTime + .01f);
        require(vLead.assaultState == NormalEnemy.AssaultState.COMBAT && vLead.canShoot(), "Wave 2 lead pauses and attacks in the combat area");

        NormalLevelController progression = fresh(); progression.x = 40; progression.invulnerable = 1000;
        advance(progression, 3f, 0, 0, false); // Initial inter-wave delay, then all staggered Wave 1 scouts.
        require(progression.enemies.size() == 3, "Wave 1 has all authored scouts before progression");
        for (NormalEnemy enemy : progression.enemies) enemy.hp = 0;
        progression.update(1f / 60, 0, 0, false);
        advance(progression, 2f, 0, 0, false);
        require(progression.waveNumber() == 2, "Defeating Wave 1 permits Wave 2 after the existing delay");

        NormalLevelController defense = fresh(); defense.x = 40; defense.y = 40;
        NormalEnemy breach = new NormalEnemy(level.waves.get(0).spawns.get(0), level.bossHealth);
        breach.hp = 100000;
        defense.enemies.add(breach);
        advance(defense, 30f, 0, 0, false);
        require(defense.state == NormalLevelController.State.LOST, "ASSAULT crossing the defense line loses the level");
        require(defense.lossReason == NormalLevelController.LossReason.DEFENSE_BREACHED && defense.hp == defense.maxHp && defense.invulnerable == 0,
            "Defense breach leaves the intact player unhurt and non-invulnerable");
        require(defense.enemies.contains(breach) && defense.escaped == 0, "Defense breach happens before escaped cleanup");
        NormalEnemy boss = new NormalEnemy(new NormalWave.Spawn(0, 800, 0, NormalEnemy.Kind.BOSS, NormalEnemy.Path.HOLD), level.bossHealth);
        boss.y = 1;
        require(!boss.breachedDefenseLine(), "Boss is excluded from defense-line failure");
    }
    private static void laterWaveAssaultProfiles() {
        NormalLevelDefinition level = NormalLevelDefinition.level1();
        NormalWave crossfire = level.waves.get(2);
        NormalEnemy leftGunner = atCombat(crossfire.spawns.get(0), level);
        require(leftGunner.kind == NormalEnemy.Kind.GUNNER && leftGunner.combatY == 680 && leftGunner.assaultHoldDuration == 7.5f,
            "Wave 3 Gunner establishes the authored upper combat profile");
        float gunnerY = leftGunner.y; leftGunner.update(1f);
        near(leftGunner.y, gunnerY, .01f, "Wave 3 Gunner no longer exits downward during combat");
        leftGunner.update(leftGunner.assaultHoldDuration);
        require(leftGunner.assaultState == NormalEnemy.AssaultState.ADVANCE, "Wave 3 Gunner advances only after its hold");
        float gunnerAdvanceY = leftGunner.y; leftGunner.update(1f);
        near(leftGunner.y, gunnerAdvanceY - 60, .01f, "Wave 3 Gunner uses the readable 60px advance");

        NormalEnemy diagonalScout = atCombat(crossfire.spawns.get(2), level);
        require(diagonalScout.combatX != diagonalScout.entryX && diagonalScout.y == 630 && diagonalScout.canShoot(),
            "Wave 3 diagonal Scout enters a combat destination instead of rushing the defense line");
        diagonalScout.update(3f);
        require(diagonalScout.assaultState == NormalEnemy.AssaultState.COMBAT && diagonalScout.y == diagonalScout.combatY,
            "Wave 3 diagonal Scout remains in combat before advancing");
        NormalEnemy sweepScout = atCombat(crossfire.spawns.get(4), level);
        require(sweepScout.assaultMotion == NormalEnemy.AssaultMotion.SWEEP && sweepScout.y == 595,
            "Wave 3 sweep Scout stays in its combat region first");

        NormalWave armored = level.waves.get(3);
        NormalEnemy tank = atCombat(armored.spawns.get(0), level);
        require(tank.kind == NormalEnemy.Kind.TANK && tank.combatY == 710 && tank.assaultEntrySpeed == 125 && tank.assaultAdvanceSpeed == 50,
            "Wave 4 Tank establishes a durable slow-pressure combat position");
        for (int i = 1; i < armored.spawns.size(); i++) {
            NormalEnemy escort = atCombat(armored.spawns.get(i), level);
            require(escort.assaultState == NormalEnemy.AssaultState.COMBAT && escort.y >= 585 && escort.y <= 645,
                "Wave 4 escort remains in the combat area before advancing");
        }

        NormalWave finalAssault = level.waves.get(4);
        NormalEnemy finalTank = finalAssaultEnemy(finalAssault.spawns.get(0), level);
        NormalEnemy finalGunner = finalAssaultEnemy(finalAssault.spawns.get(1), level);
        NormalEnemy finalScout = finalAssaultEnemy(finalAssault.spawns.get(3), level);
        require(finalTank.combatY == 730 && finalGunner.combatY == 680 && finalScout.combatY <= 620,
            "Wave 5 preserves Tank, Gunner, Scout vertical layers");
        require(finalScout.assaultHoldDuration < finalGunner.assaultHoldDuration && finalGunner.assaultHoldDuration < finalTank.assaultHoldDuration,
            "Wave 5 Scouts advance before Gunners and Tank by authored hold timing");
        for (NormalWave.Spawn spawn : concat(crossfire, armored, finalAssault)) {
            NormalEnemy enemy = atCombat(spawn, level);
            enemy.update(Math.min(1f, enemy.assaultHoldDuration * .5f));
            require(enemy.x - enemy.size / 2 >= 20 && enemy.x + enemy.size / 2 <= NormalLevelController.WIDTH - 20,
                "Combat horizontal movement remains inside the safe region");
            require(!enemy.escaped(), "Combat enemies do not automatically side/bottom escape");
        }
    }
    private static NormalEnemy atCombat(NormalWave.Spawn spawn, NormalLevelDefinition level) {
        NormalEnemy enemy = new NormalEnemy(spawn, level.bossHealth);
        float entryTime = (enemy.entryY - enemy.combatY) / enemy.assaultEntrySpeed;
        enemy.update(entryTime + .01f);
        return enemy;
    }
    private static NormalEnemy finalAssaultEnemy(NormalWave.Spawn spawn, NormalLevelDefinition level) { return new NormalEnemy(spawn, level.bossHealth); }
    private static java.util.List<NormalWave.Spawn> concat(NormalWave... waves) {
        java.util.List<NormalWave.Spawn> all = new java.util.ArrayList<>();
        for (NormalWave wave : waves) all.addAll(wave.spawns);
        return all;
    }
    private static void waveClearSpawnsBoss() {
        NormalLevelController c = fresh(); c.x = 40; c.invulnerable = 1000;
        for (int frame = 0; frame < 240 * 60 && !c.isBossWarningPending(); frame++) {
            c.update(1f / 60, 0, 0, false);
            for (NormalEnemy enemy : c.enemies) if (enemy.kind != NormalEnemy.Kind.BOSS) enemy.hp = 0;
        }
        require(c.isBossWarningPending() && c.boss() == null && c.state == NormalLevelController.State.PLAYING,
            "Defeating every authored wave enemy begins a frozen Boss warning before the Boss exists");
        float waitingX = c.x; advance(c, 2, 1, 0, false);
        require(c.boss() == null && c.x > waitingX,
            "Warning handoff holds Boss creation while keeping Normal player movement responsive");
        c.beginBossEncounter();
        require(c.boss() != null && c.isBossEncounter(), "Warning completion releases the Normal Boss encounter");
    }
    private static NormalLevelController bossEncounter() {
        NormalLevelController c = fresh(); c.x = 40; c.invulnerable = 1000;
        c.enemies.add(new NormalEnemy(new NormalWave.Spawn(0, 800, 0, NormalEnemy.Kind.BOSS, NormalEnemy.Path.HOLD), c.level.bossHealth));
        require(c.boss() != null, "Boss encounter can be isolated from authored defense waves"); return c;
    }
    private static void bossAndCompletion() {
        NormalLevelController c = bossEncounter(); NormalEnemy boss = c.boss();
        float minX = 1600, maxX = 0;
        advance(c, 3.5f, 0, 0, false);
        require(boss.maxHp == c.level.bossHealth && boss.bossPhase == 1,
            "Normal Boss retains its authored health total and begins in Roguelike-style phase one");
        for (int i = 0; i < 120; i++) { c.update(1f / 60, 0, 0, false); minX = Math.min(minX, boss.x); maxX = Math.max(maxX, boss.x); }
        require(boss.y >= 680 && boss.y <= 730 && maxX - minX > 200, "Boss remains in its authored upper-screen sweep");
        hitBoss(c, boss, boss.maxHp);
        near(boss.hp, boss.maxHp * .75f, 0, "First Normal Boss threshold stops at 75 percent health");
        require(boss.bossPhase == 2 && boss.bossGateActive, "75 percent health starts phase two instead of an age-based pattern swap");
        advance(c, 1.05f, 0, 0, false);
        require(c.bossTargetLockAttack.active && c.bossTargetLockAttack.tracking,
            "Phase-two threshold starts the exclusive target-lock attack before old patterns");
        advance(c, 2.86f, 0, 0, false);
        require(boss.bossAttack == NormalEnemy.BossAttack.WING_SALVO,
            "Phase-two target-lock barrage restores the original wing-salvo signature attack");
        advance(c, .35f, 0, 0, false);
        require(!boss.bossGateActive, "Completed wing-salvo releases the phase-two health gate");
        hitBoss(c, boss, boss.maxHp);
        near(boss.hp, boss.maxHp * .50f, 0, "Second Normal Boss threshold stops at 50 percent health");
        require(boss.bossPhase == 3 && boss.bossGateActive, "50 percent health starts phase three");
        advance(c, 1.05f, 0, 0, false);
        require(c.bossTargetLockAttack.active && c.bossTargetLockAttack.tracking,
            "Phase-three threshold repeats the exclusive target-lock attack");
        advance(c, 2.86f, 0, 0, false);
        require(boss.bossAttack == NormalEnemy.BossAttack.SPIRAL,
            "Phase-three target-lock barrage restores the original spiral signature attack");
        advance(c, 1.3f, 0, 0, false);
        hitBoss(c, boss, boss.maxHp);
        near(boss.hp, boss.maxHp * .25f, 0, "Third Normal Boss threshold stops at 25 percent health");
        require(boss.bossPhase == 4 && boss.bossGateActive, "25 percent health starts the final combo phase");
        require(c.bossTargetLockAttack.active || boss.bossTransitionTimer > 0f,
            "Final threshold schedules the same exclusive target-lock attack");
        advance(c, 5.2f, 0, 0, false);
        require(!boss.bossGateActive, "Final-phase signature attack releases its temporary health gate");
        // Defeat using real projectile collision, not a forced state transition.
        hitBoss(c, boss, boss.hp + 1);
        require(c.state == NormalLevelController.State.COMPLETE && c.boss() == null, "Boss damage triggers completion");
        require(c.projectiles.isEmpty(), "Completion clears combat projectiles");
        float time = c.elapsed, x = c.x; advance(c, 10, 1, 1, true);
        near(c.elapsed, time, 0, "Completion freezes simulation and background clock"); near(c.x, x, 0, "Completion freezes player");
    }
    private static void pauseAndAbility() {
        NormalLevelController c = fresh(); c.y = 450;
        require(c.projectiles.isEmpty() && c.abilityCooldown == 0, "Fresh ability ready without emitting");
        c.update(1f / 60, 0, 0, true);
        require(c.projectiles.stream().filter(p -> p.ability).count() == 64, "First radial ring casts once");
        float time = c.elapsed, cooldown = c.abilityCooldown; int shots = c.projectiles.size();
        c.togglePause(); advance(c, 4, 1, 1, true);
        near(c.elapsed, time, 0, "Pause freezes time"); near(c.abilityCooldown, cooldown, 0, "Pause freezes cooldown"); require(c.projectiles.size() == shots, "Pause freezes combat");
        c.togglePause(); advance(c, .4f, 0, 0, false);
        require(c.projectiles.stream().filter(p -> p.ability).count() > 64, "Remaining staggered rings resume");
        advance(c, 1, 0, 0, true); require(c.abilityCooldown > 16, "Cooldown rejects repeat cast");
        NormalLevelController restart = fresh(); require(restart.hp == 5 && restart.kills == 0 && restart.waveNumber() == 0 && restart.abilityCooldown == 0, "Restart has clean independent state");
    }
    private static void healthAndDefeat() {
        NormalLevelController c = fresh(); c.hp = 3;
        c.debugSpawnPickup(PickupType.HEART, c.x, c.y); c.update(1f / 60, 0, 0, false);
        require(c.hp == 4 && c.pickups.isEmpty(), "Heart restores one health");
        c.hp = 5; c.debugSpawnPickup(PickupType.HEART, c.x, c.y); c.update(1f / 60, 0, 0, false);
        require(c.hp == 5 && c.pickups.isEmpty(), "Full-health Heart is consumed without overhealing");
        c.hp = 1; c.projectiles.add(new NormalProjectile(c.x, c.y, 0, 0, 1, true, false)); c.update(1f / 60, 0, 0, false);
        require(c.state == NormalLevelController.State.LOST && c.lossReason == NormalLevelController.LossReason.PLAYER_DESTROYED,
            "Lethal projectile enters player-destroyed defeat");
        float time = c.elapsed; advance(c, 3, 1, 0, true); near(c.elapsed, time, 0, "Defeat freezes simulation");
    }
    private static void near(float actual, float expected, float epsilon, String message) { require(Math.abs(actual - expected) <= epsilon, message + ": " + actual + " vs " + expected); }
    private static int normalShots(NormalLevelController c) {
        int count = 0; for (NormalProjectile p : c.projectiles) if (!p.hostile && !p.ability) count++; return count;
    }
    private static int rocketShots(NormalLevelController c) {
        int count = 0; for (NormalProjectile p : c.projectiles) if (p.crimsonRocket()) count++; return count;
    }
    private static void hitBoss(NormalLevelController c, NormalEnemy boss, float damage) {
        c.projectiles.add(new NormalProjectile(boss.x, boss.y, 0, 0, damage, false, false));
        c.update(1f / 60, 0, 0, false);
    }
    private static void require(boolean ok, String message) { checks++; if (!ok) throw new AssertionError(message); }
}
