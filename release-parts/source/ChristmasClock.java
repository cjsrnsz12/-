package kr.abyss.helper;
import java.util.Calendar;
import java.util.TimeZone;

public final class ChristmasClock {
    public static boolean active(long millis) {
        Calendar c=Calendar.getInstance(TimeZone.getTimeZone("Asia/Seoul"),java.util.Locale.ROOT);c.setTimeInMillis(millis);
        return c.get(Calendar.YEAR)==2026 && c.get(Calendar.MONTH)==Calendar.DECEMBER && c.get(Calendar.DAY_OF_MONTH)>=25 && c.get(Calendar.DAY_OF_MONTH)<=31;
    }
    public static boolean active() { return active(System.currentTimeMillis()); }
    public static int color(int original,String role,boolean light) {
        return colorAt(original,role,light,System.currentTimeMillis());
    }
    public static int colorAt(int original,String role,boolean light,long now) {
        if(!active(now))return original;
        switch(role) {
            case "background":return light?0xfffff5e5:0xff28151e;
            case "surface":return light?0xfffffaf0:0xff173b2e;
            case "accent":return 0xff26774f;
            case "onAccent":return 0xfffffaf0;
            case "text":return light?0xff491c27:0xfffff4df;
            case "muted":return light?0xff765851:0xffcbbf9f;
            case "border":return light?0xffd7ad91:0xffba9c62;
            case "link":return light?0xffa32c40:0xfff5d68e;
            default:return original;
        }
    }
}
