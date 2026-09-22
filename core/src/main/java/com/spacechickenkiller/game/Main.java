package com.spacechickenkiller.game;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Screen;

/** Shared game entry point. Screens own their own UI resources. */
public class Main extends Game {
    private GameSettings settings;
    private PlayerProgress playerProgress;
    @Override
    public void create() {
        settings = new GameSettings();
        playerProgress = new PlayerProgress();
        settings.applyDisplaySettings();
        setScreen(new MenuHubScreen(this));
    }
    public GameSettings getSettings() { return settings; }
    public PlayerProgress getPlayerProgress() { return playerProgress; }

    /** Disposes the previous screen after an instant navigation change. */
    @Override
    public void setScreen(Screen screen) {
        Screen previous = getScreen();
        super.setScreen(screen);
        if (previous != null && previous != screen) previous.dispose();
    }

    @Override
    public void dispose() {
        if (getScreen() != null) getScreen().dispose();
        super.dispose();
    }
}
