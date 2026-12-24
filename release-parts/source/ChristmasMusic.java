package kr.abyss.helper;
import android.content.*;
import android.content.res.AssetFileDescriptor;
import android.media.*;
import android.os.*;
import android.widget.*;
import java.lang.ref.WeakReference;

/** Offline, foreground-only music with saved mute and respectful audio focus. */
public final class ChristmasMusic {
    private static final Handler MAIN=new Handler(Looper.getMainLooper());
    private static WeakReference<MainActivity> owner=new WeakReference<>(null);
    private static MediaPlayer player;
    private static AudioManager manager;
    private static AudioFocusRequest request;
    private static boolean resumed,prepared,focused,attempted,failed;
    private static final Runnable TICK=new Runnable(){public void run(){if(!resumed)return;update();MAIN.postDelayed(this,500);}};
    private static SharedPreferences prefs(Context c){return c.getSharedPreferences("christmas_music_v1",0);}
    private static boolean enabled(Context c){return prefs(c).getBoolean("enabled",true);}
    public static void attach(MainActivity a){MAIN.removeCallbacks(TICK);owner=new WeakReference<>(a);resumed=true;failed=false;MAIN.post(TICK);}
    public static void detach(MainActivity a){if(owner.get()!=a)return;resumed=false;MAIN.removeCallbacks(TICK);release();owner.clear();}
    private static boolean wanted(MainActivity a){return resumed&&a!=null&&!a.isFinishing()&&!a.isDestroyed()&&a.hasWindowFocus()&&ChristmasClock.active()&&enabled(a);}
    private static void release(){
        MediaPlayer old=player;player=null;prepared=false;
        if(old!=null)try{old.release();}catch(Exception ignored){}
        if(manager!=null&&request!=null)try{manager.abandonAudioFocusRequest(request);}catch(Exception ignored){}
        request=null;manager=null;focused=false;attempted=false;
    }
    private static void pause(){if(player!=null&&prepared)try{if(player.isPlaying())player.pause();}catch(Exception ignored){}}
    private static void update(){
        MainActivity a=owner.get();
        if(!wanted(a)){release();return;}
        if(failed)return;
        try{
            if(!attempted){
                manager=(AudioManager)a.getSystemService(Context.AUDIO_SERVICE);
                // Leave calls and another music app alone.
                if(manager==null||manager.getMode()!=AudioManager.MODE_NORMAL||manager.isMusicActive())return;
                AudioAttributes attributes=new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build();
                request=new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK).setAudioAttributes(attributes).setWillPauseWhenDucked(true)
                    .setOnAudioFocusChangeListener(change->{focused=change==AudioManager.AUDIOFOCUS_GAIN;if(focused)update();else pause();},MAIN).build();
                attempted=true;focused=manager.requestAudioFocus(request)==AudioManager.AUDIOFOCUS_REQUEST_GRANTED;
                if(!focused)return;
            }
            if(!focused)return;
            if(player==null){
                MediaPlayer created=new MediaPlayer();player=created;
                created.setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build());
                try(AssetFileDescriptor asset=a.getAssets().openFd("christmas_bgm.mp3")){created.setDataSource(asset.getFileDescriptor(),asset.getStartOffset(),asset.getLength());}
                created.setLooping(true);created.setVolume(1f,1f);
                created.setOnPreparedListener(ready->{if(player!=ready)return;prepared=true;if(wanted(owner.get())&&focused)try{ready.start();}catch(Exception ignored){failed=true;release();}});
                created.setOnErrorListener((broken,what,extra)->{if(player==broken){failed=true;release();}return true;});
                created.prepareAsync();return;
            }
            if(prepared&&!player.isPlaying())player.start();
        }catch(Exception ignored){failed=true;release();}
    }
    public static void paint(MainActivity a){
        if(a.body==null)return;
        android.view.View old=a.body.findViewWithTag("nyacro.christmas.music");if(old!=null)a.body.removeView(old);
        if(!ChristmasClock.active())return;
        LinearLayout row=new LinearLayout(a);row.setTag("nyacro.christmas.music");row.setGravity(android.view.Gravity.CENTER_VERTICAL);
        TextView label=new TextView(a);label.setText("잔잔한 크리스마스 BGM");label.setTextSize(13);label.setTextColor(ChristmasClock.color(0xffd9c7b7,"muted",a.ui.light));
        row.addView(label,new LinearLayout.LayoutParams(0,-2,1));
        Button button=new Button(a);button.setAllCaps(false);button.setText(enabled(a)?"음악 끄기":"음악 켜기");CatButtons.ensure(button);
        button.setOnClickListener(v->{boolean next=!enabled(a);if(prefs(a).edit().putBoolean("enabled",next).commit()){button.setText(next?"음악 끄기":"음악 켜기");failed=false;update();}});
        row.addView(button,new LinearLayout.LayoutParams(-2,-2));
        LinearLayout.LayoutParams params=new LinearLayout.LayoutParams(-1,-2);params.bottomMargin=Math.round(10*a.getResources().getDisplayMetrics().density);
        a.body.addView(row,Math.min(2,a.body.getChildCount()),params);
    }
}
