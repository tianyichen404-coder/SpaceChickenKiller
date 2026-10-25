package com.spacechickenkiller.game;

import com.badlogic.gdx.graphics.Color;

/** Shared Normal/Roguelike Boss health colors keyed by the existing four combat phases. */
final class BossPhaseHudColors {
    static final Color PHASE_1 = new Color(0x13 / 255f, 1f, 0f, 1f);
    static final Color PHASE_2 = new Color(0xDD / 255f, 1f, 0f, 1f);
    static final Color PHASE_3 = new Color(1f, 0x80 / 255f, 0f, 1f);
    static final Color PHASE_4 = new Color(1f, 0x19 / 255f, 0f, 1f);

    private BossPhaseHudColors() { }

    static Color forPhase(int phase) {
        switch (phase) {
            case 1: return PHASE_1;
            case 2: return PHASE_2;
            case 3: return PHASE_3;
            default: return PHASE_4;
        }
    }
}
