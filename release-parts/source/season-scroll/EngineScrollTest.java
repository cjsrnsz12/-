package kr.abyss.helper;

/** Runs the actual APK Engine/SkillSlotTimer after dex2jar translation. */
public final class EngineScrollTest {
    static int checks;
    static void eq(Object wanted,Object got){
        checks++;
        if(!java.util.Objects.equals(wanted,got))
            throw new AssertionError("wanted="+wanted+", got="+got);
    }
    static Engine engine(boolean party){return new Engine(party);}
    static Engine.Facts list(int season){
        Engine.Facts f=new Engine.Facts();f.abyss=true;
        f.season2Scroll=season==2;f.season3Scroll=season==3;
        return f;
    }
    public static void main(String[] args){
        // This very first step reproduces the reported NoSuchFieldError in the original APK.
        Engine initial=engine(false);
        initial.step(new Engine.Facts(),10000L);
        if(args.length>0&&args[0].equals("reproduce"))
            throw new AssertionError("Original missing-field crash was not reproduced");
        eq(false,new Engine.Facts().season3Scroll);
        for(boolean party:new boolean[]{false,true}){
            eq("DUNGEON",engine(party).step(list(0),10000L));
            eq("어비스 시즌2 · 목록 내리기",engine(party).step(list(2),10000L));
            eq("어비스 시즌3 · 목록 올리기",engine(party).step(list(3),10000L));
        }
        for(int season:new int[]{0,2,3}){
            Engine e=engine(true);Engine.Facts rewards=new Engine.Facts();
            rewards.rewards=true;rewards.other=true;
            eq("OTHER",e.step(rewards,10000L));
            Engine.Facts f=list(season);String action=null;
            // Preserve the existing list stabilization/cooldown gates on party reentry.
            for(int i=0;i<5&&action==null;i++) action=e.step(f,15000L+i*5000L);
            eq(season==2?"어비스 시즌2 · 목록 내리기":season==3?"어비스 시즌3 · 목록 올리기":"DUNGEON",action);
        }
        Engine e=engine(false);Engine.Facts f=list(3);
        eq("어비스 시즌3 · 목록 올리기",e.step(f,10000L));
        eq(null,e.step(f,10001L)); // No rapid duplicate gesture.
        e.reset();eq("어비스 시즌3 · 목록 올리기",e.step(f,20000L));
        Engine.Facts mission=new Engine.Facts();mission.mission=true;mission.missionConfirm=true;
        eq("MISSION_CONFIRM",engine(false).step(mission,10000L));
        System.out.println("EngineScrollTest: "+checks+" checks passed");
    }
}
