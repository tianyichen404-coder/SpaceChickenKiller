package com.spacechickenkiller.game;

import java.util.Random;
import static com.spacechickenkiller.game.NormalLevelController.State.*;

/** Deterministic campaign checks, including real ship fire against every authored formation. */
public final class CampaignTest {
    private static int checks;
    private static void require(boolean condition, String note) {
        checks++;
        if (!condition) throw new AssertionError(note);
    }
    public static void main(String[] args) {
        require(GameSettings.windowWidth(1366, 768) == 1184, "laptop window fits");
        require(GameSettings.windowWidth(3840, 2160) == 1600, "logical size retained");
        require(CampaignProgress.earned(0, 0) == 3 && CampaignProgress.earned(2, 0) == 2
            && CampaignProgress.earned(3, 0) == 1 && CampaignProgress.earned(0, 1) == 1, "medal thresholds");
        for (int sector = 1; sector <= Campaign.COUNT; sector++) {
            NormalLevelDefinition level = Campaign.level(sector);
            require(level.sector == sector && level.waves.size() == 5, "sector data");
            for (NormalWave wave : level.waves) for (NormalWave.Spawn spawn : wave.spawns) {
                NormalEnemy enemy = new NormalEnemy(spawn, level.bossHealth);
                require(enemy.y - enemy.size/2 > 900 && enemy.kind != NormalEnemy.Kind.BOSS, "top entry");
            }
            for (Campaign.Difficulty mode : Campaign.Difficulty.values()) {
                NormalLevelController c = run(sector, mode, true);
                require(c.isBossWarningPending() && c.enemies.isEmpty(), "duel warning before encounter");
                c.beginBossEncounter();
                require(c.boss() != null && c.spawned == 1, "duel skips escorts");
                c.invulnerable = 999;
                for (int i=0; i<1800 && c.state == PLAYING; i++) {
                    NormalEnemy boss = c.boss();
                    if (boss.canShoot() && !boss.bossGateActive)
                        c.projectiles.add(new NormalProjectile(boss.x, boss.y, 0, 0, 9999, false, false));
                    c.update(1f/60, 0, 0, false, false);
                }
                require(c.state == COMPLETE && c.kills == 1 && c.projectiles.isEmpty()
                    && !c.hazard.active(), "all phase gates release");
                if (sector > 1) require(c.hazard.sequence >= 3, "three threshold attacks");
            }
        }
        for (int i=0; i<5; i++) {
            java.time.LocalDate day = java.time.LocalDate.of(2026, 12, 13).plusDays(i);
            DailyFlight daily = new DailyFlight(day, NormalCharacter.DEFAULT, null);
            RogueRun first = daily.start(), replay = daily.start();
            require(first.rank(daily.gift) == 1 && first.level == 1 && first.state == RogueRun.State.PLAYING, "daily gift");
            first.rollUpgradeChoices(); replay.rollUpgradeChoices();
            require(first.choices.equals(replay.choices), "same daily opening choices");
            require(daily.seed != new DailyFlight(day.plusDays(1), NormalCharacter.DEFAULT, null).seed, "UTC rollover");
            first.elapsed = 350;
            int points = DailyFlight.score(first);
            first.state = RogueRun.State.WON;
            require(DailyFlight.score(first) > points, "boss clear bonus");
        }
        checkHazards();
        checkBreaches();
        for (int sector=1; sector<=5; sector++) for (NormalCharacter ship : NormalCharacter.values())
            checkFire(sector, ship);
        System.out.println("CAMPAIGN_OK: " + checks + " checks");
    }

    private static NormalLevelController run(int sector, Campaign.Difficulty mode, boolean duel) {
        return new NormalLevelController(Campaign.level(sector), NormalCharacter.DEFAULT, new Random(29), mode, duel);
    }
    private static void checkHazards() {
        SectorAttack a = new SectorAttack();
        for (int i=0; i<4; i++) {
            a.start(5, 4, 800, 220, 1.18f);
            require(!a.hits(800, 220) && !a.firing(), "warning has no damage");
            a.remaining = .12f;
            require(a.hits(i == 0 ? 80 : 800, 220), "marked region deals damage");
            require(!a.hits(i == 0 ? 240 : i == 1 ? a.x : 1100, 460), "safe region");
            a.remaining = 0;
            require(!a.hits(800, 220), "no lingering hit");
        }
        NormalLevelController c = run(4, Campaign.Difficulty.STANDARD, true);
        c.beginBossEncounter();
        for (int i=0; i<600 && !c.hazard.active(); i++) c.update(1f/60, 0, 0, false, false);
        require(c.hazard.active(), "script starts");
        float before = c.hazard.remaining;
        c.togglePause();
        c.update(.2f, 1, 1, true);
        require(c.hazard.remaining == before && c.x == 800, "paused hazard and player");
        c.togglePause();
        c.invulnerable = 0;
        int hp = c.hp;
        for (int i=0; i<180 && c.hazard.active(); i++) c.update(1f/60, 0, 0, false, false);
        require(c.hp == hp-1, "one pulse cannot hit twice");
    }
    private static void checkBreaches() {
        NormalLevelController c = run(2, Campaign.Difficulty.STORY, false);
        c.invulnerable = 999;
        for (int i=0; i<2000 && c.state == PLAYING; i++) c.update(.05f, 0, 0, false, false);
        require(c.breaches == 3 && c.lossReason == NormalLevelController.LossReason.DEFENSE_BREACHED, "two safety nets only");
    }

    private static void checkFire(int sector, NormalCharacter ship) {
        // Isolate firepower from dodging: no damage to the pilot, no edits to enemy health, pickups or timers.
        NormalLevelController c = new NormalLevelController(Campaign.level(sector), ship, new Random(17),
            Campaign.Difficulty.STANDARD, false);
        c.invulnerable = 999;
        for (int i=0; i<60*350 && c.state == PLAYING; i++) {
            if (c.isBossWarningPending()) c.beginBossEncounter();
            NormalEnemy target = null;
            for (NormalEnemy e : c.enemies)
                if (target == null || e.y < target.y) target = e;
            float dx = target == null ? 0 : target.x - c.x;
            boolean ability = target != null && target.y < 760 && (target.kind == NormalEnemy.Kind.TANK
                || target.kind == NormalEnemy.Kind.BOSS || c.enemies.size() >= 3) && i % 12 == 0;
            c.update(1f/60, Math.abs(dx) > 14 ? Math.signum(dx) : 0, 0, true, ability);
        }
        System.out.println("Flight " + sector+" "+ship+" "+c.state+" wave="+c.waveNumber()+" kills="+c.kills+" time="+(int)c.elapsed);
        require(c.state == COMPLETE, "ship can clear sector " + sector + " " + ship);
    }
}
