package kr.abyss.helper;

final class LearnRing {
    static boolean gold(int p) {
        int r=p>>16&255, g=p>>8&255;
        return r>=180 && .65*r<=g && g<=.94*r && (p&255)<g*.55;
    }
    static int locate(int[] pixels,boolean[] danger) {
        int n=0,l=41,t=41,r=0,b=0;
        for(int j=0;j<1681;j++) if(gold(pixels[j])) {
            int x=j%41,y=j/41;
            n++;l=Math.min(l,x);r=Math.max(r,x);t=Math.min(t,y);b=Math.max(b,y);
        }
        double a=(r-l)*.5,h=(b-t)*.5,x=(l+r)*.5,y=(t+b)*.5;
        if(n<15||n>180||a<4||a>13||h<.48*a||h>1.1*a)return -1;
        int sectors=0;
        for(int j=0;j<1681;j++) if(gold(pixels[j])) {
            double dx=(j%41-x)/a,dy=(j/41-y)/h,d=Math.hypot(dx,dy);
            if(d<.57||d>1.25)return -1;
            sectors|=1<<((int)((Math.atan2(dy,dx)+Math.PI)*6/Math.PI)%12);
        }
        x-=20;y-=20;
        if(Integer.bitCount(sectors)<10||Math.hypot(x,y)<2)return -1;
        for(int k=1;k<=20;k++){
            int cx=20+(int)Math.rint(x*k/20),cy=20+(int)Math.rint(y*k/20);
            for(int u=-1;u<=1;u++)for(int v=-1;v<=1;v++)
                if(danger[41*(cy+v)+cx+u])return -1;
        }
        return ((int)Math.rint(Math.atan2(x,-y)*4/Math.PI)+8)%8;
    }
}
