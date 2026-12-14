package com.spacechickenkiller.game;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import static com.spacechickenkiller.game.NormalEnemy.Kind.*;
import static com.spacechickenkiller.game.NormalEnemy.Path.*;

/** Level content lives here, separate from simulation and rendering. Campaign sectors and custom test scenarios share this format. */
public final class NormalLevelDefinition {
    public final String title, background, bossName;
    public final List<NormalWave> waves;
    public final int bossHealth;
    final int sector;
    /** Always present for Normal levels; visuals may be themed later without changing breach logic. */
    public final NormalDefenseLineVisual defenseLineVisual;

    public NormalLevelDefinition(String title, String background, String bossName, int bossHealth, NormalWave... waves) {
        this(title, background, bossName, bossHealth, NormalDefenseLineVisual.DEFAULT, waves);
    }
    public NormalLevelDefinition(String title, String background, String bossName, int bossHealth,
                                 NormalDefenseLineVisual defenseLineVisual, NormalWave... waves) {
        this(0, title, background, bossName, bossHealth, defenseLineVisual, waves);
    }
    NormalLevelDefinition(int sector, String title, String background, String bossName, int bossHealth,
                          NormalDefenseLineVisual defenseLineVisual, NormalWave... waves) {
        this.sector = sector;
        if (waves.length == 0 || bossHealth <= 0) throw new IllegalArgumentException("Incomplete level");
        this.title = title; this.background = background; this.bossName = bossName; this.bossHealth = bossHealth;
        this.defenseLineVisual = defenseLineVisual == null ? NormalDefenseLineVisual.DEFAULT : defenseLineVisual;
        this.waves = Collections.unmodifiableList(Arrays.asList(waves.clone()));
    }

    public static NormalLevelDefinition level1() {
        return new NormalLevelDefinition(1, "LEVEL 1  /  FIRST CONTACT", "art/v0.3.0/expedition-nebula.jpg",
            "IRON BEAK", 1100, NormalDefenseLineVisual.DEFAULT,
            new NormalWave("SCOUT PATROL",
                assault(0, 520, 0, SCOUT, 690), assault(.35f, 800, 0, SCOUT, 720), assault(.7f, 1080, 0, SCOUT, 690)),
            new NormalWave("V FORMATION",
                assault(0, 800, 0, SCOUT, 690), assault(0, 630, 85, SCOUT, 735), assault(0, 970, 85, SCOUT, 735),
                assault(0, 460, 170, SCOUT, 780), assault(0, 1140, 170, SCOUT, 780)),
            new NormalWave("CROSSFIRE",
                assault(0, 460, 0, GUNNER, 460, 680, 145, 7.5f, 60, 55, .70f, NormalEnemy.AssaultMotion.STRAFE),
                assault(0, 1140, 0, GUNNER, 1140, 680, 145, 7.5f, 60, 55, .70f, NormalEnemy.AssaultMotion.STRAFE),
                assault(1.5f, 300, 0, SCOUT, 430, 630, 150, 5.5f, 75, 90, .90f, NormalEnemy.AssaultMotion.STRAFE),
                assault(1.5f, 1300, 0, SCOUT, 1170, 630, 150, 5.5f, 75, 90, .90f, NormalEnemy.AssaultMotion.STRAFE),
                assault(2.4f, 800, 0, SCOUT, 800, 595, 150, 5.5f, 75, 145, 1.20f, NormalEnemy.AssaultMotion.SWEEP)),
            new NormalWave("ARMORED ESCORT",
                assault(0, 800, 0, TANK, 800, 710, 125, 9.5f, 50, 70, .55f, NormalEnemy.AssaultMotion.STRAFE),
                assault(.4f, 560, 0, SCOUT, 560, 645, 150, 6, 75, 55, .80f, NormalEnemy.AssaultMotion.STRAFE),
                assault(.4f, 1040, 0, SCOUT, 1040, 645, 150, 6, 75, 55, .80f, NormalEnemy.AssaultMotion.STRAFE),
                assault(2.5f, 380, 85, SCOUT, 410, 585, 150, 6, 75, 80, .85f, NormalEnemy.AssaultMotion.STRAFE),
                assault(2.5f, 1220, 85, SCOUT, 1190, 585, 150, 6, 75, 80, .85f, NormalEnemy.AssaultMotion.STRAFE)),
            new NormalWave("LAST DEFENSE",
                assault(0, 800, 0, TANK, 800, 730, 125, 9, 50, 70, .55f, NormalEnemy.AssaultMotion.STRAFE),
                assault(.5f, 430, 0, GUNNER, 430, 680, 145, 7.5f, 60, 55, .70f, NormalEnemy.AssaultMotion.STRAFE),
                assault(.5f, 1170, 0, GUNNER, 1170, 680, 145, 7.5f, 60, 55, .70f, NormalEnemy.AssaultMotion.STRAFE),
                assault(1.4f, 280, 0, SCOUT, 310, 620, 150, 5.5f, 75, 105, 1.15f, NormalEnemy.AssaultMotion.SWEEP),
                assault(1.4f, 540, 0, SCOUT, 570, 575, 150, 5.5f, 75, 80, .90f, NormalEnemy.AssaultMotion.STRAFE),
                assault(1.4f, 1060, 0, SCOUT, 1030, 575, 150, 5.5f, 75, 80, .90f, NormalEnemy.AssaultMotion.STRAFE),
                assault(1.4f, 1320, 0, SCOUT, 1290, 620, 150, 5.5f, 75, 105, 1.15f, NormalEnemy.AssaultMotion.SWEEP)));
    }

    private static NormalWave.Spawn assault(float t, float x, float offset, NormalEnemy.Kind kind, float combatY) {
        return new NormalWave.Spawn(t, x, offset, kind, ASSAULT, combatY);
    }
    private static NormalWave.Spawn assault(float t, float x, float offset, NormalEnemy.Kind kind, float combatX, float combatY,
                                            float entrySpeed, float holdDuration, float advanceSpeed,
                                            float horizontalAmplitude, float horizontalFrequency, NormalEnemy.AssaultMotion motion) {
        return new NormalWave.Spawn(t, x, offset, kind, ASSAULT, combatX, combatY, entrySpeed, holdDuration, advanceSpeed,
            horizontalAmplitude, horizontalFrequency, motion);
    }
}
