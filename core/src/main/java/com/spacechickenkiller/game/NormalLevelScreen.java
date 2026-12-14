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
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.badlogic.gdx.scenes.scene2d.Stage;
import java.util.HashSet;
import java.util.Set;

/** Fixed-camera presentation/input for the independent authored Normal game. */
public final class NormalLevelScreen extends ScreenAdapter {
    /** Normal-only lower HUD; both panels remain clear of the Y=80 Defense Line. */
    static final float CONTROL_HINT_X = 22f, CONTROL_HINT_Y = 112f, CONTROL_HINT_WIDTH = 242f, CONTROL_HINT_HEIGHT = 42f;
    static final float ABILITY_CARD_X = 1404f, ABILITY_CARD_Y = 190f, ABILITY_CARD_WIDTH = 146f, ABILITY_CARD_HEIGHT = 118f;
    static final float PAUSE_WINDOW_WIDTH = 700f, PAUSE_WINDOW_HEIGHT = 485f;
    static final float PAUSE_TITLE_BAR_HEIGHT = 72f;
    private static final float HIT_IMPACT_DURATION = .2f;
    final NormalLevelController controller;
    final FitViewport viewport = new FitViewport(NormalLevelController.WIDTH, NormalLevelController.HEIGHT);
    private final Main game;
    private final GameSettings settings;
    private final NormalLevelArt art;
    private final GameplayProjectileArt projectileArt = new GameplayProjectileArt();
    private final PickupArt pickupArt = new PickupArt();
    private final SpriteBatch batch = new SpriteBatch();
    private final ShapeRenderer shapes = new ShapeRenderer();
    private final BossWarningOverlay bossWarning = new BossWarningOverlay();
    private final Stage pauseSettingsStage;
    private final Texture pauseSettingsPixel;
    private final SettingsContent pauseSettingsContent;
    private final BitmapFont lockWarningFont = GameFonts.system(RogueBattleScreen.BOSS_INDICATOR_FONT_SIZE);
    private final BitmapFont titleFont = font(42), bodyFont = font(23), smallFont = font(18);
    private final Color damageNumberColor = new Color();
    private final Set<Integer> heldKeys = new HashSet<>();
    private final Vector2 pointer = new Vector2();
    private boolean navigating, showingPauseSettings, personalBest, newTrail;
    private int lastClock = -1;
    private String clock = "";
    private float pauseWindowX = 450f, pauseWindowY = 170f;
    private boolean draggingPauseWindow;
    private int pauseDragPointer = -1;
    private float pauseDragOffsetX, pauseDragOffsetY;
    private NormalLevelController.State previousState = NormalLevelController.State.PLAYING;
    private float hitAnimationTime, destroyAnimationTime;
    private boolean wasInvulnerable;
    private int observedMissileLaunchEvents, observedPixelShootEvents, observedEmpPickupEvents, observedScoutDeathEvents,
        observedGunnerDeathEvents, observedTankDeathEvents;
    private final InputAdapter input = new InputAdapter() {
        @Override public boolean keyDown(int key) {
            if (navigating) return true;
            if (controller.state == NormalLevelController.State.COMPLETE || controller.state == NormalLevelController.State.LOST) {
                if (playerDestroying() && destroyAnimationTime < art.destroyDuration()) return true;
                if (key == Input.Keys.ESCAPE) returnToLevels();
                else if (key == Input.Keys.R) restart();
                else if (key == Input.Keys.ENTER) { if (canAdvance()) advance(); else returnToLevels(); }
                else return true;
                game.getAudio().playUiClick();
                return true;
            }
            if (showingPauseSettings) {
                if (pauseSettingsContent.handleKeyDown(key)) return true;
                if (key == Input.Keys.ESCAPE || key == settings.getKeyBinding(GameSettings.KeyBinding.PAUSE)) { hidePauseSettings(); return true; }
                return true;
            }
            if (key == Input.Keys.ESCAPE || key == settings.getKeyBinding(GameSettings.KeyBinding.PAUSE)) {
                stopPauseWindowDrag(); controller.togglePause(); heldKeys.clear(); return true;
            }
            heldKeys.add(key); return true;
        }
        @Override public boolean keyUp(int key) { heldKeys.remove(key); return true; }
        @Override public boolean touchDown(int sx, int sy, int p, int button) {
            if (button != Input.Buttons.LEFT || navigating) return false;
            viewport.unproject(pointer.set(sx, sy));
            if (showingPauseSettings) {
                if (inside(235, 180, 250, 52)) { game.getAudio().playUiClick(); hidePauseSettings(); return true; }
                return pauseSettingsStage.touchDown(sx, sy, p, button);
            }
            if (controller.state == NormalLevelController.State.PLAYING) {
                if (inside(1450, 836, 115, 42)) { game.getAudio().playUiClick(); controller.togglePause(); heldKeys.clear(); return true; }
                return false;
            }
            if (controller.state == NormalLevelController.State.PAUSED) {
                float buttonX = pauseWindowX + 110f;
                if (inside(buttonX, pauseWindowY + 261f, 480, 58)) { game.getAudio().playUiClick(); stopPauseWindowDrag(); controller.togglePause(); heldKeys.clear(); return true; }
                if (inside(buttonX, pauseWindowY + 185f, 480, 58)) { game.getAudio().playUiClick(); showPauseSettings(); return true; }
                if (inside(buttonX, pauseWindowY + 109f, 480, 58)) { game.getAudio().playUiClick(); restart(); return true; }
                if (inside(buttonX, pauseWindowY + 33f, 480, 58)) { game.getAudio().playUiClick(); returnToLevels(); return true; }
                if (inside(pauseWindowX, pauseWindowY + PAUSE_WINDOW_HEIGHT - PAUSE_TITLE_BAR_HEIGHT,
                    PAUSE_WINDOW_WIDTH, PAUSE_TITLE_BAR_HEIGHT)) {
                    draggingPauseWindow = true;
                    pauseDragPointer = p;
                    pauseDragOffsetX = pointer.x - pauseWindowX;
                    pauseDragOffsetY = pointer.y - pauseWindowY;
                    return true;
                }
                if (inside(pauseWindowX, pauseWindowY, PAUSE_WINDOW_WIDTH, PAUSE_WINDOW_HEIGHT)) return true;
            } else {
                if (playerDestroying() && destroyAnimationTime < art.destroyDuration()) return true;
                if (canAdvance() && inside(560, 438, 480, 58)) { game.getAudio().playUiClick(); advance(); return true; }
                if (inside(560, 362, 480, 58)) { game.getAudio().playUiClick(); returnToLevels(); return true; }
                if (inside(560, 286, 480, 58)) { game.getAudio().playUiClick(); restart(); return true; }
            }
            return false;
        }
        @Override public boolean touchUp(int sx, int sy, int p, int button) {
            if (draggingPauseWindow && p == pauseDragPointer) { stopPauseWindowDrag(); return true; }
            return showingPauseSettings && pauseSettingsStage.touchUp(sx, sy, p, button);
        }
        @Override public boolean touchDragged(int sx, int sy, int p) {
            if (draggingPauseWindow && p == pauseDragPointer) {
                viewport.unproject(pointer.set(sx, sy));
                pauseWindowX = clamp(pointer.x - pauseDragOffsetX, 0f, NormalLevelController.WIDTH - PAUSE_WINDOW_WIDTH);
                pauseWindowY = clamp(pointer.y - pauseDragOffsetY, 0f, NormalLevelController.HEIGHT - PAUSE_WINDOW_HEIGHT);
                return true;
            }
            return showingPauseSettings && pauseSettingsStage.touchDragged(sx, sy, p);
        }
        @Override public boolean mouseMoved(int sx, int sy) {
            return showingPauseSettings && pauseSettingsStage.mouseMoved(sx, sy);
        }
    };

