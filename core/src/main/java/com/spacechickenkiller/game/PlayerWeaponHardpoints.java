package com.spacechickenkiller.game;

/** Shared local-to-world hardpoint transform for the aim-rotated playable ships. */
final class PlayerWeaponHardpoints {
    private PlayerWeaponHardpoints() { }

    /**
     * Converts a lateral/forward local weapon offset into world space. Local X is ship-right and
     * local Y is ship-forward, matching Roguelike's aim-radians convention.
     */
    static float[] rotated(float playerX, float playerY, float headingRadians, float localX, float localY) {
        float rightX = (float)Math.sin(headingRadians), rightY = -(float)Math.cos(headingRadians);
        return new float[] {
            playerX + rightX * localX + (float)Math.cos(headingRadians) * localY,
            playerY + rightY * localX + (float)Math.sin(headingRadians) * localY
        };
    }
}
