package kr.abyss.helper;
import android.os.Handler;
import android.os.Looper;
import android.graphics.drawable.GradientDrawable;
import android.view.View;
import android.widget.*;
import java.lang.ref.WeakReference;

/** Foreground-only timer; no preferences, game gestures, alarms or network access. */
public final class ChristmasDecor {
    private static final Handler MAIN=new Handler(Looper.getMainLooper());
    private static final String TAG="nyacro.christmas.2026";
    private static WeakReference<MainActivity> owner=new WeakReference<>(null);
    private static boolean last;
    private static final Runnable TICK=new Runnable() {
        @Override public void run() {
            MainActivity a=owner.get();if(a==null||a.isFinishing()||a.isDestroyed())return;
            boolean now=ChristmasClock.active();
            if(now!=last) { last=now;a.render(a.scroll==null?0:a.scroll.getScrollY()); }
            MAIN.postDelayed(this,1000);
        }
    };
    public static void attach(MainActivity a) {
        MAIN.removeCallbacks(TICK);owner=new WeakReference<>(a);last=ChristmasClock.active();
        MAIN.postDelayed(TICK,1000);
        ChristmasMusic.attach(a);
    }
    public static void detach(MainActivity a) {
        if(owner.get()==a) { MAIN.removeCallbacks(TICK);owner.clear(); }
        ChristmasMusic.detach(a);
    }
    public static void paint(MainActivity a) {
        if(a.body==null)return;
        View old=a.body.findViewWithTag(TAG);if(old!=null)a.body.removeView(old);
        View decorations=a.body.findViewWithTag("nyacro.christmas.ornaments");if(decorations!=null)a.body.removeView(decorations);
        if(!ChristmasClock.active())return;
        TextView banner=new TextView(a);banner.setTag(TAG);banner.setText("❄  MERRY CHRISTMAS  ❄\n냐크로와 따뜻한 크리스마스!");
        banner.setTextSize(16);banner.setTextColor(0xfffff4df);banner.setGravity(17);
        int pad=Math.round(14*a.getResources().getDisplayMetrics().density);banner.setPadding(pad,pad,pad,pad);
        GradientDrawable background=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{0xff7c2639,0xff174c38});
        background.setCornerRadius(pad);background.setStroke(Math.max(1,pad/12),0xffe6c77b);banner.setBackground(background);
        LinearLayout.LayoutParams params=new LinearLayout.LayoutParams(-1,-2);params.bottomMargin=pad;
        a.body.addView(banner,0,params);
        a.body.addView(new ChristmasOrnaments(a),1,new LinearLayout.LayoutParams(-1,Math.round(84*a.getResources().getDisplayMetrics().density)));
        ChristmasMusic.paint(a);
        banner.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
    }
}
