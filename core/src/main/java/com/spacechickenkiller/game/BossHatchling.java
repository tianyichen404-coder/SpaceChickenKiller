package com.spacechickenkiller.game;

/** Shared IRON BEAK minion: chases, telegraphs, then explodes; never shoots or grants rewards. */
final class BossHatchling implements NormalRocketTarget {
    static final float MAX_HP = 12f;
    static final float SPEED = 242f;
    static final float RADIUS = 15f;
    static final float RENDER_SIZE = 50f;
    static final float CHASE_DURATION = 3f;
    static final float FUSE_WARNING_DURATION = .6f;
    static final float EXPLOSION_RADIUS = 110f;
    static final float TEMPORARY_HEART_DURATION = 3f;

    final int id;
    float x, y, hp = MAX_HP, age, hitFlash;

    BossHatchling(float x, float y) {
        this(0, x, y);
    }

    BossHatchling(int id, float x, float y) {
        this.id = id;
        this.x = x;
        this.y = y;
    }

    void update(float dt, float targetX, float targetY) {
        age += dt;
        hitFlash = Math.max(0f, hitFlash - dt);
        float dx = targetX - x, dy = targetY - y;
        float length = (float)Math.sqrt(dx * dx + dy * dy);
        if (length > .0001f) {
            x += dx / length * SPEED * dt;
            y += dy / length * SPEED * dt;
        }
    }

    float healthFraction() { return NormalLevelController.clamp(hp / MAX_HP, 0f, 1f); }
    int displayedHealth() { return Math.max(0, Math.min(Math.round(MAX_HP), Math.round(hp))); }
    float fuseProgress() {
        return NormalLevelController.clamp((age - (CHASE_DURATION - FUSE_WARNING_DURATION)) / FUSE_WARNING_DURATION, 0f, 1f);
    }
    boolean readyToExplode() { return age >= CHASE_DURATION; }
    @Override public float rocketTargetX() { return x; }
    @Override public float rocketTargetY() { return y; }
    @Override public float rocketTargetRadius() { return RADIUS; }
    @Override public boolean rocketTargetAlive() { return hp > 0f && !readyToExplode(); }
}
