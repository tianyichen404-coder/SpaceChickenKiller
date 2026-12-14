package com.spacechickenkiller.game;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/** Graphics-free, deterministic Normal simulation. It never reads RogueRun or PlayerProgress. */
public final class NormalLevelController implements PickupEffectTarget {
    public static final float WIDTH = 1600, HEIGHT = 900, PLAYER_SIZE = 80, PLAYER_RADIUS = 18;
    public static final float DEFAULT_NORMAL_FIRE_INTERVAL = .18f;
    public static final float DEFAULT_SINGLE_PROJECTILE_BASE_DAMAGE = 8f;
    public static final float DEFAULT_PROJECTILE_SPEED = 920f;
    public static final int CRIMSON_ROCKETS_PER_VOLLEY = 2;
    public static final float CRIMSON_ROCKET_FIRE_INTERVAL = 2.0f;
    /** One rocket is intentionally four times a single DEFAULT bullet; the twin volley remains two rockets. */
    public static final float CRIMSON_ROCKET_DAMAGE_MULTIPLIER = 4f;
    public static final float CRIMSON_ROCKET_DAMAGE = CRIMSON_ROCKET_DAMAGE_MULTIPLIER * DEFAULT_SINGLE_PROJECTILE_BASE_DAMAGE;
    /** Ability rockets use the normal rocket systems at a lower, centralized damage value. */
    public static final int CRIMSON_MISSILE_STORM_ROCKET_COUNT = 8;
    public static final float CRIMSON_MISSILE_STORM_LAUNCH_INTERVAL = .12f;
    public static final float CRIMSON_MISSILE_STORM_DAMAGE_MULTIPLIER = .75f;
    public static final float CRIMSON_MISSILE_STORM_DAMAGE = CRIMSON_ROCKET_DAMAGE * CRIMSON_MISSILE_STORM_DAMAGE_MULTIPLIER;
    public static final float CRIMSON_ROCKET_INITIAL_SPEED = 200f;
    public static final float CRIMSON_ROCKET_MAX_SPEED = 700f;
    public static final float CRIMSON_ROCKET_ACCELERATION = 500f;
    public static final float CRIMSON_ROCKET_LIFETIME = 4.5f;
    public static final float CRIMSON_ROCKET_TURN_RATE_DEGREES = 180f;
    public static final float CRIMSON_ROCKET_GUIDANCE_DELAY = .12f;
    public static final float CRIMSON_MUZZLE_FLASH_DURATION = NormalCharacterArt.CRIMSON_MUZZLE_FLASH_DURATION;
    public static final int MAX_CRIMSON_ROCKET_SMOKE = 96;
    /** Normal-only combat text is simulation-owned so every entry maps to one real damage event. */
    public static final float DAMAGE_NUMBER_LIFETIME = .75f;
    public static final float DAMAGE_NUMBER_RISE_SPEED = 42f;
    public static final int MAX_DAMAGE_NUMBERS = 64;
    public static final float BOSS_EGG_HATCH_INTERVAL = 6f;
    public static final int BOSS_EGGS_PER_HATCH = 3;
    public static final float BOSS_EGG_SPREAD_DEGREES = 18f;
    public static final float BOSS_EGG_SPEED = 235f;
    public static final int MAX_BOSS_HATCHLINGS = 6;
    /** 2x pixel-art hardpoints: source-frame muzzles x=6/33, y=15, relative to its 40x48 center. */
    static final float PLAYER_LEFT_WING_MUZZLE_X_OFFSET = -27f;
    static final float PLAYER_RIGHT_WING_MUZZLE_X_OFFSET = 27f;
    static final float PLAYER_WING_MUZZLE_Y_OFFSET = 18f;
    /** CRIMSON owns distinct launcher data even while its current art shares the same geometry. */
    static final float CRIMSON_LEFT_LAUNCHER_X_OFFSET = -27f;
    static final float CRIMSON_RIGHT_LAUNCHER_X_OFFSET = 27f;
    static final float CRIMSON_LAUNCHER_Y_OFFSET = 18f;
    /** Non-boss hulls crossing this line breach the player's defense perimeter. */
    public static final float BOTTOM_DEFENSE_LINE_Y = 80f;
    public static final float MOVE_SPEED = 430, ABILITY_INTERVAL = 18;
    public enum State { PLAYING, PAUSED, COMPLETE, LOST }
    public enum LossReason { NONE, PLAYER_DESTROYED, DEFENSE_BREACHED }
    public final NormalLevelDefinition level;
    public final NormalCharacter character;
    final Campaign.Difficulty difficulty;
    final boolean duel;
    final SectorAttack hazard = new SectorAttack();
    int hits, breaches;
    private float hazardDelay = 4.5f;
    final List<TankDeath> tankDeaths = new ArrayList<>();
    public final List<NormalEnemy> enemies = new ArrayList<>();
    public final List<NormalProjectile> projectiles = new ArrayList<>();
    public final List<RocketSmoke> rocketSmoke = new ArrayList<>();
    public final List<DamageNumber> damageNumbers = new ArrayList<>();
    public final List<CombatPickup> pickups = new ArrayList<>();
    public final List<Effect> effects = new ArrayList<>();
    int novaBurstEvents;
    int hatchlingExplosionEvents;
    final List<BossEggProjectile> bossEggs = new ArrayList<>();
    final List<BossHatchling> bossHatchlings = new ArrayList<>();
    final PickupBuffState pickupBuffs = new PickupBuffState();
    public State state = State.PLAYING;
    public LossReason lossReason = LossReason.NONE;
    public float x = WIDTH / 2, y = 145, elapsed, invulnerable, abilityCooldown;
    public int hp = 5, kills, escaped, spawned, crimsonRocketVolleys, missileStormRocketsLaunched, missileLaunchEvents,
        pixelShootEvents, scoutDeathEvents, gunnerDeathEvents, tankDeathEvents;
    public final int maxHp = 5;
    private int waveIndex = -1, nextSpawn, ringsLeft, missileStormRocketsRemaining;
    private float waveTime, waveDelay = 2.2f, fireCooldown, normalWeaponFireVisual, crimsonMuzzleFlashTimer, ringTimer, missileStormTimer, castX, castY;
    private float bossEggAbilityTimer = BOSS_EGG_HATCH_INTERVAL;
    private final Random pickupRandom;
    private boolean abilityHeld, bossSpawned, bossWarningPending;
    private boolean resumeSignatureAfterTargetLock;
    final NormalBossTargetLockAttack bossTargetLockAttack = new NormalBossTargetLockAttack();
    final List<BossExplosion> bossExplosions = new ArrayList<>();
    final List<TemporaryHeartRestore> temporaryHeartRestores = new ArrayList<>();

