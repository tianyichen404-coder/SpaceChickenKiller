package com.spacechickenkiller.game;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator.FreeTypeFontParameter;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.utils.Align;

/** Reusable, shared-state settings controls for both MenuHub and the battle pause overlay. */
public class SettingsContent extends Group {
    private final GameSettings settings;
    private final Texture pixel;
    private final BitmapFont labelFont;
    private final BitmapFont sectionFont;
    private final BitmapFont controlFont;
    private final Table content = new Table();
    private final ScrollPane scrollPane;
    private GameSettings.KeyBinding waitingFor;

    public SettingsContent(GameSettings settings, Texture pixel, float scrollX, float scrollY, float scrollWidth, float scrollHeight, float resetX, float resetY, float resetWidth, float resetHeight) {
        this(settings, pixel, scrollX, scrollY, scrollWidth, scrollHeight, resetX, resetY, resetWidth, resetHeight, false);
    }
    /** Lets Expedition keep its terminal UI typeface without changing shared menu/training settings. */
    public SettingsContent(GameSettings settings, Texture pixel, float scrollX, float scrollY, float scrollWidth, float scrollHeight, float resetX, float resetY, float resetWidth, float resetHeight, boolean useSystemFont) {
        this.settings = settings;
        this.pixel = pixel;
        setSize(MenuHubScreen.WIDTH, MenuHubScreen.HEIGHT);
        setTouchable(Touchable.childrenOnly);
        labelFont = useSystemFont ? GameFonts.system(20) : font("ui/fonts/hud.ttf", 20);
        sectionFont = useSystemFont ? GameFonts.system(25) : font("ui/fonts/menu.ttf", 25);
        controlFont = useSystemFont ? GameFonts.system(19) : font("ui/fonts/menu.ttf", 19);
        content.top().left();
        content.defaults().padLeft(12f).padRight(12f);
        content.setWidth(scrollWidth - 28f);
        scrollPane = new ScrollPane(content, scrollStyle());
        scrollPane.setBounds(scrollX, scrollY, scrollWidth, scrollHeight);
        scrollPane.setScrollingDisabled(true, false);
        scrollPane.setCancelTouchFocus(false);
        scrollPane.setFadeScrollBars(false);
        scrollPane.setScrollbarsVisible(true);
        scrollPane.setOverscroll(false, false);
        addActor(scrollPane);
        SciButton reset = new SciButton("RESET DEFAULT", () -> { settings.resetDefaults(); cancelRebinding(); refresh(); });
        reset.setBounds(resetX, resetY, resetWidth, resetHeight);
        addActor(reset);
        refresh();
    }
    private ScrollPane.ScrollPaneStyle scrollStyle() {
        ScrollPane.ScrollPaneStyle style = new ScrollPane.ScrollPaneStyle();
        style.vScroll = tint(new Color(.01f, .06f, .14f, .78f));
        style.vScrollKnob = tint(new Color(.12f, .82f, 1f, .82f));
        return style;
    }
    private Drawable tint(Color color) { return new TextureRegionDrawable(new TextureRegion(pixel)).tint(color); }
    public boolean handleKeyDown(int keycode) {
        if (waitingFor == null) return false;
        if (keycode == Input.Keys.ESCAPE) { cancelRebinding(); return true; }
        settings.setKeyBinding(waitingFor, keycode);
        waitingFor = null;
        refresh();
        return true;
    }
    public boolean isWaitingForKey() { return waitingFor != null; }
    public void refreshFromSettings() { refresh(); }
    public void cancelRebinding() { if (waitingFor != null) { waitingFor = null; refresh(); } }
    public void disposeContent() { labelFont.dispose(); sectionFont.dispose(); controlFont.dispose(); }

