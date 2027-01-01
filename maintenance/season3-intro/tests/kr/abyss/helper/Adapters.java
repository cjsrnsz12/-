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
class FramePixels {int color(int x,int y){return 0;}}
class Vision {
    Bitmap b;boolean hard2;String destination;FramePixels pixels;
    final List<Line> lines=new ArrayList<>();Rect bound;int selectedX;float density=.3f;
    Vision(int w,int h,String d,boolean intro){b=new Bitmap(w,h);destination=d;hard2=intro;}
    void bind(String label,Rect r){if(!"DIFFICULTY".equals(label))throw new AssertionError(label);bound=r;}
    float nativeRatio(float l,float t,float r,float b,int type){return selectedX>=l*this.b.getWidth()&&selectedX<=r*this.b.getWidth()?density:0f;}
    int nativeCol(float x,float y){return 0;}
    static String clean(String s){return s.replace(" ","");}
    void add(String label,Rect r){lines.add(new Line(r,clean(label)));}
    static class Line {
        Rect rect;String label;List<Word> words=new ArrayList<>();
        Line(Rect r,String s){rect=r;label=s;words.add(new Word(r,s));}
    }
    static class Word {Rect rect;String label;Word(Rect r,String s){rect=r;label=s;}}
}
