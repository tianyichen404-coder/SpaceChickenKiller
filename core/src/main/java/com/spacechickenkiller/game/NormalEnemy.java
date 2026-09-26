package com.spacechickenkiller.game;

/** Normal-only movement paths: fixed entry lanes, fly-bys and finite stop-and-shoot passes. */
public final class NormalEnemy {
    public enum Kind { SCOUT, GUNNER, TANK, BOSS }
    public enum Path { STRAIGHT, DIAGONAL_LEFT, DIAGONAL_RIGHT, SWEEP, HOLD }
    public final Kind kind;
    public final Path path;
    public final float radius, size, maxHp, entryX, entryY;
    public float x, y, hp, age, fireCooldown = 1.2f, hitFlash;
    public int volleys;

    NormalEnemy(NormalWave.Spawn spawn, int bossHealth) {
        kind = spawn.kind; path = spawn.path;
        radius = kind == Kind.BOSS ? 76 : kind == Kind.TANK ? 46 : kind == Kind.GUNNER ? 34 : 26;
        size = kind == Kind.BOSS ? 224 : kind == Kind.TANK ? 140 : kind == Kind.GUNNER ? 106 : 84;
        maxHp = kind == Kind.BOSS ? bossHealth : kind == Kind.TANK ? 230 : kind == Kind.GUNNER ? 80 : 24;
        hp = maxHp; entryX = x = spawn.x;
        // Even the entire sprite begins above the viewport. No spawn can appear behind the player.
        entryY = y = NormalLevelController.HEIGHT + size / 2 + 20 + spawn.topOffset;
    }

    void update(float dt) {
        age += dt; fireCooldown -= dt; hitFlash = Math.max(0, hitFlash - dt);
        if (kind == Kind.BOSS) {
            float enterTime = (entryY - 705) / 125;
            if (age < enterTime) y = entryY - age * 125;
            else {
                float t = age - enterTime;
                x = entryX + (float)Math.sin(t * .62f) * 460;
                y = 705 + (float)Math.sin(t * .9f) * 22;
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
        } else {
            y = entryY - age * (path == Path.SWEEP ? 180 : 210);
            if (path == Path.DIAGONAL_LEFT) x = entryX - age * 92;
            if (path == Path.DIAGONAL_RIGHT) x = entryX + age * 92;
            if (path == Path.SWEEP) x = entryX + (float)Math.sin(age * 1.6f) * 145;
        }
    }

    boolean canShoot() { return y + radius < NormalLevelController.HEIGHT && y > 100; }
    boolean escaped() { return kind != Kind.BOSS && (y + size / 2 < 0 || x + size / 2 < 0 || x - size / 2 > NormalLevelController.WIDTH); }
}
