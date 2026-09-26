package com.spacechickenkiller.game;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/** Graphics-free, deterministic Normal simulation. It never reads RogueRun or PlayerProgress. */
public final class NormalLevelController {
    public static final float WIDTH = 1600, HEIGHT = 900, PLAYER_SIZE = 80, PLAYER_RADIUS = 18;
    public static final float MOVE_SPEED = 430, ABILITY_INTERVAL = 18;
    public enum State { PLAYING, PAUSED, COMPLETE, LOST }
    public final NormalLevelDefinition level;
    public final List<NormalEnemy> enemies = new ArrayList<>();
    public final List<NormalProjectile> projectiles = new ArrayList<>();
    public final List<Heart> hearts = new ArrayList<>();
    public final List<Effect> effects = new ArrayList<>();
    public State state = State.PLAYING;
    public float x = WIDTH / 2, y = 145, elapsed, invulnerable, abilityCooldown;
    public int hp = 5, kills, escaped, spawned;
    public final int maxHp = 5;
    private int waveIndex = -1, nextSpawn, ringsLeft;
    private float waveTime, waveDelay = 2.2f, fireCooldown, ringTimer, castX, castY;
    private boolean abilityHeld, bossSpawned;

    public NormalLevelController(NormalLevelDefinition level) { this.level = level; }

    /** No aim coordinates exist in this API. The normal weapon is always automatic and forward. */
    public void update(float dt, float moveX, float moveY, boolean ability) {
        if (state != State.PLAYING || !Float.isFinite(dt) || dt <= 0) return;
        if (ability && !abilityHeld && abilityCooldown <= 0) {
            abilityCooldown = ABILITY_INTERVAL; castX = x; castY = y;
            ringsLeft = 4; ringTimer = 0;
        }
        abilityHeld = ability;
        float length = (float)Math.sqrt(moveX * moveX + moveY * moveY);
        if (length > 1) { moveX /= length; moveY /= length; }
        // Small substeps prevent fast lasers tunnelling and retain time at ordinary low frame rates.
        float remaining = Math.min(dt, .25f);
        while (remaining > .00001f && state == State.PLAYING) {
            float step = Math.min(remaining, 1f / 120);
            tick(step, moveX, moveY); remaining -= step;
        }
    }

    private void tick(float dt, float mx, float my) {
        elapsed += dt;
        x = clamp(x + mx * MOVE_SPEED * dt, PLAYER_SIZE / 2, WIDTH - PLAYER_SIZE / 2);
        y = clamp(y + my * MOVE_SPEED * dt, PLAYER_SIZE / 2, HEIGHT - PLAYER_SIZE / 2);
        invulnerable = Math.max(0, invulnerable - dt);
        abilityCooldown = Math.max(0, abilityCooldown - dt);
        fireCooldown -= dt;
        if (fireCooldown <= 0) {
            shot(x - 10, y + 29, 0, 920, 8, false, false);
            shot(x + 10, y + 29, 0, 920, 8, false, false);
            fireCooldown += .18f;
        }
        updateAbility(dt);
        updateWaves(dt);
        for (NormalEnemy enemy : enemies) {
            enemy.update(dt);
            if (enemy.canShoot() && enemy.fireCooldown <= 0) fireEnemy(enemy);
        }
        updateProjectiles(dt);
        removeEnemies();
        // Boss death resolves immediately. Combat cannot damage the player after LEVEL COMPLETE.
        if (state != State.PLAYING) return;
        for (NormalEnemy enemy : enemies) {
            if (overlap(x, y, PLAYER_RADIUS, enemy.x, enemy.y, enemy.radius)) hurtPlayer();
        }
        updateHearts(dt);
        for (Iterator<Effect> it = effects.iterator(); it.hasNext();) {
            Effect effect = it.next(); effect.age += dt;
            if (effect.age > .5f) it.remove();
        }
    }

