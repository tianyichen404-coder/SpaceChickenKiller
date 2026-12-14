package com.spacechickenkiller.game;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.PixmapIO;

/** Real 1080p framebuffers from a packaged JAR. No overlays, retouching, stat overrides or cheats.
 * Enter the mission or its replayable duel directly and advance the regular simulation between captures. */
public final class PlaytestCapture {
    public static void main(String[] args) {
        Lwjgl3ApplicationConfiguration config = new Lwjgl3ApplicationConfiguration();
        config.setPreferencesConfig(NormalRenderSmoke.tempDirectory(), com.badlogic.gdx.Files.FileType.Absolute);
        config.setTitle("Starfall captures");
        config.setWindowedMode(1920, 1080);
        config.disableAudio(true);
        config.setDecorated(false);
        config.setResizable(false);
        config.setPauseWhenLostFocus(false);
        new Lwjgl3Application(new Main() {
            int shot;
            @Override public void render() {
                if (++shot > 10) { Gdx.app.exit(); return; }
                int id = (shot+1)/2;
                boolean duel = shot%2 == 0;
                setSelectedCharacter((id%2 == 0) == duel ? NormalCharacter.DEFAULT : NormalCharacter.CRIMSON);
                NormalLevelScreen screen = new NormalLevelScreen(this, Campaign.level(id), duel);
                setScreen(screen);
                NormalLevelController c = screen.controller;
                if (duel) {
                    for (int i = 0; i < 16; i++) screen.render(.2f);
                    if (c.boss() == null) throw new AssertionError("Missing duel boss");
                }
                int frames = duel ? 480 : (id == 1 ? 264 : 325);
                for (int i = 0; i < frames; i++) {
                    c.update(1f/60, i < 34 ? (id%2 == 0 ? 1 : -1) : 0, i < 12 ? 1 : 0,
                        true, !duel && i == frames-15 && id%2 == 0);
                    if (duel && c.hazard.active() && c.hazard.charge() > .52f) break;
                }
                screen.render(1f/60);
                if (c.state != NormalLevelController.State.PLAYING || c.enemies.isEmpty())
                    throw new AssertionError("Expected active encounter: " + shot);
                if (Gdx.gl.glGetError() != GL20.GL_NO_ERROR) throw new AssertionError("OpenGL error");
                int w = Gdx.graphics.getBackBufferWidth(), h = Gdx.graphics.getBackBufferHeight();
                if (w != 1920 || h != 1080) throw new AssertionError(w + "x" + h);
                Pixmap pixels = Pixmap.createFromFrameBuffer(0, 0, w, h);
                String name = "sector-" + id + (duel ? "-duel" : "-formation");
                try {
                    PixmapIO.writePNG(Gdx.files.absolute(System.getProperty("sck.captures") + "/" + name + ".png"), pixels, 4, true);
                } finally { pixels.dispose(); }
                System.out.println("FRAME_OK " + name + " " + w + "x" + h);
            }
        }, config);
    }
}
