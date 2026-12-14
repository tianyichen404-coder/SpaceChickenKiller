package com.spacechickenkiller.game;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.FitViewport;

/** One persistent menu surface; future slides move pages inside this screen. */
public class MenuHubScreen implements Screen {
    public static final float WIDTH = 1600f, HEIGHT = 900f;
    private static final float TRANSITION_DURATION = .45f;
    private static final float SUBMENU_ENTRANCE_DURATION = .40f;
    private final Stage stage = new Stage(new FitViewport(WIDTH, HEIGHT));
    private final Group pageLayer = new Group();
    private final Group logoLayer = new Group();
    private final Group cornerHudLayer = new Group();
    private final MainMenuAmbientLayer ambientLayer;
    private final MainMenuCharacterFlyby characterFlyby;
    private final Image fadeOverlay;
    private final Main game;
    private final Texture background;
    private final Texture pixel;
    private final BitmapFont pageTitleFont;
    private final BitmapFont pageButtonFont;
    private final BitmapFont hudLargeFont;
    private final BitmapFont hudMediumFont;
    private final BitmapFont hudSmallFont;
    private final BitmapFont hudVersionFont;
    private Texture logo;
    private final Texture backNormal, backHover, backPressed;
    private final MainMenuPage mainPage;
    private final LevelSelectPage levelSelectPage;
    private final GameModePage gameModePage;
    private final CharacterSelectPage characterPage;
    private final EncyclopediaPage encyclopediaPage;
    private final SettingsPage settingsPage;
    private final GameSettings settings;
    private Group currentPage;
    private boolean transitioning;

