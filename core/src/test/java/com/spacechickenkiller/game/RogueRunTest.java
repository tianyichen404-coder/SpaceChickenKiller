package com.spacechickenkiller.game;

/** Offline regression suite; run with java -ea. No GL context or external test library required. */
public final class RogueRunTest {
    private static int checks;
    public static void main(String[] args) {
        movementAndPause(); characterWeapons(); missileStorm(); upgrades(); rarityChoices(); rerolls(); combat(); runCoins(); bossPhases(); endings(); longRun();
        System.out.println("RogueRun: " + checks + " assertions passed");
    }
    private static void check(boolean condition, String message) {
        checks++; if (!condition) throw new AssertionError(message);
    }
    private static void step(RogueRun r) { r.update(1f / 120, 0, 0, false, false); }
    private static void movementAndPause() {
        RogueRun a = new RogueRun(1), b = new RogueRun(1);
        float ax = a.x, ay = a.y;
        a.update(.025f, 1, 0, false, false); b.update(.025f, 1, 1, false, false);
        check(Math.abs(Math.hypot(a.x - ax, a.y - ay) - Math.hypot(b.x - ax, b.y - ay)) < .001, "Diagonal speed normalized");
        a.x = 29; a.y = 29; a.update(.025f, -1, -1, false, false);
        check(a.x == 28 && a.y == 28, "Arena bounds");
        a.togglePause(); float time = a.elapsed; float x = a.x;
        a.update(.025f, 1, 1, true, true);
        check(a.elapsed == time && a.x == x && a.shots.isEmpty(), "Pause freezes simulation and inputs");
        a.togglePause(); step(a); check(a.elapsed > time, "Resume advances simulation");
    }
    private static void characterWeapons() {
        RogueRun defaultRun = new RogueRun(701, NormalCharacter.DEFAULT);
        defaultRun.angle = 0f;
        defaultRun.update(1f / 120, 0, 0, true, false);
        check(defaultRun.character == NormalCharacter.DEFAULT && defaultRun.shots.size() == 2,
            "DEFAULT starts each Roguelike volley from two shared wing hardpoints");
        check(defaultRun.shots.get(0).type == RogueRun.ProjectileType.DEFAULT_BOLT
                && defaultRun.shots.get(1).type == RogueRun.ProjectileType.DEFAULT_BOLT,
            "DEFAULT primary shots retain the shared bolt projectile type");
        check(Math.abs(defaultRun.fireInterval() - NormalLevelController.DEFAULT_NORMAL_FIRE_INTERVAL) < .0001f,
            "DEFAULT primary cadence derives from the shared Normal value");
        RogueRun crimson = new RogueRun(702, NormalCharacter.CRIMSON);
        RogueRun.Enemy target = new RogueRun.Enemy(1, RogueRun.Kind.CHASER, crimson.x + 500, crimson.y, 100, 20, 0);
        target.warning = 0; crimson.enemies.add(target); crimson.angle = 0f;
        crimson.update(1f / 120, 1, 0, true, false);
        check(crimson.character == NormalCharacter.CRIMSON && crimson.shots.size() == NormalLevelController.CRIMSON_ROCKETS_PER_VOLLEY,
            "CRIMSON fires its shared twin rocket base volley in Roguelike");
        for (RogueRun.Shot shot : crimson.shots) {
            check(shot.type == RogueRun.ProjectileType.CRIMSON_ROCKET && shot.damage == NormalLevelController.CRIMSON_ROCKET_DAMAGE,
                "Every CRIMSON primary projectile is a shared-damage rocket");
            check(Math.abs(shot.headingRadians) < .001f && shot.target == target,
                "CRIMSON rocket launches along aim and remembers a valid target");
        }
        check(crimson.isCrimsonMuzzleFlashActive() && Math.abs(crimson.fireInterval() - NormalLevelController.CRIMSON_ROCKET_FIRE_INTERVAL) < .0001f,
            "CRIMSON actual volley enables only the shared short muzzle flash and 2-second cadence");
        float firstHeading = crimson.shots.get(0).headingRadians;
        target.y += 220; for (int i = 0; i < 30; i++) crimson.update(1f / 120, 0, 0, false, false);
        check(crimson.shots.get(0).headingRadians > firstHeading && crimson.shots.get(0).speed > NormalLevelController.CRIMSON_ROCKET_INITIAL_SPEED,
            "CRIMSON rocket turns gradually after launch delay and accelerates");
        crimson.update(1f / 120, 1, 0, true, false);
        check(crimson.shots.size() == NormalLevelController.CRIMSON_ROCKETS_PER_VOLLEY,
            "Held fire cannot accumulate or burst CRIMSON volleys during cooldown");
    }
    private static void missileStorm() {
        RogueRun noTarget = new RogueRun(703, NormalCharacter.CRIMSON);
        noTarget.update(1f / 120, 0, 0, false, true);
        check(noTarget.abilityCooldown == 0 && noTarget.shots.isEmpty(),
            "Roguelike CRIMSON does not consume Missile Storm without a valid target");
        check(new RogueRun(704, NormalCharacter.DEFAULT).abilityName().equals(NormalCharacter.DEFAULT.abilityName())
                && !noTarget.abilityName().equals(NormalCharacter.DEFAULT.abilityName())
                && noTarget.abilityName().equals("MISSILE STORM"),
            "Roguelike HUD identity follows the selected character ability");
        check(RogueRun.Upgrade.ABILITY.titleFor(NormalCharacter.CRIMSON).equals("Ability Reactor")
                && RogueRun.Upgrade.BARRAGE_VELOCITY.titleFor(NormalCharacter.CRIMSON).equals("Missile Velocity")
                && !RogueRun.Upgrade.TWIN_BARRAGE.descriptionFor(NormalCharacter.CRIMSON).contains("Barrage")
                && RogueRun.Upgrade.BARRAGE_VELOCITY.titleFor(NormalCharacter.DEFAULT).equals("Barrage Velocity"),
            "Roguelike upgrade cards use Missile Storm wording only for CRIMSON while preserving Pixel Barrage wording");

        RogueRun storm = new RogueRun(705, NormalCharacter.CRIMSON);
        storm.angle = 0f;
        RogueRun.Enemy left = new RogueRun.Enemy(11, RogueRun.Kind.TANK, storm.x + 1000, storm.y - 240, 5000, 40, 0);
        RogueRun.Enemy middle = new RogueRun.Enemy(12, RogueRun.Kind.TANK, storm.x + 1050, storm.y, 5000, 40, 0);
        RogueRun.Enemy right = new RogueRun.Enemy(13, RogueRun.Kind.TANK, storm.x + 1000, storm.y + 240, 5000, 40, 0);
        left.warning = middle.warning = right.warning = 0;
        storm.enemies.add(left); storm.enemies.add(middle); storm.enemies.add(right);
        storm.update(1f / 120, 0, 0, false, true);
        storm.update(1f / 120, 0, 0, false, false);
        for (int i = 0; i < 115; i++) step(storm);
        java.util.List<RogueRun.Shot> rockets = new java.util.ArrayList<>();
        for (RogueRun.Shot shot : storm.shots) if (shot.type == RogueRun.ProjectileType.CRIMSON_ABILITY_ROCKET) rockets.add(shot);
        check(rockets.size() == NormalLevelController.CRIMSON_MISSILE_STORM_ROCKET_COUNT
                && storm.missileStormRocketsLaunched == NormalLevelController.CRIMSON_MISSILE_STORM_ROCKET_COUNT,
            "Roguelike CRIMSON launches exactly eight scheduled Missile Storm rockets");
        check(storm.abilityCooldown > 16f && storm.abilityCooldown <= storm.abilityInterval(),
            "Roguelike consumes the shared ability cooldown only for a valid Missile Storm");
        java.util.Set<RogueRun.Enemy> assigned = new java.util.HashSet<>();
        for (int i = 0; i < rockets.size(); i++) {
            RogueRun.Shot rocket = rockets.get(i);
            float[] expected = PlayerWeaponHardpoints.rotated(storm.x, storm.y, storm.angle,
                i % 2 == 0 ? NormalLevelController.CRIMSON_LEFT_LAUNCHER_X_OFFSET : NormalLevelController.CRIMSON_RIGHT_LAUNCHER_X_OFFSET,
                NormalLevelController.CRIMSON_LAUNCHER_Y_OFFSET);
            check(rocket.abilityShot && rocket.damage == storm.damage() * NormalLevelController.CRIMSON_MISSILE_STORM_DAMAGE_MULTIPLIER
                    && rocket.type != RogueRun.ProjectileType.ROGUE_HOMING_MISSILE,
                "Missile Storm uses an explicit ability rocket type and its centralized reduced damage multiplier");
            check(Math.abs(rocket.launchX - expected[0]) < .001f && Math.abs(rocket.launchY - expected[1]) < .001f,
                "Missile Storm alternates the existing aim-rotated CRIMSON hardpoints");
            assigned.add(rocket.target);
        }
        check(assigned.contains(left) && assigned.contains(middle) && assigned.contains(right),
            "Roguelike Missile Storm distributes launches across living targets before repeating");
        RogueRun.Enemy deadTarget = rockets.get(0).target;
        RogueRun.Enemy replacement = new RogueRun.Enemy(14, RogueRun.Kind.TANK, storm.x + 900, storm.y + 360, 5000, 40, 0);
        replacement.warning = 0; storm.enemies.add(replacement); deadTarget.hp = 0;
        for (int i = 0; i < 20; i++) step(storm);
        check(rockets.get(0).target != deadTarget && rockets.get(0).target != null,
            "Missile Storm ability rockets preserve CRIMSON's existing retarget behavior");
        check(storm.shots.stream().noneMatch(shot -> shot.type == RogueRun.ProjectileType.CRIMSON_ROCKET),
            "The ability burst does not create or alter the normal CRIMSON twin-rocket volley");
    }
    private static void upgrades() {
        RogueRun r = new RogueRun(9); r.xp = 35; step(r);
        check(r.state == RogueRun.State.UPGRADE && r.level == 2 && r.xp == 25, "Experience consumes one threshold");
        check(r.choices.size() == 3 && new java.util.HashSet<>(r.choices).size() == 3, "Three distinct upgrades");
        float time = r.elapsed; step(r); check(r.elapsed == time, "Upgrade freezes simulation");
        r.choose(-1); check(r.state == RogueRun.State.UPGRADE, "Invalid selection ignored");
        r.choose(0); check(r.state == RogueRun.State.UPGRADE && r.level == 3 && r.xp == 9, "Queued levels offered separately");
        r.choose(0); check(r.state == RogueRun.State.PLAYING, "Resume after queued choices");
        for (int i = 0; i < 80; i++) {
            r.xp = r.xpNeeded(); r.checkLevelUp();
            for (RogueRun.Upgrade u : r.choices) check(r.rank(u) < u.limit, "Capped upgrades excluded");
            r.choose(0);
        }
        for (RogueRun.Upgrade u : RogueRun.Upgrade.values()) check(r.rank(u) <= u.limit, "Upgrade cap respected");
        check(r.hp <= r.maxHp && r.maxHp <= 8, "Health capped");
    }
    private static void combat() {
        check(RogueRun.segmentHits(0, 0, 200, 0, 100, 0, 5), "Swept collision catches crossing bullet");
        check(!RogueRun.segmentHits(0, 0, 200, 0, 100, 20, 5), "Swept collision rejects miss");
        RogueRun r = new RogueRun(2); r.hurt(); r.hurt(); check(r.hp == 4, "Contact damage has invulnerability");
        r.update(.01f, 0, 0, false, true); check(r.shots.size() == 36 && r.abilityCooldown > 0, "Barrage fires 36 shots");
        r.update(.01f, 0, 0, false, true); check(r.shots.size() == 36, "Held ability cannot repeat");
        RogueRun.Enemy e = new RogueRun.Enemy(90, RogueRun.Kind.TANK, 1550, 1100, 100, 40, 0); e.warning = 0;
        r = new RogueRun(3); r.enemies.add(e); r.shots.add(new RogueRun.Shot(1540, 1100, 0, 10, 10, 4, false));
        step(r); step(r); check(e.hp == 90, "Piercing projectile only hits each enemy once");
        r = new RogueRun(3); r.pickups.add(new RogueRun.Pickup(r.x, r.y, RogueRun.PickupType.XP, 4)); step(r);
        check(r.xp == 4 && r.pickups.isEmpty(), "Experience pickup consumed once");
        r.hp = 4; r.pickups.add(new RogueRun.Pickup(r.x, r.y, RogueRun.PickupType.HEART, 1)); step(r); check(r.hp == 5 && r.pickups.isEmpty(), "Heart pickup restores health and is consumed");
        r.pickups.add(new RogueRun.Pickup(r.x, r.y, RogueRun.PickupType.HEART, 1)); step(r); check(r.hp == 5 && r.pickups.isEmpty(), "Full-health Heart is consumed without hidden healing");
    }
    private static void runCoins() {
        RogueRun r = new RogueRun(15); int xp = r.xp, hp = r.hp;
        r.pickups.add(new RogueRun.Pickup(r.x, r.y, RogueRun.PickupType.RUN_COIN, 20)); step(r);
        check(r.runCoins == 20 && r.xp == xp && r.hp == hp && r.pickups.isEmpty(), "Run coin adds only run currency");
        RogueRun.Enemy boss = new RogueRun.Enemy(700, RogueRun.Kind.BOSS, r.x + 300, r.y, 0, 80, 0); boss.warning = 0; r.enemies.add(boss); step(r);
        boolean bossCoin = false; for (RogueRun.Pickup p : r.pickups) if (p.type == RogueRun.PickupType.RUN_COIN && p.value == 100) bossCoin = true;
        check(bossCoin, "Boss always drops one 100-value Run Coin");
        RogueRun fresh = new RogueRun(15); check(fresh.runCoins == 0, "Run coins reset for a new expedition");
    }
    private static void bossPhases() {
        RogueRun r = new RogueRun(61); RogueRun.Enemy boss = new RogueRun.Enemy(800, RogueRun.Kind.BOSS, r.x + 180, r.y, 12000, 80, 0); boss.warning = 0; r.enemies.add(boss); r.invulnerable = 99;
        check(r.bossPatternInterval(boss) == 2.1f, "Phases one and two retain 2.1-second pattern downtime");
        r.shots.add(new RogueRun.Shot(boss.x, boss.y, 0, 0, 5000, 1, false)); step(r);
        check(boss.maxHp == 12000 && boss.hp == 9000 && r.bossPhase(boss) == 2 && r.isBossPhaseShifting(boss), "Boss phase one gate clamps at 75 percent");
        for (int i = 0; i < 180; i++) step(r);
        check(!r.isBossPhaseShifting(boss) && boss.bossAttack == RogueRun.BossAttack.NONE, "Wing Salvo signature releases phase gate after completing");
        r.shots.add(new RogueRun.Shot(boss.x, boss.y, 0, 0, 5000, 1, false)); step(r);
        check(boss.hp == 6000 && r.bossPhase(boss) == 3 && r.isBossPhaseShifting(boss), "Boss phase two gate clamps at 50 percent");
        for (int i = 0; i < 260; i++) step(r);
        check(!r.isBossPhaseShifting(boss) && r.bossPatternInterval(boss) == 1.05f, "Timed Spiral releases phase gate and Phase 3 doubles pattern frequency");
        r.shots.add(new RogueRun.Shot(boss.x, boss.y, 0, 0, 5000, 1, false)); step(r);
        check(boss.hp == 3000 && r.bossPhase(boss) == 4 && r.isBossPhaseShifting(boss), "Boss enrage gate clamps at 25 percent");
        for (int i = 0; i < 260; i++) step(r);
        boss.bossAttackIndex = 2; boss.bossAttackTimer = 0; r.shots.clear(); step(r);
        check(boss.bossAttack == RogueRun.BossAttack.SPIRAL && boss.bossSecondaryAttack == RogueRun.BossAttack.WING_SALVO && r.shots.size() == 18, "Enrage combines independently timed Spiral and Wing patterns");
    }
    private static void rarityChoices() {
        check(RogueRun.Upgrade.values().length == 35, "All 35 upgrades are present");
        int common = 0, rare = 0, legendary = 0;
        for (RogueRun.Upgrade u : RogueRun.Upgrade.values()) {
            if (u.rarity == RogueRun.Rarity.COMMON) common++;
            else if (u.rarity == RogueRun.Rarity.RARE) rare++;
            else legendary++;
        }
        check(common == 20 && rare == 10 && legendary == 5, "Rarity distribution matches design");
        check(RogueRun.rarityForRoll(0) == RogueRun.Rarity.COMMON && RogueRun.rarityForRoll(79) == RogueRun.Rarity.COMMON, "Common roll covers 80 percent");
        check(RogueRun.rarityForRoll(80) == RogueRun.Rarity.RARE && RogueRun.rarityForRoll(96) == RogueRun.Rarity.RARE, "Rare roll covers 17 percent");
        check(RogueRun.rarityForRoll(97) == RogueRun.Rarity.LEGENDARY && RogueRun.rarityForRoll(99) == RogueRun.Rarity.LEGENDARY, "Legendary roll covers 3 percent");
        RogueRun a = new RogueRun(77), b = new RogueRun(77);
        a.rollUpgradeChoices(); b.rollUpgradeChoices();
        check(a.choices.equals(b.choices), "Fixed seeds reproduce upgrade choices");
        check(a.choices.size() == 3 && new java.util.HashSet<>(a.choices).size() == 3, "Rarity choices remain unique");
        for (RogueRun.Upgrade u : RogueRun.Upgrade.values()) check(u.rarity.label.length() > 0, "Every upgrade has visible rarity metadata");
    }
    private static void rerolls() {
        RogueRun a = new RogueRun(95), b = new RogueRun(95); a.rollUpgradeChoices(); b.rollUpgradeChoices(); a.state = b.state = RogueRun.State.UPGRADE; a.runCoins = b.runCoins = 1000;
        check(a.rerollsUsed == 0 && a.nextRerollCost() == 0 && a.freeRerollsRemaining() == 3, "New run begins with three global free rerolls");
        for (int i = 0; i < 3; i++) { check(a.rerollUpgrades() && b.rerollUpgrades(), "Free reroll succeeds"); check(a.runCoins == 1000 && a.rerollsUsed == i + 1 && a.choices.equals(b.choices), "Free rerolls spend nothing and remain deterministic"); }
        check(a.nextRerollCost() == 50 && a.freeRerollsRemaining() == 0, "Fourth reroll costs 50");
        check(a.rerollUpgrades() && a.runCoins == 950 && a.rerollsUsed == 4 && a.nextRerollCost() == 100, "Paid reroll spends correct Run Coins and raises next cost");
        check(a.rerollUpgrades() && a.runCoins == 850 && a.nextRerollCost() == 150, "Reroll cost continues in 50-coin steps");
        RogueRun blocked = new RogueRun(96); blocked.rollUpgradeChoices(); blocked.state = RogueRun.State.UPGRADE; blocked.rerollsUsed = 3; blocked.runCoins = 49; java.util.List<RogueRun.Upgrade> old = new java.util.ArrayList<>(blocked.choices);
        check(!blocked.rerollUpgrades() && blocked.runCoins == 49 && blocked.rerollsUsed == 3 && blocked.choices.equals(old), "Insufficient coins leave reroll state and cards unchanged");
        check(new java.util.HashSet<>(a.choices).size() == a.choices.size() && a.state == RogueRun.State.UPGRADE, "Successful reroll remains paused with unique valid choices");
    }
    private static void endings() {
        RogueRun r = new RogueRun(1); r.elapsed = 300; step(r);
        check(r.bossSpawned && r.isBossWarningPending() && r.enemies.size() == 1 && r.enemies.get(0).kind == RogueRun.Kind.BOSS,
            "Boss appearance requests the shared warning before the encounter becomes active");
        check(r.enemies.get(0).warning > 1000, "Roguelike Boss cannot attack behind its warning overlay");
        float warningX = r.x; r.update(.1f, 1, 0, false, false);
        check(r.x > warningX && r.isBossWarningPending(), "Roguelike player remains responsive while the Boss warning is visible");
        r.beginBossEncounter();
        check(!r.isBossWarningPending() && r.enemies.get(0).warning == 0, "Warning completion releases the Roguelike Boss exactly once");
        r.enemies.get(0).hp = 0; step(r); check(r.state == RogueRun.State.WON, "Boss death wins run");
        float time = r.elapsed; step(r); check(r.elapsed == time, "Victory freezes simulation");
        r = new RogueRun(1); r.hp = 1; r.invulnerable = 0;
        r.shots.add(new RogueRun.Shot(r.x, r.y, 0, 0, 1, 1, true)); step(r);
        check(r.state == RogueRun.State.LOST, "Zero health loses run");
        r.togglePause(); check(r.state == RogueRun.State.LOST, "Pause cannot escape terminal state");
        RogueRun fresh = new RogueRun(1); check(fresh.level == 1 && fresh.hp == 5 && fresh.kills == 0, "New run clears progression");
    }
    private static void longRun() {
        RogueRun a = new RogueRun(42), b = new RogueRun(42);
        for (int i = 0; i < 45000; i++) {
            a.invulnerable = b.invulnerable = 2;
            if (a.state == RogueRun.State.UPGRADE) a.choose(0);
            if (b.state == RogueRun.State.UPGRADE) b.choose(0);
            float mx = (float)Math.sin(i / 180f), my = (float)Math.cos(i / 240f);
            a.angle = b.angle = i / 90f;
            a.update(1f / 120, mx, my, true, i % 2400 == 0);
            b.update(1f / 120, mx, my, true, i % 2400 == 0);
        }
        check(a.bossSpawned, "Full length run reaches boss");
        check(a.enemies.size() <= 67 && a.shots.size() <= 700 && a.pickups.size() <= 250, "Entity populations bounded");
        check(a.kills == b.kills && a.x == b.x && a.enemies.size() == b.enemies.size(), "Seed and inputs deterministic");
        check(Float.isFinite(a.x) && Float.isFinite(a.y), "Long simulation remains finite");
    }
}
