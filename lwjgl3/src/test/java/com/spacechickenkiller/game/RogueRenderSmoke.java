package com.spacechickenkiller.game;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.PixmapIO;
import com.badlogic.gdx.utils.ScreenUtils;

/** Integration smoke test and screenshot capture. Run under Xvfb in CI. */
public final class RogueRenderSmoke {
    public static void main(String[] args) {
        Lwjgl3ApplicationConfiguration cfg = new Lwjgl3ApplicationConfiguration();
        cfg.setTitle("Space Chicken Killer - render check"); cfg.setWindowedMode(1600, 900);
        cfg.disableAudio(true); cfg.setForegroundFPS(60);
        new Lwjgl3Application(new Main() {
            int frame; RogueBattleScreen rogue;
            @Override public void render() {
                frame++;
                if (frame == 60) capture("01-menu");
                if (frame == 65) ((MenuHubScreen)getScreen()).showLevelChoose();
                if (frame == 150) capture("02-level-select");
                if (frame == 155) { rogue = new RogueBattleScreen(this); setScreen(rogue); }
                if (frame == 160) {
                    rogue.run.elapsed = 240;
                    for (int i = 0; i < 12; i++) {
                        RogueRun.Enemy e = new RogueRun.Enemy(1000 + i, RogueRun.Kind.values()[i % 3], 1180 + (i % 4) * 210, 800 + (i / 4) * 250, 65, 22, 0);
                        e.warning = 0; rogue.run.enemies.add(e);
                    }
                    rogue.run.invulnerable = 10;
                }
                if (frame == 190) capture("03-expedition");
                if (frame == 195) { rogue.run.xp = rogue.run.xpNeeded(); rogue.run.checkLevelUp(); }
                if (frame == 210) capture("04-upgrade");
                if (frame == 215) {
                    if (rogue.run.choices.size() != 3) throw new AssertionError("Upgrade cards missing");
                    rogue.run.choose(0); rogue.run.togglePause();
                }
                if (frame == 230) capture("05-pause");
                if (frame == 235) { rogue.run.state = RogueRun.State.WON; }
                if (frame == 250) capture("06-victory");
                if (frame == 255) setScreen(new TutorialBattleScreen(this));
                if (frame == 310) capture("07-training");
                if (frame == 315) setScreen(new MenuHubScreen(this));
                if (frame == 330) { System.out.println("RENDER_SMOKE_OK"); Gdx.app.exit(); }
                super.render();
            }
            private void capture(String name) {
                Pixmap p = Pixmap.createFromFrameBuffer(0, 0, Gdx.graphics.getBackBufferWidth(), Gdx.graphics.getBackBufferHeight());
                try { PixmapIO.writePNG(Gdx.files.absolute(System.getProperty("sck.screenshots", "/tmp/sck-screenshots") + "/" + name + ".png"), p, -1, true); }
                finally { p.dispose(); }
            }
        }, cfg);
    }
}
