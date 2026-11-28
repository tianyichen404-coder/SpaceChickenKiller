package com.spacechickenkiller.game;

import com.badlogic.gdx.scenes.scene2d.Event;
import com.badlogic.gdx.scenes.scene2d.EventListener;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.Touchable;

/** Plays shared UI feedback for Scene2D controls while leaving character-preview animations silent. */
final class UiClickSound {
    private UiClickSound() { }

    static void attach(Stage stage, GameAudio audio) {
        stage.getRoot().addCaptureListener(new EventListener() {
            @Override public boolean handle(Event event) {
                if (event instanceof InputEvent) {
                    InputEvent input = (InputEvent)event;
                    if (input.getTarget() != null && input.getTarget().getTouchable() == Touchable.enabled) {
                        if (input.getType() == InputEvent.Type.touchDown) audio.playUiClick();
                        else if (input.getType() == InputEvent.Type.enter && input.getPointer() == -1) audio.playUiHover();
                    }
                }
                return false;
            }
        });
    }
}
