package com.spacechickenkiller.game;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.badlogic.gdx.scenes.scene2d.Stage;

/** A separate expedition screen: training and its saved progress remain owned by the tutorial. */
public final class RogueBattleScreen extends ScreenAdapter {
    private static final float W = RoguelikeWorld.VIEW_WIDTH, H = RoguelikeWorld.VIEW_HEIGHT, STEP = 1f / 120;
    private static final float REROLL_X = 650, REROLL_Y = 205, REROLL_W = 300, REROLL_H = 52;
    private static final Color CYAN = new Color(.35f, .88f, 1, 1);
    private final Main game;
    private final GameSettings settings;
    final RogueRun run;
    private final OrthographicCamera camera = new OrthographicCamera();
    private final FitViewport world = new FitViewport(W, H, camera);
    private final FitViewport hud = new FitViewport(W, H);
    private final ShapeRenderer shapes = new ShapeRenderer();
    private final SpriteBatch batch = new SpriteBatch();
    private final BossWarningOverlay bossWarning = new BossWarningOverlay();
    private final RogueArt art;
    private final Stage pauseSettingsStage;
    private final Texture pauseSettingsPixel;
    private final SettingsContent pauseSettingsContent;
    /** Shared visual only; RogueRun keeps all pickup collision, heal and drop rules. */
    private final Texture heartPickupTexture = sharedHeartPickupTexture();
    // Expedition UI uses the shared terminal-style face; BossWarningOverlay owns its
    // intentionally mixed alert typography separately.
    private final BitmapFont small = GameFonts.system(22), normal = GameFonts.system(29), title = GameFonts.system(56);
    private final Vector2 pointer = new Vector2();
    private final InputAdapter input;
    private float accumulator;
    private boolean navigationQueued, showingPauseSettings;

