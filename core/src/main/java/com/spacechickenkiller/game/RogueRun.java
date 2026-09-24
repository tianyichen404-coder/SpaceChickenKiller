package com.spacechickenkiller.game;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import java.util.Set;

/** Deterministic, rendering-independent rules for one expedition. Nothing is persisted. */
public final class RogueRun {
    public static final float ARENA_W = 3000, ARENA_H = 2200, BOSS_TIME = 300;
    public enum State { PLAYING, UPGRADE, PAUSED, WON, LOST }
    public enum Kind { CHASER, SHOOTER, TANK, BOSS }
    public enum Upgrade {
        DAMAGE("Hotshot", "+25% projectile damage", 6),
        RAPID("Rapid fire", "Fire 15% faster", 5),
        SPREAD("Split volley", "+2 projectiles per volley", 2),
        PIERCE("Armor piercer", "Hit one additional enemy", 3),
        SPEED("Ion engines", "+12% movement speed", 4),
        HULL("Reinforced hull", "+1 maximum heart; heal 1", 3),
        MAGNET("Tractor beam", "+70 pickup range", 4),
        ABILITY("Barrage reactor", "Reduce barrage cooldown by 15%", 4),
        REPAIR("Field repair", "Restore 2 hearts", Integer.MAX_VALUE);
        public final String title, description;
        final int limit;
        Upgrade(String title, String description, int limit) {
            this.title = title; this.description = description; this.limit = limit;
        }
    }
    static final class Enemy {
        final int id;
        final Kind kind;
        float x, y, hp, maxHp, radius, speed, fire = 2, warning = 1.2f;
        Enemy(int id, Kind kind, float x, float y, float hp, float radius, float speed) {
            this.id = id; this.kind = kind; this.x = x; this.y = y;
            this.hp = this.maxHp = hp; this.radius = radius; this.speed = speed;
        }
    }
    static final class Shot {
        float x, y, vx, vy, life = 1.8f, damage;
        int hitsLeft;
        final boolean hostile;
        final Set<Integer> hitIds = new HashSet<>();
        Shot(float x, float y, float angle, float speed, float damage, int hits, boolean hostile) {
            this.x = x; this.y = y; this.vx = (float)Math.cos(angle) * speed;
            this.vy = (float)Math.sin(angle) * speed; this.damage = damage;
            this.hitsLeft = hits; this.hostile = hostile;
            if (hostile) life = 7;
        }
    }
    static final class Pickup {
        float x, y, age;
        final int value;
        final boolean heart;
        Pickup(float x, float y, int value, boolean heart) {
            this.x = x; this.y = y; this.value = value; this.heart = heart;
        }
    }
    static final class Effect {
        final float x, y;
        final int damage;
        final boolean hurt;
        float life = .45f;
        Effect(float x, float y, int damage, boolean hurt) {
            this.x = x; this.y = y; this.damage = damage; this.hurt = hurt;
        }
    }
    final List<Enemy> enemies = new ArrayList<>();
    final List<Shot> shots = new ArrayList<>();
    final List<Pickup> pickups = new ArrayList<>();
    final List<Effect> effects = new ArrayList<>();
    final List<Upgrade> choices = new ArrayList<>();
    private final Random random;
    private final int[] ranks = new int[Upgrade.values().length];
    private int nextId;
    State state = State.PLAYING;
    float x = ARENA_W / 2, y = ARENA_H / 2, angle = (float)Math.PI / 2;
    float elapsed, invulnerable, fireCooldown, abilityCooldown, spawnCooldown = 1.5f;
    int hp = 5, maxHp = 5, kills, level = 1, xp;
    boolean bossSpawned;
    private boolean abilityHeld;

    public RogueRun(long seed) { random = new Random(seed); }
    public int rank(Upgrade upgrade) { return ranks[upgrade.ordinal()]; }
    public int xpNeeded() { return 10 + (level - 1) * 6; }
    public float damage() { return 12 * (1 + .25f * rank(Upgrade.DAMAGE)); }
    public float fireInterval() { return .25f * (float)Math.pow(.85, rank(Upgrade.RAPID)); }
    public float abilityInterval() { return 18 * (float)Math.pow(.85, rank(Upgrade.ABILITY)); }
    public int sector() { return Math.min(5, 1 + (int)(elapsed / 60)); }
    public void togglePause() {
        if (state == State.PLAYING) state = State.PAUSED;
        else if (state == State.PAUSED) state = State.PLAYING;
    }
    public void pause() { if (state == State.PLAYING) state = State.PAUSED; }

