package com.spacechickenkiller.game;

import com.badlogic.gdx.math.Vector2;

/** Tiny reusable target contract for projectile collision before real enemies exist. */
public class DamageableTarget {
    public final Vector2 position = new Vector2();
    public final float radius;
    private final int maxHealth;
    private int health;

    public DamageableTarget(float radius, int health) { this.radius = radius; this.maxHealth = health; this.health = health; }
    public boolean damage(int amount) { health = Math.max(0, health - Math.max(0, amount)); return health == 0; }
    public void setHealth(int value) { health = Math.max(0, Math.min(maxHealth, value)); }
    public int getHealth() { return health; }
    public int getMaxHealth() { return maxHealth; }
}
