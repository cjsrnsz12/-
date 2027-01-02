package kr.abyss.helper;

import android.graphics.Rect;

/** Detect a bright purple outline around an OCR-confirmed difficulty label, not purple fill. */
final class Season3Selection {
    static boolean purple(Vision vision,Rect label){
        int width=vision.b.getWidth(),height=vision.b.getHeight();
        int h=label.bottom-label.top,w=label.right-label.left;
        if(h<6||h>height*.05f||w<4||label.left<0||label.right>width||label.top<0||label.bottom>height)return false;
        int gap=Math.max(2,Math.round(h*.20f));
        int step=Math.max(1,Math.round(h*.07f));
        int near=Math.max(1,Math.round(h*.20f)),far=Math.round(h*1.65f);
        int top=0,bottom=0;
        for(int i=1;i<=5;i++){
            int x=label.left+w*i/6;
            if(edge(vision,x,Math.max(gap,label.top-far),label.top-near,gap,step))top++;
            if(edge(vision,x,label.bottom+near,Math.min(height-gap-1,label.bottom+far),gap,step))bottom++;
        }
        return top>=3&&bottom>=3;
    }
    private static boolean edge(Vision v,int x,int first,int last,int gap,int step){
        for(int y=first;y<=last;y+=step){
            int c=v.pixels.color(x,y),r=c>>16&255,g=c>>8&255,b=c&255;
            if(b<150||r<65||b-r<35||b-g<50)continue;
            int outside=v.pixels.color(x,y-gap)&255,inside=v.pixels.color(x,y+gap)&255;
            if(b-Math.max(outside,inside)>=32)return true;
        }
        return false;
    }
}
