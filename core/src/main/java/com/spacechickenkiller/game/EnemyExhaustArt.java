package com.spacechickenkiller.game;

import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import java.util.ArrayList;
import java.util.List;

/** Presentation only: reuses the shipped pixels, keeping the hull and nozzle roots fixed. */
final class EnemyExhaustArt {
    static final float ANIMATED_FRAME_DURATION = .12f;
    // Source-pixel rectangles around the exhaust below each nozzle, for the v0.3.2 art.
    private static final int[][][] JETS = {
        {{457,1056,124,118}, {673,1056,124,118}},
        {{434,1067,102,133}, {719,1067,102,133}},
        {{353,1068,140,133}, {762,1068,141,133}},
        {{371,1084,93,98}, {498,1104,99,108}, {658,1104,99,108}, {791,1084,93,98}}
    };
    // Deliberately stepped, readable flicker at gameplay scale, rather than smooth whole-ship pulsing.
    private static final float[] LENGTH = {1f, 1.34f, .78f, 1.52f, 1.12f, .90f, 1.40f, .72f};
    private final List<Part> hull = new ArrayList<>();
    private final List<Part> flames = new ArrayList<>();
    private final int width, height, kind;
    private final Animation<TextureRegion> animatedFrames;

    EnemyExhaustArt(TextureRegion source, int kind) {
        width = source.getRegionWidth(); height = source.getRegionHeight(); this.kind = kind;
        animatedFrames = null;
        if (width != 1254 || height != 1254)
            throw new IllegalArgumentException("Enemy exhaust coordinates require the v0.3.2 enemy art");
        hull.add(new Part(source, 0, 0, width, height));
        for (int[] jet : JETS[kind]) {
            Part cut = new Part(source, jet[0], jet[1], jet[2], jet[3]);
            List<Part> remaining = new ArrayList<>();
            for (Part part : hull) subtract(source, part, cut, remaining);
            hull.clear(); hull.addAll(remaining); flames.add(cut);
        }
    }

    /** Uses the teammate's looping enemy sheets while preserving the legacy Tank exhaust treatment. */
    static EnemyExhaustArt animated(Texture spriteSheet, int kind) {
        if (kind == 3) return new EnemyExhaustArt(spriteSheet, kind, 112, 96, 8);
        if (kind == 0 || kind == 1) return new EnemyExhaustArt(spriteSheet, kind, 40, 40, 6);
        throw new IllegalArgumentException("No animated enemy sheet for kind " + kind);
    }

    private EnemyExhaustArt(Texture spriteSheet, int kind, int frameWidth, int frameHeight, int expectedFrames) {
        if (spriteSheet.getWidth() != frameWidth * expectedFrames || spriteSheet.getHeight() != frameHeight)
            throw new IllegalArgumentException("Unexpected enemy sheet dimensions: "
                + spriteSheet.getWidth() + "x" + spriteSheet.getHeight());
        TextureRegion[][] split = TextureRegion.split(spriteSheet, frameWidth, frameHeight);
        if (split.length != 1 || split[0].length != expectedFrames)
            throw new IllegalArgumentException("Unexpected enemy sheet frame count: " + expectedFrames);
        spriteSheet.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        width = frameWidth; height = frameHeight; this.kind = kind;
        animatedFrames = new Animation<>(ANIMATED_FRAME_DURATION, split[0]);
        animatedFrames.setPlayMode(Animation.PlayMode.LOOP);
    }

    private static void subtract(TextureRegion source, Part p, Part cut, List<Part> out) {
        int x0 = Math.max(p.x, cut.x), y0 = Math.max(p.y, cut.y);
        int x1 = Math.min(p.x + p.w, cut.x + cut.w), y1 = Math.min(p.y + p.h, cut.y + cut.h);
        if (x0 >= x1 || y0 >= y1) { out.add(p); return; }
        add(source, out, p.x, p.y, p.w, y0 - p.y);
        add(source, out, p.x, y1, p.w, p.y + p.h - y1);
        add(source, out, p.x, y0, x0 - p.x, y1 - y0);
        add(source, out, x1, y0, p.x + p.w - x1, y1 - y0);
    }
    private static void add(TextureRegion source, List<Part> out, int x, int y, int w, int h) {
        if (w > 0 && h > 0) out.add(new Part(source, x, y, w, h));
    }

    void draw(SpriteBatch batch, float x, float y, float size, float rotation, float time, float phase) {
        if (animatedFrames != null) {
            TextureRegion frame = animatedFrames.getKeyFrame(Math.max(0f, time));
            // Teammate sheets are authored upright. Legacy rotations only apply to the v0.3.2 hull/exhaust pieces.
            batch.draw(frame, x - size / 2f, y - size / 2f, size, size);
            return;
        }
        for (Part part : hull) drawPart(batch, part, x, y, size, rotation, 1f);
        for (int i = 0; i < flames.size(); i++) {
            float length = lengthAt(time, phase, kind, i);
            drawPart(batch, flames.get(i), x, y, size, rotation, length);
        }
    }

    static float lengthAt(float time, float phase, int kind, int jet) {
        // No random calls: animation cannot consume or alter the simulation's random sequence.
        int frame = (int)Math.floor(Math.max(0f, time) * (kind == 2 ? 10f : 13f) + phase + jet * 3);
        return LENGTH[Math.floorMod(frame, LENGTH.length)];
    }

    private void drawPart(SpriteBatch batch, Part part, float x, float y, float size, float rotation, float length) {
        float scale = size / width;
        float px = x - size / 2f + part.x * scale;
        // Source Y grows down: scaling a flame from its top fixes its attachment to the nozzle.
        float h = part.h * scale * length;
        float py = y + size / 2f - part.y * scale - h;
        // All pieces rotate about the original ship center, never their individual centers.
        batch.draw(part.region, px, py, x - px, y - py, part.w * scale, h, 1f, 1f, rotation);
    }

    private static final class Part {
        final TextureRegion region;
        final int x, y, w, h;
        Part(TextureRegion source, int x, int y, int w, int h) {
            this.x=x; this.y=y; this.w=w; this.h=h;
            region = new TextureRegion(source, x, y, w, h);
        }
    }
}