    public NormalLevelScreen(Main game) { this(game, NormalLevelDefinition.level1()); }
    public NormalLevelScreen(Main game, NormalLevelDefinition level) { this(game, level, false); }
    NormalLevelScreen(Main game, NormalLevelDefinition level, boolean duel) {
        this.game = game; settings = game.getSettings();
        controller = new NormalLevelController(level, game.getSelectedCharacter(), new java.util.Random(),
            game.campaign().difficulty(), duel);
        art = new NormalLevelArt(level, game.getSelectedCharacter());
        pauseSettingsPixel = pauseSettingsPixel();
        pauseSettingsStage = new Stage(viewport);
        pauseSettingsContent = new SettingsContent(settings, pauseSettingsPixel, 255f, 245f, 1090f, 330f, 1060f, 180f, 250f, 52f, true);
        pauseSettingsStage.addActor(pauseSettingsContent);
        UiClickSound.attach(pauseSettingsStage, game.getAudio());
        pauseSettingsStage.getRoot().setVisible(false);
    }
    @Override public void show() { game.getAudio().startNormalMusic(controller.isBossEncounter()); Gdx.input.setInputProcessor(input); }
    @Override public void hide() { game.getAudio().stopHatchlings(); game.getAudio().stopBossWarning(); game.getAudio().stopMenuMusic(); heldKeys.clear(); if (Gdx.input.getInputProcessor() == input) Gdx.input.setInputProcessor(null); }
    @Override public void resize(int width, int height) { viewport.update(width, height, true); }
    @Override public void pause() {
        heldKeys.clear();
        if (controller.state == NormalLevelController.State.PLAYING) controller.togglePause();
    }
    private int observedHatchlingExplosionEvents;
    @Override public void render(float delta) {
        float horizontalMovement = axis(GameSettings.KeyBinding.MOVE_RIGHT, GameSettings.KeyBinding.MOVE_LEFT);
        // The warning is presentation-only: the player remains responsive while the Boss is not yet spawned.
        controller.update(delta, horizontalMovement, axis(GameSettings.KeyBinding.MOVE_UP, GameSettings.KeyBinding.MOVE_DOWN),
            settings.isAutoFireEnabled() || down(GameSettings.KeyBinding.SHOOT), down(GameSettings.KeyBinding.ABILITY));
        playPendingWeaponSounds();
        if (controller.state == NormalLevelController.State.COMPLETE && previousState != controller.state) {
            newTrail = !controller.duel && controller.level.sector == game.campaign().cleared() + 1;
            personalBest = game.campaign().finish(controller);
            game.getAudio().playSectorClear();
        }
        boolean playing = controller.state == NormalLevelController.State.PLAYING;
        if (playing && controller.isBossWarningPending() && !bossWarning.isActive()) {
            bossWarning.start();
            game.getAudio().startBossWarning();
        }
        if (bossWarning.isActive()) game.getAudio().setWarningPaused(!playing);
        if (playing && bossWarning.isActive()) {
            game.getAudio().updateBossWarningVolume();
            if (bossWarning.update(delta)) {
                game.getAudio().stopBossWarning();
                controller.beginBossEncounter();
            }
        }
        game.getAudio().startNormalMusic(controller.isBossEncounter());
        if (playerDestroying() && previousState != NormalLevelController.State.LOST)
            game.getAudio().playPlayerShipExplosion();
        if (playerDestroying()) {
            if (previousState == NormalLevelController.State.LOST) destroyAnimationTime += delta;
            else destroyAnimationTime = 0;
        } else destroyAnimationTime = 0;
        if (controller.invulnerable > 0) {
            if (!wasInvulnerable) hitAnimationTime = 0;
            else hitAnimationTime += delta;
        } else hitAnimationTime = 0;
        wasInvulnerable = controller.invulnerable > 0;
        game.getAudio().syncHatchlings(controller.state == NormalLevelController.State.LOST || controller.state == NormalLevelController.State.COMPLETE ? java.util.Collections.emptyList() : controller.bossHatchlings,
            controller.state == NormalLevelController.State.PLAYING);
        game.getAudio().playHatchlingExplosions(controller.hatchlingExplosionEvents - observedHatchlingExplosionEvents);
        observedHatchlingExplosionEvents = controller.hatchlingExplosionEvents;
        previousState = controller.state;
        ScreenUtils.clear(.003f, .009f, .023f, 1);
        applyHitScreenShake();
        viewport.apply();
        batch.setProjectionMatrix(viewport.getCamera().combined);
        shapes.setProjectionMatrix(viewport.getCamera().combined);
        batch.begin(); art.background(batch, controller.elapsed); art.defenseLine(batch); batch.end();
        drawSectorAttack();
        pickupArt.drawProceduralPass(shapes, controller.pickups);
        drawCombatShapes();
        batch.begin();
        pickupArt.drawSpritePass(batch, controller.pickups);
        for (TankDeath death : controller.tankDeaths) art.tankDeath(batch, death, controller.elapsed);
        for (NormalEnemy enemy : controller.enemies) art.enemy(batch, enemy, settings.isDamageFlashEnabled(), pauseSettingsPixel);
        for (BossHatchling hatchling : controller.bossHatchlings)
            art.bossHatchling(batch, hatchling, settings.isDamageFlashEnabled());
        for (BossEggProjectile egg : controller.bossEggs)
            projectileArt.drawEnemyProjectile(batch, egg.x, egg.y, controller.elapsed,
                GameplayProjectileArt.ENEMY_PROJECTILE_DISPLAY_SCALE);
        for (NormalProjectile projectile : controller.projectiles) {
            if (projectile.hostile) projectileArt.drawEnemyProjectile(batch, projectile.x, projectile.y, controller.elapsed,
                GameplayProjectileArt.ENEMY_PROJECTILE_DISPLAY_SCALE);
            else if (!projectile.crimsonRocket())
                projectileArt.drawFriendlyProjectile(batch, projectile.x, projectile.y, projectile.vx, projectile.vy, controller.elapsed);
            else art.crimsonRocket(batch, projectile);
        }
        if (!playerDestroying()) game.campaign().trail().draw(batch, pauseSettingsPixel, controller.x, controller.y,
            com.badlogic.gdx.math.MathUtils.PI/2, 1f, controller.elapsed);
        if (!playerDestroying() || destroyAnimationTime < art.destroyDuration())
            art.player(batch, controller, horizontalMovement, hitAnimationTime, destroyAnimationTime);
        batch.end();
        drawBossTargetLockReticle();
        drawEnemyHealthAndDamageNumbers();
        resetCamera();
        viewport.apply();
        batch.setProjectionMatrix(viewport.getCamera().combined);
        shapes.setProjectionMatrix(viewport.getCamera().combined);
        drawHud();
        bossWarning.draw(shapes, batch, (OrthographicCamera)viewport.getCamera());
        if (controller.state != NormalLevelController.State.PLAYING &&
            (!playerDestroying() || destroyAnimationTime >= art.destroyDuration())) drawOverlay();
        if (showingPauseSettings) { pauseSettingsStage.act(delta); pauseSettingsStage.draw(); }
    }
    private int observedBossLockReleaseEvents;
    private int observedNovaBurstEvents;
    private void playPendingWeaponSounds() {
        if (controller.novaBurstEvents > observedNovaBurstEvents) game.getAudio().playNovaBurst();
        observedNovaBurstEvents = controller.novaBurstEvents;
        if (controller.bossTargetLockAttack.completedEvents > observedBossLockReleaseEvents)
            game.getAudio().playBossLockRelease();
        observedBossLockReleaseEvents = controller.bossTargetLockAttack.completedEvents;
        int pending = controller.missileLaunchEvents - observedMissileLaunchEvents;
        if (pending > 0) game.getAudio().playMissileLaunches(pending);
        observedMissileLaunchEvents = controller.missileLaunchEvents;
        pending = controller.pixelShootEvents - observedPixelShootEvents;
        if (pending > 0) game.getAudio().playPixelShoots(pending);
        observedPixelShootEvents = controller.pixelShootEvents;
        pending = controller.pickupBuffs.empPickupEvents() - observedEmpPickupEvents;
        if (pending > 0) game.getAudio().playEmpPickups(pending);
        observedEmpPickupEvents = controller.pickupBuffs.empPickupEvents();
        pending = controller.scoutDeathEvents - observedScoutDeathEvents;
        if (pending > 0) game.getAudio().playChickenScoutDeaths(pending);
        observedScoutDeathEvents = controller.scoutDeathEvents;
        pending = controller.gunnerDeathEvents - observedGunnerDeathEvents;
        if (pending > 0) game.getAudio().playChickenGunnerDeaths(pending);
        observedGunnerDeathEvents = controller.gunnerDeathEvents;
        pending = controller.tankDeathEvents - observedTankDeathEvents;
        if (pending > 0) game.getAudio().playChickenTankDeaths(pending);
        observedTankDeathEvents = controller.tankDeathEvents;
    }
    private float axis(GameSettings.KeyBinding positive, GameSettings.KeyBinding negative) { return (down(positive) ? 1 : 0) - (down(negative) ? 1 : 0); }
    private boolean down(GameSettings.KeyBinding binding) { return heldKeys.contains(settings.getKeyBinding(binding)); }
    private boolean playerDestroying() {
        return controller.state == NormalLevelController.State.LOST
            && controller.lossReason == NormalLevelController.LossReason.PLAYER_DESTROYED;
    }
    /** Mirrors Expedition's impact feedback without moving Normal's fixed HUD. */
    private boolean hitImpactActive() {
        return controller.state == NormalLevelController.State.PLAYING
            && controller.invulnerable > 0 && hitAnimationTime <= HIT_IMPACT_DURATION;
    }
    private void applyHitScreenShake() {
        OrthographicCamera camera = (OrthographicCamera)viewport.getCamera();
        camera.position.set(NormalLevelController.WIDTH / 2f, NormalLevelController.HEIGHT / 2f, 0);
        if (hitImpactActive() && settings.getScreenShake() != GameSettings.ScreenShake.OFF) {
            float amount = settings.getScreenShake() == GameSettings.ScreenShake.HIGH ? 6f : 2f;
            camera.position.x += (float)Math.sin(controller.elapsed * 95f) * amount;
        }
        camera.update();
    }
    private void resetCamera() {
        OrthographicCamera camera = (OrthographicCamera)viewport.getCamera();
        camera.position.set(NormalLevelController.WIDTH / 2f, NormalLevelController.HEIGHT / 2f, 0);
        camera.update();
    }
    private boolean inside(float x, float y, float w, float h) { return pointer.x >= x && pointer.x <= x + w && pointer.y >= y && pointer.y <= y + h; }