    private void refresh() {
        float scroll = scrollPane.getScrollY();
        content.clearChildren();
        section("AUDIO");
        volume("MASTER VOLUME", settings.getMasterVolume(), settings::setMasterVolume);
        volume("MUSIC VOLUME", settings.getMusicVolume(), settings::setMusicVolume);
        volume("SFX VOLUME", settings.getSfxVolume(), settings::setSfxVolume);
        section("CONTROLS");
        key("MOVE UP", GameSettings.KeyBinding.MOVE_UP); key("MOVE DOWN", GameSettings.KeyBinding.MOVE_DOWN);
        key("MOVE LEFT", GameSettings.KeyBinding.MOVE_LEFT); key("MOVE RIGHT", GameSettings.KeyBinding.MOVE_RIGHT);
        key("SHOOT", GameSettings.KeyBinding.SHOOT); key("ABILITY", GameSettings.KeyBinding.ABILITY); key("PAUSE", GameSettings.KeyBinding.PAUSE);
        section("GAMEPLAY");
        choice("SCREEN SHAKE", settings.getScreenShake().name(), () -> { GameSettings.ScreenShake[] values = GameSettings.ScreenShake.values(); settings.setScreenShake(values[(settings.getScreenShake().ordinal() + 1) % values.length]); refresh(); });
        choice("DAMAGE FLASH", onOff(settings.isDamageFlashEnabled()), () -> { settings.setDamageFlashEnabled(!settings.isDamageFlashEnabled()); refresh(); });
        choice("AUTO FIRE", onOff(settings.isAutoFireEnabled()), () -> { settings.setAutoFireEnabled(!settings.isAutoFireEnabled()); refresh(); });
        choice("DAMAGE NUMBERS", onOff(settings.isDamageNumbersEnabled()), () -> { settings.setDamageNumbersEnabled(!settings.isDamageNumbersEnabled()); refresh(); });
        choice("CAMERA LOCK", onOff(settings.isCameraLockEnabled()), () -> { settings.setCameraLockEnabled(!settings.isCameraLockEnabled()); refresh(); });
        section("DISPLAY");
        choice("FULLSCREEN", onOff(settings.isFullscreen()), () -> { settings.setFullscreen(!settings.isFullscreen()); refresh(); });
        choice("FPS LIMIT", fps(), () -> { settings.setFpsLimit(settings.getFpsLimit() == 60 ? 120 : settings.getFpsLimit() == 120 ? GameSettings.FPS_UNLIMITED : 60); refresh(); });
        content.invalidateHierarchy();
        scrollPane.layout();
        scrollPane.setScrollY(scroll);
    }
    private void section(String text) {
        content.add(label(text, sectionFont, new Color(.38f, .9f, 1f, 1f))).colspan(2).left().padTop(14f).height(30f); content.row();
        content.add(new Divider()).colspan(2).growX().height(1f).padBottom(5f); content.row();
    }
    private void volume(String name, int value, IntSetter setter) {
        Table controls = new Table();
        Label percentage = label(value + "%", controlFont, Color.WHITE);
        Slider slider = new Slider(value / 100f, next -> { int percent = Math.round(next * 100f); setter.set(percent); percentage.setText(percent + "%"); });
        controls.add(slider).width(430f).height(30f).padRight(14f); controls.add(percentage).width(80f).left();
        row(name, controls, 540f);
    }
    private void key(String name, GameSettings.KeyBinding binding) { row(name, new SciButton(waitingFor == binding ? "PRESS KEY" : keyName(settings.getKeyBinding(binding)), () -> { waitingFor = binding; refresh(); }), 190f); }
    private void choice(String name, String value, Runnable action) { row(name, new SciButton("<  " + value + "  >", action), 230f); }
    private void row(String name, Actor control, float controlWidth) {
        content.add(label(name, labelFont, new Color(.68f, .84f, .96f, 1f))).left().width(410f).height(45f);
        content.add(control).right().width(controlWidth).height(34f).padRight(32f); content.row();
    }
    private Label label(String text, BitmapFont font, Color color) { Label label = new Label(text, new Label.LabelStyle(font, color)); label.setTouchable(Touchable.disabled); return label; }
    private String onOff(boolean value) { return value ? "ON" : "OFF"; }
    private String fps() { return settings.getFpsLimit() == GameSettings.FPS_UNLIMITED ? "UNLIMITED" : String.valueOf(settings.getFpsLimit()); }
    private String keyName(int key) { String text = Input.Keys.toString(key); return "SHIFT_LEFT".equals(text) || "SHIFT_RIGHT".equals(text) ? "SHIFT" : text; }
    private interface IntSetter { void set(int value); } private interface FloatSetter { void set(float value); }
    private class Divider extends Actor { Divider(){setTouchable(Touchable.disabled);} @Override public void draw(Batch batch,float alpha){batch.setColor(.12f,.72f,1f,.42f*alpha);batch.draw(pixel,getX(),getY(),getWidth(),1f);batch.setColor(Color.WHITE);} }
    private class Slider extends Actor {
        private float value, hover, dragging; private final FloatSetter changed;
        Slider(float value, FloatSetter changed) { this.value=value; this.changed=changed; setTouchable(Touchable.enabled); addListener(new ClickListener(){
            @Override public boolean touchDown(InputEvent event,float x,float y,int pointer,int button){boolean handled=super.touchDown(event,x,y,pointer,button);dragging=handled?1f:0f;setValue(x);return handled;}
            @Override public void touchDragged(InputEvent event,float x,float y,int pointer){setValue(x);}
            @Override public void touchUp(InputEvent event,float x,float y,int pointer,int button){dragging=0f;super.touchUp(event,x,y,pointer,button);}
            @Override public void enter(InputEvent event,float x,float y,int pointer,Actor from){hover=1f;}
            @Override public void exit(InputEvent event,float x,float y,int pointer,Actor to){hover=0f;}
        }); }
        private void setValue(float x){value=MathUtils.clamp(x/getWidth(),0f,1f);changed.set(value);}
        @Override public void draw(Batch batch,float alpha){float y=getY()+getHeight()/2f-3f,filled=getWidth()*value,knob=getX()+filled;batch.setColor(.01f,.07f,.15f,.9f*alpha);batch.draw(pixel,getX(),y,getWidth(),6f);batch.setColor(.08f,.72f,1f,.75f*alpha);batch.draw(pixel,getX(),y,filled,6f);float size=13f+3f*Math.max(hover,dragging);batch.setColor(.38f,.94f,1f,alpha);batch.draw(pixel,knob-size/2f,getY()+getHeight()/2f-size/2f,size,size);batch.setColor(Color.WHITE);}
    }
    private class SciButton extends Actor {
        private final String text; private final Runnable action; private boolean hover, pressed;
        SciButton(String text,Runnable action){this.text=text;this.action=action;setTouchable(Touchable.enabled);addListener(new ClickListener(){
            @Override public void enter(InputEvent e,float x,float y,int p,Actor f){hover=true;} @Override public void exit(InputEvent e,float x,float y,int p,Actor t){hover=false;pressed=false;}
            @Override public boolean touchDown(InputEvent e,float x,float y,int p,int b){boolean handled=super.touchDown(e,x,y,p,b);pressed=handled;return handled;} @Override public void touchUp(InputEvent e,float x,float y,int p,int b){pressed=false;super.touchUp(e,x,y,p,b);}
            @Override public void clicked(InputEvent e,float x,float y){action.run();}
        });}
        @Override public void draw(Batch batch,float alpha){batch.setColor(.02f,pressed?.06f:.11f,pressed?.12f:.22f,.9f*alpha);batch.draw(pixel,getX(),getY(),getWidth(),getHeight());batch.setColor(.13f,hover?.96f:.68f,1f,alpha);batch.draw(pixel,getX(),getY(),getWidth(),2f);batch.draw(pixel,getX(),getY()+getHeight()-2f,getWidth(),2f);controlFont.setColor(hover?Color.WHITE:new Color(.74f,.91f,1f,1f));GlyphLayout layout=new GlyphLayout(controlFont,text);controlFont.draw(batch,text,getX(),getY()+(getHeight()+layout.height)/2f,getWidth(),Align.center,false);batch.setColor(Color.WHITE);}
    }
    private BitmapFont font(String path,int size){FileHandle file=Gdx.files.internal(path);if(!file.exists())return new BitmapFont();FreeTypeFontGenerator generator=new FreeTypeFontGenerator(file);try{FreeTypeFontParameter p=new FreeTypeFontParameter();p.size=size;p.minFilter=Texture.TextureFilter.Linear;p.magFilter=Texture.TextureFilter.Linear;return generator.generateFont(p);}finally{generator.dispose();}}
}