    private void updateWaves(float dt) {
        if (bossSpawned) return;
        if (waveIndex >= 0 && nextSpawn < level.waves.get(waveIndex).spawns.size()) {
            waveTime += dt;
            List<NormalWave.Spawn> entries = level.waves.get(waveIndex).spawns;
            while (nextSpawn < entries.size() && entries.get(nextSpawn).time <= waveTime) spawn(entries.get(nextSpawn++));
            return;
        }
        if (!enemies.isEmpty()) return;
        waveDelay -= dt;
        if (waveDelay > 0) return;
        // Clear leftovers between authored encounters, preventing invisible carry-over hits.
        projectiles.removeIf(p -> p.hostile);
        waveDelay = 1.8f;
        if (waveIndex + 1 == level.waves.size()) {
            bossSpawned = true;
            spawn(new NormalWave.Spawn(0, WIDTH / 2, 0, NormalEnemy.Kind.BOSS, NormalEnemy.Path.HOLD));
        } else {
            waveIndex++; nextSpawn = 0; waveTime = 0;
            List<NormalWave.Spawn> entries = level.waves.get(waveIndex).spawns;
            while (nextSpawn < entries.size() && entries.get(nextSpawn).time <= 0) spawn(entries.get(nextSpawn++));
        }
    }

    private void spawn(NormalWave.Spawn entry) { enemies.add(new NormalEnemy(entry, level.bossHealth)); spawned++; }

    private void updateAbility(float dt) {
        if (ringsLeft == 0) return;
        ringTimer -= dt;
        if (ringTimer > 0) return;
        float offset = (4 - ringsLeft) * .05236f;
        for (int i = 0; i < 64; i++) {
            float angle = offset + i * (float)Math.PI * 2 / 64;
            shot(castX, castY, (float)Math.cos(angle) * 880, (float)Math.sin(angle) * 880, 12, false, true);
        }
        ringsLeft--; ringTimer += .12f;
    }

    private void fireEnemy(NormalEnemy enemy) {
        if (enemy.kind == NormalEnemy.Kind.SCOUT) {
            shot(enemy.x, enemy.y - enemy.radius, 0, -260, 1, true, false);
            enemy.fireCooldown = 1.8f;
        } else if (enemy.kind == NormalEnemy.Kind.GUNNER) {
            fan(enemy.x, enemy.y - 28, aimDown(enemy.x, enemy.y), 3, .16f, 265);
            enemy.fireCooldown = 1.7f;
        } else if (enemy.kind == NormalEnemy.Kind.TANK) {
            fan(enemy.x, enemy.y - 36, -(float)Math.PI / 2, 5, .22f, 225);
            enemy.fireCooldown = 1.65f;
        } else if (bossPattern(enemy) == 0) {
            fan(enemy.x, enemy.y - 60, -(float)Math.PI / 2 + (float)Math.sin(enemy.age) * .28f, 7, .18f, 245);
            enemy.fireCooldown = 1.05f;
        } else {
            for (int port = -1; port <= 1; port += 2) {
                float px = enemy.x + port * 66;
                fan(px, enemy.y - 40, aimDown(px, enemy.y - 40), 3, .09f, 330);
            }
            enemy.fireCooldown = .65f;
        }
        enemy.volleys++;
    }

    public int bossPattern(NormalEnemy enemy) { return ((int)(Math.max(0, enemy.age - (enemy.entryY - 705) / 125) / 5)) % 2; }
    private float aimDown(float fromX, float fromY) {
        // Gunner/Boss aim within the forward hemisphere, even if a pilot flies above them.
        return -(float)Math.PI / 2 + clamp((float)Math.atan2(x - fromX, Math.max(100, fromY - y)), -1.05f, 1.05f);
    }
    private void fan(float px, float py, float angle, int count, float spread, float speed) {
        for (int i = 0; i < count; i++) {
            float a = angle + (i - (count - 1) / 2f) * spread;
            shot(px, py, (float)Math.cos(a) * speed, (float)Math.sin(a) * speed, 1, true, false);
        }
    }
    private void shot(float px, float py, float vx, float vy, float damage, boolean hostile, boolean ability) {
        projectiles.add(new NormalProjectile(px, py, vx, vy, damage, hostile, ability));
    }

