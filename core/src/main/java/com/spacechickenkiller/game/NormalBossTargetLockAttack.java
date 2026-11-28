package com.spacechickenkiller.game;

/**
 * Shared state for IRON BEAK's Normal and Roguelike threshold attack. It intentionally
 * owns no screen or mode-specific simulation state.
 */
final class NormalBossTargetLockAttack {
    static final float TRACK_DURATION = 2f;
    static final int SHOT_COUNT = 15;
    static final float SHOT_INTERVAL = .06f;
    static final float PROJECTILE_SPEED = 1200f;

    boolean active, tracking;
    float targetX, targetY, originX, originY, timer, lockedElapsed;
    int shotsRemaining, shotsFired;
    int completedEvents;

    void start(float bossX, float bossY, float playerX, float playerY) {
        active = true;
        tracking = true;
        originX = bossX;
        originY = bossY;
        targetX = playerX;
        targetY = playerY;
        timer = TRACK_DURATION;
        lockedElapsed = 0f;
        shotsRemaining = SHOT_COUNT;
        shotsFired = 0;
    }

    void finish() {
        if (active) completedEvents++;
        stop();
    }

    void stop() {
        active = false;
        tracking = false;
        timer = 0f;
        shotsRemaining = 0;
    }
}
