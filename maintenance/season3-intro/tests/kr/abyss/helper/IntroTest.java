package kr.abyss.helper;
import android.content.SharedPreferences;
import android.graphics.Rect;
import java.lang.reflect.*;
import java.util.*;

public final class IntroTest {
    static int checks;
    static void ok(boolean b){checks++;if(!b)throw new AssertionError("check "+checks);}
    static final String[] S3={"해저에 버려진 신전","환영의 닻","진홍의 요람"};
    static SharedPreferences preferences(Map<String,Boolean> values){
        Object editor=Proxy.newProxyInstance(IntroTest.class.getClassLoader(),new Class[]{SharedPreferences.Editor.class},(p,m,a)->{
            if(m.getName().equals("putBoolean")){values.put((String)a[0],(Boolean)a[1]);return p;}
            if(m.getName().equals("apply"))return null;
            throw new AssertionError(m.getName());
        });
        return (SharedPreferences)Proxy.newProxyInstance(IntroTest.class.getClassLoader(),new Class[]{SharedPreferences.class},(p,m,a)->{
            if(m.getName().equals("getBoolean"))return values.getOrDefault(a[0],(Boolean)a[1]);
            if(m.getName().equals("edit"))return editor;
            throw new AssertionError(m.getName());
        });
    }
    static Vision tabs(int w,int h,String dungeon,boolean intro){
        Vision v=new Vision(w,h,dungeon,intro);
        v.add("입문",new Rect((int)(w*.035),(int)(h*.18),(int)(w*.105),(int)(h*.21)));
        v.add("어려움",new Rect((int)(w*.12),(int)(h*.18),(int)(w*.20),(int)(h*.21)));
        v.selectedX=(int)(w*(intro?.07:.16));return v;
    }
    static Engine.Facts detail(Vision v){
        Engine.Facts f=new Engine.Facts();AbyssDifficultyVision.read(v,f);
        f.detail=true;f.together=true;f.encounterLabel=true;f.encounterKnown=true;f.encounter=true;f.enter=true;
        return f;
    }
    public static void main(String[] args){
        Map<String,Boolean> saved=new HashMap<>();saved.put("hard2",true);
        SharedPreferences p=preferences(saved);
        for(String d:S3){ok(!Season3Entry.activeFlag(p,d));ok(Season3Entry.label(d,false).equals("어려움"));}
        ok(Season3Entry.activeFlag(p,"허상의 정박지"));
        MainActivity a=new MainActivity();a.prefs=p;Season3Entry.addRow(a,null);ok(a.shown.equals("어려움"));
        a.open.run();ok(Arrays.equals(a.choices,new String[]{"입문","어려움"})&&a.index==1);
        a.selected.accept(0);ok(saved.get("season3_intro")&&saved.get("hard2"));
        Season3Entry.addRow(a,null);ok(a.shown.equals("입문"));a.open.run();ok(a.index==0);
        for(String d:S3){ok(Season3Entry.activeFlag(p,d));ok(Season3Entry.label(d,true).equals("입문"));}
        a.selected.accept(1);ok(!saved.get("season3_intro")&&saved.get("hard2"));
        a.selected.accept(-1);ok(!saved.get("season3_intro"));
        ok(Season3Entry.label("광기의 동굴",true).equals("매우 어려움2"));
        for(int[] size:new int[][]{{709,1536},{800,1000},{1080,2340},{1600,2560}})
        for(String dungeon:S3)for(boolean intro:new boolean[]{true,false}){
            int w=size[0],h=size[1];Vision v=tabs(w,h,dungeon,intro);
            Engine.Facts f=detail(v);ok(f.difficulty&&!f.difficultyTargetMissing);
            ok(v.bound!=null&&Math.abs(v.bound.centerX()-(int)(w*(intro?.07:.16)))<=2);
            // Wrong tab selected: a click is required; time alone cannot confirm it.
            v.selectedX=(int)(w*(intro?.16:.07));f=detail(v);ok(!f.difficulty&&!f.difficultyTargetMissing);
            Engine e=new Engine(false);ok("DIFFICULTY".equals(e.step(f,10000L)));
            v.selectedX=(int)(w*(intro?.07:.16));f=detail(v);
            ok(e.step(f,10100L)==null);ok(e.step(f,13000L)==null);ok("ENTER".equals(e.step(f,16000L)));
            // Reentry starts fresh and must apply the same saved choice.
            e=new Engine(true);Engine.Facts reward=new Engine.Facts();reward.rewards=true;reward.other=true;
            ok("OTHER".equals(e.step(reward,10000L)));
            v.selectedX=(int)(w*(intro?.16:.07));ok("DIFFICULTY".equals(e.step(detail(v),15000L)));
            v.selectedX=(int)(w*(intro?.07:.16));ok(e.step(detail(v),18000L)==null);
            ok("ENTER".equals(e.step(detail(v),21000L)));
            v.lines.remove(0);f=detail(v);ok(f.difficultyTargetMissing&&!f.difficulty);
            ok(new Engine(false).step(f,50000L)==null);
        }
        Vision bad=tabs(1080,2340,S3[0],true);Collections.swap(bad.lines,0,1);
        Rect r=bad.lines.get(0).rect;bad.lines.get(0).rect=bad.lines.get(1).rect;bad.lines.get(1).rect=r;
        bad.lines.get(0).words.clear();bad.lines.get(1).words.clear();
        ok(detail(bad).difficultyTargetMissing);
        Vision threshold=tabs(1080,2340,S3[0],true);threshold.density=.11f;ok(!detail(threshold).difficulty);
        threshold.density=.111f;ok(detail(threshold).difficulty);
        Vision onlyIntro=tabs(1080,2340,S3[0],true);onlyIntro.lines.remove(1);ok(detail(onlyIntro).difficultyTargetMissing);
        Vision footer=tabs(1080,2340,S3[0],true);
        for(Vision.Line line:footer.lines){line.rect.top=1900;line.rect.bottom=1950;}
        ok(detail(footer).difficultyTargetMissing);
        for(int[] size:new int[][]{{709,1536},{800,1000},{1080,2340},{1600,2560}})
        for(String dungeon:new String[]{"허상의 정박지","광기의 동굴","흩어진 물길"})for(boolean hard2:new boolean[]{true,false}){
            int w=size[0],h=size[1];Vision v=new Vision(w,h,dungeon,hard2);
            v.add("매우 어려움",new Rect((int)(w*.05),(int)(h*.18),(int)(w*.25),(int)(h*.21)));
            v.add("매우 어려움2",new Rect((int)(w*.30),(int)(h*.18),(int)(w*.50),(int)(h*.21)));
            v.selectedX=(int)(w*(hard2?.40:.15));Engine.Facts f=detail(v);
            ok(f.difficulty&&!f.difficultyTargetMissing);
            ok(v.bound!=null&&Math.abs(v.bound.centerX()-(int)(w*(hard2?.40:.15)))<=2);
            v.selectedX=(int)(w*(hard2?.15:.40));f=detail(v);ok(!f.difficulty&&!f.difficultyTargetMissing);
        }
        System.out.println("IntroTest: "+checks+" checks passed");
    }
}
