package com.spacechickenkiller.game;

import com.badlogic.gdx.scenes.scene2d.ui.Label;

/** Reusable Scene2D label that reveals text at a fixed, tunable character rate. */
public class TypewriterLabel extends Label {
    public static final float CHARACTERS_PER_SECOND = 38f;
    private String fullText = "";
    private float revealed;

    public TypewriterLabel(LabelStyle style) { super("", style); }
    public void begin(String text) { fullText = text == null ? "" : text; revealed = 0f; setText(""); }
    public boolean isComplete() { return revealed >= fullText.length(); }
    /** Reveals the current text without changing the tutorial's phase or Continue state. */
    public void finishImmediately() { revealed = fullText.length(); setText(fullText); }
    @Override public void act(float delta) {
        super.act(delta);
        if (isComplete()) return;
        revealed = Math.min(fullText.length(), revealed + CHARACTERS_PER_SECOND * delta);
        setText(fullText.substring(0, Math.min(fullText.length(), (int) revealed)));
    }
}