    public MenuHubScreen(Main game) {
        this.game = game;
        settings = game.getSettings();
        pixel = pixel();
        background = loadBackground();
        Image image = new Image(background); image.setFillParent(true); image.setTouchable(Touchable.disabled); stage.addActor(image);
        ambientLayer = new MainMenuAmbientLayer(pixel); stage.addActor(ambientLayer);
        characterFlyby = new MainMenuCharacterFlyby(); stage.addActor(characterFlyby);
        // Keep the menu surface visually unified. SettingsContent owns its smaller
        // option/control fonts separately so dense settings rows remain unchanged.
        pageTitleFont = GameFonts.system(42); pageButtonFont = GameFonts.system(24);
        hudLargeFont = GameFonts.system(24); hudMediumFont = GameFonts.system(22); hudSmallFont = GameFonts.system(18); hudVersionFont = GameFonts.system(28);
        buildFixedLayers();
        logoLayer.setSize(WIDTH, HEIGHT); cornerHudLayer.setSize(WIDTH, HEIGHT); pageLayer.setSize(WIDTH, HEIGHT);
        logoLayer.setTouchable(Touchable.disabled); cornerHudLayer.setTouchable(Touchable.disabled); pageLayer.setTouchable(Touchable.childrenOnly);
        stage.addActor(logoLayer); stage.addActor(pageLayer); stage.addActor(cornerHudLayer);
        fadeOverlay = new Image(pixel);
        fadeOverlay.setFillParent(true);
        fadeOverlay.setColor(0f, 0f, 0f, 0f);
        fadeOverlay.setVisible(false);
        fadeOverlay.setTouchable(Touchable.disabled);
        stage.addActor(fadeOverlay);
        stage.addListener(new InputListener() { @Override public boolean keyDown(InputEvent event, int keycode) {
            if (transitioning) return true;
            if (currentPage == levelSelectPage && levelSelectPage.handle(keycode)) return true;
            if (currentPage == settingsPage && settingsPage.handleKeyDown(keycode)) return true;
            if (keycode == Input.Keys.ESCAPE && currentPage != mainPage) { showMainMenu(); return true; }
            return false;
        } });
        backNormal = texture("ui/buttons/back_normal.png"); backHover = texture("ui/buttons/back_hover.png"); backPressed = texture("ui/buttons/back_pressed.png");
        mainPage = new MainMenuPage(this); levelSelectPage = new LevelSelectPage(this); gameModePage = new GameModePage(this);
        characterPage = new CharacterSelectPage(this); encyclopediaPage = new EncyclopediaPage(this); settingsPage = new SettingsPage(this);
        pageLayer.addActor(mainPage); pageLayer.addActor(levelSelectPage); pageLayer.addActor(gameModePage); pageLayer.addActor(characterPage); pageLayer.addActor(encyclopediaPage); pageLayer.addActor(settingsPage);
        initializePages();
        UiClickSound.attach(stage, game.getAudio());
    }
    private void initializePages() {
        mainPage.setPosition(0f, 0f);
        mainPage.setVisible(true);
        mainPage.setTouchable(Touchable.childrenOnly);
        for (Group page : new Group[] {levelSelectPage, gameModePage, characterPage, encyclopediaPage, settingsPage}) {
            page.setPosition(WIDTH, 0f);
            page.setVisible(false);
            page.setTouchable(Touchable.disabled);
        }
        cornerHudLayer.getColor().a = 1f;
        cornerHudLayer.setVisible(true);
        currentPage = mainPage;
    }
    public void showMainMenu() {
        if (transitioning || currentPage == mainPage) return;
        if (currentPage == settingsPage) settingsPage.cancelRebinding();
        transitionBack();
    }
    /** Normal progression starts at Level Select. Training is selected from GAME MODE. */
    public void showStartGame() { showLevelSelect(); }
    public void launchBattle(final boolean rogue) { launchBattle(rogue, null); }
    void launchBattle(final boolean rogue, final DailyFlight daily) {
        if (transitioning) return;
        transitioning = true;
        currentPage.setTouchable(Touchable.disabled);
        fadeOverlay.clearActions();
        fadeOverlay.getColor().a = 0f;
        fadeOverlay.setVisible(true);
        fadeOverlay.addAction(Actions.sequence(
            Actions.fadeIn(.7f, Interpolation.fade),
            Actions.run(() -> Gdx.app.postRunnable(() ->
                game.setScreen(rogue ? new RogueBattleScreen(game, daily) : new TutorialBattleScreen(game))))
        ));
    }
    public void showLevelSelect() { showSubmenu(levelSelectPage); }
    /** A separate entry point for Normal's authored level flow. */
    public void launchNormalLevel() { launchNormalLevel(1, false); }
    CampaignProgress campaign() { return game.campaign(); }
    void playClick() { game.getAudio().playUiClick(); }
    void launchNormalLevel(int sector, boolean duel) {
        if (transitioning || !campaign().unlocked(sector) || (duel && sector > campaign().cleared())) return;
        transitioning = true;
        currentPage.setTouchable(Touchable.disabled);
        fadeOverlay.clearActions(); fadeOverlay.getColor().a = 0f; fadeOverlay.setVisible(true);
        fadeOverlay.addAction(Actions.sequence(Actions.fadeIn(.7f, Interpolation.fade),
            Actions.run(() -> Gdx.app.postRunnable(() -> game.setScreen(new NormalLevelScreen(game, Campaign.level(sector), duel))))));
    }
    /** Return from Normal directly to Level Select without exposing nonexistent future levels. */
    public static MenuHubScreen atLevelSelect(Main game) {
        MenuHubScreen hub = new MenuHubScreen(game);
        hub.mainPage.setVisible(false); hub.mainPage.setTouchable(Touchable.disabled);
        hub.levelSelectPage.setPosition(0, 0); hub.levelSelectPage.setVisible(true);
        hub.levelSelectPage.setTouchable(Touchable.childrenOnly);
        hub.cornerHudLayer.setVisible(false); hub.ambientLayer.setVisible(false); hub.characterFlyby.setVisible(false); hub.currentPage = hub.levelSelectPage;
        return hub;
    }
    public void showGameMode() { gameModePage.refresh(); showSubmenu(gameModePage); }
    public void showCharacterSelect() { showSubmenu(characterPage); }
    public void showEncyclopedia() { encyclopediaPage.refreshForCurrentCharacter(); showSubmenu(encyclopediaPage); }
    public void showSettings() { showSubmenu(settingsPage); }

