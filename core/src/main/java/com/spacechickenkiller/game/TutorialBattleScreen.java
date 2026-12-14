package com.spacechickenkiller.game;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.InputMultiplexer;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator.FreeTypeFontParameter;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.FitViewport;

/** Mechanically testable tutorial arena. Placeholder geometry deliberately stands in for final artwork. */
public class TutorialBattleScreen implements Screen {
    public static final float WIDTH = RoguelikeWorld.VIEW_WIDTH, HEIGHT = RoguelikeWorld.VIEW_HEIGHT;
    /** TEST BUILD ONLY — F8 skips/fast-forwards the current Training tutorial step. Disable before release. */
    private static final boolean DEBUG_TUTORIAL_SKIP = Boolean.getBoolean("sck.debugTraining");
    public static final float WORLD_WIDTH = RogueRun.ARENA_W, WORLD_HEIGHT = RogueRun.ARENA_H;
    private static final float PLAYER_RADIUS = 28f;
    /** Training shares Roguelike's aim-rotated DEFAULT wing hardpoints. */
    static final float PLAYER_LEFT_WING_MUZZLE_X_OFFSET = NormalLevelController.PLAYER_LEFT_WING_MUZZLE_X_OFFSET;
    static final float PLAYER_RIGHT_WING_MUZZLE_X_OFFSET = NormalLevelController.PLAYER_RIGHT_WING_MUZZLE_X_OFFSET;
    static final float PLAYER_WING_MUZZLE_Y_OFFSET = NormalLevelController.PLAYER_WING_MUZZLE_Y_OFFSET;
    /** Presentation only; the tutorial's scripted weapon gate remains authoritative. */
    private static final float DEFAULT_WEAPON_VISUAL_DURATION = .15f;
    /** Shared text/spotlight rectangle for the compact bottom-right Ability status. */
    private static final float ABILITY_HUD_X = 1325f, ABILITY_HUD_Y = 92f;
    private static final float ABILITY_HUD_WIDTH = 230f, ABILITY_HUD_HEIGHT = 76f;
    private static final float PLAYER_INVULNERABILITY_DURATION = 1.5f;
    private static final float PLAYER_BLINK_INTERVAL = .12f;
    private static final float CHASER_SPEED = 185f, CHASER_RADIUS = 30f;
    private static final int CHASER_HEALTH = 3;
    private static final float SHOOTER_SPEED = 125f, SHOOTER_RADIUS = 34f;
    private static final int SHOOTER_HEALTH = 8;
    /** The health-tutorial Shooter matches the player's projectile cadence. */
    private static final float SHOOTER_FIRE_INTERVAL = .15f, ENEMY_PROJECTILE_SPEED = 1200f,
        ENEMY_PROJECTILE_LIFETIME = 5f, ENEMY_PROJECTILE_RADIUS = 9f;
    private static final float ABILITY_WAVE_VIEW_HALF_DIAGONAL = (float)Math.sqrt((WIDTH * .5f) * (WIDTH * .5f) + (HEIGHT * .5f) * (HEIGHT * .5f));
    private static final float ABILITY_WAVE_OFFSCREEN_MARGIN = 180f, ABILITY_WAVE_RADIUS_VARIATION = 36f, ABILITY_ENEMY_SPEED = 250f, ABILITY_ENEMY_RADIUS = 24f, ABILITY_WAVE_FADE_IN = .9f;
    private final Main game;
    private final GameSettings settings;
    private final PlayerProgress progress;
    /** Fresh per screen: no tutorial XP, Run Coins, rerolls, or upgrades can leak into a real expedition. */
    private final TrainingRogueProgression rogueProgression = new TrainingRogueProgression();
    private final OrthographicCamera worldCamera = new OrthographicCamera();
    private final FitViewport worldViewport = new FitViewport(WIDTH, HEIGHT, worldCamera);
    private final ShapeRenderer shapes = new ShapeRenderer();
    /** Training resolves the current shared DEFAULT visuals locally; roster selection is intentionally ignored. */
    private final SpriteBatch shipBatch = new SpriteBatch();
    private final TrainingVisualArt trainingArt = new TrainingVisualArt();
    private final TrainingDangerVignette dangerVignette = new TrainingDangerVignette();
    private final GameplayProjectileArt projectileArt = new GameplayProjectileArt();
    private final PickupArt pickupArt = new PickupArt();
    private final Stage hudStage = new Stage(new FitViewport(WIDTH, HEIGHT));
    private final Stage pauseStage = new Stage(new FitViewport(WIDTH, HEIGHT));
    private final Vector2 playerPosition = new Vector2();
    private final Vector2 movement = new Vector2();
    private final Vector2 heartPickupDropPosition = new Vector2();
    private final Vector2 hudPointer = new Vector2();
    private final Vector2 hudProjectedEdge = new Vector2();
    private final Array<Bullet> bullets = new Array<>();
    private final Array<TutorialEnemy> enemies = new Array<>();
    private final Array<EnemyProjectile> enemyProjectiles = new Array<>();
    private final RadialBarrageAbility radialBarrage = new RadialBarrageAbility();
    private final Vector3 mouseWorld = new Vector3();
    private final BitmapFont hudFont;
    private final BitmapFont hudSmallFont;
    private final BitmapFont upgradeSmallFont;
    private final BitmapFont upgradeNormalFont;
    private final BitmapFont upgradeTitleFont;
    private final Label coinsLabel;
    private final Label abilityLabel;
    private final Texture heartFull;
    private final Texture heartEmpty;
    private final Actor heartsHud;
    private final Actor progressionHud;
    private final TutorialController tutorial;
    private final TutorialObjectivePanel objectivePanel;
    private final MovementTutorialOverlay movementOverlay;
    private final TutorialPresentationLayer tutorialPresentation;
    private final AimTargetOverlay aimTargetOverlay;
    private final AbilityTutorialOverlay abilityTutorialOverlay;
    private final TrainingCompleteOverlay trainingCompleteOverlay;
    /** Static, non-attacking target used only by the weapons-training encounter. */
    private DamageableTarget staticWeaponsTrainingTarget;
    /** World-space recovery item dropped only when the health-tutorial Shooter is defeated. */
    private HeartPickup heartPickup;
    private final Image fadeOverlay;
    private Image pauseOverlay;
    private final Group pauseRoot = new Group();
    private final Group pausePageContainer = new Group();
    private final Group pauseHomePage = new Group();
    private final Group pauseSettingsPage = new Group();
    private final Group restartConfirmPage = new Group();
    private SettingsContent pauseSettingsContent;
    private final Texture pixel;
    /** Radians, matching RogueRun/RogueBattleScreen's world-space aiming convention. */
    private float facingRadians = MathUtils.PI / 2f;
    private float fireCooldown, visualElapsed, normalWeaponVisualTimer, lastHorizontalMovement, destroyAnimationTime;
    private float abilityCooldown;
    private float invulnerabilityTimer;
    private float blinkElapsed;
    private InputMultiplexer input;
    private boolean paused;
    private boolean pauseTransitioning;
    private boolean pausePageTransitioning;
    private boolean returningToMenu;
    private boolean restarting;
    private boolean pendingTutorialInvulnerability;
    private boolean playerDeathSoundPlayed;
    private boolean trainingShooterDamageUnlocked;
    /** Stops the health-tutorial Shooter permanently once its first valid hit has taught damage. */
    private boolean healthTutorialShooterFiringEnabled;
    private boolean waitingForGameplayKeyRelease;
    private boolean completionStarted;
    /** Makes the debug Ability skip spawn its wave in its final visible formation, not off-screen. */
    private boolean debugAbilityWaveReadySpawn;
    private int settingsHandledKey = -1;
    private int observedXpPickupEvents;

