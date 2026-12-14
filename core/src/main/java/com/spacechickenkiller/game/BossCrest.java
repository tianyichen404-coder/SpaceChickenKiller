package com.spacechickenkiller.game;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.MathUtils;

/** Pixel silhouettes behind the shared animated command pod. Decorative, never a hitbox. */
final class BossCrest {
    private static final Color INK = Color.valueOf("10132F");
    private static final Color[] EDGE = { null, null, Color.valueOf("D84A28"), Color.valueOf("438BE7"),
        Color.valueOf("8443C7"), Color.valueOf("DC7629") };

    static void draw(Batch b, Texture pixel, int id, Color light, float x, float y, float size, float time) {
        if (id < 2) return;
        float u = size / 56;
        int frame = (int)(time * 12);
        float bob = Math.round(2 * MathUtils.sin(frame * .28f));
        for (int sign = -1; sign <= 1; sign += 2) {
            if (id == 2) {
                // Three flaring pairs of swept solar vanes.
                for (int n = 0; n < 3; n++) {
                    for (int j = 0; j < 6; j++) {
                        float px = x + sign*(17 + 2*j - n)*u, py = y + (10 - n*7 + j + bob)*u;
                        block(b, pixel, INK, px, py, 5, 8-j, u);
                        block(b, pixel, EDGE[id], px, py, 4, 6-j, u);
                        block(b, pixel, light, px, py+(2-j*.3f)*u, 3, 1, u);
                    }
                }
            } else if (id == 3) {
                // Suspended ice shards, in opposing phases.
                for (int n = 0; n < 3; n++) {
                    float px = x + sign*(14 + n*6)*u, py = y + (15 - n*5 + sign*bob)*u;
                    for (int k = 0; k < 4; k++) {
                        block(b, pixel, k == 0 ? INK : k == 1 ? EDGE[id] : light,
                            px, py, 8 - 2*k, 7 + 4*k, u);
                    }
                    block(b, pixel, Color.WHITE, px-u, py+u, 1, 7, u);
                }
            } else if (id == 4) {
                // Two segmented crescents with a revolving break.
                for (int j = 0; j < 39; j++) {
                    if ((frame + j) % 13 < 3) continue;
                    float angle = (j-19)*.059f;
                    float px = x + sign*Math.round(27*MathUtils.cos(angle))*u;
                    float py = y + Math.round(22*MathUtils.sin(angle))*u;
                    block(b, pixel, INK, px, py, 6, 5, u);
                    block(b, pixel, EDGE[id], px, py, 4, 3, u);
                    block(b, pixel, light, px+sign*u, py, 1, 2, u);
                }
            } else {
                // Crown of five points, with a bright gem over each wing.
                for (int n = sign < 0 ? 0 : 1; n < 3; n++) {
                    float px = x + sign*(n*11)*u, py = y + (21 - n*3)*u;
                    block(b, pixel, INK, px, py-5*u, 13, 13, u);
                    block(b, pixel, EDGE[id], px, py-5*u, 11, 11, u);
                    for (int j=0; j<5; j++)
                        block(b, pixel, light, px, py+(j-2)*u, 10-2*j, 2, u);
                    block(b, pixel, Color.WHITE, px, py+(5+bob*.5f)*u, 2, 2, u);
                    block(b, pixel, INK, px, py-3*u, 5, 5, u);
                    block(b, pixel, light, px, py-3*u, 3, 3, u);
                }
            }
        }
        b.setColor(Color.WHITE);
    }
    private static void block(Batch b, Texture pixel, Color c, float x, float y, float w, float h, float u) {
        b.setColor(c);
        b.draw(pixel, Math.round(x-w*u/2), Math.round(y-h*u/2), Math.round(w*u), Math.round(h*u));
    }
    private BossCrest() { }
}
