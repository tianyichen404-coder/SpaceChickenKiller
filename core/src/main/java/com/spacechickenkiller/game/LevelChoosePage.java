package com.spacechickenkiller.game;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.utils.Align;

class LevelChoosePage extends SimpleMenuPage {
    LevelChoosePage(final MenuHubScreen hub) {
        super(hub, "LEVEL SELECT");
        mode(hub, 195, "TRAINING", "Learn movement, aiming, shooting and abilities.", () -> hub.launchBattle(false));
        mode(hub, 825, "ROGUELIKE EXPEDITION", "Survive 5 minutes, build your ship, defeat the commander.", () -> hub.launchBattle(true));
    }
    private void mode(final MenuHubScreen hub, float x, String name, String description, final Runnable action) {
        Actor button = new Actor() {
            @Override public void draw(Batch batch, float alpha) {
                batch.setColor(.03f, .18f, .28f, alpha); batch.draw(hub.pixelTexture(), getX(), getY(), getWidth(), getHeight());
                batch.setColor(.3f, .85f, 1, alpha); batch.draw(hub.pixelTexture(), getX(), getY() + getHeight() - 3, getWidth(), 3);
                batch.setColor(Color.WHITE);
            }
        };
        button.setBounds(x, 255, 570, 195);
        button.addListener(new ClickListener() { @Override public void clicked(InputEvent e, float x, float y) { action.run(); } });
        addActor(button);
        Label title = new Label(name, new Label.LabelStyle(hub.pageButtonFont(), Color.WHITE));
        title.setAlignment(Align.center); title.setBounds(x + 15, 365, 540, 55);
        title.setTouchable(com.badlogic.gdx.scenes.scene2d.Touchable.disabled); addActor(title);
        Label body = new Label(description, new Label.LabelStyle(hub.pageButtonFont(), new Color(.55f, .85f, 1, 1)));
        body.setWrap(true); body.setAlignment(Align.center); body.setBounds(x + 30, 280, 510, 80);
        body.setTouchable(com.badlogic.gdx.scenes.scene2d.Touchable.disabled); addActor(body);
    }
}
