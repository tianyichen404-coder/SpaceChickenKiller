package com.spacechickenkiller.game;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Touchable;

/** Code-drawn rectangular spotlight. Four dark panels retain a transparent opening over the focus target. */
public class TutorialSpotlightOverlay extends Actor {
    private static final float DARK_ALPHA = .67f;
    private final Texture pixel;
    private final Rectangle focus = new Rectangle();
    private final Rectangle start = new Rectangle();
    private final Rectangle target = new Rectangle();
    private boolean enabled;
    private float transition;

    public TutorialSpotlightOverlay(Texture pixel, float width, float height) {
        this.pixel = pixel; setBounds(0f, 0f, width, height); setTouchable(Touchable.disabled);
    }
    public void setFocus(float x, float y, float width, float height, boolean animate) {
        target.set(x, y, width, height);
        if (!enabled || !animate) { focus.set(target); transition = 1f; }
        else { start.set(focus); transition = 0f; }
        enabled = true;
    }
    public void clearFocus() { enabled = false; }
    public boolean isEnabled() { return enabled; }
    @Override public void act(float delta) {
        super.act(delta);
        if (!enabled || transition >= 1f) return;
        transition = Math.min(1f, transition + delta / .20f);
        float t = Interpolation.pow3Out.apply(transition);
        focus.set(start.x + (target.x - start.x) * t, start.y + (target.y - start.y) * t,
                start.width + (target.width - start.width) * t, start.height + (target.height - start.height) * t);
    }
    @Override public void draw(Batch batch, float parentAlpha) {
        if (!enabled) return;
        float width = getWidth(), height = getHeight();
        batch.setColor(0f, 0f, 0f, DARK_ALPHA * parentAlpha);
        batch.draw(pixel, 0f, focus.y + focus.height, width, Math.max(0f, height - (focus.y + focus.height)));
        batch.draw(pixel, 0f, 0f, width, Math.max(0f, focus.y));
        batch.draw(pixel, 0f, focus.y, Math.max(0f, focus.x), focus.height);
        batch.draw(pixel, focus.x + focus.width, focus.y, Math.max(0f, width - (focus.x + focus.width)), focus.height);
        batch.setColor(Color.WHITE);
    }
}
