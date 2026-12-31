package kr.abyss.helper;

import android.graphics.Bitmap;
import java.lang.ref.WeakReference;
import java.util.Arrays;

/** Worker-local row cache for the immutable screenshot used only by geometry detection. */
final class GeometryRows {
    private static final int MAX_ROWS=25, MAX_WIDTH=4096;
    private static final ThreadLocal<Cache> LOCAL=ThreadLocal.withInitial(Cache::new);
    private static final class Cache {
        WeakReference<Bitmap> source=new WeakReference<>(null);
        final int[][] rows=new int[MAX_ROWS][];
        final int[] ys=new int[MAX_ROWS];
        int width,count;
        int read(Bitmap b,int x,int y){
            int w=b.getWidth();
            // Preserve Bitmap's errors and avoid caching mutable or oversized inputs.
            if(b.isRecycled()||b.isMutable()||w<1||w>MAX_WIDTH||x<0||x>=w||y<0||y>=b.getHeight())
                return b.getPixel(x,y);
            if(source.get()!=b){
                source=new WeakReference<>(b);count=0;
                if(width!=w){Arrays.fill(rows,null);width=w;}
            }
            for(int i=0;i<count;i++)if(ys[i]==y)return rows[i][x];
            if(count==MAX_ROWS)return b.getPixel(x,y);
            int[] row=rows[count];
            if(row==null)row=rows[count]=new int[w];
            b.getPixels(row,0,w,0,y,w,1);
            ys[count]=y;count++;
            return row[x];
        }
    }
    static int color(Bitmap b,int x,int y){return LOCAL.get().read(b,x,y);}
}
