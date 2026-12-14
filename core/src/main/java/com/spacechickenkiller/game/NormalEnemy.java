package com.spacechickenkiller.game;

/** Normal-only movement paths: fixed entry lanes, fly-bys and finite stop-and-shoot passes. */
public final class NormalEnemy implements NormalRocketTarget {
    public enum Kind { SCOUT, GUNNER, TANK, BOSS }
    public enum Path { HOLD, ASSAULT }
    public enum AssaultState { ENTRY, COMBAT, ADVANCE }
    public enum AssaultMotion { STRAFE, SWEEP }
    /** Normal Boss uses the same named phase patterns as the Roguelike commander. */
    public enum BossAttack { NONE, RADIAL, AIMED_BURST, WING_SALVO, SPIRAL }
    public static final float ASSAULT_ENTRY_SPEED = 150f;
    public static final float ASSAULT_HOLD_TIME = 6f;
    public static final float ASSAULT_ADVANCE_SPEED = 80f;
    public final Kind kind;
    final TankShield tankShield;
    public final Path path;
    public final float radius, size, maxHp, entryX, entryY, combatX, combatY;
    public final float assaultEntrySpeed, assaultHoldDuration, assaultAdvanceSpeed, horizontalAmplitude, horizontalFrequency;
    public final AssaultMotion assaultMotion;
    public float x, y, hp, age, fireCooldown = 1.2f, hitFlash;
    public int volleys;
    int sector;
    public AssaultState assaultState = AssaultState.ENTRY;
    public int bossPhase = 1, bossAttackIndex, bossAttackStep, bossSecondaryAttackStep;
    public float bossGateFloor, bossTransitionTimer, bossAttackTimer = 1.2f, bossSecondaryAttackTimer;
    public boolean bossGateActive;
    public BossAttack bossAttack = BossAttack.NONE, bossSecondaryAttack = BossAttack.NONE;

    NormalEnemy(NormalWave.Spawn spawn, int bossHealth) {
        kind = spawn.kind; path = spawn.path;
        radius = kind == Kind.BOSS ? 76 : kind == Kind.TANK ? 46 : kind == Kind.GUNNER ? 34 : 26;
        size = kind == Kind.BOSS ? 224 : kind == Kind.TANK ? 140 : kind == Kind.GUNNER ? 106 : 84;
        maxHp = kind == Kind.BOSS ? bossHealth : kind == Kind.TANK ? 230 : kind == Kind.GUNNER ? 80 : 24;
        tankShield = kind == Kind.TANK ? new TankShield(maxHp) : null;
        hp = maxHp; entryX = x = spawn.x;
        // Even the entire sprite begins above the viewport. No spawn can appear behind the player.
        entryY = y = NormalLevelController.HEIGHT + size / 2 + 20 + spawn.topOffset;
        combatX = spawn.combatX; combatY = spawn.combatY;
        assaultEntrySpeed = spawn.assaultEntrySpeed; assaultHoldDuration = spawn.assaultHoldDuration;
        assaultAdvanceSpeed = spawn.assaultAdvanceSpeed; horizontalAmplitude = spawn.horizontalAmplitude;
        horizontalFrequency = spawn.horizontalFrequency; assaultMotion = spawn.assaultMotion;
    }

    void update(float dt) {
        if (tankShield != null && hp > 0f) tankShield.update(dt);
        age += dt; fireCooldown -= dt; hitFlash = Math.max(0, hitFlash - dt);
        if (kind == Kind.BOSS) {
            float enterTime = (entryY - 705) / 125;
            if (age < enterTime) y = entryY - age * 125;
            else {
                float t = age - enterTime;
                x = entryX + (float)Math.sin(t * .62f) * 460;
                y = 705 + (float)Math.sin(t * .9f) * 22;
                if (sector == 2) {
                    x = entryX + 490 * (float)Math.sin(t * .68);
                    y -= 82 * (float)Math.pow(Math.sin(t * .68), 2);
                } else if (sector == 3) {
                    x = entryX + 440 * (float)Math.sin(t * .48);
                    y += 63 * (float)Math.sin(t * .96);
                } else if (sector == 4) {
                    x = entryX + 400 * (float)Math.sin(t * .55) + 82 * (float)Math.sin(t * 1.6);
                    y -= 85 * (float)Math.pow(Math.sin(t * .75), 2);
                } else if (sector == 5) {
                    x = entryX + (float)Math.tanh(1.6 * Math.sin(.47 * t)) * 475;
                    y -= 120 * (float)Math.pow(Math.sin(t * .94), 4);
                }
            }
        } else if (path == Path.ASSAULT) {
            float entryTime = (entryY - combatY) / assaultEntrySpeed;
            if (age < entryTime) {
                assaultState = AssaultState.ENTRY;
                float progress = age / entryTime;
                x = entryX + (combatX - entryX) * progress;
                y = entryY - age * assaultEntrySpeed;
            } else {
                float combatAge = age - entryTime;
                float phase = combatAge * horizontalFrequency;
                float wave = assaultMotion == AssaultMotion.SWEEP
                    ? (float)(Math.sin(phase) * .78f + Math.sin(phase * .5f) * .22f)
                    : (float)Math.sin(phase);
                x = NormalLevelController.clamp(combatX + wave * horizontalAmplitude, size / 2 + 20, NormalLevelController.WIDTH - size / 2 - 20);
                if (combatAge < assaultHoldDuration) {
                    assaultState = AssaultState.COMBAT;
                    y = combatY;
                } else {
                    assaultState = AssaultState.ADVANCE;
                    y = combatY - (combatAge - assaultHoldDuration) * assaultAdvanceSpeed;
                }
            }
        } else if (path == Path.HOLD) {
            float stopY = kind == Kind.TANK ? 640 : 685;
            float enterTime = (entryY - stopY) / 150;
            float holdTime = kind == Kind.TANK ? 9 : 6;
            if (age < enterTime) y = entryY - age * 150;
            else {
                float t = age - enterTime;
                x = entryX + (float)Math.sin(t * .9f) * (kind == Kind.TANK ? 100 : 135);
                y = stopY - Math.max(0, t - holdTime) * 190;
            }
        }
    }

    boolean canShoot() { return y + radius < NormalLevelController.HEIGHT && y > 100; }
    /** Clamped presentation helpers keep world health UI valid through the death/removal frame. */
    float healthFraction() { return NormalLevelController.clamp(hp / maxHp, 0, 1); }
    int displayedHealth() { return Math.max(0, Math.min(Math.round(maxHp), Math.round(hp))); }
    boolean breachedDefenseLine() { return kind != Kind.BOSS && y - radius <= NormalLevelController.BOTTOM_DEFENSE_LINE_Y; }
    boolean escaped() { return kind != Kind.BOSS && (y + size / 2 < 0 || x + size / 2 < 0 || x - size / 2 > NormalLevelController.WIDTH); }
    @Override public float rocketTargetX() { return x; }
    @Override public float rocketTargetY() { return y; }
    @Override public float rocketTargetRadius() { return radius; }
    @Override public boolean rocketTargetAlive() { return hp > 0f; }
}
