package kr.abyss.helper;
abstract class MacroService extends android.accessibilityservice.AccessibilityService {
 String destination; Engine engine;
 boolean running,destroyed; int generation;
 abstract void tap(float x,float y,String label);
}
class GameApps {static boolean supported(String p){return false;}}
class ScreenGeometry {int left,top,right,bottom;}
class Engine {boolean partyMember;static class Facts {boolean skillBar,field,dead,revive,skip,clear,rewards,wipe,wipeDialog,mission,loading,party,overworld,menu,detail,rewardPanel;}}
class RaidEntryEngine {static class Facts {boolean skillBar,bossCombat,blocked,skip,completedQuest,rewards,wipe,wipeDialog,mission,overworld,menu,returnDialog;}}
