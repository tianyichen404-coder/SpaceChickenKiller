package com.spacechickenkiller.game;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.Disposable;
import java.util.ArrayList;
import java.util.List;

/**
 * Training's presentation-only bridge to the current gameplay materials.
 * Its player source is explicitly the shared DEFAULT definition, never roster-selected.
 */
final class TrainingVisualArt implements Disposable {
    static final NormalCharacter TRAINING_CHARACTER = TrainingCharacterPolicy.resolveForTraining(null);
    static final String GAMEPLAY_BACKGROUND_PATH = NormalLevelDefinition.level1().background;
    static final String DEFAULT_IDLE_PATH = NormalCharacterArt.forCharacter(TRAINING_CHARACTER).idlePath;
    static final String DEFAULT_SHOOT_PATH = NormalCharacterArt.forCharacter(TRAINING_CHARACTER).shootPath;
    private static final int FRAME_WIDTH = 40, FRAME_HEIGHT = 48;
    private static final float PLAYER_WIDTH = NormalLevelArt.PLAYER_RENDER_WIDTH;
    private static final float PLAYER_HEIGHT = NormalLevelArt.PLAYER_RENDER_HEIGHT;
    private final List<Texture> textures = new ArrayList<>();
    private final TextureRegion background;
    private float exhaustTime;
    private final EnemyExhaustArt[] exhaust = new EnemyExhaustArt[4];
    private final TextureRegion[] enemies = new TextureRegion[RogueRun.Kind.values().length];
    private final Animation<TextureRegion> idle, left, right, shoot, hit, destroy;

    TrainingVisualArt() {
        NormalCharacterArt art = NormalCharacterArt.forCharacter(TRAINING_CHARACTER);
        try {
            idle = pixelAnimation(art.idlePath, NormalCharacterArt.IDLE_FRAME_DURATION, art.idleFrameCount, Animation.PlayMode.LOOP);
            left = pixelAnimation(art.leftPath, NormalCharacterArt.BANK_FRAME_DURATION, 4, Animation.PlayMode.LOOP);
            right = pixelAnimation(art.rightPath, NormalCharacterArt.BANK_FRAME_DURATION, 4, Animation.PlayMode.LOOP);
            shoot = pixelAnimation(art.shootPath, art.shootFrameDuration, 4, Animation.PlayMode.LOOP);
            hit = pixelAnimation(art.hitPath, NormalCharacterArt.HIT_FRAME_DURATION, 2, Animation.PlayMode.LOOP);
            destroy = pixelAnimation(art.destroyPath, NormalCharacterArt.DESTROY_FRAME_DURATION, 8, Animation.PlayMode.NORMAL);
            background = smoothRegion(GAMEPLAY_BACKGROUND_PATH);
            enemies[RogueRun.Kind.CHASER.ordinal()] = smoothRegion("art/v0.3.0/chicken-scout.png");
            enemies[RogueRun.Kind.SHOOTER.ordinal()] = smoothRegion("art/v0.3.0/chicken-gunner.png");
            enemies[RogueRun.Kind.TANK.ordinal()] = smoothRegion("art/v0.3.0/chicken-tank.png");
            enemies[RogueRun.Kind.BOSS.ordinal()] = smoothRegion("art/v0.3.0/chicken-commander.png");
            for (int i = 0; i < enemies.length; i++) exhaust[i] = new EnemyExhaustArt(enemies[i], i);
        } catch (RuntimeException error) { dispose(); throw error; }
    }

    void background(SpriteBatch batch, OrthographicCamera camera, float elapsed) {
        exhaustTime = elapsed;
        float viewHeight = camera.viewportHeight * camera.zoom;
        float drawHeight = Math.max(viewHeight * 1.25f, 1125f);
        float drawWidth = drawHeight * background.getRegionWidth() / background.getRegionHeight();
        float x = camera.position.x - drawWidth / 2f + (float)Math.sin(elapsed * .06f) * 22f;
        float y = camera.position.y - drawHeight / 2f + (float)Math.cos(elapsed * .05f) * 16f;
        batch.setColor(.40f, .46f, .60f, 1f);
        batch.draw(background, x, y, drawWidth, drawHeight);
        batch.setColor(Color.WHITE);
    }

    void drawDefaultPlayer(SpriteBatch batch, float x, float y, float stateTime, float horizontalMovement,
                           boolean firing, boolean damaged, boolean destroyed, float destroyTime) {
        Animation<TextureRegion> animation;
        float time;
        if (destroyed) { animation = destroy; time = destroyTime; }
        else if (damaged) { animation = hit; time = stateTime; }
        else if (horizontalMovement < -.0001f) { animation = left; time = stateTime; }
        else if (horizontalMovement > .0001f) { animation = right; time = stateTime; }
        else if (firing) { animation = shoot; time = stateTime; }
        else { animation = idle; time = stateTime; }
        batch.draw(animation.getKeyFrame(Math.max(0f, time)), x - PLAYER_WIDTH / 2f, y - PLAYER_HEIGHT / 2f,
            PLAYER_WIDTH, PLAYER_HEIGHT);
    }

    void drawTutorialEnemy(SpriteBatch batch, RogueRun.Kind kind, float x, float y, float size,
                           float facingDegrees, float alpha) {
        batch.setColor(1f, 1f, 1f, alpha);
        exhaust[kind.ordinal()].draw(batch, x, y, size, facingDegrees - 90f, exhaustTime, kind.ordinal() * 1.7f);
        batch.setColor(Color.WHITE);
    }

    private TextureRegion smoothRegion(String path) {
        Texture texture = new Texture(Gdx.files.internal(path), true);
        textures.add(texture);
        texture.setFilter(Texture.TextureFilter.MipMapLinearLinear, Texture.TextureFilter.Linear);
        texture.setWrap(Texture.TextureWrap.ClampToEdge, Texture.TextureWrap.ClampToEdge);
        return new TextureRegion(texture);
    }

    private Animation<TextureRegion> pixelAnimation(String path, float duration, int frames, Animation.PlayMode playMode) {
        Texture texture = new Texture(Gdx.files.internal(path), false);
        textures.add(texture);
        texture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        if (texture.getWidth() != FRAME_WIDTH * frames || texture.getHeight() != FRAME_HEIGHT)
            throw new IllegalArgumentException("Unexpected Training player sheet dimensions: " + path);
        TextureRegion[] regions = TextureRegion.split(texture, FRAME_WIDTH, FRAME_HEIGHT)[0];
        Animation<TextureRegion> animation = new Animation<>(duration, regions);
        animation.setPlayMode(playMode);
        return animation;
    }

    @Override public void dispose() { for (Texture texture : textures) texture.dispose(); textures.clear(); }
}
