package com.spacechickenkiller.game;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.utils.Disposable;

/** Gameplay SFX service; every playback observes the current Settings volumes. */
final class GameAudio implements Disposable {
    static final String MISSILE_LAUNCH_PATH = "audio/sfx/crimson_missile_launch.wav";
    static final String PIXEL_SHOOT_PATH = "audio/sfx/pixel_shoot.wav";
    static final String UI_CLICK_PATH = "audio/sfx/ui_click.wav";
    static final String UI_HOVER_PATH = "audio/sfx/ui_hover.wav";
    static final String CHICKEN_SCOUT_DEATH_PATH = "audio/sfx/chicken-scout.wav";
    static final String CHICKEN_GUNNER_DEATH_PATH = "audio/sfx/chicken-gunner.wav";
    static final String CHICKEN_TANK_DEATH_PATH = "audio/sfx/chicken-tank.wav";
    static final String PLAYER_SHIP_EXPLOSION_PATH = "audio/sfx/player_ship_explosion.wav";
    static final String XP_PICKUP_PATH = "audio/sfx/xp_pickup.wav";
    static final String EMP_PICKUP_PATH = "audio/sfx/emp_pickup.wav";
    static final String BOSS_WARNING_PATH = "audio/sfx/boss_warning.wav";
    static final String MENU_MUSIC_PATH = "audio/music/space_chicken_killer_loop.wav";
    static final String NORMAL_LEVEL_MUSIC_PATH = "audio/music/normal_level/normal_level_loop.wav";
    static final String NORMAL_BOSS_MUSIC_PATH = "audio/music/normal_boss/normal_boss_loop.wav";
    static final String ROGUELIKE_PRE_BOSS_MUSIC_PATH = "audio/music/roguelike_pre_boss/roguelike_pre_boss_loop.wav";
    static final String ROGUELIKE_BOSS_MUSIC_PATH = "audio/music/roguelike_boss/roguelike_boss_loop.wav";
    private static final float MISSILE_GAIN = .68f;
    private static final float PIXEL_SHOOT_GAIN = .58f;
    private static final float UI_CLICK_GAIN = .78f;
    private static final float UI_HOVER_GAIN = .58f;
    private static final float CHICKEN_SCOUT_DEATH_GAIN = .72f;
    private static final float CHICKEN_GUNNER_DEATH_GAIN = .72f;
    private static final float CHICKEN_TANK_DEATH_GAIN = .72f;
    private static final float PLAYER_SHIP_EXPLOSION_GAIN = .82f;
    private static final float XP_PICKUP_GAIN = .72f;
    private static final float EMP_PICKUP_GAIN = .76f;
    private static final float BOSS_WARNING_GAIN = .76f;
    private static final float MENU_MUSIC_GAIN = .72f;

    private final GameSettings settings;
    private final Sound missileLaunch;
    static final String NOVA_BURST_PATH = "audio/sfx/nova_burst.wav";
    private final Sound novaBurst;
    private final Sound pixelShoot;
    private final Sound uiClick;
    private final Sound uiHover;
    private final Sound chickenScoutDeath;
    private final Sound chickenGunnerDeath;
    private final Sound chickenTankDeath;
    private final Sound playerShipExplosion;
    private final Sound xpPickup;
    private final Sound empPickup;
    static final String BOSS_LOCK_RELEASE_PATH = "audio/sfx/boss_lock_release.wav";
    private final Sound bossLockRelease;
    static final String HATCHLING_EXPLOSION_PATH = "audio/sfx/hatchling_explosion.wav";
    private final Sound hatchlingExplosion;
    private final java.util.Map<BossHatchling, Long> hatchlingLoops = new java.util.IdentityHashMap<>();
    private final Sound bossWarning;
    private final Sound sectorClear;
    private boolean warningPaused;
    private final Music menuMusic;
    private final Music normalLevelMusic;
    private final Music normalBossMusic;
    private final Music roguelikePreBossMusic;
    private final Music roguelikeBossMusic;
    private Music activeMusic;
    private long bossWarningSoundId = -1L;

