package com.spacechickenkiller.game;

import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Array;

/** Default-character ability: staggered expanding rings from the cast origin, reusable outside the tutorial. */
public class RadialBarrageAbility {
    public static final int RING_COUNT = 4;
    public static final int PROJECTILES_PER_RING = 64;
    public static final float RING_INTERVAL = .12f;
    private static final float RING_SPEED = 880f, RING_LIFETIME = 1.65f;
    private final Array<Ring> rings = new Array<>();
    private final Array<TutorialEnemy> destroyedTargets = new Array<>();
    private final Vector2 origin = new Vector2();
    private float nextRingElapsed;
    private int ringsEmitted;
    private boolean castActive;

    public void cast(float worldX, float worldY) {
        origin.set(worldX, worldY);
        rings.clear();
        ringsEmitted = 0;
        nextRingElapsed = 0f;
        castActive = true;
        emitRing();
    }

    /** Creates a READY, non-emitting ability state; construction and restart must never create rings. */
    public void reset() {
        rings.clear();
        ringsEmitted = 0;
        nextRingElapsed = 0f;
        castActive = false;
    }

    /** Returns targets killed by an expanding radial damage front this frame. */
    public Array<TutorialEnemy> update(float delta, Array<TutorialEnemy> targets) {
        destroyedTargets.clear();
        if (!castActive) return destroyedTargets;
        nextRingElapsed += delta;
        while (ringsEmitted < RING_COUNT && nextRingElapsed >= RING_INTERVAL) {
            nextRingElapsed -= RING_INTERVAL;
            emitRing();
        }
        for (int ringIndex = rings.size - 1; ringIndex >= 0; ringIndex--) {
            Ring ring = rings.get(ringIndex);
            float previousRadius = ring.getRadius();
            ring.age += delta;
            float radius = ring.getRadius();
            for (TutorialEnemy target : targets) {
                if (target.type != TutorialEnemy.Type.ABILITY_TRAINING || ring.hitTargets.contains(target, true)) continue;
                float distance = target.position.dst(origin);
                if (distance - target.radius <= radius && distance + target.radius >= previousRadius) {
                    ring.hitTargets.add(target);
                    if (target.damage(1) && !destroyedTargets.contains(target, true)) destroyedTargets.add(target);
                }
            }
            if (ring.age >= RING_LIFETIME) rings.removeIndex(ringIndex);
        }
        if (ringsEmitted >= RING_COUNT && rings.size == 0) castActive = false;
        return destroyedTargets;
    }

    public void draw(ShapeRenderer shapes) {
        for (Ring ring : rings) {
            float radius = ring.getRadius();
            float alpha = MathUtils.clamp(1f - ring.age / RING_LIFETIME, 0f, 1f);
            shapes.setColor(.22f, .92f, 1f, .88f * alpha);
            for (int i = 0; i < PROJECTILES_PER_RING; i++) {
                float angle = ring.angularOffset + 360f * i / PROJECTILES_PER_RING;
                float x = origin.x + MathUtils.cosDeg(angle) * radius;
                float y = origin.y + MathUtils.sinDeg(angle) * radius;
                shapes.circle(x, y, 5f, 8);
            }
        }
        if (ringsEmitted > 0 && nextRingElapsed < .25f) {
            shapes.setColor(.55f, .97f, 1f, .65f);
            shapes.circle(origin.x, origin.y, 34f + nextRingElapsed * 80f, 20);
        }
    }

    public boolean isActive() {
        return castActive;
    }

    private void emitRing() {
        rings.add(new Ring(ringsEmitted * 3f));
        ringsEmitted++;
    }

    private static class Ring {
        final float angularOffset;
        final Array<TutorialEnemy> hitTargets = new Array<>();
        float age;
        Ring(float angularOffset) { this.angularOffset = angularOffset; }
        // Radius is derived on demand so hit testing and rendering stay exactly synchronized.
        float getRadius() { return age * RING_SPEED; }
    }
}
