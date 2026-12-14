package com.spacechickenkiller.game;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.utils.Align;

/** Single-route mission chart. Every card is a real destination, including the final battle. */
final class LevelSelectPage extends SimpleMenuPage {
    private static final Color MUTED = Color.valueOf("89A8C2"), BRIGHT = Color.valueOf("ACEFFF");
    private static final Color GOLD = Color.valueOf("FFE080"), DARK = Color.valueOf("06122A");
    private final MenuHubScreen hub;
    private final CampaignProgress progress;
    private final SectorWorld[] worlds = new SectorWorld[Campaign.COUNT];
    private int selected;
    private float clock;

    LevelSelectPage(MenuHubScreen hub) {
        super(hub, "LEVEL SELECT");
        this.hub = hub;
        progress = hub.campaign();
        selected = Math.min(Campaign.COUNT, progress.cleared() + 1);
        for (int id = 1; id <= worlds.length; id++) {
            worlds[id - 1] = new SectorWorld(id);
            addActor(new Stop(id));
        }
        addActor(new Option(false, 380, 270));
        addActor(new Option(true, 1180, 315));
    }

    boolean handle(int key) {
        switch (key) {
            case Input.Keys.LEFT: selected = Math.max(1, selected - 1); break;
            case Input.Keys.RIGHT: selected = Math.min(Math.min(Campaign.COUNT, progress.cleared() + 1), selected + 1); break;
            case Input.Keys.ENTER: hub.launchNormalLevel(selected, false); break;
            case Input.Keys.B: if (selected <= progress.cleared()) hub.launchNormalLevel(selected, true); else return false; break;
            case Input.Keys.TAB: progress.cycleDifficulty(); break;
            default: return false;
        }
        hub.playClick();
        return true;
    }
    @Override public void act(float dt) { super.act(dt); if (isVisible()) clock += dt; }
    @Override protected void drawChildren(Batch b, float alpha) {
        super.drawChildren(b, alpha);
        line(b, hub.hudSmallFont(), "STARFALL    /    " + progress.cleared() + " OF 5 SECURED", 104, 539, 385, Align.left, BRIGHT);
        line(b, hub.hudSmallFont(), "LEFT / RIGHT   SELECT      ENTER   LAUNCH", 1030, 539, 465, Align.right, MUTED);
        line(b, hub.hudSmallFont(), progress.saveFailed() ? "SAVE FAILED   /   SESSION ONLY" :
            "CLEAR: 1 STAR    /    2 HITS OR LESS: 2    /    NO HITS: 3    /    BREACH SAVE CAPS AT 1", 145, 170, 1310, Align.center, progress.saveFailed() ? GOLD : MUTED);
        line(b, hub.hudSmallFont(), progress.difficulty().briefing, 658, 101, 515, Align.center, BRIGHT);
        b.setColor(Color.WHITE);
    }

    private class Stop extends Actor {
        final int id;
        final SectorWorld world;
        Stop(int id) {
            this.id = id;
            world = worlds[id - 1];
            setBounds(104 + (id - 1)*282, 203, 264, 270);
            if (!progress.unlocked(id)) { setTouchable(Touchable.disabled); return; }
            addListener(new ClickListener() {
                @Override public void enter(InputEvent e, float x, float y, int pointer, Actor from) {
                    if (pointer == -1) selected = Stop.this.id;
                }
                @Override public void clicked(InputEvent e, float x, float y) {
                    selected = Stop.this.id;
                    hub.launchNormalLevel(selected, false);
                }
            });
        }
        @Override public void draw(Batch b, float alpha) {
            boolean open = progress.unlocked(id), focus = selected == id;
            float x = getX(), y = getY(), w = getWidth(), h = getHeight();
            Color accent = open ? world.accent : MUTED;
            box(b, x, y, w, h, DARK, .93f);
            box(b, x, y+h-4, w, 4, accent, focus ? 1 : .48f);
            if (focus) {
                box(b, x, y, w, h, accent, .08f);
                box(b, x, y, w, 3, accent, 1);
                box(b, x, y, 2, h, accent, .7f);
                box(b, x+w-2, y, 2, h, accent, .7f);
            }
            for (int i=0; i<25; i++) box(b, x+10+(i*61+id*29)%240, y+103+(i*47+id*11)%127, 2, 2, accent, .38f);
            line(b, hub.hudSmallFont(), "0" + id, x+16, y+248, 48, Align.left, accent);
            int stars = progress.stars(id);
            for (int i=0; i<3; i++) {
                float sx = x+w-62+16*i;
                float bright = i < stars ? 1f : .26f;
                box(b, sx, y+240, 11, 3, GOLD, bright);
                box(b, sx+4, y+236, 3, 11, GOLD, bright);
                box(b, sx+2, y+238, 7, 7, GOLD, bright);
            }
            b.setColor(1, 1, 1, open ? 1f : .4f);
            b.draw(world.texture, x+12, y+92+Math.round(4*Math.sin(clock*1.5f+id)), 240, 160);
            line(b, hub.pageButtonFont(), Campaign.name(id), x, y+101, w, Align.center, open ? Color.WHITE : MUTED);
            line(b, hub.hudSmallFont(), open ? Campaign.level(id).bossName : "CLEAR SECTOR 0"+(id-1), x, y+70, w, Align.center, accent);
            int best = progress.best(id, false);
            String status = !open ? "LOCKED" : best > 0 ? "BEST  " + CampaignProgress.time(best) : "LAUNCH";
            line(b, hub.hudSmallFont(), focus ? ">  "+status+"  <" : status, x, y+34, w, Align.center, focus ? GOLD : MUTED);
            b.setColor(Color.WHITE);
        }
    }

    private class Option extends Actor {
        final boolean duel;
        boolean hover;
        Option(boolean duel, float x, float width) {
            this.duel = duel;
            setBounds(x, 68, width, 54);
            addListener(new ClickListener() {
                @Override public void enter(InputEvent e, float x, float y, int pointer, Actor from) { hover = true; }
                @Override public void exit(InputEvent e, float x, float y, int pointer, Actor to) { hover = false; }
                @Override public void clicked(InputEvent e, float x, float y) {
                    if (!Option.this.duel) progress.cycleDifficulty();
                    else if (selected <= progress.cleared()) hub.launchNormalLevel(selected, true);
                }
            });
        }
        @Override public void draw(Batch b, float alpha) {
            boolean enabled = !duel || selected <= progress.cleared();
            box(b, getX(), getY(), getWidth(), getHeight(), BRIGHT, hover && enabled ? .25f : .09f);
            int best = progress.best(selected, true);
            String label = !duel ? "[TAB]  " + progress.difficulty().name() + "  >" :
                !enabled ? "DUEL LOCKED" : "[B] DUEL 0"+selected+(best > 0 ? "  "+CampaignProgress.time(best) : "  /  BOSS ONLY");
            line(b, duel ? hub.hudSmallFont() : hub.pageButtonFont(), label, getX(), getY()+36, getWidth(), Align.center, enabled ? BRIGHT : MUTED);
            b.setColor(Color.WHITE);
        }
    }
    private void box(Batch b, float x, float y, float w, float h, Color c, float a) {
        b.setColor(c.r, c.g, c.b, a);
        b.draw(hub.pixelTexture(), x, y, w, h);
    }
    private void line(Batch b, BitmapFont f, String value, float x, float y, float w, int align, Color c) {
        f.setColor(c);
        f.draw(b, value, x, y, w, align, false);
    }
    void disposePage() { for (SectorWorld w : worlds) w.dispose(); }
}