    public NormalLevelController(NormalLevelDefinition level) { this(level, NormalCharacter.DEFAULT); }
    public NormalLevelController(NormalLevelDefinition level, NormalCharacter character) {
        this(level, character, new Random());
    }
    NormalLevelController(NormalLevelDefinition level, NormalCharacter character, Random pickupRandom) {
        this(level, character, pickupRandom, Campaign.Difficulty.STANDARD, false);
    }
    NormalLevelController(NormalLevelDefinition level, NormalCharacter character, Random pickupRandom,
                          Campaign.Difficulty difficulty, boolean duel) {
        this.difficulty = difficulty;
        this.duel = duel;
        bossWarningPending = duel;
        this.level = level; this.character = character == null ? NormalCharacter.DEFAULT : character;
        this.pickupRandom = pickupRandom;
    }

    /** Compatibility path for deterministic gameplay tests: automatic fire remains enabled. */
    public void update(float dt, float moveX, float moveY, boolean ability) {
        update(dt, moveX, moveY, true, ability);
    }

    /** Normal remains forward-fire only; the screen supplies Auto Fire or the configured Shoot key. */
    public void update(float dt, float moveX, float moveY, boolean shoot, boolean ability) {
        if (state != State.PLAYING || !Float.isFinite(dt) || dt <= 0) return;
        if (ability && !abilityHeld && abilityCooldown <= 0) activateCharacterAbility();
        abilityHeld = ability;
        float length = (float)Math.sqrt(moveX * moveX + moveY * moveY);
        if (length > 1) { moveX /= length; moveY /= length; }
        // Small substeps prevent fast lasers tunnelling and retain time at ordinary low frame rates.
        float remaining = Math.min(dt, .25f);
        while (remaining > .00001f && state == State.PLAYING) {
            float step = Math.min(remaining, 1f / 120);
            tick(step, moveX, moveY, shoot); remaining -= step;
        }
    }

    private void activateCharacterAbility() {
        if (character.usesMissileStorm()) {
            // Do not spend the shared cooldown if there is nothing for the rockets to acquire.
            if (findRocketTarget(x, y) == null) return;
            abilityCooldown = ABILITY_INTERVAL;
            missileStormRocketsRemaining = CRIMSON_MISSILE_STORM_ROCKET_COUNT;
            missileStormRocketsLaunched = 0;
            missileStormTimer = 0;
            return;
        }
        novaBurstEvents++;
        abilityCooldown = ABILITY_INTERVAL; castX = x; castY = y;
        ringsLeft = 4; ringTimer = 0;
    }

    private void tick(float dt, float mx, float my, boolean shoot) {
        elapsed += dt; tankDeaths.removeIf(death -> elapsed - death.started >= .8f);
        x = clamp(x + mx * MOVE_SPEED * dt, PLAYER_SIZE / 2, WIDTH - PLAYER_SIZE / 2);
        y = clamp(y + my * MOVE_SPEED * dt, PLAYER_SIZE / 2, HEIGHT - PLAYER_SIZE / 2);
        invulnerable = Math.max(0, invulnerable - dt);
        updateTemporaryHeartRestores(dt);
        abilityCooldown = Math.max(0, abilityCooldown - dt);
        pickupBuffs.update(dt);
        if (!shoot) {
            normalWeaponFireVisual = 0;
            crimsonMuzzleFlashTimer = 0;
            fireCooldown = Math.max(0, fireCooldown);
        } else if (Math.abs(mx) > .0001f && character == NormalCharacter.DEFAULT) {
            // DEFAULT banking pauses its normal weapon but freezes, rather than accrues,
            // its remaining cadence. Releasing the key can never dump stored shots.
            normalWeaponFireVisual = 0;
            crimsonMuzzleFlashTimer = 0;
            fireCooldown = Math.max(0, fireCooldown);
        } else {
            normalWeaponFireVisual = Math.max(0, normalWeaponFireVisual - dt);
            crimsonMuzzleFlashTimer = Math.max(0, crimsonMuzzleFlashTimer - dt);
            updateNormalWeapon(dt);
        }
        updateAbility(dt);
        updateWaves(dt);
        for (NormalEnemy enemy : enemies) {
            enemy.update(enemy.kind == NormalEnemy.Kind.BOSS ? dt : dt * difficulty.threatSpeed);
            if (enemy.kind == NormalEnemy.Kind.BOSS) updateBossAttack(enemy, dt);
            else if (enemy.canShoot() && enemy.fireCooldown <= 0) fireEnemy(enemy);
        }
        updateBossEggs(dt);
        updateBossHatchlings(dt);
        updateBossExplosions(dt);
        updateProjectiles(dt);
        updateRocketSmoke(dt);
        updateDamageNumbers(dt);
        removeBossHatchlings();
        removeEnemies();
        // Boss death resolves immediately. Combat cannot damage the player after LEVEL COMPLETE.
        if (state != State.PLAYING) return;
        for (NormalEnemy enemy : enemies) {
            if (overlap(x, y, PLAYER_RADIUS, enemy.x, enemy.y, enemy.radius)) hurtPlayer();
        }
        updatePickups(dt);
        for (Iterator<Effect> it = effects.iterator(); it.hasNext();) {
            Effect effect = it.next(); effect.age += dt;
            if (effect.age > .5f) it.remove();
        }
    }

