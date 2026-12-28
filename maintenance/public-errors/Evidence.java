package kr.abyss.helper;

import android.app.ApplicationExitInfo;
import android.content.Context;
import android.graphics.Bitmap;
import android.os.SystemClock;
import android.util.AtomicFile;
import android.util.Base64;
import org.json.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.concurrent.*;

/** Local, bounded, per-run evidence. No new capture permission or network operation. */
public final class Evidence {
    private static final ExecutorService DISK=Executors.newSingleThreadExecutor();
    private static State current;
    private static State pending;
    private static State candidateRun;
    private static java.lang.ref.WeakReference<Bitmap> candidateFrame;
    private static JSONObject candidatePhoto;
    private static boolean writing;
    private static final class State {
        final File file; final long started;
        String logs=""; JSONObject photo; long lastFrame;
        State(File f,long time){file=f;started=time;}
        State copy(){State s=new State(file,started);s.logs=logs;s.photo=photo;return s;}
    }
    private static File directory(Context c){return new File(c.getFilesDir(),"error-evidence-v1");}
    public static synchronized void begin(Context c){
        try{
            File d=directory(c);d.mkdirs();long now=System.currentTimeMillis();
            File[] files=d.listFiles((dir,name)->name.endsWith(".json"));
            if(files!=null){Arrays.sort(files,Comparator.comparing(File::getName).reversed());for(int i=0;i<files.length;i++)if(i>=2||now-files[i].lastModified()>86400000L)new AtomicFile(files[i]).delete();}
            current=new State(new File(d,now+"-"+UUID.randomUUID()+".json"),now);candidatePhoto=null;candidateFrame=null;candidateRun=null;schedule();
        }catch(Exception|OutOfMemoryError ignored){}
    }
    public static synchronized void log(String message){
        try{
            if(current==null)return;
            String stamp=new SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS",Locale.ROOT).format(new Date());
            current.logs=PublicErrors.scrub(current.logs+stamp+"  "+message+"\n",28000);schedule();
        }catch(Exception|OutOfMemoryError ignored){}
    }
    /** Called by the capture worker with the cropped/masked game-only analysis bitmap. */
    public static void frame(Context c,Bitmap source){
        State state;long now=System.currentTimeMillis();
        synchronized(Evidence.class){candidatePhoto=null;candidateFrame=null;candidateRun=null;state=current;if(state==null||now-state.lastFrame<3000)return;state.lastFrame=now;}
        Bitmap small=null;
        try{
            float scale=Math.min(1f,960f/Math.max(source.getWidth(),source.getHeight()));
            small=Bitmap.createScaledBitmap(source,Math.max(1,Math.round(source.getWidth()*scale)),Math.max(1,Math.round(source.getHeight()*scale)),true);
            ByteArrayOutputStream out=new ByteArrayOutputStream();
            for(int quality:new int[]{65,50,35}){out.reset();if(!small.compress(Bitmap.CompressFormat.JPEG,quality,out))return;if(out.size()<=131072)break;}
            if(out.size()>131072)return;
            JSONObject photo=new JSONObject().put("mime","image/jpeg").put("data",Base64.encodeToString(out.toByteArray(),Base64.NO_WRAP))
                .put("width",small.getWidth()).put("height",small.getHeight()).put("captured_at",Long.toString(now)).put("relation","last_game_frame");
            synchronized(Evidence.class){if(current!=state)return;candidateRun=state;candidateFrame=new java.lang.ref.WeakReference<>(source);candidatePhoto=photo;}
        }catch(Exception|OutOfMemoryError ignored){}
        finally{if(small!=null&&small!=source)small.recycle();}
    }
    /** Called only after the existing foreground, geometry, session and gesture-frame gates pass. */
    public static synchronized void accept(Bitmap source){
        try{if(current==candidateRun&&current!=null&&candidateFrame!=null&&candidateFrame.get()==source&&candidatePhoto!=null){
            current.photo=candidatePhoto;candidatePhoto=null;candidateFrame=null;candidateRun=null;schedule();
        }}catch(Exception|OutOfMemoryError ignored){}
    }
    private static synchronized void schedule(){
        pending=current.copy();if(writing)return;writing=true;
        DISK.execute(()->{
            while(true){State s;synchronized(Evidence.class){s=pending;pending=null;if(s==null){writing=false;return;}}
                AtomicFile file=new AtomicFile(s.file);FileOutputStream out=null;
                try{
                    JSONObject j=new JSONObject().put("started",s.started).put("logs",s.logs);
                    if(s.photo!=null)j.put("screenshot",s.photo);
                    out=file.startWrite();out.write(j.toString().getBytes(StandardCharsets.UTF_8));file.finishWrite(out);
                }catch(Exception|OutOfMemoryError e){if(out!=null)file.failWrite(out);}
            }
        });
    }
    /** Exact exit category/status, never unparsed binary tombstones. */
    public static String exit(ApplicationExitInfo info){
        try{return "Android 종료 기록 · reason="+info.getReason()+" · status="+info.getStatus()+"\n"+PublicErrors.scrub(info.getDescription(),2000);}
        catch(Exception e){return "Android 종료 기록 · 상세 사유 없음";}
    }
    static boolean near(long started,long captured,long happened){return started<=captured&&captured<=happened&&happened-captured<=30000;}
    /** Freezes the correct run's evidence into the existing pending report, before consent. */
    public static void attach(Context c,JSONObject report){
        try{
            long happened=report.optLong("occurred_at");JSONObject chosen=null;long started=0;
            synchronized(Evidence.class){
                if(current!=null&&current.started<=happened){chosen=new JSONObject().put("started",current.started).put("logs",current.logs);if(current.photo!=null)chosen.put("screenshot",current.photo);started=current.started;}
            }
            File[] files=directory(c).listFiles((d,n)->n.endsWith(".json"));
            if(files!=null)for(File f:files){
                if(f.length()>400000)continue;
                try(FileInputStream in=new AtomicFile(f).openRead()){
                    ByteArrayOutputStream data=new ByteArrayOutputStream();byte[] block=new byte[4096];int n;
                    while((n=in.read(block))!=-1){if(data.size()+n>400000)throw new IOException();data.write(block,0,n);}
                    JSONObject j=new JSONObject(new String(data.toByteArray(),StandardCharsets.UTF_8));long t=j.optLong("started");
                    if(t>started&&t<=happened){chosen=j;started=t;}
                }catch(Exception ignored){}
            }
            String explanation=report.optString("logs")+CrashJournal.recent(c,happened,started);
            if(chosen!=null&&happened-started<=86400000L){
                report.put("logs",PublicErrors.scrub(chosen.optString("logs")+"\n[종료 정보]\n"+explanation,32000));
                JSONObject photo=chosen.optJSONObject("screenshot");
                if(photo!=null&&near(started,photo.optLong("captured_at"),happened))report.put("screenshot",new JSONObject(photo.toString()));
            }else if(!explanation.equals(report.optString("logs")))report.put("logs",PublicErrors.scrub(explanation,32000));
        }catch(Exception|OutOfMemoryError ignored){}
    }
}
