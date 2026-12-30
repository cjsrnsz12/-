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
  start=btn(row,"자동 분석 꺼짐");
  start.setOnClickListener(v->{
   if(!allowed()){msg(s,"냐크로 학습 보관함에서 자동 분석을 허용하세요.");return;}
   if(live){pause();return;}
   held=false;h.removeCallbacks(this);run();
  });
  btn(row,"끄기").setOnClickListener(v->disable());
  h.postDelayed(this,1000);
 }
 boolean held;
 LearnClip buffer;
 boolean allowed(){return s.getSharedPreferences("lesson",0).getBoolean("autoClip",false);}
 void disable(){s.getSharedPreferences("lesson",0).edit().putBoolean("autoClip",false).apply();held=false;finish();}
 void pause(){held=true;finish();start.setText("분석 재개");}
 void finish(){
  ticket++;live=false;h.removeCallbacks(this);
  LearnClip old=buffer;buffer=null;
  if(old!=null)io.execute(()->{try{old.flush();}catch(Exception e){h.post(()->msg(s,"장면 저장 실패"));}});
  start.setText(held?"분석 재개":allowed()?"분석 대기":"자동 분석 꺼짐");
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
   if(s.getNoBackupFilesDir().getUsableSpace()<536870912L){disable();msg(s,"저장 공간 부족");return;}
   if(!live){buffer=new LearnClip(base(s));begin=SystemClock.elapsedRealtime();live=true;errors=count=0;ticket++;}
   int token=ticket;
   start.setText("● 분석 "+((SystemClock.elapsedRealtime()-begin)/1000)+"초 Ⅱ");
   s.takeScreenshotOfWindow(id,s.getMainExecutor(),new AccessibilityService.TakeScreenshotCallback(){
    public void onFailure(int code){if(ticket==token){if(++errors>=3){msg(s,"게임 화면 캡처 실패 "+code);disable();}else h.postDelayed(Learn.this,800);}}
    public void onSuccess(AccessibilityService.ScreenshotResult r){
     try(android.hardware.HardwareBuffer buf=r.getHardwareBuffer()){
      if(token!=ticket)return;
      if(game()!=id){finish();return;}
      Bitmap b=Bitmap.wrapHardwareBuffer(buf,r.getColorSpace());
      if(b==null){finish();return;}
      LearnClip target=buffer;long ms=SystemClock.elapsedRealtime()-begin;
      io.execute(()->write(b,target,ms,token));
     }catch(RuntimeException e){if(token==ticket)disable();}
    }
   });
  }catch(RuntimeException e){disable();}
 }
 void write(Bitmap b,LearnClip target,long ms,int token){
  int n=-1;
  try{
   Bitmap soft=b.copy(Bitmap.Config.ARGB_8888,false);
   try{
    float scale=Math.min(1f,640f/Math.max(b.getWidth(),b.getHeight()));
    Bitmap small=Bitmap.createScaledBitmap(soft,Math.max(1,(int)(b.getWidth()*scale)),Math.max(1,(int)(b.getHeight()*scale)),true);
    Bitmap thumb=Bitmap.createScaledBitmap(small,64,48,true);
    int[] pixels=new int[1620];thumb.getPixels(pixels,0,54,5,8,54,30);
    if(thumb!=small)thumb.recycle();
    ByteArrayOutputStream out=new ByteArrayOutputStream();
    if(!small.compress(Bitmap.CompressFormat.JPEG,56,out))throw new IOException();
    if(small!=soft)small.recycle();
    n=target.add(ms,pixels,out.toByteArray());
   }finally{soft.recycle();}
  }catch(Exception e){n=-1;}finally{b.recycle();}
  int saved=n;
  h.post(()->{if(token!=ticket)return;if(saved<0){disable();msg(s,"장면 저장 실패");return;}count+=saved;errors=0;h.postDelayed(this,500);});
 }
 static void menu(Activity a,LinearLayout root){
  Button b=new Button(a);b.setText("학습 보관함 · 자동 분석");b.setTextSize(13);root.addView(b,-1,-2);
  b.setOnClickListener(v->list(a));
 }
 static void list(Activity a){
  SharedPreferences pref=a.getSharedPreferences("lesson",0);
  File[] dirs=base(a).listFiles(f->f.isDirectory()&&f.getName().matches("(session|auto)-[0-9]+"));
  if(dirs==null)dirs=new File[0];
  Arrays.sort(dirs,Collections.reverseOrder());
  File[] sessions=dirs;
  String[] labels=new String[dirs.length+1];
  boolean allow=pref.getBoolean("autoClip",false);
  labels[0]=Build.VERSION.SDK_INT<34?"자동 분석은 Android 14 이상 지원":allow?"자동 분석 허용 해제":"자동 분석 허용하기";
  for(int i=0;i<dirs.length;i++)labels[i+1]=(dirs[i].getName().startsWith("auto-")?"자동 · ":"기존 · ")+android.text.format.DateFormat.format("MM/dd HH:mm:ss",dirs[i].lastModified()).toString();
  new AlertDialog.Builder(a).setTitle("학습 분석 · "+dirs.length+"건").setItems(labels,(d,k)->{
   if(k==0){
    if(Build.VERSION.SDK_INT<34)return;
    if(allow){pref.edit().putBoolean("autoClip",false).apply();return;}
    new AlertDialog.Builder(a).setTitle("게임 자동 분석 허용").setMessage("허용하면 직접 플레이 중 게임 창을 자동 분석합니다. 붉은 영역 증가·화면 급변 전후 최대 3초의 이미지만 저장합니다. 채팅·닉네임이 포함될 수 있어 채팅 전 조작창에서 멈춰 주세요. 자동 기록이 300MB를 넘으면 오래된 자동 기록부터 삭제합니다. 기존 기록은 유지하며 터치 수집·전송·모델 학습은 없습니다. 조작창 끄기로 허용을 해제하세요.").setPositiveButton("허용",(x,y)->pref.edit().putBoolean("autoClip",true).apply()).setNegativeButton("취소",null).show();return;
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
