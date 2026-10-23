package com.spacechickenkiller.game;

import com.badlogic.gdx.Input;

/** Owns Tutorial Phase One/Two progression and the permissions granted to battle systems. */
public class TutorialController {
    public enum State { INTRO, MOVEMENT, AIMING, DUMMY_TARGET, REWARDS, CHASERS, UPGRADE, UPGRADE_TEST, SHOOTER, HEALTH, INVULNERABILITY, ITEM_DROP, HEART_PICKUP, ABILITY, COMPLETE, FAILED }
    public enum Phase {
        INTRO_WELCOME, INTRO_OVERVIEW, EXPLAIN_MOVEMENT, ACTIVE_MOVEMENT, EXPLAIN_AIMING, ACTIVE_AIMING,
        EXPLAIN_TARGET, ACTIVE_TARGET, ACTIVE_REWARD_PICKUPS, EXPLAIN_XP, EXPLAIN_RUN_COINS,
        EXPLAIN_CHASERS, ACTIVE_CHASERS, ACTIVE_UPGRADE_SELECTION, EXPLAIN_UPGRADE, ACTIVE_UPGRADE_TEST,
        EXPLAIN_SHOOTER, ACTIVE_SHOOTER, EXPLAIN_HEALTH, EXPLAIN_INVULNERABILITY,
        EXPLAIN_ITEM_DROP, ACTIVE_HEART_PICKUP, EXPLAIN_HEART_PICKUP,
        ABILITY_WARNING, ABILITY_WAVE_APPROACH, EXPLAIN_ABILITY, ACTIVE_ABILITY, ABILITY_RESOLVING, EXPLAIN_ABILITY_COOLDOWN, COMPLETE
    }

    private static final float START_DELAY = .72f, MOVEMENT_REQUIRED = 350f;
    private static final int AIM_CLICKS_REQUIRED = 3, CHASERS_REQUIRED = 3;
    private static final float ABILITY_WARNING_DELAY = 1.5f, ABILITY_WAVE_APPROACH_DELAY = 2.7f, ABILITY_RESULT_DELAY = 2f;
    public static final int ABILITY_WAVE_ENEMY_COUNT = 28, UPGRADE_TEST_ENEMY_COUNT = 2;
    private final GameSettings settings;
    private State state = State.INTRO;
    private Phase phase = Phase.INTRO_WELCOME;
    private float startDelay = START_DELAY, movementDistance, abilityPhaseElapsed;
    private boolean usedUp, usedDown, usedLeft, usedRight;
    private boolean targetSpawnRequested, chaserSpawnRequested, upgradeTestSpawnRequested, shooterSpawnRequested, heartPickupSpawnRequested, abilityWaveSpawnRequested, healthTutorialShown;
    private boolean xpCollected, runCoinCollected, xpTutorialShown, runCoinTutorialShown;
    private int aimClicks, chasersDestroyed, upgradeTestEnemiesDestroyed, abilityEnemiesDestroyed;

