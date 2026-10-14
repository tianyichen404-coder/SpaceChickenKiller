package com.spacechickenkiller.game;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.Disposable;

/** Shared expedition-nebula presentation for camera-driven gameplay spaces. */
final class GameplayBackgroundArt implements Disposable {
    static final String NEBULA_PATH = "art/v0.3.0/expedition-nebula.jpg";
    static final float DRAW_WIDTH = 1960f;
    static final float PARALLAX = .15f;

    private final Texture texture;
    private final TextureRegion region;

    GameplayBackgroundArt() {
        texture = new Texture(Gdx.files.internal(NEBULA_PATH), true);
        texture.setFilter(Texture.TextureFilter.MipMapLinearLinear, Texture.TextureFilter.Linear);
        texture.setWrap(Texture.TextureWrap.ClampToEdge, Texture.TextureWrap.ClampToEdge);
        region = new TextureRegion(texture);
    }

    /** Matches the expedition background's padded, camera-relative parallax pass. */
    void draw(SpriteBatch batch, float cameraX, float cameraY, float worldCenterX, float worldCenterY) {
        float height = DRAW_WIDTH * region.getRegionHeight() / region.getRegionWidth();
        float x = cameraX - DRAW_WIDTH / 2f - (cameraX - worldCenterX) * PARALLAX;
        float y = cameraY - height / 2f - (cameraY - worldCenterY) * PARALLAX;
        batch.setColor(.82f, .88f, 1f, 1f);
        batch.draw(region, x, y, DRAW_WIDTH, height);
        batch.setColor(Color.WHITE);
    }

    @Override public void dispose() { texture.dispose(); }
}
