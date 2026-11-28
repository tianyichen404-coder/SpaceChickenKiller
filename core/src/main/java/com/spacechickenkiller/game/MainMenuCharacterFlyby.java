package com.spacechickenkiller.game;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.utils.Disposable;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Decorative-only Main Menu use of the Character Select ship presentation contract.  It uses the
 * same source sheets, projectile assets, hardpoints, cadence and CRIMSON muzzle/rocket treatment;
 * this actor owns only the larger enter/hold/exit movement.
 */
final class MainMenuCharacterFlyby extends Actor implements Disposable {
    private static final float SHIP_WIDTH = 160f, SHIP_HEIGHT = 192f;
    private static final float PIXEL_X = 240f, CRIMSON_X = 1200f;
    private static final float DISPLAY_Y = 338f, ENTRY_Y = -230f, EXIT_Y = MenuHubScreen.HEIGHT + 110f;
    private static final float PAGE_EXIT_DURATION = .54f;
    private final MainMenuCharacterCycle cycle = new MainMenuCharacterCycle();
    private final PreviewVisual pixel;
    private final PreviewVisual crimson;
    private MainMenuCharacterCycle.Character lastCharacter = cycle.character();

    MainMenuCharacterFlyby() {
        pixel = new PreviewVisual(NormalCharacter.DEFAULT);
        crimson = new PreviewVisual(NormalCharacter.CRIMSON);
        setBounds(0f, 0f, MenuHubScreen.WIDTH, MenuHubScreen.HEIGHT);
        setTouchable(Touchable.disabled);
    }

    @Override public void act(float delta) {
        super.act(delta);
        cycle.update(delta);
        if (cycle.character() != lastCharacter) {
            active().resetForEntry();
            lastCharacter = cycle.character();
        }
        active().update(delta, cycle.phase() == MainMenuCharacterCycle.Phase.HOLD,
            shipX(), shipY(), MenuHubScreen.HEIGHT + 48f);
    }

    /** The page offset is independent from the cycle: internal animation time never pauses. */
    void playPageExit() {
        clearActions();
        addAction(Actions.moveTo(-MenuHubScreen.WIDTH, 0f, PAGE_EXIT_DURATION, Interpolation.pow3In));
    }

    void restoreToMainMenu() {
        clearActions();
        setPosition(0f, 0f);
        setVisible(true);
    }

    @Override public void draw(Batch batch, float parentAlpha) {
        float alpha = getColor().a * parentAlpha;
        if (alpha <= 0f) return;
        active().draw(batch, alpha, getX() + shipX(), getY() + shipY(), getX(), getY());
        batch.setColor(Color.WHITE);
    }

    private PreviewVisual active() {
        return cycle.character() == MainMenuCharacterCycle.Character.PIXEL ? pixel : crimson;
    }

    private float shipX() { return cycle.character() == MainMenuCharacterCycle.Character.PIXEL ? PIXEL_X : CRIMSON_X; }
    private float shipY() {
        float t = Interpolation.sine.apply(cycle.progress());
        switch (cycle.phase()) {
            case ENTER: return ENTRY_Y + (DISPLAY_Y - ENTRY_Y) * t;
            case EXIT: return DISPLAY_Y + (EXIT_Y - DISPLAY_Y) * t;
            case HOLD:
            default: return DISPLAY_Y;
        }
    }

    @Override public void dispose() { pixel.dispose(); crimson.dispose(); }

    private static final class PreviewVisual implements Disposable {
        private final boolean crimson;
        private final List<Texture> textures = new ArrayList<>();
        private final List<PreviewProjectile> projectiles = new ArrayList<>();
        private final Animation<TextureRegion> idle, shoot, pixelBolt;
        private final TextureRegion rocket, muzzleFlash;
        private final CharacterRoster.PreviewVolleyCadence cadence;
        private float idleTime, shootTime, muzzleFlashRemaining;
        private boolean firing;

        PreviewVisual(NormalCharacter character) {
            crimson = character == NormalCharacter.CRIMSON;
            NormalCharacterArt art = NormalCharacterArt.forCharacter(character);
            Texture idleTexture = load(art.idlePath);
            idle = animation(idleTexture, NormalCharacterArt.IDLE_FRAME_DURATION, art.idleFrameCount);
            if (!crimson) {
                Texture shootTexture = load(art.shootPath);
                shoot = animation(shootTexture, art.shootFrameDuration, 4);
                Texture boltTexture = load(GameplayProjectileArt.PIXEL_BOLT_PATH);
                pixelBolt = travelAnimation(boltTexture);
                rocket = null; muzzleFlash = null;
                cadence = new CharacterRoster.PreviewVolleyCadence(CharacterRoster.DEFAULT_PREVIEW_FIRE_INTERVAL);
            } else {
                shoot = null; pixelBolt = null;
                Texture muzzleTexture = load(NormalCharacterArt.CRIMSON_MUZZLE_FLASH_PATH);
                if (muzzleTexture.getWidth() != 40 || muzzleTexture.getHeight() != 48)
                    throw new IllegalArgumentException("Unexpected CRIMSON muzzle-flash dimensions");
                muzzleFlash = new TextureRegion(muzzleTexture);
                Texture rocketTexture = load(NormalCharacterArt.CRIMSON_ROCKET_PATH);
                rocket = new TextureRegion(rocketTexture, NormalCharacterArt.CRIMSON_ROCKET_SOURCE_X,
                    NormalCharacterArt.CRIMSON_ROCKET_SOURCE_Y, NormalCharacterArt.CRIMSON_ROCKET_SOURCE_WIDTH,
                    NormalCharacterArt.CRIMSON_ROCKET_SOURCE_HEIGHT);
                cadence = new CharacterRoster.PreviewVolleyCadence(NormalCharacterArt.CRIMSON_PREVIEW_FIRE_INTERVAL);
            }
        }

