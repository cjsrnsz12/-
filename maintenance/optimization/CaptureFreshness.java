package kr.abyss.helper;

import android.hardware.HardwareBuffer;

/** No bitmap exists at this point; obsolete captures still release the capture slot. */
final class CaptureFreshness {
    static boolean keep(MacroService service,int generation,HardwareBuffer buffer){
        if(!service.destroyed&&service.running&&service.generation==generation)return true;
        try{buffer.close();}finally{service.finishCapture(null);}
        return false;
    }
}
