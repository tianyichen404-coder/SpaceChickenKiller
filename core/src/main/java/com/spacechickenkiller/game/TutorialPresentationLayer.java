package com.spacechickenkiller.game;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.utils.Align;

/** Reusable cinematic guidance layer: spotlight, typewriter narration, callouts, and Continue timing. */
public class TutorialPresentationLayer extends Group {
    private static final float CONTINUE_DELAY = 2f;
    private static final float INTRO_DELAY = 2f;
    private static final float TARGET_DELAY = 2f;
    private static final float CONTINUE_GAP = 28f, CONTINUE_HEIGHT = 35f, EDGE_MARGIN = 18f;
    private final TutorialSpotlightOverlay spotlight;
    private final TypewriterLabel title;
    private final TypewriterLabel body;
    private final Label continuePrompt;
    private final Label callout;
    private final NarrativePanel panel;
    private TutorialController.Phase lastPhase;
    private float afterText;
    private boolean awaitingContinue, autoContinue, autoContinueReady, frozen;

    public TutorialPresentationLayer(Texture pixel, BitmapFont titleFont, BitmapFont bodyFont, float width, float height) {
        setSize(width, height); setTouchable(Touchable.disabled);
        spotlight = new TutorialSpotlightOverlay(pixel, width, height); addActor(spotlight);
        panel = new NarrativePanel(pixel); panel.setBounds(420f, 286f, 760f, 210f); addActor(panel);
        title = typewriter(titleFont, 450f, 430f, 700f, 38f, new Color(.45f, .95f, 1f, 1f));
        body = typewriter(bodyFont, 462f, 338f, 676f, 80f, new Color(.88f, .97f, 1f, 1f)); body.setWrap(true);
        continuePrompt = label("CLICK ANYWHERE TO CONTINUE", bodyFont, 450f, 298f, 700f, 35f, new Color(.52f, .90f, 1f, 1f));
        callout = label("", bodyFont, 100f, 255f, 280f, 58f, new Color(.86f, .97f, 1f, 1f));
        addActor(title); addActor(body); addActor(continuePrompt); addActor(callout);
        hideNarrative(); callout.setVisible(false);
    }

