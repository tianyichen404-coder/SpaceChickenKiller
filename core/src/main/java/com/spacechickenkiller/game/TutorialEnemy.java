package com.spacechickenkiller.game;

import com.badlogic.gdx.math.Vector2;

/** Reusable geometric enemy data and simple tutorial behaviour. */
public class TutorialEnemy extends DamageableTarget {
    static final float CHASER_STANDOFF_PADDING = 45f;
    public enum Type { CHASER, SHOOTER, ABILITY_TRAINING }
    public final Type type;
    public final float moveSpeed;
    private final float fireInterval;
    private final Vector2 direction = new Vector2();
    private float fireCooldown;
    private float visualAlpha = 1f;
    private float fadeInDuration;
    private float fadeInElapsed;

    public TutorialEnemy(Type type, float radius, int health, float moveSpeed, float fireInterval) {
        super(radius, health);
        this.type = type;
        this.moveSpeed = moveSpeed;
        this.fireInterval = fireInterval;
        fireCooldown = fireInterval;
    }
    /** Lets the dedicated health-tutorial Shooter demonstrate danger on its first visible update. */
    public void beginFiringImmediately() {
        if (type == Type.SHOOTER) fireCooldown = 0f;
    }
    /** Used only for deliberate cinematic spawns; ordinary enemies remain fully visible. */
    public void beginFadeIn(float duration) {
        visualAlpha = 0f;
        fadeInDuration = Math.max(.001f, duration);
        fadeInElapsed = 0f;
    }
    public float getVisualAlpha() { return visualAlpha; }
    /** @return true if a Shooter should emit one non-homing projectile this frame. */
    public boolean update(Vector2 player, float delta, boolean visibleToPlayer) {
        if (visualAlpha < 1f) {
            fadeInElapsed += delta;
            visualAlpha = Math.min(1f, fadeInElapsed / fadeInDuration);
        }
        direction.set(player).sub(position);
        float distance = direction.len();
        if (distance > .001f) direction.scl(1f / distance);
        if (type == Type.CHASER) {
            // Keep scripted chasers far enough from the ship for its real twin wing hardpoints
            // to converge on their hit radius instead of starting just outside it after overlap.
            float travel = Math.min(moveSpeed * delta, Math.max(0f, distance - radius - CHASER_STANDOFF_PADDING));
            position.mulAdd(direction, travel);
        } else if (type == Type.SHOOTER || type == Type.ABILITY_TRAINING) {
            position.mulAdd(direction, moveSpeed * delta);
        }
        if (type != Type.SHOOTER || !visibleToPlayer) return false;
        fireCooldown -= delta;
        if (fireCooldown > 0f) return false;
        fireCooldown = fireInterval;
        return true;
    }
}
