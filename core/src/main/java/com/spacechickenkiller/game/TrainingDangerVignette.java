package com.spacechickenkiller.game;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.utils.Disposable;

/**
 * Training-only danger treatment for the inbound Ability wave. The generated
 * texture combines strong horizontal/vertical edge gradients with additional
 * corner glows, keeping the play space at the centre clear.
 */
final class TrainingDangerVignette implements Disposable {
    private static final int TEXTURE_WIDTH = 320;
    private static final int TEXTURE_HEIGHT = 180;
    private static final float EDGE_ALPHA = .30f;
    private static final float CORNER_ALPHA = .24f;
    private static final float MAX_ALPHA = .55f;

    private final Texture texture;

    TrainingDangerVignette() {
        Pixmap map = new Pixmap(TEXTURE_WIDTH, TEXTURE_HEIGHT, Pixmap.Format.RGBA8888);
        for (int y = 0; y < TEXTURE_HEIGHT; y++) {
            float verticalEdge = edgeGradient(y / (float)(TEXTURE_HEIGHT - 1));
            for (int x = 0; x < TEXTURE_WIDTH; x++) {
                float horizontalEdge = edgeGradient(x / (float)(TEXTURE_WIDTH - 1));
                float cornerGlow = cornerGlow(x / (float)(TEXTURE_WIDTH - 1), y / (float)(TEXTURE_HEIGHT - 1));
                float alpha = Math.min(MAX_ALPHA,
                    EDGE_ALPHA * Math.max(horizontalEdge, verticalEdge) + CORNER_ALPHA * cornerGlow);
                map.setColor(.92f, .012f, .025f, alpha);
                map.drawPixel(x, y);
            }
        }
        texture = new Texture(map);
        texture.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        map.dispose();
    }

    static boolean isActiveFor(TutorialController tutorial) { return tutorial.isAbilityWarningActive(); }

    void draw(SpriteBatch batch, float elapsed) {
        float pulse = .60f + .40f * ((float)Math.sin(elapsed * 3.2f) + 1f) * .5f;
        batch.setColor(1f, 1f, 1f, pulse);
        batch.draw(texture, 0f, 0f, TutorialBattleScreen.WIDTH, TutorialBattleScreen.HEIGHT);
        batch.setColor(Color.WHITE);
    }

    private static float edgeGradient(float position) {
        float distanceToEdge = Math.min(position, 1f - position);
        return 1f - smoothstep(.015f, .22f, distanceToEdge);
    }

    private static float cornerGlow(float x, float y) {
        float nearestX = Math.min(x, 1f - x);
        float nearestY = Math.min(y, 1f - y);
        return 1f - smoothstep(.02f, .27f, (float)Math.sqrt(nearestX * nearestX + nearestY * nearestY));
    }

    private static float smoothstep(float start, float end, float value) {
        float t = Math.max(0f, Math.min(1f, (value - start) / (end - start)));
        return t * t * (3f - 2f * t);
    }

    @Override public void dispose() { texture.dispose(); }
}
