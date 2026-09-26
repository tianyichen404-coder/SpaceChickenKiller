package com.spacechickenkiller.game;

import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;

/** Small world-space recovery item; its collision radius is independent from the glowing sprite. */
public class HeartPickup {
    public static final float RADIUS = 24f;
    public final Vector2 position = new Vector2();
    private float elapsed;

    public HeartPickup(float x, float y) {
        position.set(x, y);
    }

    /** Advances only with active battle simulation, so the bob freezes while paused/presented. */
    public void update(float delta) {
        elapsed += delta;
    }

    public float getDisplayY() {
        return position.y + MathUtils.sin(elapsed * 3.2f) * 9f;
    }

    public float getPulse() {
        return .96f + MathUtils.sin(elapsed * 4f) * .04f;
    }
}
