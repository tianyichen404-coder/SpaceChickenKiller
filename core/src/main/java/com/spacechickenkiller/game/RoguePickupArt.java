package com.spacechickenkiller.game;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;

/** Exact shared vector identity for Roguelike XP crystals and Run Coin pickups. */
final class RoguePickupArt {
    private RoguePickupArt() { }

    /**
     * Owns the complete pickup layer so each mode composites the translucent halo
     * with the same alpha state immediately before it is drawn.
     */
    static void drawPass(ShapeRenderer shapes, Iterable<RogueRun.Pickup> pickups) {
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        for (RogueRun.Pickup pickup : pickups) draw(shapes, pickup);
        shapes.end();
    }

    private static void draw(ShapeRenderer shapes, RogueRun.Pickup pickup) {
        if (pickup.type == RogueRun.PickupType.HEART) return;
        float pulse = 1f + .12f * (float)Math.sin(pickup.age * 5f);
        if (pickup.type == RogueRun.PickupType.RUN_COIN) {
            shapes.setColor(1f, .65f, .12f, .16f);
            shapes.circle(pickup.x, pickup.y, 16f * pulse, 16);
            shapes.setColor(1f, .71f, .11f, 1f);
            shapes.circle(pickup.x, pickup.y, 8f, 8);
            shapes.setColor(1f, .95f, .63f, 1f);
            shapes.triangle(pickup.x, pickup.y + 4.5f, pickup.x - 3.5f, pickup.y, pickup.x, pickup.y - 4.5f);
            shapes.triangle(pickup.x, pickup.y + 4.5f, pickup.x + 3.5f, pickup.y, pickup.x, pickup.y - 4.5f);
        } else {
            shapes.setColor(.2f, 1f, .7f, .15f);
            shapes.circle(pickup.x, pickup.y, 16f * pulse, 16);
            shapes.setColor(.3f, 1f, .73f, 1f);
            shapes.triangle(pickup.x, pickup.y + 8f, pickup.x - 6f, pickup.y, pickup.x + 6f, pickup.y);
            shapes.triangle(pickup.x, pickup.y - 8f, pickup.x - 6f, pickup.y, pickup.x + 6f, pickup.y);
            shapes.setColor(.8f, 1f, .9f, 1f);
            shapes.triangle(pickup.x, pickup.y + 6f, pickup.x - 4f, pickup.y, pickup.x, pickup.y);
        }
    }
}
