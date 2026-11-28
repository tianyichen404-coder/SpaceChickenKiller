package com.spacechickenkiller.game;

/** IRON BEAK's hatchable egg, shared by Normal and Roguelike but separate from ordinary hostile shots. */
final class BossEggProjectile {
    static final float FLIGHT_DURATION = 1.5f;
    static final float CRACK_DURATION = .25f;
    static final float RADIUS = 12f;

    final float vx, vy;
    float x, y, age, crackAge;
    boolean cracking;

    BossEggProjectile(float x, float y, float vx, float vy) {
        this.x = x;
        this.y = y;
        this.vx = vx;
        this.vy = vy;
    }

    void update(float dt) {
        if (cracking) {
            crackAge += dt;
            return;
        }
        x += vx * dt;
        y += vy * dt;
        age += dt;
        if (age >= FLIGHT_DURATION) cracking = true;
    }

    boolean outsideWorld() {
        return outsideWorld(NormalLevelController.WIDTH, NormalLevelController.HEIGHT);
    }

    boolean outsideWorld(float width, float height) {
        return x + RADIUS < 0f || x - RADIUS > width
            || y + RADIUS < 0f || y - RADIUS > height;
    }

    boolean readyToHatch() { return cracking && crackAge >= CRACK_DURATION; }
}