    /** True only during an actual character weapon launch; no gameplay uses this presentation signal. */
    public boolean isNormalWeaponFiring() { return normalWeaponFireVisual > 0 || crimsonMuzzleFlashTimer > 0; }
    /** Presentation-only timer: armed exclusively by a real, successful CRIMSON rocket volley. */
    public boolean isCrimsonMuzzleFlashActive() { return crimsonMuzzleFlashTimer > 0; }
    /** Preserved for presentation callers that name the event rather than its overlay. */
    public boolean isCrimsonRocketVolleyLaunching() { return isCrimsonMuzzleFlashActive(); }
    float normalFireInterval() {
        float base = character == NormalCharacter.CRIMSON ? CRIMSON_ROCKET_FIRE_INTERVAL : DEFAULT_NORMAL_FIRE_INTERVAL;
        return pickupBuffs.normalFireInterval(base);
    }
    float normalWeaponDamage(float base) { return pickupBuffs.normalWeaponDamage(base) * difficulty.power; }

    private void updateNormalWeapon(float dt) {
        if (character == NormalCharacter.CRIMSON) {
            NormalRocketTarget target = findRocketTarget(x, y);
            if (target == null) { fireCooldown = Math.max(0, fireCooldown); return; }
            fireCooldown -= dt;
            if (fireCooldown <= 0) {
                float damage = normalWeaponDamage(CRIMSON_ROCKET_DAMAGE);
                projectiles.add(NormalProjectile.crimsonRocket(x + CRIMSON_LEFT_LAUNCHER_X_OFFSET,
                    y + CRIMSON_LAUNCHER_Y_OFFSET, target, damage));
                projectiles.add(NormalProjectile.crimsonRocket(x + CRIMSON_RIGHT_LAUNCHER_X_OFFSET,
                    y + CRIMSON_LAUNCHER_Y_OFFSET, target, damage));
                crimsonRocketVolleys++;
                missileLaunchEvents++;
                crimsonMuzzleFlashTimer = CRIMSON_MUZZLE_FLASH_DURATION;
                fireCooldown += normalFireInterval();
            }
            return;
        }
        fireCooldown -= dt;
        if (fireCooldown <= 0) {
            shot(x + PLAYER_LEFT_WING_MUZZLE_X_OFFSET, y + PLAYER_WING_MUZZLE_Y_OFFSET,
                0, DEFAULT_PROJECTILE_SPEED, normalWeaponDamage(DEFAULT_SINGLE_PROJECTILE_BASE_DAMAGE), false, false);
            shot(x + PLAYER_RIGHT_WING_MUZZLE_X_OFFSET, y + PLAYER_WING_MUZZLE_Y_OFFSET,
                0, DEFAULT_PROJECTILE_SPEED, normalWeaponDamage(DEFAULT_SINGLE_PROJECTILE_BASE_DAMAGE), false, false);
            normalWeaponFireVisual = normalFireInterval();
            pixelShootEvents++;
            fireCooldown += normalFireInterval();
        }
    }

    private void updateWaves(float dt) {
        if (bossSpawned || bossWarningPending) return;
        if (waveIndex >= 0 && nextSpawn < level.waves.get(waveIndex).spawns.size()) {
            waveTime += dt;
            List<NormalWave.Spawn> entries = level.waves.get(waveIndex).spawns;
            while (nextSpawn < entries.size() && entries.get(nextSpawn).time <= waveTime) spawn(entries.get(nextSpawn++));
            return;
        }
        if (!enemies.isEmpty()) return;
        waveDelay -= dt;
        if (waveDelay > 0) return;
        // Clear leftovers between authored encounters, preventing invisible carry-over hits.
        projectiles.removeIf(p -> p.hostile);
        waveDelay = 1.8f;
        if (waveIndex + 1 == level.waves.size()) {
            // The presentation layer starts the global warning before the Boss exists,
            // so it cannot move or attack behind the overlay.
            bossWarningPending = true;
        } else {
            waveIndex++; nextSpawn = 0; waveTime = 0;
            List<NormalWave.Spawn> entries = level.waves.get(waveIndex).spawns;
            while (nextSpawn < entries.size() && entries.get(nextSpawn).time <= 0) spawn(entries.get(nextSpawn++));
        }
    }

    private void spawn(NormalWave.Spawn entry) {
        NormalEnemy enemy = new NormalEnemy(entry, level.bossHealth);
        enemy.sector = level.sector;
        enemies.add(enemy);
        spawned++;
    }

    private void updateAbility(float dt) {
        if (character.usesMissileStorm()) {
            updateMissileStorm(dt);
            return;
        }
        if (ringsLeft == 0) return;
        ringTimer -= dt;
        if (ringTimer > 0) return;
        float offset = (4 - ringsLeft) * .05236f;
        for (int i = 0; i < 64; i++) {
            float angle = offset + i * (float)Math.PI * 2 / 64;
            shot(castX, castY, (float)Math.cos(angle) * 880, (float)Math.sin(angle) * 880, 12, false, true);
        }
        ringsLeft--; ringTimer += .12f;
    }

    private void updateMissileStorm(float dt) {
        if (missileStormRocketsRemaining == 0) return;
        missileStormTimer -= dt;
        if (missileStormTimer > 0) return;
        NormalRocketTarget target = findStormTarget(x, y);
        // A target may die between activation and a scheduled launch; defer instead of firing blind.
        if (target == null) { missileStormTimer = CRIMSON_MISSILE_STORM_LAUNCH_INTERVAL; return; }
        boolean leftLauncher = missileStormRocketsLaunched % 2 == 0;
        float launcherX = leftLauncher ? CRIMSON_LEFT_LAUNCHER_X_OFFSET : CRIMSON_RIGHT_LAUNCHER_X_OFFSET;
        projectiles.add(NormalProjectile.crimsonAbilityRocket(x + launcherX, y + CRIMSON_LAUNCHER_Y_OFFSET, target));
        missileStormRocketsLaunched++;
        missileLaunchEvents++;
        missileStormRocketsRemaining--;
        crimsonMuzzleFlashTimer = CRIMSON_MUZZLE_FLASH_DURATION;
        missileStormTimer += CRIMSON_MISSILE_STORM_LAUNCH_INTERVAL;
    }

