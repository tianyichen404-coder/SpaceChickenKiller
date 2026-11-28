package com.spacechickenkiller.game;

/** Deterministic graphics-free checks for IRON BEAK's Normal-only Egg Hatch prototype. */
public final class BossEggHatchTest {
    private static int checks;

    public static void main(String[] args) {
        cadenceAndOrdinaryAttack();
        eggFlightAndHatchDelay();
        playerImpactAndOutOfBounds();
        hatchlingChaseDamageDeathAndNoReward();
        hatchlingFuseExplosionAndTemporaryHeart();
        explosionProtectionAndLethality();
        crimsonClosestTargeting();
        phaseTargetLockBarrage();
        hatchlingCap();
        bossDeathCleanupAndVictory();
        staticContracts();
        System.out.println("BOSS_EGG_HATCH_TEST_OK: " + checks + " checks");
    }

    private static void cadenceAndOrdinaryAttack() {
        NormalLevelController run = withBoss();
        NormalEnemy boss = run.boss();
        boss.bossAttackTimer = 0f;
        advance(run, NormalLevelController.BOSS_EGG_HATCH_INTERVAL - .02f);
        require(run.bossEggs.isEmpty(), "Egg Hatch does not trigger before its six-second cadence");
        advance(run, .04f);
        require(run.bossEggs.size() == 3, "Egg Hatch launches exactly three special eggs");
        require(!run.projectiles.isEmpty(), "Ordinary Boss attacks remain active alongside Egg Hatch");
        float a0 = angle(run.bossEggs.get(0)), a1 = angle(run.bossEggs.get(1)), a2 = angle(run.bossEggs.get(2));
        near((float)Math.toDegrees(a1 - a0), 18f, .2f, "Left egg uses the authored 18-degree spread");
        near((float)Math.toDegrees(a2 - a1), 18f, .2f, "Right egg uses the authored 18-degree spread");
    }

    private static void eggFlightAndHatchDelay() {
        NormalLevelController run = withBoss();
        run.debugReadyBossEggAbility();
        advance(run, .01f);
        require(run.bossEggs.size() == 3 && run.bossHatchlings.isEmpty(), "Special eggs begin in flight without instant spawning");
        advance(run, 1.47f);
        require(run.bossEggs.size() == 3 && run.bossHatchlings.isEmpty(), "Eggs remain intact through the 1.5-second travel window");
        advance(run, .04f);
        require(run.bossEggs.get(0).cracking && run.bossHatchlings.isEmpty(), "Eggs enter the crack/flash state before hatching");
        advance(run, .20f);
        require(run.bossHatchlings.isEmpty(), "Crack state lasts at least 0.20 seconds");
        advance(run, .06f);
        require(run.bossEggs.isEmpty() && run.bossHatchlings.size() == 3, "Cracked eggs become three hatchlings after 0.25 seconds");
    }

    private static void playerImpactAndOutOfBounds() {
        NormalLevelController hit = withBoss();
        hit.bossEggs.add(new BossEggProjectile(hit.x, hit.y, 0f, 0f));
        int beforeHp = hit.hp;
        advance(hit, .01f);
        require(hit.hp == beforeHp - 1, "A hatchable egg applies the existing hostile-projectile damage");
        require(hit.bossEggs.isEmpty() && hit.bossHatchlings.isEmpty(), "An egg destroyed on player impact never hatches");

        NormalLevelController outside = withBoss();
        outside.bossEggs.add(new BossEggProjectile(-BossEggProjectile.RADIUS - 1f, 400f, -20f, 0f));
        advance(outside, .01f);
        require(outside.bossEggs.isEmpty() && outside.bossHatchlings.isEmpty(), "An egg leaving the playable area is removed without hatching");
    }

