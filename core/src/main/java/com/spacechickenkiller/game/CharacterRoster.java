package com.spacechickenkiller.game;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.utils.ScissorStack;
import com.badlogic.gdx.utils.Align;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/** Horizontally-scrollable, clipped Normal-character roster. It owns only Crimson preview textures. */
final class CharacterRoster extends Actor {
    static final float CARD_WIDTH = 430f, CARD_HEIGHT = 320f, CARD_SPACING = 55f;
    static final float VIEWPORT_X = 180f, VIEWPORT_Y = 145f, VIEWPORT_WIDTH = 1240f, VIEWPORT_HEIGHT = 350f;
    static final int LOCKED_CHARACTER_SLOT_COUNT = 5;
    static final float PREVIEW_WIDTH = 160f, PREVIEW_HEIGHT = 192f;
    static final float PREVIEW_X = (CARD_WIDTH - PREVIEW_WIDTH) / 2f, PREVIEW_Y = 75f;
    private static final float DEFAULT_HOVER_SCALE = 1.035f, LOCKED_HOVER_SCALE = 1.03f;
    static final float DEFAULT_PREVIEW_FIRE_INTERVAL = .18f, PREVIEW_BOLT_SPEED = 265f;
    static final String PIXEL_PREVIEW_BOLT_PATH = GameplayProjectileArt.PIXEL_BOLT_PATH;
    static final int CRIMSON_PREVIEW_ROCKETS_PER_VOLLEY = 2;
    static final float CRIMSON_PREVIEW_ROCKET_SPEED = 190f;
    static final float CRIMSON_PREVIEW_ROCKET_HEIGHT = 38f;
    static final float CRIMSON_PREVIEW_ROCKET_WIDTH = CRIMSON_PREVIEW_ROCKET_HEIGHT
        * NormalCharacterArt.CRIMSON_ROCKET_SOURCE_WIDTH / NormalCharacterArt.CRIMSON_ROCKET_SOURCE_HEIGHT;
    private static final float LEFT_MUZZLE_X = CARD_WIDTH / 2f - 54f, RIGHT_MUZZLE_X = CARD_WIDTH / 2f + 54f;
    private static final float MUZZLE_Y = PREVIEW_Y + PREVIEW_HEIGHT / 2f + 36f;
    static final float PREVIEW_LEFT_MUZZLE_X = LEFT_MUZZLE_X - PREVIEW_X;
    static final float PREVIEW_RIGHT_MUZZLE_X = RIGHT_MUZZLE_X - PREVIEW_X;
    static final float PREVIEW_MUZZLE_Y = MUZZLE_Y - PREVIEW_Y;

    private final MenuHubScreen hub;
    private final Slot[] slots;
    private final PreviewArt defaultArt;
    private final List<Texture> ownedTextures = new ArrayList<>();
    private final Rectangle scissors = new Rectangle();
    private float scroll, scrollTarget;
    private int hoverIndex = -1, dragPointer = -1;
    private float lastDragX;
    private boolean dragging;

