package com.spacechickenkiller.game;

/** A normal-level bullet; it has no upgrade, currency or RogueRun state. */
public final class NormalProjectile {
    public final float vx, vy, radius, damage;
    public final boolean hostile, ability;
    public float x, y, life;

    NormalProjectile(float x, float y, float vx, float vy, float damage, boolean hostile, boolean ability) {
        this.x = x; this.y = y; this.vx = vx; this.vy = vy; this.damage = damage;
        this.hostile = hostile; this.ability = ability;
        radius = hostile ? 7 : ability ? 6 : 4;
        life = ability ? 1.65f : hostile ? 8 : 2;
    }

    void update(float dt) { x += vx * dt; y += vy * dt; life -= dt; }
    boolean expired() { return life <= 0 || x < -40 || x > 1640 || y < -40 || y > 1030; }
}
