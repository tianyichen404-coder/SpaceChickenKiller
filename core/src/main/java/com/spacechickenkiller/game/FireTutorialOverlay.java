package com.spacechickenkiller.game;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.utils.Align;

/** Rebind-aware, code-drawn firing key guide. Replace only draw() later to use PNG key art. */
public class FireTutorialOverlay extends Actor {
    private final Texture pixel;
    private final BitmapFont font;
    private String keyLabel = "SPACE";
    private boolean pressed, frozen;
    public FireTutorialOverlay(Texture pixel, BitmapFont font) { this.pixel = pixel; this.font = font; setBounds(610f, 115f, 380f, 125f); setTouchable(Touchable.disabled); setVisible(false); }
    public void sync(GameSettings settings, TutorialController tutorial) {
        boolean active = tutorial.isFireTrainingActive(); setVisible(active);
        if (!active || frozen) return;
        int key = settings.getKeyBinding(GameSettings.KeyBinding.SHOOT);
        keyLabel = Input.Keys.toString(key).toUpperCase(); pressed = Gdx.input.isKeyPressed(key);
    }
    public void setFrozen(boolean value) { frozen = value; }
    @Override public void draw(Batch batch, float alpha) {
        float keyWidth = keyLabel.length() > 2 ? 220f : 92f;
        float x = getX() + (getWidth() - keyWidth) / 2f, y = getY() + 38f;
        float inset = pressed ? 2f : 0f;
        batch.setColor(pressed ? .05f : .01f, pressed ? .30f : .10f, pressed ? .46f : .20f, .94f * alpha); batch.draw(pixel, x + inset, y + inset, keyWidth - inset * 2f, 56f - inset * 2f);
        batch.setColor(.10f, .88f, 1f, (pressed ? 1f : .65f) * alpha); batch.draw(pixel, x, y, keyWidth, 2f); batch.draw(pixel, x, y + 54f, keyWidth, 2f);
        font.setColor(pressed ? Color.WHITE : new Color(.68f, .93f, 1f, 1f)); GlyphLayout layout = new GlyphLayout(font, keyLabel);
        font.draw(batch, keyLabel, x, y + (56f + layout.height) / 2f, keyWidth, Align.center, false);
        font.setColor(new Color(.72f, .94f, 1f, 1f)); font.draw(batch, "HOLD TO FIRE", getX(), getY() + 20f, getWidth(), Align.center, false); batch.setColor(Color.WHITE);
    }
}
