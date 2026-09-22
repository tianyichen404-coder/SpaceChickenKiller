package com.spacechickenkiller.game;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.utils.Align;

/** Transparent full-page placeholder; its background remains the hub's background. */
class SimpleMenuPage extends Group {

    private static final float PANEL_X = 55f;
    private static final float PANEL_Y = 30f;
    private static final float PANEL_WIDTH = 1490f;
    private static final float PANEL_HEIGHT = 600f;

    private static final float TITLE_Y = 500f;

    private static final float BACK_LEFT_MARGIN = 38f;
    private static final float BACK_BOTTOM_MARGIN = 30f;
    private static final float BACK_WIDTH = 250f;
    private static final float BACK_HEIGHT = 70f;

    private final MenuHubScreen hub;

    SimpleMenuPage(MenuHubScreen hub, String title) {

        this.hub = hub;

        setSize(
            MenuHubScreen.WIDTH,
            MenuHubScreen.HEIGHT
        );

        setTouchable(Touchable.childrenOnly);

        GlassPanel panel = new GlassPanel();

        panel.setTouchable(Touchable.disabled);

        panel.setBounds(
            PANEL_X,
            PANEL_Y,
            PANEL_WIDTH,
            PANEL_HEIGHT
        );

        addActor(panel);

        Label label = new Label(
            title,
            new Label.LabelStyle(
                hub.pageTitleFont(),
                new Color(.55f, .9f, 1f, 1f)
            )
        );

        label.setAlignment(Align.center);

        label.setBounds(
            PANEL_X,
            TITLE_Y,
            PANEL_WIDTH,
            70
        );

        addActor(label);

        BackButton back = new BackButton();

        back.setBounds(
            PANEL_X + BACK_LEFT_MARGIN,
            PANEL_Y + BACK_BOTTOM_MARGIN,
            BACK_WIDTH,
            BACK_HEIGHT
        );

        addActor(back);
    }

    private class BackButton extends Actor {

        private boolean hover;
        private boolean pressed;

        BackButton() {

            setTouchable(Touchable.enabled);

            addListener(new ClickListener() {

                @Override
                public void enter(
                    InputEvent e,
                    float x,
                    float y,
                    int p,
                    Actor f
                ) {
                    hover = true;
                }

                @Override
                public void exit(
                    InputEvent e,
                    float x,
                    float y,
                    int p,
                    Actor t
                ) {
                    hover = false;
                    pressed = false;
                }

                @Override
                public boolean touchDown(
                    InputEvent e,
                    float x,
                    float y,
                    int p,
                    int b
                ) {

                    boolean ok =
                        super.touchDown(e, x, y, p, b);

                    pressed = ok;

                    return ok;
                }

                @Override
                public void touchUp(
                    InputEvent e,
                    float x,
                    float y,
                    int p,
                    int b
                ) {

                    pressed = false;

                    super.touchUp(
                        e,
                        x,
                        y,
                        p,
                        b
                    );
                }

                @Override
                public void clicked(
                    InputEvent e,
                    float x,
                    float y
                ) {

                    hub.showMainMenu();
                }
            });
        }

        @Override
        public void draw(Batch b, float a) {

            float x = getX();
            float y = getY();
            float w = getWidth();
            float h = getHeight();

            Texture skin =
                pressed && hub.backPressed() != null
                    ? hub.backPressed()
                    : (
                        hover && hub.backHover() != null
                            ? hub.backHover()
                            : hub.backNormal()
                    );

            if (skin != null) {

                b.setColor(
                    1,
                    1,
                    1,
                    a
                );

                b.draw(
                    skin,
                    x,
                    y,
                    w,
                    h
                );

            } else {

                b.setColor(
                    .01f,
                    .08f,
                    .17f,
                    .9f * a
                );

                b.draw(
                    hub.pixelTexture(),
                    x,
                    y,
                    w,
                    h
                );

                b.setColor(
                    .1f,
                    .8f,
                    1f,
                    (hover ? 1 : .65f) * a
                );

                b.draw(
                    hub.pixelTexture(),
                    x,
                    y,
                    w,
                    2
                );

                b.draw(
                    hub.pixelTexture(),
                    x,
                    y + h - 2,
                    w,
                    2
                );

                b.draw(
                    hub.pixelTexture(),
                    x,
                    y,
                    2,
                    h
                );

                b.draw(
                    hub.pixelTexture(),
                    x + w - 2,
                    y,
                    2,
                    h
                );
            }

            hub.pageButtonFont()
                .setColor(Color.WHITE);

            GlyphLayout l =
                new GlyphLayout(
                    hub.pageButtonFont(),
                    "  MAIN MENU"
                );

            hub.pageButtonFont().draw(
                b,
                "  MAIN MENU",
                x,
                y + (h + l.height) / 2,
                w,
                Align.center,
                false
            );

            b.setColor(Color.WHITE);
        }
    }

    private class GlassPanel extends Actor {

        @Override
        public void draw(Batch b, float a) {

            float x = getX();
            float y = getY();
            float w = getWidth();
            float h = getHeight();

            b.setColor(
                .015f,
                .10f,
                .22f,
                .62f * a
            );

            b.draw(
                hub.pixelTexture(),
                x,
                y,
                w,
                h
            );

            b.setColor(
                .08f,
                .7f,
                1f,
                .72f * a
            );

            b.draw(
                hub.pixelTexture(),
                x,
                y,
                w,
                2
            );

            b.draw(
                hub.pixelTexture(),
                x,
                y + h - 2,
                w,
                2
            );

            b.draw(
                hub.pixelTexture(),
                x,
                y,
                2,
                h
            );

            b.draw(
                hub.pixelTexture(),
                x + w - 2,
                y,
                2,
                h
            );

            b.setColor(
                .16f,
                .62f,
                1f,
                .18f * a
            );

            b.draw(
                hub.pixelTexture(),
                x + 28,
                y + h - 46,
                w - 56,
                1
            );

            b.draw(
                hub.pixelTexture(),
                x + 28,
                y + 46,
                w - 56,
                1
            );

            b.setColor(Color.WHITE);
        }
    }
}