    private void fireEnemy(NormalEnemy enemy) {
        if (enemy.kind == NormalEnemy.Kind.SCOUT) {
            shot(enemy.x, enemy.y - enemy.radius, 0, -260, 1, true, false);
            enemy.fireCooldown = 1.8f;
        } else if (enemy.kind == NormalEnemy.Kind.GUNNER) {
            fan(enemy.x, enemy.y - 28, aimDown(enemy.x, enemy.y), 3, .16f, 265);
            enemy.fireCooldown = 1.7f;
        } else if (enemy.kind == NormalEnemy.Kind.TANK) {
            fan(enemy.x, enemy.y - 36, -(float)Math.PI / 2, 5, .22f, 225);
            enemy.fireCooldown = 1.65f;
        }
        enemy.volleys++;
    }

    /** Normal preserves its authored health total while adopting Roguelike's 75/50/25% phase gates. */
    public int bossPhase(NormalEnemy enemy) { return enemy.kind == NormalEnemy.Kind.BOSS ? enemy.bossPhase : 0; }
    private float bossGateForPhase(NormalEnemy boss) {
        if (boss.bossPhase == 1) return boss.maxHp * .75f;
        if (boss.bossPhase == 2) return boss.maxHp * .50f;
        if (boss.bossPhase == 3) return boss.maxHp * .25f;
        return 0f;
    }
    private float bossPatternInterval(NormalEnemy boss) { return boss.bossPhase >= 3 ? 1.05f : 2.1f; }
    private void updateBossAttack(NormalEnemy boss, float dt) {
        if (!boss.canShoot()) return;
        if (level.sector >= 2) {
            if (hazard.active()) {
                hazard.remaining = Math.max(0, hazard.remaining - dt);
                if (hazard.hits(x, y)) hurtPlayer();
                if (!hazard.active()) {
                    boss.bossGateActive = false;
                    hazardDelay = 6.8f - .45f * boss.bossPhase;
                    boss.bossAttackTimer = .65f;
                }
                return;
            }
            if (boss.bossTransitionTimer > 0) {
                boss.bossTransitionTimer -= dt;
                if (boss.bossTransitionTimer <= 0) startSectorAttack(boss);
                return;
            }
            hazardDelay -= dt * difficulty.threatSpeed;
            if (hazardDelay <= 0 && boss.bossAttack == NormalEnemy.BossAttack.NONE
                    && boss.bossSecondaryAttack == NormalEnemy.BossAttack.NONE) {
                startSectorAttack(boss);
                return;
            }
        }
        if (boss.bossTransitionTimer > 0f) {
            boss.bossTransitionTimer -= dt;
            if (boss.bossTransitionTimer <= 0f) startBossTargetLockAttack(boss);
            return;
        }
        if (bossTargetLockAttack.active) {
            updateBossTargetLockAttack(boss, dt);
            return;
        }
        if (resumeSignatureAfterTargetLock) {
            resumeSignatureAfterTargetLock = false;
            startBossAttack(boss, signatureAttack(boss.bossPhase));
            return;
        }
        // Egg Hatch and every legacy pattern pause while the threshold attack owns the Boss.
        updateBossEggAbility(boss, dt);
        boolean active = boss.bossAttack != NormalEnemy.BossAttack.NONE || boss.bossSecondaryAttack != NormalEnemy.BossAttack.NONE;
        if (active) {
            if (boss.bossAttack != NormalEnemy.BossAttack.NONE && (boss.bossAttackTimer -= dt) <= 0f)
                advanceBossAttack(boss, false);
            if (boss.bossSecondaryAttack != NormalEnemy.BossAttack.NONE && (boss.bossSecondaryAttackTimer -= dt) <= 0f)
                advanceBossAttack(boss, true);
            return;
        }
        if ((boss.bossAttackTimer -= dt) <= 0f) {
            if (boss.bossPhase == 4) startBossCombo(boss);
            else startBossAttack(boss, nextBossAttack(boss));
        }
    }
    private void startSectorAttack(NormalEnemy boss) {
        hazard.start(level.sector, boss.bossPhase, x, y, difficulty.threatSpeed);
        // The marked route must be usable even if a previous volley filled the gap.
        pickupClearHostileProjectiles();
    }
    private void startBossTargetLockAttack(NormalEnemy boss) {
        bossTargetLockAttack.start(boss.x, boss.y, x, y);
        resumeSignatureAfterTargetLock = false;
    }
    private void updateBossTargetLockAttack(NormalEnemy boss, float dt) {
        // NormalEnemy retains its old flight path; this exclusive phase attack temporarily pins its rendered/combat position.
        boss.x = bossTargetLockAttack.originX;
        boss.y = bossTargetLockAttack.originY;
        if (bossTargetLockAttack.tracking) {
            bossTargetLockAttack.targetX = x;
            bossTargetLockAttack.targetY = y;
            bossTargetLockAttack.timer -= dt;
            if (bossTargetLockAttack.timer <= 0f) {
                bossTargetLockAttack.tracking = false;
                bossTargetLockAttack.timer = 0f;
                bossTargetLockAttack.lockedElapsed = 0f;
            }
            return;
        }
        bossTargetLockAttack.lockedElapsed += dt;
        bossTargetLockAttack.timer -= dt;
        while (bossTargetLockAttack.timer <= 0f && bossTargetLockAttack.shotsRemaining > 0) {
            float angle = (float)Math.atan2(bossTargetLockAttack.targetY - boss.y,
                bossTargetLockAttack.targetX - boss.x);
            fireEnemyShot(boss.x, boss.y, angle, NormalBossTargetLockAttack.PROJECTILE_SPEED);
            bossTargetLockAttack.shotsRemaining--;
            bossTargetLockAttack.shotsFired++;
            bossTargetLockAttack.timer += NormalBossTargetLockAttack.SHOT_INTERVAL;
        }
        if (bossTargetLockAttack.shotsRemaining == 0) {
            bossTargetLockAttack.finish();
            // Resume the old phase signature on the next simulation step, never on the final special-shot frame.
            resumeSignatureAfterTargetLock = true;
        }
    }
    private void updateBossEggAbility(NormalEnemy boss, float dt) {
        bossEggAbilityTimer -= dt;
        if (bossEggAbilityTimer > 0f) return;
        fireBossHatchEggs(boss);
        bossEggAbilityTimer += BOSS_EGG_HATCH_INTERVAL;
    }
    private void fireBossHatchEggs(NormalEnemy boss) {
        float aim = aimDown(boss.x, boss.y);
        float spread = (float)Math.toRadians(BOSS_EGG_SPREAD_DEGREES);
        for (int i = 0; i < BOSS_EGGS_PER_HATCH; i++) {
            float angle = aim + (i - 1) * spread;
            bossEggs.add(new BossEggProjectile(boss.x, boss.y - boss.radius * .35f,
                (float)Math.cos(angle) * BOSS_EGG_SPEED, (float)Math.sin(angle) * BOSS_EGG_SPEED));
        }
    }
    private NormalEnemy.BossAttack nextBossAttack(NormalEnemy boss) {
        NormalEnemy.BossAttack[] cycle = boss.bossPhase == 1
            ? new NormalEnemy.BossAttack[] { NormalEnemy.BossAttack.RADIAL, NormalEnemy.BossAttack.AIMED_BURST }
            : boss.bossPhase == 2
                ? new NormalEnemy.BossAttack[] { NormalEnemy.BossAttack.RADIAL, NormalEnemy.BossAttack.WING_SALVO }
                : new NormalEnemy.BossAttack[] { NormalEnemy.BossAttack.RADIAL, NormalEnemy.BossAttack.WING_SALVO, NormalEnemy.BossAttack.SPIRAL };
        return cycle[boss.bossAttackIndex++ % cycle.length];
    }
    private NormalEnemy.BossAttack signatureAttack(int phase) { return phase == 2 ? NormalEnemy.BossAttack.WING_SALVO : NormalEnemy.BossAttack.SPIRAL; }
    private void startBossAttack(NormalEnemy boss, NormalEnemy.BossAttack attack) {
        boss.bossAttack = attack; boss.bossSecondaryAttack = NormalEnemy.BossAttack.NONE;
        boss.bossAttackStep = 0; boss.bossAttackTimer = 0f;
        advanceBossAttack(boss, false);
    }
    private void startBossCombo(NormalEnemy boss) {
        NormalEnemy.BossAttack[][] cycle = {
            { NormalEnemy.BossAttack.SPIRAL, NormalEnemy.BossAttack.AIMED_BURST },
            { NormalEnemy.BossAttack.RADIAL, NormalEnemy.BossAttack.WING_SALVO },
            { NormalEnemy.BossAttack.SPIRAL, NormalEnemy.BossAttack.WING_SALVO },
            { NormalEnemy.BossAttack.RADIAL, NormalEnemy.BossAttack.AIMED_BURST }
        };
        NormalEnemy.BossAttack[] pair = cycle[boss.bossAttackIndex++ % cycle.length];
        boss.bossAttack = pair[0]; boss.bossSecondaryAttack = pair[1];
        boss.bossAttackStep = boss.bossSecondaryAttackStep = 0;
        boss.bossAttackTimer = boss.bossSecondaryAttackTimer = 0f;
        advanceBossAttack(boss, false); advanceBossAttack(boss, true);
    }
    private void advanceBossAttack(NormalEnemy boss, boolean secondary) {
        NormalEnemy.BossAttack attack = secondary ? boss.bossSecondaryAttack : boss.bossAttack;
        int step = secondary ? boss.bossSecondaryAttackStep : boss.bossAttackStep;
        switch (attack) {
            case RADIAL:
                fireBossRadial(boss, 16 + (boss.bossPhase == 4 ? 5 : 0), 220 + (boss.bossPhase == 4 ? 20 : 0), 0f);
                finishBossAttack(boss, secondary); break;
            case AIMED_BURST:
                float aim = aimDown(boss.x, boss.y);
                for (int i = -1; i <= 1; i++) fireEnemyShot(boss.x, boss.y, aim + i * .13f, 330f);
                finishBossAttack(boss, secondary); break;
            case WING_SALVO:
                fireBossWing(boss, aimDown(boss.x, boss.y));
                if (++step < 2) setBossAttackState(boss, secondary, attack, step, .25f); else finishBossAttack(boss, secondary);
                break;
            case SPIRAL:
                fireBossRadial(boss, 11, 235f, step * .157f);
                if (++step < 5) setBossAttackState(boss, secondary, attack, step, .24f); else finishBossAttack(boss, secondary);
                break;
            case NONE:
            default: break;
        }
    }
    private void fireBossRadial(NormalEnemy boss, int count, float speed, float offset) {
        for (int i = 0; i < count; i++) fireEnemyShot(boss.x, boss.y, offset + i * ((float)Math.PI * 2f / count), speed);
    }
    private void fireBossWing(NormalEnemy boss, float aim) {
        for (int i = -3; i <= 3; i++) fireEnemyShot(boss.x, boss.y, aim + i * .16f, 300f);
    }
    private void fireEnemyShot(float x, float y, float angle, float speed) {
        shot(x, y, (float)Math.cos(angle) * speed, (float)Math.sin(angle) * speed, 1f, true, false);
    }
    private void setBossAttackState(NormalEnemy boss, boolean secondary, NormalEnemy.BossAttack attack, int step, float timer) {
        if (secondary) { boss.bossSecondaryAttack = attack; boss.bossSecondaryAttackStep = step; boss.bossSecondaryAttackTimer = timer; }
        else { boss.bossAttack = attack; boss.bossAttackStep = step; boss.bossAttackTimer = timer; }
    }
    private void finishBossAttack(NormalEnemy boss, boolean secondary) {
        if (secondary) boss.bossSecondaryAttack = NormalEnemy.BossAttack.NONE;
        else boss.bossAttack = NormalEnemy.BossAttack.NONE;
        if (boss.bossAttack == NormalEnemy.BossAttack.NONE && boss.bossSecondaryAttack == NormalEnemy.BossAttack.NONE) {
            boss.bossAttackTimer = bossPatternInterval(boss);
            if (boss.bossGateActive) boss.bossGateActive = false;
        }
    }
    private float aimDown(float fromX, float fromY) {
        // Gunner/Boss aim within the forward hemisphere, even if a pilot flies above them.
        return -(float)Math.PI / 2 + clamp((float)Math.atan2(x - fromX, Math.max(100, fromY - y)), -1.05f, 1.05f);
    }
    private void fan(float px, float py, float angle, int count, float spread, float speed) {
        for (int i = 0; i < count; i++) {
            float a = angle + (i - (count - 1) / 2f) * spread;
            shot(px, py, (float)Math.cos(a) * speed, (float)Math.sin(a) * speed, 1, true, false);
        }
    }
    private void shot(float px, float py, float vx, float vy, float damage, boolean hostile, boolean ability) {
        projectiles.add(new NormalProjectile(px, py, vx, vy, damage, hostile, ability));
    }