    private void drawCombatShapes() {
        beginShapes();
        for (int i = 0; i < 95; i++) {
            float depth = i % 3 + 1;
            float sx = (i * 397 + 61) % 1600;
            float sy = ((i * 211 + 19) % 950 - controller.elapsed * (35 + depth * 35)) % 950;
            if (sy < 0) sy += 950;
            shapes.setColor(.4f, .7f, 1, .12f + depth * .08f);
            shapes.rect(sx, sy, depth * .7f, depth * 2);
        }
        for (NormalLevelController.RocketSmoke smoke : controller.rocketSmoke) {
            float fade = 1f - smoke.age / NormalLevelController.RocketSmoke.LIFETIME;
            shapes.setColor(.025f, .035f, .055f, fade * .58f);
            shapes.rect(smoke.x - 3, smoke.y - 3, 6, 6);
        }
        // Three seconds to intercept: point to the endangered section of the line.
        for (NormalEnemy e : controller.enemies) {
            if (e.assaultState != NormalEnemy.AssaultState.ADVANCE) continue;
            float line = NormalLevelController.BOTTOM_DEFENSE_LINE_Y;
            float seconds = (e.y - e.radius - line) / (e.assaultAdvanceSpeed * controller.difficulty.threatSpeed);
            if (seconds > 3) continue;
            float width = 14 + 30 * Math.max(0, seconds / 3);
            shapes.setColor(.08f, .02f, .06f, .94f);
            shapes.rect(e.x-46, line-12, 92, 11);
            shapes.setColor(1, seconds > 1 ? .69f : .22f, .19f, 1);
            shapes.rect(e.x-width, line-10, 2*width, 7);
            shapes.triangle(e.x-10, line-29, e.x+10, line-29, e.x, line-15);
        }
        for (NormalLevelController.Effect e : controller.effects) {
            float fade = 1 - e.age * 2;
            shapes.setColor(1, .62f, .22f, fade * .65f);
            for (int i = 0; i < 8; i++) {
                double a = i * Math.PI / 4;
                shapes.circle(e.x + (float)Math.cos(a) * e.age * 180, e.y + (float)Math.sin(a) * e.age * 180, 3 + fade * 7, 8);
            }
        }
        for (BossEggProjectile egg : controller.bossEggs) {
            if (!egg.cracking) continue;
            float progress = NormalLevelController.clamp(egg.crackAge / BossEggProjectile.CRACK_DURATION, 0f, 1f);
            float radius = 15f + progress * 13f;
            shapes.setColor(1f, .88f, .48f, 1f - progress);
            for (int i = 0; i < 8; i++) {
                double angle = i * Math.PI / 4d;
                shapes.circle(egg.x + (float)Math.cos(angle) * radius,
                    egg.y + (float)Math.sin(angle) * radius, 2.5f, 6);
            }
        }
        for (BossHatchling hatchling : controller.bossHatchlings) {
            float fuse = hatchling.fuseProgress();
            if (fuse <= 0f) continue;
            float ring = 23f + fuse * 11f;
            shapes.setColor(.76f + fuse * .24f, 1f, .18f, .30f + fuse * .45f);
            for (int i = 0; i < 12; i++) {
                double angle = i * Math.PI / 6d;
                shapes.circle(hatchling.x + (float)Math.cos(angle) * ring,
                    hatchling.y + (float)Math.sin(angle) * ring, 2f + fuse * 1.5f, 6);
            }
        }
        for (NormalLevelController.BossExplosion explosion : controller.bossExplosions) {
            float progress = NormalLevelController.clamp(explosion.age / NormalLevelController.BossExplosion.LIFETIME, 0f, 1f);
            float radius = BossHatchling.EXPLOSION_RADIUS * (.25f + progress * .75f);
            shapes.setColor(.32f, 1f, .12f, (1f - progress) * .20f); shapes.circle(explosion.x, explosion.y, radius, 40);
            shapes.setColor(1f, .82f, .18f, (1f - progress) * .42f); shapes.circle(explosion.x, explosion.y, radius * .57f, 32);
            shapes.setColor(1f, 1f, .82f, (1f - progress) * .72f); shapes.circle(explosion.x, explosion.y, radius * .22f, 24);
        }
        PickupEffectArt.draw(shapes, controller.pickupBuffs, controller.x, controller.y, controller.elapsed);
        shapes.end();
    }
    private void drawSectorAttack() {
        SectorAttack a = controller.hazard;
        if (!a.active()) return;
        beginShapes();
        for (int i = 0; i < a.count; i++) {
            float x = a.left[i], width = a.right[i] - x;
            dangerFill(a);
            shapes.rect(x, 0, width, 900);
            shapes.setColor(1, .65f, .3f, .94f);
            shapes.rect(x, 0, 3, 900);
            shapes.rect(x + width - 3, 0, 3, 900);
            for (int y = 20; y < 900; y += 88) {
                shapes.rectLine(x+7, y, x+19, y+12, 4);
                shapes.rectLine(x+width-7, y, x+width-19, y+12, 4);
            }
        }
        if (a.pattern == SectorAttack.Pattern.CROSS) {
            dangerFill(a);
            shapes.rect(0, a.y-a.radius, 1600, a.radius*2);
            shapes.setColor(Color.GOLD);
            shapes.rect(0, a.y-a.radius, 1600, 3);
            shapes.rect(0, a.y+a.radius-3, 1600, 3);
        } else if (a.pattern == SectorAttack.Pattern.BLAST) {
            dangerFill(a);
            shapes.circle(a.x, a.y, a.radius, 64);
            shapes.setColor(Color.GOLD);
            for (int i = 0; i < 64; i++) {
                float angle = i * .09817477f;
                float dx = (float)Math.cos(angle), dy = (float)Math.sin(angle);
                shapes.rectLine(a.x + dx*a.radius, a.y + dy*a.radius,
                    a.x + dx*(a.radius-10), a.y + dy*(a.radius-10), 4);
            }
        }
        shapes.setColor(.05f, .05f, .1f, .9f);
        shapes.rect(600, 747, 400, 6);
        shapes.setColor(Color.GOLD);
        shapes.rect(600, 747, 400*a.charge(), 6);
        shapes.end();
    }
    private void dangerFill(SectorAttack a) {
        shapes.setColor(1, .14f, .08f, a.firing() ? .64f : .12f + .16f*a.charge());
    }