    CharacterRoster(MenuHubScreen hub, Texture defaultIdleTexture, Texture defaultShootTexture,
                    Animation<TextureRegion> defaultIdle, Animation<TextureRegion> defaultShoot) {
        this.hub = hub;
        Texture pixelBolt = pixelTexture(PIXEL_PREVIEW_BOLT_PATH); ownedTextures.add(pixelBolt);
        this.defaultArt = new PreviewArt(defaultIdleTexture, defaultShootTexture, defaultIdle, defaultShoot,
            null, null, travelAnimation(pixelBolt), DEFAULT_PREVIEW_FIRE_INTERVAL, PREVIEW_BOLT_SPEED, false, true);
        slots = new Slot[] {
            new Slot(NormalCharacter.DEFAULT, defaultArt),
            new Slot(NormalCharacter.CRIMSON, loadCrimson()),
            new Slot(null, null),
            new Slot(null, null),
            new Slot(null, null),
            new Slot(null, null),
            new Slot(null, null)
        };
        setBounds(VIEWPORT_X, VIEWPORT_Y, VIEWPORT_WIDTH, VIEWPORT_HEIGHT);
        setTouchable(Touchable.enabled);
        addListener(new InputListener() {
            @Override public boolean mouseMoved(InputEvent event, float x, float y) {
                hoverIndex = indexAt(x, y); return true;
            }
            @Override public boolean touchDown(InputEvent event, float x, float y, int pointer, int button) {
                dragPointer = pointer; lastDragX = x; dragging = false; hoverIndex = indexAt(x, y); return true;
            }
            @Override public void touchDragged(InputEvent event, float x, float y, int pointer) {
                if (pointer != dragPointer) return;
                float dx = x - lastDragX;
                if (Math.abs(dx) > 1f) dragging = true;
                scrollTarget = clampScroll(scrollTarget + dx); lastDragX = x; hoverIndex = indexAt(x, y);
            }
            @Override public void touchUp(InputEvent event, float x, float y, int pointer, int button) {
                if (pointer == dragPointer && !dragging) selectAt(x, y);
                dragPointer = -1; hoverIndex = indexAt(x, y);
            }
            @Override public boolean scrolled(InputEvent event, float x, float y, float amountX, float amountY) {
                scrollTarget = clampScroll(scrollTarget - amountY * 110f); return true;
            }
            @Override public void exit(InputEvent event, float x, float y, int pointer, Actor toActor) {
                if (pointer < 0) hoverIndex = -1;
            }
        });
    }

    float contentWidth() { return slots.length * CARD_WIDTH + (slots.length - 1) * CARD_SPACING; }
    float minScroll() { return Math.min(0f, VIEWPORT_WIDTH - contentWidth()); }
    private float clampScroll(float value) { return MathUtils.clamp(value, minScroll(), 0f); }
    private int indexAt(float x, float y) {
        if (x < 0 || x > VIEWPORT_WIDTH || y < 0 || y > VIEWPORT_HEIGHT) return -1;
        float contentX = x - scroll;
        for (int i = 0; i < slots.length; i++) {
            float cardX = i * (CARD_WIDTH + CARD_SPACING);
            if (contentX >= cardX && contentX <= cardX + CARD_WIDTH && y >= 15f && y <= 15f + CARD_HEIGHT) return i;
        }
        return -1;
    }
    private void selectAt(float x, float y) {
        int index = indexAt(x, y);
        if (index < 0) return;
        if (slots[index].character != null) hub.selectNormalCharacter(slots[index].character);
        else hub.campaign().equip(index - 1);
    }

    @Override public void act(float delta) {
        super.act(delta);
        scroll += (scrollTarget - scroll) * Math.min(1f, delta * 11f);
        for (int i = 0; i < slots.length; i++) slots[i].act(delta, i == hoverIndex);
    }

    @Override public void draw(Batch batch, float parentAlpha) {
        if (getStage() == null) return;
        ScissorStack.calculateScissors(getStage().getCamera(), batch.getTransformMatrix(),
            new Rectangle(getX(), getY(), getWidth(), getHeight()), scissors);
        batch.flush();
        if (!ScissorStack.pushScissors(scissors)) return;
        for (int i = 0; i < slots.length; i++) slots[i].draw(batch, parentAlpha,
            getX() + scroll + i * (CARD_WIDTH + CARD_SPACING), getY() + 15f, i == hoverIndex);
        batch.flush();
        ScissorStack.popScissors();
        batch.setColor(Color.WHITE);
    }

