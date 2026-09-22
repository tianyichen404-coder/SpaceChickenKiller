package com.spacechickenkiller.game;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.Texture.TextureFilter;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator.FreeTypeFontParameter;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Array;

/** Main menu content only; MenuHubScreen owns the shared space background. */
public class MainMenuPage extends Group {
    private static final float BUTTON_EXIT_DURATION = .32f;
    private static final float BUTTON_STAGGER_DELAY = .055f;
    private static final float BUTTON_EXIT_MARGIN = 80f;
    private final MenuHubScreen hub; private final Texture pixel; private Texture normal,hover,pressed; private final BitmapFont menuFont;
    private final Array<MenuButton> menuButtons = new Array<>();
    MainMenuPage(MenuHubScreen hub){this.hub=hub;setSize(MenuHubScreen.WIDTH,MenuHubScreen.HEIGHT);setTouchable(Touchable.childrenOnly);pixel=pixel();menuFont=font("ui/fonts/menu.ttf",32);normal=tex("ui/buttons/button_normal.png");hover=tex("ui/buttons/button_hover.png");pressed=tex("ui/buttons/button_pressed.png");build();}
    private void build(){
        addButton("START GAME",true,true,()->hub.showStartGame(),568);addButton("CHARACTER",false,true,()->hub.showCharacterSelect(),488);addButton("LEVEL SELECT",false,true,()->hub.showLevelChoose(),408);addButton("SETTINGS",false,true,()->hub.showSettings(),328);addButton("EXIT",false,false,()->Gdx.app.exit(),248);
    }
    private void addButton(String t,boolean f,boolean showHoverArrow,Runnable a,float y){MenuButton b=new MenuButton(t,f,showHoverArrow,a);b.setBounds(595,y,410,64);b.captureHomePosition();menuButtons.add(b);addActor(b);}
    /** Sends only the menu choices away; MenuHubScreen owns the incoming page slide. */
    void playExitAnimation(Runnable onFinished) {
        for (int index = 0; index < menuButtons.size; index++) {
            MenuButton button = menuButtons.get(index);
            button.clearActions();
            float delay = index * BUTTON_STAGGER_DELAY;
            button.addAction(Actions.sequence(
                Actions.delay(delay),
                Actions.moveTo(-button.getWidth() - BUTTON_EXIT_MARGIN, button.homeY, BUTTON_EXIT_DURATION, Interpolation.pow3In),
                index == menuButtons.size - 1 ? Actions.run(onFinished) : Actions.run(() -> { })
            ));
        }
    }
    /** Restores exact resting coordinates before the main page is shown again. */
    void resetButtonPositions() {
        for (MenuButton button : menuButtons) {
            button.clearActions();
            button.setPosition(button.homeX, button.homeY);
        }
    }
    void disposePage(){pixel.dispose();dispose(normal);dispose(hover);dispose(pressed);menuFont.dispose();} private void dispose(Texture t){if(t!=null)t.dispose();}
    private Texture tex(String p){FileHandle f=Gdx.files.internal(p);if(!f.exists())return null;Texture t=new Texture(f);t.setFilter(TextureFilter.Linear,TextureFilter.Linear);return t;} private Texture pixel(){Pixmap p=new Pixmap(1,1,Pixmap.Format.RGBA8888);p.setColor(Color.WHITE);p.fill();Texture t=new Texture(p);p.dispose();return t;} private BitmapFont font(String p,int s){FileHandle f=Gdx.files.internal(p);if(!f.exists())return new BitmapFont();FreeTypeFontGenerator g=new FreeTypeFontGenerator(f);try{FreeTypeFontParameter q=new FreeTypeFontParameter();q.size=s;q.minFilter=TextureFilter.Linear;q.magFilter=TextureFilter.Linear;return g.generateFont(q);}finally{g.dispose();}}
    private class MenuButton extends Actor { final String text;final boolean featured,showHoverArrow;final Runnable action;boolean over,down;float h,homeX,homeY;MenuButton(String t,boolean f,boolean arrow,Runnable a){text=t;featured=f;showHoverArrow=arrow;action=a;setTouchable(Touchable.enabled);addListener(new ClickListener(){@Override public void enter(InputEvent e,float x,float y,int p,Actor f){over=true;}@Override public void exit(InputEvent e,float x,float y,int p,Actor t){over=false;down=false;}@Override public boolean touchDown(InputEvent e,float x,float y,int p,int b){boolean ok=super.touchDown(e,x,y,p,b);down=ok;return ok;}@Override public void touchUp(InputEvent e,float x,float y,int p,int b){down=false;super.touchUp(e,x,y,p,b);}@Override public void clicked(InputEvent e,float x,float y){action.run();}});}
        void captureHomePosition(){homeX=getX();homeY=getY();}
        @Override public void act(float d){super.act(d);h=MathUtils.lerp(h,over?1:0,Math.min(1,d*12));}@Override public void draw(Batch b,float a){float x=getX(),y=getY(),w=getWidth(),ht=getHeight(),scale=1+h*.028f;w*=scale;ht*=scale;x-=(w-getWidth())/2;y-=(ht-getHeight())/2;Texture s=down&&pressed!=null?pressed:(over&&hover!=null?hover:normal);if(s!=null){b.setColor(1,1,1,a);b.draw(s,x,y,w,ht);}else{b.setColor(.01f,.08f,.17f,.9f);b.draw(pixel,x,y,w,ht);b.setColor(.1f,.8f,1,featured||over?1:.6f);b.draw(pixel,x,y,w,2);b.draw(pixel,x,y+ht-2,w,2);}menuFont.setColor(Color.WHITE);GlyphLayout l=new GlyphLayout(menuFont,text);menuFont.draw(b,text,x,y+(ht+l.height)/2,w,Align.center,false);if(showHoverArrow&&h>.01f){menuFont.setColor(.7f,.95f,1,h*a);GlyphLayout ar=new GlyphLayout(menuFont,">>");menuFont.draw(b,">>",x+w-62-h*8,y+(ht+ar.height)/2,44,Align.center,false);}b.setColor(Color.WHITE);}}
}