        void resetForEntry() { shootTime = 0f; muzzleFlashRemaining = 0f; firing = false; projectiles.clear(); cadence.reset(); }

        void update(float delta, boolean shouldFire, float shipX, float shipY, float topBoundary) {
            idleTime += delta;
            firing = shouldFire;
            if (firing) shootTime += delta;
            muzzleFlashRemaining = Math.max(0f, muzzleFlashRemaining - delta);
            for (int volleys = cadence.poll(delta, firing); volleys > 0; volleys--) launchVolley(shipX, shipY);
            for (Iterator<PreviewProjectile> it = projectiles.iterator(); it.hasNext();) {
                PreviewProjectile projectile = it.next();
                projectile.age += delta;
                projectile.y += (crimson ? CharacterRoster.CRIMSON_PREVIEW_ROCKET_SPEED
                    : CharacterRoster.PREVIEW_BOLT_SPEED) * delta;
                if (projectile.y > topBoundary) it.remove();
            }
        }

        private void launchVolley(float shipX, float shipY) {
            projectiles.add(new PreviewProjectile(shipX + CharacterRoster.PREVIEW_LEFT_MUZZLE_X,
                shipY + CharacterRoster.PREVIEW_MUZZLE_Y));
            projectiles.add(new PreviewProjectile(shipX + CharacterRoster.PREVIEW_RIGHT_MUZZLE_X,
                shipY + CharacterRoster.PREVIEW_MUZZLE_Y));
            if (crimson) {
                muzzleFlashRemaining = NormalCharacterArt.CRIMSON_MUZZLE_FLASH_DURATION;
            }
        }

        void draw(Batch batch, float alpha, float shipX, float shipY, float pageOffsetX, float pageOffsetY) {
            batch.setColor(1f, 1f, 1f, alpha);
            batch.draw((crimson || !firing ? idle : shoot).getKeyFrame(crimson || !firing ? idleTime : shootTime), shipX, shipY, SHIP_WIDTH, SHIP_HEIGHT);
            if (muzzleFlash != null && muzzleFlashRemaining > 0f) batch.draw(muzzleFlash, shipX, shipY, SHIP_WIDTH, SHIP_HEIGHT);
            for (PreviewProjectile projectile : projectiles) {
                if (crimson) batch.draw(rocket, pageOffsetX + projectile.x - CharacterRoster.CRIMSON_PREVIEW_ROCKET_WIDTH / 2f,
                    pageOffsetY + projectile.y - CharacterRoster.CRIMSON_PREVIEW_ROCKET_HEIGHT / 2f,
                    CharacterRoster.CRIMSON_PREVIEW_ROCKET_WIDTH, CharacterRoster.CRIMSON_PREVIEW_ROCKET_HEIGHT);
                else batch.draw(pixelBolt.getKeyFrame(projectile.age), pageOffsetX + projectile.x - GameplayProjectileArt.FRAME_WIDTH / 2f,
                    pageOffsetY + projectile.y - GameplayProjectileArt.FRAME_HEIGHT / 2f,
                    GameplayProjectileArt.FRAME_WIDTH, GameplayProjectileArt.FRAME_HEIGHT);
            }
        }

        private Texture load(String path) { Texture texture = new Texture(Gdx.files.internal(path), false); texture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest); textures.add(texture); return texture; }
        private Animation<TextureRegion> animation(Texture texture, float duration, int frames) {
            if (texture.getHeight() != 48 || texture.getWidth() != 40 * frames) throw new IllegalArgumentException("Unexpected character preview sheet dimensions");
            Animation<TextureRegion> value = new Animation<>(duration, TextureRegion.split(texture, 40, 48)[0]); value.setPlayMode(Animation.PlayMode.LOOP); return value;
        }
        private Animation<TextureRegion> travelAnimation(Texture texture) {
            if (texture.getWidth() != GameplayProjectileArt.FRAME_WIDTH * GameplayProjectileArt.FRAME_COUNT || texture.getHeight() != GameplayProjectileArt.FRAME_HEIGHT) throw new IllegalArgumentException("Unexpected Pixel preview projectile dimensions");
            Animation<TextureRegion> value = new Animation<>(GameplayProjectileArt.FRAME_DURATION, TextureRegion.split(texture, GameplayProjectileArt.FRAME_WIDTH, GameplayProjectileArt.FRAME_HEIGHT)[0]); value.setPlayMode(Animation.PlayMode.LOOP); return value;
        }
        @Override public void dispose() { for (Texture texture : textures) texture.dispose(); textures.clear(); }
    }

    private static final class PreviewProjectile { final float x; float y, age; PreviewProjectile(float x, float y) { this.x = x; this.y = y; } }
}
