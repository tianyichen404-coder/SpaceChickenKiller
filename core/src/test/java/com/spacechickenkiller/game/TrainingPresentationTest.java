package com.spacechickenkiller.game;

import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;

/** Graphics-free contract checks for Training's fixed-character/shared-material boundary. */
public final class TrainingPresentationTest {
    private static int checks;

    public static void main(String[] args) {
        fixedCharacterAndSharedArt();
        realRoguelikeProgression();
        tutorialProgressionSequence();
        System.out.println("TRAINING_PRESENTATION_TEST_OK: " + checks + " checks");
    }

    private static void fixedCharacterAndSharedArt() {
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
        near(GameplayProjectileArt.rotationForVelocity(0f, 1f), 0f,
            "Upward Pixel bolt remains upright");
        near(GameplayProjectileArt.rotationForVelocity(1f, 0f), -90f,
            "Rightward Pixel bolt follows its velocity");
        near(GameplayProjectileArt.rotationForVelocity(3f, 4f), -36.869896f,
            "Diagonal Pixel bolt follows both velocity components");
        require(GameplayProjectileArt.PIXEL_BOLT_PATH.equals("projectiles/player/pixel/player_bolt-travel.png")
                && GameplayProjectileArt.ENEMY_EGG_PATH.equals("projectiles/enemy/enemy_egg-travel.png")
                && GameplayProjectileArt.FRAME_WIDTH == 16 && GameplayProjectileArt.FRAME_HEIGHT == 24
                && GameplayProjectileArt.FRAME_COUNT == 4,
            "Shared projectile art resolves the supplied Pixel bolt and enemy egg travel sheets");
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
        float[] leftHardpoint = PlayerWeaponHardpoints.rotated(100f, 200f, MathUtils.PI / 2f,
            TutorialBattleScreen.PLAYER_LEFT_WING_MUZZLE_X_OFFSET, TutorialBattleScreen.PLAYER_WING_MUZZLE_Y_OFFSET);
        float[] rightHardpoint = PlayerWeaponHardpoints.rotated(100f, 200f, MathUtils.PI / 2f,
            TutorialBattleScreen.PLAYER_RIGHT_WING_MUZZLE_X_OFFSET, TutorialBattleScreen.PLAYER_WING_MUZZLE_Y_OFFSET);
        near(leftHardpoint[0], 73f, "Training left wing hardpoint rotates with an upward DEFAULT ship");
        near(rightHardpoint[0], 127f, "Training right wing hardpoint rotates with an upward DEFAULT ship");
        near(leftHardpoint[1], 218f, "Training wing hardpoints retain their forward offset");
        near(rightHardpoint[1], 218f, "Training wing hardpoints share the forward firing line");
        TutorialEnemy chaser = new TutorialEnemy(TutorialEnemy.Type.CHASER, 30f, 3, 185f, 0f);
        chaser.position.set(100f, 0f);
        chaser.update(new Vector2(0f, 0f), 1f, true);
        near(chaser.position.dst(Vector2.Zero), 30f + TutorialEnemy.CHASER_STANDOFF_PADDING,
            "Training chasers stop outside the player so real twin wing bolts can hit them");
        require(NormalLevelController.DEFAULT_NORMAL_FIRE_INTERVAL == .18f
                && NormalLevelController.DEFAULT_SINGLE_PROJECTILE_BASE_DAMAGE == 8f
                && NormalLevelController.DEFAULT_PROJECTILE_SPEED == 920f,
            "Training presentation does not change DEFAULT projectile identity or Normal weapon tuning");
    }

