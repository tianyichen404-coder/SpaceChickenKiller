package com.spacechickenkiller.game;

/** Normal progression selection. Add future Level cards here without touching Game Mode. */
class LevelSelectPage extends SimpleMenuPage {
    LevelSelectPage(MenuHubScreen hub) {
        super(hub, "LEVEL SELECT");
        addActor(new SelectionCard(hub, 500f, 255f, 600f, 205f,
                "LEVEL 1", "FIRST CONTACT",
                "Five enemy waves. One boss. Hold the line.", true, hub::launchNormalLevel));
    }
}
