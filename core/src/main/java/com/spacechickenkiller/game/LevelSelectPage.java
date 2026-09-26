package com.spacechickenkiller.game;

/** Normal progression selection. Add future Level cards here without touching Game Mode. */
class LevelSelectPage extends SimpleMenuPage {
    LevelSelectPage(MenuHubScreen hub) {
        super(hub, "LEVEL SELECT");
        addActor(new SelectionCard(hub, 210f, 255f, 555f, 205f,
                "TRAINING LEVEL", "TRAINING MISSION",
                "Learn movement, aiming, shooting and abilities.", true,
                () -> hub.launchBattle(false)));
        addActor(new SelectionCard(hub, 835f, 255f, 555f, 205f,
                "LEVEL 1", "FIRST CONTACT",
                "Five enemy waves. One boss. Hold the line.", true, hub::launchNormalLevel));
    }
}
