package com.spacechickenkiller.game;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.utils.Align;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/** First Normal-mode character presentation. Preview shots are visual-only UI particles. */
final class CharacterSelectPage extends SimpleMenuPage {
    private static final int FRAME_WIDTH = 40, FRAME_HEIGHT = 48;
    private static final float CARD_WIDTH = 430f, CARD_HEIGHT = 320f, CARD_Y = 155f;
    private static final float DEFAULT_CARD_X = 275f, LOCKED_CARD_X = 895f;
    private static final float PREVIEW_WIDTH = 160f, PREVIEW_HEIGHT = 192f;
    private static final float PREVIEW_X = (CARD_WIDTH - PREVIEW_WIDTH) / 2f, PREVIEW_Y = 75f;
    private final MenuHubScreen hub;
    private final Texture idleTexture, shootTexture;
    private final Animation<TextureRegion> idleAnimation, shootAnimation;
    private final CharacterRoster roster;

    CharacterSelectPage(MenuHubScreen hub) {
        super(hub, "CHARACTER SELECT");
        this.hub = hub;
        idleTexture = pixelTexture("art/player/pixel/player-idle.png");
        shootTexture = pixelTexture("art/player/pixel/player-shoot.png");
        idleAnimation = animation(idleTexture, .085f, 4);
        shootAnimation = animation(shootTexture, .065f, 4);
        roster = new CharacterRoster(hub, idleTexture, shootTexture, idleAnimation, shootAnimation);
        addActor(roster);
    }

    private Texture pixelTexture(String path) {
        Texture texture = new Texture(Gdx.files.internal(path), false);
        texture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        return texture;
    }

    private Animation<TextureRegion> animation(Texture texture, float frameDuration, int expectedFrames) {
        if (texture.getHeight() != FRAME_HEIGHT || texture.getWidth() != FRAME_WIDTH * expectedFrames)
            throw new IllegalArgumentException("Unexpected character preview sheet dimensions");
        TextureRegion[] frames = TextureRegion.split(texture, FRAME_WIDTH, FRAME_HEIGHT)[0];
        if (frames.length != expectedFrames) throw new IllegalArgumentException("Unexpected character preview frame count");
        Animation<TextureRegion> animation = new Animation<>(frameDuration, frames);
        animation.setPlayMode(Animation.PlayMode.LOOP);
        return animation;
    }

    void disposePage() { roster.disposeRoster(); idleTexture.dispose(); shootTexture.dispose(); }

    private final class CharacterCard extends Actor {
        private static final float DEFAULT_HOVER_SCALE = 1.035f;
        private static final float LOCKED_HOVER_SCALE = 1.03f;
        private static final float PREVIEW_FIRE_INTERVAL = .18f;
        private static final float PREVIEW_BOLT_SPEED = 265f;
        // Gameplay hardpoints (-27/+27, +18) scaled from 2x gameplay art to this 4x preview.
        private static final float LEFT_MUZZLE_X = CARD_WIDTH / 2f - 54f;
        private static final float RIGHT_MUZZLE_X = CARD_WIDTH / 2f + 54f;
        private static final float MUZZLE_Y = PREVIEW_Y + PREVIEW_HEIGHT / 2f + 36f;
        private final boolean playable;
        private final List<PreviewBolt> bolts = new ArrayList<>();
        private boolean hover, pressed;
        private float visualScale = 1f, idleTime, shootTime, fireTimer;

        CharacterCard(float x, float y, boolean playable) {
            this.playable = playable;
            setBounds(x, y, CARD_WIDTH, CARD_HEIGHT);
            setTouchable(Touchable.enabled);
            addListener(new ClickListener() {
                @Override public void enter(InputEvent event, float x, float y, int pointer, Actor fromActor) { hover = true; }
                @Override public void exit(InputEvent event, float x, float y, int pointer, Actor toActor) { hover = false; pressed = false; }
                @Override public boolean touchDown(InputEvent event, float x, float y, int pointer, int button) {
                    pressed = super.touchDown(event, x, y, pointer, button); return pressed;
                }
                @Override public void touchUp(InputEvent event, float x, float y, int pointer, int button) { pressed = false; super.touchUp(event, x, y, pointer, button); }
                @Override public void clicked(InputEvent event, float x, float y) {
                    if (CharacterCard.this.playable) hub.selectNormalCharacter(NormalCharacter.DEFAULT);
                }
            });
        }

