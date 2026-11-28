package com.spacechickenkiller.game;

/** A normal-level bullet; it has no upgrade, currency or RogueRun state. */
public final class NormalProjectile {
    public enum Type { NORMAL_BULLET, CRIMSON_ROCKET, CRIMSON_ABILITY_ROCKET }

    public float vx, vy;
    public final float radius, damage;
    public final boolean hostile, ability;
    public final Type type;
    /** Launch coordinates are retained for deterministic muzzle tests and presentation. */
    public final float launchX, launchY;
    public NormalRocketTarget target;
    public float smokeTimer;
    /** CRIMSON rockets use one heading for both physics and visual orientation. */
    public float headingRadians, speed, flightAge;
    public float x, y, life;

    NormalProjectile(float x, float y, float vx, float vy, float damage, boolean hostile, boolean ability) {
        this(x, y, vx, vy, damage, hostile, ability, Type.NORMAL_BULLET, null);
    }

    private NormalProjectile(float x, float y, float vx, float vy, float damage, boolean hostile, boolean ability,
                             Type type, NormalRocketTarget target) {
        this.x = launchX = x; this.y = launchY = y; this.vx = vx; this.vy = vy; this.damage = damage;
        this.hostile = hostile; this.ability = ability;
        this.type = type; this.target = target;
        headingRadians = (float)Math.atan2(vy, vx);
        speed = (float)Math.sqrt(vx * vx + vy * vy);
        radius = hostile ? 7 : crimsonRocket() ? 7 : ability ? 6 : 4;
        life = crimsonRocket() ? NormalLevelController.CRIMSON_ROCKET_LIFETIME : ability ? 1.65f : hostile ? 8 : 2;
    }

    static NormalProjectile crimsonRocket(float x, float y, NormalRocketTarget target) {
        return crimsonRocket(x, y, target, NormalLevelController.CRIMSON_ROCKET_DAMAGE);
    }

    static NormalProjectile crimsonRocket(float x, float y, NormalRocketTarget target, float damage) {
        NormalProjectile rocket = new NormalProjectile(x, y, 0, NormalLevelController.CRIMSON_ROCKET_INITIAL_SPEED,
            damage, false, false, Type.CRIMSON_ROCKET, target);
        rocket.headingRadians = (float)Math.PI / 2f;
        rocket.speed = NormalLevelController.CRIMSON_ROCKET_INITIAL_SPEED;
        return rocket;
    }

    static NormalProjectile crimsonAbilityRocket(float x, float y, NormalRocketTarget target) {
        NormalProjectile rocket = new NormalProjectile(x, y, 0, NormalLevelController.CRIMSON_ROCKET_INITIAL_SPEED,
            NormalLevelController.CRIMSON_MISSILE_STORM_DAMAGE, false, true, Type.CRIMSON_ABILITY_ROCKET, target);
        rocket.headingRadians = (float)Math.PI / 2f;
        rocket.speed = NormalLevelController.CRIMSON_ROCKET_INITIAL_SPEED;
        return rocket;
    }

    void update(float dt) { x += vx * dt; y += vy * dt; life -= dt; flightAge += dt; }
    boolean crimsonRocket() { return type == Type.CRIMSON_ROCKET || type == Type.CRIMSON_ABILITY_ROCKET; }
    boolean crimsonAbilityRocket() { return type == Type.CRIMSON_ABILITY_ROCKET; }
    /** Source rocket artwork is authored pointing up; ShapeRenderer zero rotation is also upright. */
    float renderRotationDegrees() { return (float)Math.toDegrees(headingRadians) - 90f; }
    boolean expired() { return life <= 0 || x < -40 || x > 1640 || y < -40 || y > 1030; }
}
