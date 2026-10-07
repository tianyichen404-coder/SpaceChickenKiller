package com.spacechickenkiller.game;

import com.badlogic.gdx.graphics.glutils.ShapeRenderer;

/** Shared procedural projectile material for current DEFAULT combat and Training. */
final class GameplayProjectileArt {
    private GameplayProjectileArt() { }

    static void drawDefaultPlayerProjectile(ShapeRenderer shapes, float x, float y) {
        shapes.setColor(.15f, .8f, 1f, .23f); shapes.rect(x - 6, y - 15, 12, 32);
        shapes.setColor(.55f, .98f, 1f, 1f); shapes.rect(x - 2, y - 12, 4, 26);
    }

    static void drawEnemyProjectile(ShapeRenderer shapes, float x, float y, float radius) {
        shapes.setColor(1f, .32f, .12f, .25f); shapes.circle(x, y, 12, 12);
        shapes.setColor(1f, .67f, .3f, 1f); shapes.circle(x, y, radius, 12);
        shapes.setColor(1f, .95f, .72f, 1f); shapes.circle(x, y, Math.min(3f, radius), 8);
    }
}
