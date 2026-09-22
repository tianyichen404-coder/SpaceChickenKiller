package com.spacechickenkiller.game;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Preferences;

/** Minimal reusable session progression state for battle HUDs and future pickups. */
public class PlayerProgress {
    private static final String PREFERENCES_NAME = "space-chicken-killer-progress";
    private static final String COINS_KEY = "coins";
    private static final String TRAINING_COMPLETED_KEY = "trainingCompleted";
    private int lives = 3;
    private int coins;
    private int pendingRunRewards;
    private boolean trainingCompleted;
    private final Preferences preferences;

    public PlayerProgress() {
        preferences = Gdx.app.getPreferences(PREFERENCES_NAME);
        coins = preferences.getInteger(COINS_KEY, 0);
        trainingCompleted = preferences.getBoolean(TRAINING_COMPLETED_KEY, false);
    }
    public int getLives() { return lives; }
    public void setLives(int value) { lives = Math.max(0, value); }
    public int getCoins() { return coins; }
    /** Permanent currency updates are persisted immediately. */
    public void addCoins(int amount) { coins = Math.max(0, coins + amount); savePermanentProgress(); }
    public boolean isTrainingCompleted() { return trainingCompleted; }
    /** @return true only when this call grants the one-time Training completion reward. */
    public boolean claimTrainingCompletionReward(int amount) {
        if (trainingCompleted) return false;
        coins = Math.max(0, coins + Math.max(0, amount));
        trainingCompleted = true;
        savePermanentProgress();
        return true;
    }
    public int getPendingRunRewards() { return pendingRunRewards; }
    public void addPendingRunRewards(int amount) { pendingRunRewards = Math.max(0, pendingRunRewards + amount); }
    public void commitPendingRunRewards() { addCoins(pendingRunRewards); pendingRunRewards = 0; }
    /** Restarts discard only uncommitted level rewards; permanent coins remain intact. */
    public void discardPendingRunRewards() { pendingRunRewards = 0; }
    public void resetRunState() { lives = 3; discardPendingRunRewards(); }
    private void savePermanentProgress() {
        preferences.putInteger(COINS_KEY, coins);
        preferences.putBoolean(TRAINING_COMPLETED_KEY, trainingCompleted);
        preferences.flush();
    }
}
