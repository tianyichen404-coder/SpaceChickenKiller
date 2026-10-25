package com.spacechickenkiller.game;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.PixmapIO;

/** Real LWJGL window/input/navigation checks using the packaged JAR, without loose assets. */
public final class NormalRenderSmoke {
    public static void main(String[] args) {
        Lwjgl3ApplicationConfiguration config = new Lwjgl3ApplicationConfiguration();
        config.setTitle("Normal Level - render check"); config.setWindowedMode(1600, 900);
        config.disableAudio(true); config.setForegroundFPS(60);
        new Lwjgl3Application(new Main() {
            int frame; NormalLevelScreen normal; float startX, startY, pausedTime; String capture;
            @Override public void render() {
                frame++;
                if (frame == 60) capture = "normal-01-main-menu";
                if (frame == 65) click(800, 600);
                if (frame == 140) { require(getScreen() instanceof MenuHubScreen, "Start Game opens Level Select"); capture = "normal-02-level-select"; }
                if (frame == 145) click(1100, 350);
                if (frame == 205) {
                    require(getScreen() instanceof NormalLevelScreen, "Level 1 opens independent Normal screen");
                    normal = (NormalLevelScreen)getScreen(); normal.controller.invulnerable = 1000;
                    startX = normal.controller.x; startY = normal.controller.y;
                    key(Input.Keys.D, true); key(Input.Keys.W, true);
                    Gdx.input.getInputProcessor().mouseMoved(0, 0);
                }
                if (frame == 235) {
                    key(Input.Keys.D, false); key(Input.Keys.W, false);
                    require(normal.controller.x > startX + 140 && normal.controller.y > startY + 140, "Actual WASD input moves freely");
                    require(Math.abs(normal.viewport.getCamera().position.x - 800) < .01f && Math.abs(normal.viewport.getCamera().position.y - 450) < .01f, "Camera remains fixed after WASD");
                    for (NormalProjectile p : normal.controller.projectiles) if (!p.hostile && !p.ability) require(p.vx == 0 && p.vy > 0, "Auto Fire points upward");
                    startX = normal.controller.x; startY = normal.controller.y;
                    Gdx.input.getInputProcessor().mouseMoved(1500, 800); click(1500, 500);
                    require(normal.controller.x == startX && normal.controller.y == startY, "Combat mouse input does not move ship");
                }
                if (frame == 280) {
                    // This smoke path fast-forwards only the presentation transition. Resolve Wave 1
                    // explicitly so its unattended scouts cannot legitimately breach the defense line
                    // before the following ESC check verifies an active game's pause behavior.
                    for (int i = 0; i < 1200 && normal.controller.waveNumber() < 2; i++) {
                        normal.controller.update(1f / 60, 0, 0, false);
                        for (NormalEnemy enemy : normal.controller.enemies) enemy.hp = 0;
                    }
                    advance(2); capture = "normal-03-v-formation";
                }
                if (frame == 305) { key(Input.Keys.ESCAPE, true); pausedTime = normal.controller.elapsed; }
                if (frame == 320) {
                    require(normal.controller.state == NormalLevelController.State.PAUSED && normal.controller.elapsed == pausedTime, "ESC freezes simulation");
                    Gdx.graphics.setWindowedMode(1280, 1024);
                }
                if (frame == 340) capture = "normal-04-pause-resized";
                if (frame == 345) { click(800, 460); require(normal.controller.state == NormalLevelController.State.PLAYING, "Resume hit target survives aspect ratio change"); }
                if (frame == 350) Gdx.graphics.setWindowedMode(1600, 900);
                if (frame == 360) key(Input.Keys.SHIFT_LEFT, true);
                if (frame == 370) capture = "normal-05-barrage";
                if (frame == 380) key(Input.Keys.SHIFT_LEFT, false);
                if (frame == 400) {
                    normal.controller.x = 40;
                    for (int i = 0; i < 7200 && !normal.controller.isBossWarningPending(); i++) {
                        normal.controller.update(1f / 60, 0, 0, false);
                        for (NormalEnemy enemy : normal.controller.enemies) enemy.hp = 0;
                    }
                    require(normal.controller.isBossWarningPending(), "All five waves reach the Boss Warning");
                    // The warning is screen-owned; render it once, then complete its real handoff before
                    // asserting the Boss encounter. This keeps the warning in the smoke path rather than
                    // bypassing it through the controller.
                    normal.render(1f / 60);
                    save("normal-06-boss-warning");
                    normal.render(BossWarningOverlay.DURATION + .01f);
                    require(normal.controller.boss() != null && normal.controller.spawned == 26, "All five waves lead to one boss");
                    normal.controller.x = 800; normal.controller.y = 150;
                }
                if (frame == 425) capture = "normal-06-boss-fan";
                if (frame == 435) advance(5);
                if (frame == 450) capture = "normal-07-boss-burst";
                if (frame == 470) {
                    NormalEnemy boss = normal.controller.boss();
                    // Phase gates are covered by NormalLevelTest; this render smoke needs only the
                    // final completion presentation without waiting through every full boss phase.
                    boss.hp = 1;
                    normal.controller.projectiles.add(new NormalProjectile(boss.x, boss.y, 0, 0, 1, false, false));
                    normal.controller.update(1f / 60, 0, 0, false);
                    require(normal.controller.state == NormalLevelController.State.COMPLETE, "Real boss hit causes LEVEL COMPLETE");
                }
                if (frame == 480) capture = "normal-08-complete";
                if (frame == 490) click(800, 406);
                if (frame == 540) { require(getScreen() instanceof MenuHubScreen, "Continue returns to Level Select"); click(480, 350); }
                if (frame == 600) { require(getScreen() instanceof TutorialBattleScreen, "Training entry still launches original tutorial"); capture = "normal-09-training"; }
                if (frame == 610) setScreen(new MenuHubScreen(this));
                if (frame == 665) click(800, 440);
                if (frame == 740) click(800, 350);
                if (frame == 800) { require(getScreen() instanceof RogueBattleScreen, "Game Mode still launches original expedition"); capture = "normal-10-expedition"; }
                if (frame == 805) setScreen(MenuHubScreen.atLevelSelect(this));
                if (frame == 855) click(1100, 350);
                if (frame == 915) {
                    require(getScreen() instanceof NormalLevelScreen, "Return navigation can launch Level 1 again");
                    normal = (NormalLevelScreen)getScreen();
                    require(normal.controller.hp == 5 && normal.controller.kills == 0 && normal.controller.abilityCooldown == 0, "New level does not inherit previous run");
                    normal.controller.hp = 1;
                    normal.controller.projectiles.add(new NormalProjectile(normal.controller.x, normal.controller.y, 0, 0, 1, true, false));
                }
                if (frame == 930) { require(normal.controller.state == NormalLevelController.State.LOST, "Defeat screen"); capture = "normal-11-defeat"; }
                // A player-destruction loss keeps the destroy animation non-interactive until it has
                // finished; click Retry only after that real presentation gate has elapsed.
                if (frame == 970) click(800, 330);
                if (frame == 1005) {
                    require(getScreen() instanceof NormalLevelScreen && getScreen() != normal, "Retry replaces and disposes screen");
                    normal = (NormalLevelScreen)getScreen(); require(normal.controller.hp == 5 && normal.controller.kills == 0, "Retry resets level"); key(Input.Keys.ESCAPE, true);
                }
                if (frame == 1020) click(800, 308);
                if (frame == 1070) { require(getScreen() instanceof MenuHubScreen, "Pause return opens Level Select"); key(Input.Keys.ESCAPE, true); }
                if (frame == 1135) { capture = "normal-12-return-main"; }
                if (frame == 1140) { System.out.println("NORMAL_RENDER_SMOKE_OK"); Gdx.app.exit(); }
                getScreen().render(1f / 60);
                if (capture != null) { save(capture); capture = null; }
            }
            private void advance(float seconds) { for (int i = 0; i < seconds * 60; i++) normal.controller.update(1f / 60, 0, 0, false); }
            private void key(int key, boolean down) { if (down) Gdx.input.getInputProcessor().keyDown(key); else Gdx.input.getInputProcessor().keyUp(key); }
            private void click(float x, float y) {
                float scale = Math.min(Gdx.graphics.getWidth() / 1600f, Gdx.graphics.getHeight() / 900f);
                int sx = Math.round((Gdx.graphics.getWidth() - 1600 * scale) / 2 + x * scale);
                int sy = Math.round((Gdx.graphics.getHeight() - 900 * scale) / 2 + (900 - y) * scale);
                Gdx.input.getInputProcessor().touchDown(sx, sy, 0, Input.Buttons.LEFT);
                Gdx.input.getInputProcessor().touchUp(sx, sy, 0, Input.Buttons.LEFT);
            }
            private void save(String name) {
                require(Gdx.gl.glGetError() == GL20.GL_NO_ERROR, "OpenGL after " + name);
                Pixmap pixels = Pixmap.createFromFrameBuffer(0, 0, Gdx.graphics.getBackBufferWidth(), Gdx.graphics.getBackBufferHeight());
                try { PixmapIO.writePNG(Gdx.files.absolute(System.getProperty("sck.screenshots", "/tmp/sck-normal") + "/" + name + ".png"), pixels, -1, true); }
                finally { pixels.dispose(); }
            }
            private void require(boolean ok, String message) { if (!ok) throw new AssertionError(message); }
        }, config);
    }
}