    private PreviewArt loadCrimson() {
        NormalCharacterArt art = NormalCharacterArt.forCharacter(NormalCharacter.CRIMSON);
        Texture idle = pixelTexture(art.idlePath); ownedTextures.add(idle);
        Animation<TextureRegion> idleAnimation = animation(idle, NormalCharacterArt.IDLE_FRAME_DURATION,
            art.idleFrameCount);
        Texture muzzleFlash = pixelTexture(NormalCharacterArt.CRIMSON_MUZZLE_FLASH_PATH); ownedTextures.add(muzzleFlash);
        if (muzzleFlash.getWidth() != 40 || muzzleFlash.getHeight() != 48)
            throw new IllegalArgumentException("Unexpected CRIMSON muzzle-flash dimensions");
        Texture rocket = pixelTexture(NormalCharacterArt.CRIMSON_ROCKET_PATH); ownedTextures.add(rocket);
        TextureRegion rocketRegion = new TextureRegion(rocket, NormalCharacterArt.CRIMSON_ROCKET_SOURCE_X,
            NormalCharacterArt.CRIMSON_ROCKET_SOURCE_Y, NormalCharacterArt.CRIMSON_ROCKET_SOURCE_WIDTH,
            NormalCharacterArt.CRIMSON_ROCKET_SOURCE_HEIGHT);
        return new PreviewArt(idle, null, idleAnimation, null, rocketRegion, new TextureRegion(muzzleFlash),
            null, NormalCharacterArt.CRIMSON_PREVIEW_FIRE_INTERVAL, CRIMSON_PREVIEW_ROCKET_SPEED, true, false);
    }
    private Texture pixelTexture(String path) {
        Texture texture = new Texture(Gdx.files.internal(path), false);
        texture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        return texture;
    }
    private Animation<TextureRegion> animation(Texture texture, float frameDuration, int expectedFrames) {
        if (texture.getHeight() != 48 || texture.getWidth() != 40 * expectedFrames)
            throw new IllegalArgumentException("Unexpected character preview sheet dimensions");
        TextureRegion[] frames = TextureRegion.split(texture, 40, 48)[0];
        Animation<TextureRegion> animation = new Animation<>(frameDuration, frames);
        animation.setPlayMode(Animation.PlayMode.LOOP);
        return animation;
    }
    private Animation<TextureRegion> travelAnimation(Texture texture) {
        if (texture.getWidth() != GameplayProjectileArt.FRAME_WIDTH * GameplayProjectileArt.FRAME_COUNT
                || texture.getHeight() != GameplayProjectileArt.FRAME_HEIGHT)
            throw new IllegalArgumentException("Unexpected Pixel preview projectile dimensions");
        Animation<TextureRegion> animation = new Animation<>(GameplayProjectileArt.FRAME_DURATION,
            TextureRegion.split(texture, GameplayProjectileArt.FRAME_WIDTH, GameplayProjectileArt.FRAME_HEIGHT)[0]);
        animation.setPlayMode(Animation.PlayMode.LOOP);
        return animation;
    }
    void disposeRoster() { for (Texture texture : ownedTextures) texture.dispose(); ownedTextures.clear(); }

