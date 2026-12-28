package kr.abyss.helper;
public class MacroService extends android.content.Context {
 boolean running=true,destroyed,busy=true,failStop,failCleanup;int stops,releases;
 public MacroService(java.io.File dir){super(dir);}
 void stopError(String reason){stops++;if(failStop)throw new IllegalStateException("stop UI");running=false;}
 void finishCapture(android.graphics.Bitmap b){releases++;if(failCleanup)throw new IllegalStateException("cleanup");}
}
