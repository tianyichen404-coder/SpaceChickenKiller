package com.spacechickenkiller.game;

import com.badlogic.gdx.math.Vector2;

/** Minimal non-homing enemy projectile for reusable player-damage collision. */
public class EnemyProjectile {
    public final Vector2 position = new Vector2();
    public final Vector2 velocity = new Vector2();
    public final float radius;
    public float life;
    public EnemyProjectile(float radius) { this.radius = radius; }
}
