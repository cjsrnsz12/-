package kr.abyss.helper;
import android.graphics.*;
import android.os.SystemClock;
import android.widget.*;
import android.app.*;
import android.content.*;
final class LearnBattle {
 static int generation=-1;
 static long last,next;
 static LearnJudge judge=new LearnJudge();
 static boolean moving;
 static float endX,endY;
 static void menu(Activity a,LinearLayout row){
  CheckBox b=new CheckBox(a);
  SharedPreferences p=a.getSharedPreferences("lesson",0);
  b.setText("AI 자동 이동 · 시작 시 전투 중 장판 회피 (시험)");
  b.setChecked(p.getBoolean("battleV1",true));
  row.addView(b,-1,-2);
  CheckBox ring=new CheckBox(a);
  ring.setText("환영의 닻 황금 고리 집결 (자동 이동 켜짐 필요 · 구역 오인 주의)");
  ring.setChecked(p.getBoolean("stackTrial",true));
  ring.setOnClickListener(v->p.edit().putBoolean("stackTrial",ring.isChecked()).apply());
  row.addView(ring,-1,-2);
  b.setOnClickListener(v->{
   if(!b.isChecked()){p.edit().putBoolean("battleV1",false).apply();return;}
   b.setChecked(false);
   new AlertDialog.Builder(a).setTitle("AI 전투 회피").setMessage("매크로 전투 중 화면 중앙의 붉은 영역을 피해 왼쪽 아래 조이스틱을 짧게 움직입니다. 스킬을 오인할 수 있습니다. 화면과 조작을 따로 저장하지 않습니다.").setPositiveButton("허용",(d,k)->{p.edit().putBoolean("battleV1",true).apply();b.setChecked(true);}).setNegativeButton("취소",null).show();
  });
 }
 static boolean extend(Path p){if(!moving)return false;p.lineTo(endX,endY);return true;}
 static void abyss(MacroService s,Bitmap b,ScreenGeometry g,Engine.Facts f,String act){
  run(s,b,g,s.engine!=null&&!s.engine.partyMember&&s.destination!=null&&"환영의닻".equals(s.destination.replace(" ","")),act==null&&f.field&&f.skillBar&&!f.dead&&!f.revive&&!f.skip&&!f.clear&&!f.rewards&&!f.wipe&&!f.wipeDialog&&!f.mission&&!f.loading&&!f.party&&!f.overworld&&!f.menu&&!f.detail&&!f.rewardPanel);
 }
 static void raid(MacroService s,Bitmap b,ScreenGeometry g,RaidEntryEngine.Facts f,String act){
  run(s,b,g,false,act==null&&f.bossCombat&&f.skillBar&&!f.blocked&&!f.skip&&!f.completedQuest&&!f.rewards&&!f.wipe&&!f.wipeDialog&&!f.mission&&!f.overworld&&!f.menu&&!f.returnDialog);
 }
 static void run(MacroService s,Bitmap b,ScreenGeometry g,boolean anchor,boolean eligible){
  try{
   long now=SystemClock.elapsedRealtime();
   if(generation!=s.generation){judge=new LearnJudge();next=0;generation=s.generation;}
   if(!eligible||!s.running||s.destroyed)judge.pending=-1;
   if(!eligible||!s.running||s.destroyed||now<next||!s.getSharedPreferences("lesson",0).getBoolean("battleV1",true)){judge.prev=-1;return;}
   if(generation!=s.generation||now-last>1500)judge.prev=-1;
   generation=s.generation;last=now;
   int w=b.getWidth(),h=b.getHeight(),r=(int)(Math.min(w,h)*.32);
   if(r<21)return;
   Bitmap square=Bitmap.createBitmap(b,w/2-r,h/2-r,r*2,r*2);
   Bitmap mini=Bitmap.createScaledBitmap(square,41,41,true);
   int[] rgb=new int[1681];mini.getPixels(rgb,0,41,0,0,41,41);
   if(mini!=square)mini.recycle();square.recycle();
   judge.stack=anchor&&s.getSharedPreferences("lesson",0).getBoolean("stackTrial",true);
   int i=judge.read(rgb,now);if(i<0||SystemClock.elapsedRealtime()-now>180)return;
   float width=g.right-g.left,height=g.bottom-g.top;
   if(width<200||height<200)return;
   float x=g.left+.14f*width,y=g.top+.77f*height;
   float d=(float)(.09*Math.min(width,height)/Math.hypot(LearnJudge.X[i],LearnJudge.Y[i]));
   endX=x+d*LearnJudge.X[i];endY=y+d*LearnJudge.Y[i];
   judge.prev=-1;next=now+1500;moving=true;
   try{s.tap(x,y,(judge.joining?"AI 집결 ":"AI 회피 ")+LearnJudge.arrows[i]);
       if(!judge.joining){judge.pending=i;judge.sent=now;}}finally{moving=false;}
  }catch(RuntimeException e){judge.prev=-1;next=SystemClock.elapsedRealtime()+2500;}
 }
}
