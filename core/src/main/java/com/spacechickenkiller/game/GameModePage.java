package com.spacechickenkiller.game;

/** Standalone game-mode selection for the available playable modes. */
class GameModePage extends SimpleMenuPage {
    GameModePage(MenuHubScreen hub) {
        super(hub, "GAME MODE");
        addActor(new SelectionCard(hub, 210f, 255f, 555f, 205f,
                "TRAINING", "TRAINING MISSION",
                "Learn movement, aiming, shooting and abilities.", true,
                () -> hub.launchBattle(false)));
        addActor(new SelectionCard(hub, 835f, 255f, 555f, 205f,
                "ROGUELIKE EXPEDITION", "EXPEDITION MODE",
                "Survive 5 minutes, build your ship, defeat the commander.", true,
                () -> hub.launchBattle(true)));
    }
}