    private void drawBossTargetLockReticle() {
        NormalBossTargetLockAttack attack = controller.bossTargetLockAttack;
        if (!attack.active) return;
        beginShapes();
        float pulse = .5f + .5f * (float)Math.sin(controller.elapsed * (attack.tracking ? 8f : 15f));
        float radius = (attack.tracking ? 38f : 42f) + pulse * 5f;
        // Dark pixel shadow keeps the marker readable over bright ships, bullets and nebula highlights.
        drawTargetLockMarks(attack.targetX, attack.targetY, radius + 3f, 5f,
            .024f, .063f, .12f, .92f);
        boolean confirmationFlash = !attack.tracking && attack.lockedElapsed <= .12f;
        if (attack.tracking)
            drawTargetLockMarks(attack.targetX, attack.targetY, radius, 3f,
                1f, .847f, .29f, .96f); // #FFD84A tracking gold
        else if (confirmationFlash)
            drawTargetLockMarks(attack.targetX, attack.targetY, radius, 4f,
                1f, 1f, 1f, 1f);
        else
            drawTargetLockMarks(attack.targetX, attack.targetY, radius, 4f,
                1f, .624f, .18f, 1f); // #FF9F2E locked orange
        if (!attack.tracking) {
            // A compact white core confirms the locked point while leaving the ship silhouette unobscured.
            shapes.setColor(1f, .97f, .82f, 1f);
            shapes.rect(attack.targetX - 13f, attack.targetY - 1.5f, 9f, 3f);
            shapes.rect(attack.targetX + 4f, attack.targetY - 1.5f, 9f, 3f);
            shapes.rect(attack.targetX - 1.5f, attack.targetY - 13f, 3f, 9f);
            shapes.rect(attack.targetX - 1.5f, attack.targetY + 4f, 3f, 9f);
        }
        shapes.end();
    }
    private void drawTargetLockMarks(float x, float y, float radius, float thickness,
                                     float red, float green, float blue, float alpha) {
        shapes.setColor(red, green, blue, alpha);
        shapes.rect(x - radius - 11f, y - thickness / 2f, 19f, thickness);
        shapes.rect(x + radius - 8f, y - thickness / 2f, 19f, thickness);
        shapes.rect(x - thickness / 2f, y - radius - 11f, thickness, 19f);
        shapes.rect(x - thickness / 2f, y + radius - 8f, thickness, 19f);
        for (int i = 0; i < 16; i++) {
            double angle = i * Math.PI / 8d;
            shapes.circle(x + (float)Math.cos(angle) * radius,
                y + (float)Math.sin(angle) * radius, thickness * .72f, 6);
        }
    }
    /** World-space Normal-only combat UI. Boss keeps its existing dedicated HUD bar to avoid duplication. */
    private void drawEnemyHealthAndDamageNumbers() {
        beginShapes();
        for (NormalEnemy enemy : controller.enemies) {
            if (enemy.kind == NormalEnemy.Kind.BOSS || enemy.hp <= 0) continue;
            float width = Math.max(48, enemy.radius * 2.2f);
            float height = 6;
            float left = enemy.x - width / 2;
            float bottom = enemy.y + enemy.radius + 11;
            shapes.setColor(.006f, .015f, .035f, .92f); shapes.rect(left - 1, bottom - 1, width + 2, height + 2);
            shapes.setColor(.12f, .2f, .27f, .95f); shapes.rect(left, bottom, width, height);
            shapes.setColor(.24f, .94f, .72f, 1); shapes.rect(left, bottom, width * enemy.healthFraction(), height);
            if (enemy.tankShield != null) {
                shapes.setColor(.08f, .18f, .25f, .95f); shapes.rect(left, bottom - 6f, width, 4f);
                shapes.setColor(.55f, .85f, 1f, 1f); shapes.rect(left, bottom - 6f, width * enemy.tankShield.fraction(), 4f);
            }
        }
        for (BossHatchling hatchling : controller.bossHatchlings) {
            if (hatchling.hp <= 0f) continue;
            float width = 48f, height = 6f;
            float left = hatchling.x - width / 2f;
            float bottom = hatchling.y + BossHatchling.RADIUS + 11f;
            shapes.setColor(.006f, .015f, .035f, .92f); shapes.rect(left - 1, bottom - 1, width + 2, height + 2);
            shapes.setColor(.12f, .2f, .27f, .95f); shapes.rect(left, bottom, width, height);
            shapes.setColor(.24f, .94f, .72f, 1); shapes.rect(left, bottom, width * hatchling.healthFraction(), height);
        }
        shapes.end();
        batch.begin();
        for (NormalEnemy enemy : controller.enemies) {
            if (enemy.kind == NormalEnemy.Kind.BOSS || enemy.hp <= 0) continue;
            float width = Math.max(56, enemy.radius * 2.7f);
            text(smallFont, enemy.displayedHealth() + " / " + Math.round(enemy.maxHp), enemy.x - width / 2,
                enemy.y + enemy.radius + 28, width, Align.center, Color.LIGHT_GRAY);
        }
        for (BossHatchling hatchling : controller.bossHatchlings) {
            if (hatchling.hp <= 0f) continue;
            text(smallFont, hatchling.displayedHealth() + " / " + Math.round(BossHatchling.MAX_HP),
                hatchling.x - 28f, hatchling.y + BossHatchling.RADIUS + 28f, 56f, Align.center, Color.LIGHT_GRAY);
        }
        if (settings.isDamageNumbersEnabled()) {
            for (NormalLevelController.DamageNumber number : controller.damageNumbers) {
                String value = "-" + (Math.abs(number.damage - Math.round(number.damage)) < .001f
                    ? Integer.toString(Math.round(number.damage)) : String.format(java.util.Locale.ROOT, "%.1f", number.damage));
                damageNumberColor.set(1f, .77f, .25f, number.alpha());
                text(bodyFont, value, number.x - 42, number.y, 84, Align.center,
                    damageNumberColor);
            }
        }
        batch.end();
    }
    private void drawHud() {
        NormalEnemy boss = controller.boss();
        beginShapes();
        shapes.setColor(.012f, .025f, .06f, .88f); shapes.rect(22, 823, 398, 61); shapes.rect(1168, 824, 408, 60);
        shapes.setColor(.13f, .65f, .85f, .6f); shapes.rect(22, 823, 3, 61);
        shapes.setColor(.02f, .1f, .18f, .9f); shapes.rect(1450, 836, 115, 42);
        outlinedHudPanel(CONTROL_HINT_X, CONTROL_HINT_Y, CONTROL_HINT_WIDTH, CONTROL_HINT_HEIGHT);
        outlinedHudPanel(ABILITY_CARD_X, ABILITY_CARD_Y, ABILITY_CARD_WIDTH, ABILITY_CARD_HEIGHT);
        if (boss != null) {
            shapes.setColor(.1f, .025f, .045f, .95f); shapes.rect(495, 815, 610, 12);
            shapes.setColor(BossPhaseHudColors.forPhase(controller.bossPhase(boss)));
            shapes.rect(495, 815, 610 * Math.max(0, boss.hp / boss.maxHp), 12);
        }
        if (settings.isDamageFlashEnabled() && hitImpactActive()) {
            shapes.setColor(1f, .1f, .1f, .12f); shapes.rect(0, 0, NormalLevelController.WIDTH, NormalLevelController.HEIGHT);
        }
        shapes.end();
        batch.begin();
        text(bodyFont, controller.level.title, 44, 872, 360, Align.left, Color.WHITE);
        int seconds = (int)controller.elapsed;
        if (seconds != lastClock) {
            lastClock = seconds;
            clock = (controller.duel ? "DUEL  " : "") + controller.difficulty.name()
                + "   " + CampaignProgress.time(seconds * 1000).substring(0, 5);
        }
        text(smallFont, clock, 44, 809, 360, Align.left, Color.LIGHT_GRAY);
        if (controller.difficulty.saves > 0)
            text(smallFont, "LINE SAVES: " + Math.max(0, controller.difficulty.saves - controller.breaches), 1170, 808, 380, Align.right, Color.GOLD);
        text(smallFont, controller.isBossEncounter() || controller.duel ? "BOSS ENCOUNTER" : "WAVE " + controller.waveNumber() + " / " + controller.level.waves.size() + "   " + controller.encounterName(), 44, 843, 370, Align.left, Color.SKY);
        art.health(batch, controller.hp, controller.maxHp);
        text(smallFont, "PAUSE", 1450, 863, 115, Align.center, Color.SKY);
        String ability = controller.abilityCooldown <= 0 ? "READY" : String.format(java.util.Locale.ROOT, "%.1fs", controller.abilityCooldown);
        String[] abilityWords = controller.character.abilityName().split(" ", 2);
        text(smallFont, abilityWords[0], ABILITY_CARD_X, ABILITY_CARD_Y + 94, ABILITY_CARD_WIDTH, Align.center, Color.WHITE);
        if (abilityWords.length > 1)
            text(smallFont, abilityWords[1], ABILITY_CARD_X, ABILITY_CARD_Y + 73, ABILITY_CARD_WIDTH, Align.center, Color.WHITE);
        text(bodyFont, ability, ABILITY_CARD_X, ABILITY_CARD_Y + 37, ABILITY_CARD_WIDTH, Align.center,
            controller.abilityCooldown <= 0 ? Color.CYAN : Color.SKY);
        text(smallFont, Input.Keys.toString(settings.getKeyBinding(GameSettings.KeyBinding.ABILITY)),
            ABILITY_CARD_X, ABILITY_CARD_Y - 18, ABILITY_CARD_WIDTH, Align.center, Color.LIGHT_GRAY);
        String fireHint = settings.isAutoFireEnabled() ? "AUTO" : "HOLD " + Input.Keys.toString(settings.getKeyBinding(GameSettings.KeyBinding.SHOOT));
        String keys = moveKeys();
        text(smallFont, fireHint + "  /  " + (keys.length() <= 6 ? keys + " MOVE" : "MOVE"), CONTROL_HINT_X + 8, CONTROL_HINT_Y + 27,
            CONTROL_HINT_WIDTH - 16, Align.center, Color.LIGHT_GRAY);
        float buffY = 779f;
        if (controller.pickupBuffs.shieldActive()) {
            text(smallFont, "SHIELD", 30, buffY, 300, Align.left, Color.CYAN); buffY -= 24f;
        }
        if (controller.pickupBuffs.rapidFireTime() > 0f) {
            text(smallFont, String.format(java.util.Locale.ROOT, "RAPID FIRE  %.1fs", controller.pickupBuffs.rapidFireTime()),
                30, buffY, 300, Align.left, Color.YELLOW); buffY -= 24f;
        }
        if (controller.pickupBuffs.damageBoostTime() > 0f) {
            text(smallFont, String.format(java.util.Locale.ROOT, "DAMAGE BOOST  %.1fs", controller.pickupBuffs.damageBoostTime()),
                30, buffY, 300, Align.left, Color.ORANGE);
        }
        if (boss != null && controller.bossTargetLockAttack.active
                && controller.state == NormalLevelController.State.PLAYING) {
            // Match the Expedition off-screen BOSS indicator: font, salmon color and dark shadow.
            String warning = "BOSS LOCKED ON TO YOU! MOVE QUICKLY!";
            text(lockWarningFont, warning, 2f, NormalLevelController.HEIGHT / 2f + 18f,
                NormalLevelController.WIDTH, Align.center, new Color(.08f, .015f, .025f, .95f));
            text(lockWarningFont, warning, 0f, NormalLevelController.HEIGHT / 2f + 20f,
                NormalLevelController.WIDTH, Align.center, Color.SALMON);
        }
        if (boss != null) {
            text(bodyFont, controller.level.bossName, 495, 878, 610, Align.center, Color.WHITE);
            text(smallFont, controller.level.sector <= 1 ? bossPhaseText(controller.bossPhase(boss)) :
                "PHASE " + boss.bossPhase + (boss.bossGateActive ? "  /  ARMORED" : "  /  OPEN"), 495, 846, 610, Align.center, Color.SALMON);
            if (controller.hazard.active()) {
                text(bodyFont, controller.hazard.hint(), 201, 781, 1200, Align.center, Color.BLACK);
                text(bodyFont, controller.hazard.hint(), 200, 783, 1200, Align.center, Color.GOLD);
            }
        } else if (controller.betweenWaves()) {
            text(titleFont, controller.nextEncounter(), 300, 534, 1000, Align.center, Color.WHITE);
            text(bodyFont, controller.waveNumber() == 0 ? controller.level.title : "WAVE CLEAR  /  INCOMING", 250, 485, 1100, Align.center, Color.SKY);
            if (controller.waveNumber() == 0) {
                text(smallFont, "PROTECT THE DEFENSE LINE", 250, 451, 1100, Align.center, Color.CYAN);
                String tip = controller.character == NormalCharacter.DEFAULT
                    ? "PIXEL    /    RELEASE LEFT OR RIGHT TO FIRE"
                    : "CRIMSON    /    FLY NEAR YOUR TARGET TO GUIDE YOUR VOLLEY";
                text(smallFont, tip, 250, 422, 1100, Align.center, Color.WHITE);
            }
        }
        batch.end();
    }
    private String bossPhaseText(int phase) {
        switch (phase) {
            case 1: return "PHASE 1  /  RADIAL + AIMED BURST";
            case 2: return "PHASE 2  /  RADIAL + WING SALVO";
            case 3: return "PHASE 3  /  RADIAL + SALVO + SPIRAL";
            default: return "PHASE 4  /  COMMANDER COMBO";
        }
    }
    private String moveKeys() {
        return Input.Keys.toString(settings.getKeyBinding(GameSettings.KeyBinding.MOVE_UP))
            + Input.Keys.toString(settings.getKeyBinding(GameSettings.KeyBinding.MOVE_LEFT))
            + Input.Keys.toString(settings.getKeyBinding(GameSettings.KeyBinding.MOVE_DOWN))
            + Input.Keys.toString(settings.getKeyBinding(GameSettings.KeyBinding.MOVE_RIGHT));
    }

