package kr.abyss.helper;

import android.content.SharedPreferences;
import android.graphics.Rect;
import android.widget.LinearLayout;

/** Season 3 preference is independent of the legacy season 2 very-hard toggle. */
final class Season3Entry {
    static final String KEY="season3_intro";
    static boolean activeFlag(SharedPreferences prefs,String destination){
        return prefs.getBoolean(AbyssDestinations.isSeason3(destination)?KEY:"hard2",false);
    }
    static String label(String destination,boolean flag){
        return AbyssDestinations.isSeason3(destination)?(flag?"입문":"어려움"):(flag?"매우 어려움2":"매우 어려움");
    }
    static void addRow(MainActivity activity,LinearLayout parent){
        SharedPreferences prefs=activity.prefs;
        activity.row(parent,"난이도",prefs.getBoolean(KEY,false)?"입문":"어려움",()->
            activity.choose("난이도",new String[]{"입문","어려움"},prefs.getBoolean(KEY,false)?0:1,
                index->{if(index==0||index==1)prefs.edit().putBoolean(KEY,index==0).apply();}));
    }
    static void read(Vision vision,Engine.Facts facts){
        Rect hard=AbyssEntryVision.phrase(vision,"어려움",.15f,.23f);
        Rect intro=AbyssEntryVision.phrase(vision,"입문",.15f,.23f);
        // Preserve the existing two-label/order check. Never guess a missing tab position.
        if(hard==null||intro==null||hard.centerX()<=intro.centerX()){
            facts.difficultyTargetMissing=true;
            return;
        }
        // On season 3 only, the existing per-capture flag carries the saved intro choice.
        Rect target=vision.hard2?intro:hard;
        vision.bind("DIFFICULTY",target);
        if(AbyssEntryVision.around(vision,target,4)>.11f||Season3Selection.purple(vision,target))facts.difficulty=true;
    }
}
