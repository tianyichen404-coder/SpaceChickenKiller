package com.spacechickenkiller.game;

/** Deterministic regression coverage for the shared Normal/Roguelike pickup system. */
public final class PickupSystemTest {
    private static int checks;

    public static void main(String[] args) {
        sharedEffects(); dropTables(); normalIntegration(); rogueIntegration();
        System.out.println("PICKUP_SYSTEM_TEST_OK: " + checks + " checks");
    }

    private static void sharedEffects() {
        FakeTarget target = new FakeTarget();
        PickupBuffState buffs = new PickupBuffState();

        target.hp = 3;
        require(buffs.collect(PickupType.HEART, target) && target.hp == 4, "Heart heals exactly one HP");
        target.hp = target.maxHp;
        require(buffs.collect(PickupType.HEART, target) && target.hp == target.maxHp,
            "Heart is consumed at full health without exceeding max HP");

        require(buffs.collect(PickupType.SHIELD, target) && buffs.shieldActive(), "Shield activates");
        require(buffs.collect(PickupType.SHIELD, target) && buffs.shieldActive(), "Second Shield refreshes without stacking");
        require(buffs.blockHit() && !buffs.shieldActive() && !buffs.blockHit(), "Shield blocks exactly one hit");

        require(buffs.collect(PickupType.RAPID_FIRE, target), "Rapid Fire activates");
        near(buffs.normalFireInterval(.18f), .108f, .0001f, "Rapid Fire uses 60 percent interval");
        buffs.update(4f); buffs.collect(PickupType.RAPID_FIRE, target);
        near(buffs.rapidFireTime(), 8f, .0001f, "Rapid Fire refreshes to eight seconds");
        near(buffs.normalFireInterval(.18f), .108f, .0001f, "Rapid Fire refresh does not stack");
        buffs.update(8f);
        near(buffs.normalFireInterval(.18f), .18f, .0001f, "Rapid Fire restores base interval");

        require(buffs.collect(PickupType.DAMAGE_BOOST, target), "Damage Boost activates");
        near(buffs.normalWeaponDamage(8f), 12f, .0001f, "Damage Boost multiplies normal damage by 1.5");
        buffs.update(4f); buffs.collect(PickupType.DAMAGE_BOOST, target);
        near(buffs.damageBoostTime(), 8f, .0001f, "Damage Boost refreshes to eight seconds");
        near(buffs.normalWeaponDamage(8f), 12f, .0001f, "Damage Boost refresh does not stack");
        buffs.update(8f);
        near(buffs.normalWeaponDamage(8f), 8f, .0001f, "Damage Boost restores base damage");

        target.cooldown = 15f;
        require(buffs.collect(PickupType.ABILITY_CHARGE, target), "Ability Charge is consumed with cooldown remaining");
        near(target.cooldown, 9f, .0001f, "Ability Charge removes six seconds");
        target.cooldown = 4f; buffs.collect(PickupType.ABILITY_CHARGE, target);
        near(target.cooldown, 0f, .0001f, "Ability Charge clamps at zero");
        require(buffs.collect(PickupType.ABILITY_CHARGE, target) && target.cooldown == 0f,
            "Ready Ability still consumes charge without banking cooldown reduction");

        require(buffs.collect(PickupType.EMP, target, 123f, 456f) && target.clearCalls == 1,
            "EMP delegates exactly one hostile-projectile clear");
        require(buffs.empPickupEvents() == 1, "EMP collection emits exactly one pickup-sound event");
        near(buffs.empPulseTime(), PickupBuffState.EMP_PULSE_DURATION, .0001f, "EMP starts its cosmetic pulse");
        near(buffs.empPulseX(), 123f, .0001f, "EMP pulse remembers pickup X");
        near(buffs.empPulseY(), 456f, .0001f, "EMP pulse remembers pickup Y");
        require(PickupEffectArt.EMP_MAX_RADIUS > Math.sqrt(1600f * 1600f + 900f * 900f),
            "EMP pulse expands beyond the full gameplay-screen diagonal");
    }

    private static void dropTables() {
        verifyTable(PickupDropTable.NORMAL, .05f, .04f, .03f, .03f, .02f, .01f, .18f, "Normal");
        verifyTable(PickupDropTable.ROGUELIKE, .05f, .05f, .04f, .04f, .03f, .02f, .23f, "Roguelike");
        require(PickupDropTable.NORMAL.roll(.025f) == PickupType.HEART, "One Normal roll selects Heart");
        require(PickupDropTable.NORMAL.roll(.07f) == PickupType.SHIELD, "One Normal roll selects Shield");
        require(PickupDropTable.NORMAL.roll(.105f) == PickupType.RAPID_FIRE, "One Normal roll selects Rapid Fire");
        require(PickupDropTable.NORMAL.roll(.135f) == PickupType.DAMAGE_BOOST, "One Normal roll selects Damage Boost");
        require(PickupDropTable.NORMAL.roll(.165f) == PickupType.ABILITY_CHARGE, "One Normal roll selects Ability Charge");
        require(PickupDropTable.NORMAL.roll(.175f) == PickupType.EMP, "One Normal roll selects EMP");
        require(PickupDropTable.NORMAL.roll(.50f) == null, "One drop roll can also select no pickup");
    }

