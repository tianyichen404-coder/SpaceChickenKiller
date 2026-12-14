package com.spacechickenkiller.game;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.Disposable;
import java.util.ArrayList;
import java.util.List;

/** Reuses image files only. No dependency on the expedition renderer or simulation. */
final class NormalLevelArt implements Disposable {
    private final List<Texture> textures = new ArrayList<>();
    private static final int PLAYER_FRAME_WIDTH = 40, PLAYER_FRAME_HEIGHT = 48;
    static final float PLAYER_RENDER_WIDTH = 80f, PLAYER_RENDER_HEIGHT = 96f;
    /** Normal HUD only: five enlarged hearts fit inside the top-right backing panel, left of PAUSE. */
    static final float HUD_HEART_X = 1182f, HUD_HEART_Y = 830f, HUD_HEART_SIZE = 52f, HUD_HEART_SPACING = 53f;
    /** Primary rocket component; detached source smoke remains code-driven. */
    private static final float CRIMSON_ROCKET_RENDER_HEIGHT = 44f;
    private static final float CRIMSON_ROCKET_RENDER_WIDTH = CRIMSON_ROCKET_RENDER_HEIGHT
        * NormalCharacterArt.CRIMSON_ROCKET_SOURCE_WIDTH / NormalCharacterArt.CRIMSON_ROCKET_SOURCE_HEIGHT;
    private TextureRegion background, mirroredBackground, defenseLine, fullHeart, emptyHeart;
    private final NormalDefenseLineVisual defenseLineVisual;
    private SectorWorld world;
    private final int sector;
    private TextureRegion crimsonRocket, crimsonMuzzleFlash;
    private Animation<TextureRegion> idleAnimation, leftAnimation, rightAnimation, shootAnimation, hitAnimation, destroyAnimation;
    private TankArt tankArt;
    private final EnemyExhaustArt[] exhaust = new EnemyExhaustArt[4];

    NormalLevelArt(NormalLevelDefinition definition, NormalCharacter character) {
        try {
            sector = definition.sector;
            world = new SectorWorld(sector);
            defenseLineVisual = definition.defenseLineVisual;
            NormalCharacterArt playerArt = NormalCharacterArt.forCharacter(character);
            idleAnimation = pixelAnimation(playerArt.idlePath, NormalCharacterArt.IDLE_FRAME_DURATION,
                playerArt.idleFrameCount, Animation.PlayMode.LOOP);
            leftAnimation = pixelAnimation(playerArt.leftPath, NormalCharacterArt.BANK_FRAME_DURATION, 4, Animation.PlayMode.LOOP);
            rightAnimation = pixelAnimation(playerArt.rightPath, NormalCharacterArt.BANK_FRAME_DURATION, 4, Animation.PlayMode.LOOP);
            shootAnimation = playerArt.shootPath == null ? null
                : pixelAnimation(playerArt.shootPath, playerArt.shootFrameDuration, 4, Animation.PlayMode.LOOP);
            hitAnimation = pixelAnimation(playerArt.hitPath, NormalCharacterArt.HIT_FRAME_DURATION, 2, Animation.PlayMode.LOOP);
            destroyAnimation = pixelAnimation(playerArt.destroyPath, NormalCharacterArt.DESTROY_FRAME_DURATION, 8, Animation.PlayMode.NORMAL);
            if (character == NormalCharacter.CRIMSON) {
                Texture rocketTexture = pixelTexture(NormalCharacterArt.CRIMSON_ROCKET_PATH);
                crimsonRocket = new TextureRegion(rocketTexture, NormalCharacterArt.CRIMSON_ROCKET_SOURCE_X,
                    NormalCharacterArt.CRIMSON_ROCKET_SOURCE_Y, NormalCharacterArt.CRIMSON_ROCKET_SOURCE_WIDTH,
                    NormalCharacterArt.CRIMSON_ROCKET_SOURCE_HEIGHT);
                crimsonMuzzleFlash = pixelFrame(NormalCharacterArt.CRIMSON_MUZZLE_FLASH_PATH);
            }
            exhaust[0] = EnemyExhaustArt.animated(pixelTexture("art/v0.3.0/enemies/chicken-scout.png"), 0);
            exhaust[1] = EnemyExhaustArt.animated(pixelTexture("art/v0.3.0/enemies/chicken-gunner.png"), 1);
            tankArt = new TankArt();
            exhaust[3] = EnemyExhaustArt.animated(pixelTexture("art/v0.3.0/enemies/chicken-commander.png"), 3);
            background = load(definition.background);
            mirroredBackground = new TextureRegion(background); mirroredBackground.flip(false, true);
            defenseLine = new TextureRegion(pixelTexture(defenseLineVisual.assetPath));
            fullHeart = load("ui/hud/heart_full.png"); emptyHeart = load("ui/hud/heart_empty.png");
        } catch (RuntimeException error) { dispose(); throw error; }
    }
    private TextureRegion load(String path) {
        Texture texture = new Texture(Gdx.files.internal(path), true); textures.add(texture);
        texture.setFilter(Texture.TextureFilter.MipMapLinearLinear, Texture.TextureFilter.Linear);
        return new TextureRegion(texture);
    }
    private Texture pixelTexture(String path) {
        Texture texture = new Texture(Gdx.files.internal(path), false); textures.add(texture);
        texture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        return texture;
    }
    private Animation<TextureRegion> pixelAnimation(String path, float frameDuration, int expectedFrames, Animation.PlayMode playMode) {
        Texture texture = pixelTexture(path);
        if (texture.getHeight() != PLAYER_FRAME_HEIGHT || texture.getWidth() != PLAYER_FRAME_WIDTH * expectedFrames)
            throw new IllegalArgumentException("Unexpected player sheet dimensions: " + path);
        TextureRegion[] frames = TextureRegion.split(texture, PLAYER_FRAME_WIDTH, PLAYER_FRAME_HEIGHT)[0];
        if (frames.length != expectedFrames) throw new IllegalArgumentException("Unexpected player frame count: " + path);
        Animation<TextureRegion> animation = new Animation<>(frameDuration, frames);
        animation.setPlayMode(playMode);
        return animation;
    }
    private TextureRegion pixelFrame(String path) {
        Texture texture = pixelTexture(path);
        if (texture.getWidth() != PLAYER_FRAME_WIDTH || texture.getHeight() != PLAYER_FRAME_HEIGHT)
            throw new IllegalArgumentException("Unexpected pixel overlay dimensions: " + path);
        return new TextureRegion(texture);
    }