    public TutorialController(GameSettings settings) { this.settings = settings; }
    public void update(float delta) {
        if (startDelay > 0f) startDelay = Math.max(0f, startDelay - delta);
        if (phase == Phase.ABILITY_WARNING) {
            abilityPhaseElapsed += delta;
            if (abilityPhaseElapsed >= ABILITY_WARNING_DELAY) {
                abilityWaveSpawnRequested = true;
                abilityPhaseElapsed = 0f;
                setPhase(Phase.ABILITY_WAVE_APPROACH, State.ABILITY);
            }
        } else if (phase == Phase.ABILITY_WAVE_APPROACH) {
            abilityPhaseElapsed += delta;
            if (abilityPhaseElapsed >= ABILITY_WAVE_APPROACH_DELAY) setPhase(Phase.EXPLAIN_ABILITY, State.ABILITY);
        } else if (phase == Phase.ABILITY_RESOLVING && abilityEnemiesDestroyed >= ABILITY_WAVE_ENEMY_COUNT) {
            abilityPhaseElapsed += delta;
            if (abilityPhaseElapsed >= ABILITY_RESULT_DELAY) setPhase(Phase.EXPLAIN_ABILITY_COOLDOWN, State.ABILITY);
        }
    }
    public boolean isReady() { return startDelay <= 0f; }
    public void continuePresentation() {
        if (!isReady()) return;
        switch (phase) {
            case INTRO_WELCOME: setPhase(Phase.INTRO_OVERVIEW, State.INTRO); break;
            case INTRO_OVERVIEW: setPhase(Phase.EXPLAIN_MOVEMENT, State.MOVEMENT); break;
            case EXPLAIN_MOVEMENT: setPhase(Phase.ACTIVE_MOVEMENT, State.MOVEMENT); break;
            case EXPLAIN_AIMING: setPhase(Phase.ACTIVE_AIMING, State.AIMING); break;
            case EXPLAIN_TARGET: setPhase(Phase.ACTIVE_TARGET, State.DUMMY_TARGET); break;
            case EXPLAIN_XP:
            case EXPLAIN_RUN_COINS: advanceRewardTutorial(); break;
            case EXPLAIN_CHASERS: chaserSpawnRequested = true; setPhase(Phase.ACTIVE_CHASERS, State.CHASERS); break;
            case EXPLAIN_UPGRADE: upgradeTestSpawnRequested = true; setPhase(Phase.ACTIVE_UPGRADE_TEST, State.UPGRADE_TEST); break;
            case EXPLAIN_SHOOTER: shooterSpawnRequested = true; setPhase(Phase.ACTIVE_SHOOTER, State.SHOOTER); break;
            case EXPLAIN_HEALTH: setPhase(Phase.EXPLAIN_INVULNERABILITY, State.INVULNERABILITY); break;
            case EXPLAIN_INVULNERABILITY: setPhase(Phase.ACTIVE_SHOOTER, State.SHOOTER); break;
            case EXPLAIN_ITEM_DROP: setPhase(Phase.ACTIVE_HEART_PICKUP, State.HEART_PICKUP); break;
            case EXPLAIN_HEART_PICKUP: abilityPhaseElapsed = 0f; setPhase(Phase.ABILITY_WARNING, State.ABILITY); break;
            case EXPLAIN_ABILITY: setPhase(Phase.ACTIVE_ABILITY, State.ABILITY); break;
            case EXPLAIN_ABILITY_COOLDOWN: setPhase(Phase.COMPLETE, State.COMPLETE); break;
            default: break;
        }
    }
    public void reportMovement(float distance) { if (phase == Phase.ACTIVE_MOVEMENT && distance > 0f) movementDistance += distance; }
    public void reportMovementDirections(boolean up, boolean down, boolean left, boolean right) {
        if (phase != Phase.ACTIVE_MOVEMENT) return;
        usedUp |= up; usedDown |= down; usedLeft |= left; usedRight |= right;
    }
    public boolean isMovementComplete() { return phase == Phase.ACTIVE_MOVEMENT && movementDistance >= MOVEMENT_REQUIRED && usedUp && usedDown && usedLeft && usedRight; }
    public void completeMovement() { if (isMovementComplete()) setPhase(Phase.EXPLAIN_AIMING, State.AIMING); }
    /** Development-only convenience that completes Movement through its normal completion gate. */
    public boolean debugCompleteMovement() {
        if (phase != Phase.ACTIVE_MOVEMENT) return false;
        reportMovement(MOVEMENT_REQUIRED);
        reportMovementDirections(true, true, true, true);
        completeMovement();
        return true;
    }
    public void reportAimHit() {
        if (phase == Phase.ACTIVE_AIMING && ++aimClicks >= AIM_CLICKS_REQUIRED) {
            targetSpawnRequested = true;
            setPhase(Phase.EXPLAIN_TARGET, State.DUMMY_TARGET);
        }
    }
    /** Development-only convenience that still uses the regular aim-hit callback. */
    public boolean debugCompleteAiming() {
        if (phase != Phase.ACTIVE_AIMING) return false;
        while (phase == Phase.ACTIVE_AIMING) reportAimHit();
        return true;
    }
    public void reportTargetDestroyed() { if (phase == Phase.ACTIVE_TARGET) setPhase(Phase.ACTIVE_REWARD_PICKUPS, State.REWARDS); }
    public void reportProgressionPickups(int xpAmount, int runCoinAmount) {
        if (xpAmount > 0) xpCollected = true;
        if (runCoinAmount > 0) runCoinCollected = true;
        if (phase == Phase.ACTIVE_REWARD_PICKUPS) showNextRewardTutorial();
    }
    private void showNextRewardTutorial() {
        if (xpCollected && !xpTutorialShown) { xpTutorialShown = true; setPhase(Phase.EXPLAIN_XP, State.REWARDS); }
        else if (runCoinCollected && !runCoinTutorialShown) { runCoinTutorialShown = true; setPhase(Phase.EXPLAIN_RUN_COINS, State.REWARDS); }
    }
    private void advanceRewardTutorial() {
        if (xpCollected && !xpTutorialShown) { xpTutorialShown = true; setPhase(Phase.EXPLAIN_XP, State.REWARDS); return; }
        if (runCoinCollected && !runCoinTutorialShown) { runCoinTutorialShown = true; setPhase(Phase.EXPLAIN_RUN_COINS, State.REWARDS); return; }
        if (xpTutorialShown && runCoinTutorialShown) setPhase(Phase.EXPLAIN_CHASERS, State.CHASERS);
        else setPhase(Phase.ACTIVE_REWARD_PICKUPS, State.REWARDS);
    }
    public void reportChaserDestroyed() { if (phase == Phase.ACTIVE_CHASERS && chasersDestroyed < CHASERS_REQUIRED) chasersDestroyed++; }
    public void reportLevelReached() {
        if (phase == Phase.ACTIVE_CHASERS && chasersDestroyed >= CHASERS_REQUIRED)
            setPhase(Phase.ACTIVE_UPGRADE_SELECTION, State.UPGRADE);
    }
    public void reportUpgradeSelected() { if (phase == Phase.ACTIVE_UPGRADE_SELECTION) setPhase(Phase.EXPLAIN_UPGRADE, State.UPGRADE); }
    public void reportUpgradeTestEnemyDestroyed() {
        if (phase == Phase.ACTIVE_UPGRADE_TEST && ++upgradeTestEnemiesDestroyed >= UPGRADE_TEST_ENEMY_COUNT)
            setPhase(Phase.EXPLAIN_SHOOTER, State.SHOOTER);
    }
    /** Shooter defeat first introduces the general item-drop concept before physical collection is enabled. */
    public void reportShooterDestroyed() {
        if (phase == Phase.ACTIVE_SHOOTER) {
            heartPickupSpawnRequested = true;
            setPhase(Phase.EXPLAIN_ITEM_DROP, State.ITEM_DROP);
        }
    }
    /** The Battle Screen reports this only after a real player-vs-pickup overlap. */
    public void reportHeartPickupCollected() {
        if (phase == Phase.ACTIVE_HEART_PICKUP) setPhase(Phase.EXPLAIN_HEART_PICKUP, State.HEART_PICKUP);
    }
    /** Ability input starts the visual/damage barrage; completion waits for the cleared wave to remain visible. */
    public void reportAbilityActivated() {
        if (phase == Phase.ACTIVE_ABILITY) { abilityPhaseElapsed = 0f; setPhase(Phase.ABILITY_RESOLVING, State.ABILITY); }
    }
    public void reportAbilityEnemyDestroyed() {
        if ((phase == Phase.ACTIVE_ABILITY || phase == Phase.ABILITY_RESOLVING) && abilityEnemiesDestroyed < ABILITY_WAVE_ENEMY_COUNT) abilityEnemiesDestroyed++;
    }
    /** Development-only fast-forward for the warning/approach, retaining the normal wave-spawn request. */
    public boolean debugFinishAbilityApproach() {
        if (phase != Phase.ABILITY_WARNING && phase != Phase.ABILITY_WAVE_APPROACH) return false;
        abilityWaveSpawnRequested = true;
        abilityPhaseElapsed = 0f;
        setPhase(Phase.EXPLAIN_ABILITY, State.ABILITY);
        return true;
    }
    /** Development-only fast-forward after the real ability activation callback has started resolution. */
    public boolean debugFinishAbilityResolution() {
        if (phase != Phase.ABILITY_RESOLVING) return false;
        abilityEnemiesDestroyed = ABILITY_WAVE_ENEMY_COUNT;
        abilityPhaseElapsed = ABILITY_RESULT_DELAY;
        setPhase(Phase.EXPLAIN_ABILITY_COOLDOWN, State.ABILITY);
        return true;
    }
    /** @return true only once per tutorial run, when health narration must start. */
    public boolean reportPlayerDamaged() {
        if (phase == Phase.ACTIVE_SHOOTER && !healthTutorialShown) { healthTutorialShown = true; setPhase(Phase.EXPLAIN_HEALTH, State.HEALTH); return true; }
        return false;
    }
    public void failTraining() { setPhase(Phase.COMPLETE, State.FAILED); }
    public boolean consumeTargetSpawnRequest() { boolean value = targetSpawnRequested; targetSpawnRequested = false; return value; }
    public boolean consumeChaserSpawnRequest() { boolean value = chaserSpawnRequested; chaserSpawnRequested = false; return value; }
    public boolean consumeUpgradeTestSpawnRequest() { boolean value = upgradeTestSpawnRequested; upgradeTestSpawnRequested = false; return value; }
    public boolean consumeShooterSpawnRequest() { boolean value = shooterSpawnRequested; shooterSpawnRequested = false; return value; }
    public boolean consumeHeartPickupSpawnRequest() { boolean value = heartPickupSpawnRequested; heartPickupSpawnRequested = false; return value; }
    public boolean consumeAbilityWaveSpawnRequest() { boolean value = abilityWaveSpawnRequested; abilityWaveSpawnRequested = false; return value; }
    public State getState() { return state; }
    public Phase getPhase() { return phase; }
    public boolean isWorldGameplayActive() { return state != State.FAILED && (phase == Phase.ACTIVE_MOVEMENT || phase == Phase.ACTIVE_AIMING || phase == Phase.ACTIVE_TARGET || phase == Phase.ACTIVE_REWARD_PICKUPS || phase == Phase.ACTIVE_CHASERS || phase == Phase.ACTIVE_UPGRADE_TEST || phase == Phase.ACTIVE_SHOOTER || phase == Phase.ACTIVE_HEART_PICKUP || phase == Phase.ABILITY_WARNING || phase == Phase.ABILITY_WAVE_APPROACH || phase == Phase.ACTIVE_ABILITY || phase == Phase.ABILITY_RESOLVING); }
    public boolean isPresentationActive() { return !isWorldGameplayActive() && phase != Phase.COMPLETE; }
    public boolean isMovementTrainingActive() { return phase == Phase.ACTIVE_MOVEMENT; }
    public boolean isAimTrainingActive() { return phase == Phase.ACTIVE_AIMING; }
    public boolean isTargetTrainingActive() { return phase == Phase.ACTIVE_TARGET; }
    public boolean isRewardPickupTrainingActive() { return phase == Phase.ACTIVE_REWARD_PICKUPS; }
    public boolean isChaserTrainingActive() { return phase == Phase.ACTIVE_CHASERS; }
    public boolean isUpgradeSelectionActive() { return phase == Phase.ACTIVE_UPGRADE_SELECTION; }
    public boolean isUpgradeTestActive() { return phase == Phase.ACTIVE_UPGRADE_TEST; }
    public boolean isXpExplanation() { return phase == Phase.EXPLAIN_XP; }
    public boolean isRunCoinExplanation() { return phase == Phase.EXPLAIN_RUN_COINS; }
    public boolean isShooterTrainingActive() { return phase == Phase.ACTIVE_SHOOTER; }
    public boolean isHeartPickupTrainingActive() { return phase == Phase.ACTIVE_HEART_PICKUP; }
    public boolean isItemDropExplanation() { return phase == Phase.EXPLAIN_ITEM_DROP; }
    public boolean isAbilityWarningActive() { return phase == Phase.ABILITY_WARNING; }
    public boolean isAbilityWaveApproaching() { return phase == Phase.ABILITY_WAVE_APPROACH; }
    public boolean isAbilityExplanation() { return phase == Phase.EXPLAIN_ABILITY; }
    public boolean isAbilityCooldownExplanation() { return phase == Phase.EXPLAIN_ABILITY_COOLDOWN; }
    public boolean isAbilityTrainingActive() { return phase == Phase.ACTIVE_ABILITY; }
    public boolean isAbilityResolving() { return phase == Phase.ABILITY_RESOLVING; }
    public boolean isTrainingComplete() { return phase == Phase.COMPLETE && state == State.COMPLETE; }
    /** The Shooter only takes damage after the mandatory health/invulnerability teaching flow. */
    public boolean isShooterDamageUnlocked() { return healthTutorialShown && phase == Phase.ACTIVE_SHOOTER; }
    public boolean isHealthExplanation() { return phase == Phase.EXPLAIN_HEALTH; }
    public boolean isInvulnerabilityExplanation() { return phase == Phase.EXPLAIN_INVULNERABILITY; }
    public boolean canMove() { return state != State.FAILED && (phase == Phase.ACTIVE_MOVEMENT || phase == Phase.ACTIVE_REWARD_PICKUPS || phase == Phase.ACTIVE_CHASERS || phase == Phase.ACTIVE_UPGRADE_TEST || phase == Phase.ACTIVE_SHOOTER || phase == Phase.ACTIVE_HEART_PICKUP || phase == Phase.ABILITY_WARNING || phase == Phase.ABILITY_WAVE_APPROACH); }
    public boolean canAim() { return state != State.FAILED && (phase == Phase.ACTIVE_AIMING || phase == Phase.ACTIVE_TARGET || phase == Phase.ACTIVE_CHASERS || phase == Phase.ACTIVE_UPGRADE_TEST || phase == Phase.ACTIVE_SHOOTER); }
    /** Training-only fire override: normal weapons automatically fire only in combat lessons. */
    public boolean allowsWeaponFire() { return state != State.FAILED && (phase == Phase.ACTIVE_TARGET || phase == Phase.ACTIVE_CHASERS || phase == Phase.ACTIVE_UPGRADE_TEST || phase == Phase.ACTIVE_SHOOTER); }
    /** TutorialBattleScreen grants Ability input only at the final instructed ability step. */
    public boolean canUseAbility() { return phase == Phase.ACTIVE_ABILITY; }
    public boolean canDamageTrainingTarget() { return phase == Phase.ACTIVE_TARGET; }
    public boolean isTargetExplanation() { return phase == Phase.EXPLAIN_TARGET; }
    public boolean hasUsedUp() { return usedUp; }
    public boolean hasUsedDown() { return usedDown; }
    public boolean hasUsedLeft() { return usedLeft; }
    public boolean hasUsedRight() { return usedRight; }

