package com.spacechickenkiller.game;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Touchable;

/**
 * A deliberately sparse pixel overlay for the Main Menu artwork. The source illustration remains
 * completely intact; these small highlights only become apparent after watching for a few seconds.
 */
final class MainMenuAmbientLayer extends Actor {
    private static final Twinkle[] STARS = {
        new Twinkle(94, 830, 3, .57f, .2f, .72f, .96f, 1f),
        new Twinkle(406, 817, 2, .41f, 1.3f, .46f, .76f, 1f),
        new Twinkle(554, 872, 3, .63f, 2.7f, .43f, .79f, 1f),
        new Twinkle(636, 723, 3, .51f, 4.1f, .48f, .84f, 1f),
        new Twinkle(746, 523, 2, .38f, 5.6f, .38f, .72f, 1f),
        new Twinkle(933, 713, 3, .55f, 6.8f, .56f, .83f, 1f),
        new Twinkle(1076, 736, 2, .43f, 8.2f, .48f, .76f, 1f),
        new Twinkle(1334, 577, 3, .49f, 9.5f, .73f, .48f, 1f),
        new Twinkle(1600, 798, 2, .61f, 10.8f, .84f, .47f, 1f),
        new Twinkle(1540, 851, 2, .36f, 12.4f, .61f, .43f, 1f)
    };
    private static final Glow[] GALAXY_GLOWS = {
        new Glow(1196, 704, .25f, 1.7f, .46f, .26f, 1f),
        new Glow(1308, 614, .22f, 1.3f, .32f, .63f, 1f),
        new Glow(1428, 530, .20f, 1.5f, .38f, .22f, 1f),
        new Glow(1108, 772, .18f, 1.1f, .26f, .61f, 1f)
    };

    private final Texture pixel;
    private float elapsed;

    MainMenuAmbientLayer(Texture pixel) {
        this.pixel = pixel;
        setBounds(0, 0, MenuHubScreen.WIDTH, MenuHubScreen.HEIGHT);
        setTouchable(Touchable.disabled);
    }

    @Override public void act(float delta) {
        super.act(delta);
        // Each element has its own sine period. Keeping elapsed continuous avoids a visible
        // shared reset when the menu has been open for a while.
        elapsed += Math.max(0f, Math.min(delta, .1f));
        if (elapsed > 10_000f) elapsed -= 10_000f;
    }

    @Override public void draw(Batch batch, float parentAlpha) {
        float layerAlpha = getColor().a * parentAlpha;
        if (layerAlpha <= 0f) return;
        drawTwinklingStars(batch, layerAlpha);
        drawGalaxyGlows(batch, layerAlpha);
        drawLargeShipExhaust(batch, layerAlpha);
        drawWingmanAccents(batch, layerAlpha);
        batch.setColor(Color.WHITE);
    }

    private void drawTwinklingStars(Batch batch, float alpha) {
        for (Twinkle star : STARS) {
            float pulse = .16f + .28f * wave(star.speed, star.phase);
            float size = star.size + (wave(star.speed * .67f, star.phase + 1.1f) > .84f ? 1f : 0f);
            batch.setColor(star.r, star.g, star.b, pulse * alpha);
            batch.draw(pixel, star.x - size / 2f, star.y - size / 2f, size, size);
        }
    }

    private void drawGalaxyGlows(Batch batch, float alpha) {
        for (Glow glow : GALAXY_GLOWS) {
            float intensity = (.035f + .055f * wave(glow.speed, glow.phase)) * alpha;
            batch.setColor(glow.r, glow.g, glow.b, intensity);
            batch.draw(pixel, glow.x - 4f, glow.y - 1f, 8f, 2f);
            batch.draw(pixel, glow.x - 1f, glow.y - 4f, 2f, 8f);
        }
    }

    private void drawLargeShipExhaust(Batch batch, float alpha) {
        float driftX = (float)Math.sin(elapsed * .53f) * 1.5f;
        float driftY = (float)Math.cos(elapsed * .41f) * 1f;
        float flicker = .20f + .24f * wave(2.1f, .6f);
        engineGlow(batch, 1307 + driftX, 160 + driftY, flicker, alpha);
        engineGlow(batch, 1384 + driftX, 129 + driftY, flicker * .94f, alpha);
        engineGlow(batch, 1473 + driftX, 100 + driftY, flicker * 1.06f, alpha);
    }

    private void drawWingmanAccents(Batch batch, float alpha) {
        wingmanGlow(batch, 96, 661, .37f, .2f, alpha);
        wingmanGlow(batch, 116, 591, .46f, 2.1f, alpha);
        wingmanGlow(batch, 262, 554, .39f, 3.6f, alpha);
        wingmanGlow(batch, 366, 473, .43f, 5.2f, alpha);
    }

    private void engineGlow(Batch batch, float x, float y, float intensity, float alpha) {
        batch.setColor(.15f, .78f, 1f, intensity * alpha);
        batch.draw(pixel, x - 4f, y - 2f, 8f, 4f);
        batch.setColor(.72f, .96f, 1f, intensity * .82f * alpha);
        batch.draw(pixel, x - 1f, y - 1f, 3f, 3f);
    }

    private void wingmanGlow(Batch batch, float x, float y, float speed, float phase, float alpha) {
        float drift = (float)Math.sin(elapsed * speed + phase) * 1.2f;
        float intensity = .08f + .13f * wave(speed * 2.7f, phase);
        batch.setColor(.2f, .73f, 1f, intensity * alpha);
        batch.draw(pixel, x + drift, y, 4f, 2f);
    }

    private float wave(float speed, float phase) { return .5f + .5f * MathUtils.sin(elapsed * speed + phase); }

    private static final class Twinkle {
        final float x, y, size, speed, phase, r, g, b;
        Twinkle(float x, float y, float size, float speed, float phase, float r, float g, float b) {
            this.x = x; this.y = y; this.size = size; this.speed = speed; this.phase = phase;
            this.r = r; this.g = g; this.b = b;
        }
    }

    private static final class Glow {
        final float x, y, speed, phase, r, g, b;
        Glow(float x, float y, float speed, float phase, float r, float g, float b) {
            this.x = x; this.y = y; this.speed = speed; this.phase = phase;
            this.r = r; this.g = g; this.b = b;
        }
    }
}
