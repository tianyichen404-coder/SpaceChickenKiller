package com.spacechickenkiller.game;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.utils.Disposable;
import java.util.ArrayList;
import java.util.List;

/**
 * Training's presentation-only bridge to the current gameplay materials.
 * Its player source is explicitly the shared DEFAULT definition, never roster-selected.
 */
final class TrainingVisualArt implements Disposable {
    static final NormalCharacter TRAINING_CHARACTER = TrainingCharacterPolicy.resolveForTraining(null);
    static final String GAMEPLAY_BACKGROUND_PATH = GameplayBackgroundArt.NEBULA_PATH;
    static final String DEFAULT_IDLE_PATH = NormalCharacterArt.forCharacter(TRAINING_CHARACTER).idlePath;
    static final String DEFAULT_SHOOT_PATH = NormalCharacterArt.forCharacter(TRAINING_CHARACTER).shootPath;
    private static final int FRAME_WIDTH = 40, FRAME_HEIGHT = 48;
    private static final float PLAYER_WIDTH = NormalLevelArt.PLAYER_RENDER_WIDTH;
    private static final float PLAYER_HEIGHT = NormalLevelArt.PLAYER_RENDER_HEIGHT;
    private final List<Texture> textures = new ArrayList<>();
    private final GameplayBackgroundArt background;
    private float exhaustTime;
    private TankArt tankArt;
    private final EnemyExhaustArt[] exhaust = new EnemyExhaustArt[4];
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
            background = new GameplayBackgroundArt();
            exhaust[RogueRun.Kind.CHASER.ordinal()] = EnemyExhaustArt.animated(pixelTexture("art/v0.3.0/enemies/chicken-scout.png"), RogueRun.Kind.CHASER.ordinal());
            exhaust[RogueRun.Kind.SHOOTER.ordinal()] = EnemyExhaustArt.animated(pixelTexture("art/v0.3.0/enemies/chicken-gunner.png"), RogueRun.Kind.SHOOTER.ordinal());
            tankArt = new TankArt();
            exhaust[RogueRun.Kind.BOSS.ordinal()] = EnemyExhaustArt.animated(pixelTexture("art/v0.3.0/enemies/chicken-commander.png"), RogueRun.Kind.BOSS.ordinal());
        } catch (RuntimeException error) { dispose(); throw error; }
    }

    void background(SpriteBatch batch, OrthographicCamera camera, float elapsed) {
        exhaustTime = elapsed;
        background.draw(batch, camera.position.x, camera.position.y, RogueRun.ARENA_W / 2f, RogueRun.ARENA_H / 2f);
    }

    void drawDefaultPlayer(SpriteBatch batch, float x, float y, float stateTime, float horizontalMovement,
                           boolean firing, boolean damaged, boolean destroyed, float destroyTime, float aimRadians) {
        Animation<TextureRegion> animation;
        float time;
        if (destroyed) { animation = destroy; time = destroyTime; }
        else if (damaged) { animation = hit; time = stateTime; }
        else if (horizontalMovement < -.0001f) { animation = left; time = stateTime; }
        else if (horizontalMovement > .0001f) { animation = right; time = stateTime; }
        else if (firing) { animation = shoot; time = stateTime; }
        else { animation = idle; time = stateTime; }
        TextureRegion frame = animation.getKeyFrame(Math.max(0f, time));
        // DEFAULT frames face up; use the same angle offset as Roguelike ships so nose == aim direction.
        batch.draw(frame, x - PLAYER_WIDTH / 2f, y - PLAYER_HEIGHT / 2f,
            PLAYER_WIDTH / 2f, PLAYER_HEIGHT / 2f, PLAYER_WIDTH, PLAYER_HEIGHT, 1f, 1f,
            aimRadians * MathUtils.radiansToDegrees - 90f);
    }

    void drawTutorialEnemy(SpriteBatch batch, RogueRun.Kind kind, float x, float y, float size,
                           float facingRadians, float alpha) {
        batch.setColor(1f, 1f, 1f, alpha);
        if (kind == RogueRun.Kind.TANK) tankArt.draw(batch, x, y, size, (TankShield)null, exhaustTime);
        else exhaust[kind.ordinal()].draw(batch, x, y, size, facingRadians * MathUtils.radiansToDegrees - 90f,
            exhaustTime, kind.ordinal() * 1.7f);
        batch.setColor(Color.WHITE);
    }

    private TextureRegion smoothRegion(String path) {
        Texture texture = new Texture(Gdx.files.internal(path), true);
        textures.add(texture);
        texture.setFilter(Texture.TextureFilter.MipMapLinearLinear, Texture.TextureFilter.Linear);
        texture.setWrap(Texture.TextureWrap.ClampToEdge, Texture.TextureWrap.ClampToEdge);
        return new TextureRegion(texture);
    }

    private Texture pixelTexture(String path) {
        Texture texture = new Texture(Gdx.files.internal(path), false);
        textures.add(texture);
        texture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        texture.setWrap(Texture.TextureWrap.ClampToEdge, Texture.TextureWrap.ClampToEdge);
        return texture;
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

    @Override public void dispose() {
        if (tankArt != null) tankArt.dispose();
        background.dispose();
        for (Texture texture : textures) texture.dispose();
        textures.clear();
    }
}
