package com.spacechickenkiller.game;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import static com.spacechickenkiller.game.NormalEnemy.Kind.*;
import static com.spacechickenkiller.game.NormalEnemy.Path.*;

/** Level content lives here, separate from simulation and rendering. Only Level 1 exists. */
public final class NormalLevelDefinition {
    public final String title, background, bossName;
    public final List<NormalWave> waves;
    public final int bossHealth;

    public NormalLevelDefinition(String title, String background, String bossName, int bossHealth, NormalWave... waves) {
        if (waves.length == 0 || bossHealth <= 0) throw new IllegalArgumentException("Incomplete level");
        this.title = title; this.background = background; this.bossName = bossName; this.bossHealth = bossHealth;
        this.waves = Collections.unmodifiableList(Arrays.asList(waves.clone()));
    }

    public static NormalLevelDefinition level1() {
        return new NormalLevelDefinition("LEVEL 1  /  FIRST CONTACT", "art/v0.3.0/expedition-nebula.jpg",
            "IRON BEAK", 1100,
            new NormalWave("SCOUT PATROL",
                s(0, 520, 0, SCOUT, STRAIGHT), s(.35f, 800, 0, SCOUT, STRAIGHT), s(.7f, 1080, 0, SCOUT, STRAIGHT)),
            new NormalWave("V FORMATION",
                s(0, 800, 0, SCOUT, STRAIGHT), s(0, 630, 85, SCOUT, STRAIGHT), s(0, 970, 85, SCOUT, STRAIGHT),
                s(0, 460, 170, SCOUT, STRAIGHT), s(0, 1140, 170, SCOUT, STRAIGHT)),
            new NormalWave("CROSSFIRE",
                s(0, 460, 0, GUNNER, HOLD), s(0, 1140, 0, GUNNER, HOLD),
                s(1.5f, 300, 0, SCOUT, DIAGONAL_RIGHT), s(1.5f, 1300, 0, SCOUT, DIAGONAL_LEFT), s(2.4f, 800, 0, SCOUT, SWEEP)),
            new NormalWave("ARMORED ESCORT",
                s(0, 800, 0, TANK, HOLD), s(.4f, 560, 0, SCOUT, STRAIGHT), s(.4f, 1040, 0, SCOUT, STRAIGHT),
                s(2.5f, 380, 0, SCOUT, DIAGONAL_RIGHT), s(2.5f, 1220, 0, SCOUT, DIAGONAL_LEFT)),
            new NormalWave("LAST DEFENSE",
                s(0, 800, 0, TANK, HOLD), s(.5f, 430, 0, GUNNER, HOLD), s(.5f, 1170, 0, GUNNER, HOLD),
                s(1.4f, 280, 0, SCOUT, SWEEP), s(1.4f, 1320, 0, SCOUT, SWEEP),
                s(3.1f, 540, 0, SCOUT, DIAGONAL_RIGHT), s(3.1f, 1060, 0, SCOUT, DIAGONAL_LEFT)));
    }

    private static NormalWave.Spawn s(float t, float x, float offset, NormalEnemy.Kind kind, NormalEnemy.Path path) {
        return new NormalWave.Spawn(t, x, offset, kind, path);
    }
}
