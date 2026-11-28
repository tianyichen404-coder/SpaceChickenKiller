package com.spacechickenkiller.game;

/** Shared, delta-driven combat pickup effects. Timed modifiers never stack. */
final class PickupBuffState {
    static final float BUFF_DURATION = 8f;
    static final float RAPID_FIRE_INTERVAL_MULTIPLIER = .60f;
    static final float DAMAGE_MULTIPLIER = 1.50f;
    static final float ABILITY_COOLDOWN_REDUCTION = 6f;
    static final float EMP_PULSE_DURATION = .35f;
    static final float SHIELD_BREAK_DURATION = .25f;

    private boolean shield;
    private float rapidFireTime, damageBoostTime, empPulseTime, shieldBreakTime;
    private float empPulseX, empPulseY;
    private int empPickupEvents;

    void update(float delta) {
        if (delta <= 0f) return;
        rapidFireTime = Math.max(0f, rapidFireTime - delta);
        damageBoostTime = Math.max(0f, damageBoostTime - delta);
        empPulseTime = Math.max(0f, empPulseTime - delta);
        shieldBreakTime = Math.max(0f, shieldBreakTime - delta);
    }

    boolean collect(PickupType type, PickupEffectTarget target) {
        return collect(type, target, 0f, 0f);
    }

    boolean collect(PickupType type, PickupEffectTarget target, float pickupX, float pickupY) {
        switch (type) {
            case HEART:
                // A full-health player still consumes the pickup; Hearts never become stored auto-heals.
                if (target.pickupHp() >= target.pickupMaxHp()) return true;
                target.pickupSetHp(Math.min(target.pickupMaxHp(), target.pickupHp() + 1));
                return true;
            case SHIELD:
                shield = true;
                return true;
            case RAPID_FIRE:
                rapidFireTime = BUFF_DURATION;
                return true;
            case DAMAGE_BOOST:
                damageBoostTime = BUFF_DURATION;
                return true;
            case ABILITY_CHARGE:
                // Always consume; a ready Ability stays ready instead of banking the pickup for later.
                target.pickupSetAbilityCooldown(Math.max(0f,
                    target.pickupAbilityCooldown() - ABILITY_COOLDOWN_REDUCTION));
                return true;
            case EMP:
                target.pickupClearHostileProjectiles();
                empPickupEvents++;
                empPulseX = pickupX;
                empPulseY = pickupY;
                empPulseTime = EMP_PULSE_DURATION;
                return true;
            default:
                return false;
        }
    }

    boolean blockHit() {
        if (!shield) return false;
        shield = false;
        shieldBreakTime = SHIELD_BREAK_DURATION;
        return true;
    }

    float normalFireInterval(float base) {
        return base * (rapidFireTime > 0f ? RAPID_FIRE_INTERVAL_MULTIPLIER : 1f);
    }

    float normalWeaponDamage(float base) {
        return base * (damageBoostTime > 0f ? DAMAGE_MULTIPLIER : 1f);
    }

    boolean shieldActive() { return shield; }
    float rapidFireTime() { return rapidFireTime; }
    float damageBoostTime() { return damageBoostTime; }
    float empPulseTime() { return empPulseTime; }
    float empPulseX() { return empPulseX; }
    float empPulseY() { return empPulseY; }
    int empPickupEvents() { return empPickupEvents; }
    float shieldBreakTime() { return shieldBreakTime; }
}
