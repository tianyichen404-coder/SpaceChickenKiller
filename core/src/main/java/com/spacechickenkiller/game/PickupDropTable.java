package com.spacechickenkiller.game;

import java.util.EnumMap;

/** One cumulative roll yields zero or one combat pickup. */
final class PickupDropTable {
    static final PickupDropTable NORMAL = new PickupDropTable(.05f, .04f, .03f, .03f, .02f, .01f);
    static final PickupDropTable ROGUELIKE = new PickupDropTable(.05f, .05f, .04f, .04f, .03f, .02f);

    private final EnumMap<PickupType, Float> chances = new EnumMap<>(PickupType.class);

    private PickupDropTable(float heart, float shield, float rapidFire, float damageBoost,
                            float abilityCharge, float emp) {
        chances.put(PickupType.HEART, heart);
        chances.put(PickupType.SHIELD, shield);
        chances.put(PickupType.RAPID_FIRE, rapidFire);
        chances.put(PickupType.DAMAGE_BOOST, damageBoost);
        chances.put(PickupType.ABILITY_CHARGE, abilityCharge);
        chances.put(PickupType.EMP, emp);
    }

    PickupType roll(float unitRoll) { return roll(unitRoll, 0f); }

    PickupType roll(float unitRoll, float bonusHeartChance) {
        float cursor = 0f;
        for (PickupType type : PickupType.values()) {
            float chance = chance(type) + (type == PickupType.HEART ? Math.max(0f, bonusHeartChance) : 0f);
            cursor += chance;
            if (unitRoll < cursor) return type;
        }
        return null;
    }

    float chance(PickupType type) {
        Float chance = chances.get(type);
        return chance == null ? 0f : chance;
    }

    float totalChance() {
        float total = 0f;
        for (Float chance : chances.values()) total += chance;
        return total;
    }
}
