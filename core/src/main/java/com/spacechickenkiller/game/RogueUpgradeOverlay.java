package com.spacechickenkiller.game;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.utils.Align;

/** Shared three-card Roguelike level-up presentation and hit geometry. */
final class RogueUpgradeOverlay {
    static final float REROLL_X = 650f, REROLL_Y = 205f, REROLL_W = 300f, REROLL_H = 52f;
    private static final float WIDTH = RoguelikeWorld.VIEW_WIDTH, HEIGHT = RoguelikeWorld.VIEW_HEIGHT;

    private RogueUpgradeOverlay() { }

    static int choiceAt(float x, float y, int count) {
        for (int i = 0; i < count; i++) if (hit(x, y, 190f + i * 415f, 285f, 390f, 280f)) return i;
        return -1;
    }

    static boolean rerollAt(float x, float y) { return hit(x, y, REROLL_X, REROLL_Y, REROLL_W, REROLL_H); }

    static void drawShapes(ShapeRenderer shapes, RogueRun run, float pointerX, float pointerY) {
        rect(shapes, 0f, 0f, WIDTH, HEIGHT, .005f, .012f, .035f, .88f);
        for (int i = 0; i < run.choices.size(); i++) {
            RogueRun.Upgrade upgrade = run.choices.get(i);
            upgradePanel(shapes, run, 190f + i * 415f, 285f, 390f, 280f, upgrade.rarity,
                hit(pointerX, pointerY, 190f + i * 415f, 285f, 390f, 280f));
        }
        rerollButton(shapes, hit(pointerX, pointerY, REROLL_X, REROLL_Y, REROLL_W, REROLL_H), run.canReroll());
    }

    static void drawText(SpriteBatch batch, BitmapFont small, BitmapFont normal, BitmapFont title, RogueRun run) {
        centered(batch, title, "CHOOSE YOUR UPGRADE", 690f, cyan());
        centered(batch, normal, "LEVEL " + run.level + "  /  Combat is paused", 620f, Color.WHITE);
        for (int i = 0; i < run.choices.size(); i++) {
            RogueRun.Upgrade upgrade = run.choices.get(i);
            float x = 215f + i * 415f;
            Color rarity = rarityColor(upgrade.rarity);
            text(batch, small, "0" + (i + 1) + "  /  FLIGHT SYSTEM", x, 530f, rarity);
            text(batch, normal, upgrade.titleFor(run.character).toUpperCase(), x, 476f, Color.WHITE);
            text(batch, small, upgrade.rarity.label, x, 443f, rarity);
            small.setColor(.7f, .8f, .88f, 1f);
            small.draw(batch, upgrade.descriptionFor(run.character), x, 408f, 340f, Align.left, true);
            String rank = upgrade == RogueRun.Upgrade.REPAIR ? "RESTORE 2 HEARTS"
                : upgrade.limit == 1 ? "UNLOCK" : "RANK " + run.rank(upgrade) + " -> " + (run.rank(upgrade) + 1);
            text(batch, small, rank, x, 334f, rarity);
            text(batch, small, "CLICK TO EQUIP", x, 305f, Color.WHITE);
        }
        Color gold = new Color(1f, .71f, .11f, 1f);
        centered(batch, normal, run.nextRerollCost() == 0 ? "REROLL - FREE" : "REROLL - " + run.nextRerollCost(), 238f,
            run.canReroll() ? gold : new Color(.42f, .31f, .14f, 1f));
        if (run.freeRerollsRemaining() > 0)
            centered(batch, small, run.freeRerollsRemaining() + " FREE REROLL" + (run.freeRerollsRemaining() == 1 ? "" : "S"), 184f, gold);
        else if (!run.canReroll()) centered(batch, small, "NOT ENOUGH RUN COINS", 184f, new Color(.85f, .35f, .24f, 1f));
        centered(batch, small, "RUN COINS  " + run.runCoins, 152f, gold);
    }

    private static void upgradePanel(ShapeRenderer shapes, RogueRun run, float x, float y, float w, float h,
                                     RogueRun.Rarity rarity, boolean hover) {
        Color color = rarityColor(rarity);
        float glow = hover ? 1f : .72f;
        rect(shapes, x, y, w, h, .04f, .12f, .2f, .98f);
        rect(shapes, x, y + h - 4f, w, 4f, color.r, color.g, color.b, glow);
        rect(shapes, x, y, 2f, h, color.r, color.g, color.b, glow * .72f);
        rect(shapes, x + w - 2f, y, 2f, h, color.r, color.g, color.b, glow * .72f);
        if (rarity == RogueRun.Rarity.LEGENDARY) {
            float pulse = .45f + .18f * (1f + (float)Math.sin(run.elapsed * 3f));
            rect(shapes, x - 3f, y - 3f, w + 6f, 2f, color.r, color.g, color.b, pulse);
            rect(shapes, x - 3f, y + h + 1f, w + 6f, 2f, color.r, color.g, color.b, pulse);
        }
    }

    private static void rerollButton(ShapeRenderer shapes, boolean hover, boolean enabled) {
        float glow = enabled ? (hover ? 1f : .72f) : .3f;
        rect(shapes, REROLL_X, REROLL_Y, REROLL_W, REROLL_H, .04f, .09f, .16f, .98f);
        rect(shapes, REROLL_X, REROLL_Y + REROLL_H - 3f, REROLL_W, 3f, 1f, .71f, .11f, glow);
        rect(shapes, REROLL_X, REROLL_Y, 2f, REROLL_H, 1f, .71f, .11f, glow);
        rect(shapes, REROLL_X + REROLL_W - 2f, REROLL_Y, 2f, REROLL_H, 1f, .71f, .11f, glow);
    }

    private static Color rarityColor(RogueRun.Rarity rarity) { return new Color(rarity.r, rarity.g, rarity.b, 1f); }
    private static Color cyan() { return new Color(.35f, .88f, 1f, 1f); }
    private static void rect(ShapeRenderer shapes, float x, float y, float w, float h, float r, float g, float b, float a) { shapes.setColor(r, g, b, a); shapes.rect(x, y, w, h); }
    private static void text(SpriteBatch batch, BitmapFont font, String value, float x, float y, Color color) { font.setColor(color); font.draw(batch, value, x, y); }
    private static void centered(SpriteBatch batch, BitmapFont font, String value, float y, Color color) { font.setColor(color); font.draw(batch, value, 0f, y, WIDTH, Align.center, false); }
    private static boolean hit(float px, float py, float x, float y, float w, float h) { return px >= x && px <= x + w && py >= y && py <= y + h; }
}
