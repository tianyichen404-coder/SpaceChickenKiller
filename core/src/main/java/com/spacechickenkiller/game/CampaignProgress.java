package com.spacechickenkiller.game;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Preferences;
import java.util.Locale;

/** Only completed missions persist. Clearing on any difficulty opens the route;
 * medals and fastest clean finishes are stored separately for each difficulty. */
final class CampaignProgress {
    private final Preferences prefs;
    private int cleared;
    private Campaign.Difficulty difficulty;
    private NormalCharacter pilot;
    private boolean saveFailed;
    private DriveTrail trail;

    CampaignProgress(Preferences prefs) {
        this.prefs = prefs;
        cleared = Math.max(0, Math.min(Campaign.COUNT, prefs.getInteger("cleared", 0)));
        int drive = prefs.getInteger("drive", 0);
        trail = DriveTrail.values()[drive >= 0 && drive <= cleared ? drive : 0];
        try { difficulty = Campaign.Difficulty.valueOf(prefs.getString("difficulty", "STANDARD")); }
        catch (IllegalArgumentException e) { difficulty = Campaign.Difficulty.STANDARD; }
        try { pilot = NormalCharacter.valueOf(prefs.getString("pilot", "DEFAULT")); }
        catch (IllegalArgumentException e) { pilot = NormalCharacter.DEFAULT; }
    }
    boolean unlocked(int id) { return id >= 1 && id <= Campaign.COUNT && id <= cleared + 1; }
    int cleared() { return cleared; }
    NormalCharacter pilot() { return pilot; }
    boolean saveFailed() { return saveFailed; }
    Campaign.Difficulty difficulty() { return difficulty; }
    void cycleDifficulty() {
        difficulty = difficulty.next();
        prefs.putString("difficulty", difficulty.name());
        flush();
    }
    DriveTrail trail() { return trail; }
    void equip(int sector) {
        if (sector < 1 || sector > cleared) return;
        trail = trail.ordinal() == sector ? DriveTrail.STOCK : DriveTrail.values()[sector];
        prefs.putInteger("drive", trail.ordinal());
        flush();
    }
    void choose(NormalCharacter value) {
        if (value == null || value == pilot) return;
        pilot = value;
        prefs.putString("pilot", pilot.name());
        flush();
    }
    private String key(int id, boolean duel) {
        return difficulty.name() + "." + id + (duel ? ".duel." : ".mission.");
    }
    int best(int id, boolean duel) { return Math.max(0, prefs.getInteger(key(id, duel) + "time", 0)); }
    int stars(int id) { return Math.max(0, Math.min(3, prefs.getInteger(key(id, false) + "stars", 0))); }
    static int earned(int hits, int breaches) { return breaches > 0 ? 1 : hits == 0 ? 3 : hits <= 2 ? 2 : 1; }
    boolean finish(NormalLevelController run) {
        int id = run.level.sector;
        if (run.state != NormalLevelController.State.COMPLETE || !unlocked(id)
                || run.difficulty != difficulty || (run.duel && id > cleared)) return false;
        int ms = Math.max(1, Math.round(run.elapsed * 1000));
        int old = best(id, run.duel);
        if (!run.duel) {
            cleared = Math.max(cleared, id);
            prefs.putInteger("cleared", cleared);
            prefs.putInteger(key(id, false) + "stars", Math.max(stars(id), earned(run.hits, run.breaches)));
        }
        boolean record = old == 0 || ms < old;
        if (record) prefs.putInteger(key(id, run.duel) + "time", ms);
        flush();
        return record;
    }
    private void flush() {
        try { prefs.flush(); saveFailed = false; }
        catch (RuntimeException ex) {
            saveFailed = true;
            if (Gdx.app != null) Gdx.app.error("Campaign", "Progress is available only for this session", ex);
        }
    }
    static String time(int ms) {
        return String.format(Locale.ROOT, "%02d:%02d.%02d", ms / 60000, ms / 1000 % 60, ms / 10 % 100);
    }
}