    private static void hatchlingChaseDamageDeathAndNoReward() {
        NormalLevelController run = withBoss();
        BossHatchling hatchling = new BossHatchling(run.x + 300f, run.y + 240f);
        run.bossHatchlings.add(hatchling);
        float beforeDistance = distance(hatchling.x, hatchling.y, run.x, run.y);
        advance(run, .10f);
        require(distance(hatchling.x, hatchling.y, run.x, run.y) < beforeDistance, "Hatchling actively chases the player");
        require(run.projectiles.stream().noneMatch(projectile -> projectile.hostile), "Hatchling does not shoot");

        int beforeKills = run.kills, beforePickups = run.pickups.size();
        run.projectiles.add(new NormalProjectile(hatchling.x, hatchling.y, 0f, 0f,
            BossHatchling.MAX_HP, false, false));
        advance(run, .01f);
        require(run.bossHatchlings.isEmpty(), "Player projectiles can damage and kill a hatchling");
        require(run.kills == beforeKills && run.pickups.size() == beforePickups,
            "Hatchling death grants no kill count, drops, XP, coins, or other rewards");
    }

    private static void hatchlingCap() {
        NormalLevelController run = withBoss();
        for (int i = 0; i < NormalLevelController.MAX_BOSS_HATCHLINGS; i++)
            run.bossHatchlings.add(new BossHatchling(300f + i * 50f, 450f));
        BossEggProjectile cappedEgg = new BossEggProjectile(800f, 500f, 0f, 0f);
        cappedEgg.cracking = true;
        cappedEgg.crackAge = BossEggProjectile.CRACK_DURATION;
        run.bossEggs.add(cappedEgg);
        advance(run, .01f);
        require(run.bossHatchlings.size() == NormalLevelController.MAX_BOSS_HATCHLINGS,
            "Six living hatchlings is a strict active cap");
        require(run.bossEggs.isEmpty(), "A capped egg still cracks and disappears without spawning a seventh hatchling");
    }

    private static void hatchlingFuseExplosionAndTemporaryHeart() {
        NormalLevelController run = withBoss();
        BossHatchling hatchling = new BossHatchling(run.x, run.y);
        run.bossHatchlings.add(hatchling);
        int fullHp = run.hp;
        advance(run, .5f);
        require(run.hp == fullHp, "Hatchlings no longer apply sticky contact damage before their explosion");
        hatchling.age = BossHatchling.CHASE_DURATION - .02f;
        advance(run, .03f);
        require(run.bossHatchlings.isEmpty() && run.bossExplosions.size() == 1,
            "A hatchling explodes and disappears after exactly three seconds of pursuit");
        require(run.hp == fullHp - 1 && run.temporaryHeartRestores.size() == 1,
            "An in-range explosion temporarily removes exactly one heart");
        advance(run, BossHatchling.TEMPORARY_HEART_DURATION - .05f);
        require(run.hp == fullHp - 1, "Temporary explosion damage remains visible for the full three-second window");
        advance(run, .06f);
        require(run.hp == fullHp && run.temporaryHeartRestores.isEmpty(),
            "The exact temporary heart is restored after three seconds without exceeding max health");

        NormalLevelController far = withBoss();
        BossHatchling farHatchling = new BossHatchling(far.x + BossHatchling.EXPLOSION_RADIUS + far.PLAYER_RADIUS + 30f, far.y);
        farHatchling.age = BossHatchling.CHASE_DURATION - .01f;
        far.bossHatchlings.add(farHatchling);
        advance(far, .02f);
        require(far.hp == far.maxHp && far.temporaryHeartRestores.isEmpty(),
            "Players outside the authored explosion radius take no temporary damage");
    }

    private static void explosionProtectionAndLethality() {
        NormalLevelController protectedRun = withBoss();
        protectedRun.invulnerable = .5f;
        BossHatchling protectedHatchling = new BossHatchling(protectedRun.x, protectedRun.y);
        protectedHatchling.age = BossHatchling.CHASE_DURATION - .01f;
        protectedRun.bossHatchlings.add(protectedHatchling);
        advance(protectedRun, .02f);
        require(protectedRun.hp == protectedRun.maxHp && protectedRun.temporaryHeartRestores.isEmpty(),
            "Existing invulnerability fully protects against the hatchling explosion");

        NormalLevelController lethal = withBoss();
        lethal.hp = 1;
        BossHatchling lethalHatchling = new BossHatchling(lethal.x, lethal.y);
        lethalHatchling.age = BossHatchling.CHASE_DURATION - .01f;
        lethal.bossHatchlings.add(lethalHatchling);
        advance(lethal, .02f);
        require(lethal.state == NormalLevelController.State.LOST
                && lethal.lossReason == NormalLevelController.LossReason.PLAYER_DESTROYED,
            "An explosion that removes the final heart causes immediate normal defeat");
        require(lethal.temporaryHeartRestores.isEmpty(), "Lethal temporary damage is never restored after defeat");
    }