    public TutorialBattleScreen(Main game) { this(game, .7f); }
    static NormalCharacter trainingCharacter() { return TrainingVisualArt.TRAINING_CHARACTER; }
    /** A quick fade-in is used only for an in-place level restart. */
    public TutorialBattleScreen(Main game, float fadeInDuration) {
        this.game = game;
        settings = game.getSettings();
        progress = game.getPlayerProgress();
        progress.resetRunState();
        pixel = pixel();
        radialBarrage.reset();
        hudFont = font("ui/fonts/menu.ttf", 26);
        hudSmallFont = font("ui/fonts/hud.ttf", 21);
        upgradeSmallFont = GameFonts.system(22);
        upgradeNormalFont = GameFonts.system(29);
        upgradeTitleFont = GameFonts.system(56);
        heartFull = new Texture(Gdx.files.internal("ui/hud/heart_full.png"));
        heartEmpty = new Texture(Gdx.files.internal("ui/hud/heart_empty.png"));
        heartsHud = new HeartHud();
        progressionHud = new ProgressionHud();
        coinsLabel = label("RUN COINS\n0", hudFont, 1320f, 820f, 235f, Align.right);
        abilityLabel = label("ABILITY\nREADY", hudSmallFont, ABILITY_HUD_X, ABILITY_HUD_Y, ABILITY_HUD_WIDTH, Align.center);
        // The shared status rectangle is taller than label(...)'s generic 70px HUD-label height.
        abilityLabel.setBounds(ABILITY_HUD_X, ABILITY_HUD_Y, ABILITY_HUD_WIDTH, ABILITY_HUD_HEIGHT);
        hudStage.addActor(progressionHud);
        hudStage.addActor(heartsHud);
        hudStage.addActor(coinsLabel);
        hudStage.addActor(abilityLabel);
        tutorial = new TutorialController(settings);
        objectivePanel = new TutorialObjectivePanel(pixel, hudSmallFont, hudSmallFont);
        objectivePanel.updateObjective(tutorial);
        hudStage.addActor(objectivePanel);
        movementOverlay = new MovementTutorialOverlay(pixel, hudSmallFont);
        hudStage.addActor(movementOverlay);
        tutorialPresentation = new TutorialPresentationLayer(pixel, hudFont, hudSmallFont, WIDTH, HEIGHT);
        hudStage.addActor(tutorialPresentation);
        abilityTutorialOverlay = new AbilityTutorialOverlay(pixel, hudSmallFont);
        hudStage.addActor(abilityTutorialOverlay);
        aimTargetOverlay = new AimTargetOverlay(pixel);
        hudStage.addActor(aimTargetOverlay);
        trainingCompleteOverlay = new TrainingCompleteOverlay(pixel, hudFont, hudSmallFont, WIDTH, HEIGHT);
        hudStage.addActor(trainingCompleteOverlay);
        fadeOverlay = new Image(pixel);
        fadeOverlay.setFillParent(true);
        fadeOverlay.setColor(0f, 0f, 0f, 1f);
        fadeOverlay.setTouchable(Touchable.disabled);
        hudStage.addActor(fadeOverlay);
        fadeOverlay.addAction(Actions.fadeOut(fadeInDuration, Interpolation.fade));
        buildPauseUi();
        playerPosition.set(WORLD_WIDTH / 2f, WORLD_HEIGHT / 2f);
        worldCamera.position.set(playerPosition.x, playerPosition.y, 0f);
        worldCamera.update();
    }

