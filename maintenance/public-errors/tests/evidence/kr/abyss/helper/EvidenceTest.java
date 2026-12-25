package kr.abyss.helper;
import android.content.Context;import android.graphics.Bitmap;import org.json.JSONObject;import java.io.*;import java.nio.file.*;
public class EvidenceTest {
 static void check(boolean b){if(!b)throw new AssertionError();}
 static JSONObject report(long now)throws Exception{return new JSONObject().put("occurred_at",now).put("logs","Android 종료 기록");}
 public static void main(String[] a)throws Exception{
  File d=Files.createTempDirectory("nyacro-evidence-test").toFile();Context c=new Context(d);
  try{
   Evidence.begin(c);Evidence.log("다른 던전 가기");Bitmap frame=new Bitmap(800,1000);Evidence.frame(c,frame);JSONObject unaccepted=report(System.currentTimeMillis());Evidence.attach(c,unaccepted);check(!unaccepted.has("screenshot"));Evidence.accept(frame);Evidence.log("입장하기 클릭");
   long now=System.currentTimeMillis();JSONObject first=report(now);Evidence.attach(c,first);
   check(first.getString("logs").contains("입장하기 클릭"));check(first.getJSONObject("screenshot").getInt("height")==960);
   check(Evidence.exit(new android.app.ApplicationExitInfo()).contains("reason=5"));
   long deadline=System.currentTimeMillis()+3000;boolean persisted=false;
   while(System.currentTimeMillis()<deadline){File[] files=new File(d,"error-evidence-v1").listFiles((dir,n)->n.endsWith(".json"));
    if(files!=null&&files.length>0){String s=Files.readString(files[0].toPath());if(s.contains("입장하기 클릭")&&s.contains("screenshot")){persisted=true;break;}}Thread.sleep(10);}
   check(persisted);
   java.lang.reflect.Field state=Evidence.class.getDeclaredField("current");state.setAccessible(true);state.set(null,null);
   JSONObject recovered=report(now);Evidence.attach(c,recovered);check(recovered.getString("logs").contains("다른 던전 가기"));check(recovered.has("screenshot"));
   JSONObject stale=report(now+31000);Evidence.attach(c,stale);check(!stale.has("screenshot"));
   while(System.currentTimeMillis()<=now)Thread.yield();Evidence.begin(c);Evidence.log("다음 실행 시작");
   JSONObject old=report(now);Evidence.attach(c,old);check(old.getString("logs").contains("입장하기 클릭"));check(!old.getString("logs").contains("다음 실행 시작"));
   check(!Evidence.near(100,200,199));check(!Evidence.near(100,99,200));check(!Evidence.near(100,200,30201));check(Evidence.near(100,200,30200));
   System.out.println("Evidence actual Java: frame bounds, log freeze, disk recovery, stale/future rejection and run isolation passed");
  }catch(Throwable e){e.printStackTrace();System.exit(1);}System.exit(0);
 }
}
