package com.spacechickenkiller.game;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;

/** Central, small font-family provider. Callers own and dispose returned fonts. */
final class GameFonts {
    static final String PIXELIFY_SANS_BOLD = "ui/fonts/Pixelify_Sans/static/PixelifySans-Bold.ttf";
    static final String SILKSCREEN_BOLD = "ui/fonts/Silkscreen/Silkscreen-Bold.ttf";
    static final String VT323_REGULAR = "ui/fonts/VT323/VT323-Regular.ttf";

    private GameFonts() { }

    static BitmapFont primary(int size) { return load(PIXELIFY_SANS_BOLD, size); }
    static BitmapFont hud(int size) { return load(SILKSCREEN_BOLD, size); }
    static BitmapFont system(int size) { return load(VT323_REGULAR, size); }

    private static BitmapFont load(String path, int size) {
        FileHandle file = Gdx.files.internal(path);
        if (!file.exists()) {
            BitmapFont fallback = new BitmapFont();
            fallback.getData().setScale(size / 16f);
            return fallback;
        }
        FreeTypeFontGenerator generator = new FreeTypeFontGenerator(file);
        try {
            FreeTypeFontGenerator.FreeTypeFontParameter parameter = new FreeTypeFontGenerator.FreeTypeFontParameter();
            parameter.size = size;
            // Integer-size rasterization plus nearest sampling retains hard pixel-font edges at 1600x900.
            parameter.minFilter = Texture.TextureFilter.Nearest;
            parameter.magFilter = Texture.TextureFilter.Nearest;
            return generator.generateFont(parameter);
        } finally { generator.dispose(); }
    }
}