    void background(SpriteBatch batch, float elapsed) {
        float height = 1600f * background.getRegionHeight() / background.getRegionWidth();
        float scroll = elapsed * 28;
        int tile = (int)Math.floor(scroll / height);
        float offset = scroll - tile * height;
        batch.setColor(world.nebula);
        // Alternating vertical reflections share identical edge pixels, avoiding a hard tile seam.
        for (int i = 0; i < 2; i++) batch.draw(((tile + i) & 1) == 0 ? background : mirroredBackground,
            0, i * height - offset, 1600, height);
        batch.setColor(.66f, .68f, .78f, .52f);
        float y = 920 - (elapsed * 11 + 460) % 1560;
        batch.draw(world.texture, sector % 2 == 0 ? -245 : 1005, Math.round(y), 840, 560);
        batch.setColor(Color.WHITE);
    }
    /** Battlefield layer only: the top-edge beam shares the breach threshold used by gameplay. */
    void defenseLine(SpriteBatch batch) {
        float height = defenseLineVisual.renderHeight(defenseLine.getRegionWidth(), defenseLine.getRegionHeight());
        float bottom = defenseLineVisual.bottomForBeam();
        batch.draw(defenseLine, (NormalLevelController.WIDTH - defenseLineVisual.renderWidth) * .5f,
            bottom, defenseLineVisual.renderWidth, height);
    }
    void player(SpriteBatch batch, NormalLevelController run, float horizontalMovement, float hitStateTime, float destroyStateTime) {
        Animation<TextureRegion> animation;
        float stateTime;
        if (run.state == NormalLevelController.State.LOST && run.lossReason == NormalLevelController.LossReason.PLAYER_DESTROYED) {
            animation = destroyAnimation; stateTime = destroyStateTime;
        } else if (run.state == NormalLevelController.State.PLAYING && run.invulnerable > 0) {
            animation = hitAnimation; stateTime = hitStateTime;
        } else if (horizontalMovement < 0) {
            animation = leftAnimation; stateTime = run.elapsed;
        } else if (horizontalMovement > 0) {
            animation = rightAnimation; stateTime = run.elapsed;
        } else if (shootAnimation != null && run.isNormalWeaponFiring()) {
            animation = shootAnimation; stateTime = run.elapsed;
        } else {
            animation = idleAnimation; stateTime = run.elapsed;
        }
        // Pixel frames already face up and encode lateral banking. Never rotate them toward the pointer.
        batch.draw(animation.getKeyFrame(Math.max(0, stateTime)), run.x - PLAYER_RENDER_WIDTH / 2, run.y - PLAYER_RENDER_HEIGHT / 2,
            PLAYER_RENDER_WIDTH, PLAYER_RENDER_HEIGHT);
        // CRIMSON firing is an independent overlay: it never substitutes or mutates the ship body/bank frame.
        if (crimsonMuzzleFlash != null && run.state == NormalLevelController.State.PLAYING
                && run.invulnerable <= 0 && run.isCrimsonMuzzleFlashActive())
            batch.draw(crimsonMuzzleFlash, run.x - PLAYER_RENDER_WIDTH / 2, run.y - PLAYER_RENDER_HEIGHT / 2,
                PLAYER_RENDER_WIDTH, PLAYER_RENDER_HEIGHT);
        batch.setColor(Color.WHITE);
    }
    float destroyDuration() { return destroyAnimation.getAnimationDuration(); }
    void enemy(SpriteBatch batch, NormalEnemy enemy, boolean damageFlash, Texture pixel) {
        if (enemy.kind == NormalEnemy.Kind.BOSS)
            BossCrest.draw(batch, pixel, sector, world.accent, enemy.x, enemy.y, enemy.size, enemy.age);
        batch.setColor(1, damageFlash && enemy.hitFlash > 0 ? .5f : 1, damageFlash && enemy.hitFlash > 0 ? .5f : 1, 1);
        if (enemy.kind == NormalEnemy.Kind.BOSS && sector > 1 && (!damageFlash || enemy.hitFlash <= 0))
            batch.setColor(world.accent);
        if (enemy.tankShield != null) { batch.setColor(Color.WHITE); tankArt.draw(batch, enemy.x, enemy.y, enemy.size, enemy.tankShield, enemy.age); }
        else exhaust[enemy.kind.ordinal()].draw(batch, enemy.x, enemy.y, enemy.size, 180f, enemy.age, enemy.entryX * .037f);
        batch.setColor(Color.WHITE);
    }
    void tankDeath(SpriteBatch batch, TankDeath death, float elapsed) { tankArt.draw(batch, death.x, death.y, death.size, "destroy", elapsed - death.started); }
    void bossHatchling(SpriteBatch batch, BossHatchling hatchling, boolean damageFlash) {
        float fuse = hatchling.fuseProgress();
        boolean fuseFlash = fuse > 0f && ((int)(hatchling.age * (10f + fuse * 12f)) & 1) == 0;
        float damageTint = damageFlash && hatchling.hitFlash > 0 ? .5f : 1f;
        if (fuseFlash) batch.setColor(1f, 1f, .72f, 1f);
        else batch.setColor(1f, damageTint, damageTint, 1f);
        float pulse = 1f + fuse * .10f * ((float)Math.sin(hatchling.age * 28f) * .5f + .5f);
        // The existing animated Scout sheet is reused at a smaller scale; source pixels remain untouched.
        exhaust[NormalEnemy.Kind.SCOUT.ordinal()].draw(batch, hatchling.x, hatchling.y,
            BossHatchling.RENDER_SIZE * pulse, 0f, hatchling.age, hatchling.x * .037f);
        batch.setColor(Color.WHITE);
    }
    void crimsonRocket(SpriteBatch batch, NormalProjectile rocket) {
        if (crimsonRocket == null || !rocket.crimsonRocket()) return;
        batch.draw(crimsonRocket, rocket.x - CRIMSON_ROCKET_RENDER_WIDTH / 2,
            rocket.y - CRIMSON_ROCKET_RENDER_HEIGHT / 2,
            CRIMSON_ROCKET_RENDER_WIDTH / 2, CRIMSON_ROCKET_RENDER_HEIGHT / 2,
            CRIMSON_ROCKET_RENDER_WIDTH, CRIMSON_ROCKET_RENDER_HEIGHT,
            1, 1, rocket.renderRotationDegrees());
    }
    void health(SpriteBatch batch, int hp, int maxHp) {
        for (int i = 0; i < maxHp; i++) batch.draw(i < hp ? fullHeart : emptyHeart,
            HUD_HEART_X + i * HUD_HEART_SPACING, HUD_HEART_Y, HUD_HEART_SIZE, HUD_HEART_SIZE);
    }
    @Override public void dispose() {
        if (world != null) world.dispose();
        if (tankArt != null) tankArt.dispose();
        for (Texture texture : textures) texture.dispose();
        textures.clear();
    }
}