    public void sync(TutorialController tutorial) {
        if (!tutorial.isReady()) { setVisible(false); return; }
        if (!isVisible()) setVisible(true);
        if (tutorial.getPhase() == lastPhase) return;
        lastPhase = tutorial.getPhase();
        afterText = 0f; awaitingContinue = false; autoContinue = false; autoContinueReady = false;
        continuePrompt.clearActions(); continuePrompt.getColor().a = 1f; continuePrompt.setVisible(false); callout.setVisible(false);
        switch (lastPhase) {
            case INTRO_WELCOME: showNarrative(tutorial, 420f, 286f, 760f, 210f, 410f, 280f, 780f, 260f, false); break;
            case INTRO_OVERVIEW: showNarrative(tutorial, 420f, 286f, 760f, 210f, 410f, 280f, 780f, 260f, false); break;
            case EXPLAIN_MOVEMENT:
            case EXPLAIN_AIMING:
                showNarrative(tutorial, 405f, 392f, 790f, 190f, 395f, 386f, 810f, 230f, false);
                spotlight.setFocus(465f, 706f, 670f, 154f, true);
                break;
            case EXPLAIN_TARGET:
                showNarrative(tutorial, 405f, 220f, 790f, 220f, 395f, 214f, 810f, 275f, false); break;
            case EXPLAIN_XP:
            case EXPLAIN_RUN_COINS:
                showNarrative(tutorial, 405f, 245f, 790f, 250f, 395f, 239f, 810f, 305f, false); break;
            case EXPLAIN_CHASERS:
            case EXPLAIN_SHOOTER:
                showNarrative(tutorial, 405f, 280f, 790f, 220f, 395f, 274f, 810f, 275f, false); break;
            case EXPLAIN_HEALTH:
                showNarrative(tutorial, 405f, 245f, 790f, 270f, 395f, 239f, 810f, 325f, false);
                spotlight.setFocus(18f, 808f, 170f, 72f, true); break;
            case EXPLAIN_ITEM_DROP:
                showNarrative(tutorial, 405f, 230f, 790f, 290f, 395f, 224f, 810f, 345f, false); break;
            case EXPLAIN_ABILITY:
                showNarrative(tutorial, 405f, 230f, 790f, 290f, 395f, 224f, 810f, 345f, false);
                break;
            case EXPLAIN_ABILITY_COOLDOWN:
                showNarrative(tutorial, 405f, 280f, 790f, 220f, 395f, 274f, 810f, 275f, false); break;
            case EXPLAIN_HEART_PICKUP:
                showNarrative(tutorial, 405f, 245f, 790f, 270f, 395f, 239f, 810f, 325f, false);
                spotlight.setFocus(18f, 808f, 170f, 72f, true); break;
            case EXPLAIN_UPGRADE:
                showNarrative(tutorial, 405f, 230f, 790f, 290f, 395f, 224f, 810f, 345f, false); break;
            case EXPLAIN_INVULNERABILITY:
                // Keep the blinking player and its spotlight clear above this compact low panel.
                showNarrative(tutorial, 450f, 95f, 700f, 240f, 440f, 90f, 720f, 225f, false); break;
            case ACTIVE_MOVEMENT:
                clearContinueState(); hideNarrative(); spotlight.setFocus(86f, 98f, 220f, 155f, true); showCallout("PRESS THE MOVEMENT KEYS\nTO MOVE", 75f, 265f, 330f); break;
            case ACTIVE_AIMING:
                clearContinueState(); hideNarrative(); spotlight.clearFocus(); callout.setVisible(false); break;
            case ACTIVE_TARGET:
            case ACTIVE_REWARD_PICKUPS:
            case ACTIVE_CHASERS:
            case ACTIVE_UPGRADE_SELECTION:
            case ACTIVE_UPGRADE_TEST:
            case ACTIVE_SHOOTER:
            case ACTIVE_HEART_PICKUP:
            case ACTIVE_ABILITY:
            case ABILITY_RESOLVING:
            case COMPLETE:
                clearContinueState(); hideNarrative(); spotlight.clearFocus(); break;
            case ABILITY_WARNING:
            case ABILITY_WAVE_APPROACH:
                clearContinueState(); hideNarrative(); spotlight.clearFocus(); break;
            default: break;
        }
    }

