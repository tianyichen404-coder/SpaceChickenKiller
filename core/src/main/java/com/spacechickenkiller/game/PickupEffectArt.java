package com.spacechickenkiller.game;

import com.badlogic.gdx.graphics.glutils.ShapeRenderer;

/** Shared lightweight feedback for Shield and EMP; call inside a blended Filled pass. */
final class PickupEffectArt {
    static final float EMP_MAX_RADIUS = 1900f;
    private static final int EMP_RING_SEGMENTS = 96;
    private PickupEffectArt() { }

    static void draw(ShapeRenderer shapes, PickupBuffState buffs, float x, float y, float elapsed) {
        if (buffs.shieldActive()) {
            float pulse = 1f + .035f * (float)Math.sin(elapsed * 6f);
            shapes.setColor(.12f, .82f, 1f, .10f);
            shapes.circle(x, y, 55f * pulse, 28);
            shapes.setColor(.42f, .94f, 1f, .26f);
            shapes.circle(x, y, 49f * pulse, 28);
        }
        if (buffs.shieldBreakTime() > 0f) {
            float progress = 1f - buffs.shieldBreakTime() / PickupBuffState.SHIELD_BREAK_DURATION;
            shapes.setColor(.72f, .98f, 1f, (1f - progress) * .24f);
            shapes.circle(x, y, 50f + progress * 42f, 28);
        }
        if (buffs.empPulseTime() > 0f) {
            float progress = 1f - buffs.empPulseTime() / PickupBuffState.EMP_PULSE_DURATION;
            float radius = 24f + progress * (EMP_MAX_RADIUS - 24f);
            // Keep the wave readable across most of the screen, then feather it out near the edge.
            float alpha = progress < .78f ? 1f : Math.max(0f, 1f - (progress - .78f) / .22f);
            shapes.setColor(.22f, .94f, 1f, alpha * .18f);
            ring(shapes, buffs.empPulseX(), buffs.empPulseY(), radius, 10f);
            shapes.setColor(.78f, 1f, 1f, alpha * .62f);
            ring(shapes, buffs.empPulseX(), buffs.empPulseY(), radius, 3f);
        }
    }

    private static void ring(ShapeRenderer shapes, float x, float y, float radius, float thickness) {
        float previousX = x + radius, previousY = y;
        for (int i = 1; i <= EMP_RING_SEGMENTS; i++) {
            double angle = Math.PI * 2d * i / EMP_RING_SEGMENTS;
            float nextX = x + (float)Math.cos(angle) * radius;
            float nextY = y + (float)Math.sin(angle) * radius;
            shapes.rectLine(previousX, previousY, nextX, nextY, thickness);
            previousX = nextX;
            previousY = nextY;
        }
    }
}