    private static void crimsonClosestTargeting() {
        NormalLevelController volley = withBoss(NormalCharacter.CRIMSON);
        BossHatchling nearest = new BossHatchling(volley.x + 35f, volley.y - 35f);
        volley.bossHatchlings.add(nearest);
        volley.update(1f / 120f, 0f, 0f, true, false);
        require(volley.projectiles.stream().filter(NormalProjectile::crimsonRocket)
                .allMatch(rocket -> rocket.target == nearest),
            "CRIMSON's ordinary twin rockets prioritize the nearest hatchling in any direction");

        NormalLevelController storm = withBoss(NormalCharacter.CRIMSON);
        BossHatchling stormNearest = new BossHatchling(storm.x - 45f, storm.y - 20f);
        storm.bossHatchlings.add(stormNearest);
        storm.update(1f / 120f, 0f, 0f, false, true);
        advance(storm, .94f);
        require(storm.projectiles.stream().filter(NormalProjectile::crimsonAbilityRocket)
                .allMatch(rocket -> rocket.target == stormNearest),
            "MISSILE STORM uses the same nearest-target priority as ordinary CRIMSON rockets");
    }

    private static void phaseTargetLockBarrage() {
        NormalLevelController run = withBoss();
        NormalEnemy boss = run.boss();
        run.x = 520f;
        run.projectiles.add(new NormalProjectile(boss.x, boss.y, 0f, 0f, boss.maxHp, false, false));
        advance(run, .01f);
        require(boss.bossPhase == 2 && boss.bossGateActive, "The 75-percent threshold arms the new phase attack");
        float gatedHp = boss.hp;
        advance(run, 1.01f);
        require(run.bossTargetLockAttack.active && run.bossTargetLockAttack.tracking,
            "The old phase-transition delay now hands off to the two-second target tracking state");
        float pinnedX = boss.x, pinnedY = boss.y;
        run.x = 1030f;
        advance(run, .4f);
        near(run.bossTargetLockAttack.targetX, run.x, .01f, "Red reticle follows the player during tracking");
        near(boss.x, pinnedX, .01f, "Boss remains pinned horizontally during the exclusive attack");
        near(boss.y, pinnedY, .01f, "Boss remains pinned vertically during the exclusive attack");
        require(run.projectiles.stream().noneMatch(projectile -> projectile.hostile),
            "No old Boss pattern attacks while target tracking is active");

        run.projectiles.add(new NormalProjectile(boss.x, boss.y, 0f, 0f, 200f, false, false));
        advance(run, .01f);
        near(boss.hp, gatedHp, 0f, "Boss remains invulnerable throughout the new threshold attack");
        advance(run, 1.60f);
        require(run.bossTargetLockAttack.active && !run.bossTargetLockAttack.tracking,
            "Reticle locks after the complete two-second tracking window");
        float lockedX = run.bossTargetLockAttack.targetX, lockedY = run.bossTargetLockAttack.targetY;
        run.x = 250f;
        advance(run, .10f);
        near(run.bossTargetLockAttack.targetX, lockedX, 0f, "Locked reticle no longer follows later player movement");
        near(run.bossTargetLockAttack.targetY, lockedY, 0f, "Locked reticle preserves its firing point");
        int partialShots = hostileShots(run);
        require(partialShots > 0 && partialShots < NormalBossTargetLockAttack.SHOT_COUNT,
            "Fifteen bullets are emitted as a rapid sequence rather than one simultaneous burst");
        for (int i = 0; i < 240 && run.bossTargetLockAttack.active; i++)
            run.update(1f / 120f, 0f, 0f, false, false);
        require(run.bossTargetLockAttack.shotsFired == NormalBossTargetLockAttack.SHOT_COUNT,
            "The exclusive threshold barrage fires exactly fifteen straight bullets");
        require(run.projectiles.stream().filter(projectile -> projectile.hostile).allMatch(projectile ->
                Math.abs(Math.sqrt(projectile.vx * projectile.vx + projectile.vy * projectile.vy)
                    - NormalBossTargetLockAttack.PROJECTILE_SPEED) < .1f),
            "Every threshold bullet uses the Training high-speed projectile reference");
        require(run.bossTargetLockAttack.completedEvents == 1, "Completed barrage emits one movement-release sound event");
        run.bossTargetLockAttack.stop();
        require(run.bossTargetLockAttack.completedEvents == 1, "Cleanup does not emit another sound event");
        int beforeSignature = hostileShots(run);
        run.update(1f / 120f, 0f, 0f, false, false);
        require(boss.bossAttack == NormalEnemy.BossAttack.WING_SALVO && hostileShots(run) > beforeSignature,
            "The original phase signature resumes only after the new attack fully ends");
    }