    private NormalRocketTarget findStormTarget(float fromX, float fromY) {
        return findRocketTarget(fromX, fromY);
    }

    private NormalRocketTarget findRocketTarget(float fromX, float fromY) {
        NormalRocketTarget best = null;
        float bestDistanceSquared = Float.MAX_VALUE;
        for (NormalEnemy enemy : enemies) {
            if (!validRocketTarget(enemy)) continue;
            float dx = enemy.rocketTargetX() - fromX, dy = enemy.rocketTargetY() - fromY;
            float distanceSquared = dx * dx + dy * dy;
            if (distanceSquared < bestDistanceSquared) { best = enemy; bestDistanceSquared = distanceSquared; }
        }
        for (BossHatchling hatchling : bossHatchlings) {
            if (!validRocketTarget(hatchling)) continue;
            float dx = hatchling.rocketTargetX() - fromX, dy = hatchling.rocketTargetY() - fromY;
            float distanceSquared = dx * dx + dy * dy;
            if (distanceSquared < bestDistanceSquared) { best = hatchling; bestDistanceSquared = distanceSquared; }
        }
        return best;
    }

    private boolean validRocketTarget(NormalRocketTarget target) {
        if (target == null || !target.rocketTargetAlive()) return false;
        if (target instanceof NormalEnemy) {
            NormalEnemy enemy = (NormalEnemy)target;
            if (!enemies.contains(enemy) || enemy.escaped()) return false;
        } else if (target instanceof BossHatchling && !bossHatchlings.contains(target)) return false;
        return target.rocketTargetX() + target.rocketTargetRadius() > 0f
            && target.rocketTargetX() - target.rocketTargetRadius() < WIDTH
            && target.rocketTargetY() + target.rocketTargetRadius() > 0f
            && target.rocketTargetY() - target.rocketTargetRadius() < HEIGHT;
    }

