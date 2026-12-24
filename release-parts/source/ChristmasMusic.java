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
    private static boolean resumed;
    private static final Runnable TICK=new Runnable(){public void run(){if(!resumed)return;update();MAIN.postDelayed(this,500);}};
    private static SharedPreferences prefs(Context c){return ChristmasPlaybackService.preferences(c);}
    private static boolean enabled(Context c){return ChristmasPlaybackService.enabled(c);}
    public static void attach(MainActivity a){MAIN.removeCallbacks(TICK);owner=new WeakReference<>(a);resumed=true;MAIN.post(TICK);}
    public static void detach(MainActivity a){
        if(owner.get()!=a)return;
        resumed=false;MAIN.removeCallbacks(TICK);
        if(a.isFinishing())ChristmasPlaybackService.end(a);
        owner.clear();
    }
    private static void update(){
        MainActivity a=owner.get();if(a==null||a.isDestroyed())return;
        if(ChristmasClock.active()&&enabled(a))ChristmasPlaybackService.begin(a);
        else ChristmasPlaybackService.end(a);
    }
    public static void paint(MainActivity a){
        if(a.body==null)return;
        android.view.View old=a.body.findViewWithTag("nyacro.christmas.music");if(old!=null)a.body.removeView(old);
        if(!ChristmasClock.active())return;
        LinearLayout row=new LinearLayout(a);row.setTag("nyacro.christmas.music");row.setGravity(android.view.Gravity.CENTER_VERTICAL);
        TextView label=new TextView(a);label.setText("크리스마스 BGM · All I Want for Christmas Is You");label.setTextSize(13);label.setTextColor(ChristmasClock.color(0xffd9c7b7,"muted",a.ui.light));
        row.addView(label,new LinearLayout.LayoutParams(0,-2,1));
        Button button=new Button(a);button.setAllCaps(false);button.setText(enabled(a)?"음악 끄기":"음악 켜기");CatButtons.ensure(button);
        button.setOnClickListener(v->{boolean next=!enabled(a);if(prefs(a).edit().putBoolean("enabled",next).commit()){button.setText(next?"음악 끄기":"음악 켜기");update();}});
        row.addView(button,new LinearLayout.LayoutParams(-2,-2));
        LinearLayout.LayoutParams params=new LinearLayout.LayoutParams(-1,-2);params.bottomMargin=Math.round(10*a.getResources().getDisplayMetrics().density);
        a.body.addView(row,Math.min(2,a.body.getChildCount()),params);
    }
}