    GameAudio(GameSettings settings) {
        this.settings = settings;
        missileLaunch = Gdx.audio.newSound(Gdx.files.internal(MISSILE_LAUNCH_PATH));
        novaBurst = Gdx.audio.newSound(Gdx.files.internal(NOVA_BURST_PATH));
        pixelShoot = Gdx.audio.newSound(Gdx.files.internal(PIXEL_SHOOT_PATH));
        uiClick = Gdx.audio.newSound(Gdx.files.internal(UI_CLICK_PATH));
        uiHover = Gdx.audio.newSound(Gdx.files.internal(UI_HOVER_PATH));
        chickenScoutDeath = Gdx.audio.newSound(Gdx.files.internal(CHICKEN_SCOUT_DEATH_PATH));
        chickenGunnerDeath = Gdx.audio.newSound(Gdx.files.internal(CHICKEN_GUNNER_DEATH_PATH));
        chickenTankDeath = Gdx.audio.newSound(Gdx.files.internal(CHICKEN_TANK_DEATH_PATH));
        playerShipExplosion = Gdx.audio.newSound(Gdx.files.internal(PLAYER_SHIP_EXPLOSION_PATH));
        xpPickup = Gdx.audio.newSound(Gdx.files.internal(XP_PICKUP_PATH));
        empPickup = Gdx.audio.newSound(Gdx.files.internal(EMP_PICKUP_PATH));
        bossLockRelease = Gdx.audio.newSound(Gdx.files.internal(BOSS_LOCK_RELEASE_PATH));
        hatchlingExplosion = Gdx.audio.newSound(Gdx.files.internal(HATCHLING_EXPLOSION_PATH));
        sectorClear = Gdx.audio.newSound(Gdx.files.internal("audio/sfx/sector_clear.wav"));
        bossWarning = Gdx.audio.newSound(Gdx.files.internal(BOSS_WARNING_PATH));
        menuMusic = music(MENU_MUSIC_PATH);
        normalLevelMusic = music(NORMAL_LEVEL_MUSIC_PATH);
        normalBossMusic = music(NORMAL_BOSS_MUSIC_PATH);
        roguelikePreBossMusic = music(ROGUELIKE_PRE_BOSS_MUSIC_PATH);
        roguelikeBossMusic = music(ROGUELIKE_BOSS_MUSIC_PATH);
    }

