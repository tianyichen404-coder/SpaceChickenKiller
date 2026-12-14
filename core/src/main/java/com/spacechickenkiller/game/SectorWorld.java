package com.spacechickenkiller.game;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.utils.Disposable;

/** Procedural 120 x 80 pixel worlds. A shared recipe keeps the chart and battlefield in sync. */
final class SectorWorld implements Disposable {
    static final int WIDTH = 120, HEIGHT = 80;
    private static final String[][] PALETTES = {
        {"101939","173265","235495","277fba","41bebe","9af6e7","defaff"},
        {"2a1637","591f43","922d43","d04c34","f88936","ffca71","ffe6ac"},
        {"151d48","224275","286c9a","3c9cb8","66d7ea","b1f8ff","edffff"},
        {"1a1234","311952","553087","8652c5","b477dc","e6aaff","ffdeff"},
        {"311531","622237","a84b42","dc763b","efae47","ffe982","fff9da"}
    };
    final Texture texture;
    final Color accent;
    final Color nebula;
    SectorWorld(int id) {
        int sector = Math.max(1, id);
        String[] palette = PALETTES[sector - 1];
        int[] ink = new int[palette.length];
        for (int i = 0; i < ink.length; i++) ink[i] = Color.rgba8888(Color.valueOf(palette[i]));
        accent = accent(sector);
        nebula = Color.valueOf(palette[4]).lerp(Color.WHITE, .25f).mul(.60f);
        nebula.a = 1;
        Pixmap atlas = new Pixmap(WIDTH, HEIGHT, Pixmap.Format.RGBA8888);
        try {
            for (int y = 0; y < HEIGHT; y++) for (int x = 0; x < WIDTH; x++) {
                int shade = sample(sector, x - 60, y - 40);
                if (shade >= 0) atlas.drawPixel(x, y, ink[shade]);
            }
            texture = new Texture(atlas, false);
            texture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        } finally { atlas.dispose(); }
    }

    static Color accent(int id) { return Color.valueOf(PALETTES[id - 1][5]); }

    static int sample(int id, int x, int y) {
        double r = Math.sqrt(x*x + y*y);
        double v = y + x * (id == 4 ? -.35 : .28);
        double band = Math.sqrt(.86*x*x + 12*v*v);
        boolean ring = id == 3 || id == 4 || id == 5;
        if (ring && (v > 0 || r > 31) && ((band > 39 && band < 46) || (band > 48 && band < 50)))
            return band < 41 ? 5 : band < 45 ? 3 : 4;
        if (r > 32) {
            if (id == 2 && r < 39 && r < 34 + 4*Math.sin(13*Math.atan2(y,x))) return 2;
            if (id == 5 && r < 36 && Math.abs(x*y) < 110) return 5;
            return -1;
        }
        if (r > 30.5) return x+y < 0 ? 5 : 2;
        double z = Math.sqrt(32*32-r*r);
        double light = (-x*.65-y*.65+z*.5)/32;
        double latitude = y - .18*x + .19*z + 1.4*Math.sin(x*.16);
        double turbulence = Math.sin(x*.19 + y*.25) + Math.cos(y*.22 - .08*x)
            + .45*Math.sin(.58*x + 2*Math.cos(y*.43)) + .25*Math.sin(y*.9);
        int shade = (int)Math.floor(1.8 + 2.4*light);
        if (id == 1) {
            if (turbulence > .55 && light > -.25) shade++;
            if (Math.abs(latitude) > 26 || Math.sin(latitude*.55) + .42*turbulence > 1.38) shade++;
        } else if (id == 2) {
            shade -= 1;
            if (Math.abs(turbulence + .22*Math.cos(x*.8)) < .24) shade += 3;
        } else if (id == 3) {
            if (Math.sin(latitude*.68 + turbulence*.24) > .35) shade++;
            if (Math.abs(latitude) > 23) shade++;
        } else if (id == 4) {
            shade -= 2;
            if (r > 27) shade += 2;
            if (Math.abs(turbulence) < .12 && r > 22) shade += 2;
        } else {
            if (Math.sin(latitude*.54 + turbulence*.3) > .22) shade++;
            if ((x-9)*(x-9)+4*(y-7)*(y-7) < 80) shade += r < 12 ? 2 : -1;
        }
        return Math.min(6, Math.max(0, shade));
    }
    @Override public void dispose() { texture.dispose(); }
}
