package com.spacechickenkiller.game;

import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Vector2;

/** Shared spatial conventions for Roguelike gameplay spaces and its guided tutorial. */
final class RoguelikeWorld {
    static final float VIEW_WIDTH = 1600f;
    static final float VIEW_HEIGHT = 900f;
    static final float CAMERA_FOLLOW_RATE = 8f;

    private RoguelikeWorld() { }

    static float aimAngle(float playerX, float playerY, float targetX, float targetY) {
        return (float)Math.atan2(targetY - playerY, targetX - playerX);
    }

    static void clampInsideArena(Vector2 position, float radius) {
        position.x = RogueRun.clamp(position.x, radius, RogueRun.ARENA_W - radius);
        position.y = RogueRun.clamp(position.y, radius, RogueRun.ARENA_H - radius);
    }

    static boolean isOutsideArena(Vector2 position, float margin) {
        return position.x < -margin || position.x > RogueRun.ARENA_W + margin
            || position.y < -margin || position.y > RogueRun.ARENA_H + margin;
    }

    /** Same follow and clamp policy used by the expedition battle screen. */
    static void followCamera(OrthographicCamera camera, float targetX, float targetY, boolean cameraLock, float delta) {
        float follow = cameraLock ? 1f : 1f - (float)Math.exp(-CAMERA_FOLLOW_RATE * Math.min(delta, .1f));
        camera.position.x += (targetX - camera.position.x) * follow;
        camera.position.y += (targetY - camera.position.y) * follow;
        float halfWidth = camera.viewportWidth * camera.zoom * .5f;
        float halfHeight = camera.viewportHeight * camera.zoom * .5f;
        camera.position.x = RogueRun.clamp(camera.position.x, halfWidth, RogueRun.ARENA_W - halfWidth);
        camera.position.y = RogueRun.clamp(camera.position.y, halfHeight, RogueRun.ARENA_H - halfHeight);
    }

    /** Draw inside an active filled ShapeRenderer pass. */
    static void drawForeground(ShapeRenderer shapes) {
        for (int i = 0; i < 160; i++) {
            float x = i * 997 % 3000, y = i * 541 % 2200;
            shapes.setColor(.45f, .65f, .82f, .25f + i % 3 * .08f);
            shapes.circle(x, y, i % 7 == 0 ? 1.7f : .8f, 6);
        }
        shapes.setColor(.2f, .7f, .9f, .4f);
        shapes.rect(0f, 0f, RogueRun.ARENA_W, 3f);
        shapes.rect(0f, RogueRun.ARENA_H - 3f, RogueRun.ARENA_W, 3f);
        shapes.rect(0f, 0f, 3f, RogueRun.ARENA_H);
        shapes.rect(RogueRun.ARENA_W - 3f, 0f, 3f, RogueRun.ARENA_H);
    }
}
