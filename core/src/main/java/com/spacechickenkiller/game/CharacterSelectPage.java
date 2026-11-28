package com.spacechickenkiller.game;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.TextureRegion;

/** Character presentation page backed exclusively by the scrollable roster. */
final class CharacterSelectPage extends SimpleMenuPage {
    private static final int FRAME_WIDTH = 40, FRAME_HEIGHT = 48;
    private final Texture idleTexture, shootTexture;
    private final CharacterRoster roster;

    CharacterSelectPage(MenuHubScreen hub) {
        super(hub, "CHARACTER SELECT");
        idleTexture = pixelTexture("art/player/pixel/player-idle.png");
        shootTexture = pixelTexture("art/player/pixel/player-shoot.png");
        Animation<TextureRegion> idleAnimation = animation(idleTexture, .085f, 4);
        Animation<TextureRegion> shootAnimation = animation(shootTexture, .065f, 4);
        roster = new CharacterRoster(hub, idleTexture, shootTexture, idleAnimation, shootAnimation);
        addActor(roster);
    }

    private Texture pixelTexture(String path) {
        Texture texture = new Texture(Gdx.files.internal(path), false);
        texture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        return texture;
    }

    private Animation<TextureRegion> animation(Texture texture, float frameDuration, int expectedFrames) {
        if (texture.getHeight() != FRAME_HEIGHT || texture.getWidth() != FRAME_WIDTH * expectedFrames)
            throw new IllegalArgumentException("Unexpected character preview sheet dimensions");
        TextureRegion[] frames = TextureRegion.split(texture, FRAME_WIDTH, FRAME_HEIGHT)[0];
        if (frames.length != expectedFrames) throw new IllegalArgumentException("Unexpected character preview frame count");
        Animation<TextureRegion> animation = new Animation<>(frameDuration, frames);
        animation.setPlayMode(Animation.PlayMode.LOOP);
        return animation;
    }

    void disposePage() { roster.disposeRoster(); idleTexture.dispose(); shootTexture.dispose(); }
}
