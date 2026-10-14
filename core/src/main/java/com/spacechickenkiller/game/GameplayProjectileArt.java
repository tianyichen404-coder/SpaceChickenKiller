package com.spacechickenkiller.game;

import com.badlogic.gdx.graphics.glutils.ShapeRenderer;

/** Shared expedition-style projectile material for Training and other directional combat previews. */
final class GameplayProjectileArt {
    static final float FRIENDLY_TRAIL_LENGTH = 12f;
    static final float FRIENDLY_TRAIL_WIDTH = 3f;

    private GameplayProjectileArt() { }

    /** Matches the Roguelike friendly shot: glow, velocity-aligned trail, then a bright core. */
    static void drawFriendlyProjectile(ShapeRenderer shapes, float x, float y, float velocityX, float velocityY) {
        shapes.setColor(.15f, .8f, 1f, .24f); shapes.circle(x, y, 8f, 12);
        float length = (float)Math.sqrt(velocityX * velocityX + velocityY * velocityY);
        if (length > 0f) {
            shapes.setColor(.18f, .84f, 1f, 1f);
            shapes.rectLine(trailStartX(x, velocityX, length), trailStartY(y, velocityY, length),
                x, y, FRIENDLY_TRAIL_WIDTH);
        }
        shapes.setColor(.83f, .97f, 1f, 1f); shapes.circle(x, y, 3f, 8);
    }

    static float trailStartX(float x, float velocityX, float velocityLength) {
        return velocityLength > 0f ? x - velocityX / velocityLength * FRIENDLY_TRAIL_LENGTH : x;
    }

    static float trailStartY(float y, float velocityY, float velocityLength) {
        return velocityLength > 0f ? y - velocityY / velocityLength * FRIENDLY_TRAIL_LENGTH : y;
    }

    /** Hostile expedition shots are radial glow cores in the current game style. */
    static void drawEnemyProjectile(ShapeRenderer shapes, float x, float y, float radius) {
        shapes.setColor(1f, .32f, .12f, .25f); shapes.circle(x, y, 12, 12);
        shapes.setColor(1f, .67f, .3f, 1f); shapes.circle(x, y, radius, 12);
        shapes.setColor(1f, .95f, .72f, 1f); shapes.circle(x, y, Math.min(3f, radius), 8);
    }
}
