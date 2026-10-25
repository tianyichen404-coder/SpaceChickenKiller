package com.spacechickenkiller.game;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.utils.Disposable;

/** Shared texture-backed materials for the DEFAULT bolt and regular hostile projectile. */
final class GameplayProjectileArt implements Disposable {
    static final String PIXEL_BOLT_PATH = "projectiles/player/pixel/player_bolt-travel.png";
    static final String ENEMY_EGG_PATH = "projectiles/enemy/enemy_egg-travel.png";
    static final int FRAME_WIDTH = 16, FRAME_HEIGHT = 24, FRAME_COUNT = 4;
    static final float FRAME_DURATION = .075f;
    /** Shared enemy-projectile presentation contract for Normal, Roguelike and Training. */
    static final float ENEMY_PROJECTILE_DISPLAY_SCALE = 1.6f;

    private final Texture playerBoltTexture;
    private final Texture enemyEggTexture;
    private final Animation<TextureRegion> playerBolt;
    private final Animation<TextureRegion> enemyEgg;

    GameplayProjectileArt() {
        playerBoltTexture = pixelTexture(PIXEL_BOLT_PATH);
        enemyEggTexture = pixelTexture(ENEMY_EGG_PATH);
        playerBolt = travelAnimation(playerBoltTexture, PIXEL_BOLT_PATH);
        enemyEgg = travelAnimation(enemyEggTexture, ENEMY_EGG_PATH);
    }

    /** DEFAULT/Roguelike shots retain their existing velocity-driven facing. */
    void drawFriendlyProjectile(SpriteBatch batch, float x, float y, float velocityX, float velocityY, float elapsed) {
        drawCentered(batch, playerBolt.getKeyFrame(elapsed), x, y, rotationForVelocity(velocityX, velocityY));
    }

    static float rotationForVelocity(float velocityX, float velocityY) {
        return velocityX == 0f && velocityY == 0f ? 0f
            : MathUtils.atan2(velocityY, velocityX) * MathUtils.radiansToDegrees - 90f;
    }

    /** Existing hostile shots had no rotation presentation, so the egg sheet stays upright. */
    void drawEnemyProjectile(SpriteBatch batch, float x, float y, float elapsed) {
        drawEnemyProjectile(batch, x, y, elapsed, 1f);
    }

    /** Visual-only scale keeps mode-specific readability separate from combat collision data. */
    void drawEnemyProjectile(SpriteBatch batch, float x, float y, float elapsed, float displayScale) {
        drawCentered(batch, enemyEgg.getKeyFrame(elapsed), x, y, 0f, displayScale);
    }

    private static Texture pixelTexture(String path) {
        Texture texture = new Texture(Gdx.files.internal(path), false);
        texture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        return texture;
    }

    private static Animation<TextureRegion> travelAnimation(Texture texture, String path) {
        if (texture.getWidth() != FRAME_WIDTH * FRAME_COUNT || texture.getHeight() != FRAME_HEIGHT)
            throw new IllegalArgumentException("Unexpected projectile travel sheet dimensions: " + path);
        Animation<TextureRegion> animation = new Animation<>(FRAME_DURATION,
            TextureRegion.split(texture, FRAME_WIDTH, FRAME_HEIGHT)[0]);
        animation.setPlayMode(Animation.PlayMode.LOOP);
        return animation;
    }

    private static void drawCentered(SpriteBatch batch, TextureRegion frame, float x, float y, float rotationDegrees) {
        drawCentered(batch, frame, x, y, rotationDegrees, 1f);
    }

    private static void drawCentered(SpriteBatch batch, TextureRegion frame, float x, float y, float rotationDegrees, float scale) {
        batch.draw(frame, x - FRAME_WIDTH / 2f, y - FRAME_HEIGHT / 2f,
            FRAME_WIDTH / 2f, FRAME_HEIGHT / 2f, FRAME_WIDTH, FRAME_HEIGHT, scale, scale, rotationDegrees);
    }

    @Override public void dispose() {
        playerBoltTexture.dispose();
        enemyEggTexture.dispose();
    }
}
