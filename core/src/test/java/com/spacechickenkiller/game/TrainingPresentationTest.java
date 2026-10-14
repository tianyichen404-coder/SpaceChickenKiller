package com.spacechickenkiller.game;

import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;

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
        require(TrainingVisualArt.GAMEPLAY_BACKGROUND_PATH.equals(NormalLevelDefinition.level1().background)
                && TrainingVisualArt.GAMEPLAY_BACKGROUND_PATH.equals(GameplayBackgroundArt.NEBULA_PATH),
            "Training uses the same approved gameplay background asset as Normal Level through the shared renderer");
        require(GameplayBackgroundArt.DRAW_WIDTH == 1960f && GameplayBackgroundArt.PARALLAX == .15f,
            "Training and Roguelike share the same camera-relative nebula presentation constants");
        float diagonalLength = 5f;
        near(GameplayProjectileArt.trailStartX(100f, 3f, diagonalLength), 92.8f,
            "Friendly projectile trail follows horizontal velocity component");
        near(GameplayProjectileArt.trailStartY(100f, 4f, diagonalLength), 90.4f,
            "Friendly projectile trail follows vertical velocity component");
        near(GameplayProjectileArt.trailStartX(100f, 0f, 8f), 100f,
            "Vertical projectile trail keeps its x coordinate");
        require(TutorialBattleScreen.WORLD_WIDTH == RogueRun.ARENA_W
                && TutorialBattleScreen.WORLD_HEIGHT == RogueRun.ARENA_H,
            "Training uses Roguelike rectangular world dimensions");
        near(RoguelikeWorld.aimAngle(10f, 10f, 0f, 10f), MathUtils.PI,
            "Shared aim helper faces left for a left-world target");
        near(RoguelikeWorld.aimAngle(10f, 10f, 10f, 20f), MathUtils.PI / 2f,
            "Shared aim helper faces up for an up-world target");
        Vector2 clamped = new Vector2(-10f, RogueRun.ARENA_H + 10f);
        RoguelikeWorld.clampInsideArena(clamped, 20f);
        near(clamped.x, 20f, "Training world clamp keeps entities inside left arena edge");
        near(clamped.y, RogueRun.ARENA_H - 20f, "Training world clamp keeps entities inside top arena edge");
        require(TutorialBattleScreen.PLAYER_MUZZLE_DISTANCE > NormalLevelArt.PLAYER_RENDER_HEIGHT / 2f,
            "Training muzzle starts beyond the rotated DEFAULT ship nose");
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

    private static void near(float actual, float expected, String message) {
        require(Math.abs(actual - expected) < .001f, message + ": " + actual + " vs " + expected);
    }
}
