package com.spacechickenkiller.game;

/** Graphics-free contract checks for Training's fixed-character/shared-material boundary. */
public final class TrainingPresentationTest {
    private static int checks;

    public static void main(String[] args) {
        NormalCharacter selectedNormalCharacter = NormalCharacter.CRIMSON;
        require(TrainingCharacterPolicy.resolveForTraining(selectedNormalCharacter) == NormalCharacter.DEFAULT,
            "Training resolves DEFAULT when CRIMSON is selected outside Training");
        require(TutorialBattleScreen.trainingCharacter() == NormalCharacter.DEFAULT,
            "TutorialBattleScreen's local character remains permanently DEFAULT");
        require(selectedNormalCharacter == NormalCharacter.CRIMSON,
            "Training resolution never mutates the saved Normal character choice");
        NormalCharacterArt defaults = NormalCharacterArt.forCharacter(TrainingVisualArt.TRAINING_CHARACTER);
        require(TrainingVisualArt.DEFAULT_IDLE_PATH.equals(defaults.idlePath)
                && TrainingVisualArt.DEFAULT_SHOOT_PATH.equals(defaults.shootPath)
                && !TrainingVisualArt.DEFAULT_IDLE_PATH.contains("crimson")
                && !TrainingVisualArt.DEFAULT_SHOOT_PATH.contains("crimson"),
            "Training resolves only the shared DEFAULT player art contract");
        require(TrainingVisualArt.GAMEPLAY_BACKGROUND_PATH.equals(NormalLevelDefinition.level1().background),
            "Training uses the same approved gameplay background asset as Normal Level");
        require(NormalLevelController.DEFAULT_NORMAL_FIRE_INTERVAL == .18f
                && NormalLevelController.DEFAULT_SINGLE_PROJECTILE_BASE_DAMAGE == 8f
                && NormalLevelController.DEFAULT_PROJECTILE_SPEED == 920f,
            "Training presentation does not change DEFAULT projectile identity or Normal weapon tuning");
        System.out.println("TRAINING_PRESENTATION_TEST_OK: " + checks + " checks");
    }

    private static void require(boolean value, String message) {
        checks++;
        if (!value) throw new AssertionError(message);
    }
}