    public void setTargetFocus(float x, float y, float width, float height) { if (lastPhase == TutorialController.Phase.EXPLAIN_TARGET) spotlight.setFocus(x, y, width, height, false); }
    /** Focuses a real world-space pickup after the Battle Screen projects it into HUD-stage coordinates. */
    public void setPickupFocus(float x, float y, float width, float height) {
        if (lastPhase == TutorialController.Phase.EXPLAIN_ITEM_DROP) spotlight.setFocus(x, y, width, height, false);
    }
    public void setProgressionHudFocus(float x, float y, float width, float height) {
        if (lastPhase == TutorialController.Phase.EXPLAIN_XP || lastPhase == TutorialController.Phase.EXPLAIN_RUN_COINS)
            spotlight.setFocus(x, y, width, height, false);
    }
    /** The ability key guide illuminates itself; the Spotlight supplies the second simultaneous focus on the HUD meter. */
    public void setAbilityHudFocus(float x, float y, float width, float height) {
        if (lastPhase == TutorialController.Phase.EXPLAIN_ABILITY || lastPhase == TutorialController.Phase.EXPLAIN_ABILITY_COOLDOWN) spotlight.setFocus(x, y, width, height, false);
    }
    /** Focuses a world object after it has been projected into HUD-stage coordinates. */
    public void setPlayerFocus(float x, float y, float width, float height) {
        if (lastPhase == TutorialController.Phase.EXPLAIN_INVULNERABILITY) spotlight.setFocus(x, y, width, height, false);
    }
    /** Positions the active-aim callout in the same HUD-stage coordinate space as the radar ping. */
    public void setAimTargetCallout(float targetX, float targetY) {
        if (lastPhase != TutorialController.Phase.ACTIVE_AIMING) return;
        final float calloutWidth = 240f;
        final float calloutHeight = 58f;
        final float verticalOffset = 48f;
        final float edgeMargin = 20f;
        float x = Math.max(edgeMargin, Math.min(getWidth() - calloutWidth - edgeMargin, targetX - calloutWidth / 2f));
        float y = targetY - verticalOffset - calloutHeight;
        if (y < edgeMargin) y = Math.min(getHeight() - calloutHeight - edgeMargin, targetY + verticalOffset);
        showCallout("CLICK HERE", x, y, calloutWidth);
    }
    public boolean isBlockingGameplay() { return lastPhase != null && lastPhase != TutorialController.Phase.ACTIVE_MOVEMENT && lastPhase != TutorialController.Phase.ACTIVE_AIMING && lastPhase != TutorialController.Phase.ACTIVE_TARGET && lastPhase != TutorialController.Phase.ACTIVE_REWARD_PICKUPS && lastPhase != TutorialController.Phase.ACTIVE_CHASERS && lastPhase != TutorialController.Phase.ACTIVE_UPGRADE_SELECTION && lastPhase != TutorialController.Phase.ACTIVE_UPGRADE_TEST && lastPhase != TutorialController.Phase.ACTIVE_SHOOTER && lastPhase != TutorialController.Phase.ACTIVE_HEART_PICKUP && lastPhase != TutorialController.Phase.ABILITY_WARNING && lastPhase != TutorialController.Phase.ABILITY_WAVE_APPROACH && lastPhase != TutorialController.Phase.ACTIVE_ABILITY && lastPhase != TutorialController.Phase.ABILITY_RESOLVING && lastPhase != TutorialController.Phase.COMPLETE; }
    public boolean canContinue() { return awaitingContinue; }
    /**
     * First-stage narration interaction: reveal text only. Continue remains unavailable until
     * the ordinary post-text timing produces its prompt, so a single click cannot advance a phase.
     */
    public boolean finishNarrationImmediately() {
        if (!usesNarrationTiming(lastPhase) || (title.isComplete() && body.isComplete())) return false;
        title.finishImmediately();
        body.finishImmediately();
        afterText = 0f;
        return true;
    }
    /** Clears all Continue visual/input state immediately, before the controller changes to an active phase. */
    public boolean acceptContinue() {
        if (!awaitingContinue) return false;
        hideNarrative();
        awaitingContinue = false;
        return true;
    }
    public boolean consumeAutoContinue() { boolean result = autoContinueReady; autoContinueReady = false; return result; }
    public void setFrozen(boolean value) { frozen = value; }
    @Override public void act(float delta) {
        if (frozen) return;
        super.act(delta);
        // Active gameplay phases must never restart narration timers or Continue.
        if (!usesNarrationTiming(lastPhase)) return;
        if (lastPhase == null || !title.isComplete() || !body.isComplete()) return;
        afterText += delta;
        float delay;
        if (lastPhase == TutorialController.Phase.INTRO_WELCOME
            || lastPhase == TutorialController.Phase.INTRO_OVERVIEW) {
            delay = INTRO_DELAY;
        } else {
            delay = autoContinue ? TARGET_DELAY : CONTINUE_DELAY;
        }
        if (afterText < delay) return;
        if (autoContinue) autoContinueReady = true;
        else if (!awaitingContinue) {
            awaitingContinue = true; continuePrompt.setVisible(true);
            continuePrompt.addAction(Actions.forever(Actions.sequence(Actions.fadeOut(.65f), Actions.fadeIn(.65f))));
        }
    }

