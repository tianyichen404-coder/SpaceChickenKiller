package com.spacechickenkiller.game;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.utils.Align;

/** Shared selectable/disabled card for future levels and game modes. */
class SelectionCard extends Group {
    private final MenuHubScreen hub;
    private final boolean enabled;
    private boolean hover;
    private boolean pressed;

    SelectionCard(MenuHubScreen hub, float x, float y, float width, float height,
                  String title, String status, String description, boolean enabled, Runnable action) {
        this.hub = hub;
        this.enabled = enabled;
        setBounds(x, y, width, height);
        setTouchable(Touchable.childrenOnly);

        CardSurface surface = new CardSurface();
        surface.setBounds(0f, 0f, width, height);
        surface.setTouchable(enabled ? Touchable.enabled : Touchable.disabled);
        if (enabled) surface.addListener(new ClickListener() {
            @Override public void enter(InputEvent event, float x, float y, int pointer, Actor fromActor) { hover = true; }
            @Override public void exit(InputEvent event, float x, float y, int pointer, Actor toActor) { hover = false; pressed = false; }
            @Override public boolean touchDown(InputEvent event, float x, float y, int pointer, int button) {
                pressed = super.touchDown(event, x, y, pointer, button); return pressed;
            }
            @Override public void touchUp(InputEvent event, float x, float y, int pointer, int button) { pressed = false; super.touchUp(event, x, y, pointer, button); }
            @Override public void clicked(InputEvent event, float x, float y) { action.run(); }
        });
        addActor(surface);

        Color titleColor = enabled ? Color.WHITE : new Color(.42f, .58f, .66f, 1f);
        Label titleLabel = label(title, hub.pageButtonFont(), titleColor, 16f, height - 74f, width - 32f, 42f);
        Label statusLabel = label(status, hub.pageButtonFont(), enabled ? new Color(.25f, .9f, 1f, 1f) : new Color(.44f, .62f, .70f, .8f),
                16f, height - 112f, width - 32f, 32f);
        Label bodyLabel = label(description, hub.pageButtonFont(), enabled ? new Color(.56f, .84f, 1f, 1f) : new Color(.40f, .55f, .64f, .78f),
                34f, 24f, width - 68f, 72f);
        bodyLabel.setWrap(true);
        addActor(titleLabel); addActor(statusLabel); addActor(bodyLabel);
    }

    private Label label(String text, com.badlogic.gdx.graphics.g2d.BitmapFont font, Color color,
                        float x, float y, float width, float height) {
        Label label = new Label(text, new Label.LabelStyle(font, color));
        label.setAlignment(Align.center); label.setBounds(x, y, width, height); label.setTouchable(Touchable.disabled);
        return label;
    }

    private class CardSurface extends Actor {
        @Override public void draw(Batch batch, float parentAlpha) {
            float alpha = enabled ? parentAlpha : parentAlpha * .62f;
            float brightness = enabled ? (hover ? 1f : .72f) : .28f;
            batch.setColor(.015f, pressed ? .07f : .15f, pressed ? .13f : .26f, .92f * alpha);
            batch.draw(hub.pixelTexture(), getX(), getY(), getWidth(), getHeight());
            batch.setColor(.12f, .82f, 1f, brightness * alpha);
            batch.draw(hub.pixelTexture(), getX(), getY() + getHeight() - 3f, getWidth(), 3f);
            batch.draw(hub.pixelTexture(), getX(), getY(), getWidth(), 2f);
            batch.draw(hub.pixelTexture(), getX(), getY(), 2f, getHeight());
            batch.draw(hub.pixelTexture(), getX() + getWidth() - 2f, getY(), 2f, getHeight());
            batch.setColor(.16f, .68f, 1f, (hover && enabled ? .34f : .12f) * alpha);
            batch.draw(hub.pixelTexture(), getX() + 26f, getY() + 34f, getWidth() - 52f, 1f);
            batch.setColor(Color.WHITE);
        }
    }
}