    public String getNarrationTitle() {
        switch (phase) {
            case INTRO_WELCOME: return "WELCOME"; case INTRO_OVERVIEW: return "PILOT TRAINING";
            case EXPLAIN_MOVEMENT: return "MOVEMENT TRAINING"; case EXPLAIN_AIMING: return "TARGETING TRAINING";
            case EXPLAIN_TARGET: return "HOSTILE TARGET";
            case EXPLAIN_XP: return "EXPERIENCE";
            case EXPLAIN_RUN_COINS: return "RUN COINS";
            case EXPLAIN_CHASERS: return "MOVING TARGETS"; case EXPLAIN_SHOOTER: return "DODGING";
            case EXPLAIN_UPGRADE: return "UPGRADES";
            case EXPLAIN_HEALTH: return "HEALTH"; case EXPLAIN_INVULNERABILITY: return "TEMPORARY INVULNERABILITY";
            case EXPLAIN_ITEM_DROP: return "ITEM DROP";
            case EXPLAIN_HEART_PICKUP: return "HEART";
            case EXPLAIN_ABILITY: return "ABILITY";
            case EXPLAIN_ABILITY_COOLDOWN: return "ABILITY COOLDOWN";
            default: return "";
        }
    }
    public String getNarrationBody() {
        switch (phase) {
            case INTRO_WELCOME: return "Welcome to the Training Level.";
            case INTRO_OVERVIEW: return "In this level, you will learn how to move, attack, and play the game.";
            case EXPLAIN_MOVEMENT: return "First, let's learn how to move.";
            case EXPLAIN_AIMING: return "Click a target point to turn your ship toward it.";
            case EXPLAIN_TARGET: return "This is an enemy. Enemies will attack you during combat.\n\nDestroy the enemy using your weapon.";
            case EXPLAIN_XP: return "XP fills the experience bar.\n\nCollect enough XP to level up and choose an upgrade.";
            case EXPLAIN_RUN_COINS: return "Run Coins stay inside the current run.\n\nAfter three free rerolls, they pay for more upgrade rerolls.";
            case EXPLAIN_CHASERS: return "Enemies will not stay still.\n\nKeep moving, aim carefully, and destroy the targets.";
            case EXPLAIN_UPGRADE: return "Upgrades modify this run.\n\nThey can change damage, fire rate, projectile behavior, movement, and survivability.\n\nTry your selected upgrade now.";
            case EXPLAIN_SHOOTER: return "Some enemies can attack from a distance.\n\nKeep moving and avoid incoming fire.";
            case EXPLAIN_HEALTH: return "These hearts represent your remaining life.\n\nGetting hit by an enemy attack removes one heart.\n\nIf all three hearts are lost, the level is failed.";
            case EXPLAIN_INVULNERABILITY: return "After taking damage, you become temporarily invulnerable.\n\nWhile your ship is flashing, enemy attacks cannot damage you again.\n\nThis gives you a short chance to escape.";
            case EXPLAIN_ITEM_DROP: return "Defeated enemies have a chance to drop items.\n\nBut be careful — not every item you find will be helpful.\n\nFor now, this Heart is a beneficial item.";
            case EXPLAIN_HEART_PICKUP: return "Collecting a Heart restores one lost life.\n\nYour health cannot exceed three Hearts.";
            case EXPLAIN_ABILITY: return "Every pilot has a unique Ability.\n\nAbilities are extremely powerful, but require time to recharge.\n\nUse your Ability to eliminate the surrounding enemies.";
            case EXPLAIN_ABILITY_COOLDOWN: return "Your Ability is now recharging.\n\nAbilities are powerful, so use them at the right moment and watch the cooldown.";
            default: return "";
        }
    }
    public String getHeading() {
        switch (state) {
            case INTRO: return "MISSION // PILOT TRAINING"; case MOVEMENT: return "MOVEMENT TRAINING"; case AIMING: return "TARGETING";
            case DUMMY_TARGET: return "DESTROY THE TRAINING TARGET";
            case REWARDS: return phase == Phase.EXPLAIN_XP ? "EXPERIENCE" : phase == Phase.EXPLAIN_RUN_COINS ? "RUN COINS" : "COLLECT THE DROPS";
            case CHASERS: return "LEVEL-UP TRAINING";
            case UPGRADE: return phase == Phase.ACTIVE_UPGRADE_SELECTION ? "CHOOSE AN UPGRADE" : "UPGRADE EQUIPPED";
            case UPGRADE_TEST: return "TEST YOUR UPGRADE";
            case SHOOTER: return "DODGE AND DESTROY";
            case HEALTH: return "HEALTH SYSTEM"; case INVULNERABILITY: return "INVULNERABILITY";
            case ITEM_DROP: return "ITEM DROP";
            case HEART_PICKUP: return "RECOVERY ITEM";
            case ABILITY: return isAbilityWarningActive() ? "WARNING" : isAbilityWaveApproaching() ? "HOSTILES INBOUND" : getPhase() == Phase.EXPLAIN_ABILITY_COOLDOWN ? "ABILITY COOLDOWN" : "ABILITY TRAINING";
            case FAILED: return "TRAINING FAILED"; default: return "TRAINING PHASE COMPLETE";
        }
    }
    public String getDescription() {
        switch (state) {
            case INTRO: return "TRAINING SECTOR"; case MOVEMENT: return "USE MOVEMENT KEYS TO MOVE";
            case AIMING: return isAimTrainingActive() ? "CLICK THE RADAR TARGET" : "PREPARE TO TARGET";
            case DUMMY_TARGET: return isTargetTrainingActive() ? "DESTROY THE TRAINING TARGET" : "HOSTILE TARGET DETECTED";
            case REWARDS: return isRewardPickupTrainingActive() ? "MOVE OVER XP AND RUN COINS TO COLLECT THEM" : "ROGUELIKE REWARD SYSTEM";
            case CHASERS: return isChaserTrainingActive() ? "ELIMINATE HOSTILES AND COLLECT THEIR XP" : "REACH THE NEXT LEVEL";
            case UPGRADE: return isUpgradeSelectionActive() ? "SELECT ONE OF THE REAL ROGUELIKE UPGRADES" : "UPGRADE APPLIED TO THIS TRAINING RUN";
            case UPGRADE_TEST: return "ELIMINATE THE TEST WAVE";
            case SHOOTER: return isShooterTrainingActive() ? "DODGE INCOMING FIRE" : "RANGED HOSTILE DETECTED";
            case ITEM_DROP: return "ITEM DETECTED // STAND BY";
            case HEART_PICKUP: return isHeartPickupTrainingActive() ? "COLLECT THE HEART" : "HEART RECOVERED";
            case ABILITY: return isAbilityWarningActive() ? "LARGE HOSTILE WAVE DETECTED" : isAbilityWaveApproaching() ? "MULTIPLE HOSTILES APPROACHING" : isAbilityExplanation() ? "ABILITY SYSTEM READY" : isAbilityTrainingActive() ? "PRESS [" + key(GameSettings.KeyBinding.ABILITY) + "] TO USE ABILITY" : getPhase() == Phase.EXPLAIN_ABILITY_COOLDOWN ? "WATCH THE COOLDOWN METER" : "RADIAL BARRAGE ENGAGED";
            case FAILED: return "ALL HEARTS LOST // STAND BY"; default: return "PHASE ONE COMPLETE // STAND BY";
        }
    }
    public String getProgress() {
        switch (state) {
            case MOVEMENT: return "MOVEMENT " + Math.min(Math.round(movementDistance), Math.round(MOVEMENT_REQUIRED)) + " / " + Math.round(MOVEMENT_REQUIRED) + "   //   DIRECTIONS " + usedDirectionCount() + " / 4";
            case AIMING: return "TARGET " + Math.min(aimClicks + 1, AIM_CLICKS_REQUIRED) + " / " + AIM_CLICKS_REQUIRED;
            case CHASERS: return chasersDestroyed + " / " + CHASERS_REQUIRED;
            case UPGRADE_TEST: return upgradeTestEnemiesDestroyed + " / " + UPGRADE_TEST_ENEMY_COUNT;
            case ABILITY: return abilityEnemiesDestroyed + " / " + ABILITY_WAVE_ENEMY_COUNT; default: return "";
        }
    }
    private String key(GameSettings.KeyBinding binding) {
        int value = settings == null ? (binding == GameSettings.KeyBinding.ABILITY ? Input.Keys.SHIFT_LEFT : Input.Keys.UNKNOWN)
            : settings.getKeyBinding(binding);
        return Input.Keys.toString(value).toUpperCase();
    }
    private int usedDirectionCount() { return (usedUp ? 1 : 0) + (usedDown ? 1 : 0) + (usedLeft ? 1 : 0) + (usedRight ? 1 : 0); }
    private void setPhase(Phase next, State nextState) { phase = next; state = nextState; }
}
