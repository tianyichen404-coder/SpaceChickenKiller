package com.spacechickenkiller.game;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.utils.Align;

/** Final Training presentation. It is visual-only; TutorialBattleScreen owns reward and navigation decisions. */
public class TrainingCompleteOverlay extends Group {
    private static final float CONTINUE_DELAY = 1f;
    private final Image dim;
    private final Image panelBorder;
    private final Image panel;
    private final Label title;
    private final Label certification;
    private final Label reward;
    private final Label continuePrompt;
    private float elapsed;
    private boolean active;

    public TrainingCompleteOverlay(Texture pixel, BitmapFont titleFont, BitmapFont bodyFont, float width, float height) {
        setSize(width, height);
        setTouchable(Touchable.disabled);
        dim = new Image(pixel); dim.setBounds(0f, 0f, width, height); dim.setColor(0f, 0f, 0f, .72f);
        panelBorder = new Image(pixel); panelBorder.setBounds(426f, 246f, 748f, 398f); panelBorder.setColor(.18f, .86f, 1f, .86f);
        panel = new Image(pixel); panel.setBounds(430f, 250f, 740f, 390f); panel.setColor(.018f, .09f, .17f, .96f);
        title = label("TRAINING COMPLETE", titleFont, 470f, 545f, 660f, 54f, new Color(.50f, .96f, 1f, 1f));
        certification = label("PILOT CERTIFICATION\nPASSED", bodyFont, 500f, 452f, 600f, 70f, new Color(.88f, .98f, 1f, 1f));
        reward = label("", titleFont, 500f, 340f, 600f, 72f, new Color(1f, .79f, .27f, 1f));
        continuePrompt = label("CLICK ANYWHERE TO CONTINUE\nor press SPACE", bodyFont, 450f, 192f, 700f, 46f, new Color(.52f, .90f, 1f, 1f));
        addActor(dim); addActor(panelBorder); addActor(panel); addActor(title); addActor(certification); addActor(reward); addActor(continuePrompt);
        setVisible(false);
    }

    public void show(boolean debugRun, boolean rewardGranted) {
        active = true;
        elapsed = 0f;
        reward.setText(debugRun ? "DEBUG RUN\nREWARD NOT SAVED"
            : rewardGranted ? "REWARD\n+ 100 COINS" : "TRAINING REWARD\nALREADY CLAIMED");
        setVisible(true);
        dim.getColor().a = 0f;
        panelBorder.getColor().a = 0f;
        panel.getColor().a = 0f;
        title.getColor().a = 0f;
        certification.getColor().a = 0f;
        reward.getColor().a = 0f;
        continuePrompt.clearActions();
        continuePrompt.setVisible(false);
        dim.addAction(Actions.fadeIn(.35f, Interpolation.fade));
        panelBorder.addAction(Actions.fadeIn(.32f, Interpolation.fade));
        panel.addAction(Actions.fadeIn(.32f, Interpolation.fade));
        title.addAction(Actions.fadeIn(.28f, Interpolation.fade));
        certification.addAction(Actions.sequence(Actions.delay(.12f), Actions.fadeIn(.28f, Interpolation.fade)));
        reward.addAction(Actions.sequence(Actions.delay(.22f), Actions.fadeIn(.28f, Interpolation.fade)));
    }

    public boolean isActive() { return active; }
    public boolean canContinue() { return active && elapsed >= CONTINUE_DELAY; }
    @Override public void act(float delta) {
        super.act(delta);
        if (!active) return;
        elapsed += delta;
        if (elapsed >= CONTINUE_DELAY && !continuePrompt.isVisible()) {
            continuePrompt.setVisible(true);
            continuePrompt.addAction(Actions.forever(Actions.sequence(Actions.fadeOut(.65f), Actions.fadeIn(.65f))));
        }
    }

    private Label label(String text, BitmapFont font, float x, float y, float width, float height, Color color) {
        Label result = new Label(text, new Label.LabelStyle(font, color));
        result.setBounds(x, y, width, height);
        result.setAlignment(Align.center);
        result.setTouchable(Touchable.disabled);
        return result;
    }
}