    /** The screen supplies a fixed 1/120 second step. Non-playing states freeze all simulation. */
    public void update(float dt, float moveX, float moveY, boolean shoot, boolean ability) {
        if (state != State.PLAYING || dt <= 0 || !Float.isFinite(dt)) return;
        dt = Math.min(dt, 1f / 30);
        elapsed += dt;
        invulnerable = Math.max(0, invulnerable - dt);
        fireCooldown -= dt;
        abilityCooldown = Math.max(0, abilityCooldown - dt);
        float len = (float)Math.sqrt(moveX * moveX + moveY * moveY);
        float speed = 330 * (1 + .12f * rank(Upgrade.SPEED));
        if (len > 0) { x += moveX / len * speed * dt; y += moveY / len * speed * dt; }
        x = clamp(x, 28, ARENA_W - 28); y = clamp(y, 28, ARENA_H - 28);
        if (shoot && fireCooldown <= 0) {
            int count = 1 + 2 * rank(Upgrade.SPREAD);
            for (int i = 0; i < count; i++) addShot(angle + (i - (count - 1) / 2f) * .13f, false, x, y, 940, damage(), 1 + rank(Upgrade.PIERCE));
            fireCooldown = fireInterval();
        }
        if (ability && !abilityHeld && abilityCooldown <= 0) {
            for (int i = 0; i < 36; i++) addShot(i * (float)Math.PI / 18, false, x, y, 760, damage() * 2, 3 + rank(Upgrade.PIERCE));
            abilityCooldown = abilityInterval();
        }
        abilityHeld = ability;
        if (!bossSpawned && elapsed >= BOSS_TIME) { bossSpawned = true; spawn(Kind.BOSS); }
        spawnCooldown -= dt;
        if (spawnCooldown <= 0 && enemies.size() < 65) {
            int n = bossSpawned ? 1 : 1 + sector() / 2;
            for (int i = 0; i < n; i++) {
                int roll = random.nextInt(100);
                spawn(elapsed > 100 && roll < 18 ? Kind.TANK : elapsed > 35 && roll < 45 ? Kind.SHOOTER : Kind.CHASER);
            }
            spawnCooldown = bossSpawned ? 3f : Math.max(.75f, 1.8f - elapsed / 300);
        }
        for (Enemy e : enemies) {
            e.warning -= dt;
            if (e.warning > 0 || e.hp <= 0) continue;
            float dx = x - e.x, dy = y - e.y, distance = (float)Math.sqrt(dx * dx + dy * dy);
            float approach = (e.kind == Kind.SHOOTER || e.kind == Kind.BOSS) ? (distance > 460 ? 1 : distance < 320 ? -1 : 0) : 1;
            if (distance > 0) { e.x += dx / distance * e.speed * approach * dt; e.y += dy / distance * e.speed * approach * dt; }
            e.x = clamp(e.x, e.radius, ARENA_W - e.radius); e.y = clamp(e.y, e.radius, ARENA_H - e.radius);
            if (distance < e.radius + 20) hurt();
            e.fire -= dt;
            if ((e.kind == Kind.SHOOTER || e.kind == Kind.BOSS) && e.fire <= 0) {
                float a = (float)Math.atan2(dy, dx);
                if (e.kind == Kind.BOSS) {
                    int count = e.hp < e.maxHp * .5f ? 18 : 12;
                    for (int i = 0; i < count; i++) addShot(a + i * (float)Math.PI * 2 / count, true, e.x, e.y, 220, 1, 1);
                    for (int i = -1; i <= 1; i++) addShot(a + i * .18f, true, e.x, e.y, 330, 1, 1);
                    e.fire = e.hp < e.maxHp * .5f ? 1.5f : 2.2f;
                } else { addShot(a, true, e.x, e.y, 280, 1, 1); e.fire = 2.5f; }
            }
        }
        for (Iterator<Shot> it = shots.iterator(); it.hasNext();) {
            Shot s = it.next(); float oldX = s.x, oldY = s.y;
            s.x += s.vx * dt; s.y += s.vy * dt; s.life -= dt;
            if (s.hostile) {
                if (segmentHits(oldX, oldY, s.x, s.y, x, y, 25)) { hurt(); s.life = 0; }
            } else {
                for (Enemy e : enemies) {
                    if (e.warning > 0 || e.hp <= 0 || s.hitIds.contains(e.id)) continue;
                    if (segmentHits(oldX, oldY, s.x, s.y, e.x, e.y, e.radius + 4)) {
                        e.hp -= s.damage; s.hitIds.add(e.id);
                        effect(e.x, e.y, (int)s.damage, false);
                        if (--s.hitsLeft <= 0) { s.life = 0; break; }
                    }
                }
            }
            if (s.life <= 0 || s.x < -100 || s.y < -100 || s.x > ARENA_W + 100 || s.y > ARENA_H + 100) it.remove();
        }
        // Defeat takes priority over a simultaneous boss kill or heart pickup.
        if (hp <= 0) { state = State.LOST; return; }
        boolean bossKilled = false;
        for (Iterator<Enemy> it = enemies.iterator(); it.hasNext();) {
            Enemy e = it.next();
            if (e.hp > 0) continue;
            kills++;
            if (e.kind == Kind.BOSS) bossKilled = true;
            if (pickups.size() < 250) pickups.add(new Pickup(e.x, e.y, e.kind == Kind.TANK ? 9 : e.kind == Kind.SHOOTER ? 6 : 4, false));
            if (random.nextFloat() < .07f && pickups.size() < 250) pickups.add(new Pickup(e.x + 15, e.y, 1, true));
            it.remove();
        }
        for (Iterator<Pickup> it = pickups.iterator(); it.hasNext();) {
            Pickup p = it.next(); p.age += dt;
            float dx = x - p.x, dy = y - p.y, distance = (float)Math.sqrt(dx * dx + dy * dy);
            if (distance < 105 + rank(Upgrade.MAGNET) * 70 && distance > 0) {
                float travel = Math.min(distance, 540 * dt); p.x += dx / distance * travel; p.y += dy / distance * travel;
            }
            if (distance < 30 && (!p.heart || hp < maxHp)) {
                if (p.heart) hp = Math.min(maxHp, hp + 1); else xp += p.value;
                it.remove();
            } else if (p.age > 90) it.remove();
        }
        for (Iterator<Effect> it = effects.iterator(); it.hasNext();) { Effect e = it.next(); e.life -= dt; if (e.life <= 0) it.remove(); }
        if (hp <= 0) state = State.LOST;
        else if (bossKilled) state = State.WON;
        else checkLevelUp();
    }
    void checkLevelUp() {
        if (xp < xpNeeded()) return;
        xp -= xpNeeded(); level++;
        List<Upgrade> pool = new ArrayList<>();
        for (Upgrade u : Upgrade.values()) if (rank(u) < u.limit && (u != Upgrade.REPAIR || hp < maxHp)) pool.add(u);
        // At extreme levels all permanent upgrades can be exhausted; emergency repair remains valid.
        if (pool.isEmpty()) pool.add(Upgrade.REPAIR);
        Collections.shuffle(pool, random); choices.clear();
        choices.addAll(pool.subList(0, Math.min(3, pool.size()))); state = State.UPGRADE;
    }
    public void choose(int index) {
        if (state != State.UPGRADE || index < 0 || index >= choices.size()) return;
        Upgrade u = choices.get(index); ranks[u.ordinal()]++;
        if (u == Upgrade.HULL) { maxHp++; hp = Math.min(maxHp, hp + 1); }
        if (u == Upgrade.REPAIR) hp = Math.min(maxHp, hp + 2);
        if (u == Upgrade.ABILITY) abilityCooldown = Math.min(abilityCooldown, abilityInterval());
        choices.clear(); state = State.PLAYING; checkLevelUp();
    }
    void hurt() {
        if (invulnerable > 0 || hp <= 0) return;
        hp--; invulnerable = 1.3f; effect(x, y, 1, true);
    }
    private void effect(float x, float y, int damage, boolean hurt) {
        if (effects.size() < 90) effects.add(new Effect(x, y, damage, hurt));
    }
    private void addShot(float angle, boolean hostile, float x, float y, float speed, float damage, int hits) {
        if (shots.size() < 700) shots.add(new Shot(x, y, angle, speed, damage, hits, hostile));
    }
    private void spawn(Kind kind) {
        float a = random.nextFloat() * (float)Math.PI * 2;
        float sx = clamp(x + (float)Math.cos(a) * 900, 80, ARENA_W - 80);
        float sy = clamp(y + (float)Math.sin(a) * 900, 80, ARENA_H - 80);
        if (Math.hypot(sx - x, sy - y) < 500) { sx = x < ARENA_W / 2 ? ARENA_W - 100 : 100; sy = y < ARENA_H / 2 ? ARENA_H - 100 : 100; }
        float scaling = 1 + elapsed / 400;
        Enemy e;
        switch (kind) {
            case SHOOTER: e = new Enemy(++nextId, kind, sx, sy, 32 * scaling, 23, 105); break;
            case TANK: e = new Enemy(++nextId, kind, sx, sy, 110 * scaling, 38, 72); break;
            case BOSS: e = new Enemy(++nextId, kind, sx, sy, 2400, 80, 85); e.warning = 3; break;
            default: e = new Enemy(++nextId, kind, sx, sy, 22 * scaling, 20, 120 + elapsed / 8);
        }
        enemies.add(e);
    }
    static boolean segmentHits(float ax, float ay, float bx, float by, float cx, float cy, float r) {
        float dx = bx - ax, dy = by - ay, length2 = dx * dx + dy * dy;
        float t = length2 == 0 ? 0 : clamp(((cx - ax) * dx + (cy - ay) * dy) / length2, 0, 1);
        float ex = ax + t * dx - cx, ey = ay + t * dy - cy;
        return ex * ex + ey * ey <= r * r;
    }
    static float clamp(float n, float low, float high) { return Math.max(low, Math.min(high, n)); }
}
