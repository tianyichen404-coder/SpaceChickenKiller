package com.spacechickenkiller.game;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.Disposable;

/** Expedition art composed from the shared character-art contract plus shared enemy/background assets. */
final class RogueArt implements Disposable {
    static final String ROOT = "art/v0.3.0/";
    static final float PLAYER_WIDTH = NormalLevelArt.PLAYER_RENDER_WIDTH;
    static final float PLAYER_HEIGHT = NormalLevelArt.PLAYER_RENDER_HEIGHT;
    static final float CRIMSON_ROCKET_HEIGHT = 31f;
    static final float CRIMSON_ROCKET_WIDTH = CRIMSON_ROCKET_HEIGHT
        * NormalCharacterArt.CRIMSON_ROCKET_SOURCE_WIDTH / NormalCharacterArt.CRIMSON_ROCKET_SOURCE_HEIGHT;

    private final Array<Texture> owned = new Array<>();
    private final GameplayBackgroundArt background;
    private TankArt tankArt;
    private final EnemyExhaustArt[] exhaust = new EnemyExhaustArt[4];
    private final Animation<TextureRegion> idle, left, right, shoot, hit, destroy;
    private final TextureRegion crimsonRocket;
    private final TextureRegion crimsonMuzzleFlash;
    private final NormalCharacter character;
    private float exhaustTime;

    RogueArt(NormalCharacter character) {
        this.character = character == null ? NormalCharacter.DEFAULT : character;
        try {
            NormalCharacterArt art = NormalCharacterArt.forCharacter(this.character);
            idle = pixelAnimation(art.idlePath, NormalCharacterArt.IDLE_FRAME_DURATION, art.idleFrameCount, Animation.PlayMode.LOOP);
            left = pixelAnimation(art.leftPath, NormalCharacterArt.BANK_FRAME_DURATION, 4, Animation.PlayMode.LOOP);
            right = pixelAnimation(art.rightPath, NormalCharacterArt.BANK_FRAME_DURATION, 4, Animation.PlayMode.LOOP);
            hit = pixelAnimation(art.hitPath, NormalCharacterArt.HIT_FRAME_DURATION, 2, Animation.PlayMode.LOOP);
            destroy = pixelAnimation(art.destroyPath, NormalCharacterArt.DESTROY_FRAME_DURATION, 8, Animation.PlayMode.NORMAL);
            shoot = art.shootPath == null ? null : pixelAnimation(art.shootPath, art.shootFrameDuration, 4, Animation.PlayMode.LOOP);
            if (this.character == NormalCharacter.CRIMSON) {
                crimsonRocket = crimsonRocket();
                crimsonMuzzleFlash = pixelFrame(NormalCharacterArt.CRIMSON_MUZZLE_FLASH_PATH);
            } else { crimsonRocket = null; crimsonMuzzleFlash = null; }
            exhaust[RogueRun.Kind.CHASER.ordinal()] = EnemyExhaustArt.animated(pixelTexture(ROOT + "enemies/chicken-scout.png"), RogueRun.Kind.CHASER.ordinal());
            exhaust[RogueRun.Kind.SHOOTER.ordinal()] = EnemyExhaustArt.animated(pixelTexture(ROOT + "enemies/chicken-gunner.png"), RogueRun.Kind.SHOOTER.ordinal());
            tankArt = new TankArt();
            exhaust[RogueRun.Kind.BOSS.ordinal()] = EnemyExhaustArt.animated(pixelTexture(ROOT + "enemies/chicken-commander.png"), RogueRun.Kind.BOSS.ordinal());
            background = new GameplayBackgroundArt();
        } catch (RuntimeException error) { dispose(); throw error; }
    }

    private Animation<TextureRegion> pixelAnimation(String path, float duration, int frames, Animation.PlayMode mode) {
        Texture texture = pixelTexture(path);
        TextureRegion[][] split = TextureRegion.split(texture, 40, 48);
        Array<TextureRegion> regions = new Array<>();
        for (int i = 0; i < frames; i++) regions.add(split[0][i]);
        Animation<TextureRegion> animation = new Animation<>(duration, regions);
        animation.setPlayMode(mode);
        return animation;
    }
    private TextureRegion pixelFrame(String path) { return new TextureRegion(pixelTexture(path)); }
    private TextureRegion crimsonRocket() {
        Texture texture = pixelTexture(NormalCharacterArt.CRIMSON_ROCKET_PATH);
        return new TextureRegion(texture, NormalCharacterArt.CRIMSON_ROCKET_SOURCE_X,
            NormalCharacterArt.CRIMSON_ROCKET_SOURCE_Y, NormalCharacterArt.CRIMSON_ROCKET_SOURCE_WIDTH,
            NormalCharacterArt.CRIMSON_ROCKET_SOURCE_HEIGHT);
    }
    private Texture pixelTexture(String path) {
        Texture texture = new Texture(Gdx.files.internal(path)); owned.add(texture);
        texture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        texture.setWrap(Texture.TextureWrap.ClampToEdge, Texture.TextureWrap.ClampToEdge);
        return texture;
    }
    private TextureRegion loadLinear(String name) {
        Texture texture = new Texture(Gdx.files.internal(ROOT + name), true); owned.add(texture);
        texture.setFilter(Texture.TextureFilter.MipMapLinearLinear, Texture.TextureFilter.Linear);
        texture.setWrap(Texture.TextureWrap.ClampToEdge, Texture.TextureWrap.ClampToEdge);
        return new TextureRegion(texture);
    }

