package com.spacechickenkiller.game;

import static com.spacechickenkiller.game.NormalEnemy.Kind.*;
import static com.spacechickenkiller.game.NormalEnemy.AssaultMotion.*;

/** One-based sector IDs are stable save keys; never derive them from translated titles. */
final class Campaign {
    static final int COUNT = 5;
    enum Difficulty {
        STORY("Slower threats, boosted firepower, two breach saves.", .72f, 1.65f, 2),
        STANDARD("Hold the line. One breach ends the mission.", 1f, 1f, 0),
        ACE("Faster attacks and advances. No breach saves.", 1.18f, 1f, 0);

        final String briefing;
        final float threatSpeed, power;
        final int saves;
        Difficulty(String briefing, float speed, float power, int saves) {
            this.briefing = briefing; threatSpeed = speed; this.power = power; this.saves = saves;
        }
        Difficulty next() { return values()[(ordinal() + 1) % values().length]; }
    }

    private static final NormalLevelDefinition[] LEVELS = {
        NormalLevelDefinition.level1(),
        sector(2, "EMBER BELT", "CINDER WING", 1160,
            wave("SPLIT ORBIT", s(0, 330, 680, 590), s(0, 1270, 920, 590),
                s(1, 640, 330, 720), s(1, 960, 1270, 720)),
            wave("SLINGSHOT", g(0, 800, 800), s(.6f, 260, 510, 610), s(.6f, 1340, 1090, 610),
                s(2, 850, 1300, 670), s(2, 750, 300, 670)),
            wave("BINARY STARS", g(0, 240, 550), g(0, 1360, 1050),
                s(2, 620, 800, 545), s(3, 980, 620, 645), s(4, 800, 980, 645)),
            wave("FIREBREAK", t(0, 430), s(0, 1050, 1300, 590), s(1, 1320, 1050, 650),
                g(4, 1200, 880), s(6, 750, 300, 535)),
            wave("FLARE TRAIN", g(0, 1100, 380), g(.8f, 500, 1220),
                s(2, 240, 580, 580), s(2, 1360, 1020, 580), t(6, 800))),
        sector(3, "GLASS TIDE", "PRISM TALON", 1240,
            wave("RIP CURRENT", s(0, 320, 1150, 630), s(.7f, 320, 890, 580),
                s(1.4f, 320, 630, 530), g(2, 1300, 380)),
            wave("UNDERTOW", g(0, 800, 800), s(1, 450, 230, 680), s(1, 1150, 1370, 680),
                s(3, 220, 560, 570), s(3, 1380, 1040, 570), s(5, 800, 800, 490)),
            wave("ICE SHELF", t(0, 1030), g(2, 280, 550), s(4, 760, 300, 600), s(5, 800, 1250, 560)),
            wave("REFRACTION", g(0, 450, 1150), g(1, 1150, 450), g(4, 800, 800),
                s(5, 300, 600, 530), s(5, 1300, 1000, 530)),
            wave("TWIN FLOES", t(0, 470), s(1, 1200, 900, 530), s(3, 830, 1260, 620),
                t(10, 1130), s(12, 900, 500, 540))),
        sector(4, "DUSK RELAY", "VOID CALLER", 1320,
            wave("DEAD SIGNAL", g(0, 300, 800), s(.5f, 1240, 520, 540), s(1, 1240, 1080, 600),
                g(4, 1250, 1250), s(5, 550, 270, 625)),
            wave("ECHO CHAMBER", s(0, 800, 270, 640), s(0, 800, 1330, 640),
                g(2, 620, 620), g(2, 980, 980), s(4, 220, 800, 520), s(6, 1380, 800, 600)),
            wave("RELAY GUARD", t(0, 800), g(3, 240, 360), g(6, 1360, 1240),
                s(8, 650, 1000, 560), s(8, 950, 600, 560)),
            wave("BLACKOUT", g(0, 310, 460), g(1, 1300, 1140), s(1, 790, 790, 565),
                s(3, 460, 1200, 535), s(3, 1140, 400, 535), g(5, 800, 800)),
            wave("LAST TRANSMISSION", t(0, 1050), s(1, 250, 450, 620), g(4, 720, 680),
                t(11, 420), s(13, 1300, 1040, 520))),
        sector(5, "CROWN FALL", "THE MATRIARCH", 1500,
            wave("ROYAL GUARD", g(0, 800, 390), g(0, 800, 1210), s(2, 260, 650, 600),
                s(2, 1340, 950, 600), s(4, 800, 800, 480)),
            wave("GOLDEN ARC", t(0, 800), s(1, 800, 220, 605), s(1, 800, 1380, 605),
                g(5, 430, 510), g(6, 1170, 1090)),
            wave("BRASS WINGS", g(0, 220, 500), s(1, 1260, 820, 570), g(2, 1380, 1100),
                s(4, 350, 1300, 535), s(4, 1250, 300, 535), g(6, 800, 800)),
            wave("THE KEEP", t(0, 380), g(2, 1120, 1130), s(4, 790, 820, 535),
                t(10, 1220), g(13, 450, 560)),
            wave("CROWN BREAKER", g(0, 370, 550), g(0, 1230, 1050), s(1, 800, 800, 500),
                t(5, 800), s(7, 250, 500, 530), s(7, 1350, 1100, 530), g(12, 800, 800)))
    };

    static NormalLevelDefinition level(int id) {
        if (id < 1 || id > COUNT) throw new IllegalArgumentException("Unknown sector: " + id);
        return LEVELS[id - 1];
    }
    static String name(int id) { return level(id).title.substring(level(id).title.indexOf("/  ") + 3); }
    private static NormalLevelDefinition sector(int id, String title, String boss, int hp, NormalWave... waves) {
        return new NormalLevelDefinition(id, "LEVEL " + id + "  /  " + title, "art/v0.3.0/expedition-nebula.jpg",
            boss, hp, NormalDefenseLineVisual.DEFAULT, waves);
    }
    private static NormalWave wave(String name, NormalWave.Spawn... spawns) { return new NormalWave(name, spawns); }
    private static NormalWave.Spawn s(float time, int from, int to, int height) {
        return new NormalWave.Spawn(time, from, 0, SCOUT, NormalEnemy.Path.ASSAULT,
            to, height, 170, 7.5f, 74, 95, 1.25f, SWEEP);
    }
    private static NormalWave.Spawn g(float time, int from, int to) {
        return new NormalWave.Spawn(time, from, 0, GUNNER, NormalEnemy.Path.ASSAULT,
            to, 680, 140, 9, 55, 82, .8f, STRAFE);
    }
    private static NormalWave.Spawn t(float time, int lane) {
        return new NormalWave.Spawn(time, lane, 0, TANK, NormalEnemy.Path.ASSAULT,
            lane, 740, 120, 12, 45, 58, .5f, STRAFE);
    }
    private Campaign() { }
}
