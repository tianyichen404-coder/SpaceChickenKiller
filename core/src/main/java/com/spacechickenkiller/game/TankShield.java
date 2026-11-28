package com.spacechickenkiller.game;

/** Shared Tank shield; regeneration starts at break, not at the last body hit. */
final class TankShield {
    static final float HEALTH_FRACTION = .50f, RESTORE_DELAY = 5f;
    final float maxHp;
    float hp, restoreRemaining, animationAge;
    String animation = "shield_on";

    TankShield(float bodyMaxHp) { hp = maxHp = bodyMaxHp * HEALTH_FRACTION; }

    float fraction() { return maxHp > 0f ? Math.max(0f, Math.min(1f, hp / maxHp)) : 0f; }

    float absorb(float damage) {
        damage = Math.max(0f, damage);
        if (damage == 0f) return 0f;
        if (hp > 0f) {
            float absorbed = Math.min(hp, damage);
            hp -= absorbed;
            if (hp == 0f) play("shield_break");
            else if (animation.equals("shield_on")) play("shield_hit");
            if (hp == 0f) restoreRemaining = RESTORE_DELAY;
            return damage - absorbed;
        }
        // Repeated hits (including per-frame burn damage) must not pin the flash to frame zero.
        // Break/return transitions also finish before an ordinary hit animation can begin.
        if (animation.equals("shield_off")) play("hit");
        return damage;
    }

    void update(float dt) {
        animationAge += dt;
        if (restoreRemaining > 0f) {
            restoreRemaining = Math.max(0f, restoreRemaining - dt);
            if (restoreRemaining == 0f) { hp = maxHp; play("shield_return"); }
        }
        float duration = animation.equals("hit") ? .28f : animation.equals("shield_hit") ? .42f : .48f;
        if (animationAge >= duration && !animation.equals("shield_on") && !animation.equals("shield_off"))
            play(hp > 0f ? "shield_on" : "shield_off");
    }

    private void play(String name) { animation = name; animationAge = 0f; }
}
