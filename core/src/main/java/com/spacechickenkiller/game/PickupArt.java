package com.spacechickenkiller.game;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.utils.Disposable;
import java.util.EnumMap;
import java.util.Map;

/** Shared pickup artwork for Normal, Roguelike, Training and the encyclopedia. */
final class PickupArt implements Disposable {
    static final float DISPLAY_SIZE = 64f;
    private static final Map<PickupType, String> SPRITE_PATHS = new EnumMap<>(PickupType.class);
    static {
        SPRITE_PATHS.put(PickupType.HEART, "art/shared/pickups/heart.png");
        SPRITE_PATHS.put(PickupType.SHIELD, "art/shared/pickups/shield.png");
        SPRITE_PATHS.put(PickupType.RAPID_FIRE, "art/shared/pickups/rapid_fire.png");
        SPRITE_PATHS.put(PickupType.DAMAGE_BOOST, "art/shared/pickups/damage_boost.png");
        SPRITE_PATHS.put(PickupType.ABILITY_CHARGE, "art/shared/pickups/ability_charge.png");
        SPRITE_PATHS.put(PickupType.EMP, "art/shared/pickups/emp.png");
    }

    private final Map<PickupType, Texture> textures = new EnumMap<>(PickupType.class);
    private final Map<PickupType, TextureRegion> regions = new EnumMap<>(PickupType.class);

    PickupArt() {
        try {
            for (Map.Entry<PickupType, String> entry : SPRITE_PATHS.entrySet()) {
                Texture texture = new Texture(Gdx.files.internal(entry.getValue()), false);
                if (texture.getWidth() != 32 || texture.getHeight() != 32) {
                    texture.dispose();
                    throw new IllegalArgumentException("Unexpected pickup dimensions: " + entry.getValue());
                }
                texture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
                texture.setWrap(Texture.TextureWrap.ClampToEdge, Texture.TextureWrap.ClampToEdge);
                textures.put(entry.getKey(), texture);
                regions.put(entry.getKey(), new TextureRegion(texture));
            }
        } catch (RuntimeException error) {
            dispose();
            throw error;
        }
    }

    /** XP and Run Coins deliberately keep their approved procedural presentation. */
    void drawProceduralPass(ShapeRenderer shapes, Iterable<? extends CombatPickup> pickups) {
        drawProceduralPass(shapes, pickups, false);
    }

    void drawRoguelikeProceduralPass(ShapeRenderer shapes, Iterable<? extends CombatPickup> pickups) {
        drawProceduralPass(shapes, pickups, true);
    }

    private void drawProceduralPass(ShapeRenderer shapes, Iterable<? extends CombatPickup> pickups, boolean expiryBlink) {
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        for (CombatPickup pickup : pickups)
            if (!expiryBlink || visibleForRoguelike(pickup.type, pickup.age)) drawProcedural(shapes, pickup);
        shapes.end();
    }

    /** Draws every PNG-backed pickup through the exact path shared by all modes. */
    void drawSpritePass(Batch batch, Iterable<? extends CombatPickup> pickups) {
        drawSpritePass(batch, pickups, false);
    }

    void drawRoguelikeSpritePass(Batch batch, Iterable<? extends CombatPickup> pickups) {
        drawSpritePass(batch, pickups, true);
    }

    private void drawSpritePass(Batch batch, Iterable<? extends CombatPickup> pickups, boolean expiryBlink) {
        for (CombatPickup pickup : pickups)
            if (!expiryBlink || visibleForRoguelike(pickup.type, pickup.age)) drawSprite(batch, pickup.type, pickup.x, pickup.y, pickup.age);
    }

    static boolean visibleForRoguelike(PickupType type, float age) {
        return !RogueRun.hasExpiringPickupEffect(type) || age < RogueRun.PICKUP_BLINK_START
            || ((int)((age - RogueRun.PICKUP_BLINK_START) / RogueRun.PICKUP_BLINK_INTERVAL) & 1) == 0;
    }

    boolean drawSprite(Batch batch, PickupType type, float x, float y, float age) {
        TextureRegion region = regions.get(type);
        if (region == null) return false;
        float alpha = .94f + .06f * ((float)Math.sin(age * 4f) + 1f) * .5f;
        batch.setColor(1f, 1f, 1f, alpha);
        batch.draw(region, x - DISPLAY_SIZE / 2f, y - DISPLAY_SIZE / 2f, DISPLAY_SIZE, DISPLAY_SIZE);
        batch.setColor(1f, 1f, 1f, 1f);
        return true;
    }

    /** Used by Training's scripted Heart while its separate tutorial collision object stays unchanged. */
    void drawHeart(Batch batch, float x, float y, float age) {
        drawSprite(batch, PickupType.HEART, x, y, age);
    }

    private static void drawProcedural(ShapeRenderer shapes, CombatPickup pickup) {
        float pulse = 1f + .10f * (float)Math.sin(pickup.age * 5f);
        switch (pickup.type) {
            case RUN_COIN:
                halo(shapes, pickup, 1f, .65f, .12f, pulse);
                shapes.setColor(1f, .71f, .11f, 1f); shapes.circle(pickup.x, pickup.y, 8f, 8);
                shapes.setColor(1f, .95f, .63f, 1f);
                shapes.triangle(pickup.x, pickup.y + 4.5f, pickup.x - 3.5f, pickup.y, pickup.x, pickup.y - 4.5f);
                shapes.triangle(pickup.x, pickup.y + 4.5f, pickup.x + 3.5f, pickup.y, pickup.x, pickup.y - 4.5f);
                break;
            case XP:
                halo(shapes, pickup, .2f, 1f, .7f, pulse);
                shapes.setColor(.3f, 1f, .73f, 1f);
                shapes.triangle(pickup.x, pickup.y + 8f, pickup.x - 6f, pickup.y, pickup.x + 6f, pickup.y);
                shapes.triangle(pickup.x, pickup.y - 8f, pickup.x - 6f, pickup.y, pickup.x + 6f, pickup.y);
                shapes.setColor(.8f, 1f, .9f, 1f);
                shapes.triangle(pickup.x, pickup.y + 6f, pickup.x - 4f, pickup.y, pickup.x, pickup.y);
                break;
            default:
                break;
        }
    }

    private static void halo(ShapeRenderer shapes, CombatPickup pickup, float r, float g, float b, float pulse) {
        shapes.setColor(r, g, b, .16f);
        shapes.circle(pickup.x, pickup.y, 17f * pulse, 16);
    }

    @Override public void dispose() {
        for (Texture texture : textures.values()) texture.dispose();
        textures.clear();
        regions.clear();
    }
}