    private static void verifyTable(PickupDropTable table, float heart, float shield, float rapid, float damage,
                                    float charge, float emp, float total, String name) {
        near(table.chance(PickupType.HEART), heart, .0001f, name + " Heart chance");
        near(table.chance(PickupType.SHIELD), shield, .0001f, name + " Shield chance");
        near(table.chance(PickupType.RAPID_FIRE), rapid, .0001f, name + " Rapid Fire chance");
        near(table.chance(PickupType.DAMAGE_BOOST), damage, .0001f, name + " Damage Boost chance");
        near(table.chance(PickupType.ABILITY_CHARGE), charge, .0001f, name + " Ability Charge chance");
        near(table.chance(PickupType.EMP), emp, .0001f, name + " EMP chance");
        near(table.totalChance(), total, .0001f, name + " total pickup chance");
    }

    private static void normalIntegration() {
        NormalLevelController normal = new NormalLevelController(NormalLevelDefinition.level1(), NormalCharacter.DEFAULT);
        normal.debugSpawnPickup(PickupType.HEART, normal.x, normal.y); tick(normal);
        require(normal.pickups.stream().noneMatch(p -> p.type == PickupType.HEART),
            "Normal consumes a Heart collected at full health");
        normal.debugSpawnPickup(PickupType.ABILITY_CHARGE, normal.x, normal.y); tick(normal);
        require(normal.abilityCooldown == 0f && normal.pickups.stream().noneMatch(p -> p.type == PickupType.ABILITY_CHARGE),
            "Normal consumes Ability Charge when the Ability is already ready");
        normal.debugSpawnPickup(PickupType.SHIELD, normal.x, normal.y); tick(normal);
        normal.projectiles.add(new NormalProjectile(normal.x, normal.y, 0, 0, 1, true, false));
        int hp = normal.hp; tick(normal);
        require(normal.hp == hp && !normal.pickupBuffs.shieldActive(), "Normal Shield blocks one real hostile hit");

        normal.debugSpawnPickup(PickupType.RAPID_FIRE, normal.x, normal.y); tick(normal);
        near(normal.normalFireInterval(), NormalLevelController.DEFAULT_NORMAL_FIRE_INTERVAL * .60f, .0001f,
            "Normal Pixel applies Rapid Fire to its existing weapon");
        float normalBuffTime = normal.pickupBuffs.rapidFireTime();
        normal.togglePause(); normal.update(2f, 0, 0, false, false);
        near(normal.pickupBuffs.rapidFireTime(), normalBuffTime, .0001f, "Normal pause freezes pickup timers");
        normal.togglePause();
        normal.debugSpawnPickup(PickupType.DAMAGE_BOOST, normal.x, normal.y); tick(normal);
        near(normal.normalWeaponDamage(NormalLevelController.DEFAULT_SINGLE_PROJECTILE_BASE_DAMAGE), 12f, .0001f,
            "Normal Pixel applies Damage Boost to normal shots");

        NormalEnemy enemy = new NormalEnemy(new NormalWave.Spawn(0, normal.x, normal.y + 300,
            NormalEnemy.Kind.TANK, NormalEnemy.Path.HOLD), normal.level.bossHealth);
        normal.enemies.add(enemy);
        normal.projectiles.add(new NormalProjectile(normal.x + 300, normal.y, 0, 0, 1, true, false));
        normal.projectiles.add(new NormalProjectile(normal.x + 300, normal.y, 0, 0, 1, false, false));
        normal.debugSpawnPickup(PickupType.HEART, normal.x + 250, normal.y + 250);
        normal.debugSpawnPickup(PickupType.EMP, normal.x, normal.y); tick(normal);
        require(normal.projectiles.stream().noneMatch(p -> p.hostile)
                && normal.projectiles.stream().anyMatch(p -> !p.hostile) && enemy.hp == enemy.maxHp
                && normal.pickups.stream().anyMatch(p -> p.type == PickupType.HEART),
            "Normal EMP clears only hostile projectiles and preserves enemies and pickups");

        NormalLevelController crimson = new NormalLevelController(NormalLevelDefinition.level1(), NormalCharacter.CRIMSON);
        crimson.debugSpawnPickup(PickupType.RAPID_FIRE, crimson.x, crimson.y); tick(crimson);
        crimson.debugSpawnPickup(PickupType.DAMAGE_BOOST, crimson.x, crimson.y); tick(crimson);
        near(crimson.normalFireInterval(), NormalLevelController.CRIMSON_ROCKET_FIRE_INTERVAL * .60f, .0001f,
            "Normal Crimson keeps its rocket weapon with the shared fire-rate modifier");
        near(crimson.normalWeaponDamage(NormalLevelController.CRIMSON_ROCKET_DAMAGE),
            NormalLevelController.CRIMSON_ROCKET_DAMAGE * 1.5f, .0001f,
            "Normal Crimson normal rockets receive the shared damage modifier");
    }