    public RogueBattleScreen(Main game) {
        this.game = game; settings = game.getSettings();
        NormalCharacter selectedCharacter = game.getSelectedCharacter();
        run = new RogueRun(System.nanoTime(), selectedCharacter);
        art = new RogueArt(selectedCharacter);
        pauseSettingsPixel = pixelTexture();
        pauseSettingsStage = new Stage(hud);
        pauseSettingsContent = new SettingsContent(settings, pauseSettingsPixel, 255f, 245f, 1090f, 330f, 1060f, 180f, 250f, 52f, true);
        pauseSettingsStage.addActor(pauseSettingsContent);
        pauseSettingsStage.getRoot().setVisible(false);
        camera.position.set(run.x, run.y, 0); camera.update();
        input = new InputAdapter() {
            @Override public boolean keyDown(int key) {
                if (navigationQueued) return true;
                if (showingPauseSettings) {
                    if (pauseSettingsContent.handleKeyDown(key)) return true;
                    if (key == Input.Keys.ESCAPE || key == settings.getKeyBinding(GameSettings.KeyBinding.PAUSE)) { hidePauseSettings(); return true; }
                    return true;
                }
                if (key == Input.Keys.ESCAPE || key == settings.getKeyBinding(GameSettings.KeyBinding.PAUSE)) {
                    run.togglePause(); accumulator = 0; return true;
                }
                // Upgrade selection is mouse-only so number-key movement bindings cannot select a card accidentally.
                return false;
            }
            @Override public boolean touchDown(int sx, int sy, int p, int button) {
                if (button != Input.Buttons.LEFT || navigationQueued || !inside(sx, sy)) return false;
                if (showingPauseSettings) {
                    hud.unproject(pointer.set(sx, sy));
                    if (hit(235, 180, 250, 52)) { hidePauseSettings(); return true; }
                    return pauseSettingsStage.touchDown(sx, sy, p, button);
                }
                if (run.state == RogueRun.State.PLAYING) { aim(sx, sy); return true; }
                hud.unproject(pointer.set(sx, sy));
                if (run.state == RogueRun.State.UPGRADE) {
                    if (hit(REROLL_X, REROLL_Y, REROLL_W, REROLL_H)) { run.rerollUpgrades(); return true; }
                    for (int i = 0; i < run.choices.size(); i++) {
                        if (hit(190 + i * 415, 285, 390, 280)) { run.choose(i); accumulator = 0; break; }
                    }
                } else if (run.state == RogueRun.State.PAUSED) {
                    if (hit(565, 435, 470, 65)) run.togglePause();
                    else if (hit(565, 365, 470, 65)) showPauseSettings();
                    else if (hit(565, 295, 470, 65)) navigate(true);
                    else if (hit(565, 215, 470, 65)) navigate(false);
                } else {
                    if (hit(565, 340, 470, 65)) navigate(true);
                    else if (hit(565, 245, 470, 65)) navigate(false);
                }
                return true;
            }
            @Override public boolean touchUp(int sx, int sy, int p, int button) {
                return showingPauseSettings && pauseSettingsStage.touchUp(sx, sy, p, button);
            }
            @Override public boolean touchDragged(int x, int y, int pointerIndex) {
                if (showingPauseSettings) return pauseSettingsStage.touchDragged(x, y, pointerIndex);
                if (run.state == RogueRun.State.PLAYING && inside(x, y)) aim(x, y);
                return true;
            }
        };
    }
    private void navigate(final boolean restart) {
        navigationQueued = true;
        Gdx.app.postRunnable(() -> game.setScreen(restart ? new RogueBattleScreen(game) : new MenuHubScreen(game)));
    }
    private void showPauseSettings() {
        if (run.state != RogueRun.State.PAUSED) return;
        showingPauseSettings = true;
        pauseSettingsContent.refreshFromSettings();
        pauseSettingsStage.getRoot().setVisible(true);
    }
    private void hidePauseSettings() {
        showingPauseSettings = false;
        pauseSettingsContent.cancelRebinding();
        pauseSettingsStage.getRoot().setVisible(false);
    }
    private boolean inside(int x, int y) {
        int bottom = Gdx.graphics.getHeight() - y;
        return x >= hud.getScreenX() && x < hud.getScreenX() + hud.getScreenWidth()
            && bottom >= hud.getScreenY() && bottom < hud.getScreenY() + hud.getScreenHeight();
    }
    private boolean hit(float x, float y, float w, float h) {
        return pointer.x >= x && pointer.x <= x + w && pointer.y >= y && pointer.y <= y + h;
    }
    private void aim(int x, int y) {
        world.unproject(pointer.set(x, y));
        run.angle = RoguelikeWorld.aimAngle(run.x, run.y, pointer.x, pointer.y);
    }
    private boolean held(GameSettings.KeyBinding key) { return Gdx.input.isKeyPressed(settings.getKeyBinding(key)); }
    @Override public void show() { Gdx.input.setInputProcessor(input); }
    @Override public void render(float delta) {
        if (navigationQueued) return;
        // The warning only keeps the Boss inactive; the player and current encounter continue to update.
        if (run.state == RogueRun.State.PLAYING) {
            accumulator += Math.min(delta, .1f);
            float mx = (held(GameSettings.KeyBinding.MOVE_RIGHT) ? 1 : 0) - (held(GameSettings.KeyBinding.MOVE_LEFT) ? 1 : 0);
            float my = (held(GameSettings.KeyBinding.MOVE_UP) ? 1 : 0) - (held(GameSettings.KeyBinding.MOVE_DOWN) ? 1 : 0);
            while (accumulator >= STEP && run.state == RogueRun.State.PLAYING) {
                run.update(STEP, mx, my, settings.isAutoFireEnabled() || held(GameSettings.KeyBinding.SHOOT), held(GameSettings.KeyBinding.ABILITY),
                    camera.position.x, camera.position.y, camera.viewportWidth, camera.viewportHeight, camera.zoom);
                accumulator -= STEP;
            }
            if (run.isBossWarningPending()) bossWarning.start();
        } else accumulator = 0;
        if (bossWarning.isActive() && bossWarning.update(delta)) {
            run.beginBossEncounter();
            accumulator = 0;
        }
        RoguelikeWorld.followCamera(camera, run.x, run.y, settings.isCameraLockEnabled(), delta);
        if (run.state == RogueRun.State.PLAYING && run.invulnerable > 1.1f && settings.getScreenShake() != GameSettings.ScreenShake.OFF) {
            float amount = settings.getScreenShake() == GameSettings.ScreenShake.HIGH ? 6 : 2;
            camera.position.x += (float)Math.sin(run.elapsed * 95) * amount;
        }
        camera.update();
        ScreenUtils.clear(.012f, .019f, .048f, 1);
        world.apply(); drawWorld();
        hud.apply(); drawHud();
        if (showingPauseSettings) { pauseSettingsStage.act(delta); pauseSettingsStage.draw(); }
        bossWarning.draw(shapes, batch, (OrthographicCamera)hud.getCamera());
    }
    private void drawWorld() {
        batch.setProjectionMatrix(camera.combined);
        batch.begin();
        art.exhaustTime(run.elapsed);
        art.background(batch, camera.position.x, camera.position.y);
        batch.end();

        shapes.setProjectionMatrix(camera.combined);
        blend();
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        RoguelikeWorld.drawForeground(shapes);
        for (RogueRun.Pickup p : run.pickups) {
            if (p.type == RogueRun.PickupType.HEART) continue;
            float pulse = 1 + .12f * sin(p.age * 5);
            if (p.type == RogueRun.PickupType.RUN_COIN) {
                shapes.setColor(1f, .65f, .12f, .16f);
                shapes.circle(p.x, p.y, 16 * pulse, 16);
                shapes.setColor(1f, .71f, .11f, 1f);
                shapes.circle(p.x, p.y, 8, 8);
                shapes.setColor(1f, .95f, .63f, 1f);
                shapes.triangle(p.x, p.y + 4.5f, p.x - 3.5f, p.y, p.x, p.y - 4.5f);
                shapes.triangle(p.x, p.y + 4.5f, p.x + 3.5f, p.y, p.x, p.y - 4.5f);
            } else {
                shapes.setColor(.2f, 1f, .7f, .15f);
                shapes.circle(p.x, p.y, 16 * pulse, 16);
                shapes.setColor(.3f, 1f, .73f, 1f);
                shapes.triangle(p.x, p.y + 8, p.x - 6, p.y, p.x + 6, p.y);
                shapes.triangle(p.x, p.y - 8, p.x - 6, p.y, p.x + 6, p.y);
                shapes.setColor(.8f, 1f, .9f, 1f); shapes.triangle(p.x, p.y + 6, p.x - 4, p.y, p.x, p.y);
            }
        }
        shapes.end();

        batch.begin();
        batch.setColor(Color.WHITE);
        for (RogueRun.Pickup p : run.pickups) if (p.type == RogueRun.PickupType.HEART) drawHeartPickup(p);
        // Group by texture so crowded waves do not require one texture switch per ship.
        for (RogueRun.Kind kind : RogueRun.Kind.values()) {
            for (RogueRun.Enemy e : run.enemies) {
                if (e.kind == kind && e.warning <= 0) art.enemy(batch, e, run.x, run.y);
            }
        }
        if (run.invulnerable <= 0 || (int)(run.invulnerable * 12) % 2 == 0)
        art.player(batch, run);
        batch.end();

        blend();
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        if (run.rank(RogueRun.Upgrade.WINGMAN_DRONE) > 0) {
            float orbit = run.elapsed * 1.7f;
            float dx = (float)Math.cos(orbit) * 58f, dy = (float)Math.sin(orbit) * 58f;
            shapes.setColor(.18f, .82f, 1f, .22f); shapes.circle(run.x + dx, run.y + dy, 17f, 16);
            shapes.setColor(.72f, .96f, 1f, 1f); shapes.circle(run.x + dx, run.y + dy, 8f, 12);
        }
        for (RogueRun.Enemy e : run.enemies) {
            if (e.warning > 0) {
                shapes.setColor(1, .3f, .15f, .22f); shapes.circle(e.x, e.y, 9, 12);
            } else if (e.hp < e.maxHp) {
                float barY = e.y + e.radius * 1.4f + 6;
                shapes.setColor(.08f, .02f, .07f, .9f);
                shapes.rect(e.x - e.radius, barY, e.radius * 2, 4);
                shapes.setColor(1, .3f, .4f, 1);
                shapes.rect(e.x - e.radius, barY, e.radius * 2 * Math.max(0, e.hp / e.maxHp), 4);
            }
        }
        for (RogueRun.RocketSmoke smoke : run.rocketSmoke) {
            float alpha = Math.max(0f, 1f - smoke.age / RogueRun.RocketSmoke.LIFETIME);
            shapes.setColor(.02f, .025f, .04f, alpha * .68f);
            shapes.rect(smoke.x - 3f, smoke.y - 3f, 6f, 6f);
        }
        // Projectiles stay above the detailed hulls and use contrasting core/glow colors.
        for (RogueRun.Shot shot : run.shots) {
            if (shot.type == RogueRun.ProjectileType.CRIMSON_ROCKET) continue;
            if (shot.hostile) {
                shapes.setColor(1, .16f, .3f, .2f); shapes.circle(shot.x, shot.y, 11, 12);
                shapes.setColor(1, .25f, .35f, 1); shapes.circle(shot.x, shot.y, 6, 12);
                shapes.setColor(1, .88f, .7f, 1); shapes.circle(shot.x, shot.y, 2.5f, 8);
            } else {
                shapes.setColor(.15f, .8f, 1, .24f); shapes.circle(shot.x, shot.y, 8, 12);
                float length = (float)Math.sqrt(shot.vx * shot.vx + shot.vy * shot.vy);
                if (length > 0) {
                    shapes.setColor(CYAN);
                    shapes.rectLine(shot.x - shot.vx / length * 12, shot.y - shot.vy / length * 12, shot.x, shot.y, 3);
                }
                shapes.setColor(.83f, .97f, 1, 1); shapes.circle(shot.x, shot.y, 3, 8);
            }
        }
        shapes.end();
        batch.begin();
        batch.setColor(Color.WHITE);
        for (RogueRun.Shot shot : run.shots) if (shot.type == RogueRun.ProjectileType.CRIMSON_ROCKET) art.rocket(batch, shot);
        batch.end();
        shapes.begin(ShapeRenderer.ShapeType.Line);
        for (RogueRun.Enemy e : run.enemies) if (run.isBossPhaseShifting(e)) {
            float pulse = e.radius * 1.45f + 9f * sin(run.elapsed * 9f);
            boolean enrage = run.bossPhase(e) == 4;
            shapes.setColor(enrage ? 1f : .18f, enrage ? .22f : .92f, enrage ? .12f : 1f, .9f);
            shapes.circle(e.x, e.y, pulse, 40);
            shapes.setColor(1f, .28f, .18f, .58f);
            shapes.circle(e.x, e.y, pulse + 13f, 40);
        }
        for (RogueRun.Enemy e : run.enemies) if (e.warning > 0) {
            shapes.setColor(1, .45f, .24f, .85f);
            shapes.circle(e.x, e.y, e.radius * 1.3f + 15 + 5 * sin(e.warning * 15), 32);
        }
        for (RogueRun.Effect e : run.effects) {
            shapes.setColor(e.hurt ? Color.SCARLET : CYAN);
            shapes.circle(e.x, e.y, 8 + (.45f - e.life) * 65, 20);
        }
        shapes.end();
        if (settings.isDamageNumbersEnabled()) {
            batch.begin();
            for (RogueRun.Effect e : run.effects) if (!e.hurt) {
                small.setColor(CYAN); small.draw(batch, "" + e.damage, e.x, e.y + 28 + (.45f - e.life) * 35);
            }
            batch.end();
        }
        Gdx.gl.glDisable(GL20.GL_BLEND);
    }
    private void blend() {
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
    }
    private void drawHud() {
        shapes.setProjectionMatrix(hud.getCamera().combined);
        Gdx.gl.glEnable(GL20.GL_BLEND); Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        rect(25, 785, 480, 90, .02f, .05f, .1f, .94f);
        rect(1115, 785, 460, 90, .02f, .05f, .1f, .94f);
        rect(25, 65, 1550, 10, .04f, .14f, .2f, 1);
        rect(25, 65, 1550 * Math.min(1, run.xp / (float)run.xpNeeded()), 10, .3f, 1, .73f, 1);
        for (int i = 0; i < run.maxHp; i++) rect(45 + i * 32, 803, 23, 13, i < run.hp ? 1 : .2f, .25f, .4f, 1);
        if (settings.isDamageFlashEnabled() && run.invulnerable > 1.1f && run.state == RogueRun.State.PLAYING)
            rect(0, 0, W, H, 1, .1f, .1f, .12f);
        for (RogueRun.Enemy e : run.enemies) if (e.kind == RogueRun.Kind.BOSS) {
            rect(535, 808, 530, 12, .2f, .05f, .1f, 1);
            rect(535, 808, 530 * Math.max(0, e.hp / e.maxHp), 12, 1, .25f, .38f, 1);
        }
        if (run.state != RogueRun.State.PLAYING) {
            rect(0, 0, W, H, .005f, .012f, .035f, .88f);
            if (run.state == RogueRun.State.UPGRADE) {
                hud.unproject(pointer.set(Gdx.input.getX(), Gdx.input.getY()));
                for (int i = 0; i < run.choices.size(); i++) {
                    RogueRun.Upgrade upgrade = run.choices.get(i);
                    upgradePanel(190 + i * 415, 285, 390, 280, upgrade.rarity, hit(190 + i * 415, 285, 390, 280));
                }
                rerollButton(hit(REROLL_X, REROLL_Y, REROLL_W, REROLL_H), run.canReroll());
            }
            else {
                if (run.state == RogueRun.State.PAUSED && showingPauseSettings) {
                    panel(190, 145, 1220, 600); panel(235, 180, 250, 52);
                } else {
                    if (run.state == RogueRun.State.PAUSED) { panel(565, 435, 470, 65); panel(565, 365, 470, 65); panel(565, 295, 470, 65); panel(565, 215, 470, 65); }
                    else { panel(565, 340, 470, 65); panel(565, 245, 470, 65); }
                }
            }
        }
        shapes.end();
        batch.setProjectionMatrix(hud.getCamera().combined); batch.begin();
        if (run.state == RogueRun.State.PLAYING) {
            text(normal, "EXPEDITION  /  SECTOR " + run.sector(), 45, 858, CYAN);
            text(normal, clock() + "   |   " + run.kills + " ELIMINATED", 1140, 858, Color.WHITE);
            text(small, "BARRAGE [" + key(GameSettings.KeyBinding.ABILITY) + "]  " + (run.abilityCooldown <= 0 ? "READY" : (int)Math.ceil(run.abilityCooldown) + "s"), 1140, 820, CYAN);
            text(small, "RUN COINS  " + run.runCoins, 1140, 786, new Color(1f, .71f, .11f, 1f));
            text(small, "LV " + run.level + "    " + run.xp + " / " + run.xpNeeded() + " XP", 25, 105, Color.WHITE);
            text(small, "Click / drag to aim   |   " + key(GameSettings.KeyBinding.SHOOT) + " fire   |   ESC pause", 670, 42, CYAN);
            text(small, "MOVE " + key(GameSettings.KeyBinding.MOVE_UP) + "/" + key(GameSettings.KeyBinding.MOVE_LEFT) + "/" + key(GameSettings.KeyBinding.MOVE_DOWN) + "/" + key(GameSettings.KeyBinding.MOVE_RIGHT), 25, 42, CYAN);
            boolean bossAlive = false;
            for (RogueRun.Enemy e : run.enemies) if (e.kind == RogueRun.Kind.BOSS) {
                bossAlive = true; String phase = run.bossPhase(e) == 4 ? "ENRAGED" : "PHASE " + run.bossPhase(e); centered(small, "BROOD COMMANDER  /  " + (run.isBossPhaseShifting(e) ? "PHASE SHIFT" : phase) + (e.warning > 0 ? "  /  INCOMING" : ""), 845, Color.SALMON);
                // Always point toward the boss, even while it is outside the camera.
                float dx = e.x - camera.position.x, dy = e.y - camera.position.y;
                float scale = Math.max(Math.abs(dx) / 690, Math.abs(dy) / 280);
                if (scale > 1) text(small, "BOSS", W / 2 + dx / scale - 25, H / 2 + dy / scale, Color.SALMON);
            }
            if (!bossAlive) centered(small, "COMMANDER ARRIVES IN " + Math.max(0, (int)Math.ceil(RogueRun.BOSS_TIME - run.elapsed)) + "s", 750, CYAN);
            if (run.elapsed < 8) centered(normal, "Collect green crystals. Upgrade. Survive the commander.", 690, Color.WHITE);
        } else if (run.state == RogueRun.State.UPGRADE) {
            centered(title, "CHOOSE YOUR UPGRADE", 690, CYAN);
            centered(normal, "LEVEL " + run.level + "  /  Combat is paused", 620, Color.WHITE);
            for (int i = 0; i < run.choices.size(); i++) {
                RogueRun.Upgrade u = run.choices.get(i); float x = 215 + i * 415;
                Color rarityColor = rarityColor(u.rarity);
                text(small, "0" + (i + 1) + "  /  FLIGHT SYSTEM", x, 530, rarityColor);
                text(normal, u.title.toUpperCase(), x, 476, Color.WHITE);
                text(small, u.rarity.label, x, 443, rarityColor);
                small.setColor(.7f, .8f, .88f, 1); small.draw(batch, u.description, x, 408, 340, Align.left, true);
                String rankText = u == RogueRun.Upgrade.REPAIR ? "RESTORE 2 HEARTS" : u.limit == 1 ? "UNLOCK" : "RANK " + run.rank(u) + " -> " + (run.rank(u) + 1);
                text(small, rankText, x, 334, rarityColor);
                text(small, "CLICK TO EQUIP", x, 305, Color.WHITE);
            }
            Color gold = new Color(1f, .71f, .11f, 1f);
            centered(normal, run.nextRerollCost() == 0 ? "REROLL - FREE" : "REROLL - " + run.nextRerollCost(), 238, run.canReroll() ? gold : new Color(.42f, .31f, .14f, 1f));
            if (run.freeRerollsRemaining() > 0) centered(small, run.freeRerollsRemaining() + " FREE REROLL" + (run.freeRerollsRemaining() == 1 ? "" : "S"), 184, gold);
            else if (!run.canReroll()) centered(small, "NOT ENOUGH RUN COINS", 184, new Color(.85f, .35f, .24f, 1f));
            centered(small, "RUN COINS  " + run.runCoins, 152, gold);
        } else if (showingPauseSettings) {
            centered(title, "SETTINGS", 625, CYAN);
            centered(small, "Changes apply immediately to Normal, Training, and Expedition.", 585, Color.WHITE);
            text(small, "< BACK", 300, 213, CYAN);
        } else {
            boolean paused = run.state == RogueRun.State.PAUSED;
            centered(title, paused ? "FLIGHT PAUSED" : run.state == RogueRun.State.WON ? "SECTOR SECURED" : "SHIP LOST", 670, CYAN);
            centered(normal, clock() + "   /   " + run.kills + " kills   /   Level " + run.level, 580, Color.WHITE);
            centered(small, paused ? "Restart begins a new expedition with fresh upgrades." : "Every expedition starts with a fresh ship and upgrade roll.", 535, CYAN);
            if (paused) centered(normal, "RESUME", 478, Color.WHITE);
            if (paused) centered(normal, "SETTINGS", 408, Color.WHITE);
            centered(normal, "NEW EXPEDITION", paused ? 338 : 383, Color.WHITE);
            centered(normal, "MAIN MENU", paused ? 258 : 288, Color.WHITE);
        }
        batch.end(); Gdx.gl.glDisable(GL20.GL_BLEND);
    }
    private String key(GameSettings.KeyBinding b) { return Input.Keys.toString(settings.getKeyBinding(b)); }
    private Texture sharedHeartPickupTexture() {
        Texture texture = new Texture(Gdx.files.internal("art/shared/pickups/heart_pickup.png"), true);
        texture.setFilter(Texture.TextureFilter.MipMapLinearLinear, Texture.TextureFilter.Linear);
        return texture;
    }
    private Texture pixelTexture() {
        Pixmap pixmap = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        pixmap.setColor(Color.WHITE); pixmap.fill();
        Texture texture = new Texture(pixmap); pixmap.dispose();
        return texture;
    }
    /** A visual-only 0.96x–1.04x idle pulse; RogueRun.Pickup remains unchanged. */
    private void drawHeartPickup(RogueRun.Pickup pickup) {
        float size = 64f * (.96f + .04f * sin(pickup.age * 4f));
        batch.draw(heartPickupTexture, pickup.x - size * .5f, pickup.y - size * .5f, size, size);
    }
    private String clock() { int seconds = (int)run.elapsed; return String.format(java.util.Locale.ROOT, "%02d:%02d", seconds / 60, seconds % 60); }
    private void rect(float x, float y, float w, float h, float r, float g, float b, float a) { shapes.setColor(r, g, b, a); shapes.rect(x, y, w, h); }
    private void panel(float x, float y, float w, float h) {
        rect(x, y, w, h, .04f, .12f, .2f, 1); rect(x, y + h - 3, w, 3, .35f, .88f, 1, 1);
    }
    private void upgradePanel(float x, float y, float w, float h, RogueRun.Rarity rarity, boolean hover) {
        Color color = rarityColor(rarity);
        float glow = hover ? 1f : .72f;
        rect(x, y, w, h, .04f, .12f, .2f, .98f);
        rect(x, y + h - 4, w, 4, color.r, color.g, color.b, glow);
        rect(x, y, 2, h, color.r, color.g, color.b, glow * .72f);
        rect(x + w - 2, y, 2, h, color.r, color.g, color.b, glow * .72f);
        if (rarity == RogueRun.Rarity.LEGENDARY) {
            float pulse = .45f + .18f * (1f + sin(run.elapsed * 3f));
            rect(x - 3, y - 3, w + 6, 2, color.r, color.g, color.b, pulse);
            rect(x - 3, y + h + 1, w + 6, 2, color.r, color.g, color.b, pulse);
        }
    }
    private void rerollButton(boolean hover, boolean enabled) {
        float glow = enabled ? (hover ? 1f : .72f) : .3f;
        rect(REROLL_X, REROLL_Y, REROLL_W, REROLL_H, .04f, .09f, .16f, .98f);
        rect(REROLL_X, REROLL_Y + REROLL_H - 3, REROLL_W, 3, 1f, .71f, .11f, glow);
        rect(REROLL_X, REROLL_Y, 2, REROLL_H, 1f, .71f, .11f, glow);
        rect(REROLL_X + REROLL_W - 2, REROLL_Y, 2, REROLL_H, 1f, .71f, .11f, glow);
    }
    private Color rarityColor(RogueRun.Rarity rarity) { return new Color(rarity.r, rarity.g, rarity.b, 1f); }
    private void text(BitmapFont f, String s, float x, float y, Color color) { f.setColor(color); f.draw(batch, s, x, y); }
    private void centered(BitmapFont f, String s, float y, Color color) { f.setColor(color); f.draw(batch, s, 0, y, W, Align.center, false); }
    private static float sin(float x) { return (float)Math.sin(x); }
    @Override public void resize(int w, int h) { world.update(w, h, false); hud.update(w, h, true); }
    @Override public void pause() { run.pause(); accumulator = 0; }
    @Override public void hide() { if (Gdx.input.getInputProcessor() == input) Gdx.input.setInputProcessor(null); }
    @Override public void dispose() { bossWarning.dispose(); art.dispose(); pauseSettingsContent.disposeContent(); pauseSettingsStage.dispose(); pauseSettingsPixel.dispose(); heartPickupTexture.dispose(); shapes.dispose(); batch.dispose(); small.dispose(); normal.dispose(); title.dispose(); }
}
