package com.spacechickenkiller.game;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.Preferences;

/** Persistent game-wide settings. UI pages only edit this state; future gameplay may read it directly. */
public class GameSettings {
    public static final int FPS_UNLIMITED = 0;
    /** Leave room for window chrome and the desktop taskbar on laptop displays. */
    public static int windowWidth(int width, int height) {
        int maxHeight = Math.max(1, height - 100);
        return Math.max(16, Math.min(1600, Math.min(width - 48, maxHeight * 16 / 9)) / 16 * 16);
    }
    private boolean restoreWindow() {
        com.badlogic.gdx.Graphics.DisplayMode mode = Gdx.graphics.getDisplayMode();
        int width = windowWidth(mode.width, mode.height);
        return Gdx.graphics.setWindowedMode(width, width * 9 / 16);
    }

    public enum KeyBinding { MOVE_UP, MOVE_DOWN, MOVE_LEFT, MOVE_RIGHT, SHOOT, ABILITY, PAUSE }
    public enum ScreenShake { OFF, LOW, HIGH }

    private final Preferences preferences = Gdx.app.getPreferences("space-chicken-killer-settings");
    private int masterVolume, musicVolume, sfxVolume, fpsLimit;
    private final int[] keyBindings = new int[KeyBinding.values().length];
    private ScreenShake screenShake;
    private boolean damageFlash, autoFire, damageNumbers, cameraLock, fullscreen;

    public GameSettings() { load(); }

    private void load() {
        masterVolume = preferences.getInteger("masterVolume", 100);
        musicVolume = preferences.getInteger("musicVolume", 80);
        sfxVolume = preferences.getInteger("sfxVolume", 100);
        keyBindings[KeyBinding.MOVE_UP.ordinal()] = preferences.getInteger("key.moveUp", Input.Keys.W);
        keyBindings[KeyBinding.MOVE_DOWN.ordinal()] = preferences.getInteger("key.moveDown", Input.Keys.S);
        keyBindings[KeyBinding.MOVE_LEFT.ordinal()] = preferences.getInteger("key.moveLeft", Input.Keys.A);
        keyBindings[KeyBinding.MOVE_RIGHT.ordinal()] = preferences.getInteger("key.moveRight", Input.Keys.D);
        keyBindings[KeyBinding.SHOOT.ordinal()] = preferences.getInteger("key.shoot", Input.Keys.SPACE);
        keyBindings[KeyBinding.ABILITY.ordinal()] = preferences.getInteger("key.ability", Input.Keys.SHIFT_LEFT);
        keyBindings[KeyBinding.PAUSE.ordinal()] = preferences.getInteger("key.pause", Input.Keys.ESCAPE);
        try { screenShake = ScreenShake.valueOf(preferences.getString("screenShake", ScreenShake.LOW.name())); }
        catch (IllegalArgumentException ignored) { screenShake = ScreenShake.LOW; }
        damageFlash = preferences.getBoolean("damageFlash", true);
        // The default only applies when no preference exists; an explicitly saved OFF remains OFF.
        autoFire = preferences.getBoolean("autoFire", true);
        damageNumbers = preferences.getBoolean("damageNumbers", true);
        cameraLock = preferences.getBoolean("cameraLock", true);
        fullscreen = preferences.getBoolean("fullscreen", false);
        fpsLimit = preferences.getInteger("fpsLimit", 120);
        if (fpsLimit != 60 && fpsLimit != 120 && fpsLimit != FPS_UNLIMITED) fpsLimit = 120;
    }

