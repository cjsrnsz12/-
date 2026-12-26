package kr.abyss.helper;
import android.content.*;
import android.net.Uri;
import android.os.*;
import android.provider.MediaStore;
import android.widget.Toast;
import org.json.*;
import java.io.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;

/** User-triggered local ZIP export to scoped Downloads, without a storage permission. */
public final class ErrorDownload {
    private static final ExecutorService IO=Executors.newSingleThreadExecutor();
    private static final Handler MAIN=new Handler(Looper.getMainLooper());
    private static final AtomicBoolean BUSY=new AtomicBoolean();
    static String write(Context c,JSONObject report)throws Exception{
        String name=ErrorZip.filename(report);ContentResolver resolver=c.getContentResolver();Uri uri=null;
        try{
            ContentValues values=new ContentValues();
            values.put(MediaStore.MediaColumns.DISPLAY_NAME,name);values.put(MediaStore.MediaColumns.MIME_TYPE,"application/zip");
            values.put(MediaStore.MediaColumns.RELATIVE_PATH,Environment.DIRECTORY_DOWNLOADS+"/냐크로");
            values.put(MediaStore.MediaColumns.IS_PENDING,1);
            uri=resolver.insert(MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY),values);
            if(uri==null)throw new IOException("다운로드 위치를 만들지 못했습니다.");
            try(OutputStream out=resolver.openOutputStream(uri,"w")){
                if(out==null)throw new IOException("다운로드 파일을 열지 못했습니다.");ErrorZip.write(report,out);
            }
            ContentValues ready=new ContentValues();ready.put(MediaStore.MediaColumns.IS_PENDING,0);
            if(resolver.update(uri,ready,null,null)<1)throw new IOException("다운로드 완료를 저장하지 못했습니다.");
            return name;
        }catch(Exception e){if(uri!=null)try{resolver.delete(uri,null,null);}catch(Exception ignored){}throw e;}
    }
    public static void save(Context context,JSONObject report){
        Context c=context.getApplicationContext();
        if(!BUSY.compareAndSet(false,true)){Toast.makeText(c,"오류 파일을 저장 중입니다.",Toast.LENGTH_SHORT).show();return;}
        final JSONObject frozen;
        try{frozen=new JSONObject(report.toString());}catch(Exception e){BUSY.set(false);return;}
        Toast.makeText(c,"오류 파일을 다운로드합니다.",Toast.LENGTH_SHORT).show();
        IO.execute(()->{
            String name=null;try{name=write(c,frozen);}catch(Exception ignored){}
            final String saved=name;
            MAIN.post(()->{BUSY.set(false);Toast.makeText(c,saved==null?"저장하지 못했습니다. 저장 공간을 확인한 뒤 다시 시도해 주세요.":"다운로드/냐크로/"+saved+" 저장 완료",Toast.LENGTH_LONG).show();});
        });
    }
}
