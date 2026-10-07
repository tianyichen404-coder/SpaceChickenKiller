package com.spacechickenkiller.game;

/** Training intentionally teaches one canonical ship; it never reads or mutates the Normal roster choice. */
final class TrainingCharacterPolicy {
    private TrainingCharacterPolicy() { }

    static NormalCharacter resolveForTraining(NormalCharacter ignoredNormalSelection) {
        return NormalCharacter.DEFAULT;
    }
}
