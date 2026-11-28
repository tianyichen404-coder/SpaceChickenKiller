package com.spacechickenkiller.game;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.Disposable;
import java.util.LinkedHashMap;
import java.util.Map;

/** Original upright 40px teammate frames, with no legacy hull rotation or extra exhaust. */
final class TankArt implements Disposable {
    private final Map<String, Texture> textures = new LinkedHashMap<>();
    private final Map<String, TextureRegion[]> frames = new LinkedHashMap<>();
    TankArt() {
        try {
            for (String name : new String[]{"fly", "shield_on", "shield_hit", "shield_break", "shield_off", "shield_return", "hit", "destroy"}) {
                Texture texture = new Texture(Gdx.files.internal("art/v0.3.0/enemies/tank/bulwark_bubble-" + name + ".png"));
                textures.put(name, texture);
                texture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
                int count = name.equals("destroy") ? 10 : name.equals("hit") ? 4 :
                    name.equals("shield_hit") || name.equals("shield_break") || name.equals("shield_return") ? 6 : 8;
                if (texture.getWidth() != count * 40 || texture.getHeight() != 40)
                    throw new IllegalArgumentException("Invalid Tank strip: " + name);
                frames.put(name, TextureRegion.split(texture, 40, 40)[0]);
            }
        } catch (RuntimeException error) { dispose(); throw error; }
    }
    void draw(Batch batch, float x, float y, float size, TankShield shield, float age) {
        draw(batch, x, y, size, shield == null ? "shield_on" : shield.animation,
            shield == null ? age : shield.animationAge);
    }
    void draw(Batch batch, float x, float y, float size, String name, float age) {
        float duration = name.equals("hit") || name.equals("shield_hit") ? .07f :
            name.equals("fly") || name.equals("shield_on") || name.equals("shield_off") ? .10f : .08f;
        TextureRegion[] strip = frames.get(name);
        boolean loop = name.equals("fly") || name.equals("shield_on") || name.equals("shield_off");
        int index = Math.max(0, (int)(age / duration));
        index = loop ? index % strip.length : Math.min(index, strip.length - 1);
        batch.draw(strip[index], x - size / 2f, y - size / 2f, size, size);
    }
    public void dispose() { for (Texture texture : textures.values()) texture.dispose(); textures.clear(); }
}