    private void homeRocket(NormalProjectile rocket, float dt) {
        if (!validRocketTarget(rocket.target)) rocket.target = findRocketTarget(rocket.x, rocket.y);
        if (rocket.target != null && rocket.flightAge >= CRIMSON_ROCKET_GUIDANCE_DELAY) {
            float wantedAngle = (float)Math.atan2(rocket.target.rocketTargetY() - rocket.y,
                rocket.target.rocketTargetX() - rocket.x);
            float difference = wrapAngle(wantedAngle - rocket.headingRadians);
            float maxTurn = (float)Math.toRadians(CRIMSON_ROCKET_TURN_RATE_DEGREES) * dt;
            rocket.headingRadians = wrapAngle(rocket.headingRadians + clamp(difference, -maxTurn, maxTurn));
        }
        rocket.speed = Math.min(CRIMSON_ROCKET_MAX_SPEED, rocket.speed + CRIMSON_ROCKET_ACCELERATION * dt);
        rocket.vx = (float)Math.cos(rocket.headingRadians) * rocket.speed;
        rocket.vy = (float)Math.sin(rocket.headingRadians) * rocket.speed;
    }

    private static float wrapAngle(float radians) {
        while (radians > Math.PI) radians -= (float)Math.PI * 2f;
        while (radians < -Math.PI) radians += (float)Math.PI * 2f;
        return radians;
    }

    private void emitRocketSmoke(NormalProjectile rocket, float dt) {
        rocket.smokeTimer -= dt;
        while (rocket.smokeTimer <= 0) {
            if (rocketSmoke.size() >= MAX_CRIMSON_ROCKET_SMOKE) rocketSmoke.remove(0);
            rocketSmoke.add(new RocketSmoke(rocket.x, rocket.y));
            rocket.smokeTimer += .06f;
        }
    }

    private void updateRocketSmoke(float dt) {
        for (Iterator<RocketSmoke> it = rocketSmoke.iterator(); it.hasNext();) {
            RocketSmoke smoke = it.next(); smoke.age += dt;
            if (smoke.age >= RocketSmoke.LIFETIME) it.remove();
        }
    }

    private void updateDamageNumbers(float dt) {
        for (Iterator<DamageNumber> it = damageNumbers.iterator(); it.hasNext();) {
            DamageNumber number = it.next();
            number.age += dt;
            number.y += DAMAGE_NUMBER_RISE_SPEED * dt;
            if (number.age >= DAMAGE_NUMBER_LIFETIME) it.remove();
        }
    }

    private void damageEnemy(NormalEnemy enemy, float requestedDamage) {
        if (enemy.hp <= 0f) return;
        float shieldBefore = enemy.tankShield == null ? 0f : enemy.tankShield.hp;
        float bodyDamage = enemy.tankShield == null ? requestedDamage : enemy.tankShield.absorb(requestedDamage);
        float requested = Math.min(Math.max(0, bodyDamage), Math.max(0, enemy.hp));
        float actualDamage = enemy.kind == NormalEnemy.Kind.BOSS ? damageBoss(enemy, requested) : requested;
        float absorbed = enemy.tankShield == null ? 0f : shieldBefore - enemy.tankShield.hp;
        if (actualDamage + absorbed <= 0) return;
        if (enemy.kind != NormalEnemy.Kind.BOSS) enemy.hp -= actualDamage;
        enemy.hitFlash = .09f;
        if (damageNumbers.size() >= MAX_DAMAGE_NUMBERS) damageNumbers.remove(0);
        // Cycle a tiny lateral offset so simultaneous impact labels remain legible.
        float offsetX = ((damageNumbers.size() % 3) - 1) * 10f;
        damageNumbers.add(new DamageNumber(enemy.x + offsetX, enemy.y + enemy.radius + 8f, actualDamage + absorbed));
    }