    private final class Slot {
        final NormalCharacter character;
        final PreviewArt art;
        final List<PreviewProjectile> projectiles = new ArrayList<>();
        float visualScale = 1f, idleTime, shootTime, muzzleFlashRemaining;
        final PreviewVolleyCadence volleyCadence;
        Slot(NormalCharacter character, PreviewArt art) {
            this.character = character; this.art = art;
            this.volleyCadence = art == null ? null : new PreviewVolleyCadence(art.fireInterval);
        }
        void act(float delta, boolean hover) {
            float target = hover ? (character == null ? LOCKED_HOVER_SCALE : DEFAULT_HOVER_SCALE) : 1f;
            visualScale += (target - visualScale) * Math.min(1f, delta * 10f);
            idleTime += delta;
            if (character == null) return;
            if (!hover) {
                shootTime = 0f; muzzleFlashRemaining = 0f; volleyCadence.reset(); projectiles.clear(); return;
            }
            shootTime += delta; muzzleFlashRemaining = Math.max(0f, muzzleFlashRemaining - delta);
            for (int volleys = volleyCadence.poll(delta, true); volleys > 0; volleys--) launchPreviewVolley();
            for (Iterator<PreviewProjectile> it = projectiles.iterator(); it.hasNext();) {
                PreviewProjectile projectile = it.next(); projectile.age += delta; projectile.y += art.projectileSpeed * delta;
                float topPadding = projectile.rocket ? CRIMSON_PREVIEW_ROCKET_HEIGHT / 2f : 18f;
                if (projectile.y + topPadding > CARD_HEIGHT - 15f) it.remove();
            }
        }
        private void launchPreviewVolley() {
            for (int i = 0; i < (art.rocketPreview ? CRIMSON_PREVIEW_ROCKETS_PER_VOLLEY : 2); i++) {
                float muzzleX = i == 0 ? LEFT_MUZZLE_X : RIGHT_MUZZLE_X;
                projectiles.add(new PreviewProjectile(muzzleX, MUZZLE_Y, art.rocketPreview));
            }
            if (art.rocketPreview) {
                muzzleFlashRemaining = NormalCharacterArt.CRIMSON_MUZZLE_FLASH_DURATION;
            }
        }
        void draw(Batch batch, float alpha, float cardX, float cardY, boolean hover) {
            float scale = visualScale;
            float x = cardX + (CARD_WIDTH - CARD_WIDTH * scale) / 2f, y = cardY + (CARD_HEIGHT - CARD_HEIGHT * scale) / 2f;
            float w = CARD_WIDTH * scale, h = CARD_HEIGHT * scale;
            if (character == null) {
                int id = java.util.Arrays.asList(slots).indexOf(this) - 1;
                if (hub.campaign().cleared() < id) drawLocked(batch, alpha, x, y, w, h, scale, hover, id);
                else {
                    DriveTrail drive = DriveTrail.values()[id];
                    boolean equipped = hub.campaign().trail() == drive;
                    drawShell(batch, alpha, x, y, w, h, equipped ? 1 : .45f, false, hover, scale);
                    centered(batch, hub.hudSmallFont(), "ENGINE TRAIL   /   0"+id, drive.tint, x, y+278*scale, w, alpha);
                    drive.draw(batch, hub.pixelTexture(), x+w/2, y+345*scale, MathUtils.PI/2, 3.25f*scale, idleTime);
                    centered(batch, hub.pageButtonFont(), drive.label, drive.tint, x, y+65*scale, w, alpha);
                    centered(batch, hub.hudSmallFont(), equipped ? "EQUIPPED  /  CLICK TO REMOVE" : "CLICK TO EQUIP", Color.WHITE, x, y+30*scale, w, alpha);
                }
                return;
            }
            boolean selected = hub.selectedNormalCharacter() == character;
            drawShell(batch, alpha, x, y, w, h, hover ? .82f : (selected ? .42f : .22f), false, hover, scale);
            boolean showingShoot = art.continuousShootOnHover && hover && art.shootAnimation != null;
            Animation<TextureRegion> animation = showingShoot ? art.shootAnimation : art.idleAnimation;
            float time = showingShoot ? shootTime : idleTime;
            batch.setColor(1f, 1f, 1f, alpha);
            hub.campaign().trail().draw(batch, hub.pixelTexture(), x + w/2, y + 171*scale, MathUtils.PI/2, 1.46f*scale, time);
            batch.draw(animation.getKeyFrame(time), x + PREVIEW_X * scale, y + PREVIEW_Y * scale, PREVIEW_WIDTH * scale, PREVIEW_HEIGHT * scale);
            if (art.muzzleFlashRegion != null && muzzleFlashRemaining > 0f)
                batch.draw(art.muzzleFlashRegion, x + PREVIEW_X * scale, y + PREVIEW_Y * scale,
                    PREVIEW_WIDTH * scale, PREVIEW_HEIGHT * scale);
            if (hover) drawProjectiles(batch, alpha, x, y, scale);
            String displayName = character == NormalCharacter.DEFAULT ? "PIXEL" : character.name();
            centered(batch, hub.pageButtonFont(), displayName, Color.WHITE, x, y + 42f * scale, w, alpha);
            if (selected) centered(batch, hub.hudSmallFont(), "SELECTED", new Color(.34f, .94f, 1f, 1f), x, y + 18f * scale, w, alpha);
        }
        private void drawLocked(Batch batch, float alpha, float x, float y, float w, float h, float scale, boolean hover, int id) {
            drawShell(batch, alpha, x, y, w, h, hover ? .19f : .10f, true, hover, scale);
            drawPadlock(batch, alpha, x + w / 2f, y + 172f * scale, scale, hover);
            centered(batch, hub.pageTitleFont(), "?", new Color(.62f, .82f, .88f, .74f), x, y + 124f * scale, w, alpha);
            centered(batch, hub.pageButtonFont(), "TRAIL  /  CLEAR LEVEL "+id, new Color(.50f, .68f, .75f, .82f), x, y + 38f * scale, w, alpha);
        }
        private void drawShell(Batch batch, float alpha, float x, float y, float w, float h, float glow, boolean locked, boolean hover, float scale) {
            batch.setColor(.012f, locked ? .035f : .095f, locked ? .075f : .19f, (locked ? .82f : .92f) * alpha); batch.draw(hub.pixelTexture(), x, y, w, h);
            Color edge = locked ? new Color(.25f, .48f, .58f, 1f) : new Color(.14f, .86f, 1f, 1f);
            batch.setColor(edge.r, edge.g, edge.b, glow * alpha); float edgeSize = 2.5f * scale;
            batch.draw(hub.pixelTexture(), x, y, w, edgeSize); batch.draw(hub.pixelTexture(), x, y + h - edgeSize, w, edgeSize); batch.draw(hub.pixelTexture(), x, y, edgeSize, h); batch.draw(hub.pixelTexture(), x + w - edgeSize, y, edgeSize, h);
            if (hover) { batch.setColor(edge.r, edge.g, edge.b, (locked ? .10f : .20f) * alpha); batch.draw(hub.pixelTexture(), x + 16f * scale, y + 16f * scale, w - 32f * scale, h - 32f * scale); }
        }
        private void drawPadlock(Batch batch, float alpha, float cx, float bodyY, float scale, boolean hover) {
            float bright = hover ? 1f : .72f;
            batch.setColor(.20f, .67f, .80f, .72f * bright * alpha); batch.draw(hub.pixelTexture(), cx - 40f * scale, bodyY + 58f * scale, 12f * scale, 62f * scale); batch.draw(hub.pixelTexture(), cx + 28f * scale, bodyY + 58f * scale, 12f * scale, 62f * scale); batch.draw(hub.pixelTexture(), cx - 40f * scale, bodyY + 108f * scale, 80f * scale, 12f * scale);
            batch.setColor(.014f, .055f, .105f, alpha); batch.draw(hub.pixelTexture(), cx - 28f * scale, bodyY + 70f * scale, 56f * scale, 38f * scale);
            batch.setColor(.055f, .13f, .22f, .96f * alpha); batch.draw(hub.pixelTexture(), cx - 58f * scale, bodyY, 116f * scale, 78f * scale);
            batch.setColor(.18f, .70f, .82f, .65f * bright * alpha); batch.draw(hub.pixelTexture(), cx - 58f * scale, bodyY + 75f * scale, 116f * scale, 3f * scale); batch.draw(hub.pixelTexture(), cx - 58f * scale, bodyY, 116f * scale, 3f * scale); batch.draw(hub.pixelTexture(), cx - 58f * scale, bodyY, 3f * scale, 78f * scale); batch.draw(hub.pixelTexture(), cx + 55f * scale, bodyY, 3f * scale, 78f * scale);
            batch.setColor(.10f, .25f, .36f, .85f * alpha); batch.draw(hub.pixelTexture(), cx - 52f * scale, bodyY + 7f * scale, 104f * scale, 64f * scale);
            batch.setColor(.006f, .025f, .05f, .95f * alpha); batch.draw(hub.pixelTexture(), cx - 9f * scale, bodyY + 35f * scale, 18f * scale, 17f * scale); batch.draw(hub.pixelTexture(), cx - 4f * scale, bodyY + 19f * scale, 8f * scale, 20f * scale);
        }
        private void drawProjectiles(Batch batch, float alpha, float x, float y, float scale) {
            for (PreviewProjectile projectile : projectiles) {
                float px = x + projectile.x * scale, py = y + projectile.y * scale;
                if (projectile.rocket) {
                    batch.setColor(1f, 1f, 1f, alpha);
                    batch.draw(art.rocketRegion, px - CRIMSON_PREVIEW_ROCKET_WIDTH * scale / 2f,
                        py - CRIMSON_PREVIEW_ROCKET_HEIGHT * scale / 2f,
                        CRIMSON_PREVIEW_ROCKET_WIDTH * scale, CRIMSON_PREVIEW_ROCKET_HEIGHT * scale);
                } else {
                    float boltWidth = GameplayProjectileArt.FRAME_WIDTH * scale;
                    float boltHeight = GameplayProjectileArt.FRAME_HEIGHT * scale;
                    batch.setColor(1f, 1f, 1f, alpha);
                    batch.draw(art.pixelBoltTravel.getKeyFrame(projectile.age), px - boltWidth / 2f, py - boltHeight / 2f,
                        boltWidth, boltHeight);
                }
            }
        }
    }
    private void centered(Batch batch, com.badlogic.gdx.graphics.g2d.BitmapFont font, String text, Color color, float x, float y, float width, float alpha) { font.setColor(color.r, color.g, color.b, color.a * alpha); font.draw(batch, text, x, y + font.getCapHeight(), width, Align.center, false); }
    private static final class PreviewArt {
        final Texture idleTexture, shootTexture; final Animation<TextureRegion> idleAnimation, shootAnimation;
        final TextureRegion rocketRegion, muzzleFlashRegion; final Animation<TextureRegion> pixelBoltTravel; final float fireInterval, projectileSpeed; final boolean rocketPreview, continuousShootOnHover, fireImmediately;
        PreviewArt(Texture idleTexture, Texture shootTexture, Animation<TextureRegion> idleAnimation, Animation<TextureRegion> shootAnimation,
                   TextureRegion rocketRegion, TextureRegion muzzleFlashRegion, Animation<TextureRegion> pixelBoltTravel,
                   float fireInterval, float projectileSpeed, boolean rocketPreview, boolean continuousShootOnHover) {
            this.idleTexture = idleTexture; this.shootTexture = shootTexture; this.idleAnimation = idleAnimation; this.shootAnimation = shootAnimation;
            this.rocketRegion = rocketRegion; this.muzzleFlashRegion = muzzleFlashRegion; this.pixelBoltTravel = pixelBoltTravel; this.fireInterval = fireInterval; this.projectileSpeed = projectileSpeed; this.rocketPreview = rocketPreview;
            this.continuousShootOnHover = continuousShootOnHover; this.fireImmediately = !rocketPreview;
        }
    }
    /** Small UI-only cadence state. A new hover session yields one immediate volley, then full intervals. */
    static final class PreviewVolleyCadence {
        private final float interval;
        private boolean hovering;
        private float remaining;
        PreviewVolleyCadence(float interval) { this.interval = interval; }
        int poll(float delta, boolean isHovered) {
            if (!isHovered) { reset(); return 0; }
            if (!hovering) { hovering = true; remaining = interval; return 1; }
            remaining -= Math.max(0f, delta);
            int volleys = 0;
            while (remaining <= 0f) { volleys++; remaining += interval; }
            return volleys;
        }
        void reset() { hovering = false; remaining = 0f; }
    }
    private static final class PreviewProjectile { final float x; float y, age; final boolean rocket; PreviewProjectile(float x, float y, boolean rocket) { this.x = x; this.y = y; this.rocket = rocket; } }
}
