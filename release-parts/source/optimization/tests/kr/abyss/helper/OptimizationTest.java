package kr.abyss.helper;
import android.graphics.Bitmap;
import android.hardware.HardwareBuffer;
import java.lang.reflect.*;
import java.util.*;

public final class OptimizationTest {
    static int checks;
    static void ok(boolean b){checks++;if(!b)throw new AssertionError("check "+checks);}
    static ScreenGeometry.Pixels pixels(Bitmap b,boolean cached,int[] mask){
        return new ScreenGeometry.Pixels(){
            public int width(){return b.getWidth();}public int height(){return b.getHeight();}
            public int color(int x,int y){
                if(mask!=null&&x>=mask[0]&&x<mask[2]&&y>=mask[1]&&y<mask[3])return 0xff000000;
                return cached?GeometryRows.color(b,x,y):b.getPixel(x,y);
            }
        };
    }
    static Bitmap image(int w,int h,int left,int right){
        return new Bitmap(w,h,(x,y)->x<left||x>=right?0xff000000:0xff283e65);
    }
    static int[][] compare(Bitmap b,int l,int t,int r,int bottom,int[] mask)throws Exception{
        ScreenGeometry old=ScreenGeometry.detect(pixels(b,false,mask),l,t,r,bottom);
        int oldCalls=b.singles.get();b.singles.set(0);b.rows.set(0);
        ScreenGeometry next=ScreenGeometry.detect(pixels(b,true,mask),l,t,r,bottom);
        ok(old==null?next==null:old.same(next));
        if(old!=null){ok(old.sameWindow(l,t,r,bottom));ok(next.sameWindow(l,t,r,bottom));}
        ok(b.rows.get()<=25);
        return new int[][]{{oldCalls,b.singles.get(),b.rows.get()}};
    }
    static int[][] cache()throws Exception{
        Field f=GeometryRows.class.getDeclaredField("LOCAL");f.setAccessible(true);
        Object c=((ThreadLocal<?>)f.get(null)).get();f=c.getClass().getDeclaredField("rows");f.setAccessible(true);
        return (int[][])f.get(c);
    }
    public static void main(String[] args)throws Exception{
        Bitmap a=image(2560,1600,900,1660);
        int[] calls=compare(a,0,0,2560,1600,null)[0];ok(calls[0]>5000);ok(calls[1]==0);ok(calls[2]==25);
        System.out.println("2560x1600 black-border sample: getPixel "+calls[0]+" -> "+calls[1]+", getPixels="+calls[2]);
        int[][] before=cache().clone();
        compare(image(2560,1600,900,1660),0,0,2560,1600,null);
        int[][] after=cache();for(int i=0;i<25;i++)ok(before[i]==after[i]);
        compare(image(2560,1600,900,1600),200,50,2300,1550,new int[]{0,0,200,300});
        compare(image(1600,2560,0,1600),0,0,1600,2560,null);
        compare(image(2560,1600,0,2560),0,0,2560,1600,null);
        compare(image(2560,1600,0,0),0,0,2560,1600,null);
        compare(image(2560,1600,600,2560),0,0,2560,1600,null);
        compare(image(4096,2400,1500,2596),0,0,4096,2400,null);
        compare(image(5000,2400,1900,3100),0,0,5000,2400,null);
        compare(image(100,200,0,100),0,0,90,200,null);
        // Many random samples / distinct frames and widths cannot reuse old pixel values.
        Random rnd=new Random(78);
        for(int k=0;k<20;k++){
            int seed=rnd.nextInt();Bitmap b=new Bitmap(100+k*9,300,(x,y)->seed^x*191+y*43);
            for(int i=0;i<150;i++){int x=rnd.nextInt(b.width),y=rnd.nextInt(b.height);ok(GeometryRows.color(b,x,y)==b.pixels.color(x,y));}
        }
        Bitmap mutable=image(200,400,0,200);mutable.mutable=true;
        GeometryRows.color(mutable,3,7);GeometryRows.color(mutable,4,7);ok(mutable.singles.get()==2&&mutable.rows.get()==0);
        Bitmap recycled=image(200,400,0,200);GeometryRows.color(recycled,3,7);recycled.recycled=true;
        try{GeometryRows.color(recycled,3,7);throw new AssertionError();}catch(IllegalStateException expected){checks++;}
        Bitmap edge=image(200,400,0,200);
        try{GeometryRows.color(edge,-1,0);throw new AssertionError();}catch(IllegalArgumentException expected){checks++;}
        for(int i=0;i<26;i++)GeometryRows.color(edge,1,i);ok(edge.rows.get()==25&&edge.singles.get()==1);
        java.util.concurrent.atomic.AtomicReference<Throwable> threadError=new java.util.concurrent.atomic.AtomicReference<>();
        Thread t=new Thread(()->{for(int i=0;i<26;i++)if(GeometryRows.color(edge,1,i)!=edge.pixels.color(1,i))throw new AssertionError();});
        t.setUncaughtExceptionHandler((thread,error)->threadError.set(error));t.start();t.join();ok(threadError.get()==null&&edge.rows.get()==50);
        for(int bits=0;bits<8;bits++){
            MacroService s=new MacroService();s.running=(bits&1)!=0;s.destroyed=(bits&2)!=0;s.generation=(bits&4)!=0?9:8;
            HardwareBuffer h=new HardwareBuffer();boolean valid=s.running&&!s.destroyed&&s.generation==9;
            ok(CaptureFreshness.keep(s,9,h)==valid);ok(h.closed==(valid?0:1));ok(s.finished==(valid?0:1));
        }
        MacroService s=new MacroService();HardwareBuffer h=new HardwareBuffer();h.fail=true;
        try{CaptureFreshness.keep(s,9,h);throw new AssertionError();}catch(IllegalStateException expected){ok(s.finished==1&&h.closed==1);}
        System.out.println("OptimizationTest: "+checks+" checks passed");
    }
}
