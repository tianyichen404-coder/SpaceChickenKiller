package com.spacechickenkiller.game;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Disposable;

/** Reusable, render-only arcade warning sequence. Its host owns the actual simulation pause. */
final class BossWarningOverlay implements Disposable {
    /** Presentation-only warning: gameplay remains responsive while the Boss is held inactive. */
    static final float DURATION = 3f;
    private static final float W = 1600f, H = 900f;
    private final BitmapFont criticalFont = GameFonts.hud(20);
    private final BitmapFont titleFont = GameFonts.primary(66);
    private final BitmapFont systemFont = GameFonts.system(32);
    private float elapsed = -1f;

    void start() { elapsed = 0f; }
    boolean isActive() { return elapsed >= 0f; }
    /** @return true exactly once when the animation ends. */
    boolean update(float delta) {
        if (!isActive()) return false;
        elapsed += Math.max(0f, delta);
        if (elapsed < DURATION) return false;
        elapsed = -1f;
        return true;
    }

    void draw(ShapeRenderer shapes, SpriteBatch batch, OrthographicCamera camera) {
        if (!isActive()) return;
        float enter = clamp(elapsed / .42f);
        float exit = elapsed <= 2.60f ? 1f : 1f - clamp((elapsed - 2.60f) / .40f);
        float alpha = Math.min(enter, exit);
        float pulse = .62f + .38f * (float)Math.sin(elapsed * 15f);
        shapes.setProjectionMatrix(camera.combined);
        GdxBlend.enable();
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        shapes.setColor(.006f, .008f, .022f, .68f * alpha); shapes.rect(0, 0, W, H);
        float bandOffset = (1f - enter) * 54f;
        hazardBand(shapes, H - 76f + bandOffset, 58f, alpha, true);
        hazardBand(shapes, 18f - bandOffset, 58f, alpha, false);
        float radius = 150f + pulse * 12f;
        shapes.setColor(.12f, .86f, 1f, .10f * alpha); shapes.circle(W / 2f, H / 2f, radius + 35f, 64);
        shapes.setColor(.85f, .12f, .67f, .24f * alpha); shapes.circle(W / 2f, H / 2f, radius, 48);
        shapes.setColor(.28f, .93f, 1f, .70f * alpha); shapes.rect(W / 2f - radius - 28f, H / 2f - 1f, radius * 2f + 56f, 2f);
        shapes.rect(W / 2f - 1f, H / 2f - radius - 28f, 2f, radius * 2f + 56f);
        float bannerScale = .82f + .18f * clamp((elapsed - .26f) / .18f);
        float bannerW = 900f * bannerScale, bannerH = 112f;
        float bannerX = (W - bannerW) / 2f, bannerY = H / 2f - bannerH / 2f;
        shapes.setColor(.08f, .012f, .11f, .97f * alpha); shapes.rect(bannerX, bannerY, bannerW, bannerH);
        shapes.setColor(.96f, .08f, .61f, alpha); shapes.rect(bannerX, bannerY + bannerH - 6f, bannerW, 6f);
        shapes.setColor(.22f, .93f, 1f, .88f * alpha); shapes.rect(bannerX, bannerY, 6f, bannerH); shapes.rect(bannerX + bannerW - 6f, bannerY, 6f, bannerH);
        shapes.end();
        batch.setProjectionMatrix(camera.combined);
        batch.begin();
        drawText(batch, criticalFont, "CRITICAL", 0, 575, W, Color.YELLOW, alpha * (.55f + .45f * pulse));
        drawText(batch, titleFont, "WARNING: BOSS", 0, 485, W, new Color(1f, .24f, .72f, alpha), alpha);
        drawText(batch, systemFont, "THREAT LEVEL: CRITICAL", 0, 385, W, Color.CYAN, alpha);
        batch.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);
    }

    private void hazardBand(ShapeRenderer shapes, float y, float height, float alpha, boolean top) {
        shapes.setColor(.015f, .012f, .02f, .98f * alpha); shapes.rect(0, y, W, height);
        for (int x = -30; x < W + 40; x += 44) {
            float offset = ((int)(elapsed * 90f) % 44);
            shapes.setColor(1f, .66f, .08f, .92f * alpha);
            shapes.triangle(x + offset, y, x + 24 + offset, y, x + 44 + offset, y + height);
        }
        shapes.setColor(.20f, .94f, 1f, .65f * alpha);
        shapes.rect(0, top ? y : y + height - 2f, W, 2f);
    }

    private void drawText(SpriteBatch batch, BitmapFont font, String value, float x, float y, float width, Color color, float alpha) {
        font.setColor(color.r, color.g, color.b, color.a * alpha);
        font.draw(batch, value, x, y, width, Align.center, false);
    }

    private static float clamp(float value) { return Math.max(0f, Math.min(1f, value)); }
    @Override public void dispose() { criticalFont.dispose(); titleFont.dispose(); systemFont.dispose(); }

    /** Keeps GL blend setup concise without coupling the overlay to either gameplay screen. */
    private static final class GdxBlend {
        static void enable() { com.badlogic.gdx.Gdx.gl.glEnable(GL20.GL_BLEND); com.badlogic.gdx.Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA); }
    }
}
