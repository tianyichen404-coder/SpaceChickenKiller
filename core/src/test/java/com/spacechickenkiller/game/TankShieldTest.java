package com.spacechickenkiller.game;

import java.lang.reflect.Method;

/** Shield absorption and both actual gameplay damage gateways, without a GL context. */
public final class TankShieldTest {
    public static void main(String[] args) throws Exception {
        continuousDamageAnimation();
        TankShield shield = new TankShield(230f);
        equal(shield.hp, 115f);
        equal(shield.fraction(), 1f);
        equal(shield.absorb(20), 0);
        equal(shield.hp, 95f);
        equal(shield.absorb(110), 15f);
        equal(shield.restoreRemaining, 5);
        shield.update(2);
        equal(shield.absorb(10), 10);
        equal(shield.restoreRemaining, 3);
        shield.update(2.99f);
        equal(shield.hp, 0);
        equal(shield.fraction(), 0f);
        shield.update(.02f);
        equal(shield.hp, 115f);
        equal(shield.fraction(), 1f);
        if (!shield.animation.equals("shield_return")) throw new AssertionError("Restore animation");
        shield.update(.48f);
        if (!shield.animation.equals("shield_on")) throw new AssertionError("Shield loop resumes");
        equal(shield.absorb(-1), 0);
        NormalLevelController normal = new NormalLevelController(NormalLevelDefinition.level1());
        NormalEnemy tank = new NormalEnemy(new NormalWave.Spawn(0, 800, 0, NormalEnemy.Kind.TANK, NormalEnemy.Path.HOLD), 1000);
        Method normalDamage = NormalLevelController.class.getDeclaredMethod("damageEnemy", NormalEnemy.class, float.class);
        normalDamage.setAccessible(true);
        normalDamage.invoke(normal, tank, 130f);
        equal(tank.hp, 215f);
        tank.update(5f);
        equal(tank.tankShield.hp, 115f);
        RogueRun rogue = new RogueRun(1);
        RogueRun.Enemy rogueTank = new RogueRun.Enemy(1, RogueRun.Kind.TANK, 500, 500, 200, 38, 72);
        Method rogueDamage = RogueRun.class.getDeclaredMethod("damageEnemy", RogueRun.Enemy.class, float.class);
        rogueDamage.setAccessible(true);
        rogueDamage.invoke(rogue, rogueTank, 120f);
        equal(rogueTank.hp, 180);
        equal(rogueTank.tankShield.maxHp, 100);
        rogue.enemies.add(rogueTank);
        for (int i = 0; i < 601; i++) rogue.update(1f / 120, 0, 0, false, false);
        equal(rogueTank.tankShield.hp, 100);
        rogueDamage.invoke(rogue, rogueTank, 10000f);
        rogue.update(1f / 120, 0, 0, false, false);
        if (rogue.enemies.contains(rogueTank) || rogue.tankDeaths.size() != 1) throw new AssertionError("Death removes Tank and preserves animation");
        for (int i = 0; i < 100; i++) rogue.update(1f / 120, 0, 0, false, false);
        if (!rogue.tankDeaths.isEmpty()) throw new AssertionError("Death animation expires");
        System.out.println("TANK_SHIELD_TEST_OK");
    }
    private static void equal(float actual, float expected) {
        if (Math.abs(actual - expected) > .001f) throw new AssertionError(actual + " != " + expected);
    }

    private static void continuousDamageAnimation() {
        TankShield shield = new TankShield(1000f);
        shield.absorb(1f);
        for (int i = 0; i < 12; i++) { shield.update(.01f); shield.absorb(1f); }
        equal(shield.animationAge, .12f);
        if (!shield.animation.equals("shield_hit")) throw new AssertionError("Shield hit advances under continuous damage");
        shield.absorb(1000f);
        for (int i = 0; i < 49; i++) { shield.update(.01f); shield.absorb(1f); }
        if (!shield.animation.equals("hit")) throw new AssertionError("Break completes before exposed hit");
        for (int i = 0; i < 12; i++) { shield.update(.01f); shield.absorb(1f); }
        if (shield.animationAge < .119f) throw new AssertionError("Exposed hit must not stay on white frame");
        shield.update(5f);
        shield.absorb(1f);
        if (!shield.animation.equals("shield_return")) throw new AssertionError("Damage does not interrupt shield return");

        RogueRun run = new RogueRun(1);
        run.spawnCooldown = 999f;
        RogueRun.Enemy tank = new RogueRun.Enemy(99, RogueRun.Kind.TANK, 500, 500, 1000, 38, 0);
        tank.warning = 0; tank.burnTime = 2f; tank.burnDps = 1f;
        run.enemies.add(tank);
        for (int i = 0; i < 20; i++) run.update(1f / 120f, 0, 0, false, false);
        if (tank.tankShield.animationAge < .1f) throw new AssertionError("Actual Rogue burn must advance shield hit frames");
        tank.tankShield.absorb(10000f);
        tank.tankShield.update(.5f);
        for (int i = 0; i < 20; i++) run.update(1f / 120f, 0, 0, false, false);
        if (tank.tankShield.animationAge < .1f) throw new AssertionError("Actual Rogue burn must advance exposed hit frames");
    }
}