    private static void rogueIntegration() {
        RogueRun run = new RogueRun(380, NormalCharacter.DEFAULT);
        run.debugSpawnPickup(PickupType.HEART, run.x, run.y); step(run);
        require(run.pickups.stream().noneMatch(p -> p.type == PickupType.HEART),
            "Roguelike consumes a Heart collected at full health");
        run.debugSpawnPickup(PickupType.ABILITY_CHARGE, run.x, run.y); step(run);
        require(run.abilityCooldown == 0f && run.pickups.stream().noneMatch(p -> p.type == PickupType.ABILITY_CHARGE),
            "Roguelike consumes Ability Charge when the Ability is already ready");
        int xpBefore = run.xp;
        run.pickups.add(new RogueRun.Pickup(run.x, run.y, PickupType.XP, 4)); step(run);
        require(run.xp == xpBefore + 4, "Roguelike collects the XP value");
        require(run.xpPickupEvents == 1, "Roguelike emits one sound event per collected XP pickup");
        run.debugSpawnPickup(PickupType.SHIELD, run.x, run.y); step(run);
        int hp = run.hp; run.hurt();
        require(run.hp == hp && !run.pickupBuffs.shieldActive(), "Roguelike Shield blocks one real hit");

        run.debugSpawnPickup(PickupType.RAPID_FIRE, run.x, run.y); step(run);
        float rogueBuffTime = run.pickupBuffs.rapidFireTime();
        run.togglePause(); run.update(2f, 0, 0, false, false);
        near(run.pickupBuffs.rapidFireTime(), rogueBuffTime, .0001f, "Roguelike pause freezes pickup timers");
        run.togglePause();
        run.debugSpawnPickup(PickupType.DAMAGE_BOOST, run.x, run.y); step(run);
        near(run.fireInterval(), NormalLevelController.DEFAULT_NORMAL_FIRE_INTERVAL * .60f, .0001f,
            "Roguelike Pixel composes Rapid Fire with its weapon cadence");
        near(run.normalWeaponDamage(), run.damage() * 1.5f, .0001f,
            "Roguelike normal weapon damage receives the shared modifier");

        RogueRun.Enemy enemy = new RogueRun.Enemy(900, RogueRun.Kind.TANK, run.x + 500, run.y, 100, 40, 0);
        enemy.warning = 0; run.enemies.add(enemy);
        run.shots.add(new RogueRun.Shot(run.x + 400, run.y, 0, 0, 1, 1, true));
        run.shots.add(new RogueRun.Shot(run.x + 400, run.y + 50, 0, 0, 1, 1, false));
        run.pickups.add(new RogueRun.Pickup(run.x + 300, run.y + 300, PickupType.XP, 4));
        run.debugSpawnPickup(PickupType.EMP, run.x, run.y); step(run);
        require(run.shots.stream().noneMatch(s -> s.hostile)
                && run.shots.stream().anyMatch(s -> !s.hostile) && enemy.hp == 100
                && run.pickups.stream().anyMatch(p -> p.type == PickupType.XP),
            "Roguelike EMP clears only hostile projectiles and preserves enemies and pickups");

        RogueRun crimson = new RogueRun(381, NormalCharacter.CRIMSON);
        crimson.debugSpawnPickup(PickupType.RAPID_FIRE, crimson.x, crimson.y); step(crimson);
        crimson.debugSpawnPickup(PickupType.DAMAGE_BOOST, crimson.x, crimson.y); step(crimson);
        near(crimson.fireInterval(), NormalLevelController.CRIMSON_ROCKET_FIRE_INTERVAL * .60f, .0001f,
            "Roguelike Crimson retains rockets with Rapid Fire");
        near(crimson.normalWeaponDamage(), crimson.damage() * 1.5f, .0001f,
            "Roguelike Crimson normal rockets receive Damage Boost");
    }

    private static void tick(NormalLevelController controller) { controller.update(1f / 120f, 0, 0, false, false); }
    private static void step(RogueRun run) { run.update(1f / 120f, 0, 0, false, false); }
    private static void near(float actual, float expected, float epsilon, String message) {
        require(Math.abs(actual - expected) <= epsilon, message + ": " + actual + " vs " + expected);
    }
    private static void require(boolean condition, String message) {
        checks++; if (!condition) throw new AssertionError(message);
    }

    private static final class FakeTarget implements PickupEffectTarget {
        int hp = 5, maxHp = 5, clearCalls;
        float cooldown;
        @Override public int pickupHp() { return hp; }
        @Override public int pickupMaxHp() { return maxHp; }
        @Override public void pickupSetHp(int value) { hp = value; }
        @Override public float pickupAbilityCooldown() { return cooldown; }
        @Override public void pickupSetAbilityCooldown(float value) { cooldown = value; }
        @Override public void pickupClearHostileProjectiles() { clearCalls++; }
    }
}