    private void showPauseSettings() {
        if (controller.state != NormalLevelController.State.PAUSED) return;
        showingPauseSettings = true;
        pauseSettingsContent.refreshFromSettings();
        pauseSettingsStage.getRoot().setVisible(true);
    }

    private void hidePauseSettings() {
        showingPauseSettings = false;
        pauseSettingsContent.cancelRebinding();
        pauseSettingsStage.getRoot().setVisible(false);
    }

    private void stopPauseWindowDrag() { draggingPauseWindow = false; pauseDragPointer = -1; }
    private static float clamp(float value, float minimum, float maximum) { return Math.max(minimum, Math.min(maximum, value)); }

    private void outlinedHudPanel(float x, float y, float width, float height) {
        shapes.setColor(.012f, .025f, .06f, .88f); shapes.rect(x, y, width, height);
        shapes.setColor(.36f, .74f, .9f, .92f);
        shapes.rect(x, y, width, 2f); shapes.rect(x, y + height - 2f, width, 2f);
        shapes.rect(x, y, 2f, height); shapes.rect(x + width - 2f, y, 2f, height);
    }

    private void drawOverlay() {
        boolean paused = controller.state == NormalLevelController.State.PAUSED;
        if (paused && showingPauseSettings) {
            beginShapes();
            shapes.setColor(.018f, .045f, .09f, .98f); shapes.rect(190, 145, 1220, 600);
            buttonShape(180, 235, 250, 52);
            shapes.end();
            batch.begin();
            text(titleFont, "SETTINGS", 190, 625, 1220, Align.center, Color.CYAN);
            text(smallFont, "Changes apply immediately to Normal, Training, and Expedition.", 190, 585, 1220, Align.center, Color.WHITE);
            text(smallFont, "< BACK", 235, 213, 250, Align.center, Color.CYAN);
            batch.end();
            return;
        }
        ResultStyle result = paused ? null : resultStyle();
        float panelX = paused ? pauseWindowX : 450f;
        float panelY = paused ? pauseWindowY : 200f, panelHeight = paused ? PAUSE_WINDOW_HEIGHT : 500f;
        beginShapes();
        if (!paused) { shapes.setColor(.002f, .008f, .025f, .82f); shapes.rect(0, 0, 1600, 900); }
        shapes.setColor(.018f, .045f, .09f, .98f); shapes.rect(panelX, panelY, 700, panelHeight);
        if (paused) {
            shapes.setColor(.028f, .105f, .16f, 1f);
            shapes.rect(panelX, panelY + panelHeight - PAUSE_TITLE_BAR_HEIGHT, PAUSE_WINDOW_WIDTH, PAUSE_TITLE_BAR_HEIGHT);
            shapes.setColor(.2f, .8f, 1, 1);
            shapes.rect(panelX, panelY, PAUSE_WINDOW_WIDTH, 2f);
            shapes.rect(panelX, panelY, 2f, panelHeight);
            shapes.rect(panelX + PAUSE_WINDOW_WIDTH - 2f, panelY, 2f, panelHeight);
            shapes.rect(panelX, panelY + panelHeight - PAUSE_TITLE_BAR_HEIGHT, PAUSE_WINDOW_WIDTH, 2f);
        }
        else {
            shapes.setColor(result.title.r, result.title.g, result.title.b, .16f); shapes.rect(panelX, panelY + panelHeight - 18f, 700, 18f);
            shapes.setColor(result.title.r, result.title.g, result.title.b, .68f); shapes.rect(panelX, panelY, 4f, panelHeight); shapes.rect(panelX + 696f, panelY, 4f, panelHeight); shapes.rect(panelX, panelY, 700, 4f);
            shapes.setColor(result.title.r, result.title.g, result.title.b, 1f);
        }
        shapes.rect(panelX, panelY + panelHeight - (paused ? 3f : 6f), 700, paused ? 3f : 6f);
        if (paused) {
            buttonShape(panelY + 261f, panelX + 110f, 480, 58);
            buttonShape(panelY + 185f, panelX + 110f, 480, 58);
            buttonShape(panelY + 109f, panelX + 110f, 480, 58);
            buttonShape(panelY + 33f, panelX + 110f, 480, 58);
        }
        else { if (canAdvance()) buttonShape(438); buttonShape(362); buttonShape(286); }
        shapes.end();
        batch.begin();
        if (paused) {
            GlyphLayout pauseTitle = new GlyphLayout(titleFont, "PAUSED");
            float titleBarBottom = panelY + panelHeight - PAUSE_TITLE_BAR_HEIGHT;
            text(titleFont, "PAUSED", panelX,
                titleBarBottom + (PAUSE_TITLE_BAR_HEIGHT + pauseTitle.height) / 2f,
                PAUSE_WINDOW_WIDTH, Align.center, Color.WHITE);
            text(bodyFont, controller.level.title + (controller.duel ? "  /  DUEL" : ""), panelX, panelY + 380f, 700, Align.center, Color.SKY);
        } else {
            text(titleFont, result.titleText, 450, 642, 700, Align.center, result.title);
            text(bodyFont, result.reason, 450, 582, 700, Align.center, result.reasonColor);
            String stats = CampaignProgress.time(Math.round(controller.elapsed * 1000))
                + "   /   " + controller.kills + " KILLS   /   " + controller.hits + " HITS";
            if (controller.state == NormalLevelController.State.COMPLETE) {
                text(bodyFont, stats, 450, 548, 700, Align.center, Color.WHITE);
                String award = controller.duel ? "DUEL" : CampaignProgress.earned(controller.hits, controller.breaches) + " / 3 STARS";
                text(smallFont, game.campaign().saveFailed() ? "SAVE FAILED  /  SESSION ONLY" :
                    award + (personalBest ? "    NEW BEST" : "") + "    /    " + controller.difficulty.name(),
                    450, 516, 700, Align.center, Color.GOLD);
                if (canAdvance()) buttonText("NEXT: " + Campaign.name(controller.level.sector + 1), 438);
                else text(bodyFont, controller.duel ? "DUEL WON" : "ALL FIVE SECTORS SECURED", 450, 472, 700, Align.center, Color.CYAN);
            } else {
                text(bodyFont, result.message, 450, 530, 700, Align.center, result.messageColor);
                text(smallFont, result.flavor, 450, 487, 700, Align.center, result.flavorColor);
                text(smallFont, stats, 450, 444, 700, Align.center, Color.LIGHT_GRAY);
            }
            if (newTrail) {
                String trail = DriveTrail.values()[controller.level.sector].label;
                text(smallFont, trail + " TRAIL UNLOCKED    /    EQUIP IN CHARACTER", 450, 268, 700, Align.center, Color.GOLD);
            }
            text(smallFont, "ENTER  CONTINUE      R  RETRY      ESC  SELECT", 450, newTrail ? 236 : 254, 700, Align.center, Color.SKY);
        }
        if (paused) {
            buttonText("RESUME", panelX + 110f, panelY + 261f);
            buttonText("SETTINGS", panelX + 110f, panelY + 185f);
            buttonText("RESTART LEVEL", panelX + 110f, panelY + 109f);
            buttonText("RETURN TO LEVEL SELECT", panelX + 110f, panelY + 33f);
        }
        else {
            buttonText(controller.state == NormalLevelController.State.COMPLETE ? "CONTINUE TO LEVEL SELECT" : "RETURN TO LEVEL SELECT", 362);
            buttonText(controller.duel ? "RETRY DUEL" : "RETRY LEVEL " + controller.level.sector, 286);
        }
        batch.end();
    }
    private ResultStyle resultStyle() {
        if (controller.state == NormalLevelController.State.COMPLETE)
            return new ResultStyle(controller.duel ? "DUEL COMPLETE" : canAdvance() ? "MISSION COMPLETE" : "CAMPAIGN COMPLETE",
                controller.level.bossName + " DEFEATED", "The chicken invasion has been contained.", "Humanity survives. For now.",
                color("63F5D2"), color("E8FFFF"), color("A8B8C4"), color("FFD76A"));
        if (controller.lossReason == NormalLevelController.LossReason.DEFENSE_BREACHED)
            return new ResultStyle("MISSION FAILED", "DEFENSE LINE BREACHED", "The chickens got through.", "HUMANITY IS DOOMED.",
                color("FF4D5A"), color("FF9F43"), color("D8DEE6"), color("FFD166"));
        return new ResultStyle("MISSION FAILED", "PILOT DOWN", "Your ship has been destroyed.", "Humanity will remember your sacrifice.",
            color("FF4D5A"), color("FF9A9A"), color("D8DEE6"), color("D8DEE6"));
    }
    private static Color color(String hex) { return Color.valueOf(hex); }
    private static final class ResultStyle {
        final String titleText, reason, message, flavor;
        final Color title, reasonColor, messageColor, flavorColor;
        ResultStyle(String titleText, String reason, String message, String flavor, Color title, Color reasonColor, Color messageColor, Color flavorColor) {
            this.titleText = titleText; this.reason = reason; this.message = message; this.flavor = flavor;
            this.title = title; this.reasonColor = reasonColor; this.messageColor = messageColor; this.flavorColor = flavorColor;
        }
    }
    private void beginShapes() { Gdx.gl.glEnable(GL20.GL_BLEND); Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA); shapes.begin(ShapeRenderer.ShapeType.Filled); }
    private void buttonShape(float y) { buttonShape(y, 560, 480, 58); }
    private void buttonShape(float y, float x, float width, float height) { shapes.setColor(.055f, .18f, .27f, 1); shapes.rect(x, y, width, height); shapes.setColor(.2f, .65f, .8f, 1); shapes.rect(x, y, width, 2); }
    private void buttonText(String label, float y) { text(bodyFont, label, 560, y + 39, 480, Align.center, Color.WHITE); }
    private void buttonText(String label, float x, float y) { text(bodyFont, label, x, y + 39, 480, Align.center, Color.WHITE); }
    private void text(BitmapFont font, String text, float x, float y, float width, int align, Color color) { font.setColor(color); font.draw(batch, text, x, y, width, align, false); }
    private static BitmapFont font(int size) {
        FreeTypeFontGenerator generator = new FreeTypeFontGenerator(Gdx.files.internal("ui/fonts/hud.ttf"));
        try {
            FreeTypeFontGenerator.FreeTypeFontParameter p = new FreeTypeFontGenerator.FreeTypeFontParameter(); p.size = size;
            p.minFilter = com.badlogic.gdx.graphics.Texture.TextureFilter.Linear; p.magFilter = p.minFilter;
            return generator.generateFont(p);
        } finally { generator.dispose(); }
    }
    private boolean canAdvance() {
        return !controller.duel && controller.state == NormalLevelController.State.COMPLETE
            && controller.level.sector > 0 && controller.level.sector < Campaign.COUNT;
    }
    private void advance() {
        navigating = true;
        Gdx.app.postRunnable(() -> game.setScreen(new NormalLevelScreen(game, Campaign.level(controller.level.sector + 1))));
    }
    private void restart() {
        navigating = true;
        Gdx.app.postRunnable(() -> game.setScreen(new NormalLevelScreen(game, controller.level, controller.duel)));
    }
    private void returnToLevels() { navigating = true; Gdx.app.postRunnable(() -> game.setScreen(MenuHubScreen.atLevelSelect(game))); }
    private Texture pauseSettingsPixel() {
        Pixmap pixmap = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        pixmap.setColor(Color.WHITE); pixmap.fill();
        Texture texture = new Texture(pixmap); pixmap.dispose();
        return texture;
    }
    @Override public void dispose() { game.getAudio().stopHatchlings(); bossWarning.dispose(); projectileArt.dispose(); pickupArt.dispose(); art.dispose(); pauseSettingsContent.disposeContent(); pauseSettingsStage.dispose(); pauseSettingsPixel.dispose(); batch.dispose(); shapes.dispose(); titleFont.dispose(); bodyFont.dispose(); smallFont.dispose(); lockWarningFont.dispose(); }
}
