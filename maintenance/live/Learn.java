package kr.abyss.helper;
import android.app.*;
import android.content.*;
import android.os.*;
import android.graphics.*;
import android.view.accessibility.*;
import android.accessibilityservice.AccessibilityService;
import android.widget.*;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.zip.*;

public final class Learn implements Runnable {
 static final int EXPORT=7421;
 static final ExecutorService io=Executors.newSingleThreadExecutor();
 
 final MacroService s;
 final Button start;
 final Handler h=new Handler(Looper.getMainLooper());

 boolean live;
 int ticket,errors,count;
 long begin;
 static File base(Context c){return new File(c.getNoBackupFilesDir(),"Learning");}
 static void msg(Context c,String t){Toast.makeText(c,t,Toast.LENGTH_LONG).show();}
 static Button btn(LinearLayout l,String t){
  Button b=new Button(l.getContext());b.setText(t);b.setTextSize(12);b.setPadding(0,0,0,0);b.setMinWidth(0);
  l.addView(b,new LinearLayout.LayoutParams(0,-2,1));return b;
 }
 static void attach(MacroService s,LinearLayout l){if(Build.VERSION.SDK_INT>=34)new Learn(s,l);}
 Learn(MacroService service,LinearLayout controls){
  s=service;LinearLayout row=new LinearLayout(s);controls.addView(row,-1,-2);
  start=btn(row,"실시간 판단 꺼짐");
  start.setOnClickListener(v->{
   if(!allowed()){msg(s,"냐크로 학습 보관함에서 실시간 판단을 허용하세요.");return;}
   if(live){pause();return;}
   held=false;h.removeCallbacks(this);run();
  });
  btn(row,"이동").setOnClickListener(v->{
   if(!live||game()<0)return;
   steer=!steer;msg(s,steer?"자동 이동 켬 · 왼쪽 아래 조이스틱 기준":"자동 이동 끔");
  });
  btn(row,"끄기").setOnClickListener(v->disable());
  h.postDelayed(this,1000);
 }
 boolean held;
 LearnJudge buffer; boolean steer; long nextMove;
 boolean allowed(){return s.getSharedPreferences("lesson",0).getBoolean("liveJudgeV1",false);}
 void disable(){s.getSharedPreferences("lesson",0).edit().putBoolean("liveJudgeV1",false).apply();held=false;finish();}
 void pause(){held=true;finish();start.setText("분석 재개");}
 void finish(){
  ticket++;live=false;h.removeCallbacks(this);
  buffer=null;steer=false;
  start.setText(held?"분석 재개":allowed()?"분석 대기":"실시간 판단 꺼짐");
  if(!s.destroyed)h.postDelayed(this,1600);
 }
 int game(){
  if(s.destroyed||s.running||!allowed())return -1;
  AccessibilityNodeInfo n=s.getRootInActiveWindow();
  if(n==null)return -1;
  try{return GameApps.supported(String.valueOf(n.getPackageName()))?n.getWindowId():-1;}finally{n.recycle();}
 }
 public void run(){
  if(s.destroyed){if(live)finish();return;}
  if(!allowed())held=false;
  if(held||!allowed()||s.running){finish();return;}
  try{
   int id=game();
   if(id<0){finish();return;}
   if(!live){buffer=new LearnJudge();start.setText("관찰 중");begin=SystemClock.elapsedRealtime();live=true;errors=count=0;ticket++;}
   int token=ticket;
   s.takeScreenshotOfWindow(id,s.getMainExecutor(),new AccessibilityService.TakeScreenshotCallback(){
    public void onFailure(int code){if(ticket==token){if(++errors>=3){msg(s,"게임 화면 캡처 실패 "+code);disable();}else h.postDelayed(Learn.this,800);}}
    public void onSuccess(AccessibilityService.ScreenshotResult r){
     try(android.hardware.HardwareBuffer buf=r.getHardwareBuffer()){
      if(token!=ticket)return;
      if(game()!=id){finish();return;}
      Bitmap b=Bitmap.wrapHardwareBuffer(buf,r.getColorSpace());
      if(b==null){finish();return;}
      LearnJudge target=buffer;
      long stamp=SystemClock.elapsedRealtime();
      io.execute(()->inspect(b,target,stamp,token,id));
     }catch(RuntimeException e){if(token==ticket)disable();}
    }
   });
  }catch(RuntimeException e){disable();}
 }
 void inspect(Bitmap b,LearnJudge target,long stamp,int token,int id){
  int action=-2;int w=b.getWidth(),height=b.getHeight();
  try{
   Bitmap soft=b.copy(Bitmap.Config.ARGB_8888,false);
   try{
    int r=(int)(Math.min(w,height)*.32);
    Bitmap square=Bitmap.createBitmap(soft,w/2-r,height/2-r,2*r,2*r);
    Bitmap mini=Bitmap.createScaledBitmap(square,41,41,true);
    int[] rgb=new int[1681];mini.getPixels(rgb,0,41,0,0,41,41);
    if(mini!=square)mini.recycle();square.recycle();
    action=target.read(rgb);
   }finally{soft.recycle();}
  }catch(RuntimeException ex){action=-2;}finally{b.recycle();}
  int i=action;
  h.post(()->{
   if(token!=ticket)return;
   try{
    if(game()!=id){finish();return;}
    if(i==-2){disable();return;}
    start.setText((steer?"이동 ":"")+(i<0?"관찰 중":LearnJudge.arrows[i]));
    long now=SystemClock.elapsedRealtime();
    if(steer&&i>=0&&now>=nextMove&&now-stamp<350&&w>height){
     AccessibilityNodeInfo node=s.getRootInActiveWindow();Rect bounds=new Rect();
     if(node!=null){node.getBoundsInScreen(bounds);node.recycle();}
     android.util.DisplayMetrics dm=s.getResources().getDisplayMetrics();
     if(bounds.left==0&&bounds.top==0&&bounds.width()==w&&bounds.height()==height&&dm.widthPixels==w&&dm.heightPixels==height){
      float x=w*.14f,y=height*.77f,d=(float)(height*.09/Math.hypot(LearnJudge.X[i],LearnJudge.Y[i]));
      Path path=new Path();path.moveTo(x,y);path.lineTo(x+d*LearnJudge.X[i],y+d*LearnJudge.Y[i]);
      android.accessibilityservice.GestureDescription.Builder g=new android.accessibilityservice.GestureDescription.Builder();
      g.addStroke(new android.accessibilityservice.GestureDescription.StrokeDescription(path,0,180));
      if(game()==id&&!s.dispatchGesture(g.build(),null,null))steer=false;
      nextMove=now+1400;target.prev=-1;
     }else{steer=false;msg(s,"전체 화면을 확인하세요.");}
    }
    errors=0;h.postDelayed(this,360);
   }catch(RuntimeException ex){disable();}
  });
 }
 static void menu(Activity a,LinearLayout root){
  LearnBattle.menu(a,root);
  Button b=new Button(a);b.setText("학습 보관함 · 실시간 판단");b.setTextSize(13);root.addView(b,-1,-2);
  b.setOnClickListener(v->list(a));
 }
 static void list(Activity a){
  SharedPreferences pref=a.getSharedPreferences("lesson",0);
  File[] dirs=base(a).listFiles(f->f.isDirectory()&&f.getName().matches("(session|auto)-[0-9]+"));
  if(dirs==null)dirs=new File[0];
  Arrays.sort(dirs,Collections.reverseOrder());
  File[] sessions=dirs;
  String[] labels=new String[dirs.length+1];
  boolean allow=pref.getBoolean("liveJudgeV1",false);
  labels[0]=Build.VERSION.SDK_INT<34?"실시간 판단은 Android 14 이상 지원":allow?"실시간 판단 허용 해제":"실시간 판단 허용하기";
  for(int i=0;i<dirs.length;i++)labels[i+1]=(dirs[i].getName().startsWith("auto-")?"자동 · ":"기존 · ")+android.text.format.DateFormat.format("MM/dd HH:mm:ss",dirs[i].lastModified()).toString();
  new AlertDialog.Builder(a).setTitle("실시간 판단 · "+dirs.length+"건").setItems(labels,(d,k)->{
   if(k==0){
    if(Build.VERSION.SDK_INT<34)return;
    if(allow){pref.edit().putBoolean("liveJudgeV1",false).apply();return;}
    new AlertDialog.Builder(a).setTitle("게임 실시간 판단 허용").setMessage("게임 화면을 저장하지 않고 중앙 주변의 붉은 영역을 8방향으로 비교합니다. 같은 방향이 두 번 연속 나오면 안내합니다. 조작창 이동을 켜면 왼쪽 아래 조이스틱을 짧게 드래그합니다. 가로 전체 화면 전용이며 스킬을 오인할 수 있습니다. 채팅 전 중지하세요.").setPositiveButton("허용",(x,y)->pref.edit().putBoolean("liveJudgeV1",true).apply()).setNegativeButton("취소",null).show();return;
   }
   File f=sessions[k-1];
   File[] images=f.listFiles(p->p.getName().endsWith(".jpg"));if(images==null)return;
   new AlertDialog.Builder(a).setTitle("저장 화면 "+images.length+"장").setItems(new String[]{"ZIP 내보내기","삭제"},(x,y)->{
    if(y==0){a.getIntent().putExtra("lessonExport",f.getName());a.startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).setType("application/zip").addCategory(Intent.CATEGORY_OPENABLE).putExtra(Intent.EXTRA_TITLE,f.getName()+".zip"),EXPORT);}
    else new AlertDialog.Builder(a).setMessage("저장한 화면을 모두 삭제할까요?").setPositiveButton("삭제",(q,w)->io.execute(()->{for(File p:images)p.delete();boolean ok=f.delete();a.runOnUiThread(()->msg(a,ok?"삭제 완료":"삭제 실패"));})).setNegativeButton("취소",null).show();
   }).show();
  }).setNegativeButton("닫기",null).show();
 }
 static void result(Activity a,int req,int code,Intent data){
  if(req!=EXPORT||code!=Activity.RESULT_OK||data==null||data.getData()==null)return;
  String name=a.getIntent().getStringExtra("lessonExport");if(name==null||!name.matches("(session|auto)-[0-9]+"))return;
  io.execute(()->{
   try(ZipOutputStream out=new ZipOutputStream(a.getContentResolver().openOutputStream(data.getData(),"wt"))){
    out.setLevel(0);byte[] buf=new byte[65536];
    for(File p:new File(base(a),name).listFiles())if(p.getName().endsWith(".jpg")){
     out.putNextEntry(new ZipEntry(p.getName()));try(FileInputStream in=new FileInputStream(p)){int n;while((n=in.read(buf))>0)out.write(buf,0,n);}out.closeEntry();}
   }catch(Exception e){a.runOnUiThread(()->msg(a,"저장 실패"));return;}
   a.runOnUiThread(()->msg(a,"ZIP 저장 완료"));
  });
 }
}