    /** Keeps Normal's authored HP value while using Roguelike-style percentage gates and phase handoffs. */
    private float damageBoss(NormalEnemy boss, float damage) {
        float before = boss.hp;
        if (boss.bossGateActive) {
            boss.hp = Math.max(boss.bossGateFloor, boss.hp - damage);
            return before - boss.hp;
        }
        float nextHealth = boss.hp - damage;
        float gate = bossGateForPhase(boss);
        if (gate > 0f && nextHealth <= gate) {
            hazard.remaining = 0;
            boss.hp = gate;
            boss.bossGateFloor = gate;
            boss.bossGateActive = true;
            boss.bossTransitionTimer = 1f;
            boss.bossPhase++;
            boss.bossAttack = boss.bossSecondaryAttack = NormalEnemy.BossAttack.NONE;
            boss.bossAttackTimer = boss.bossSecondaryAttackTimer = 0f;
            return before - boss.hp;
        }
        boss.hp = nextHealth;
        return before - boss.hp;
    }

    private void updateProjectiles(float dt) {
        for (Iterator<NormalProjectile> it = projectiles.iterator(); it.hasNext();) {
            NormalProjectile p = it.next();
            if (p.crimsonRocket()) { homeRocket(p, dt); emitRocketSmoke(p, dt); }
            p.update(p.hostile ? dt * difficulty.threatSpeed : dt);
            if (p.hostile) {
                if (overlap(p.x, p.y, p.radius, x, y, PLAYER_RADIUS)) { hurtPlayer(); p.life = 0; }
            } else {
                for (BossHatchling hatchling : bossHatchlings) {
                    if (hatchling.hp <= 0) continue;
                    if (overlap(p.x, p.y, p.radius, hatchling.x, hatchling.y, BossHatchling.RADIUS)) {
                        damageBossHatchling(hatchling, p.damage); p.life = 0; break;
                    }
                }
                if (p.life <= 0) {
                    if (p.expired()) it.remove();
                    continue;
                }
                for (NormalEnemy enemy : enemies) {
                    if (enemy.hp <= 0 || enemy.y - enemy.radius > HEIGHT) continue;
                    if (overlap(p.x, p.y, p.radius, enemy.x, enemy.y, enemy.radius)) {
                        damageEnemy(enemy, p.damage); p.life = 0; break;
                    }
                }
            }
            if (p.expired()) it.remove();
        }
    }

    private void updateBossEggs(float dt) {
        for (Iterator<BossEggProjectile> it = bossEggs.iterator(); it.hasNext();) {
            BossEggProjectile egg = it.next();
            egg.update(dt);
            if (!egg.cracking && overlap(egg.x, egg.y, BossEggProjectile.RADIUS, x, y, PLAYER_RADIUS)) {
                hurtPlayer();
                it.remove();
            } else if (egg.outsideWorld()) {
                it.remove();
            } else if (egg.readyToHatch()) {
                if (bossHatchlings.size() < MAX_BOSS_HATCHLINGS)
                    bossHatchlings.add(new BossHatchling(egg.x, egg.y));
                it.remove();
            }
        }
    }

    private void updateBossHatchlings(float dt) {
        for (Iterator<BossHatchling> it = bossHatchlings.iterator(); it.hasNext();) {
            BossHatchling hatchling = it.next();
            hatchling.update(dt, x, y);
            if (hatchling.readyToExplode()) {
                hatchlingExplosionEvents++; bossExplosions.add(new BossExplosion(hatchling.x, hatchling.y));
                if (overlap(x, y, PLAYER_RADIUS, hatchling.x, hatchling.y, BossHatchling.EXPLOSION_RADIUS))
                    hurtPlayerTemporarily();
                it.remove();
            }
        }
    }

    private void updateBossExplosions(float dt) {
        for (Iterator<BossExplosion> it = bossExplosions.iterator(); it.hasNext();) {
            BossExplosion explosion = it.next();
            explosion.age += dt;
            if (explosion.age >= BossExplosion.LIFETIME) it.remove();
        }
    }

    private void damageBossHatchling(BossHatchling hatchling, float requestedDamage) {
        float actualDamage = Math.min(Math.max(0f, requestedDamage), Math.max(0f, hatchling.hp));
        if (actualDamage <= 0f) return;
        hatchling.hp -= actualDamage;
        hatchling.hitFlash = .09f;
        if (damageNumbers.size() >= MAX_DAMAGE_NUMBERS) damageNumbers.remove(0);
        float offsetX = ((damageNumbers.size() % 3) - 1) * 10f;
        damageNumbers.add(new DamageNumber(hatchling.x + offsetX, hatchling.y + BossHatchling.RADIUS + 8f, actualDamage));
    }

    private void removeBossHatchlings() {
        for (Iterator<BossHatchling> it = bossHatchlings.iterator(); it.hasNext();) {
            BossHatchling hatchling = it.next();
            if (hatchling.hp <= 0f) {
                effects.add(new Effect(hatchling.x, hatchling.y, BossHatchling.RADIUS));
                it.remove();
            }
        }
    }

    private void removeEnemies() {
        boolean bossDefeated = false;
        for (Iterator<NormalEnemy> it = enemies.iterator(); it.hasNext();) {
            NormalEnemy enemy = it.next();
            if (enemy.hp <= 0) {
                if (enemy.kind == NormalEnemy.Kind.SCOUT) scoutDeathEvents++;
                else if (enemy.kind == NormalEnemy.Kind.GUNNER) gunnerDeathEvents++;
                else if (enemy.kind == NormalEnemy.Kind.TANK) { tankDeathEvents++; tankDeaths.add(new TankDeath(enemy.x, enemy.y, enemy.size, elapsed)); }
                kills++; effects.add(new Effect(enemy.x, enemy.y, enemy.radius));
                if (enemy.kind == NormalEnemy.Kind.BOSS) bossDefeated = true;
                else if (pickups.size() < 250) {
                    PickupType type = PickupDropTable.NORMAL.roll(pickupRandom.nextFloat());
                    if (type != null) pickups.add(new CombatPickup(enemy.x, enemy.y, type, 1));
                }
                it.remove();
            } else if (enemy.breachedDefenseLine()) {
                if (++breaches <= difficulty.saves) {
                    effects.add(new Effect(enemy.x, enemy.y, enemy.radius));
                    it.remove();
                    continue;
                }
                lose(LossReason.DEFENSE_BREACHED);
                projectiles.clear();
                rocketSmoke.clear();
                bossEggs.clear();
                bossHatchlings.clear();
                bossTargetLockAttack.stop();
                resumeSignatureAfterTargetLock = false;
                return; // Must win over off-screen cleanup: a breach is never a successful escape.
            } else if (enemy.escaped()) { escaped++; it.remove(); }
        }
        if (bossDefeated) {
            hazard.remaining = 0;
            state = State.COMPLETE;
            projectiles.clear();
            rocketSmoke.clear();
            bossEggs.clear();
            bossHatchlings.clear();
            bossExplosions.clear();
            bossTargetLockAttack.stop();
            resumeSignatureAfterTargetLock = false;
        }
    }

