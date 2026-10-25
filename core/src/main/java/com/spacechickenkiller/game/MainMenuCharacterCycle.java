package com.spacechickenkiller.game;

/** Pure timing model for the decorative Main Menu flyby. It deliberately has no page-transition state. */
final class MainMenuCharacterCycle {
    static final float ENTER_SECONDS = .80f;
    static final float HOLD_SECONDS = 5f;
    static final float EXIT_SECONDS = .80f;

    enum Character { PIXEL, CRIMSON }
    enum Phase { ENTER, HOLD, EXIT }

    private Character character = Character.PIXEL;
    private Phase phase = Phase.ENTER;
    private float phaseElapsed;

    Character character() { return character; }
    Phase phase() { return phase; }
    float progress() { return Math.min(1f, phaseElapsed / duration()); }

    void update(float delta) {
        float remaining = Math.max(0f, delta);
        while (remaining > 0f) {
            float untilNext = duration() - phaseElapsed;
            float step = Math.min(remaining, untilNext);
            phaseElapsed += step;
            remaining -= step;
            if (phaseElapsed + .00001f >= duration()) advancePhase();
        }
    }

    private float duration() {
        switch (phase) {
            case HOLD: return HOLD_SECONDS;
            case EXIT: return EXIT_SECONDS;
            case ENTER:
            default: return ENTER_SECONDS;
        }
    }

    private void advancePhase() {
        phaseElapsed = 0f;
        if (phase == Phase.ENTER) phase = Phase.HOLD;
        else if (phase == Phase.HOLD) phase = Phase.EXIT;
        else {
            phase = Phase.ENTER;
            character = character == Character.PIXEL ? Character.CRIMSON : Character.PIXEL;
        }
    }
}
