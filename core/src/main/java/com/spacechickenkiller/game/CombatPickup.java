package com.spacechickenkiller.game;

/** Shared world data; each mode remains free to apply its existing movement rules. */
class CombatPickup {
    float x, y, age;
    final PickupType type;
    final int value;

    CombatPickup(float x, float y, PickupType type, int value) {
        this.x = x;
        this.y = y;
        this.type = type;
        this.value = value;
    }
}
