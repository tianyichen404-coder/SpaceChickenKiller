package com.spacechickenkiller.game;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.Disposable;
import java.util.ArrayList;
import java.util.List;

/** Reuses image files only. No dependency on the expedition renderer or simulation. */
final class NormalLevelArt implements Disposable {
    private final List<Texture> textures = new ArrayList<>();
    private TextureRegion player, background, mirroredBackground, heart, fullHeart, emptyHeart;
    private final TextureRegion[] enemies = new TextureRegion[NormalEnemy.Kind.values().length];

    NormalLevelArt(NormalLevelDefinition definition) {
        try {
            player = load("art/v0.3.0/player.png");
            enemies[0] = load("art/v0.3.0/chicken-scout.png");
            enemies[1] = load("art/v0.3.0/chicken-gunner.png");
            enemies[2] = load("art/v0.3.0/chicken-tank.png");
            enemies[3] = load("art/v0.3.0/chicken-commander.png");
            background = load(definition.background);
            mirroredBackground = new TextureRegion(background); mirroredBackground.flip(false, true);
            heart = load("art/shared/pickups/heart_pickup.png");
            fullHeart = load("ui/hud/heart_full.png"); emptyHeart = load("ui/hud/heart_empty.png");
        } catch (RuntimeException error) { dispose(); throw error; }
    }
    private TextureRegion load(String path) {
        Texture texture = new Texture(Gdx.files.internal(path), true); textures.add(texture);
        texture.setFilter(Texture.TextureFilter.MipMapLinearLinear, Texture.TextureFilter.Linear);
        return new TextureRegion(texture);
    }

    void background(SpriteBatch batch, float elapsed) {
        float height = 1600f * background.getRegionHeight() / background.getRegionWidth();
        float scroll = elapsed * 28;
        int tile = (int)Math.floor(scroll / height);
        float offset = scroll - tile * height;
        batch.setColor(.40f, .46f, .60f, 1);
        // Alternating vertical reflections share identical edge pixels, avoiding a hard tile seam.
        for (int i = 0; i < 2; i++) batch.draw(((tile + i) & 1) == 0 ? background : mirroredBackground,
            0, i * height - offset, 1600, height);
        batch.setColor(Color.WHITE);
    }
    void player(SpriteBatch batch, NormalLevelController run, boolean damageFlash) {
        float alpha = damageFlash && run.invulnerable > 0 && ((int)(run.elapsed * 14) & 1) == 0 ? .45f : 1;
        batch.setColor(1, 1, 1, alpha);
        // The artwork points up. This overload has NO rotation or mouse-derived angle.
        batch.draw(player, run.x - 40, run.y - 40, 80, 80);
        batch.setColor(Color.WHITE);
    }
    void enemy(SpriteBatch batch, NormalEnemy enemy, boolean damageFlash) {
        batch.setColor(1, damageFlash && enemy.hitFlash > 0 ? .5f : 1, damageFlash && enemy.hitFlash > 0 ? .5f : 1, 1);
        batch.draw(enemies[enemy.kind.ordinal()], enemy.x - enemy.size / 2, enemy.y - enemy.size / 2,
            enemy.size / 2, enemy.size / 2, enemy.size, enemy.size, 1, 1, 180);
        batch.setColor(Color.WHITE);
    }
    void heart(SpriteBatch batch, NormalLevelController.Heart pickup) {
        float size = 64 + (float)Math.sin(pickup.age * 4) * 3;
        batch.draw(heart, pickup.x - size / 2, pickup.y - size / 2, size, size);
    }
    void health(SpriteBatch batch, int hp, int maxHp) {
        for (int i = 0; i < maxHp; i++) batch.draw(i < hp ? fullHeart : emptyHeart, 1190 + i * 43, 838, 36, 36);
    }
    @Override public void dispose() { for (Texture texture : textures) texture.dispose(); textures.clear(); }
}
