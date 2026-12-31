package android.hardware;
public final class HardwareBuffer implements AutoCloseable {
    public int closed;public boolean fail;
    public void close(){closed++;if(fail)throw new IllegalStateException("close failed");}
}
