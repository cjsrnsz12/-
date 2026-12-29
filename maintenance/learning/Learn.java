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
 static volatile File active;
 final MacroService s;
 final Button start;
 final Handler h=new Handler(Looper.getMainLooper());
 File dir;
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
  start=btn(row,"학습 녹화");
  start.setOnClickListener(v->{
   if(live){pause();return;}
   if(s.running){msg(s,"매크로를 먼저 정지하세요.");return;}
   if(dir==null){
    if(!s.getSharedPreferences("lesson",0).getBoolean("allow",false)){msg(s,"냐크로 앱의 학습 보관함에서 화면 저장을 먼저 허용하세요.");return;}
    File d=new File(base(s),"session-"+System.currentTimeMillis());
    if(!d.mkdirs()){msg(s,"폴더 생성 실패");return;}
    dir=active=d;begin=SystemClock.elapsedRealtime();count=0;
   }
   errors=0;live=true;ticket++;run();
  });
  btn(row,"종료").setOnClickListener(v->{if(dir!=null)finish();});
 }
 void pause(){ticket++;live=false;h.removeCallbacks(this);start.setText("재개");}
 void finish(){pause();active=null;dir=null;start.setText("학습 녹화");msg(s,"학습 녹화 종료 · "+count+"장");}
 int game(){
  if(s.destroyed||s.running||!s.getSharedPreferences("lesson",0).getBoolean("allow",false))return -1;
  AccessibilityNodeInfo n=s.getRootInActiveWindow();
  if(n==null)return -1;
  try{return GameApps.supported(String.valueOf(n.getPackageName()))?n.getWindowId():-1;}finally{n.recycle();}
 }
 public void run(){
  if(!live)return;
  try{
   int id=game();
   if(id<0||SystemClock.elapsedRealtime()-begin>=1800000||dir.getUsableSpace()<536870912L){finish();return;}
   int token=ticket;
   start.setText("● "+((SystemClock.elapsedRealtime()-begin)/1000)+"초 Ⅱ");
   s.takeScreenshotOfWindow(id,s.getMainExecutor(),new AccessibilityService.TakeScreenshotCallback(){
    public void onFailure(int code){if(ticket==token){if(++errors>=3){msg(s,"게임 화면 캡처 실패 "+code);finish();}else h.postDelayed(Learn.this,800);}}
    public void onSuccess(AccessibilityService.ScreenshotResult r){
     try(android.hardware.HardwareBuffer buf=r.getHardwareBuffer()){
      if(token!=ticket)return;
      if(game()!=id){finish();return;}
      Bitmap b=Bitmap.wrapHardwareBuffer(buf,r.getColorSpace());
      if(b==null){finish();return;}
      File dest=new File(dir,(SystemClock.elapsedRealtime()-begin)+".jpg");
      io.execute(()->write(b,dest,token));
     }catch(RuntimeException e){if(token==ticket)finish();}
    }
   });
  }catch(RuntimeException e){finish();}
 }
 void write(Bitmap b,File dest,int token){
  boolean ok=false;
  try(FileOutputStream o=new FileOutputStream(dest)){
   Bitmap soft=b.copy(Bitmap.Config.ARGB_8888,false);
   try{float scale=Math.min(1f,960f/Math.max(b.getWidth(),b.getHeight()));
    Bitmap small=Bitmap.createScaledBitmap(soft,Math.max(1,(int)(b.getWidth()*scale)),Math.max(1,(int)(b.getHeight()*scale)),true);
    ok=small.compress(Bitmap.CompressFormat.JPEG,78,o);if(small!=soft)small.recycle();
   }finally{soft.recycle();}
  }catch(Exception e){ok=false;}finally{b.recycle();}
  if(!ok)dest.delete();
  boolean saved=ok;
  h.post(()->{if(token!=ticket)return;if(!saved){finish();return;}count++;errors=0;h.postDelayed(this,400);});
 }
 static void menu(Activity a,LinearLayout root){
  Button b=new Button(a);b.setText("학습 보관함 · 녹화 설정");b.setTextSize(13);root.addView(b,-1,-2);
  b.setOnClickListener(v->list(a));
 }
 static void list(Activity a){
  SharedPreferences pref=a.getSharedPreferences("lesson",0);
  File[] dirs=base(a).listFiles(f->f.isDirectory()&&f.getName().matches("session-[0-9]+"));
  if(dirs==null)dirs=new File[0];
  Arrays.sort(dirs,Collections.reverseOrder());
  File[] sessions=dirs;
  String[] labels=new String[dirs.length+1];
  boolean allow=pref.getBoolean("allow",false);
  labels[0]=Build.VERSION.SDK_INT<34?"게임 창 녹화는 Android 14 이상 지원":allow?"화면 저장 허용 해제":"화면 저장 허용하기";
  for(int i=0;i<dirs.length;i++)labels[i+1]=android.text.format.DateFormat.format("MM/dd HH:mm:ss",dirs[i].lastModified()).toString();
  new AlertDialog.Builder(a).setTitle("학습 녹화 · "+dirs.length+"건").setItems(labels,(d,k)->{
   if(k==0){
    if(Build.VERSION.SDK_INT<34)return;
    if(allow){pref.edit().putBoolean("allow",false).apply();return;}
    new AlertDialog.Builder(a).setTitle("게임 화면 저장 허용").setMessage("게임 조작창의 학습 녹화를 누르면 채팅·닉네임을 포함한 게임 창 이미지를 최대 30분간 기기에 저장합니다. 채팅 전 일시정지하세요. 터치·음성 기록, 자동 전송과 훈련은 없습니다. 직접 삭제할 때까지 보관합니다.").setPositiveButton("허용",(x,y)->pref.edit().putBoolean("allow",true).apply()).setNegativeButton("취소",null).show();return;
   }
   File f=sessions[k-1];if(f.equals(active)){msg(a,"녹화를 종료하세요.");return;}
   File[] images=f.listFiles(p->p.getName().endsWith(".jpg"));if(images==null)return;
   new AlertDialog.Builder(a).setTitle("저장 화면 "+images.length+"장").setItems(new String[]{"ZIP 내보내기","삭제"},(x,y)->{
    if(y==0){a.getIntent().putExtra("lessonExport",f.getName());a.startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).setType("application/zip").addCategory(Intent.CATEGORY_OPENABLE).putExtra(Intent.EXTRA_TITLE,f.getName()+".zip"),EXPORT);}
    else new AlertDialog.Builder(a).setMessage("저장한 화면을 모두 삭제할까요?").setPositiveButton("삭제",(q,w)->io.execute(()->{for(File p:images)p.delete();boolean ok=f.delete();a.runOnUiThread(()->msg(a,ok?"삭제 완료":"삭제 실패"));})).setNegativeButton("취소",null).show();
   }).show();
  }).setNegativeButton("닫기",null).show();
 }
 static void result(Activity a,int req,int code,Intent data){
  if(req!=EXPORT||code!=Activity.RESULT_OK||data==null||data.getData()==null)return;
  String name=a.getIntent().getStringExtra("lessonExport");if(name==null||!name.matches("session-[0-9]+"))return;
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