        @Override public void act(float delta) {
            super.act(delta);
            float targetScale = hover ? (playable ? DEFAULT_HOVER_SCALE : LOCKED_HOVER_SCALE) : 1f;
            visualScale += (targetScale - visualScale) * Math.min(1f, delta * 10f);
            if (!playable) return;
            idleTime += delta;
            if (!hover) { shootTime = 0; fireTimer = 0; bolts.clear(); return; }
            shootTime += delta;
            fireTimer -= delta;
            while (fireTimer <= 0) {
                bolts.add(new PreviewBolt(LEFT_MUZZLE_X, MUZZLE_Y));
                bolts.add(new PreviewBolt(RIGHT_MUZZLE_X, MUZZLE_Y));
                fireTimer += PREVIEW_FIRE_INTERVAL;
            }
            for (Iterator<PreviewBolt> it = bolts.iterator(); it.hasNext();) {
                PreviewBolt bolt = it.next(); bolt.y += PREVIEW_BOLT_SPEED * delta;
                // The inner top edge is the presentation clip boundary; include the glow's full top extent.
                if (bolt.y + 18f > CARD_HEIGHT - 15f) it.remove();
            }
        }

        @Override public void draw(Batch batch, float parentAlpha) {
            float scale = visualScale;
            float x = getX() + (CARD_WIDTH - CARD_WIDTH * scale) / 2f;
            float y = getY() + (CARD_HEIGHT - CARD_HEIGHT * scale) / 2f;
            float width = CARD_WIDTH * scale, height = CARD_HEIGHT * scale;
            if (playable) drawDefault(batch, parentAlpha, x, y, width, height, scale);
            else drawLocked(batch, parentAlpha, x, y, width, height, scale);
            batch.setColor(Color.WHITE);
        }

        private void drawDefault(Batch batch, float alpha, float x, float y, float w, float h, float scale) {
            boolean selected = hub.selectedNormalCharacter() == NormalCharacter.DEFAULT;
            float glow = hover ? .82f : (selected ? .42f : .22f);
            drawCardShell(batch, alpha, x, y, w, h, glow, false);
            TextureRegion frame = (hover ? shootAnimation : idleAnimation).getKeyFrame(hover ? shootTime : idleTime);
            batch.setColor(1f, 1f, 1f, alpha);
            batch.draw(frame, x + PREVIEW_X * scale, y + PREVIEW_Y * scale, PREVIEW_WIDTH * scale, PREVIEW_HEIGHT * scale);
            if (hover) drawBolts(batch, alpha, x, y, scale);
            drawCentered(batch, hub.pageButtonFont(), "DEFAULT", Color.WHITE, x, y + 42f * scale, w, alpha);
            drawCentered(batch, hub.hudSmallFont(), "SELECTED", new Color(.34f, .94f, 1f, 1f), x, y + 18f * scale, w, alpha);
        }

        private void drawLocked(Batch batch, float alpha, float x, float y, float w, float h, float scale) {
            drawCardShell(batch, alpha, x, y, w, h, hover ? .19f : .10f, true);
            drawPadlock(batch, alpha, x + w / 2f, y + 172f * scale, scale);
            drawCentered(batch, hub.pageTitleFont(), "?", new Color(.62f, .82f, .88f, .74f), x, y + 124f * scale, w, alpha);
            drawCentered(batch, hub.pageButtonFont(), "LOCKED", new Color(.50f, .68f, .75f, .82f), x, y + 38f * scale, w, alpha);
        }

