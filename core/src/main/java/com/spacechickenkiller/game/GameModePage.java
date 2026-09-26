package com.spacechickenkiller.game;

/** Standalone game-mode selection; Training intentionally does not appear here. */
class GameModePage extends SimpleMenuPage {
    GameModePage(MenuHubScreen hub) {
        super(hub, "GAME MODE");
        addActor(new SelectionCard(hub, 500f, 255f, 600f, 205f,
                "ROGUELIKE EXPEDITION", "EXPEDITION MODE",
                "Survive 5 minutes, build your ship, defeat the commander.", true,
                () -> hub.launchBattle(true)));
    }
}
