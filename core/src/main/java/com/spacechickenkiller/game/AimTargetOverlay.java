package com.spacechickenkiller.game;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Touchable;

/** Sequential screen-space radar pings used only by the active aiming tutorial. */
public class AimTargetOverlay extends Actor {
    private final Texture pixel;
    private final Vector2 target = new Vector2();
    private float pulse;
    private boolean active, frozen;
    private int targetNumber;

    public AimTargetOverlay(Texture pixel) { this.pixel = pixel; setBounds(0f, 0f, TutorialBattleScreen.WIDTH, TutorialBattleScreen.HEIGHT); setTouchable(Touchable.disabled); setVisible(false); }
    public void sync(TutorialController tutorial) {
        if (!tutorial.isAimTrainingActive()) { active = false; setVisible(false); return; }
        if (!active) { active = true; targetNumber = 1; chooseTarget(); setVisible(true); }
    }
    public boolean hit(float stageX, float stageY) {
        if (!active || target.dst2(stageX, stageY) > 48f * 48f) return false;
        if (targetNumber++ >= 3) { active = false; setVisible(false); }
        else chooseTarget();
        return true;
    }
    /** HUD-stage coordinates shared with tutorial callouts and hit testing. */
    public boolean hasActiveTarget() { return active; }
    public float getTargetX() { return target.x; }
    public float getTargetY() { return target.y; }
    public void setFrozen(boolean value) { frozen = value; }
    @Override public void act(float delta) { if (!frozen && active) pulse += delta; }
    @Override public void draw(Batch batch, float alpha) {
        if (!active) return;
        float cycle = pulse % 1.15f;
        float radius = 16f + cycle * 58f;
        batch.setColor(.08f, .9f, 1f, .18f * (1f - cycle / 1.15f) * alpha);
        batch.draw(pixel, target.x - radius, target.y - radius, radius * 2f, 2f);
        batch.draw(pixel, target.x - radius, target.y + radius - 2f, radius * 2f, 2f);
        batch.draw(pixel, target.x - radius, target.y - radius, 2f, radius * 2f);
        batch.draw(pixel, target.x + radius - 2f, target.y - radius, 2f, radius * 2f);
        batch.setColor(.18f, .95f, 1f, .95f * alpha); batch.draw(pixel, target.x - 7f, target.y - 7f, 14f, 14f);
        batch.setColor(.62f, 1f, 1f, .9f * alpha); batch.draw(pixel, target.x - 2f, target.y - 2f, 4f, 4f);
        batch.setColor(Color.WHITE);
    }
    private void chooseTarget() {
        // Safe central play area: clear of objective panel, hearts, coins, ability, and screen edges.
        float angle = 37f + targetNumber * 113f;
        float radius = 245f + (targetNumber * 73f % 150f);
        target.set(800f + MathUtils.cosDeg(angle) * radius, 430f + MathUtils.sinDeg(angle) * radius);
        target.x = MathUtils.clamp(target.x, 330f, 1270f); target.y = MathUtils.clamp(target.y, 235f, 640f);
        pulse = 0f;
    }
}
