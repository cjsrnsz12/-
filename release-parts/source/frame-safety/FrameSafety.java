package kr.abyss.helper;
import android.graphics.Bitmap;

/** Main-thread frame failure boundary: stop actions and report locally, always release the lease. */
public final class FrameSafety {
    public static void recover(MacroService service,Bitmap frame,RuntimeException failure){
        CrashJournal.record(service,failure);
        try{
            Evidence.log("[화면 전환 예외]\n"+CrashJournal.describe(failure));
            if(!service.destroyed&&service.running)service.stopError("화면 전환 처리 오류 · "+failure.getClass().getSimpleName());
        }catch(RuntimeException secondary){
            CrashJournal.record(service,secondary);
            service.running=false;
        }finally{
            try{service.finishCapture(frame);}catch(RuntimeException cleanup){CrashJournal.record(service,cleanup);}
            service.busy=false;
        }
    }
}