    private void showSubmenu(Group incomingPage) {
        if (transitioning || currentPage != mainPage) return;
        transitioning = true;
        prepareForTransition(mainPage, incomingPage, WIDTH);
        cornerHudLayer.clearActions();
        cornerHudLayer.setVisible(true);
        cornerHudLayer.addAction(Actions.sequence(Actions.fadeOut(TRANSITION_DURATION), Actions.visible(false)));
        ambientLayer.clearActions();
        ambientLayer.addAction(Actions.sequence(Actions.fadeOut(TRANSITION_DURATION), Actions.visible(false)));
        characterFlyby.playPageExit();
        mainPage.playExitAnimation(() -> beginSubmenuEntrance(incomingPage));
    }

    /** The submenu waits until the final EXIT button has cleared the left edge. */
    private void beginSubmenuEntrance(Group incomingPage) {
        mainPage.setVisible(false);
        mainPage.setPosition(-WIDTH, 0f);
        mainPage.resetButtonPositions();
        characterFlyby.setVisible(false);
        incomingPage.addAction(Actions.sequence(
            Actions.moveTo(0f, 0f, SUBMENU_ENTRANCE_DURATION, Interpolation.pow3Out),
            Actions.run(() -> finishForward(incomingPage))));
    }

    private void transitionBack() {
        Group outgoingPage = currentPage;
        transitioning = true;
        prepareForTransition(outgoingPage, mainPage, -WIDTH);
        mainPage.resetButtonPositions();
        cornerHudLayer.clearActions();
        cornerHudLayer.getColor().a = 0f;
        cornerHudLayer.setVisible(true);
        cornerHudLayer.addAction(Actions.fadeIn(TRANSITION_DURATION));
        ambientLayer.clearActions();
        ambientLayer.getColor().a = 0f;
        ambientLayer.setVisible(true);
        ambientLayer.addAction(Actions.fadeIn(TRANSITION_DURATION));
        characterFlyby.restoreToMainMenu();
        outgoingPage.addAction(Actions.moveTo(WIDTH, 0f, TRANSITION_DURATION, Interpolation.pow3Out));
        mainPage.addAction(Actions.sequence(
            Actions.moveTo(0f, 0f, TRANSITION_DURATION, Interpolation.pow3Out),
            Actions.run(() -> finishBack(outgoingPage))));
    }

    private void prepareForTransition(Group outgoingPage, Group incomingPage, float incomingX) {
        outgoingPage.clearActions();
        incomingPage.clearActions();
        outgoingPage.setVisible(true);
        outgoingPage.setTouchable(Touchable.disabled);
        incomingPage.setPosition(incomingX, 0f);
        incomingPage.setVisible(true);
        incomingPage.setTouchable(Touchable.disabled);
    }

    private void finishForward(Group incomingPage) {
        mainPage.setPosition(-WIDTH, 0f);
        mainPage.setVisible(false);
        currentPage = incomingPage;
        incomingPage.setTouchable(Touchable.childrenOnly);
        transitioning = false;
    }