    private static void realRoguelikeProgression() {
        TrainingRogueProgression training = new TrainingRogueProgression();
        require(training.run().character == NormalCharacter.DEFAULT && training.level() == 1
                && training.xp() == 0 && training.runCoins() == 0,
            "Training starts with fresh DEFAULT-only Roguelike progression");

        TrainingRogueProgression expiryIsolation = new TrainingRogueProgression();
        expiryIsolation.dropFirstEnemyRewards(100f, 200f);
        expiryIsolation.updatePickups(RogueRun.PICKUP_LIFETIME + 1f, -10000f, -10000f);
        require(expiryIsolation.pickups().size() == 2,
            "Training tutorial rewards do not inherit Roguelike's 15-second expiry");

        training.dropFirstEnemyRewards(100f, 200f);
        require(training.pickups().size() == 2,
            "First scripted enemy death creates physical XP and Run Coin rewards");
        RogueRun.Pickup xp = find(training, PickupType.XP);
        RogueRun.Pickup coin = find(training, PickupType.RUN_COIN);
        require(xp != null && xp.value == TrainingRogueProgression.FIRST_XP_REWARD,
            "First enemy XP drop uses the deterministic tutorial reward");
        require(coin != null && coin.value == TrainingRogueProgression.RUN_COIN_REWARD,
            "First enemy Run Coin drop uses the deterministic tutorial reward");

        TrainingRogueProgression.UpdateResult firstXp = training.updatePickups(0f, xp.x, xp.y);
        require(firstXp.xpCollected == 4 && firstXp.runCoinsCollected == 0 && training.xp() == 4,
            "Physical XP collection uses the real RogueRun pickup rule");
        coin = find(training, PickupType.RUN_COIN);
        TrainingRogueProgression.UpdateResult firstCoin = training.updatePickups(0f, coin.x, coin.y);
        require(firstCoin.runCoinsCollected == 5 && training.runCoins() == 5,
            "Physical Run Coin collection uses the real RogueRun pickup rule");

        for (int i = 0; i < TrainingRogueProgression.REQUIRED_PROGRESSION_CHASERS; i++)
            training.dropProgressionChaserRewards(300f + i * 100f, 400f);
        boolean levelReached = false;
        while (!training.pickups().isEmpty()) {
            RogueRun.Pickup pickup = training.pickups().get(0);
            TrainingRogueProgression.UpdateResult result = training.updatePickups(0f, pickup.x, pickup.y);
            levelReached |= result.levelReached;
        }
        require(training.xp() == 0 && training.level() == 2 && levelReached,
            "Guaranteed scripted XP exactly reaches the real level-one threshold");
        require(training.runCoins() == 20,
            "Four guaranteed five-value drops produce 20 local Run Coins");
        require(training.isUpgradeSelectionOpen() && training.run().choices.size() == 3,
            "Real Roguelike level-up opens three upgrade choices");
        for (RogueRun.Upgrade choice : training.run().choices)
            require(TrainingRogueProgression.TRAINING_UPGRADES.contains(choice),
                "Training filters only choices whose real effects are supported");

        TrainingRogueProgression sameSeed = progressedTraining();
        require(training.run().choices.equals(sameSeed.run().choices),
            "Training upgrade choices are deterministic for the fixed seed and inputs");
        RogueRun.Upgrade chosen = training.run().choices.get(0);
        int oldRank = training.run().rank(chosen);
        float oldMovement = training.movementSpeed(), oldFire = training.fireInterval();
        float oldProjectileSpeed = training.projectileSpeed(), oldLifetime = training.projectileLifetime();
        int oldSpread = training.spreadRank(), oldDamage = training.damageCredits();
        require(training.choose(0) == chosen && training.run().rank(chosen) == oldRank + 1
                && training.run().state == RogueRun.State.PLAYING,
            "Selecting a Training card applies the real upgrade rank and resumes its local run");
        boolean effectApplied;
        switch (chosen) {
            case DAMAGE: effectApplied = training.damageCredits() > oldDamage; break;
            case RAPID: effectApplied = training.fireInterval() < oldFire; break;
            case SPREAD: effectApplied = training.spreadRank() > oldSpread; break;
            case SPEED: effectApplied = training.movementSpeed() > oldMovement; break;
            case HYPER_VELOCITY: effectApplied = training.projectileSpeed() > oldProjectileSpeed; break;
            case EXTENDED_BARREL: effectApplied = training.projectileLifetime() > oldLifetime; break;
            case HEAVY_ROUNDS: effectApplied = training.damageCredits() > oldDamage && training.fireInterval() > oldFire; break;
            default: effectApplied = false;
        }
        require(effectApplied, "Selected real upgrade immediately changes its Training combat property");

        TrainingRogueProgression fresh = new TrainingRogueProgression();
        require(fresh.level() == 1 && fresh.xp() == 0 && fresh.runCoins() == 0 && fresh.selectedUpgrade() == null,
            "A new Training entry cannot inherit tutorial XP, Run Coins, or upgrades");
        RogueRun independentExpedition = new RogueRun(TrainingRogueProgression.SEED, NormalCharacter.CRIMSON);
        require(independentExpedition.character == NormalCharacter.CRIMSON && independentExpedition.level == 1
                && independentExpedition.xp == 0 && independentExpedition.runCoins == 0,
            "Training progression does not mutate a real Roguelike run or selected character");
    }

    private static TrainingRogueProgression progressedTraining() {
        TrainingRogueProgression result = new TrainingRogueProgression();
        result.dropFirstEnemyRewards(100f, 200f);
        for (int i = 0; i < TrainingRogueProgression.REQUIRED_PROGRESSION_CHASERS; i++)
            result.dropProgressionChaserRewards(300f + i * 100f, 400f);
        while (!result.pickups().isEmpty()) {
            RogueRun.Pickup pickup = result.pickups().get(0);
            result.updatePickups(0f, pickup.x, pickup.y);
        }
        return result;
    }

    private static RogueRun.Pickup find(TrainingRogueProgression training, PickupType type) {
        for (RogueRun.Pickup pickup : training.pickups()) if (pickup.type == type) return pickup;
        return null;
    }