    private boolean hurtPlayer() {
        if (invulnerable > 0 || state != State.PLAYING) return false;
        if (pickupBuffs.blockHit()) return false;
        hits++; hp--; invulnerable = difficulty == Campaign.Difficulty.STORY ? 2f : 1.2f;
        if (hp <= 0) lose(LossReason.PLAYER_DESTROYED);
        return true;
    }
    private void hurtPlayerTemporarily() {
        if (!hurtPlayer() || state != State.PLAYING) return;
        temporaryHeartRestores.add(new TemporaryHeartRestore(BossHatchling.TEMPORARY_HEART_DURATION));
    }
    private void updateTemporaryHeartRestores(float dt) {
        for (Iterator<TemporaryHeartRestore> it = temporaryHeartRestores.iterator(); it.hasNext();) {
            TemporaryHeartRestore restore = it.next();
            restore.remaining -= dt;
            if (restore.remaining <= 0f) {
                hp = Math.min(maxHp, hp + 1);
                it.remove();
            }
        }
    }
    private void lose(LossReason reason) { hazard.remaining = 0; state = State.LOST; lossReason = reason; }
    private void updatePickups(float dt) {
        for (Iterator<CombatPickup> it = pickups.iterator(); it.hasNext();) {
            CombatPickup pickup = it.next(); pickup.y -= 65f * dt; pickup.age += dt;
            if (overlap(x, y, PLAYER_RADIUS, pickup.x, pickup.y, 24f)) {
                if (pickupBuffs.collect(pickup.type, this, pickup.x, pickup.y)) it.remove();
            } else if (pickup.y < -45f) it.remove();
        }
    }

    /** Package-private smoke/test support; never bound to production input or UI. */
    void debugSpawnPickup(PickupType type, float spawnX, float spawnY) {
        pickups.add(new CombatPickup(spawnX, spawnY, type, 1));
    }

    void debugReadyBossEggAbility() { bossEggAbilityTimer = 0f; }

    @Override public int pickupHp() { return hp; }
    @Override public int pickupMaxHp() { return maxHp; }
    @Override public void pickupSetHp(int value) { hp = value; }
    @Override public float pickupAbilityCooldown() { return abilityCooldown; }
    @Override public void pickupSetAbilityCooldown(float value) { abilityCooldown = value; }
    @Override public void pickupClearHostileProjectiles() { projectiles.removeIf(projectile -> projectile.hostile); }

    public void togglePause() {
        if (state == State.PLAYING) state = State.PAUSED;
        else if (state == State.PAUSED) state = State.PLAYING;
        abilityHeld = false;
    }
    public int waveNumber() { return waveIndex + 1; }
    public boolean isBossEncounter() { return bossSpawned; }
    public boolean isBossWarningPending() { return bossWarningPending; }
    /** Starts the Boss only after the shared warning overlay has completed. */
    public void beginBossEncounter() {
        if (!bossWarningPending || bossSpawned || state != State.PLAYING) return;
        bossWarningPending = false;
        bossSpawned = true;
        spawn(new NormalWave.Spawn(0, WIDTH / 2, 0, NormalEnemy.Kind.BOSS, NormalEnemy.Path.HOLD));
    }
    public NormalEnemy boss() { for (NormalEnemy e : enemies) if (e.kind == NormalEnemy.Kind.BOSS) return e; return null; }
    public String encounterName() { return bossSpawned ? level.bossName : waveIndex < 0 ? "GET READY" : level.waves.get(waveIndex).name; }
    public String nextEncounter() { return waveIndex + 1 < level.waves.size() ? "WAVE " + (waveIndex + 2) : "BOSS INCOMING"; }
    public boolean betweenWaves() { return !duel && !bossSpawned && enemies.isEmpty() && (waveIndex < 0 || nextSpawn == level.waves.get(waveIndex).spawns.size()); }
    private static boolean overlap(float ax, float ay, float ar, float bx, float by, float br) {
        float dx = ax - bx, dy = ay - by; return dx * dx + dy * dy <= (ar + br) * (ar + br);
    }
    static float clamp(float n, float min, float max) { return Math.max(min, Math.min(max, n)); }
    public static final class Effect {
        public final float x, y, radius;
        public float age;
        Effect(float x, float y, float radius) { this.x = x; this.y = y; this.radius = radius; }
    }
    /** Presentation-only dark pixel exhaust; it never collides or participates in damage. */
    public static final class RocketSmoke {
        static final float LIFETIME = .32f;
        public final float x, y;
        public float age;
        RocketSmoke(float x, float y) { this.x = x; this.y = y; }
    }
    /** Presentation data for one actual enemy-damage event; it has no collision or gameplay effect. */
    public static final class DamageNumber {
        public final float damage;
        public final float x;
        public float y, age;
        DamageNumber(float x, float y, float damage) { this.x = x; this.y = y; this.damage = damage; }
        public float alpha() { return clamp(1f - age / DAMAGE_NUMBER_LIFETIME, 0, 1); }
    }
    /** Presentation-only record for a completed hatchling fuse. */
    public static final class BossExplosion {
        static final float LIFETIME = .55f;
        public final float x, y;
        public float age;
        BossExplosion(float x, float y) { this.x = x; this.y = y; }
    }
    static final class TemporaryHeartRestore {
        float remaining;
        TemporaryHeartRestore(float remaining) { this.remaining = remaining; }
    }
}
