package com.spacechickenkiller.game;

import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Touchable;

/** HUD-only warning border and rebind-aware Ability key guide. */
public class AbilityTutorialOverlay extends Actor {
    /** Left-middle safe area: separate from the central narration and lower-right Ability HUD. */
    private static final float KEY_X = 55f, KEY_Y = 300f, KEY_WIDTH = 300f, KEY_HEIGHT = 74f;
    private final Texture pixel;
    private final BitmapFont font;
    private boolean warning, keyGuide, frozen, pressed;
    private String keyName = "F";
    private float elapsed;

    public AbilityTutorialOverlay(Texture pixel, BitmapFont font) {
        this.pixel = pixel;
        this.font = font;
        setBounds(0f, 0f, TutorialBattleScreen.WIDTH, TutorialBattleScreen.HEIGHT);
        setTouchable(Touchable.disabled);
    }

    public void setFrozen(boolean value) { frozen = value; }
    public void sync(GameSettings settings, TutorialController tutorial) {
        warning = tutorial.isAbilityWarningActive();
        keyGuide = tutorial.isAbilityExplanation() || tutorial.isAbilityTrainingActive() || tutorial.isAbilityResolving();
        keyName = Input.Keys.toString(settings.getKeyBinding(GameSettings.KeyBinding.ABILITY)).toUpperCase();
        pressed = tutorial.isAbilityTrainingActive() && com.badlogic.gdx.Gdx.input.isKeyPressed(settings.getKeyBinding(GameSettings.KeyBinding.ABILITY));
        setVisible(warning || keyGuide);
    }

    @Override public void act(float delta) {
        if (!frozen) elapsed += delta;
    }

    @Override public void draw(Batch batch, float parentAlpha) {
        if (warning) drawWarning(batch, parentAlpha);
        if (keyGuide) drawKeyGuide(batch, parentAlpha);
        batch.setColor(Color.WHITE);
    }

    private void drawWarning(Batch batch, float alpha) {
        float pulse = .45f + .55f * Math.abs(MathUtils.sin(elapsed * 16f));
        float glow = 28f + 28f * pulse;
        batch.setColor(1f, .03f, .08f, .34f * pulse * alpha);
        batch.draw(pixel, 0f, 0f, getWidth(), glow);
        batch.draw(pixel, 0f, getHeight() - glow, getWidth(), glow);
        batch.draw(pixel, 0f, 0f, glow, getHeight());
        batch.draw(pixel, getWidth() - glow, 0f, glow, getHeight());
        batch.setColor(1f, .20f, .24f, 1f * pulse * alpha);
        batch.draw(pixel, 0f, 0f, getWidth(), 5f);
        batch.draw(pixel, 0f, getHeight() - 5f, getWidth(), 5f);
        batch.draw(pixel, 0f, 0f, 5f, getHeight());
        batch.draw(pixel, getWidth() - 5f, 0f, 5f, getHeight());
        font.setColor(1f, .30f, .34f, alpha);
        font.draw(batch, "WARNING", 690f, 496f);
        font.setColor(1f, .72f, .72f, .94f * alpha);
        font.draw(batch, "LARGE HOSTILE WAVE DETECTED", 548f, 456f);
    }

    private void drawKeyGuide(Batch batch, float alpha) {
    float glow = pressed ? 1f : .62f + .18f * MathUtils.sin(elapsed * 3f);

    float innerWidth = 170f;
    float innerX = KEY_X + (KEY_WIDTH - innerWidth) / 2f;

    // Background panel
    batch.setColor(.05f, .28f, .40f, .32f * alpha);
    batch.draw(
        pixel,
        KEY_X - 12f,
        KEY_Y - 52f,
        KEY_WIDTH + 24f,
        KEY_HEIGHT + 112f
    );

    // F key border
    batch.setColor(.18f, .90f, 1f, glow * alpha);
    batch.draw(pixel, innerX, KEY_Y, innerWidth, 3f);
    batch.draw(pixel, innerX, KEY_Y + KEY_HEIGHT - 3f, innerWidth, 3f);
    batch.draw(pixel, innerX, KEY_Y, 3f, KEY_HEIGHT);
    batch.draw(pixel, innerX + innerWidth - 3f, KEY_Y, 3f, KEY_HEIGHT);

    // F key background
    batch.setColor(.04f, .16f, .27f, (pressed ? .94f : .74f) * alpha);
    batch.draw(
        pixel,
        innerX + 3f,
        KEY_Y + 3f,
        innerWidth - 6f,
        KEY_HEIGHT - 6f
    );

    // PRESS
    font.setColor(.82f, .98f, 1f, alpha);
    font.draw(
        batch,
        "PRESS",
        KEY_X,
        KEY_Y + KEY_HEIGHT + 30f,
        KEY_WIDTH,
        Align.center,
        false
    );

    // Current ability key
    font.setColor(Color.WHITE);
    font.draw(
        batch,
        keyName,
        innerX,
        KEY_Y + 49f,
        innerWidth,
        Align.center,
        false
    );

    // TO USE ABILITY
    font.setColor(.74f, .95f, 1f, alpha);
    font.draw(
        batch,
        "TO USE ABILITY",
        KEY_X,
        KEY_Y - 20f,
        KEY_WIDTH,
        Align.center,
        false
    );
}
    }