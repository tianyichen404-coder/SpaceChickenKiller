package com.spacechickenkiller.game;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.PixmapIO;

/** Exercises real input routing, screen disposal, resize and rendering under Xvfb. */
public final class RogueRenderSmoke {
    public static void main(String[] args) {
        Lwjgl3ApplicationConfiguration cfg = new Lwjgl3ApplicationConfiguration();
        cfg.setTitle("Space Chicken Killer - render check"); cfg.setWindowedMode(1600, 900);
        cfg.disableAudio(true); cfg.setForegroundFPS(60);
        new Lwjgl3Application(new Main() {
            int frame; RogueBattleScreen rogue; String pendingCapture;
            @Override public void render() {
                frame++;
                if (frame == 60) capture("01-menu");
                if (frame == 65) click(800, 440);
                if (frame == 140) capture("02-level-select");
                if (frame == 145) click(1100, 350);
                if (frame == 195) {
                    require(getScreen() instanceof RogueBattleScreen, "Level Select launches expedition");
                    rogue = (RogueBattleScreen)getScreen();
                    rogue.run.elapsed = 240;
                    for (int i = 0; i < 12; i++) {
                        RogueRun.Enemy e = new RogueRun.Enemy(1000 + i, RogueRun.Kind.values()[i % 3], 1180 + (i % 4) * 210, 800 + (i / 4) * 250, 65, 22, 0);
                        e.warning = 0; rogue.run.enemies.add(e);
                    }
                    rogue.run.invulnerable = .9f;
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
                if (frame == 285) capture("05-pause-resized");
                if (frame == 290) {
                    click(800, 460); require(rogue.run.state == RogueRun.State.PLAYING, "Resume click");
                    Gdx.graphics.setWindowedMode(1600, 900);
                    rogue.run.elapsed = 300; rogue.run.invulnerable = 1;
                }
                if (frame == 300) for (RogueRun.Enemy e : rogue.run.enemies) if (e.kind == RogueRun.Kind.BOSS) { e.x = rogue.run.x + 420; e.y = rogue.run.y + 150; e.warning = 0; }
                if (frame == 320) capture("06-boss");
                if (frame == 325) rogue.run.state = RogueRun.State.WON;
                if (frame == 340) capture("07-victory");
                if (frame == 345) click(800, 375);
                if (frame == 355) {
                    require(getScreen() instanceof RogueBattleScreen && getScreen() != rogue, "Restart replaces screen");
                    rogue = (RogueBattleScreen)getScreen();
                    require(rogue.run.level == 1 && rogue.run.kills == 0 && rogue.run.hp == 5, "Restart clears progression");
                    rogue.run.state = RogueRun.State.LOST;
                }
                if (frame == 370) capture("08-defeat");
                if (frame == 375) click(800, 277);
                if (frame == 430) { require(getScreen() instanceof MenuHubScreen, "Return to menu"); click(800, 600); }
                if (frame == 485) { require(getScreen() instanceof TutorialBattleScreen, "START GAME preserves training"); capture("09-training"); }
                if (frame == 490) setScreen(new MenuHubScreen(this));
                if (frame == 510) { System.out.println("RENDER_SMOKE_OK"); Gdx.app.exit(); }
                getScreen().render(1f / 60);
                if (pendingCapture != null) { saveFrame(pendingCapture); pendingCapture = null; }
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
                Pixmap p = Pixmap.createFromFrameBuffer(0, 0, Gdx.graphics.getBackBufferWidth(), Gdx.graphics.getBackBufferHeight());
                try { PixmapIO.writePNG(Gdx.files.absolute(System.getProperty("sck.screenshots", "/tmp/sck-screenshots") + "/" + name + ".png"), p, -1, true); }
                finally { p.dispose(); }
            }
            private void require(boolean ok, String message) { if (!ok) throw new AssertionError(message); }
        }, cfg);
    }
}
