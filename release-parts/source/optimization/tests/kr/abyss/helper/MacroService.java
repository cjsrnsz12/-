package kr.abyss.helper;
class MacroService {
    boolean running,destroyed;int generation,finished;boolean fail;
    void finishCapture(android.graphics.Bitmap b){if(b!=null)throw new AssertionError();finished++;if(fail)throw new IllegalStateException("finish failed");}
}
