package com.spacechickenkiller.game;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.utils.Align;

/** Screen-space tutorial objective panel. Its actions are intentionally frozen while battle is paused. */
public class TutorialObjectivePanel extends Group {
    private static final float X = 475f, Y = 718f, WIDTH = 650f, HEIGHT = 130f;
    private final Label heading;
    private final Label objective;
    private final Label description;
    private final Label progress;
    private String stateKey = "";
    private boolean frozen;

    public TutorialObjectivePanel(Texture pixel, BitmapFont headingFont, BitmapFont bodyFont) {
        setBounds(X, Y, WIDTH, HEIGHT);
        setTouchable(Touchable.disabled);
        addActor(new Panel(pixel));
        heading = label("TRAINING OBJECTIVE", bodyFont, 12f, 98f, WIDTH - 24f, 22f, new Color(.42f, .94f, 1f, 1f));
        objective = label("", headingFont, 12f, 66f, WIDTH - 24f, 28f, new Color(.85f, .96f, 1f, 1f));
        description = label("", bodyFont, 12f, 39f, WIDTH - 24f, 23f, new Color(.85f, .96f, 1f, 1f));
        progress = label("", bodyFont, 12f, 10f, WIDTH - 24f, 22f, new Color(.38f, .78f, 1f, .9f));
        addActor(heading); addActor(objective); addActor(description); addActor(progress);
    }

    public void updateObjective(TutorialController tutorial) {
        String nextKey = tutorial.getState().name() + "/" + tutorial.getPhase().name();
        if (!nextKey.equals(stateKey)) {
            stateKey = nextKey;
            objective.setText(tutorial.getHeading());
            description.setText(tutorial.getDescription());
            clearActions();
            getColor().a = 0f;
            setY(Y + 10f);
            addAction(Actions.parallel(Actions.fadeIn(.18f), Actions.moveTo(X, Y, .22f, Interpolation.pow3Out)));
        }
        progress.setText(tutorial.getProgress());
    }

    public void setFrozen(boolean value) { frozen = value; }
    @Override public void act(float delta) { if (!frozen) super.act(delta); }

    private Label label(String text, BitmapFont font, float x, float y, float width, float height, Color color) {
        Label result = new Label(text, new Label.LabelStyle(font, color));
        result.setBounds(x, y, width, height); result.setAlignment(Align.center); result.setTouchable(Touchable.disabled); return result;
    }

    private class Panel extends Actor {
        private final Texture pixel;
        Panel(Texture pixel) { this.pixel = pixel; setBounds(0f, 0f, WIDTH, HEIGHT); setTouchable(Touchable.disabled); }
        @Override public void draw(Batch batch, float alpha) {
            float a = getParent().getColor().a * alpha;
            batch.setColor(.01f, .075f, .16f, .76f * a); batch.draw(pixel, 0f, 0f, WIDTH, HEIGHT);
            batch.setColor(.10f, .82f, 1f, .82f * a); batch.draw(pixel, 0f, HEIGHT - 2f, WIDTH, 2f); batch.draw(pixel, 0f, 0f, WIDTH, 2f);
            batch.draw(pixel, 0f, 0f, 2f, HEIGHT); batch.draw(pixel, WIDTH - 2f, 0f, 2f, HEIGHT);
            batch.setColor(.15f, .65f, 1f, .28f * a); batch.draw(pixel, 22f, 91f, WIDTH - 44f, 1f);
            batch.setColor(Color.WHITE);
        }
    }
}
