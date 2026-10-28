package com.spacechickenkiller.game;
import com.badlogic.gdx.*;
import com.badlogic.gdx.backends.lwjgl3.*;
import com.badlogic.gdx.scenes.scene2d.*;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.audio.Sound;
import java.lang.reflect.Field;
public class RogueRenderSmoke {
 public static void main(String[] args) {
  Lwjgl3ApplicationConfiguration c=new Lwjgl3ApplicationConfiguration();
  c.setWindowedMode(1600,900); c.setForegroundFPS(60);
  new Lwjgl3Application(new Main(){
   int frame,step; MenuHubScreen hub;
   String[] choices={"START GAME","CHARACTER","GAME MODE","SETTINGS","EXIT"};
   Object field(Object o,String n)throws Exception {Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);return f.get(o);}
   Actor find(Group g,String label)throws Exception {
    for(Actor a:g.getChildren()){
     if(a.getClass().getSimpleName().equals("MenuButton") && field(a,"text").equals(label))return a;
     if(a instanceof Group){Actor b=find((Group)a,label);if(b!=null)return b;}
    }return null;
   }
   public void render(){
    super.render();frame++;
    if(frame%120!=0)return;
    try{
     if(step==0){hub=(MenuHubScreen)getScreen();Sound s=(Sound)field(hub,"uiClick");if(s==null||s.play(0f)<0)throw new AssertionError("Audio load/play failed");}
     Stage stage=(Stage)field(hub,"stage");
     if(step%2==0){
      if(field(hub,"currentPage")!=field(hub,"mainPage"))throw new AssertionError("Not at main");
      Actor a=find(stage.getRoot(),choices[step/2]);if(a==null)throw new AssertionError("Button missing");
      Vector2 p=a.localToStageCoordinates(new Vector2(a.getWidth()/2,a.getHeight()/2));stage.stageToScreenCoordinates(p);
      Gdx.input.getInputProcessor().touchDown((int)p.x,(int)p.y,0,0);
      Gdx.input.getInputProcessor().touchUp((int)p.x,(int)p.y,0,0);
      if(step==8)System.out.println("UI_CLICK_SMOKE_OK: audio load/play, five buttons, four submenu/ESC returns");
     }else{
      if(field(hub,"currentPage")==field(hub,"mainPage"))throw new AssertionError("Navigation failed");
      Gdx.input.getInputProcessor().keyDown(Input.Keys.ESCAPE);
     }step++;
    }catch(Exception e){throw new RuntimeException(e);}
   }
  },c);
 }
}