    public void applyDisplaySettings() { Gdx.graphics.setForegroundFPS(fpsLimit); if (fullscreen) setFullscreen(true); }
    public int getMasterVolume() { return masterVolume; } public int getMusicVolume() { return musicVolume; } public int getSfxVolume() { return sfxVolume; }
    public float getMasterVolumeNormalized() { return masterVolume / 100f; }
    public float getMusicVolumeNormalized() { return musicVolume / 100f; }
    public float getSfxVolumeNormalized() { return sfxVolume / 100f; }
    public void setMasterVolume(int value) { masterVolume = clamp(value); save(); }
    public void setMusicVolume(int value) { musicVolume = clamp(value); save(); }
    public void setSfxVolume(int value) { sfxVolume = clamp(value); save(); }
    public int getKeyBinding(KeyBinding binding) { return keyBindings[binding.ordinal()]; }
    public void setKeyBinding(KeyBinding binding, int key) { keyBindings[binding.ordinal()] = key; save(); }
    public ScreenShake getScreenShake() { return screenShake; }
    public void setScreenShake(ScreenShake value) { screenShake = value; save(); }
    public boolean isDamageFlashEnabled() { return damageFlash; } public void setDamageFlashEnabled(boolean value) { damageFlash = value; save(); }
    public boolean isAutoFireEnabled() { return autoFire; } public void setAutoFireEnabled(boolean value) { autoFire = value; save(); }
    public boolean isDamageNumbersEnabled() { return damageNumbers; } public void setDamageNumbersEnabled(boolean value) { damageNumbers = value; save(); }
    public boolean isCameraLockEnabled() { return cameraLock; } public void setCameraLockEnabled(boolean value) { cameraLock = value; save(); }
    public boolean isFullscreen() { return fullscreen; }
    public boolean setFullscreen(boolean value) {
        boolean applied = value ? Gdx.graphics.setFullscreenMode(Gdx.graphics.getDisplayMode()) : restoreWindow();
        if (applied) { fullscreen = value; save(); }
        return applied;
    }
    public int getFpsLimit() { return fpsLimit; }
    public void setFpsLimit(int value) { fpsLimit = value == 60 || value == 120 || value == FPS_UNLIMITED ? value : 120; Gdx.graphics.setForegroundFPS(fpsLimit); save(); }
    public void resetDefaults() {
        masterVolume = 100; musicVolume = 80; sfxVolume = 100;
        keyBindings[KeyBinding.MOVE_UP.ordinal()] = Input.Keys.W; keyBindings[KeyBinding.MOVE_DOWN.ordinal()] = Input.Keys.S;
        keyBindings[KeyBinding.MOVE_LEFT.ordinal()] = Input.Keys.A; keyBindings[KeyBinding.MOVE_RIGHT.ordinal()] = Input.Keys.D;
        keyBindings[KeyBinding.SHOOT.ordinal()] = Input.Keys.SPACE; keyBindings[KeyBinding.ABILITY.ordinal()] = Input.Keys.SHIFT_LEFT; keyBindings[KeyBinding.PAUSE.ordinal()] = Input.Keys.ESCAPE;
        screenShake = ScreenShake.LOW; damageFlash = true; autoFire = true; damageNumbers = true; cameraLock = true; fpsLimit = 120;
        Gdx.graphics.setForegroundFPS(fpsLimit); if (fullscreen) restoreWindow(); fullscreen = false; save();
    }
    private int clamp(int value) { return Math.max(0, Math.min(100, value)); }
    private void save() {
        preferences.putInteger("masterVolume", masterVolume).putInteger("musicVolume", musicVolume).putInteger("sfxVolume", sfxVolume)
            .putInteger("key.moveUp", keyBindings[KeyBinding.MOVE_UP.ordinal()]).putInteger("key.moveDown", keyBindings[KeyBinding.MOVE_DOWN.ordinal()])
            .putInteger("key.moveLeft", keyBindings[KeyBinding.MOVE_LEFT.ordinal()]).putInteger("key.moveRight", keyBindings[KeyBinding.MOVE_RIGHT.ordinal()])
            .putInteger("key.shoot", keyBindings[KeyBinding.SHOOT.ordinal()]).putInteger("key.ability", keyBindings[KeyBinding.ABILITY.ordinal()])
            .putInteger("key.pause", keyBindings[KeyBinding.PAUSE.ordinal()]).putString("screenShake", screenShake.name())
            .putBoolean("damageFlash", damageFlash).putBoolean("autoFire", autoFire).putBoolean("damageNumbers", damageNumbers).putBoolean("cameraLock", cameraLock)
            .putBoolean("fullscreen", fullscreen).putInteger("fpsLimit", fpsLimit).flush();
    }
}
