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
    final NormalLevelController controller;
    final FitViewport viewport = new FitViewport(NormalLevelController.WIDTH, NormalLevelController.HEIGHT);
    private final Main game;
    private final GameSettings settings;
    private final NormalLevelArt art;
    private final GameplayProjectileArt projectileArt = new GameplayProjectileArt();
    private final SpriteBatch batch = new SpriteBatch();
    private final ShapeRenderer shapes = new ShapeRenderer();
    private final BossWarningOverlay bossWarning = new BossWarningOverlay();
    private final Stage pauseSettingsStage;
    private final Texture pauseSettingsPixel;
    private final SettingsContent pauseSettingsContent;
    private final BitmapFont titleFont = font(42), bodyFont = font(23), smallFont = font(18);
    private final Color damageNumberColor = new Color();
    private final Set<Integer> heldKeys = new HashSet<>();
    private final Vector2 pointer = new Vector2();
    private boolean navigating, showingPauseSettings;
    private NormalLevelController.State previousState = NormalLevelController.State.PLAYING;
    private float hitAnimationTime, destroyAnimationTime;
    private boolean wasInvulnerable;
    private final InputAdapter input = new InputAdapter() {
        @Override public boolean keyDown(int key) {
            if (navigating) return true;
            if (showingPauseSettings) {
                if (pauseSettingsContent.handleKeyDown(key)) return true;
                if (key == Input.Keys.ESCAPE || key == settings.getKeyBinding(GameSettings.KeyBinding.PAUSE)) { hidePauseSettings(); return true; }
                return true;
            }
            if (key == Input.Keys.ESCAPE || key == settings.getKeyBinding(GameSettings.KeyBinding.PAUSE)) {
                controller.togglePause(); heldKeys.clear(); return true;
            }
            heldKeys.add(key); return true;
        }
        @Override public boolean keyUp(int key) { heldKeys.remove(key); return true; }
        @Override public boolean touchDown(int sx, int sy, int p, int button) {
            if (button != Input.Buttons.LEFT || navigating) return false;
            viewport.unproject(pointer.set(sx, sy));
            if (showingPauseSettings) {
                if (inside(235, 180, 250, 52)) { hidePauseSettings(); return true; }
                return pauseSettingsStage.touchDown(sx, sy, p, button);
            }
            if (controller.state == NormalLevelController.State.PLAYING) {
                if (inside(1450, 836, 115, 42)) { controller.togglePause(); heldKeys.clear(); return true; }
                return false;
            }
            if (controller.state == NormalLevelController.State.PAUSED) {
                if (inside(560, 431, 480, 58)) { controller.togglePause(); heldKeys.clear(); return true; }
                if (inside(560, 355, 480, 58)) { showPauseSettings(); return true; }
                if (inside(560, 279, 480, 58)) { restart(); return true; }
                if (inside(560, 203, 480, 58)) { returnToLevels(); return true; }
            } else {
                if (playerDestroying() && destroyAnimationTime < art.destroyDuration()) return true;
                if (inside(560, 362, 480, 58)) { returnToLevels(); return true; }
                if (inside(560, 286, 480, 58)) { restart(); return true; }
            }
            return false;
        }
        @Override public boolean touchUp(int sx, int sy, int p, int button) {
            return showingPauseSettings && pauseSettingsStage.touchUp(sx, sy, p, button);
        }
        @Override public boolean touchDragged(int sx, int sy, int p) {
            return showingPauseSettings && pauseSettingsStage.touchDragged(sx, sy, p);
        }
    };

    public NormalLevelScreen(Main game) { this(game, NormalLevelDefinition.level1()); }
    public NormalLevelScreen(Main game, NormalLevelDefinition level) {
        this.game = game; settings = game.getSettings();
        controller = new NormalLevelController(level, game.getSelectedCharacter()); art = new NormalLevelArt(level, game.getSelectedCharacter());
        pauseSettingsPixel = pauseSettingsPixel();
        pauseSettingsStage = new Stage(viewport);
        pauseSettingsContent = new SettingsContent(settings, pauseSettingsPixel, 255f, 245f, 1090f, 330f, 1060f, 180f, 250f, 52f, true);
        pauseSettingsStage.addActor(pauseSettingsContent);
        pauseSettingsStage.getRoot().setVisible(false);
    }
    @Override public void show() { Gdx.input.setInputProcessor(input); }
    @Override public void hide() { heldKeys.clear(); if (Gdx.input.getInputProcessor() == input) Gdx.input.setInputProcessor(null); }
    @Override public void resize(int width, int height) { viewport.update(width, height, true); }
    @Override public void pause() {
        heldKeys.clear();
        if (controller.state == NormalLevelController.State.PLAYING) controller.togglePause();
    }
    @Override public void render(float delta) {
        float horizontalMovement = axis(GameSettings.KeyBinding.MOVE_RIGHT, GameSettings.KeyBinding.MOVE_LEFT);
        // The warning is presentation-only: the player remains responsive while the Boss is not yet spawned.
        controller.update(delta, horizontalMovement, axis(GameSettings.KeyBinding.MOVE_UP, GameSettings.KeyBinding.MOVE_DOWN),
            settings.isAutoFireEnabled() || down(GameSettings.KeyBinding.SHOOT), down(GameSettings.KeyBinding.ABILITY));
        if (controller.isBossWarningPending() && !bossWarning.isActive()) {
            bossWarning.start();
        }
        if (bossWarning.isActive() && bossWarning.update(delta)) controller.beginBossEncounter();
        if (playerDestroying()) {
            if (previousState == NormalLevelController.State.LOST) destroyAnimationTime += delta;
            else destroyAnimationTime = 0;
        } else destroyAnimationTime = 0;
        if (controller.invulnerable > 0) {
            if (!wasInvulnerable) hitAnimationTime = 0;
            else hitAnimationTime += delta;
        } else hitAnimationTime = 0;
        wasInvulnerable = controller.invulnerable > 0;
        previousState = controller.state;
        ScreenUtils.clear(.003f, .009f, .023f, 1);
        viewport.apply(); // Camera stays at (800, 450), including during movement and abilities.
        batch.setProjectionMatrix(viewport.getCamera().combined);
        shapes.setProjectionMatrix(viewport.getCamera().combined);
        batch.begin(); art.background(batch, controller.elapsed); art.defenseLine(batch); batch.end();
        drawCombatShapes();
        batch.begin();
        for (NormalLevelController.Heart heart : controller.hearts) art.heart(batch, heart);
        for (NormalEnemy enemy : controller.enemies) art.enemy(batch, enemy, settings.isDamageFlashEnabled());
        for (NormalProjectile projectile : controller.projectiles) {
            if (projectile.hostile) projectileArt.drawEnemyProjectile(batch, projectile.x, projectile.y, controller.elapsed,
                GameplayProjectileArt.ENEMY_PROJECTILE_DISPLAY_SCALE);
            else if (!projectile.crimsonRocket())
                projectileArt.drawFriendlyProjectile(batch, projectile.x, projectile.y, projectile.vx, projectile.vy, controller.elapsed);
            else art.crimsonRocket(batch, projectile);
        }
        if (!playerDestroying() || destroyAnimationTime < art.destroyDuration())
            art.player(batch, controller, horizontalMovement, hitAnimationTime, destroyAnimationTime);
        batch.end();
        drawEnemyHealthAndDamageNumbers();
        drawHud();
        bossWarning.draw(shapes, batch, (OrthographicCamera)viewport.getCamera());
        if (controller.state != NormalLevelController.State.PLAYING &&
            (!playerDestroying() || destroyAnimationTime >= art.destroyDuration())) drawOverlay();
        if (showingPauseSettings) { pauseSettingsStage.act(delta); pauseSettingsStage.draw(); }
    }
    private float axis(GameSettings.KeyBinding positive, GameSettings.KeyBinding negative) { return (down(positive) ? 1 : 0) - (down(negative) ? 1 : 0); }
    private boolean down(GameSettings.KeyBinding binding) { return heldKeys.contains(settings.getKeyBinding(binding)); }
    private boolean playerDestroying() {
        return controller.state == NormalLevelController.State.LOST
            && controller.lossReason == NormalLevelController.LossReason.PLAYER_DESTROYED;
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
        for (NormalProjectile p : controller.projectiles) {
            if (p.hostile || !p.crimsonRocket()) {
                // Texture-backed projectile materials render during the SpriteBatch pass.
            } else if (p.crimsonRocket()) {
                // Texture-backed missile is rendered during the SpriteBatch pass; smoke remains above.
            }
        }
        for (NormalLevelController.Effect e : controller.effects) {
            float fade = 1 - e.age * 2;
            shapes.setColor(1, .62f, .22f, fade * .65f);
            for (int i = 0; i < 8; i++) {
                double a = i * Math.PI / 4;
                shapes.circle(e.x + (float)Math.cos(a) * e.age * 180, e.y + (float)Math.sin(a) * e.age * 180, 3 + fade * 7, 8);
            }
        }
        shapes.end();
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
        }
        shapes.end();
        batch.begin();
        for (NormalEnemy enemy : controller.enemies) {
            if (enemy.kind == NormalEnemy.Kind.BOSS || enemy.hp <= 0) continue;
            float width = Math.max(56, enemy.radius * 2.7f);
            text(smallFont, enemy.displayedHealth() + " / " + Math.round(enemy.maxHp), enemy.x - width / 2,
                enemy.y + enemy.radius + 28, width, Align.center, Color.LIGHT_GRAY);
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
        shapes.end();
        batch.begin();
        text(bodyFont, controller.level.title, 44, 872, 360, Align.left, Color.WHITE);
        text(smallFont, controller.isBossEncounter() ? "BOSS ENCOUNTER" : "WAVE " + controller.waveNumber() + " / " + controller.level.waves.size() + "   " + controller.encounterName(), 44, 843, 370, Align.left, Color.SKY);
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
        text(smallFont, "AUTO FIRE " + (settings.isAutoFireEnabled() ? "ON" : "OFF") + " / " + moveKeys() + " MOVE", CONTROL_HINT_X + 8, CONTROL_HINT_Y + 27,
            CONTROL_HINT_WIDTH - 16, Align.center, Color.LIGHT_GRAY);
        if (boss != null) {
            text(bodyFont, controller.level.bossName, 495, 878, 610, Align.center, Color.WHITE);
            text(smallFont, bossPhaseText(controller.bossPhase(boss)), 495, 846, 610, Align.center, Color.SALMON);
        } else if (controller.betweenWaves()) {
            text(titleFont, controller.nextEncounter(), 300, 534, 1000, Align.center, Color.WHITE);
            text(bodyFont, controller.waveNumber() == 0 ? "HOLD THE LINE. KEEP FLYING." : "SECTOR CLEAR  /  NEXT FORMATION APPROACHING", 250, 485, 1100, Align.center, Color.SKY);
            if (controller.waveNumber() == 0)
                text(smallFont, "DON'T LET ENEMIES REACH THE DEFENSE LINE.", 250, 451, 1100, Align.center, Color.CYAN);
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
            shapes.setColor(.002f, .008f, .025f, .82f); shapes.rect(0, 0, 1600, 900);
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
        float panelY = paused ? 170f : 200f, panelHeight = paused ? 485f : 500f;
        beginShapes(); shapes.setColor(.002f, .008f, .025f, .82f); shapes.rect(0, 0, 1600, 900);
        shapes.setColor(.018f, .045f, .09f, .98f); shapes.rect(450, panelY, 700, panelHeight);
        if (paused) shapes.setColor(.2f, .8f, 1, 1);
        else {
            shapes.setColor(result.title.r, result.title.g, result.title.b, .16f); shapes.rect(450, panelY + panelHeight - 18f, 700, 18f);
            shapes.setColor(result.title.r, result.title.g, result.title.b, .68f); shapes.rect(450, panelY, 4f, panelHeight); shapes.rect(1146, panelY, 4f, panelHeight); shapes.rect(450, panelY, 700, 4f);
            shapes.setColor(result.title.r, result.title.g, result.title.b, 1f);
        }
        shapes.rect(450, panelY + panelHeight - (paused ? 3f : 6f), 700, paused ? 3f : 6f);
        if (paused) { buttonShape(431); buttonShape(355); buttonShape(279); buttonShape(203); }
        else { buttonShape(362); buttonShape(286); }
        shapes.end();
        batch.begin();
        if (paused) {
            text(titleFont, "PAUSED", 450, 609, 700, Align.center, Color.WHITE);
            text(bodyFont, "LEVEL 1  /  FIRST CONTACT", 450, 550, 700, Align.center, Color.SKY);
        } else {
            text(titleFont, result.titleText, 450, 642, 700, Align.center, result.title);
            text(bodyFont, result.reason, 450, 582, 700, Align.center, result.reasonColor);
            text(bodyFont, result.message, 450, 530, 700, Align.center, result.messageColor);
            text(smallFont, result.flavor, 450, 487, 700, Align.center, result.flavorColor);
            text(smallFont, "TARGETS DESTROYED  " + controller.kills, 450, 440, 700, Align.center, Color.LIGHT_GRAY);
        }
        if (paused) {
            buttonText("RESUME", 431); buttonText("SETTINGS", 355); buttonText("RESTART LEVEL", 279); buttonText("RETURN TO LEVEL SELECT", 203);
        }
        else {
            buttonText(controller.state == NormalLevelController.State.COMPLETE ? "CONTINUE TO LEVEL SELECT" : "RETURN TO LEVEL SELECT", 362);
            buttonText("RETRY LEVEL 1", 286);
        }
        batch.end();
    }
    private ResultStyle resultStyle() {
        if (controller.state == NormalLevelController.State.COMPLETE)
            return new ResultStyle("MISSION COMPLETE", "SECTOR SECURED", "The chicken invasion has been contained.", "Humanity survives. For now.",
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
    private void text(BitmapFont font, String text, float x, float y, float width, int align, Color color) { font.setColor(color); font.draw(batch, text, x, y, width, align, false); }
    private static BitmapFont font(int size) {
        FreeTypeFontGenerator generator = new FreeTypeFontGenerator(Gdx.files.internal("ui/fonts/hud.ttf"));
        try {
            FreeTypeFontGenerator.FreeTypeFontParameter p = new FreeTypeFontGenerator.FreeTypeFontParameter(); p.size = size;
            p.minFilter = com.badlogic.gdx.graphics.Texture.TextureFilter.Linear; p.magFilter = p.minFilter;
            return generator.generateFont(p);
        } finally { generator.dispose(); }
    }
    private void restart() { navigating = true; Gdx.app.postRunnable(() -> game.setScreen(new NormalLevelScreen(game, controller.level))); }
    private void returnToLevels() { navigating = true; Gdx.app.postRunnable(() -> game.setScreen(MenuHubScreen.atLevelSelect(game))); }
    private Texture pauseSettingsPixel() {
        Pixmap pixmap = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        pixmap.setColor(Color.WHITE); pixmap.fill();
        Texture texture = new Texture(pixmap); pixmap.dispose();
        return texture;
    }
    @Override public void dispose() { bossWarning.dispose(); projectileArt.dispose(); art.dispose(); pauseSettingsContent.disposeContent(); pauseSettingsStage.dispose(); pauseSettingsPixel.dispose(); batch.dispose(); shapes.dispose(); titleFont.dispose(); bodyFont.dispose(); smallFont.dispose(); }
}
