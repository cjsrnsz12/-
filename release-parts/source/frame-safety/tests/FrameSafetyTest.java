package kr.abyss.helper;
import java.io.*;import java.nio.file.*;import org.json.JSONObject;
public class FrameSafetyTest {
 static void check(boolean b){if(!b)throw new AssertionError();}
 public static void main(String[] a)throws Exception{
  File dir=Files.createTempDirectory("frame-safety").toFile();MacroService service=new MacroService(dir);
  long now=System.currentTimeMillis();File journal=new File(dir,"last-java-failure-v1.txt");
  CrashJournal.save(journal,now,"NullPointerException at result callback password=private-secret");
  check(CrashJournal.read(journal,now+10,now-1).contains("NullPointerException"));
  check(!CrashJournal.read(journal,now+10,now-1).contains("private-secret"));
  check(CrashJournal.read(journal,now-1,0).isEmpty());check(CrashJournal.read(journal,now+30001,0).isEmpty());check(CrashJournal.read(journal,now+10,now+1).isEmpty());
  FrameSafety.recover(service,new android.graphics.Bitmap(800,1000),new NullPointerException("clear callback"));
  check(!service.running&&!service.busy&&service.stops==1&&service.releases==1);
  MacroService broken=new MacroService(dir);broken.failStop=true;broken.failCleanup=true;
  FrameSafety.recover(broken,null,new IllegalArgumentException("stroke"));
  check(!broken.running&&!broken.busy&&broken.releases==1);
  Thread.UncaughtExceptionHandler previous=Thread.getDefaultUncaughtExceptionHandler();int[] delegated={0};
  try{
   Thread.setDefaultUncaughtExceptionHandler((t,e)->delegated[0]++);CrashJournal.install(service);
   Thread.UncaughtExceptionHandler installed=Thread.getDefaultUncaughtExceptionHandler();CrashJournal.install(service);
   check(installed==Thread.getDefaultUncaughtExceptionHandler());installed.uncaughtException(Thread.currentThread(),new IllegalStateException("native callback test"));check(delegated[0]==1);
   JSONObject report=new JSONObject().put("occurred_at",System.currentTimeMillis()).put("logs","Android exit");Evidence.attach(service,report);check(report.getString("logs").contains("native callback test"));
  }finally{Thread.setDefaultUncaughtExceptionHandler(previous);}
  RuntimeException giant=new RuntimeException("x".repeat(30000));check(CrashJournal.describe(giant).length()<=12000);
  System.out.println("Frame safety: bounded/redacted journal, time/run isolation, stop+release on callback exception, cleanup failure, handler delegation, report attachment passed");System.exit(0);
 }
}
