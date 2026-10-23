package com.spacechickenkiller.game;

import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * A deterministic, Training-local owner for the real Roguelike progression state.
 * It never calls {@link RogueRun#update}, so expedition spawning, timers and persistence stay isolated.
 */
final class TrainingRogueProgression {
    static final long SEED = 380040L;
    static final int FIRST_XP_REWARD = 4;
    static final int CHASER_XP_REWARD = 2;
    static final int RUN_COIN_REWARD = 5;
    static final int REQUIRED_PROGRESSION_CHASERS = 3;

    /** Every offered choice has an immediate, real effect in Training's short post-choice combat. */
    static final Set<RogueRun.Upgrade> TRAINING_UPGRADES = Collections.unmodifiableSet(EnumSet.of(
        RogueRun.Upgrade.DAMAGE,
        RogueRun.Upgrade.RAPID,
        RogueRun.Upgrade.SPREAD,
        RogueRun.Upgrade.SPEED,
        RogueRun.Upgrade.HYPER_VELOCITY,
        RogueRun.Upgrade.EXTENDED_BARREL,
        RogueRun.Upgrade.HEAVY_ROUNDS
    ));

    static final class UpdateResult {
        final int xpCollected;
        final int runCoinsCollected;
        final boolean levelReached;
        UpdateResult(int xpCollected, int runCoinsCollected, boolean levelReached) {
            this.xpCollected = xpCollected;
            this.runCoinsCollected = runCoinsCollected;
            this.levelReached = levelReached;
        }
    }

    private final RogueRun run = new RogueRun(SEED, NormalCharacter.DEFAULT, TRAINING_UPGRADES);
    private RogueRun.Upgrade selectedUpgrade;

    RogueRun run() { return run; }
    List<RogueRun.Pickup> pickups() { return run.pickups; }
    int level() { return run.level; }
    int xp() { return run.xp; }
    int xpNeeded() { return run.xpNeeded(); }
    int runCoins() { return run.runCoins; }
    RogueRun.Upgrade selectedUpgrade() { return selectedUpgrade; }
    boolean isUpgradeSelectionOpen() { return run.state == RogueRun.State.UPGRADE; }

    void dropFirstEnemyRewards(float x, float y) { dropRewards(x, y, FIRST_XP_REWARD, RUN_COIN_REWARD); }
    void dropProgressionChaserRewards(float x, float y) { dropRewards(x, y, CHASER_XP_REWARD, RUN_COIN_REWARD); }
    private void dropRewards(float x, float y, int xp, int coins) {
        run.pickups.add(new RogueRun.Pickup(x - 34f, y, RogueRun.PickupType.XP, xp));
        run.pickups.add(new RogueRun.Pickup(x + 34f, y, RogueRun.PickupType.RUN_COIN, coins));
    }

    UpdateResult updatePickups(float delta, float playerX, float playerY) {
        boolean wasChoosing = isUpgradeSelectionOpen();
        RogueRun.PickupCollection collection = run.updatePickupsOnly(delta, playerX, playerY);
        if (collection.xp > 0 && run.state == RogueRun.State.PLAYING) run.checkLevelUp();
        return new UpdateResult(collection.xp, collection.runCoins, !wasChoosing && isUpgradeSelectionOpen());
    }

    RogueRun.Upgrade choose(int index) {
        RogueRun.Upgrade chosen = run.choose(index);
        if (chosen != null) selectedUpgrade = chosen;
        return chosen;
    }

    boolean reroll() { return run.rerollUpgrades(); }
    float movementSpeed() { return 330f * (1f + .12f * run.rank(RogueRun.Upgrade.SPEED)); }
    float fireInterval() { return run.fireInterval(); }
    float projectileSpeed() { return run.playerProjectileSpeed(); }
    float projectileLifetime() { return run.playerProjectileLifetime(); }
    int spreadRank() { return run.rank(RogueRun.Upgrade.SPREAD); }
    int damageCredits() { return Math.max(1, (int)Math.ceil(run.damage() / run.baseWeaponDamage())); }
    float abilityInterval() { return run.abilityInterval(); }
}
