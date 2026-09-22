package com.spacechickenkiller.game;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.utils.Align;

/** HUD-only movement guide. Key state is visual; TutorialController remains the progression authority. */
public class MovementTutorialOverlay extends Group {
    private static final float X = 105f, Y = 118f, KEY_SIZE = 54f, KEY_GAP = 8f;
    private static final float FADE_DURATION = .30f;
    private final KeyCap up;
    private final KeyCap left;
    private final KeyCap down;
    private final KeyCap right;
    private boolean frozen;
    private boolean completionPlaying;

    public MovementTutorialOverlay(Texture pixel, BitmapFont font) {
        setBounds(X, Y, KEY_SIZE * 3f + KEY_GAP * 2f, KEY_SIZE * 2f + KEY_GAP);
        setTouchable(Touchable.disabled);
        up = new KeyCap(pixel, font); up.setPosition(KEY_SIZE + KEY_GAP, KEY_SIZE + KEY_GAP);
        left = new KeyCap(pixel, font); left.setPosition(0f, 0f);
        down = new KeyCap(pixel, font); down.setPosition(KEY_SIZE + KEY_GAP, 0f);
        right = new KeyCap(pixel, font); right.setPosition((KEY_SIZE + KEY_GAP) * 2f, 0f);
        addActor(up); addActor(left); addActor(down); addActor(right);
        setVisible(false);
    }

    public void sync(GameSettings settings, TutorialController tutorial) {
        if (!tutorial.isMovementTrainingActive()) {
            if (!completionPlaying) setVisible(false);
            return;
        }
        if (!isVisible()) { setVisible(true); getColor().a = 1f; }
        if (frozen) return;
        up.setState(key(settings, GameSettings.KeyBinding.MOVE_UP), Gdx.input.isKeyPressed(settings.getKeyBinding(GameSettings.KeyBinding.MOVE_UP)), tutorial.hasUsedUp());
        left.setState(key(settings, GameSettings.KeyBinding.MOVE_LEFT), Gdx.input.isKeyPressed(settings.getKeyBinding(GameSettings.KeyBinding.MOVE_LEFT)), tutorial.hasUsedLeft());
        down.setState(key(settings, GameSettings.KeyBinding.MOVE_DOWN), Gdx.input.isKeyPressed(settings.getKeyBinding(GameSettings.KeyBinding.MOVE_DOWN)), tutorial.hasUsedDown());
        right.setState(key(settings, GameSettings.KeyBinding.MOVE_RIGHT), Gdx.input.isKeyPressed(settings.getKeyBinding(GameSettings.KeyBinding.MOVE_RIGHT)), tutorial.hasUsedRight());
    }

    public boolean isCompletionPlaying() { return completionPlaying; }
    public void playCompletion(Runnable finished) {
        if (completionPlaying) return;
        completionPlaying = true;
        clearActions();
        addAction(Actions.sequence(Actions.fadeOut(FADE_DURATION), Actions.run(() -> {
            setVisible(false);
            completionPlaying = false;
            finished.run();
        })));
    }

    public void setFrozen(boolean value) { frozen = value; }
    @Override public void act(float delta) { if (!frozen) super.act(delta); }

    private String key(GameSettings settings, GameSettings.KeyBinding binding) {
        return Input.Keys.toString(settings.getKeyBinding(binding)).toUpperCase();
    }

    /** Placeholder visual layer; image assets can replace this drawing code without changing state/progression APIs. */
    private static class KeyCap extends Actor {
        private final Texture pixel;
        private final BitmapFont font;
        private String text = "";
        private boolean pressed, used;
        KeyCap(Texture pixel, BitmapFont font) { this.pixel = pixel; this.font = font; setSize(KEY_SIZE, KEY_SIZE); setTouchable(Touchable.disabled); }
        void setState(String label, boolean isPressed, boolean hasBeenUsed) { text = label; pressed = isPressed; used = hasBeenUsed; }
        @Override public void draw(Batch batch, float alpha) {
            float inset = pressed ? 2f : 0f;
            float size = KEY_SIZE - inset * 2f;
            float x = getX() + inset, y = getY() + inset;
            float glow = pressed ? 1f : used ? .72f : .45f;
            batch.setColor(pressed ? .06f : .01f, pressed ? .28f : .10f, pressed ? .42f : .20f, .92f * alpha);
            batch.draw(pixel, x, y, size, size);
            batch.setColor(.10f, .85f, 1f, glow * alpha);
            batch.draw(pixel, x, y, size, 2f); batch.draw(pixel, x, y + size - 2f, size, 2f);
            batch.draw(pixel, x, y, 2f, size); batch.draw(pixel, x + size - 2f, y, 2f, size);
            if (used && !pressed) { batch.setColor(.14f, .90f, 1f, .55f * alpha); batch.draw(pixel, x + size - 9f, y + size - 9f, 5f, 5f); }
            font.setColor(pressed ? Color.WHITE : new Color(.62f, .91f, 1f, 1f));
            GlyphLayout layout = new GlyphLayout(font, text);
            font.draw(batch, text, x, y + (size + layout.height) / 2f, size, Align.center, false);
            batch.setColor(Color.WHITE);
        }
    }
}
