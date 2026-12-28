package kr.abyss.helper;
import android.content.Context;
import android.util.AtomicFile;
import java.io.*;
import java.nio.charset.StandardCharsets;

/** Bounded local text only. Never uploads, suppresses a fatal crash, or replaces Android's handler. */
public final class CrashJournal {
    private static Context context;
    private static Thread.UncaughtExceptionHandler installed;
    private static final int MAX=12000;
    static String describe(Throwable error){
        StringWriter out=new StringWriter();PrintWriter writer=new PrintWriter(out);
        // Bound formatting by frame count, depth and message length, even for malformed/cyclic causes.
        java.util.IdentityHashMap<Throwable,Boolean> seen=new java.util.IdentityHashMap<>();
        for(int depth=0;error!=null&&depth<4&&!seen.containsKey(error);depth++,error=error.getCause()){
            seen.put(error,true);String message=String.valueOf(error.getMessage());
            writer.println(error.getClass().getName()+": "+message.substring(0,Math.min(1000,message.length())));
            StackTraceElement[] trace=error.getStackTrace();
            for(int i=0;i<Math.min(35,trace.length);i++)writer.println("  at "+trace[i]);
        }
        writer.flush();return PublicErrors.scrub(out.toString(),MAX);
    }
    public static synchronized void install(Context c){
        context=c.getApplicationContext();if(context==null)context=c;
        try{File old=file(context);if(old.exists()&&System.currentTimeMillis()-old.lastModified()>86400000L)new AtomicFile(old).delete();}catch(RuntimeException ignored){}
        if(installed!=null&&Thread.getDefaultUncaughtExceptionHandler()==installed)return;
        Thread.UncaughtExceptionHandler previous=Thread.getDefaultUncaughtExceptionHandler();
        installed=(thread,error)->{
            record(context,error);
            if(previous!=null)previous.uncaughtException(thread,error);
            else {android.os.Process.killProcess(android.os.Process.myPid());System.exit(10);}
        };
        Thread.setDefaultUncaughtExceptionHandler(installed);
    }
    private static File file(Context c){return new File(c.getFilesDir(),"last-java-failure-v1.txt");}
    public static void record(Context c,Throwable error){
        try{save(file(c),System.currentTimeMillis(),describe(error));}catch(Exception|OutOfMemoryError ignored){}
    }
    static synchronized void save(File path,long time,String text)throws IOException{
        AtomicFile target=new AtomicFile(path);FileOutputStream out=null;
        try{out=target.startWrite();out.write((time+"\n"+PublicErrors.scrub(text,MAX)).getBytes(StandardCharsets.UTF_8));target.finishWrite(out);}
        catch(IOException|RuntimeException e){if(out!=null)target.failWrite(out);throw e;}
    }
    static synchronized String read(File path,long happened,long started){
        try(FileInputStream in=new AtomicFile(path).openRead()){
            ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] block=new byte[1024];int count;
            while((count=in.read(block))!=-1){if(out.size()+count>MAX*4+100)throw new IOException();out.write(block,0,count);}
            String value=out.toString("UTF-8");int split=value.indexOf('\n');if(split<1)return "";
            long time=Long.parseLong(value.substring(0,split));
            if(time<started||time>happened||happened-time>30000)return "";
            return "\n[Java 예외 기록]\n"+PublicErrors.scrub(value.substring(split+1),MAX);
        }catch(Exception ignored){return "";}
    }
    public static String recent(Context c,long happened,long started){return read(file(c),happened,started);}
}