    private static void tutorialProgressionSequence() {
        TutorialController tutorial = new TutorialController(null);
        tutorial.update(1f);
        tutorial.continuePresentation();
        tutorial.continuePresentation();
        tutorial.continuePresentation();
        require(tutorial.debugCompleteMovement(), "Tutorial movement can complete deterministically");
        tutorial.continuePresentation();
        require(tutorial.debugCompleteAiming(), "Tutorial aiming can complete deterministically");
        tutorial.continuePresentation();
        tutorial.reportTargetDestroyed();
        require(tutorial.isRewardPickupTrainingActive() && tutorial.isWorldGameplayActive(),
            "Target defeat gates progression on physical reward collection");

        tutorial.reportProgressionPickups(4, 0);
        require(tutorial.isXpExplanation() && !tutorial.isWorldGameplayActive(),
            "First XP collection opens the XP explanation and freezes gameplay");
        tutorial.reportProgressionPickups(4, 0);
        require(tutorial.isXpExplanation(), "XP explanation triggers only once while active");
        tutorial.continuePresentation();
        require(tutorial.isRewardPickupTrainingActive(), "Dismissing XP explanation resumes pickup collection");
        tutorial.reportProgressionPickups(1, 0);
        require(tutorial.isRewardPickupTrainingActive(), "Later XP cannot retrigger its explanation");

        tutorial.reportProgressionPickups(0, 5);
        require(tutorial.isRunCoinExplanation() && !tutorial.isWorldGameplayActive(),
            "First Run Coin collection opens the accurate coin explanation and freezes gameplay");
        tutorial.reportProgressionPickups(0, 5);
        require(tutorial.isRunCoinExplanation(), "Run Coin explanation triggers only once while active");
        tutorial.continuePresentation();
        require(tutorial.getPhase() == TutorialController.Phase.EXPLAIN_CHASERS,
            "Reward lessons advance to the controlled XP combat wave");
        tutorial.continuePresentation();
        require(tutorial.consumeChaserSpawnRequest() && tutorial.isChaserTrainingActive(),
            "Progression wave spawn is explicit and deterministic");
        for (int i = 0; i < TrainingRogueProgression.REQUIRED_PROGRESSION_CHASERS; i++) tutorial.reportChaserDestroyed();
        tutorial.reportLevelReached();
        require(tutorial.isUpgradeSelectionActive() && !tutorial.isWorldGameplayActive(),
            "Real level-up state opens upgrade selection and freezes Training gameplay");
        tutorial.reportUpgradeSelected();
        require(tutorial.getPhase() == TutorialController.Phase.EXPLAIN_UPGRADE,
            "Selecting an upgrade resumes into the one-time upgrade explanation");
        tutorial.continuePresentation();
        require(tutorial.consumeUpgradeTestSpawnRequest() && tutorial.isUpgradeTestActive() && tutorial.isWorldGameplayActive(),
            "Upgrade explanation resumes gameplay with a short deterministic test wave");
        for (int i = 0; i < TutorialController.UPGRADE_TEST_ENEMY_COUNT; i++) tutorial.reportUpgradeTestEnemyDestroyed();
        require(tutorial.getPhase() == TutorialController.Phase.EXPLAIN_SHOOTER,
            "Upgrade test returns to the preserved health, pickup, and Ability lessons");
        tutorial.continuePresentation();
        require(tutorial.consumeShooterSpawnRequest() && tutorial.isShooterTrainingActive(),
            "Existing Shooter lesson still starts after progression training");
        require(tutorial.reportPlayerDamaged() && tutorial.isHealthExplanation(),
            "Existing health lesson still triggers from real damage");
        tutorial.continuePresentation();
        require(tutorial.isInvulnerabilityExplanation(), "Existing invulnerability explanation remains sequenced");
        tutorial.continuePresentation();
        tutorial.reportShooterDestroyed();
        require(tutorial.isItemDropExplanation() && tutorial.consumeHeartPickupSpawnRequest(),
            "Existing Shooter defeat still creates the Heart lesson");
        tutorial.continuePresentation();
        tutorial.reportHeartPickupCollected();
        tutorial.continuePresentation();
        require(tutorial.isAbilityWarningActive(), "Existing Ability warning still follows the Heart lesson");
        require(TrainingDangerVignette.isActiveFor(tutorial), "Danger vignette is limited to the Ability warning phase");
        require(tutorial.debugFinishAbilityApproach() && tutorial.consumeAbilityWaveSpawnRequest()
                && tutorial.isAbilityExplanation(),
            "Existing Ability wave and explanation remain reachable");
        require(!TrainingDangerVignette.isActiveFor(tutorial), "Danger vignette clears before Ability explanation and activation");
        tutorial.continuePresentation();
        tutorial.reportAbilityActivated();
        for (int i = 0; i < TutorialController.ABILITY_WAVE_ENEMY_COUNT; i++) tutorial.reportAbilityEnemyDestroyed();
        tutorial.update(2f);
        require(tutorial.isAbilityCooldownExplanation(), "Existing Ability cooldown explanation remains reachable");
        tutorial.continuePresentation();
        require(tutorial.isTrainingComplete(), "Full deterministic tutorial state machine still completes");
    }

    private static void require(boolean value, String message) {
        checks++;
        if (!value) throw new AssertionError(message);
    }

    private static void near(float actual, float expected, String message) {
        require(Math.abs(actual - expected) < .001f, message + ": " + actual + " vs " + expected);
    }
}
