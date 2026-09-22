package com.spacechickenkiller.game;

/** MenuHub glass-panel wrapper around the shared SettingsContent controls. */
public class SettingsPage extends SimpleMenuPage {
    private final SettingsContent content;
    public SettingsPage(MenuHubScreen hub) {
        super(hub, "SETTINGS");
        content = new SettingsContent(hub.settings(), hub.pixelTexture(), 125f, 145f, 1320f, 330f, 1257f, 60f, 250f, 70f);
        addActor(content);
    }
    boolean handleKeyDown(int keycode) { return content.handleKeyDown(keycode); }
    void cancelRebinding() { content.cancelRebinding(); }
    void disposePage() { content.disposeContent(); }
}