    @Override public void show() {
        input = new InputMultiplexer(pauseStage, hudStage, new InputAdapter() {
            @Override public boolean keyDown(int keycode) {
                if (paused && pauseSettingsPage.isVisible() && pauseSettingsContent.handleKeyDown(keycode)) {
                    settingsHandledKey = keycode;
                    return true;
                }
                return false;
            }
            @Override public boolean touchDown(int screenX, int screenY, int pointer, int button) {
                if (returningToMenu || button != Input.Buttons.LEFT) return true;
                if (trainingCompleteOverlay.isActive()) {
                    if (trainingCompleteOverlay.canContinue()) returnFromTrainingCompletion();
                    return true;
                }
                if (paused) return true;
                if (tutorial.isUpgradeSelectionActive()) {
                    hudPointer.set(screenX, screenY); hudStage.screenToStageCoordinates(hudPointer);
                    if (RogueUpgradeOverlay.rerollAt(hudPointer.x, hudPointer.y)) rogueProgression.reroll();
                    else {
                        int choice = RogueUpgradeOverlay.choiceAt(hudPointer.x, hudPointer.y, rogueProgression.run().choices.size());
                        if (choice >= 0 && rogueProgression.choose(choice) != null) tutorial.reportUpgradeSelected();
                    }
                    return true;
                }
                // Narration uses a deliberate two-click flow: reveal text first, then Continue later.
                if (tutorialPresentation.finishNarrationImmediately()) return true;
                if (tutorial.isAimTrainingActive()) {
                    hudPointer.set(screenX, screenY); hudStage.screenToStageCoordinates(hudPointer);
                    if (aimTargetOverlay.hit(hudPointer.x, hudPointer.y)) { aimAtScreen(screenX, screenY); tutorial.reportAimHit(); }
                    return true;
                }
                if (tutorialPresentation.acceptContinue()) { tutorial.continuePresentation(); return true; }
                if (tutorial.canAim()) aimAtScreen(screenX, screenY);
                return true;
            }
            @Override public boolean touchDragged(int screenX, int screenY, int pointer) {
                if (!paused && !returningToMenu && tutorial.canAim() && insideWorldViewport(screenX, screenY))
                    aimAtScreen(screenX, screenY);
                return true;
            }
        });
        Gdx.input.setInputProcessor(input);
    }
    @Override public void render(float delta) {
        boolean completionActive = trainingCompleteOverlay.isActive();
        int pauseKey = settings.getKeyBinding(GameSettings.KeyBinding.PAUSE);
        boolean configuredPausePressed = Gdx.input.isKeyJustPressed(pauseKey) && settingsHandledKey != pauseKey;
        boolean cancelRestartPressed = paused && restartConfirmPage.isVisible()
                && (configuredPausePressed || Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE));
        if (!completionActive && !pauseTransitioning && !pausePageTransitioning && !returningToMenu && !restarting) {
            if (!paused && configuredPausePressed) pauseBattle();
            else if (cancelRestartPressed) cancelRestartConfirmation();
            else if (paused && configuredPausePressed && pauseSettingsPage.isVisible()) showPauseHome();
            else if (paused && configuredPausePressed) resumeBattle();
        }
        settingsHandledKey = -1;
        if (!paused && !pauseTransitioning && !returningToMenu && !restarting && isPlayerBlinking()) blinkElapsed += delta;
        else if (!isPlayerBlinking()) blinkElapsed = 0f;
        if (!paused && !returningToMenu && DEBUG_TUTORIAL_SKIP && Gdx.input.isKeyJustPressed(Input.Keys.F8)) {
            if (!tutorial.isAimTrainingActive() && tutorialPresentation.acceptContinue()) {
                tutorial.continuePresentation();
            } else {
                debugSkipCurrentTutorialStep();
            }
        } else if (completionActive && !returningToMenu && Gdx.input.isKeyJustPressed(Input.Keys.SPACE)) {
            if (trainingCompleteOverlay.canContinue()) returnFromTrainingCompletion();
        } else if (!paused && !returningToMenu && Gdx.input.isKeyJustPressed(Input.Keys.SPACE)) {
            if (!tutorial.isAimTrainingActive() && tutorialPresentation.acceptContinue()) {
                tutorial.continuePresentation();
            }
        }
        if (!paused && !returningToMenu) update(delta);
        playPendingXpPickupSounds();
        renderWorld();
        renderDangerVignette();
        updateHud();
        hudStage.act(delta);
        if (!paused && tutorialPresentation.consumeAutoContinue()) tutorial.continuePresentation();
        hudStage.draw();
        renderUpgradeOverlay();
        pauseStage.act(delta);
        pauseStage.draw();
    }
    private void buildPauseUi() {
        pauseRoot.setSize(WIDTH, HEIGHT);
        pauseRoot.setTouchable(Touchable.disabled);
        pauseRoot.setVisible(false);
        pauseOverlay = new Image(pixel);
        pauseOverlay.setBounds(0f, 0f, WIDTH, HEIGHT);
        pauseOverlay.setColor(0f, 0f, 0f, .60f);
        pauseOverlay.setTouchable(Touchable.disabled);
        pauseRoot.addActor(pauseOverlay);
        pausePageContainer.setSize(WIDTH, HEIGHT);
        pausePageContainer.setTouchable(Touchable.childrenOnly);
        pauseRoot.addActor(pausePageContainer);
        buildPauseHomePage();
        buildPauseSettingsPage();
        buildRestartConfirmationPage();
        pausePageContainer.addActor(pauseHomePage);
        pausePageContainer.addActor(pauseSettingsPage);
        pausePageContainer.addActor(restartConfirmPage);
        resetPausePages();
        pauseStage.addActor(pauseRoot);
        UiClickSound.attach(pauseStage, game.getAudio());
    }
    private void buildPauseHomePage() {
        pauseHomePage.setSize(WIDTH, HEIGHT);
        pauseHomePage.setTouchable(Touchable.childrenOnly);
        PausePanel panel = new PausePanel();
        panel.setBounds(500f, 170f, 600f, 495f);
        pauseHomePage.addActor(panel);
        Label title = label("PAUSED", hudFont, 500f, 535f, 600f, Align.center);
        title.setTouchable(Touchable.disabled);
        pauseHomePage.addActor(title);
        PauseButton resume = new PauseButton("RESUME", this::resumeBattle, true);
        resume.setBounds(640f, 455f, 320f, 52f);
        pauseHomePage.addActor(resume);
        PauseButton restart = new PauseButton("RESTART", this::showRestartConfirmation, true);
        restart.setBounds(640f, 382f, 320f, 52f);
        pauseHomePage.addActor(restart);
        PauseButton settingsButton = new PauseButton("SETTINGS", this::showPauseSettings, true);
        settingsButton.setBounds(640f, 309f, 320f, 52f);
        pauseHomePage.addActor(settingsButton);
        PauseButton menu = new PauseButton("MAIN MENU", this::returnToMainMenu, true);
        menu.setBounds(640f, 236f, 320f, 52f);
        pauseHomePage.addActor(menu);
    }
    private void buildRestartConfirmationPage() {
        restartConfirmPage.setSize(WIDTH, HEIGHT);
        restartConfirmPage.setTouchable(Touchable.disabled);
        PausePanel panel = new PausePanel();
        panel.setBounds(480f, 280f, 640f, 340f);
        restartConfirmPage.addActor(panel);
        Label title = label("RESTART LEVEL?", hudFont, 480f, 505f, 640f, Align.center);
        title.setTouchable(Touchable.disabled);
        restartConfirmPage.addActor(title);
        Label warning = label("Restarting the level will discard\nall rewards earned during this run.", hudSmallFont, 520f, 410f, 560f, Align.center);
        warning.setTouchable(Touchable.disabled);
        restartConfirmPage.addActor(warning);
        PauseButton yes = new PauseButton("YES", this::restartTutorialLevel, true);
        yes.setBounds(565f, 320f, 210f, 52f);
        restartConfirmPage.addActor(yes);
        PauseButton no = new PauseButton("NO", this::cancelRestartConfirmation, true);
        no.setBounds(825f, 320f, 210f, 52f);
        restartConfirmPage.addActor(no);
    }
    private void buildPauseSettingsPage() {
        pauseSettingsPage.setSize(WIDTH, HEIGHT);
        pauseSettingsPage.setTouchable(Touchable.disabled);
        PausePanel panel = new PausePanel();
        panel.setBounds(190f, 145f, 1220f, 600f);
        pauseSettingsPage.addActor(panel);
        Label title = label("SETTINGS", hudFont, 190f, 625f, 1220f, Align.center);
        title.setTouchable(Touchable.disabled);
        pauseSettingsPage.addActor(title);
        PauseButton back = new PauseButton("< BACK", this::showPauseHome, true);
        back.setBounds(235f, 180f, 250f, 52f);
        pauseSettingsPage.addActor(back);
        pauseSettingsContent = new SettingsContent(settings, pixel, 255f, 245f, 1090f, 330f, 1060f, 180f, 250f, 52f);
        pauseSettingsPage.addActor(pauseSettingsContent);
    }
    private void resetPausePages() {
        pausePageTransitioning = false;
        pauseHomePage.clearActions(); pauseSettingsPage.clearActions(); restartConfirmPage.clearActions();
        pauseHomePage.setPosition(0f, 0f); pauseHomePage.setVisible(true); pauseHomePage.setTouchable(Touchable.childrenOnly);
        pauseSettingsPage.setPosition(WIDTH, 0f); pauseSettingsPage.setVisible(false); pauseSettingsPage.setTouchable(Touchable.disabled);
        restartConfirmPage.setVisible(false); restartConfirmPage.setTouchable(Touchable.disabled);
    }
    private void showPauseSettings() {
        if (!paused || pauseTransitioning || pausePageTransitioning || returningToMenu) return;
        pausePageTransitioning = true;
        pauseSettingsContent.refreshFromSettings();
        pauseHomePage.setTouchable(Touchable.disabled);
        pauseSettingsPage.clearActions();
        pauseSettingsPage.setPosition(WIDTH, 0f);
        pauseSettingsPage.setVisible(true);
        pauseSettingsPage.setTouchable(Touchable.disabled);
        pauseHomePage.addAction(Actions.moveTo(-WIDTH, 0f, .32f, Interpolation.pow3Out));
        pauseSettingsPage.addAction(Actions.sequence(
            Actions.moveTo(0f, 0f, .32f, Interpolation.pow3Out),
            Actions.run(() -> { pauseHomePage.setVisible(false); pauseSettingsPage.setTouchable(Touchable.childrenOnly); pausePageTransitioning = false; })
        ));
    }
    private void showPauseHome() {
        if (!paused || pauseTransitioning || pausePageTransitioning || returningToMenu || !pauseSettingsPage.isVisible()) return;
        pausePageTransitioning = true;
        pauseSettingsContent.cancelRebinding();
        pauseSettingsPage.setTouchable(Touchable.disabled);
        pauseHomePage.clearActions();
        pauseHomePage.setPosition(-WIDTH, 0f);
        pauseHomePage.setVisible(true);
        pauseHomePage.setTouchable(Touchable.disabled);
        pauseSettingsPage.addAction(Actions.moveTo(WIDTH, 0f, .32f, Interpolation.pow3Out));
        pauseHomePage.addAction(Actions.sequence(
            Actions.moveTo(0f, 0f, .32f, Interpolation.pow3Out),
            Actions.run(() -> { pauseSettingsPage.setVisible(false); pauseHomePage.setTouchable(Touchable.childrenOnly); pausePageTransitioning = false; })
        ));
    }
    private void showRestartConfirmation() {
        if (!paused || pauseTransitioning || pausePageTransitioning || returningToMenu || restarting || !pauseHomePage.isVisible()) return;
        pauseHomePage.setTouchable(Touchable.disabled);
        pauseHomePage.setVisible(false);
        restartConfirmPage.setVisible(true);
        restartConfirmPage.setTouchable(Touchable.enabled);
    }
    private void cancelRestartConfirmation() {
        if (!paused || pauseTransitioning || returningToMenu || restarting || !restartConfirmPage.isVisible()) return;
        restartConfirmPage.setVisible(false);
        restartConfirmPage.setTouchable(Touchable.disabled);
        pauseHomePage.setVisible(true);
        pauseHomePage.setTouchable(Touchable.childrenOnly);
    }
    private void pauseBattle() {
        paused = true;
        waitingForGameplayKeyRelease = true;
        pauseTransitioning = true;
        resetPausePages();
        pauseRoot.clearActions();
        pauseRoot.setPosition(0f, HEIGHT);
        pauseRoot.setVisible(true);
        pauseRoot.setTouchable(Touchable.disabled);
        pauseRoot.addAction(Actions.sequence(
            Actions.moveTo(0f, 0f, .35f, Interpolation.pow3Out),
            Actions.run(() -> { pauseRoot.setTouchable(Touchable.childrenOnly); pauseTransitioning = false; })
        ));
    }
    private void resumeBattle() {
        if (!paused || pauseTransitioning || pausePageTransitioning || returningToMenu || !pauseHomePage.isVisible()) return;
        pauseTransitioning = true;
        pauseRoot.setTouchable(Touchable.disabled);
        pauseRoot.clearActions();
        pauseRoot.addAction(Actions.sequence(
            Actions.moveTo(0f, HEIGHT, .28f, Interpolation.pow3In),
            Actions.visible(false),
            Actions.run(() -> { paused = false; pauseTransitioning = false; })
        ));
    }
    private void returnToMainMenu() {
        if (!paused || pauseTransitioning || pausePageTransitioning || returningToMenu || !pauseHomePage.isVisible()) return;
        returningToMenu = true;
        pauseTransitioning = true;
        pauseRoot.setTouchable(Touchable.disabled);
        pauseRoot.clearActions();
        pauseRoot.addAction(Actions.sequence(
            Actions.moveTo(0f, HEIGHT, .28f, Interpolation.pow3In),
            Actions.visible(false),
            Actions.run(this::fadeBattleToMainMenu)
        ));
    }
    private void restartTutorialLevel() {
        if (!paused || pauseTransitioning || returningToMenu || restarting || !restartConfirmPage.isVisible()) return;
        restarting = true;
        pauseTransitioning = true;
        restartConfirmPage.setTouchable(Touchable.disabled);
        pauseRoot.setTouchable(Touchable.disabled);
        pauseRoot.clearActions();
        pauseRoot.addAction(Actions.sequence(
            Actions.moveTo(0f, HEIGHT, .28f, Interpolation.pow3In),
            Actions.visible(false),
            Actions.run(this::fadeBattleToRestart)
        ));
    }
    private void fadeBattleToMainMenu() {
        fadeOverlay.clearActions();
        fadeOverlay.setVisible(true);
        fadeOverlay.getColor().a = 0f;
        fadeOverlay.addAction(Actions.sequence(
            Actions.fadeIn(.7f, Interpolation.fade),
            Actions.run(() -> game.setScreen(new MenuHubScreen(game)))
        ));
    }
    /** Completion has no pause/restart route: its sole accepted action is a safe fade back to the Menu Hub. */
    private void returnFromTrainingCompletion() {
        if (!trainingCompleteOverlay.canContinue() || returningToMenu) return;
        returningToMenu = true;
        pauseRoot.setTouchable(Touchable.disabled);
        fadeBattleToMainMenu();
    }
    private void fadeBattleToRestart() {
        fadeOverlay.clearActions();
        fadeOverlay.setVisible(true);
        fadeOverlay.getColor().a = 0f;
        fadeOverlay.addAction(Actions.sequence(
            Actions.fadeIn(.4f, Interpolation.fade),
            Actions.run(() -> game.setScreen(new TutorialBattleScreen(game, .4f)))
        ));
    }
    private void update(float delta) {
        visualElapsed += delta;
        if (tutorial.getState() == TutorialController.State.FAILED) {
            if (!playerDeathSoundPlayed) {
                playerDeathSoundPlayed = true;
                game.getAudio().playPlayerShipExplosion();
            }
            destroyAnimationTime += delta;
        } else {
            playerDeathSoundPlayed = false;
            destroyAnimationTime = 0f;
        }
        tutorial.update(delta);
        if (tutorial.isTrainingComplete()) {
            beginTrainingCompletion();
            return;
        }
        if (tutorial.consumeTargetSpawnRequest()) spawnStaticWeaponsTrainingTarget();
        if (tutorial.consumeChaserSpawnRequest()) spawnChasers();
        if (tutorial.consumeUpgradeTestSpawnRequest()) spawnUpgradeTestWave();
        if (tutorial.consumeShooterSpawnRequest()) spawnShooter();
        if (tutorial.consumeHeartPickupSpawnRequest()) spawnHeartPickup(heartPickupDropPosition.x, heartPickupDropPosition.y);
        if (tutorial.consumeAbilityWaveSpawnRequest()) {
            spawnAbilityTrainingWave(debugAbilityWaveReadySpawn);
            debugAbilityWaveReadySpawn = false;
        }
        // The item stays physically fixed during the general item-drop lesson, while its visual bob/glow remains alive.
        if (heartPickup != null && tutorial.isItemDropExplanation()) heartPickup.update(delta);
        if (pendingTutorialInvulnerability && tutorial.isShooterTrainingActive()) {
            pendingTutorialInvulnerability = false;
            invulnerabilityTimer = PLAYER_INVULNERABILITY_DURATION;
            blinkElapsed = 0f;
        }
        if (!trainingShooterDamageUnlocked && tutorial.isShooterDamageUnlocked()) {
            trainingShooterDamageUnlocked = true;
            for (TutorialEnemy enemy : enemies) if (enemy.type == TutorialEnemy.Type.SHOOTER) enemy.setHealth(1);
        }
        if (!tutorial.isWorldGameplayActive()) return;
        updateCooldowns(delta);
        if (invulnerabilityTimer > 0f) invulnerabilityTimer = Math.max(0f, invulnerabilityTimer - delta);
        if (canAcceptGameplayInput()) {
            if (tutorial.canMove()) updateMovement(delta);
            else lastHorizontalMovement = 0f;
            updateFiringAndAbility();
        }
        if (updateHeartPickup(delta)) return;
        TrainingRogueProgression.UpdateResult pickupResult = rogueProgression.updatePickups(delta, playerPosition.x, playerPosition.y);
        if (pickupResult.xpCollected > 0 || pickupResult.runCoinsCollected > 0)
            tutorial.reportProgressionPickups(pickupResult.xpCollected, pickupResult.runCoinsCollected);
        if (pickupResult.levelReached) tutorial.reportLevelReached();
        if (!tutorial.isWorldGameplayActive()) return;
        updateBullets(delta);
        updateEnemies(delta);
        updateRadialBarrage(delta);
        updateEnemyProjectiles(delta);
        updateCamera(delta);
    }
    private void playPendingXpPickupSounds() {
        int current = rogueProgression.run().xpPickupEvents;
        int pending = current - observedXpPickupEvents;
        if (pending > 0) game.getAudio().playXpPickups(pending);
        observedXpPickupEvents = current;
    }
    /** One-shot success handoff: clear transient combat, then decide whether permanent progression can be written. */
    private void beginTrainingCompletion() {
        if (completionStarted) return;
        completionStarted = true;
        bullets.clear();
        enemyProjectiles.clear();
        enemies.clear();
        rogueProgression.pickups().clear();
        staticWeaponsTrainingTarget = null;
        heartPickup = null;
        radialBarrage.reset();
        boolean rewardGranted = !DEBUG_TUTORIAL_SKIP && progress.claimTrainingCompletionReward(100);
        trainingCompleteOverlay.show(DEBUG_TUTORIAL_SKIP, rewardGranted);
    }
    private void updateMovement(float delta) {
        movement.setZero();
        if (Gdx.input.isKeyPressed(settings.getKeyBinding(GameSettings.KeyBinding.MOVE_UP))) movement.y += 1f;
        if (Gdx.input.isKeyPressed(settings.getKeyBinding(GameSettings.KeyBinding.MOVE_DOWN))) movement.y -= 1f;
        if (Gdx.input.isKeyPressed(settings.getKeyBinding(GameSettings.KeyBinding.MOVE_LEFT))) movement.x -= 1f;
        if (Gdx.input.isKeyPressed(settings.getKeyBinding(GameSettings.KeyBinding.MOVE_RIGHT))) movement.x += 1f;
        lastHorizontalMovement = movement.x;
        if (!movement.isZero()) {
            boolean movedUp = movement.y > 0f;
            boolean movedDown = movement.y < 0f;
            boolean movedLeft = movement.x < 0f;
            boolean movedRight = movement.x > 0f;
            float previousX = playerPosition.x;
            float previousY = playerPosition.y;
            movement.nor().scl(rogueProgression.movementSpeed() * delta);
            playerPosition.add(movement);
            clampPlayerToArena();
            float distanceTravelled = playerPosition.dst(previousX, previousY);
            tutorial.reportMovement(distanceTravelled);
            if (distanceTravelled > 0f) tutorial.reportMovementDirections(movedUp, movedDown, movedLeft, movedRight);
        }
    }
    private void updateCooldowns(float delta) {
        fireCooldown = Math.max(0f, fireCooldown - delta);
        normalWeaponVisualTimer = Math.max(0f, normalWeaponVisualTimer - delta);
        if (abilityCooldown > 0f) abilityCooldown = Math.max(0f, abilityCooldown - delta);
    }
    private void updateFiringAndAbility() {
        // Training deliberately ignores the saved Auto Fire preference: only its combat phases may emit normal rounds.
        if (tutorial.allowsWeaponFire() && fireCooldown <= 0f) {
            spawnBullet();
            fireCooldown = rogueProgression.fireInterval();
        }
        if (tutorial.canUseAbility() && Gdx.input.isKeyJustPressed(settings.getKeyBinding(GameSettings.KeyBinding.ABILITY))) activateDefaultAbility();
    }
    /** Real reusable Default Character ability activation path, shared by the configured key and debug shortcut. */
    private boolean activateDefaultAbility() {
        if (!tutorial.canUseAbility() || abilityCooldown > 0f) return false;
        abilityCooldown = rogueProgression.abilityInterval();
        radialBarrage.cast(playerPosition.x, playerPosition.y);
        game.getAudio().playNovaBurst();
        tutorial.reportAbilityActivated();
        return true;
    }
    /**
     * Development-only phase-aware fast-forward. It deliberately uses normal controller reports so
     * spawn requests, narrative phases, and encounter cleanup stay on the real tutorial path.
     */
    private boolean debugSkipCurrentTutorialStep() {
        TutorialController.Phase phase = tutorial.getPhase();
        boolean skipped = false;
        switch (phase) {
            case ACTIVE_MOVEMENT:
                skipped = tutorial.debugCompleteMovement();
                break;
            case ACTIVE_AIMING:
                skipped = tutorial.debugCompleteAiming();
                break;
            case ACTIVE_TARGET:
                if (staticWeaponsTrainingTarget != null)
                    rogueProgression.dropFirstEnemyRewards(staticWeaponsTrainingTarget.position.x, staticWeaponsTrainingTarget.position.y);
                staticWeaponsTrainingTarget = null;
                tutorial.reportTargetDestroyed();
                skipped = true;
                break;
            case ACTIVE_REWARD_PICKUPS:
                if (!rogueProgression.pickups().isEmpty()) {
                    RogueRun.Pickup pickup = rogueProgression.pickups().get(0);
                    playerPosition.set(pickup.x, pickup.y);
                    TrainingRogueProgression.UpdateResult result = rogueProgression.updatePickups(0f, playerPosition.x, playerPosition.y);
                    tutorial.reportProgressionPickups(result.xpCollected, result.runCoinsCollected);
                    skipped = result.xpCollected > 0 || result.runCoinsCollected > 0;
                }
                break;
            case ACTIVE_CHASERS:
                for (int i = enemies.size - 1; i >= 0; i--) {
                    if (enemies.get(i).type == TutorialEnemy.Type.CHASER) {
                        rogueProgression.dropProgressionChaserRewards(enemies.get(i).position.x, enemies.get(i).position.y);
                        enemies.removeIndex(i);
                        tutorial.reportChaserDestroyed();
                    }
                }
                while (!rogueProgression.pickups().isEmpty()) {
                    RogueRun.Pickup pickup = rogueProgression.pickups().get(0);
                    playerPosition.set(pickup.x, pickup.y);
                    TrainingRogueProgression.UpdateResult result = rogueProgression.updatePickups(0f, playerPosition.x, playerPosition.y);
                    tutorial.reportProgressionPickups(result.xpCollected, result.runCoinsCollected);
                    if (result.levelReached) tutorial.reportLevelReached();
                }
                skipped = true;
                break;
            case ACTIVE_UPGRADE_SELECTION:
                if (!rogueProgression.run().choices.isEmpty() && rogueProgression.choose(0) != null) {
                    tutorial.reportUpgradeSelected();
                    skipped = true;
                }
                break;
            case ACTIVE_UPGRADE_TEST:
                for (int i = enemies.size - 1; i >= 0; i--) {
                    if (enemies.get(i).type == TutorialEnemy.Type.CHASER) {
                        enemies.removeIndex(i);
                        tutorial.reportUpgradeTestEnemyDestroyed();
                    }
                }
                skipped = true;
                break;
            case ACTIVE_SHOOTER:
                if (!tutorial.isShooterDamageUnlocked()) {
                    TutorialController.Phase beforeDamage = tutorial.getPhase();
                    damagePlayer(1);
                    skipped = tutorial.getPhase() != beforeDamage;
                } else {
                    for (int i = enemies.size - 1; i >= 0; i--) {
                        if (enemies.get(i).type == TutorialEnemy.Type.SHOOTER) {
                            heartPickupDropPosition.set(enemies.get(i).position);
                            enemies.removeIndex(i);
                            tutorial.reportShooterDestroyed();
                            skipped = true;
                            break;
                        }
                    }
                }
                break;
            case ACTIVE_HEART_PICKUP:
                if (heartPickup != null) {
                    playerPosition.set(heartPickup.position);
                    skipped = updateHeartPickup(0f);
                }
                break;
            case ABILITY_WARNING:
            case ABILITY_WAVE_APPROACH:
                debugAbilityWaveReadySpawn = tutorial.debugFinishAbilityApproach();
                skipped = debugAbilityWaveReadySpawn;
                break;
            case ACTIVE_ABILITY:
                skipped = activateDefaultAbility();
                break;
            case ABILITY_RESOLVING:
                for (int i = enemies.size - 1; i >= 0; i--) {
                    if (enemies.get(i).type == TutorialEnemy.Type.ABILITY_TRAINING) {
                        enemies.removeIndex(i);
                        tutorial.reportAbilityEnemyDestroyed();
                    }
                }
                skipped = tutorial.debugFinishAbilityResolution();
                break;
            default:
                break;
        }
        if (skipped) Gdx.app.log("Tutorial", "[DEBUG] F8 skipped tutorial phase: " + phase);
        return skipped;
    }
    private void spawnBullet() {
        spawnBulletPair(facingRadians);
        for (int rank = 1; rank <= rogueProgression.spreadRank(); rank++) {
            float spread = .13f * rank;
            spawnBulletPair(facingRadians - spread);
            spawnBulletPair(facingRadians + spread);
        }
        normalWeaponVisualTimer = DEFAULT_WEAPON_VISUAL_DURATION;
        game.getAudio().playPixelShoot();
    }
    private void spawnBulletPair(float heading) {
        float[] leftMuzzle = PlayerWeaponHardpoints.rotated(playerPosition.x, playerPosition.y, heading,
            PLAYER_LEFT_WING_MUZZLE_X_OFFSET, PLAYER_WING_MUZZLE_Y_OFFSET);
        float[] rightMuzzle = PlayerWeaponHardpoints.rotated(playerPosition.x, playerPosition.y, heading,
            PLAYER_RIGHT_WING_MUZZLE_X_OFFSET, PLAYER_WING_MUZZLE_Y_OFFSET);
        spawnBulletFrom(leftMuzzle[0], leftMuzzle[1], heading);
        spawnBulletFrom(rightMuzzle[0], rightMuzzle[1], heading);
    }
    private void spawnBulletFrom(float x, float y, float heading) {
        Bullet bullet = new Bullet();
        bullet.position.set(x, y);
        bullet.velocity.set(MathUtils.cos(heading), MathUtils.sin(heading)).scl(rogueProgression.projectileSpeed());
        bullet.damage = rogueProgression.damageCredits();
        bullet.lifeLimit = rogueProgression.projectileLifetime();
        bullets.add(bullet);
    }
    private void updateBullets(float delta) {
        for (int i = bullets.size - 1; i >= 0; i--) {
            Bullet bullet = bullets.get(i);
            bullet.position.mulAdd(bullet.velocity, delta);
            bullet.life += delta;
            if (staticWeaponsTrainingTarget != null && tutorial.canDamageTrainingTarget() && bullet.position.dst2(staticWeaponsTrainingTarget.position)
                    <= (staticWeaponsTrainingTarget.radius + 6f) * (staticWeaponsTrainingTarget.radius + 6f)) {
                if (staticWeaponsTrainingTarget.damage(bullet.damage)) {
                    rogueProgression.dropFirstEnemyRewards(staticWeaponsTrainingTarget.position.x, staticWeaponsTrainingTarget.position.y);
                    staticWeaponsTrainingTarget = null;
                    tutorial.reportTargetDestroyed();
                }
                bullets.removeIndex(i);
                continue;
            }
            boolean hitEnemy = false;
            for (int enemyIndex = enemies.size - 1; enemyIndex >= 0; enemyIndex--) {
                TutorialEnemy enemy = enemies.get(enemyIndex);
                float collisionRadius = enemy.radius + 6f;
                if (bullet.position.dst2(enemy.position) > collisionRadius * collisionRadius) continue;
                if (enemy.type == TutorialEnemy.Type.SHOOTER && !trainingShooterDamageUnlocked) {
                    bullets.removeIndex(i);
                    hitEnemy = true;
                    break;
                }
                if (enemy.type == TutorialEnemy.Type.ABILITY_TRAINING && !tutorial.isAbilityResolving()) {
                    bullets.removeIndex(i);
                    hitEnemy = true;
                    break;
                }
                if (enemy.damage(bullet.damage)) {
                    if (enemy.type == TutorialEnemy.Type.CHASER) {
                        if (tutorial.isChaserTrainingActive())
                            rogueProgression.dropProgressionChaserRewards(enemy.position.x, enemy.position.y);
                        game.getAudio().playChickenScoutDeath();
                        enemies.removeIndex(enemyIndex);
                        if (tutorial.isUpgradeTestActive()) tutorial.reportUpgradeTestEnemyDestroyed();
                        else tutorial.reportChaserDestroyed();
                    } else if (enemy.type == TutorialEnemy.Type.SHOOTER) {
                        heartPickupDropPosition.set(enemy.position);
                        game.getAudio().playChickenGunnerDeath();
                        enemies.removeIndex(enemyIndex);
                        tutorial.reportShooterDestroyed();
                    } else {
                        game.getAudio().playChickenScoutDeath();
                        enemies.removeIndex(enemyIndex);
                        tutorial.reportAbilityEnemyDestroyed();
                    }
                }
                bullets.removeIndex(i);
                hitEnemy = true;
                break;
            }
            if (hitEnemy) continue;
            if (bullet.life > bullet.lifeLimit || RoguelikeWorld.isOutsideArena(bullet.position, 250f)) bullets.removeIndex(i);
        }
    }
    private void updateEnemies(float delta) {
        for (TutorialEnemy enemy : enemies) {
            boolean shouldFire = enemy.update(playerPosition, delta, isInsideWorldCameraView(enemy.position.x, enemy.position.y, enemy.radius));
            clampToArena(enemy.position, enemy.radius);
            if (shouldFire && (enemy.type != TutorialEnemy.Type.SHOOTER || healthTutorialShooterFiringEnabled)) spawnEnemyProjectile(enemy);
        }
    }
    /** Applies radial damage fronts only to the dedicated Ability Training enemy role. */
    private void updateRadialBarrage(float delta) {
        for (TutorialEnemy enemy : radialBarrage.update(delta, enemies)) {
            if (enemies.removeValue(enemy, true)) {
                game.getAudio().playChickenScoutDeath();
                tutorial.reportAbilityEnemyDestroyed();
            }
        }
    }
    /** @return true when collection changes the tutorial into its frozen narration phase. */
    private boolean updateHeartPickup(float delta) {
        // Collision is deliberately disabled throughout EXPLAIN_ITEM_DROP so the player cannot skip its narration.
        if (heartPickup == null || !tutorial.isHeartPickupTrainingActive()) return false;
        heartPickup.update(delta);
        float collisionRadius = PLAYER_RADIUS + HeartPickup.RADIUS;
        if (playerPosition.dst2(heartPickup.position) > collisionRadius * collisionRadius) return false;
        heartPickup = null;
        progress.setLives(MathUtils.clamp(progress.getLives() + 1, 0, 3));
        tutorial.reportHeartPickupCollected();
        return true;
    }
    private void updateEnemyProjectiles(float delta) {
        for (int i = enemyProjectiles.size - 1; i >= 0; i--) {
            EnemyProjectile projectile = enemyProjectiles.get(i);
            projectile.position.mulAdd(projectile.velocity, delta);
            projectile.life += delta;
            float collisionRadius = PLAYER_RADIUS + projectile.radius;
            if (projectile.position.dst2(playerPosition) <= collisionRadius * collisionRadius) {
                enemyProjectiles.removeIndex(i);
                damagePlayer(1);
                continue;
            }
            if (projectile.life > ENEMY_PROJECTILE_LIFETIME || RoguelikeWorld.isOutsideArena(projectile.position, 250f)) enemyProjectiles.removeIndex(i);
        }
    }
    /** Single reusable player-damage gateway for projectiles and future enemy attacks. */
    private void damagePlayer(int amount) {
        if (invulnerabilityTimer > 0f || !tutorial.isShooterTrainingActive()) return;
        progress.setLives(progress.getLives() - Math.max(0, amount));
        if (progress.getLives() <= 0) { tutorial.failTraining(); return; }
        if (tutorial.reportPlayerDamaged()) {
            // The later health-tutorial Shooter has achieved its teaching goal. It must not fire during either explanation or afterward.
            healthTutorialShooterFiringEnabled = false;
            pendingTutorialInvulnerability = true;
        }
        else { invulnerabilityTimer = PLAYER_INVULNERABILITY_DURATION; blinkElapsed = 0f; }
    }
    private void spawnEnemyProjectile(TutorialEnemy shooter) {
        Vector2 direction = new Vector2(playerPosition).sub(shooter.position).nor();
        EnemyProjectile projectile = new EnemyProjectile(ENEMY_PROJECTILE_RADIUS);
        projectile.position.set(shooter.position).mulAdd(direction, shooter.radius + projectile.radius + 3f);
        projectile.velocity.set(direction).scl(ENEMY_PROJECTILE_SPEED);
        enemyProjectiles.add(projectile);
    }
    private void updateCamera(float delta) {
        RoguelikeWorld.followCamera(worldCamera, playerPosition.x, playerPosition.y,
            settings.isCameraLockEnabled(), delta);
        worldCamera.update();
    }
    /** Uses the actual battle camera extents (including zoom), not a player-distance approximation. */
    private boolean isInsideWorldCameraView(float x, float y, float radius) {
        float halfWidth = worldCamera.viewportWidth * worldCamera.zoom * .5f;
        float halfHeight = worldCamera.viewportHeight * worldCamera.zoom * .5f;
        float margin = radius;
        return x + radius >= worldCamera.position.x - halfWidth - margin
            && x - radius <= worldCamera.position.x + halfWidth + margin
            && y + radius >= worldCamera.position.y - halfHeight - margin
            && y - radius <= worldCamera.position.y + halfHeight + margin;
    }
    /** Matches the Roguelike battle screen's guard against aiming through letterbox bars. */
    private boolean insideWorldViewport(int screenX, int screenY) {
        int bottom = Gdx.graphics.getHeight() - screenY;
        return screenX >= worldViewport.getScreenX() && screenX < worldViewport.getScreenX() + worldViewport.getScreenWidth()
            && bottom >= worldViewport.getScreenY() && bottom < worldViewport.getScreenY() + worldViewport.getScreenHeight();
    }
    private boolean canAcceptGameplayInput() {
        if (!waitingForGameplayKeyRelease) return true;
        if (Gdx.input.isKeyPressed(settings.getKeyBinding(GameSettings.KeyBinding.MOVE_UP)) || Gdx.input.isKeyPressed(settings.getKeyBinding(GameSettings.KeyBinding.MOVE_DOWN)) || Gdx.input.isKeyPressed(settings.getKeyBinding(GameSettings.KeyBinding.MOVE_LEFT)) || Gdx.input.isKeyPressed(settings.getKeyBinding(GameSettings.KeyBinding.MOVE_RIGHT)) || Gdx.input.isKeyPressed(settings.getKeyBinding(GameSettings.KeyBinding.SHOOT)) || Gdx.input.isKeyPressed(settings.getKeyBinding(GameSettings.KeyBinding.ABILITY))) return false;
        waitingForGameplayKeyRelease = false;
        return true;
    }
    private void aimAtScreen(int screenX, int screenY) {
        mouseWorld.set(screenX, screenY, 0f);
        worldViewport.unproject(mouseWorld);
        facingRadians = RoguelikeWorld.aimAngle(playerPosition.x, playerPosition.y, mouseWorld.x, mouseWorld.y);
    }
    private void spawnStaticWeaponsTrainingTarget() {
        staticWeaponsTrainingTarget = new DamageableTarget(38f, 5);
        Vector2 direction = new Vector2(MathUtils.cos(facingRadians), MathUtils.sin(facingRadians));
        staticWeaponsTrainingTarget.position.set(playerPosition).mulAdd(direction, 470f);
        RoguelikeWorld.clampInsideArena(staticWeaponsTrainingTarget.position, staticWeaponsTrainingTarget.radius + 35f);
    }
    private void spawnChasers() {
        enemies.clear();
        for (int i = 0; i < TrainingRogueProgression.REQUIRED_PROGRESSION_CHASERS; i++) {
            TutorialEnemy enemy = new TutorialEnemy(TutorialEnemy.Type.CHASER, CHASER_RADIUS, CHASER_HEALTH, CHASER_SPEED, 0f);
            float angle = facingRadians + (120f + i * 75f) * MathUtils.degreesToRadians;
            enemy.position.set(playerPosition).mulAdd(new Vector2(MathUtils.cos(angle), MathUtils.sin(angle)), 640f + i * 75f);
            clampToArena(enemy.position, enemy.radius);
            enemies.add(enemy);
        }
    }
    private void spawnUpgradeTestWave() {
        enemies.clear();
        enemyProjectiles.clear();
        for (int i = 0; i < TutorialController.UPGRADE_TEST_ENEMY_COUNT; i++) {
            TutorialEnemy enemy = new TutorialEnemy(TutorialEnemy.Type.CHASER, CHASER_RADIUS, 4, CHASER_SPEED, 0f);
            float angle = facingRadians + (145f + i * 70f) * MathUtils.degreesToRadians;
            enemy.position.set(playerPosition).mulAdd(new Vector2(MathUtils.cos(angle), MathUtils.sin(angle)), 560f + i * 90f);
            clampToArena(enemy.position, enemy.radius);
            enemies.add(enemy);
        }
    }
    private void spawnShooter() {
        enemies.clear();
        enemyProjectiles.clear();
        TutorialEnemy shooter = new TutorialEnemy(TutorialEnemy.Type.SHOOTER, SHOOTER_RADIUS, SHOOTER_HEALTH, SHOOTER_SPEED, SHOOTER_FIRE_INTERVAL);
        float angle = facingRadians + MathUtils.PI;
        shooter.position.set(playerPosition).mulAdd(new Vector2(MathUtils.cos(angle), MathUtils.sin(angle)), 820f);
        clampToArena(shooter.position, shooter.radius);
        shooter.beginFiringImmediately();
        healthTutorialShooterFiringEnabled = true;
        enemies.add(shooter);
    }
    private void spawnHeartPickup(float x, float y) {
        heartPickup = new HeartPickup(x, y);
    }
    private void spawnAbilityTrainingWave(boolean debugReadyFormation) {
        enemies.clear();
        enemyProjectiles.clear();
        // A camera-offset-aware circular radius keeps every spawn beyond the visible view, including Camera Lock OFF.
        float spawnRadius = debugReadyFormation ? 430f
                : ABILITY_WAVE_VIEW_HALF_DIAGONAL + playerPosition.dst(worldCamera.position.x, worldCamera.position.y) + ABILITY_WAVE_OFFSCREEN_MARGIN;
        for (int i = 0; i < TutorialController.ABILITY_WAVE_ENEMY_COUNT; i++) {
            float angle = facingRadians + MathUtils.PI2 * i / TutorialController.ABILITY_WAVE_ENEMY_COUNT;
            float variation = (i % 5 - 2) * (ABILITY_WAVE_RADIUS_VARIATION / 4f);
            TutorialEnemy enemy = new TutorialEnemy(TutorialEnemy.Type.ABILITY_TRAINING, ABILITY_ENEMY_RADIUS, 1,
                    ABILITY_ENEMY_SPEED, 0f);
            enemy.position.set(playerPosition).mulAdd(new Vector2(MathUtils.cos(angle), MathUtils.sin(angle)), spawnRadius + variation);
            clampToArena(enemy.position, enemy.radius);
            if (!debugReadyFormation) enemy.beginFadeIn(ABILITY_WAVE_FADE_IN);
            enemies.add(enemy);
        }
    }
    private void clampPlayerToArena() {
        clampToArena(playerPosition, PLAYER_RADIUS);
    }
    private void clampToArena(Vector2 position, float radius) {
        RoguelikeWorld.clampInsideArena(position, radius);
    }
    private void renderWorld() {
        ScreenUtils.clear(.003f, .01f, .035f, 1f);
        worldViewport.apply();
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shipBatch.setProjectionMatrix(worldCamera.combined);
        shipBatch.begin();
        trainingArt.background(shipBatch, worldCamera, visualElapsed);
        shipBatch.end();
        shapes.setProjectionMatrix(worldCamera.combined);
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        RoguelikeWorld.drawForeground(shapes);
        shapes.end();
        pickupArt.drawProceduralPass(shapes, rogueProgression.pickups());
        shipBatch.setProjectionMatrix(worldCamera.combined);
        shipBatch.begin();
        pickupArt.drawSpritePass(shipBatch, rogueProgression.pickups());
        drawTrainingTarget();
        drawEnemies();
        drawHeartPickup();
        drawPlayer();
        drawBullets();
        drawEnemyProjectiles();
        shipBatch.end();
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        drawTrainingTargetHealthBar();
        radialBarrage.draw(shapes);
        shapes.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);
    }
    /** Runs above the world but below the HUD so warning text remains readable. */
    private void renderDangerVignette() {
        if (!TrainingDangerVignette.isActiveFor(tutorial)) return;
        hudStage.getViewport().apply();
        shipBatch.setProjectionMatrix(hudStage.getCamera().combined);
        shipBatch.begin();
        dangerVignette.draw(shipBatch, visualElapsed);
        shipBatch.end();
    }
    private void drawPlayer() {
        // Global Damage Flash controls the optional blink; the shared hit animation still carries the feedback.
        boolean damaged = settings.isDamageFlashEnabled() && isPlayerBlinking();
        if (damaged && ((int)(blinkElapsed / PLAYER_BLINK_INTERVAL) % 2 == 1)) return;
        trainingArt.drawDefaultPlayer(shipBatch, playerPosition.x, playerPosition.y, visualElapsed, lastHorizontalMovement,
            normalWeaponVisualTimer > 0f, damaged, tutorial.getState() == TutorialController.State.FAILED,
            destroyAnimationTime, facingRadians);
    }
    private void drawTrainingTarget() {
        if (staticWeaponsTrainingTarget == null) return;
        float x = staticWeaponsTrainingTarget.position.x, y = staticWeaponsTrainingTarget.position.y;
        float towardPlayer = RoguelikeWorld.aimAngle(x, y, playerPosition.x, playerPosition.y);
        trainingArt.drawTutorialEnemy(shipBatch, RogueRun.Kind.TANK, x, y, staticWeaponsTrainingTarget.radius * 2.7f, towardPlayer, 1f);
    }
    private void drawTrainingTargetHealthBar() {
        if (staticWeaponsTrainingTarget == null) return;
        float x = staticWeaponsTrainingTarget.position.x, y = staticWeaponsTrainingTarget.position.y, radius = staticWeaponsTrainingTarget.radius;
        float barWidth = 82f, barY = y + radius + 19f;
        shapes.setColor(.015f, .04f, .09f, .95f); shapes.rect(x - barWidth / 2f, barY, barWidth, 7f);
        shapes.setColor(.20f, .94f, .82f, 1f); shapes.rect(x - barWidth / 2f + 1f, barY + 1f,
                (barWidth - 2f) * staticWeaponsTrainingTarget.getHealth() / staticWeaponsTrainingTarget.getMaxHealth(), 5f);
    }
    private void drawBullets() {
        for (Bullet bullet : bullets)
            projectileArt.drawFriendlyProjectile(shipBatch, bullet.position.x, bullet.position.y,
                bullet.velocity.x, bullet.velocity.y, visualElapsed);
    }
    private void drawEnemies() {
        for (TutorialEnemy enemy : enemies) {
            RogueRun.Kind artKind = enemy.type == TutorialEnemy.Type.SHOOTER ? RogueRun.Kind.SHOOTER : RogueRun.Kind.CHASER;
            float towardPlayer = RoguelikeWorld.aimAngle(enemy.position.x, enemy.position.y,
                playerPosition.x, playerPosition.y);
            trainingArt.drawTutorialEnemy(shipBatch, artKind, enemy.position.x, enemy.position.y, enemy.radius * 2.8f, towardPlayer, enemy.getVisualAlpha());
        }
    }
    /** Shared pickup art with the original item's gentle world-space bob/pulse. */
    private void drawHeartPickup() {
        if (heartPickup == null) return;
        float x = heartPickup.position.x;
        float y = heartPickup.getDisplayY();
        pickupArt.drawHeart(shipBatch, x, y, visualElapsed);
    }
    private void drawEnemyProjectiles() {
        for (EnemyProjectile projectile : enemyProjectiles)
            projectileArt.drawEnemyProjectile(shipBatch, projectile.position.x, projectile.position.y, visualElapsed,
                GameplayProjectileArt.ENEMY_PROJECTILE_DISPLAY_SCALE);
    }
    private boolean isPlayerBlinking() { return invulnerabilityTimer > 0f || tutorial.isInvulnerabilityExplanation(); }
    private void updateHud() {
        coinsLabel.setText("RUN COINS\n" + rogueProgression.runCoins());
        String abilityKey = Input.Keys.toString(settings.getKeyBinding(GameSettings.KeyBinding.ABILITY)).toUpperCase();
        abilityLabel.setText(abilityCooldown <= 0f ? "ABILITY [" + abilityKey + "]\nBARRAGE READY"
            : String.format(java.util.Locale.ROOT, "ABILITY [%s]\nBARRAGE COOLDOWN %.1fs", abilityKey, abilityCooldown));
        objectivePanel.setFrozen(paused || pauseTransitioning || returningToMenu);
        objectivePanel.updateObjective(tutorial);
        tutorialPresentation.setFrozen(paused || pauseTransitioning || returningToMenu);
        tutorialPresentation.sync(tutorial);
        if (tutorial.isXpExplanation()) tutorialPresentation.setProgressionHudFocus(18f, 55f, 1564f, 72f);
        else if (tutorial.isRunCoinExplanation()) tutorialPresentation.setProgressionHudFocus(1300f, 802f, 270f, 82f);
        if (tutorial.isAbilityExplanation() || tutorial.isAbilityCooldownExplanation()) {
            // Tight text-only focus: the wide decorative HUD panel is intentionally excluded.
            tutorialPresentation.setAbilityHudFocus(ABILITY_HUD_X, ABILITY_HUD_Y, ABILITY_HUD_WIDTH, ABILITY_HUD_HEIGHT);
        }
        if (staticWeaponsTrainingTarget != null && tutorial.isTargetExplanation()) {
            worldToHud(staticWeaponsTrainingTarget.position.x, staticWeaponsTrainingTarget.position.y, hudPointer);
            worldToHud(staticWeaponsTrainingTarget.position.x + staticWeaponsTrainingTarget.radius, staticWeaponsTrainingTarget.position.y, hudProjectedEdge);
            float projectedRadius = hudPointer.dst(hudProjectedEdge);
            float padding = 42f;
            float focusRadius = projectedRadius + padding;
            tutorialPresentation.setTargetFocus(hudPointer.x - focusRadius, hudPointer.y - focusRadius, focusRadius * 2f, focusRadius * 2f);
        }
        if (heartPickup != null && tutorial.isItemDropExplanation()) {
            float displayY = heartPickup.getDisplayY();
            worldToHud(heartPickup.position.x, displayY, hudPointer);
            worldToHud(heartPickup.position.x + HeartPickup.RADIUS, displayY, hudProjectedEdge);
            float focusRadius = hudPointer.dst(hudProjectedEdge) + 38f;
            tutorialPresentation.setPickupFocus(hudPointer.x - focusRadius, hudPointer.y - focusRadius, focusRadius * 2f, focusRadius * 2f);
        }
        if (tutorial.isInvulnerabilityExplanation()) {
            worldToHud(playerPosition.x, playerPosition.y, hudPointer);
            tutorialPresentation.setPlayerFocus(hudPointer.x - 82f, hudPointer.y - 82f, 164f, 164f);
        }
        movementOverlay.setFrozen(paused || pauseTransitioning || returningToMenu);
        movementOverlay.sync(settings, tutorial);
        if (tutorial.isMovementComplete() && !movementOverlay.isCompletionPlaying()) {
            movementOverlay.playCompletion(tutorial::completeMovement);
        }
        aimTargetOverlay.setFrozen(paused || pauseTransitioning || returningToMenu);
        aimTargetOverlay.sync(tutorial);
        if (aimTargetOverlay.hasActiveTarget()) {
            tutorialPresentation.setAimTargetCallout(aimTargetOverlay.getTargetX(), aimTargetOverlay.getTargetY());
        }
        abilityTutorialOverlay.setFrozen(paused || pauseTransitioning || returningToMenu);
        abilityTutorialOverlay.sync(settings, tutorial);
    }
    private void renderUpgradeOverlay() {
        if (!tutorial.isUpgradeSelectionActive()) return;
        hudPointer.set(Gdx.input.getX(), Gdx.input.getY());
        hudStage.screenToStageCoordinates(hudPointer);
        shapes.setProjectionMatrix(hudStage.getCamera().combined);
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        RogueUpgradeOverlay.drawShapes(shapes, rogueProgression.run(), hudPointer.x, hudPointer.y);
        shapes.end();
        shipBatch.setProjectionMatrix(hudStage.getCamera().combined);
        shipBatch.begin();
        RogueUpgradeOverlay.drawText(shipBatch, upgradeSmallFont, upgradeNormalFont, upgradeTitleFont, rogueProgression.run());
        shipBatch.end();
    }
    private Label label(String text, BitmapFont font, float x, float y, float width, int alignment) {
        Label label = new Label(text, new Label.LabelStyle(font, new Color(.55f, .91f, 1f, 1f)));
        label.setAlignment(alignment); label.setBounds(x, y, width, 70f); label.setTouchable(Touchable.disabled); return label;
    }
    /** Converts a world point through the active battle viewport into HUD-stage coordinates. */
    private Vector2 worldToHud(float worldX, float worldY, Vector2 destination) {
        mouseWorld.set(worldX, worldY, 0f);
        worldViewport.project(mouseWorld);
        // Camera/Viewport projection is bottom-origin; Stage input coordinates are top-origin.
        destination.set(mouseWorld.x, Gdx.graphics.getHeight() - mouseWorld.y);
        hudStage.screenToStageCoordinates(destination);
        return destination;
    }
    private Texture pixel() { Pixmap map = new Pixmap(1, 1, Pixmap.Format.RGBA8888); map.setColor(Color.WHITE); map.fill(); Texture texture = new Texture(map); map.dispose(); return texture; }
    private BitmapFont font(String path, int size) { com.badlogic.gdx.files.FileHandle file = Gdx.files.internal(path); if (!file.exists()) return new BitmapFont(); FreeTypeFontGenerator generator = new FreeTypeFontGenerator(file); try { FreeTypeFontParameter parameter = new FreeTypeFontParameter(); parameter.size = size; parameter.minFilter = Texture.TextureFilter.Linear; parameter.magFilter = Texture.TextureFilter.Linear; return generator.generateFont(parameter); } finally { generator.dispose(); } }
    @Override public void resize(int width, int height) { worldViewport.update(width, height, false); hudStage.getViewport().update(width, height, true); pauseStage.getViewport().update(width, height, true); }
    @Override public void pause() {
        if (!paused && !returningToMenu && !restarting && !trainingCompleteOverlay.isActive()) pauseBattle();
    }
    @Override public void resume() { }
    @Override public void hide() { if (Gdx.input.getInputProcessor() == input) Gdx.input.setInputProcessor(null); }
    @Override public void dispose() { hudStage.dispose(); pauseStage.dispose(); dangerVignette.dispose(); projectileArt.dispose(); pickupArt.dispose(); shapes.dispose(); shipBatch.dispose(); trainingArt.dispose(); pixel.dispose(); heartFull.dispose(); heartEmpty.dispose(); hudFont.dispose(); hudSmallFont.dispose(); upgradeSmallFont.dispose(); upgradeNormalFont.dispose(); upgradeTitleFont.dispose(); }
    private class HeartHud extends Actor {
        private static final float HEART_SIZE = 36f;
        private static final float HEART_GAP = 10f;
        HeartHud() { setBounds(30f, 826f, HEART_SIZE * 3f + HEART_GAP * 2f, HEART_SIZE); setTouchable(Touchable.disabled); }
        @Override public void draw(com.badlogic.gdx.graphics.g2d.Batch batch, float alpha) {
            int lives = MathUtils.clamp(progress.getLives(), 0, 3);
            batch.setColor(Color.WHITE);
            for (int i = 0; i < 3; i++) {
                Texture heart = i < lives ? heartFull : heartEmpty;
                batch.draw(heart, getX() + i * (HEART_SIZE + HEART_GAP), getY(), HEART_SIZE, HEART_SIZE);
            }
        }
    }
    private class ProgressionHud extends Actor {
        ProgressionHud() { setBounds(0f, 0f, WIDTH, HEIGHT); setTouchable(Touchable.disabled); }
        @Override public void draw(com.badlogic.gdx.graphics.g2d.Batch batch, float alpha) {
            float progressRatio = Math.min(1f, rogueProgression.xp() / (float)rogueProgression.xpNeeded());
            batch.setColor(.02f, .05f, .1f, .94f * alpha); batch.draw(pixel, 1305f, 92f, 270f, 76f);
            batch.setColor(.04f, .14f, .2f, alpha); batch.draw(pixel, 25f, 65f, 1550f, 10f);
            batch.setColor(.3f, 1f, .73f, alpha); batch.draw(pixel, 25f, 65f, 1550f * progressRatio, 10f);
            hudSmallFont.setColor(Color.WHITE);
            hudSmallFont.draw(batch, "LV " + rogueProgression.level() + "    " + rogueProgression.xp() + " / " + rogueProgression.xpNeeded() + " XP", 25f, 105f);
            batch.setColor(Color.WHITE);
        }
    }
    private class PausePanel extends Actor {
        @Override public void draw(com.badlogic.gdx.graphics.g2d.Batch batch, float alpha) {
            float x = getX(), y = getY(), width = getWidth(), height = getHeight();
            batch.setColor(.01f, .08f, .18f, .84f * alpha);
            batch.draw(pixel, x, y, width, height);
            batch.setColor(.1f, .82f, 1f, .86f * alpha);
            batch.draw(pixel, x, y, width, 2f); batch.draw(pixel, x, y + height - 2f, width, 2f);
            batch.draw(pixel, x, y, 2f, height); batch.draw(pixel, x + width - 2f, y, 2f, height);
            batch.setColor(.16f, .62f, 1f, .24f * alpha);
            batch.draw(pixel, x + 30f, y + height - 56f, width - 60f, 1f);
            batch.draw(pixel, x + 30f, y + 54f, width - 60f, 1f);
            batch.setColor(Color.WHITE);
        }
    }
    private class PauseButton extends Actor {
        private final String text;
        private final Runnable action;
        private final boolean enabled;
        private boolean hover, pressed;
        PauseButton(String text, Runnable action, boolean enabled) {
            this.text = text; this.action = action; this.enabled = enabled;
            setTouchable(enabled ? Touchable.enabled : Touchable.disabled);
            if (enabled) addListener(new ClickListener() {
                @Override public void enter(InputEvent event, float x, float y, int pointer, Actor fromActor) { hover = true; }
                @Override public void exit(InputEvent event, float x, float y, int pointer, Actor toActor) { hover = false; pressed = false; }
                @Override public boolean touchDown(InputEvent event, float x, float y, int pointer, int button) { boolean handled = super.touchDown(event, x, y, pointer, button); pressed = handled; return handled; }
                @Override public void touchUp(InputEvent event, float x, float y, int pointer, int button) { pressed = false; super.touchUp(event, x, y, pointer, button); }
                @Override public void clicked(InputEvent event, float x, float y) { action.run(); }
            });
        }
        @Override public void draw(com.badlogic.gdx.graphics.g2d.Batch batch, float alpha) {
            batch.setColor(.01f, pressed ? .05f : .11f, pressed ? .11f : .22f, .92f * alpha);
            batch.draw(pixel, getX(), getY(), getWidth(), getHeight());
            float brightness = enabled ? (hover ? 1f : .68f) : .26f;
            batch.setColor(.12f, .84f, 1f, brightness * alpha);
            batch.draw(pixel, getX(), getY(), getWidth(), 2f); batch.draw(pixel, getX(), getY() + getHeight() - 2f, getWidth(), 2f);
            hudSmallFont.setColor(enabled && hover ? Color.WHITE : new Color(.6f, .84f, 1f, enabled ? 1f : .38f));
            com.badlogic.gdx.graphics.g2d.GlyphLayout layout = new com.badlogic.gdx.graphics.g2d.GlyphLayout(hudSmallFont, text);
            hudSmallFont.draw(batch, text, getX(), getY() + (getHeight() + layout.height) / 2f, getWidth(), Align.center, false);
            batch.setColor(Color.WHITE);
        }
    }
    private static class Bullet { final Vector2 position = new Vector2(); final Vector2 velocity = new Vector2(); float life, lifeLimit; int damage; }
}
