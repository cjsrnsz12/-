package kr.abyss.helper;

import android.graphics.Rect;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import java.io.File;
import java.util.function.IntBinaryOperator;

/** Actual screenshot pixels; OCR boxes are controlled, so this does not claim ML Kit/device validation. */
public final class SelectionTest {
    static int checks;
    static void ok(boolean b){checks++;if(!b)throw new AssertionError("selection check "+checks);}
    static final String[] DUNGEONS={"해저에 버려진 신전","환영의 닻","진홍의 요람"};
    static Vision photo(BufferedImage image,int w,boolean intro,int shift){
        float scale=(float)w/image.getWidth();int h=Math.round(image.getHeight()*scale);
        Vision v=new Vision(w,h,DUNGEONS[0],intro);v.rawPixels=true;
        v.add("입문",box(72,292+shift,116,315+shift,scale));
        v.add("어려움",box(173,290,243,316,scale));
        v.pixels.sample=(x,y)->image.getRGB(Math.min(image.getWidth()-1,(int)(x/scale)),Math.min(image.getHeight()-1,(int)(y/scale)));
        return v;
    }
    static Rect box(int l,int t,int r,int b,float scale){return new Rect(Math.round(l*scale),Math.round(t*scale),Math.round(r*scale),Math.round(b*scale));}
    static Engine.Facts detail(Vision v){
        Engine.Facts f=new Engine.Facts();AbyssDifficultyVision.read(v,f);
        f.detail=true;f.together=true;f.encounterLabel=true;f.encounterKnown=true;f.encounter=true;f.enter=true;
        return f;
    }
    static Vision synthetic(int h,boolean intro,int style){
        int width=800,height=1200;Vision v=new Vision(width,height,DUNGEONS[0],intro);v.rawPixels=true;
        Rect a=new Rect(70,225,70+h*2,225+h),b=new Rect(260,225,260+h*3,225+h);
        v.add("입문",a);v.add("어려움",b);
        Rect chip=intro?a:b;
        int top=chip.top-Math.round(h*.75f),bottom=chip.bottom+Math.round(h*.75f),thick=Math.max(1,Math.round(h*.12f));
        v.pixels.sample=(x,y)->{
            int purple=0xff7a56e6,bg=0xff543677;
            boolean inX=x>=chip.left-h&&x<=chip.right+h;
            boolean upper=Math.abs(y-top)<=thick/2,lower=Math.abs(y-bottom)<=thick/2;
            switch(style){
                case 0:return inX&&(upper||lower)?purple:bg; // Actual outline style.
                case 1:return purple; // Uniform purple background is not selection.
                case 2:return inX&&upper?purple:bg; // One edge is insufficient.
                case 3:return inX&&lower?purple:bg;
                case 4:return inX&&y>=top&&y<=bottom?purple:bg; // Filled panel, no bright ridge.
                case 5:return inX&&(upper||lower)?0xffdddddd:bg; // White border.
                case 6:return inX&&(upper||lower)?0xffe65656:bg; // Red border.
                case 7:return inX&&y==chip.centerY()?purple:bg; // Purple text only.
                case 8:return 0xff000000;
                default:throw new AssertionError();
            }
        };
        return v;
    }
    public static void main(String[] args)throws Exception{
        BufferedImage image=ImageIO.read(new File(args[0]));
        if(image==null)throw new java.io.IOException("Provide losslessly decoded PNG pixels for WebP input");
        Vision original=photo(image,960,true,0);
        Engine.Facts first=detail(original);
        if(args.length>1&&args[1].equals("baseline")){
            ok(!first.difficulty&&!first.difficultyTargetMissing);
            Engine e=new Engine(false);ok("DIFFICULTY".equals(e.step(first,10000L)));
            ok("DIFFICULTY".equals(e.step(detail(original),14000L)));
            System.out.println("v1.2.81 regression reproduced: selected purple intro re-clicked; no ENTER");return;
        }
        ok(AbyssEntryVision.around(original,original.lines.get(0).rect,4)<=.11f);ok(first.difficulty);
        for(int width:new int[]{709,832,960,1080,1600})for(int shift:new int[]{-3,0,3})for(String d:DUNGEONS){
            Vision v=photo(image,width,true,shift);v.destination=d;
            Engine.Facts f=detail(v);ok(f.difficulty&&!f.difficultyTargetMissing);
            v.hard2=false;ok(!detail(v).difficulty); // Screenshot's other tab is not selected.
            v.hard2=true;
            for(boolean party:new boolean[]{false,true}){
                Engine e=new Engine(party);long start=10000;
                if(party){Engine.Facts rewards=new Engine.Facts();rewards.rewards=true;rewards.other=true;ok("OTHER".equals(e.step(rewards,start)));start+=5000;}
                IntBinaryOperator real=v.pixels.sample;v.pixels.sample=(x,y)->0xff222222;
                ok("DIFFICULTY".equals(e.step(detail(v),start)));
                v.pixels.sample=real;ok(e.step(detail(v),start+100)==null);
                ok(e.step(detail(v),start+3000)==null);
                ok("ENTER".equals(e.step(detail(v),start+6000)));
            }
        }
        for(int height:new int[]{8,12,20,28,40})for(boolean intro:new boolean[]{false,true})for(int style=0;style<9;style++){
            Vision v=synthetic(height,intro,style);Engine.Facts f=detail(v);
            ok(f.difficulty==(style==0));
        }
        // Exercise the complete existing detail reader, not manually assigned enter/together flags.
        Vision complete=photo(image,960,true,0);
        complete.add("해저에 버려진 신전",new Rect(47,207,397,245));
        complete.add("혼자하기",new Rect(294,87,398,115));
        complete.add("함께하기",new Rect(610,85,751,117));
        complete.add("우연한 만남",new Rect(662,935,790,965));
        complete.add("입장하기",new Rect(576,1434,692,1471));
        Engine.Facts all=new Engine.Facts();ok(AbyssEntryVision.read(complete,all,false));
        ok(all.detail&&all.together&&all.encounterLabel&&all.encounterKnown&&all.encounter&&all.enter&&all.difficulty);
        Rect enter=complete.points.get("ENTER");ok(enter!=null&&enter.centerY()>1400);
        ok("ENTER".equals(new Engine(false).step(all,10000L)));
        System.out.println("SelectionTest: "+checks+" checks passed (photo pixels + controlled OCR + synthetic negatives)");
    }
}
