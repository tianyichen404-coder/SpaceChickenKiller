package com.spacechickenkiller.game;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Screen;

/** Shared game entry point. Screens own their own UI resources. */
public class Main extends Game {
    private GameSettings settings;
    private PlayerProgress playerProgress;
    private GameAudio audio;
    private CampaignProgress campaign;
    /** Shared playable-character selection for Normal and Expedition; Training resolves DEFAULT locally. */
    private NormalCharacter selectedPlayableCharacter = NormalCharacter.DEFAULT;
    @Override
    public void create() {
        settings = new GameSettings();
        audio = new GameAudio(settings);
        playerProgress = new PlayerProgress();
        campaign = new CampaignProgress(com.badlogic.gdx.Gdx.app.getPreferences("space-chicken-killer-campaign"));
        selectedPlayableCharacter = campaign.pilot();
        settings.applyDisplaySettings();
        setScreen(new MenuHubScreen(this));
    }
    public GameSettings getSettings() { return settings; }
    public PlayerProgress getPlayerProgress() { return playerProgress; }
    CampaignProgress campaign() { return campaign; }
    GameAudio getAudio() { return audio; }
    public NormalCharacter getSelectedCharacter() { return selectedPlayableCharacter; }
    public void setSelectedCharacter(NormalCharacter character) {
        if (character == null) return;
        selectedPlayableCharacter = character;
        if (campaign != null) campaign.choose(character);
    }
    /** Disposes the previous screen after an instant navigation change. */
    @Override
    public void setScreen(Screen screen) {
        Screen previous = getScreen();
        super.setScreen(screen);
        if (previous != null && previous != screen) previous.dispose();
    }

    @Override
    public void dispose() {
        // Game.dispose() calls hide(). Stop music and detach input while resources are still alive.
        super.dispose();
        if (getScreen() != null) getScreen().dispose();
        if (audio != null) audio.dispose();
    }
}
