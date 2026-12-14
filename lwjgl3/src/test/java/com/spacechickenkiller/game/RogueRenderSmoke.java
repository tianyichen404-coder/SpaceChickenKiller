package com.spacechickenkiller.game;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.PixmapIO;

/** Exercises real input routing, screen disposal, resize and rendering under Xvfb. */
public final class RogueRenderSmoke {
    public static void main(String[] args) {
        Lwjgl3ApplicationConfiguration cfg = new Lwjgl3ApplicationConfiguration();
        cfg.setTitle("Space Chicken Killer - render check"); cfg.setWindowedMode(1600, 900);
        cfg.setPreferencesConfig(NormalRenderSmoke.tempDirectory(), com.badlogic.gdx.Files.FileType.Absolute);
        cfg.disableAudio(true); cfg.setForegroundFPS(60);
        new Lwjgl3Application(new Main() {
            int frame; RogueBattleScreen rogue; String pendingCapture;
            @Override public void render() {
                frame++;
                if (frame == 1) verifyArt();
                if (frame == 60) capture("01-menu");
                if (frame == 65) click(800, 455);
                if (frame == 140) capture("02-game-mode");
                if (frame == 145) click(1100, 350);
                if (frame == 195) {
                    require(getScreen() instanceof RogueBattleScreen, "Game Mode launches expedition");
                    rogue = (RogueBattleScreen)getScreen();
                    rogue.run.elapsed = 240;
                    rogue.run.enemies.clear();
                    for (int i = 0; i < 12; i++) {
                        RogueRun.Kind kind = RogueRun.Kind.values()[i % 3];
                        float radius = kind == RogueRun.Kind.TANK ? 38 : kind == RogueRun.Kind.SHOOTER ? 23 : 20;
                        RogueRun.Enemy e = new RogueRun.Enemy(1000 + i, kind, 1080 + (i % 4) * 280, 840 + (i / 4) * 230, 65, radius, 0);
                        e.warning = 0; rogue.run.enemies.add(e);
                    }
                    rogue.run.invulnerable = .9f;
                    for (int i = 0; i < 6; i++) rogue.run.pickups.add(new RogueRun.Pickup(1010 + i * 45, 970, PickupType.XP, 4));
                    rogue.run.pickups.add(new RogueRun.Pickup(1900, 1140, PickupType.HEART, 1));
                }
                if (frame == 218) {
                    rogue.run.shots.add(new RogueRun.Shot(rogue.run.x, rogue.run.y + 28, (float)Math.PI / 2, 940, 12, 1, false));
                    rogue.run.shots.add(new RogueRun.Shot(1740, 1190, -2.5f, 280, 1, 1, true));
                }
                if (frame == 225) capture("03-expedition");
                if (frame == 230) { rogue.run.xp = rogue.run.xpNeeded(); rogue.run.checkLevelUp(); }
                if (frame == 245) capture("04-upgrade");
                if (frame == 250) Gdx.graphics.setWindowedMode(1280, 1024);
                if (frame == 270) {
                    require(rogue.run.choices.size() == 3, "Three upgrade cards");
                    click(350, 420);
                    require(rogue.run.state == RogueRun.State.PLAYING, "Upgrade click after aspect ratio change");
                    Gdx.input.getInputProcessor().keyDown(Input.Keys.ESCAPE);
                    require(rogue.run.state == RogueRun.State.PAUSED, "ESC pauses");
                }
                if (frame == 275) click(800, 397);
                if (frame == 285) { require(rogue.run.state == RogueRun.State.PAUSED, "Pause Settings keeps the shared expedition run paused"); capture("05-pause-settings"); }
                if (frame == 286) click(350, 206);
                if (frame == 290) {
                    click(800, 460); require(rogue.run.state == RogueRun.State.PLAYING, "Resume click");
                    Gdx.graphics.setWindowedMode(1600, 900);
                    rogue.run.elapsed = 300; rogue.run.invulnerable = 1;
                }
                if (frame == 300) for (RogueRun.Enemy e : rogue.run.enemies) if (e.kind == RogueRun.Kind.BOSS) { e.x = rogue.run.x + 420; e.y = rogue.run.y + 150; e.warning = 0; }
                if (frame == 320) capture("06-boss");
                if (frame == 325) rogue.run.state = RogueRun.State.WON;
                if (frame == 340) capture("07-victory");
                if (frame == 345) { setSelectedCharacter(NormalCharacter.CRIMSON); click(800, 375); }
                if (frame == 355) {
                    require(getScreen() instanceof RogueBattleScreen && getScreen() != rogue, "Restart replaces screen");
                    rogue = (RogueBattleScreen)getScreen();
                    require(rogue.run.level == 1 && rogue.run.kills == 0 && rogue.run.hp == 5, "Restart clears progression");
                    require(rogue.run.character == NormalCharacter.CRIMSON, "Expedition resolves the shared selected CRIMSON character");
                    RogueRun.Enemy target = new RogueRun.Enemy(99, RogueRun.Kind.CHASER, rogue.run.x + 460, rogue.run.y, 100, 20, 0);
                    target.warning = 0; rogue.run.enemies.add(target);
                    rogue.run.update(1f / 120, 0, 0, true, false);
                    require(rogue.run.shots.size() == NormalLevelController.CRIMSON_ROCKETS_PER_VOLLEY, "CRIMSON runtime fires twin shared rockets");
                    capture("08-crimson-expedition");
                    rogue.run.state = RogueRun.State.LOST;
                }
                if (frame == 370) capture("09-defeat");
                if (frame == 375) click(800, 277);
                if (frame == 430) { require(getScreen() instanceof MenuHubScreen, "Return to menu"); click(800, 455); }
                if (frame == 490) capture("09-game-mode");
                if (frame == 510) click(480, 350);
                if (frame == 565) { require(getScreen() instanceof TutorialBattleScreen, "Game Mode launches training"); capture("10-training"); }
                if (frame == 570) setScreen(new MenuHubScreen(this));
                if (frame == 575) { System.out.println("RENDER_SMOKE_OK"); Gdx.app.exit(); }
                getScreen().render(1f / 60);
                if (pendingCapture != null) { saveFrame(pendingCapture); pendingCapture = null; }
            }
            private void verifyArt() {
                String[] ships = {"player", "enemies/chicken-scout", "enemies/chicken-gunner", "enemies/tank/bulwark_bubble-shield_on", "enemies/chicken-commander"};
                for (String ship : ships) {
                    Pixmap pixels = new Pixmap(Gdx.files.internal(RogueArt.ROOT + ship + ".png"));
                    try {
                        require(pixels.getWidth() >= 240 && pixels.getHeight() >= 40, "Runtime art resolution: " + ship);
                        require((pixels.getPixel(0, 0) & 255) == 0, "Transparent sprite corners: " + ship);
                        boolean visible = false;
                        for (int px = 0; px < pixels.getWidth(); px++) for (int py = 0; py < pixels.getHeight(); py++)
                            if ((pixels.getPixel(px, py) & 255) > 240) visible = true;
                        require(visible, "Visible sprite: " + ship);
                    } finally { pixels.dispose(); }
                }
                require(Gdx.files.internal(RogueArt.ROOT + "expedition-nebula.jpg").exists(), "Background packaged");
                System.out.println("PACKAGED_ART_OK: five transparent ships and nebula");
            }
            private void click(float x, float y) {
                float scale = Math.min(Gdx.graphics.getWidth() / 1600f, Gdx.graphics.getHeight() / 900f);
                int sx = Math.round((Gdx.graphics.getWidth() - 1600 * scale) / 2 + x * scale);
                int sy = Math.round((Gdx.graphics.getHeight() - 900 * scale) / 2 + (900 - y) * scale);
                Gdx.input.getInputProcessor().touchDown(sx, sy, 0, Input.Buttons.LEFT);
                Gdx.input.getInputProcessor().touchUp(sx, sy, 0, Input.Buttons.LEFT);
            }
            private void capture(String name) { pendingCapture = name; }
            private void saveFrame(String name) {
                // Read the completed back buffer before GLFW swaps it. After-swap contents are undefined.
                require(Gdx.gl.glGetError() == GL20.GL_NO_ERROR, "OpenGL state after " + name);
                Pixmap p = Pixmap.createFromFrameBuffer(0, 0, Gdx.graphics.getBackBufferWidth(), Gdx.graphics.getBackBufferHeight());
                try { PixmapIO.writePNG(Gdx.files.absolute(System.getProperty("sck.screenshots", "/tmp/sck-screenshots") + "/" + name + ".png"), p, -1, true); }
                finally { p.dispose(); }
            }
            private void require(boolean ok, String message) { if (!ok) throw new AssertionError(message); }
        }, cfg);
    }
}
