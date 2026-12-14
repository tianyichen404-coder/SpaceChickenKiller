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
    static final int BOSS_INDICATOR_FONT_SIZE = 40;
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
    private final GameplayProjectileArt projectileArt;
    private final PickupArt pickupArt = new PickupArt();
    private final Stage pauseSettingsStage;
    private final Texture pauseSettingsPixel;
    private final SettingsContent pauseSettingsContent;
    // Expedition UI uses the shared terminal-style face; BossWarningOverlay owns its
    // intentionally mixed alert typography separately.
    private final BitmapFont small = GameFonts.system(22), normal = GameFonts.system(29), title = GameFonts.system(56);
    private final BitmapFont bossIndicatorFont = GameFonts.system(BOSS_INDICATOR_FONT_SIZE);
    private final Vector2 pointer = new Vector2();
    private final InputAdapter input;
    private float accumulator;
    private boolean navigationQueued, showingPauseSettings;
    private RogueRun.State previousState = RogueRun.State.PLAYING;
    private int observedMissileLaunchEvents, observedPixelShootEvents, observedXpPickupEvents, observedEmpPickupEvents, observedScoutDeathEvents,
        observedGunnerDeathEvents, observedTankDeathEvents;

    private final DailyFlight daily;
    private String dailyResult = "";
    public RogueBattleScreen(Main game) { this(game, null); }
    RogueBattleScreen(Main game, DailyFlight daily) {
        this.daily = daily;
        this.game = game; settings = game.getSettings();
        NormalCharacter selectedCharacter = daily == null ? game.getSelectedCharacter() : daily.pilot;
        run = daily == null ? new RogueRun(System.nanoTime(), selectedCharacter) : daily.start();
        art = new RogueArt(selectedCharacter);
        projectileArt = new GameplayProjectileArt();
        pauseSettingsPixel = pixelTexture();
        pauseSettingsStage = new Stage(hud);
        pauseSettingsContent = new SettingsContent(settings, pauseSettingsPixel, 255f, 245f, 1090f, 330f, 1060f, 180f, 250f, 52f, true);
        pauseSettingsStage.addActor(pauseSettingsContent);
        UiClickSound.attach(pauseSettingsStage, game.getAudio());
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
                    if (hit(235, 180, 250, 52)) { game.getAudio().playUiClick(); hidePauseSettings(); return true; }
                    return pauseSettingsStage.touchDown(sx, sy, p, button);
                }
                if (run.state == RogueRun.State.PLAYING) { aim(sx, sy); return true; }
                hud.unproject(pointer.set(sx, sy));
                if (run.state == RogueRun.State.UPGRADE) {
                    if (RogueUpgradeOverlay.rerollAt(pointer.x, pointer.y)) { game.getAudio().playUiClick(); run.rerollUpgrades(); return true; }
                    int choice = RogueUpgradeOverlay.choiceAt(pointer.x, pointer.y, run.choices.size());
                    if (choice >= 0) { game.getAudio().playUiClick(); run.choose(choice); accumulator = 0; }
                } else if (run.state == RogueRun.State.PAUSED) {
                    if (hit(565, 435, 470, 65)) { game.getAudio().playUiClick(); run.togglePause(); }
                    else if (hit(565, 365, 470, 65)) { game.getAudio().playUiClick(); showPauseSettings(); }
                    else if (hit(565, 295, 470, 65)) { game.getAudio().playUiClick(); navigate(true); }
                    else if (hit(565, 215, 470, 65)) { game.getAudio().playUiClick(); navigate(false); }
                } else {
                    if (hit(565, 340, 470, 65)) { game.getAudio().playUiClick(); navigate(true); }
                    else if (hit(565, 245, 470, 65)) { game.getAudio().playUiClick(); navigate(false); }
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
            @Override public boolean mouseMoved(int x, int y) {
                return showingPauseSettings && pauseSettingsStage.mouseMoved(x, y);
            }
        };
    }
    private void navigate(final boolean restart) {
        navigationQueued = true;
        Gdx.app.postRunnable(() -> game.setScreen(restart ? new RogueBattleScreen(game, daily == null ? null :
            new DailyFlight(daily.date, daily.pilot, Gdx.app.getPreferences("space-chicken-killer-daily"))) : new MenuHubScreen(game)));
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
    @Override public void show() { game.getAudio().startRoguelikeMusic(run.isBossEncounterActive()); Gdx.input.setInputProcessor(input); }
    private int observedHatchlingExplosionEvents;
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
            playPendingWeaponSounds();
            if (run.isBossWarningPending() && !bossWarning.isActive()) {
                bossWarning.start();
                game.getAudio().startBossWarning();
            }
        } else accumulator = 0;
        if (run.state == RogueRun.State.LOST && previousState != RogueRun.State.LOST)
            game.getAudio().playPlayerShipExplosion();
        game.getAudio().syncHatchlings(run.state == RogueRun.State.LOST || run.state == RogueRun.State.WON ? java.util.Collections.emptyList() : run.bossHatchlings,
            run.state == RogueRun.State.PLAYING);
        game.getAudio().playHatchlingExplosions(run.hatchlingExplosionEvents - observedHatchlingExplosionEvents);
        observedHatchlingExplosionEvents = run.hatchlingExplosionEvents;
        if (previousState != run.state && (run.state == RogueRun.State.WON || run.state == RogueRun.State.LOST)) {
            if (daily != null) dailyResult = daily.finish(run);
            if (run.state == RogueRun.State.WON) game.getAudio().playSectorClear();
        }
        previousState = run.state;
        if (bossWarning.isActive()) game.getAudio().setWarningPaused(run.state != RogueRun.State.PLAYING);
        if (bossWarning.isActive() && run.state == RogueRun.State.PLAYING) {
            game.getAudio().updateBossWarningVolume();
            if (bossWarning.update(delta)) {
                game.getAudio().stopBossWarning();
                run.beginBossEncounter();
                accumulator = 0;
            }
        }
        game.getAudio().startRoguelikeMusic(run.isBossEncounterActive());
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
    private int observedBossLockReleaseEvents;
    private int observedNovaBurstEvents;
    private void playPendingWeaponSounds() {
        if (run.novaBurstEvents > observedNovaBurstEvents) game.getAudio().playNovaBurst();
        observedNovaBurstEvents = run.novaBurstEvents;
        if (run.bossTargetLockAttack.completedEvents > observedBossLockReleaseEvents)
            game.getAudio().playBossLockRelease();
        observedBossLockReleaseEvents = run.bossTargetLockAttack.completedEvents;
        int pending = run.missileLaunchEvents - observedMissileLaunchEvents;
        if (pending > 0) game.getAudio().playMissileLaunches(pending);
        observedMissileLaunchEvents = run.missileLaunchEvents;
        pending = run.pixelShootEvents - observedPixelShootEvents;
        if (pending > 0) game.getAudio().playPixelShoots(pending);
        observedPixelShootEvents = run.pixelShootEvents;
        pending = run.xpPickupEvents - observedXpPickupEvents;
        if (pending > 0) game.getAudio().playXpPickups(pending);
        observedXpPickupEvents = run.xpPickupEvents;
        pending = run.pickupBuffs.empPickupEvents() - observedEmpPickupEvents;
        if (pending > 0) game.getAudio().playEmpPickups(pending);
        observedEmpPickupEvents = run.pickupBuffs.empPickupEvents();
        pending = run.scoutDeathEvents - observedScoutDeathEvents;
        if (pending > 0) game.getAudio().playChickenScoutDeaths(pending);
        observedScoutDeathEvents = run.scoutDeathEvents;
        pending = run.gunnerDeathEvents - observedGunnerDeathEvents;
        if (pending > 0) game.getAudio().playChickenGunnerDeaths(pending);
        observedGunnerDeathEvents = run.gunnerDeathEvents;
        pending = run.tankDeathEvents - observedTankDeathEvents;
        if (pending > 0) game.getAudio().playChickenTankDeaths(pending);
        observedTankDeathEvents = run.tankDeathEvents;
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
        shapes.end();
        pickupArt.drawRoguelikeProceduralPass(shapes, run.pickups);

        batch.begin();
        batch.setColor(Color.WHITE);
        pickupArt.drawRoguelikeSpritePass(batch, run.pickups);
        for (TankDeath death : run.tankDeaths) art.tankDeath(batch, death, run.elapsed);
        // Group by texture so crowded waves do not require one texture switch per ship.
        for (RogueRun.Kind kind : RogueRun.Kind.values()) {
            for (RogueRun.Enemy e : run.enemies) {
                if (e.kind == kind && e.warning <= 0) art.enemy(batch, e, run.x, run.y);
            }
        }
        for (BossHatchling hatchling : run.bossHatchlings)
            art.bossHatchling(batch, hatchling, settings.isDamageFlashEnabled());
        for (BossEggProjectile egg : run.bossEggs)
            projectileArt.drawEnemyProjectile(batch, egg.x, egg.y, run.elapsed,
                GameplayProjectileArt.ENEMY_PROJECTILE_DISPLAY_SCALE);
        if (run.invulnerable <= 0 || (int)(run.invulnerable * 12) % 2 == 0)
        {
            if (run.state != RogueRun.State.LOST)
                game.campaign().trail().draw(batch, pauseSettingsPixel, run.x, run.y, run.angle, 1f, run.elapsed);
            art.player(batch, run);
        }
        batch.end();

        blend();
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        if (run.rank(RogueRun.Upgrade.WINGMAN_DRONE) > 0) {
            float orbit = run.elapsed * 1.7f;
            float dx = (float)Math.cos(orbit) * 58f, dy = (float)Math.sin(orbit) * 58f;
            shapes.setColor(.18f, .82f, 1f, .22f); shapes.circle(run.x + dx, run.y + dy, 17f, 16);
            shapes.setColor(.72f, .96f, 1f, 1f); shapes.circle(run.x + dx, run.y + dy, 8f, 12);
        }
        PickupEffectArt.draw(shapes, run.pickupBuffs, run.x, run.y, run.elapsed);
        for (RogueRun.Enemy e : run.enemies) {
            if (e.warning > 0) {
                shapes.setColor(1, .3f, .15f, .22f); shapes.circle(e.x, e.y, 9, 12);
            } else if (e.hp > 0f && (e.hp < e.maxHp || e.tankShield != null)) {
                float barY = e.y + e.radius * 1.4f + 6;
                shapes.setColor(.08f, .02f, .07f, .9f);
                shapes.rect(e.x - e.radius, barY, e.radius * 2, 4);
                shapes.setColor(e.kind == RogueRun.Kind.BOSS ? BossPhaseHudColors.forPhase(run.bossPhase(e)) : new Color(1, .3f, .4f, 1));
                shapes.rect(e.x - e.radius, barY, e.radius * 2 * Math.max(0, e.hp / e.maxHp), 4);
                if (e.tankShield != null) {
                    shapes.setColor(.08f, .18f, .25f, .95f); shapes.rect(e.x - e.radius, barY - 6f, e.radius * 2, 4f);
                    shapes.setColor(.55f, .85f, 1f, 1f); shapes.rect(e.x - e.radius, barY - 6f, e.radius * 2 * e.tankShield.fraction(), 4f);
                }
            }
        }
        for (BossHatchling hatchling : run.bossHatchlings) {
            if (hatchling.hp <= 0f) continue;
            float barY = hatchling.y + BossHatchling.RADIUS + 11f;
            shapes.setColor(.08f, .02f, .07f, .9f); shapes.rect(hatchling.x - 25f, barY, 50f, 4f);
            shapes.setColor(.24f, .94f, .72f, 1f); shapes.rect(hatchling.x - 25f, barY, 50f * hatchling.healthFraction(), 4f);
            float fuse = hatchling.fuseProgress();
            if (fuse > 0f) {
                float ring = 23f + fuse * 11f;
                shapes.setColor(.76f + fuse * .24f, 1f, .18f, .30f + fuse * .45f);
                for (int i = 0; i < 12; i++) {
                    double markerAngle = i * Math.PI / 6d;
                    shapes.circle(hatchling.x + (float)Math.cos(markerAngle) * ring,
                        hatchling.y + (float)Math.sin(markerAngle) * ring, 2f + fuse * 1.5f, 6);
                }
            }
        }
        for (BossEggProjectile egg : run.bossEggs) if (egg.cracking) {
            float progress = RogueRun.clamp(egg.crackAge / BossEggProjectile.CRACK_DURATION, 0f, 1f);
            float radius = 15f + progress * 13f;
            shapes.setColor(1f, .88f, .48f, 1f - progress);
            for (int i = 0; i < 8; i++) {
                double markerAngle = i * Math.PI / 4d;
                shapes.circle(egg.x + (float)Math.cos(markerAngle) * radius,
                    egg.y + (float)Math.sin(markerAngle) * radius, 2.5f, 6);
            }
        }
        for (RogueRun.BossExplosion explosion : run.bossExplosions) {
            float progress = RogueRun.clamp(explosion.age / RogueRun.BossExplosion.LIFETIME, 0f, 1f);
            float radius = BossHatchling.EXPLOSION_RADIUS * (.25f + progress * .75f);
            shapes.setColor(.32f, 1f, .12f, (1f - progress) * .20f); shapes.circle(explosion.x, explosion.y, radius, 40);
            shapes.setColor(1f, .82f, .18f, (1f - progress) * .42f); shapes.circle(explosion.x, explosion.y, radius * .57f, 32);
            shapes.setColor(1f, 1f, .82f, (1f - progress) * .72f); shapes.circle(explosion.x, explosion.y, radius * .22f, 24);
        }
        for (RogueRun.RocketSmoke smoke : run.rocketSmoke) {
            float alpha = Math.max(0f, 1f - smoke.age / RogueRun.RocketSmoke.LIFETIME);
            shapes.setColor(.02f, .025f, .04f, alpha * .68f);
            shapes.rect(smoke.x - 3f, smoke.y - 3f, 6f, 6f);
        }
        // Upgrade/ability projectiles retain their existing generic expedition material.
        for (RogueRun.Shot shot : run.shots) if (!shot.hostile
                && shot.type != RogueRun.ProjectileType.DEFAULT_BOLT
                && shot.type != RogueRun.ProjectileType.CRIMSON_ROCKET
                && shot.type != RogueRun.ProjectileType.CRIMSON_ABILITY_ROCKET) {
            shapes.setColor(.15f, .8f, 1, .24f); shapes.circle(shot.x, shot.y, 8, 12);
            float length = (float)Math.sqrt(shot.vx * shot.vx + shot.vy * shot.vy);
            if (length > 0) {
                shapes.setColor(CYAN);
                shapes.rectLine(shot.x - shot.vx / length * 12, shot.y - shot.vy / length * 12, shot.x, shot.y, 3);
            }
            shapes.setColor(.83f, .97f, 1, 1); shapes.circle(shot.x, shot.y, 3, 8);
        }
        shapes.end();
        batch.begin();
        batch.setColor(Color.WHITE);
        for (RogueRun.Shot shot : run.shots) {
            if (shot.type == RogueRun.ProjectileType.CRIMSON_ROCKET
                    || shot.type == RogueRun.ProjectileType.CRIMSON_ABILITY_ROCKET) art.rocket(batch, shot);
            else if (shot.hostile) projectileArt.drawEnemyProjectile(batch, shot.x, shot.y, run.elapsed,
                GameplayProjectileArt.ENEMY_PROJECTILE_DISPLAY_SCALE);
            else if (shot.type == RogueRun.ProjectileType.DEFAULT_BOLT)
                projectileArt.drawFriendlyProjectile(batch, shot.x, shot.y, shot.vx, shot.vy, run.elapsed);
        }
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
        drawBossTargetLockReticle();
        if (settings.isDamageNumbersEnabled()) {
            batch.begin();
            for (RogueRun.Effect e : run.effects) if (!e.hurt) {
                small.setColor(CYAN); small.draw(batch, "" + e.damage, e.x, e.y + 28 + (.45f - e.life) * 35);
            }
            batch.end();
        }
        Gdx.gl.glDisable(GL20.GL_BLEND);
    }
    private void drawBossTargetLockReticle() {
        NormalBossTargetLockAttack attack = run.bossTargetLockAttack;
        if (!attack.active) return;
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        float pulse = .5f + .5f * sin(run.elapsed * (attack.tracking ? 8f : 15f));
        float radius = (attack.tracking ? 38f : 42f) + pulse * 5f;
        drawTargetLockMarks(attack.targetX, attack.targetY, radius + 3f, 5f, .024f, .063f, .12f, .92f);
        boolean confirmationFlash = !attack.tracking && attack.lockedElapsed <= .12f;
        if (attack.tracking) drawTargetLockMarks(attack.targetX, attack.targetY, radius, 3f, 1f, .847f, .29f, .96f);
        else if (confirmationFlash) drawTargetLockMarks(attack.targetX, attack.targetY, radius, 4f, 1f, 1f, 1f, 1f);
        else drawTargetLockMarks(attack.targetX, attack.targetY, radius, 4f, 1f, .624f, .18f, 1f);
        if (!attack.tracking) {
            shapes.setColor(1f, .97f, .82f, 1f);
            shapes.rect(attack.targetX - 13f, attack.targetY - 1.5f, 9f, 3f); shapes.rect(attack.targetX + 4f, attack.targetY - 1.5f, 9f, 3f);
            shapes.rect(attack.targetX - 1.5f, attack.targetY - 13f, 3f, 9f); shapes.rect(attack.targetX - 1.5f, attack.targetY + 4f, 3f, 9f);
        }
        shapes.end();
    }
    private void drawTargetLockMarks(float x,float y,float radius,float thickness,float red,float green,float blue,float alpha) {
        shapes.setColor(red,green,blue,alpha);
        shapes.rect(x-radius-11f,y-thickness/2f,19f,thickness); shapes.rect(x+radius-8f,y-thickness/2f,19f,thickness);
        shapes.rect(x-thickness/2f,y-radius-11f,thickness,19f); shapes.rect(x-thickness/2f,y+radius-8f,thickness,19f);
        for(int i=0;i<16;i++){double markerAngle=i*Math.PI/8d;shapes.circle(x+(float)Math.cos(markerAngle)*radius,y+(float)Math.sin(markerAngle)*radius,thickness*.72f,6);}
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
        rect(1305, 92, 270, 76, .02f, .05f, .1f, .94f);
        rect(25, 65, 1550, 10, .04f, .14f, .2f, 1);
        rect(25, 65, 1550 * Math.min(1, run.xp / (float)run.xpNeeded()), 10, .3f, 1, .73f, 1);
        for (int i = 0; i < run.maxHp; i++) rect(45 + i * 32, 803, 23, 13, i < run.hp ? 1 : .2f, .25f, .4f, 1);
        if (settings.isDamageFlashEnabled() && run.invulnerable > 1.1f && run.state == RogueRun.State.PLAYING)
            rect(0, 0, W, H, 1, .1f, .1f, .12f);
        for (RogueRun.Enemy e : run.enemies) if (e.kind == RogueRun.Kind.BOSS) {
            rect(535, 808, 530, 12, .2f, .05f, .1f, 1);
            Color bossBarColor = BossPhaseHudColors.forPhase(run.bossPhase(e));
            rect(535, 808, 530 * Math.max(0, e.hp / e.maxHp), 12,
                bossBarColor.r, bossBarColor.g, bossBarColor.b, 1);
        }
        if (run.state != RogueRun.State.PLAYING) {
            if (run.state == RogueRun.State.UPGRADE) {
                hud.unproject(pointer.set(Gdx.input.getX(), Gdx.input.getY()));
                RogueUpgradeOverlay.drawShapes(shapes, run, pointer.x, pointer.y);
            }
            else {
                rect(0, 0, W, H, .005f, .012f, .035f, .88f);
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
            text(normal, daily == null ? "EXPEDITION  /  SECTOR " + run.sector() : "DAILY  /  " + DailyFlight.score(run) + " PTS", 45, 858, CYAN);
            text(normal, clock() + "   |   " + run.kills + " ELIMINATED", 1140, 858, Color.WHITE);
            text(small, run.abilityName() + " SYSTEM", 1140, 820, CYAN);
            text(small, "RUN COINS  " + run.runCoins, 1140, 786, new Color(1f, .71f, .11f, 1f));
            text(small, "LV " + run.level + "    " + run.xp + " / " + run.xpNeeded() + " XP", 25, 105, Color.WHITE);
            text(small, run.abilityName() + " [" + key(GameSettings.KeyBinding.ABILITY) + "]", 1325, 151, CYAN);
            text(normal, run.abilityCooldown <= 0f ? "READY" : String.format(java.util.Locale.ROOT, "COOLDOWN %.1fs", run.abilityCooldown),
                1325, 125, run.abilityCooldown <= 0f ? Color.WHITE : CYAN);
            text(small, "Click / drag to aim   |   " + key(GameSettings.KeyBinding.SHOOT) + " fire   |   ESC pause", 670, 42, CYAN);
            text(small, "MOVE " + key(GameSettings.KeyBinding.MOVE_UP) + "/" + key(GameSettings.KeyBinding.MOVE_LEFT) + "/" + key(GameSettings.KeyBinding.MOVE_DOWN) + "/" + key(GameSettings.KeyBinding.MOVE_RIGHT), 25, 42, CYAN);
            float buffY = 760f;
            if (run.pickupBuffs.shieldActive()) { text(small, "SHIELD", 45, buffY, Color.CYAN); buffY -= 25f; }
            if (run.pickupBuffs.rapidFireTime() > 0f) {
                text(small, String.format(java.util.Locale.ROOT, "RAPID FIRE  %.1fs", run.pickupBuffs.rapidFireTime()), 45, buffY, Color.YELLOW); buffY -= 25f;
            }
            if (run.pickupBuffs.damageBoostTime() > 0f)
                text(small, String.format(java.util.Locale.ROOT, "DAMAGE BOOST  %.1fs", run.pickupBuffs.damageBoostTime()), 45, buffY, Color.ORANGE);
            boolean bossAlive = false;
            for (RogueRun.Enemy e : run.enemies) if (e.kind == RogueRun.Kind.BOSS) {
                bossAlive = true; String phase = run.bossPhase(e) == 4 ? "ENRAGED" : "PHASE " + run.bossPhase(e); centered(small, "BROOD COMMANDER  /  " + (run.isBossPhaseShifting(e) ? "PHASE SHIFT" : phase) + (e.warning > 0 ? "  /  INCOMING" : ""), 845, Color.SALMON);
                // Always point toward the boss, even while it is outside the camera.
                float dx = e.x - camera.position.x, dy = e.y - camera.position.y;
                float scale = Math.max(Math.abs(dx) / 690, Math.abs(dy) / 280);
                if (scale > 1) drawBossIndicator(W / 2 + dx / scale, H / 2 + dy / scale);
            }
            if (!bossAlive && !run.bossSpawned) drawBossCountdown();
            if (run.elapsed < 8) centered(normal, "Collect green crystals. Upgrade. Survive the commander.", 690, Color.WHITE);
        } else if (run.state == RogueRun.State.UPGRADE) {
            RogueUpgradeOverlay.drawText(batch, small, normal, title, run);
        } else if (showingPauseSettings) {
            centered(title, "SETTINGS", 625, CYAN);
            centered(small, "Changes apply immediately to Normal, Training, and Expedition.", 585, Color.WHITE);
            text(small, "< BACK", 300, 213, CYAN);
        } else {
            boolean paused = run.state == RogueRun.State.PAUSED;
            centered(title, paused ? "FLIGHT PAUSED" : run.state == RogueRun.State.WON ? "SECTOR SECURED" : "SHIP LOST", 670, CYAN);
            centered(normal, clock() + "   /   " + run.kills + " kills   /   Level " + run.level, 580, Color.WHITE);
            centered(small, daily != null ? (paused ? "DAILY  /  " + daily.date + "  /  " + daily.gift.titleFor(daily.pilot) : dailyResult)
                : paused ? "Restart begins a new expedition with fresh upgrades." : "Every expedition starts with a fresh ship and upgrade roll.", 535, CYAN);
            if (paused) centered(normal, "RESUME", 478, Color.WHITE);
            if (paused) centered(normal, "SETTINGS", 408, Color.WHITE);
            centered(normal, daily == null ? "NEW EXPEDITION" : "RETRY DAILY", paused ? 338 : 383, Color.WHITE);
            centered(normal, "MAIN MENU", paused ? 258 : 288, Color.WHITE);
        }
        batch.end(); Gdx.gl.glDisable(GL20.GL_BLEND);
    }
    private String key(GameSettings.KeyBinding b) { return Input.Keys.toString(settings.getKeyBinding(b)); }
    private Texture pixelTexture() {
        Pixmap pixmap = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        pixmap.setColor(Color.WHITE); pixmap.fill();
        Texture texture = new Texture(pixmap); pixmap.dispose();
        return texture;
    }
    private String clock() { int seconds = (int)run.elapsed; return String.format(java.util.Locale.ROOT, "%02d:%02d", seconds / 60, seconds % 60); }
    private void rect(float x, float y, float w, float h, float r, float g, float b, float a) { shapes.setColor(r, g, b, a); shapes.rect(x, y, w, h); }
    private void panel(float x, float y, float w, float h) {
        rect(x, y, w, h, .04f, .12f, .2f, 1); rect(x, y + h - 3, w, 3, .35f, .88f, 1, 1);
    }
    private void drawBossCountdown() {
        int seconds = Math.max(0, (int)Math.ceil(RogueRun.BOSS_TIME - run.elapsed));
        Color tint = seconds > 60 ? CYAN : seconds > 30 ? Color.valueOf("FFD166") : Color.valueOf("FF4D5A");
        // One pulse per second; keep the dim phase readable rather than hiding the warning.
        float alpha = seconds <= 10 && ((int)(run.elapsed * 2f) & 1) != 0 ? .3f : 1f;
        String message = "COMMANDER ARRIVES IN " + seconds + "s";
        bossIndicatorFont.setColor(.08f, .015f, .025f, .95f * alpha);
        bossIndicatorFont.draw(batch, message, 2f, 748f, W, Align.center, false);
        bossIndicatorFont.setColor(tint.r, tint.g, tint.b, alpha);
        bossIndicatorFont.draw(batch, message, 0f, 750f, W, Align.center, false);
        bossIndicatorFont.setColor(Color.WHITE);
    }
    private void text(BitmapFont f, String s, float x, float y, Color color) { f.setColor(color); f.draw(batch, s, x, y); }
    private void centered(BitmapFont f, String s, float y, Color color) { f.setColor(color); f.draw(batch, s, 0, y, W, Align.center, false); }
    private void drawBossIndicator(float x, float y) {
        bossIndicatorFont.setColor(.08f, .015f, .025f, .95f);
        bossIndicatorFont.draw(batch, "BOSS", x - 88f + 2f, y + 16f - 2f, 176f, Align.center, false);
        bossIndicatorFont.setColor(Color.SALMON);
        bossIndicatorFont.draw(batch, "BOSS", x - 88f, y + 16f, 176f, Align.center, false);
    }
    private static float sin(float x) { return (float)Math.sin(x); }
    @Override public void resize(int w, int h) { world.update(w, h, false); hud.update(w, h, true); }
    @Override public void pause() { run.pause(); accumulator = 0; }
    @Override public void hide() { game.getAudio().stopHatchlings(); game.getAudio().stopBossWarning(); game.getAudio().stopMenuMusic(); if (Gdx.input.getInputProcessor() == input) Gdx.input.setInputProcessor(null); }
    @Override public void dispose() { game.getAudio().stopHatchlings(); bossWarning.dispose(); projectileArt.dispose(); pickupArt.dispose(); art.dispose(); pauseSettingsContent.disposeContent(); pauseSettingsStage.dispose(); pauseSettingsPixel.dispose(); shapes.dispose(); batch.dispose(); small.dispose(); normal.dispose(); title.dispose(); bossIndicatorFont.dispose(); }
}