    private static void bossDeathCleanupAndVictory() {
        NormalLevelController run = withBoss();
        run.bossEggs.add(new BossEggProjectile(800f, 500f, 0f, 0f));
        run.bossHatchlings.add(new BossHatchling(700f, 400f));
        run.boss().hp = 0f;
        advance(run, .01f);
        require(run.state == NormalLevelController.State.COMPLETE, "Boss death completes Normal Level 1 immediately");
        require(run.bossEggs.isEmpty() && run.bossHatchlings.isEmpty(), "Boss death clears all special eggs and hatchlings");
    }

    private static void staticContracts() {
        require(BossHatchling.MAX_HP == 12f, "Hatchling HP is exactly 50% of Scout's 24 HP");
        require(BossHatchling.SPEED == 242f, "Hatchling speed is approximately 115% of Scout's 210 movement speed");
        require(BossHatchling.CHASE_DURATION == 3f && BossHatchling.EXPLOSION_RADIUS == 110f
                && BossHatchling.TEMPORARY_HEART_DURATION == 3f,
            "Hatchling pursuit, explosion radius, and temporary-heart duration stay centralized");
        require(BossEggProjectile.FLIGHT_DURATION == 1.5f && BossEggProjectile.CRACK_DURATION == .25f,
            "Egg travel and crack timings match the prototype specification");
        require(NormalBossTargetLockAttack.TRACK_DURATION == 2f
                && NormalBossTargetLockAttack.SHOT_COUNT == 15
                && NormalBossTargetLockAttack.SHOT_INTERVAL == .06f,
            "Threshold target-lock timing and rapid fifteen-shot sequence stay centralized");
    }

    private static NormalLevelController withBoss() {
        return withBoss(NormalCharacter.DEFAULT);
    }

    private static NormalLevelController withBoss(NormalCharacter character) {
        NormalLevelController run = new NormalLevelController(NormalLevelDefinition.level1(), character);
        NormalEnemy boss = new NormalEnemy(new NormalWave.Spawn(0f, NormalLevelController.WIDTH / 2f, 0f,
            NormalEnemy.Kind.BOSS, NormalEnemy.Path.HOLD), run.level.bossHealth);
        boss.age = (boss.entryY - 705f) / 125f + .01f;
        boss.update(0f);
        boss.bossAttackTimer = 999f;
        run.enemies.add(boss);
        return run;
    }

    private static void advance(NormalLevelController run, float seconds) {
        int steps = Math.max(1, (int)Math.ceil(seconds * 120f));
        float dt = seconds / steps;
        for (int i = 0; i < steps; i++) run.update(dt, 0f, 0f, false, false);
    }

    private static float angle(BossEggProjectile egg) { return (float)Math.atan2(egg.vy, egg.vx); }
    private static int hostileShots(NormalLevelController run) {
        return (int)run.projectiles.stream().filter(projectile -> projectile.hostile).count();
    }
    private static float distance(float ax, float ay, float bx, float by) {
        float dx = ax - bx, dy = ay - by;
        return (float)Math.sqrt(dx * dx + dy * dy);
    }
    private static void near(float actual, float expected, float epsilon, String message) {
        require(Math.abs(actual - expected) <= epsilon, message + ": " + actual + " vs " + expected);
    }
    private static void require(boolean condition, String message) {
        checks++;
        if (!condition) throw new AssertionError(message);
    }
}