    private void finishBack(Group outgoingPage) {
        outgoingPage.setPosition(WIDTH, 0f);
        outgoingPage.setVisible(false);
        currentPage = mainPage;
        mainPage.setTouchable(Touchable.childrenOnly);
        transitioning = false;
    }
    public Texture pixelTexture() { return pixel; }
    public GameSettings settings() { return settings; }
    public NormalCharacter selectedCharacter() { return game.getSelectedCharacter(); }
    public void selectCharacter(NormalCharacter character) { game.setSelectedCharacter(character); }
    /** Compatibility aliases keep existing Normal-select UI callers source-compatible. */
    public NormalCharacter selectedNormalCharacter() { return selectedCharacter(); }
    public void selectNormalCharacter(NormalCharacter character) { selectCharacter(character); }
    public BitmapFont pageTitleFont() { return pageTitleFont; }
    public BitmapFont pageButtonFont() { return pageButtonFont; }
    public BitmapFont hudSmallFont() { return hudSmallFont; }
    public Texture backNormal() { return backNormal; } public Texture backHover() { return backHover; } public Texture backPressed() { return backPressed; }
    @Override public void show() {
        Gdx.input.setInputProcessor(stage);
        game.getAudio().startMenuMusic();
        if (!fadeOverlay.isVisible()) {
            fadeOverlay.clearActions();
            fadeOverlay.setVisible(true);
            fadeOverlay.getColor().a = 1f;
            fadeOverlay.addAction(Actions.sequence(Actions.fadeOut(.7f, Interpolation.fade), Actions.visible(false)));
        }
    }
    @Override public void render(float delta) { game.getAudio().updateMenuMusicVolume(); ScreenUtils.clear(0.005f, 0.015f, 0.05f, 1f); stage.act(delta); stage.draw(); }
    @Override public void resize(int w, int h) { stage.getViewport().update(w,h,true); }
    @Override public void pause() { game.getAudio().pauseMenuMusic(); }
    @Override public void resume() { game.getAudio().startMenuMusic(); }
    @Override public void hide() { game.getAudio().stopMenuMusic(); if (Gdx.input.getInputProcessor() == stage) Gdx.input.setInputProcessor(null); }
    @Override public void dispose() { stage.dispose(); characterFlyby.dispose(); background.dispose(); pixel.dispose(); if(logo!=null)logo.dispose(); pageTitleFont.dispose(); pageButtonFont.dispose(); hudLargeFont.dispose(); hudMediumFont.dispose(); hudSmallFont.dispose(); hudVersionFont.dispose(); dispose(backNormal); dispose(backHover); dispose(backPressed); levelSelectPage.disposePage(); mainPage.disposePage(); characterPage.disposePage(); encyclopediaPage.disposePage(); settingsPage.disposePage(); }
    private void dispose(Texture t) { if(t != null) t.dispose(); }
    private Texture texture(String path) { FileHandle f=Gdx.files.internal(path); return f.exists()?new Texture(f):null; }
    private Texture pixel() { Pixmap p=new Pixmap(1,1,Pixmap.Format.RGBA8888); p.setColor(Color.WHITE); p.fill(); Texture t=new Texture(p); p.dispose(); t.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest); return t; }
    private Texture loadBackground() { FileHandle f=Gdx.files.internal("ui/main_menu_background.png"); if(f.exists()) return new Texture(f); Pixmap p=new Pixmap((int)WIDTH,(int)HEIGHT,Pixmap.Format.RGBA8888); p.setColor(0.005f,0.02f,0.08f,1); p.fill(); Texture t=new Texture(p); p.dispose(); return t; }
    private void buildFixedLayers() {
        FileHandle f=Gdx.files.internal("ui/logo.png"); if(f.exists()){ logo=new Texture(f); Image i=new Image(logo); i.setBounds(460,645,680,210); i.setTouchable(Touchable.disabled); logoLayer.addActor(i); }
        addHud("GALACTIC DEFENSE COMMAND  ///",40,852,hudLargeFont); addHud("FIGHT.\nSURVIVE.\nNO MORE CHICKENS.",56,790,hudSmallFont); addHud("HUMANITY COUNTS\nON YOU",1334,820,hudMediumFont); addHud("GOOD PILOTS  //  MAKE A BRIGHTER GALAXY",52,55,hudSmallFont); addRightHud("v0.6.0  /  PLAYTEST",1560,34,hudVersionFont);
    }
    private void addHud(String text,float x,float y,BitmapFont font){ Label q=new Label(text,new Label.LabelStyle(font,new Color(.38f,.74f,1f,.9f)));q.setPosition(x,y);q.setTouchable(Touchable.disabled);cornerHudLayer.addActor(q); }
    private void addRightHud(String text,float right,float y,BitmapFont font){ Label q=new Label(text,new Label.LabelStyle(font,new Color(.38f,.74f,1f,.9f)));q.pack();q.setPosition(right-q.getWidth(),y);q.setTouchable(Touchable.disabled);cornerHudLayer.addActor(q); }
}
