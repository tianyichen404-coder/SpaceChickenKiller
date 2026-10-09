package com.spacechickenkiller.game;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.Disposable;

/** Owns the expedition art; the simulation and tutorial do not depend on these textures. */
final class RogueArt implements Disposable {
    static final String ROOT = "art/v0.3.0/";
    private final Texture[] textures = new Texture[6];
    private final TextureRegion player;
    private final TextureRegion[] enemies = new TextureRegion[RogueRun.Kind.values().length];
    private final TextureRegion background;
    private int loaded;
    private float exhaustTime;
    private final EnemyExhaustArt[] exhaust = new EnemyExhaustArt[4];

    RogueArt() {
        try {
            player = load("player.png");
            enemies[RogueRun.Kind.CHASER.ordinal()] = load("chicken-scout.png");
            enemies[RogueRun.Kind.SHOOTER.ordinal()] = load("chicken-gunner.png");
            enemies[RogueRun.Kind.TANK.ordinal()] = load("chicken-tank.png");
            enemies[RogueRun.Kind.BOSS.ordinal()] = load("chicken-commander.png");
            background = load("expedition-nebula.jpg");
            for (int i = 0; i < enemies.length; i++) exhaust[i] = new EnemyExhaustArt(enemies[i], i);
        } catch (RuntimeException error) {
            dispose();
            throw error;
        }
    }

    private TextureRegion load(String name) {
        Texture texture = new Texture(Gdx.files.internal(ROOT + name), true);
        textures[loaded++] = texture;
        // Mipmaps keep the detailed source art stable at small gameplay sizes.
        texture.setFilter(Texture.TextureFilter.MipMapLinearLinear, Texture.TextureFilter.Linear);
        texture.setWrap(Texture.TextureWrap.ClampToEdge, Texture.TextureWrap.ClampToEdge);
        return new TextureRegion(texture);
    }

    void exhaustTime(float elapsed) { exhaustTime = elapsed; }

    void background(SpriteBatch batch, float cameraX, float cameraY) {
        // A padded image drifts at 15% of the foreground speed, without stretching or tile seams.
        float width = 1960, height = width * background.getRegionHeight() / background.getRegionWidth();
        float x = cameraX - width / 2 - (cameraX - RogueRun.ARENA_W / 2) * .15f;
        float y = cameraY - height / 2 - (cameraY - RogueRun.ARENA_H / 2) * .15f;
        batch.setColor(.82f, .88f, 1, 1);
        batch.draw(background, x, y, width, height);
        batch.setColor(Color.WHITE);
    }

    void player(SpriteBatch batch, float x, float y, float radians) {
        ship(batch, player, x, y, 64, radians);
    }

    void enemy(SpriteBatch batch, RogueRun.Enemy enemy, float targetX, float targetY) {
        float angle = (float)Math.atan2(targetY - enemy.y, targetX - enemy.x);
        float size = enemy.radius * (enemy.kind == RogueRun.Kind.BOSS ? 2.8f : 2.6f);
        exhaust[enemy.kind.ordinal()].draw(batch, enemy.x, enemy.y, size, angle * 180f / (float)Math.PI - 90f, exhaustTime, enemy.id * 1.73f);
    }

    /** Training reuses the exact v0.3.0 textures, filtering, centering, and sprite-facing convention. */
    void drawTutorialPlayer(SpriteBatch batch, float x, float y, float facingDegrees) {
        shipDegrees(batch, player, x, y, 64f, facingDegrees, 1f);
    }

    /** Supports the Training role-to-art mapping without giving its simulation any Roguelike behaviour. */
    void drawTutorialEnemy(SpriteBatch batch, RogueRun.Kind kind, float x, float y, float size, float facingDegrees, float alpha) {
        batch.setColor(1f, 1f, 1f, alpha);
        exhaust[kind.ordinal()].draw(batch, x, y, size, facingDegrees - 90f, exhaustTime, kind.ordinal() * 1.7f);
        batch.setColor(Color.WHITE);
    }

    private void ship(SpriteBatch batch, TextureRegion region, float x, float y, float size, float radians) {
        // Every source sprite faces up; the simulation's zero angle faces right.
        batch.draw(region, x - size / 2, y - size / 2, size / 2, size / 2,
            size, size, 1, 1, radians * 180f / (float)Math.PI - 90);
    }

    private void shipDegrees(SpriteBatch batch, TextureRegion region, float x, float y, float size, float facingDegrees, float alpha) {
        batch.setColor(1f, 1f, 1f, alpha);
        batch.draw(region, x - size / 2, y - size / 2, size / 2, size / 2, size, size, 1f, 1f, facingDegrees - 90f);
        batch.setColor(Color.WHITE);
    }

    @Override public void dispose() {
        for (int i = 0; i < loaded; i++) textures[i].dispose();
        loaded = 0;
    }
}
