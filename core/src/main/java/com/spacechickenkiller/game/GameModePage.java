package com.spacechickenkiller.game;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.utils.Align;

/** Daily uses the expedition simulation, with its own seed, starter and personal best. */
class GameModePage extends SimpleMenuPage {
    private final MenuHubScreen hub;
    private final Label dailyInfo;
    private DailyFlight daily;

    GameModePage(MenuHubScreen hub) {
        super(hub, "GAME MODE");
        this.hub = hub;
        addActor(new SelectionCard(hub, 106, 248, 440, 220, "TRAINING", "FLIGHT SCHOOL",
            "Learn the controls in Pixel.", true, () -> hub.launchBattle(false)));
        addActor(new SelectionCard(hub, 580, 248, 440, 220, "ROGUELIKE EXPEDITION", "SURVIVAL",
            "Build your ship. Defeat the commander.", true, () -> hub.launchBattle(true)));
        addActor(new SelectionCard(hub, 1054, 248, 440, 220, "DAILY FLIGHT", "SCORE ATTACK",
            "One seed per UTC day. Unlimited retries.", true, () -> {
                refresh();
                hub.launchBattle(true, daily);
            }));
        dailyInfo = new Label("", new Label.LabelStyle(hub.pageButtonFont(), Color.SKY));
        dailyInfo.setAlignment(Align.center);
        dailyInfo.setBounds(80, 153, 1440, 70);
        dailyInfo.setTouchable(Touchable.disabled);
        addActor(dailyInfo);
        refresh();
    }
    void refresh() {
        daily = new DailyFlight(DailyFlight.today(), hub.selectedCharacter(),
            Gdx.app.getPreferences("space-chicken-killer-daily"));
        String pilot = daily.pilot == NormalCharacter.DEFAULT ? "PIXEL" : "CRIMSON";
        dailyInfo.setText("DAILY   /   "+daily.date+" UTC     + "+daily.gift.titleFor(daily.pilot)
            +"     /     "+pilot+" BEST: "+daily.best()+" PTS");
    }
}