        /** Pixel padlock: dark body, readable U-shaped shackle, cyan edge, and a small keyhole. */
        private void drawPadlock(Batch batch, float alpha, float cx, float bodyY, float scale) {
            float bright = hover ? 1f : .72f;
            // Outer U shackle, then its dark cut-out, keeping the silhouette crisp at every scale.
            batch.setColor(.20f, .67f, .80f, .72f * bright * alpha);
            batch.draw(hub.pixelTexture(), cx - 40f * scale, bodyY + 58f * scale, 12f * scale, 62f * scale);
            batch.draw(hub.pixelTexture(), cx + 28f * scale, bodyY + 58f * scale, 12f * scale, 62f * scale);
            batch.draw(hub.pixelTexture(), cx - 40f * scale, bodyY + 108f * scale, 80f * scale, 12f * scale);
            batch.setColor(.014f, .055f, .105f, alpha);
            batch.draw(hub.pixelTexture(), cx - 28f * scale, bodyY + 70f * scale, 56f * scale, 38f * scale);

            // Solid dark blue-gray lock body with a restrained cyan outline.
            batch.setColor(.055f, .13f, .22f, .96f * alpha);
            batch.draw(hub.pixelTexture(), cx - 58f * scale, bodyY, 116f * scale, 78f * scale);
            batch.setColor(.18f, .70f, .82f, .65f * bright * alpha);
            batch.draw(hub.pixelTexture(), cx - 58f * scale, bodyY + 75f * scale, 116f * scale, 3f * scale);
            batch.draw(hub.pixelTexture(), cx - 58f * scale, bodyY, 116f * scale, 3f * scale);
            batch.draw(hub.pixelTexture(), cx - 58f * scale, bodyY, 3f * scale, 78f * scale);
            batch.draw(hub.pixelTexture(), cx + 55f * scale, bodyY, 3f * scale, 78f * scale);
            batch.setColor(.10f, .25f, .36f, .85f * alpha);
            batch.draw(hub.pixelTexture(), cx - 52f * scale, bodyY + 7f * scale, 104f * scale, 64f * scale);

            // Square pixel keyhole head and stem; it remains visibly darker than the lock body.
            batch.setColor(.006f, .025f, .05f, .95f * alpha);
            batch.draw(hub.pixelTexture(), cx - 9f * scale, bodyY + 35f * scale, 18f * scale, 17f * scale);
            batch.draw(hub.pixelTexture(), cx - 4f * scale, bodyY + 19f * scale, 8f * scale, 20f * scale);
            batch.setColor(.25f, .78f, .88f, .28f * bright * alpha);
            batch.draw(hub.pixelTexture(), cx - 5f * scale, bodyY + 48f * scale, 10f * scale, 2f * scale);
        }

        private void drawCardShell(Batch batch, float alpha, float x, float y, float w, float h, float glow, boolean locked) {
            batch.setColor(.012f, locked ? .035f : .095f, locked ? .075f : .19f, (locked ? .82f : .92f) * alpha);
            batch.draw(hub.pixelTexture(), x, y, w, h);
            Color edge = locked ? new Color(.25f, .48f, .58f, 1f) : new Color(.14f, .86f, 1f, 1f);
            batch.setColor(edge.r, edge.g, edge.b, glow * alpha);
            float edgeSize = 2.5f * visualScale;
            batch.draw(hub.pixelTexture(), x, y, w, edgeSize);
            batch.draw(hub.pixelTexture(), x, y + h - edgeSize, w, edgeSize);
            batch.draw(hub.pixelTexture(), x, y, edgeSize, h);
            batch.draw(hub.pixelTexture(), x + w - edgeSize, y, edgeSize, h);
            if (hover) {
                batch.setColor(edge.r, edge.g, edge.b, (locked ? .10f : .20f) * alpha);
                batch.draw(hub.pixelTexture(), x + 16f * visualScale, y + 16f * visualScale, w - 32f * visualScale, h - 32f * visualScale);
            }
        }

        private void drawBolts(Batch batch, float alpha, float x, float y, float scale) {
            for (PreviewBolt bolt : bolts) {
                float bx = x + bolt.x * scale, by = y + bolt.y * scale;
                batch.setColor(.12f, .82f, 1f, .22f * alpha);
                batch.draw(hub.pixelTexture(), bx - 5f * scale, by - 8f * scale, 10f * scale, 26f * scale);
                batch.setColor(.72f, 1f, 1f, alpha);
                batch.draw(hub.pixelTexture(), bx - 1.5f * scale, by - 5f * scale, 3f * scale, 20f * scale);
            }
        }

        private void drawCentered(Batch batch, com.badlogic.gdx.graphics.g2d.BitmapFont font, String text, Color color,
                                  float x, float y, float width, float alpha) {
            font.setColor(color.r, color.g, color.b, color.a * alpha);
            font.draw(batch, text, x, y + font.getCapHeight(), width, Align.center, false);
        }
    }

    private static final class PreviewBolt {
        final float x;
        float y;
        PreviewBolt(float x, float y) { this.x = x; this.y = y; }
    }
}
