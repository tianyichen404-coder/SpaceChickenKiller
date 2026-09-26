package com.spacechickenkiller.game;

import java.util.HashSet;
import java.util.Set;

/** Deterministic behavioral checks. Run with core:normalTest; no window or RogueRun required. */
public final class NormalLevelTest {
    private static int checks;
    public static void main(String[] args) {
        movementAndWeapon(); authoredLevel(); bossAndCompletion(); pauseAndAbility(); healthAndDefeat();
        System.out.println("NORMAL_LEVEL_TEST_OK: " + checks + " checks");
    }
    private static NormalLevelController fresh() { return new NormalLevelController(NormalLevelDefinition.level1()); }
    private static void advance(NormalLevelController c, float seconds, float mx, float my, boolean ability) {
        int frames = Math.round(seconds * 60);
        for (int i = 0; i < frames; i++) c.update(1f / 60, mx, my, ability);
    }
    private static void movementAndWeapon() {
        NormalLevelController c = fresh(); c.invulnerable = 1000;
        advance(c, 1, 1, 0, false); near(c.x, 1230, .1f, "WASD speed");
        NormalLevelController diagonal = fresh(); advance(diagonal, 1, 1, 1, false);
        near((float)Math.hypot(diagonal.x - 800, diagonal.y - 145), 430, .1f, "Normalized diagonal movement");
        advance(c, 4, 1, 1, false); near(c.x, 1560, .01f, "Right sprite bound"); near(c.y, 860, .01f, "Top sprite bound");
        advance(c, 5, -1, -1, false); near(c.x, 40, .01f, "Left sprite bound"); near(c.y, 40, .01f, "Bottom sprite bound");
        NormalLevelController fire = fresh(); advance(fire, .5f, -1, 0, false);
        require(!fire.projectiles.isEmpty(), "Automatic fire requires no shoot input");
        for (NormalProjectile p : fire.projectiles) { near(p.vx, 0, 0, "No sideways normal shot"); require(p.vy > 0 && !p.hostile, "Upward fire while moving left"); }
        float elapsed = fire.elapsed; fire.update(Float.NaN, 0, 0, false); near(fire.elapsed, elapsed, 0, "Reject invalid delta");
    }
    private static void authoredLevel() {
        NormalLevelDefinition level = NormalLevelDefinition.level1();
        int[] counts = {3, 5, 5, 5, 7}; Set<NormalEnemy.Path> paths = new HashSet<>();
        require(level.waves.size() == 5, "Exactly five authored waves");
        for (int i = 0; i < counts.length; i++) {
            require(level.waves.get(i).spawns.size() == counts[i], "Wave count " + (i + 1));
            for (NormalWave.Spawn spawn : level.waves.get(i).spawns) {
                NormalEnemy enemy = new NormalEnemy(spawn, level.bossHealth);
                require(enemy.y - enemy.size / 2 > NormalLevelController.HEIGHT, "Whole enemy starts above top");
                paths.add(enemy.path);
            }
        }
        require(paths.size() == 5, "Distinct straight/diagonal/curved/hold paths");
        NormalWave v = level.waves.get(1);
        require(v.spawns.get(0).topOffset < v.spawns.get(1).topOffset && v.spawns.get(1).topOffset < v.spawns.get(3).topOffset, "V has depth, not a flat row");
        near(v.spawns.get(1).x + v.spawns.get(2).x, 1600, 0, "Symmetric inner V");
        NormalLevelController c = fresh(); c.x = 40; c.invulnerable = 1000;
        Set<Integer> visited = new HashSet<>();
        for (int i = 0; i < 120 * 60 && c.boss() == null; i++) { c.update(1f / 60, 0, 0, false); visited.add(c.waveNumber()); }
        for (int i = 1; i <= 5; i++) require(visited.contains(i), "Authored progression visits wave " + i);
        require(c.boss() != null && c.spawned == 26, "One boss after exactly 25 wave enemies");
        require(c.escaped == 25 && c.kills == 0, "Escaped enemies cannot soft-lock a wave");
        require(c.boss().y - c.boss().size / 2 > 900, "Boss enters from top too");
        advance(c, 30, 0, 0, false); require(c.spawned == 26, "No endless or random spawns after boss");
    }
    private static NormalLevelController bossEncounter() {
        NormalLevelController c = fresh(); c.x = 40; c.invulnerable = 1000;
        for (int i = 0; i < 120 * 60 && c.boss() == null; i++) c.update(1f / 60, 0, 0, false);
        require(c.boss() != null, "Reach real boss through authored progression"); return c;
    }
    private static void bossAndCompletion() {
        NormalLevelController c = bossEncounter(); NormalEnemy boss = c.boss();
        float minX = 1600, maxX = 0; Set<Integer> firedPatterns = new HashSet<>();
        for (int i = 0; i < 20 * 60; i++) {
            int volleys = boss.volleys; c.update(1f / 60, 0, 0, false);
            if (boss.volleys > volleys) firedPatterns.add(c.bossPattern(boss));
            if (boss.age > 3) { require(boss.y >= 680 && boss.y <= 730, "Boss stays in upper section"); minX = Math.min(minX, boss.x); maxX = Math.max(maxX, boss.x); }
        }
        require(maxX - minX > 800, "Boss sweeps horizontally"); require(firedPatterns.size() == 2, "Both distinct boss attacks actually fire");
        // Defeat using real projectile collision, not a forced state transition.
        c.projectiles.add(new NormalProjectile(boss.x, boss.y, 0, 0, boss.hp + 1, false, false));
        c.update(1f / 60, 0, 0, false);
        require(c.state == NormalLevelController.State.COMPLETE && c.boss() == null, "Boss damage triggers completion");
        require(c.projectiles.isEmpty(), "Completion clears combat projectiles");
        float time = c.elapsed, x = c.x; advance(c, 10, 1, 1, true);
        near(c.elapsed, time, 0, "Completion freezes simulation and background clock"); near(c.x, x, 0, "Completion freezes player");
    }
    private static void pauseAndAbility() {
        NormalLevelController c = fresh(); c.y = 450;
        require(c.projectiles.isEmpty() && c.abilityCooldown == 0, "Fresh ability ready without emitting");
        c.update(1f / 60, 0, 0, true);
        require(c.projectiles.stream().filter(p -> p.ability).count() == 64, "First radial ring casts once");
        float time = c.elapsed, cooldown = c.abilityCooldown; int shots = c.projectiles.size();
        c.togglePause(); advance(c, 4, 1, 1, true);
        near(c.elapsed, time, 0, "Pause freezes time"); near(c.abilityCooldown, cooldown, 0, "Pause freezes cooldown"); require(c.projectiles.size() == shots, "Pause freezes combat");
        c.togglePause(); advance(c, .4f, 0, 0, false);
        require(c.projectiles.stream().filter(p -> p.ability).count() > 64, "Remaining staggered rings resume");
        advance(c, 1, 0, 0, true); require(c.abilityCooldown > 16, "Cooldown rejects repeat cast");
        NormalLevelController restart = fresh(); require(restart.hp == 5 && restart.kills == 0 && restart.waveNumber() == 0 && restart.abilityCooldown == 0, "Restart has clean independent state");
    }
    private static void healthAndDefeat() {
        NormalLevelController c = fresh(); c.hp = 3;
        c.hearts.add(new NormalLevelController.Heart(c.x, c.y)); c.update(1f / 60, 0, 0, false);
        require(c.hp == 4 && c.hearts.isEmpty(), "Heart restores one health");
        c.hp = 5; c.hearts.add(new NormalLevelController.Heart(c.x, c.y)); c.update(1f / 60, 0, 0, false);
        require(c.hp == 5 && c.hearts.isEmpty(), "Full health still consumes heart per v0.3.1");
        c.hp = 1; c.projectiles.add(new NormalProjectile(c.x, c.y, 0, 0, 1, true, false)); c.update(1f / 60, 0, 0, false);
        require(c.state == NormalLevelController.State.LOST, "Lethal projectile enters defeat");
        float time = c.elapsed; advance(c, 3, 1, 0, true); near(c.elapsed, time, 0, "Defeat freezes simulation");
    }
    private static void near(float actual, float expected, float epsilon, String message) { require(Math.abs(actual - expected) <= epsilon, message + ": " + actual + " vs " + expected); }
    private static void require(boolean ok, String message) { checks++; if (!ok) throw new AssertionError(message); }
}
