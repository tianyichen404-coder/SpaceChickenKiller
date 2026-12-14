package com.spacechickenkiller.game;

import com.badlogic.gdx.Preferences;
import java.time.LocalDate;
import java.time.ZoneOffset;

/** Offline daily expedition. The date and ship are pinned at launch, even over midnight. */
final class DailyFlight {
    final LocalDate date;
    final NormalCharacter pilot;
    final long seed;
    final RogueRun.Upgrade gift;
    private final Preferences records;
    private boolean recorded;

    static LocalDate today() { return LocalDate.now(ZoneOffset.UTC); }
    DailyFlight(LocalDate date, NormalCharacter pilot, Preferences records) {
        this.date = date;
        this.pilot = pilot;
        this.records = records;
        seed = date.toEpochDay() * 0x9E3779B97F4A7C15L ^ 0x53434bL;
        RogueRun.Upgrade[] gifts = { RogueRun.Upgrade.DAMAGE, RogueRun.Upgrade.RAPID,
            RogueRun.Upgrade.HULL, RogueRun.Upgrade.ABILITY, RogueRun.Upgrade.SPEED };
        gift = gifts[Math.floorMod((int)date.toEpochDay(), gifts.length)];
    }
    RogueRun start() {
        RogueRun run = new RogueRun(seed, pilot);
        run.state = RogueRun.State.UPGRADE;
        run.choices.add(gift);
        run.choose(0);
        return run;
    }
    static int score(RogueRun run) {
        int survival = Math.min(300, (int)run.elapsed);
        int clearBonus = run.state == RogueRun.State.WON ? 10000 + Math.max(0, 600-(int)run.elapsed)*10 : 0;
        return survival*10 + run.kills*50 + (run.level-1)*100 + clearBonus;
    }
    int best() {
        return date.toString().equals(records.getString(pilot.name()+".date", "")) ?
            records.getInteger(pilot.name()+".score", 0) : 0;
    }
    String finish(RogueRun run) {
        if (recorded || (run.state != RogueRun.State.LOST && run.state != RogueRun.State.WON)) return "";
        recorded = true;
        int score = score(run);
        int previous = best();
        String label = "DAILY  " + date + "   /   " + score + " PTS";
        if (previous >= score) return label + "   /   BEST " + previous;
        records.putString(pilot.name()+".date", date.toString());
        records.putInteger(pilot.name()+".score", score);
        try { records.flush(); }
        catch (RuntimeException ex) { return label + "   /   SAVE FAILED"; }
        return label + "   /   NEW BEST";
    }
}
