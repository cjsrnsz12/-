package android.graphics;
import java.util.concurrent.atomic.AtomicInteger;
public final class Bitmap {
    public interface Pixels {int color(int x,int y);}
    public final AtomicInteger singles=new AtomicInteger(), rows=new AtomicInteger();
    public final int width,height;
    public final Pixels pixels;
    public boolean mutable,recycled;
    public Bitmap(int w,int h,Pixels p){width=w;height=h;pixels=p;}
    public int getWidth(){return width;}
    public int getHeight(){return height;}
    public boolean isMutable(){return mutable;}
    public boolean isRecycled(){return recycled;}
    void valid(int x,int y){if(recycled)throw new IllegalStateException("recycled");if(x<0||y<0||x>=width||y>=height)throw new IllegalArgumentException("bounds");}
    public int getPixel(int x,int y){valid(x,y);singles.incrementAndGet();return pixels.color(x,y);}
    public void getPixels(int[] out,int offset,int stride,int x,int y,int w,int h){
        valid(x,y);valid(x+w-1,y+h-1);rows.incrementAndGet();
        for(int j=0;j<h;j++)for(int i=0;i<w;i++)out[offset+j*stride+i]=pixels.color(x+i,y+j);
    }
}
