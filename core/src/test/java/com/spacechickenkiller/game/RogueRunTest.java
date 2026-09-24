package com.spacechickenkiller.game;

/** Offline regression suite; run with java -ea. No GL context or external test library required. */
public final class RogueRunTest {
    private static int checks;
    public static void main(String[] args) {
        movementAndPause(); upgrades(); combat(); endings(); longRun();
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
        r = new RogueRun(3); r.pickups.add(new RogueRun.Pickup(r.x, r.y, 4, false)); step(r);
        check(r.xp == 4 && r.pickups.isEmpty(), "Experience pickup consumed once");
        r.hp = 4; r.pickups.add(new RogueRun.Pickup(r.x, r.y, 1, true)); step(r); check(r.hp == 5, "Heart pickup restores health");
    }
    private static void endings() {
        RogueRun r = new RogueRun(1); r.elapsed = 300; step(r);
        check(r.bossSpawned && r.enemies.size() == 1 && r.enemies.get(0).kind == RogueRun.Kind.BOSS, "Boss appears at five minutes");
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