    void exhaustTime(float elapsed) { exhaustTime = elapsed; }
    void background(SpriteBatch batch, float cameraX, float cameraY) { background.draw(batch, cameraX, cameraY, RogueRun.ARENA_W / 2f, RogueRun.ARENA_H / 2f); }

    void player(SpriteBatch batch, RogueRun run) {
        Animation<TextureRegion> animation;
        if (run.state == RogueRun.State.LOST) animation = destroy;
        else if (run.invulnerable > 0) animation = hit;
        else if (run.lateralMovement < -.12f) animation = left;
        else if (run.lateralMovement > .12f) animation = right;
        else if (character == NormalCharacter.DEFAULT && run.isDefaultWeaponVisualActive() && shoot != null) animation = shoot;
        else animation = idle;
        drawRotated(batch, animation.getKeyFrame(run.elapsed), run.x, run.y, PLAYER_WIDTH, PLAYER_HEIGHT, run.angle);
        if (character == NormalCharacter.CRIMSON && run.isCrimsonMuzzleFlashActive())
            drawRotated(batch, crimsonMuzzleFlash, run.x, run.y, PLAYER_WIDTH, PLAYER_HEIGHT, run.angle);
    }
    void rocket(SpriteBatch batch, RogueRun.Shot shot) {
        if (crimsonRocket != null) drawRotated(batch, crimsonRocket, shot.x, shot.y, CRIMSON_ROCKET_WIDTH, CRIMSON_ROCKET_HEIGHT, shot.headingRadians);
    }
    void enemy(SpriteBatch batch, RogueRun.Enemy enemy, float targetX, float targetY) {
        float angle = (float)Math.atan2(targetY - enemy.y, targetX - enemy.x);
        float size = enemy.radius * (enemy.kind == RogueRun.Kind.BOSS ? 2.8f : 2.6f);
        if (enemy.tankShield != null) tankArt.draw(batch, enemy.x, enemy.y, size, enemy.tankShield, exhaustTime);
        else exhaust[enemy.kind.ordinal()].draw(batch, enemy.x, enemy.y, size, angle * 180f / (float)Math.PI - 90f, exhaustTime, enemy.id * 1.73f);
    }
    void tankDeath(SpriteBatch batch, TankDeath death, float elapsed) { tankArt.draw(batch, death.x, death.y, death.size, "destroy", elapsed - death.started); }
    void bossHatchling(SpriteBatch batch, BossHatchling hatchling, boolean damageFlash) {
        float fuse = hatchling.fuseProgress();
        boolean fuseFlash = fuse > 0f && ((int)(hatchling.age * (10f + fuse * 12f)) & 1) == 0;
        float damageTint = damageFlash && hatchling.hitFlash > 0 ? .5f : 1f;
        if (fuseFlash) batch.setColor(1f, 1f, .72f, 1f);
        else batch.setColor(1f, damageTint, damageTint, 1f);
        float pulse = 1f + fuse * .10f * ((float)Math.sin(hatchling.age * 28f) * .5f + .5f);
        exhaust[RogueRun.Kind.CHASER.ordinal()].draw(batch, hatchling.x, hatchling.y,
            BossHatchling.RENDER_SIZE * pulse, 0f, hatchling.age, hatchling.id * 1.73f);
        batch.setColor(com.badlogic.gdx.graphics.Color.WHITE);
    }
    private void drawRotated(SpriteBatch batch, TextureRegion region, float x, float y, float width, float height, float radians) {
        batch.draw(region, x - width / 2f, y - height / 2f, width / 2f, height / 2f, width, height, 1f, 1f,
            radians * 180f / (float)Math.PI - 90f);
    }
    @Override public void dispose() {
        if (tankArt != null) tankArt.dispose(); for (Texture texture : owned) texture.dispose(); owned.clear(); background.dispose(); }
}
