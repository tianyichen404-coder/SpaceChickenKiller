package com.spacechickenkiller.game;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.MathUtils;

/** A cosmetic engine wake, drawn in ship-local coordinates in both flight modes and the hangar. */
enum DriveTrail {
    STOCK("STOCK", "FFFFFF"), AURORA("AURORA", "57FFBA"), EMBER("EMBER", "FF8940"),
    GLACIER("GLACIER", "73E8FF"), ECLIPSE("ECLIPSE", "C880FF"), CORONA("CORONA", "FFDB58");

    final String label;
    final Color tint;
    DriveTrail(String label, String hex) { this.label = label; tint = Color.valueOf(hex); }

    void draw(Batch b, Texture pixel, float x, float y, float angle, float scale, float time) {
        if (this == STOCK) return;
        float dx = MathUtils.cos(angle), dy = MathUtils.sin(angle);
        float phase = (int)(time * 24) * .36f;
        for (int i = 0; i < 10; i++) {
            float u = i / 10f;
            float length = (31 + 5 * i) * scale;
            float size = Math.max(1, Math.round((6 - 4*u) * scale));
            for (int wing = -1; wing <= 1; wing += 2) {
                float drift;
                switch (this) {
                    case EMBER: drift = 8 + 7*u + 4*MathUtils.sin(i*2.7f + phase*2); break;
                    case GLACIER: drift = 7 + ((i % 3 == 0) ? 4 : 0); break;
                    case ECLIPSE: drift = 11 * MathUtils.cos(phase - u*5); break;
                    case CORONA: drift = 6 + 18*u*u + 2*MathUtils.sin(phase+i); break;
                    default: drift = 8 + 5*MathUtils.sin(phase-u*4);
                }
                float lateral = wing * drift * scale;
                b.setColor(tint.r, tint.g, tint.b, .86f * (1-u));
                b.draw(pixel, Math.round(x-dx*length-dy*lateral-size/2),
                    Math.round(y-dy*length+dx*lateral-size/2), size, size);
            }
        }
        b.setColor(Color.WHITE);
    }
}
