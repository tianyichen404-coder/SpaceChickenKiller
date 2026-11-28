package com.spacechickenkiller.game;

/** Minimal bridge allowing both combat simulations to use exactly the same pickup effects. */
interface PickupEffectTarget {
    int pickupHp();
    int pickupMaxHp();
    void pickupSetHp(int hp);
    float pickupAbilityCooldown();
    void pickupSetAbilityCooldown(float cooldown);
    void pickupClearHostileProjectiles();
}