    private void updateProjectiles(float dt) {
        for (Iterator<NormalProjectile> it = projectiles.iterator(); it.hasNext();) {
            NormalProjectile p = it.next(); p.update(dt);
            if (p.hostile) {
                if (overlap(p.x, p.y, p.radius, x, y, PLAYER_RADIUS)) { hurtPlayer(); p.life = 0; }
            } else {
                for (NormalEnemy enemy : enemies) {
                    if (enemy.hp <= 0 || enemy.y - enemy.radius > HEIGHT) continue;
                    if (overlap(p.x, p.y, p.radius, enemy.x, enemy.y, enemy.radius)) {
                        enemy.hp -= p.damage; enemy.hitFlash = .09f; p.life = 0; break;
                    }
                }
            }
            if (p.expired()) it.remove();
        }
    }

    private void removeEnemies() {
        boolean bossDefeated = false;
        for (Iterator<NormalEnemy> it = enemies.iterator(); it.hasNext();) {
            NormalEnemy enemy = it.next();
            if (enemy.hp <= 0) {
                kills++; effects.add(new Effect(enemy.x, enemy.y, enemy.radius));
                if (enemy.kind == NormalEnemy.Kind.TANK) hearts.add(new Heart(enemy.x, enemy.y));
                if (enemy.kind == NormalEnemy.Kind.BOSS) bossDefeated = true;
                it.remove();
            } else if (enemy.escaped()) { escaped++; it.remove(); }
        }
        if (bossDefeated) { state = State.COMPLETE; projectiles.clear(); }
    }

    private void hurtPlayer() {
        if (invulnerable > 0 || state != State.PLAYING) return;
        hp--; invulnerable = 1.2f;
        if (hp <= 0) state = State.LOST;
    }
    private void updateHearts(float dt) {
        for (Iterator<Heart> it = hearts.iterator(); it.hasNext();) {
            Heart heart = it.next(); heart.y -= 65 * dt; heart.age += dt;
            if (overlap(x, y, PLAYER_RADIUS, heart.x, heart.y, 24)) {
                hp = Math.min(maxHp, hp + 1);
                it.remove(); // v0.3.1 rule: full-health pickups are still consumed.
            } else if (heart.y < -45) it.remove();
        }
    }

    public void togglePause() {
        if (state == State.PLAYING) state = State.PAUSED;
        else if (state == State.PAUSED) state = State.PLAYING;
        abilityHeld = false;
    }
    public int waveNumber() { return waveIndex + 1; }
    public boolean isBossEncounter() { return bossSpawned; }
    public NormalEnemy boss() { for (NormalEnemy e : enemies) if (e.kind == NormalEnemy.Kind.BOSS) return e; return null; }
    public String encounterName() { return bossSpawned ? level.bossName : waveIndex < 0 ? "GET READY" : level.waves.get(waveIndex).name; }
    public String nextEncounter() { return waveIndex + 1 < level.waves.size() ? "WAVE " + (waveIndex + 2) : "BOSS INCOMING"; }
    public boolean betweenWaves() { return !bossSpawned && enemies.isEmpty() && (waveIndex < 0 || nextSpawn == level.waves.get(waveIndex).spawns.size()); }
    private static boolean overlap(float ax, float ay, float ar, float bx, float by, float br) {
        float dx = ax - bx, dy = ay - by; return dx * dx + dy * dy <= (ar + br) * (ar + br);
    }
    static float clamp(float n, float min, float max) { return Math.max(min, Math.min(max, n)); }
    public static final class Heart {
        public final float x;
        public float y, age;
        Heart(float x, float y) { this.x = x; this.y = y; }
    }
    public static final class Effect {
        public final float x, y, radius;
        public float age;
        Effect(float x, float y, float radius) { this.x = x; this.y = y; this.radius = radius; }
    }
}
