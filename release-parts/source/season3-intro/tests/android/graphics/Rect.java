package android.graphics;
public class Rect {
    public int left,top,right,bottom;
    public Rect(int l,int t,int r,int b){left=l;top=t;right=r;bottom=b;}
    public Rect(Rect r){this(r.left,r.top,r.right,r.bottom);}
    public int centerX(){return (left+right)/2;}
    public int centerY(){return (top+bottom)/2;}
    public void union(Rect r){left=Math.min(left,r.left);right=Math.max(right,r.right);top=Math.min(top,r.top);bottom=Math.max(bottom,r.bottom);}
}
