package kr.abyss.helper;
import android.content.SharedPreferences;
import android.graphics.*;
import android.widget.LinearLayout;
import java.util.*;
import java.util.function.IntConsumer;

class MainActivity {
    SharedPreferences prefs;Runnable open;String shown,title;String[] choices;int index;IntConsumer selected;
    void row(LinearLayout parent,String label,String value,Runnable action){shown=value;open=action;}
    void choose(String t,String[] labels,int i,IntConsumer action){title=t;choices=labels;index=i;selected=action;}
}
class FramePixels {
    java.util.function.IntBinaryOperator sample=(x,y)->0;
    public int color(int x,int y){return sample.applyAsInt(x,y);}
}
class Vision {
    Bitmap b;boolean hard2;String destination;FramePixels pixels=new FramePixels();
    boolean rawPixels;FrameColors colors=new FrameColors();
    final List<Line> lines=new ArrayList<>();Rect bound;int selectedX;float density=.3f;
    final Map<String,Rect> points=new HashMap<>();
    Vision(int w,int h,String d,boolean intro){b=new Bitmap(w,h);destination=clean(d);hard2=intro;}
    void bind(String label,Rect r){points.put(label,r);if("DIFFICULTY".equals(label))bound=r;}
    float nativeRatio(float l,float t,float r,float b,int type){
        if(!rawPixels)return selectedX>=l*this.b.getWidth()&&selectedX<=r*this.b.getWidth()?density:0f;
        int total=0,hits=0;
        for(float y=t;y<b;y+=.002f)for(float x=l;x<r;x+=.003f){
            int px=Math.max(0,Math.min(this.b.getWidth()-1,(int)(x*this.b.getWidth())));
            int py=Math.max(0,Math.min(this.b.getHeight()-1,(int)(y*this.b.getHeight())));
            total++;if(colors.matches(pixels.color(px,py),type))hits++;
        }
        return total==0?0f:(float)hits/total;
    }
    int nativeCol(float x,float y){
        return rawPixels?pixels.color(Math.max(0,Math.min(b.getWidth()-1,(int)(x*b.getWidth()))),Math.max(0,Math.min(b.getHeight()-1,(int)(y*b.getHeight())))):0;
    }
    static String clean(String s){return s.replace(" ","");}
    void add(String label,Rect r){lines.add(new Line(r,clean(label)));}
    static class Line {
        Rect rect;String label;List<Word> words=new ArrayList<>();
        Line(Rect r,String s){rect=r;label=s;words.add(new Word(r,s));}
    }
    static class Word {Rect rect;String label;Word(Rect r,String s){rect=r;label=s;}}
}