    private void showNarrative(TutorialController tutorial, float px, float py, float pw, float ph, float tx, float ty, float tw, float th, boolean targetAutoAdvance) {
        panel.setBounds(px, py, pw, ph); panel.setVisible(true);
        float continueY = py - CONTINUE_GAP - CONTINUE_HEIGHT;
        if (continueY < EDGE_MARGIN) continueY = Math.min(getHeight() - CONTINUE_HEIGHT - EDGE_MARGIN, py + ph + CONTINUE_GAP);
        continuePrompt.setBounds(px, continueY, pw, CONTINUE_HEIGHT);
        title.setBounds(tx, ty + th - 45f, tw, 38f); body.setBounds(tx + 16f, ty + 18f, tw - 32f, th - 70f);
        title.begin(tutorial.getNarrationTitle()); body.begin(tutorial.getNarrationBody()); title.setVisible(true); body.setVisible(true); autoContinue = targetAutoAdvance || tutorial.getPhase() == TutorialController.Phase.INTRO_WELCOME || tutorial.getPhase() == TutorialController.Phase.INTRO_OVERVIEW;
        if (!targetAutoAdvance) spotlight.setFocus(px - 14f, py - 14f, pw + 28f, ph + 28f, true);
    }
    private void hideNarrative() { panel.setVisible(false); title.setVisible(false); body.setVisible(false); continuePrompt.setVisible(false); continuePrompt.clearActions(); awaitingContinue = false; autoContinue = false; }
    private boolean usesNarrationTiming(TutorialController.Phase phase) {
        return phase == TutorialController.Phase.INTRO_WELCOME
            || phase == TutorialController.Phase.INTRO_OVERVIEW
            || phase == TutorialController.Phase.EXPLAIN_MOVEMENT
            || phase == TutorialController.Phase.EXPLAIN_AIMING
            || phase == TutorialController.Phase.EXPLAIN_TARGET
            || phase == TutorialController.Phase.EXPLAIN_XP
            || phase == TutorialController.Phase.EXPLAIN_RUN_COINS
            || phase == TutorialController.Phase.EXPLAIN_CHASERS
            || phase == TutorialController.Phase.EXPLAIN_SHOOTER
            || phase == TutorialController.Phase.EXPLAIN_HEALTH
            || phase == TutorialController.Phase.EXPLAIN_INVULNERABILITY
            || phase == TutorialController.Phase.EXPLAIN_ITEM_DROP
            || phase == TutorialController.Phase.EXPLAIN_HEART_PICKUP
            || phase == TutorialController.Phase.EXPLAIN_UPGRADE
            || phase == TutorialController.Phase.EXPLAIN_ABILITY
            || phase == TutorialController.Phase.EXPLAIN_ABILITY_COOLDOWN;
    }
    private void clearContinueState() {
        continuePrompt.setVisible(false);
        continuePrompt.clearActions();
        continuePrompt.getColor().a = 1f;
        awaitingContinue = false;
        afterText = 0f;
    }
    private void showCallout(String text, float x, float y, float width) { callout.setText(text); callout.setBounds(x, y, width, 58f); callout.setVisible(true); }
    private TypewriterLabel typewriter(BitmapFont font, float x, float y, float width, float height, Color color) {
        TypewriterLabel result = new TypewriterLabel(new Label.LabelStyle(font, color)); result.setBounds(x, y, width, height); result.setAlignment(Align.center); result.setTouchable(Touchable.disabled); return result;
    }
    private Label label(String text, BitmapFont font, float x, float y, float width, float height, Color color) {
        Label result = new Label(text, new Label.LabelStyle(font, color)); result.setBounds(x, y, width, height); result.setAlignment(Align.center); result.setTouchable(Touchable.disabled); return result;
    }
    private class NarrativePanel extends Actor {
        private final Texture pixel;
        NarrativePanel(Texture pixel) { this.pixel = pixel; setTouchable(Touchable.disabled); }
        @Override public void draw(Batch batch, float alpha) {
            batch.setColor(.01f, .07f, .16f, .88f * alpha); batch.draw(pixel, getX(), getY(), getWidth(), getHeight());
            batch.setColor(.12f, .86f, 1f, .92f * alpha); batch.draw(pixel, getX(), getY(), getWidth(), 2f); batch.draw(pixel, getX(), getY() + getHeight() - 2f, getWidth(), 2f);
            batch.draw(pixel, getX(), getY(), 2f, getHeight()); batch.draw(pixel, getX() + getWidth() - 2f, getY(), 2f, getHeight());
            batch.setColor(Color.WHITE);
        }
    }
}