    void playMissileLaunch() { play(missileLaunch, MISSILE_GAIN); }
    void playMissileLaunches(int eventCount) {
        // A lag spike must not create an unbounded wall of overlapping launch sounds.
        for (int i = 0; i < Math.min(Math.max(0, eventCount), 4); i++) playMissileLaunch();
    }
    void playNovaBurst() { play(novaBurst, .82f); }
    void playPixelShoot() { play(pixelShoot, PIXEL_SHOOT_GAIN); }
    void playPixelShoots(int eventCount) {
        for (int i = 0; i < Math.min(Math.max(0, eventCount), 4); i++) playPixelShoot();
    }
    void playBossLockRelease() { play(bossLockRelease, .76f); }
    void syncHatchlings(java.util.List<BossHatchling> living, boolean playing) {
        java.util.Iterator<java.util.Map.Entry<BossHatchling, Long>> it = hatchlingLoops.entrySet().iterator();
        while (it.hasNext()) {
            java.util.Map.Entry<BossHatchling, Long> entry = it.next();
            if (!living.contains(entry.getKey()) || entry.getKey().hp <= 0f) {
                chickenScoutDeath.stop(entry.getValue());
                it.remove();
            }
        }
        for (BossHatchling hatchling : living) {
            if (hatchling.hp <= 0f) continue;
            Long id = hatchlingLoops.get(hatchling);
            if (id == null && playing) {
                long started = chickenScoutDeath.loop(sfxVolume(CHICKEN_SCOUT_DEATH_GAIN));
                if (started >= 0) hatchlingLoops.put(hatchling, started);
            } else if (id != null) {
                chickenScoutDeath.setVolume(id, sfxVolume(CHICKEN_SCOUT_DEATH_GAIN));
                if (playing) chickenScoutDeath.resume(id); else chickenScoutDeath.pause(id);
            }
        }
    }
    void stopHatchlings() {
        for (long id : hatchlingLoops.values()) chickenScoutDeath.stop(id);
        hatchlingLoops.clear();
    }
    void playHatchlingExplosions(int count) {
        for (int i = 0; i < count; i++) play(hatchlingExplosion, .82f);
    }
    void playUiClick() { play(uiClick, UI_CLICK_GAIN); }
    void playUiHover() { play(uiHover, UI_HOVER_GAIN); }
    void playChickenScoutDeath() { play(chickenScoutDeath, CHICKEN_SCOUT_DEATH_GAIN); }
    void playChickenScoutDeaths(int eventCount) {
        for (int i = 0; i < Math.min(Math.max(0, eventCount), 6); i++) playChickenScoutDeath();
    }
    void playChickenGunnerDeath() { play(chickenGunnerDeath, CHICKEN_GUNNER_DEATH_GAIN); }
    void playChickenGunnerDeaths(int eventCount) {
        for (int i = 0; i < Math.min(Math.max(0, eventCount), 6); i++) playChickenGunnerDeath();
    }
    void playChickenTankDeath() { play(chickenTankDeath, CHICKEN_TANK_DEATH_GAIN); }
    void playChickenTankDeaths(int eventCount) {
        for (int i = 0; i < Math.min(Math.max(0, eventCount), 6); i++) playChickenTankDeath();
    }
    void playPlayerShipExplosion() { play(playerShipExplosion, PLAYER_SHIP_EXPLOSION_GAIN); }
    void playXpPickup() { play(xpPickup, XP_PICKUP_GAIN); }
    void playXpPickups(int eventCount) {
        for (int i = 0; i < Math.min(Math.max(0, eventCount), 4); i++) playXpPickup();
    }
    void playEmpPickups(int eventCount) {
        for (int i = 0; i < Math.min(Math.max(0, eventCount), 2); i++) play(empPickup, EMP_PICKUP_GAIN);
    }
    void startBossWarning() {
        stopBossWarning();
        bossWarningSoundId = bossWarning.loop(sfxVolume(BOSS_WARNING_GAIN));
    }
    void updateBossWarningVolume() {
        if (bossWarningSoundId >= 0L) bossWarning.setVolume(bossWarningSoundId, sfxVolume(BOSS_WARNING_GAIN));
    }
    void playSectorClear() { play(sectorClear, .55f); }
    void setWarningPaused(boolean pause) {
        if (bossWarningSoundId < 0 || warningPaused == pause) return;
        warningPaused = pause;
        if (pause) bossWarning.pause(bossWarningSoundId);
        else bossWarning.resume(bossWarningSoundId);
    }
    void stopBossWarning() {
        warningPaused = false;
        if (bossWarningSoundId >= 0L) bossWarning.stop(bossWarningSoundId);
        bossWarningSoundId = -1L;
    }
    void startMenuMusic() {
        playMusic(menuMusic);
    }
    void startNormalMusic(boolean bossActive) { playMusic(bossActive ? normalBossMusic : normalLevelMusic); }
    void startRoguelikeMusic(boolean bossActive) { playMusic(bossActive ? roguelikeBossMusic : roguelikePreBossMusic); }
    void updateMusicVolume() {
        if (activeMusic == null) return;
        float volume = settings.getMasterVolumeNormalized() * settings.getMusicVolumeNormalized() * MENU_MUSIC_GAIN;
        activeMusic.setVolume(Math.min(1f, Math.max(0f, volume)));
    }
    void updateMenuMusicVolume() { updateMusicVolume(); }
    void pauseMenuMusic() { if (activeMusic != null && activeMusic.isPlaying()) activeMusic.pause(); }
    void stopMenuMusic() { if (activeMusic != null) activeMusic.stop(); activeMusic = null; }
    private Music music(String path) {
        Music music = Gdx.audio.newMusic(Gdx.files.internal(path));
        music.setLooping(true);
        return music;
    }
    private void playMusic(Music music) {
        if (activeMusic != music) {
            if (activeMusic != null) activeMusic.stop();
            activeMusic = music;
        }
        updateMusicVolume();
        if (!activeMusic.isPlaying()) activeMusic.play();
    }
    private void play(Sound sound, float gain) {
        float volume = sfxVolume(gain);
        if (volume > .001f) sound.play(Math.min(1f, volume));
    }
    private float sfxVolume(float gain) {
        return Math.min(1f, settings.getMasterVolumeNormalized() * settings.getSfxVolumeNormalized() * gain);
    }

    @Override public void dispose() {
        missileLaunch.dispose();
        pixelShoot.dispose();
        novaBurst.dispose();
        uiClick.dispose();
        uiHover.dispose();
        stopHatchlings();
        hatchlingExplosion.dispose();
        chickenScoutDeath.dispose();
        chickenGunnerDeath.dispose();
        chickenTankDeath.dispose();
        playerShipExplosion.dispose();
        xpPickup.dispose();
        empPickup.dispose();
        stopBossWarning();
        bossWarning.dispose();
        sectorClear.dispose();
        bossLockRelease.dispose();
        menuMusic.dispose();
        normalLevelMusic.dispose();
        normalBossMusic.dispose();
        roguelikePreBossMusic.dispose();
        roguelikeBossMusic.dispose();
    }
}
