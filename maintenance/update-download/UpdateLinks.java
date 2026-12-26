package kr.abyss.helper;
import android.app.*;
import android.content.*;
import android.net.Uri;
import android.widget.*;

/** Visible, recoverable hand-off to a browser; never launches or installs an APK silently. */
public final class UpdateLinks {
    static final String OFFICIAL="https://nyacro-download.partedjelly8.chatgpt.site";
    // Navigation is fixed to the public center; release APK URLs remain metadata only.
    static String link(String ignored){return OFFICIAL;}
    public static int installedCode(Context c){
        try{long code=c.getPackageManager().getPackageInfo(c.getPackageName(),0).getLongVersionCode();return code>0&&code<=Integer.MAX_VALUE?(int)code:Integer.MAX_VALUE;}
        catch(Exception e){return Integer.MAX_VALUE;}
    }
    interface Launcher {void start(Intent intent);}
    static boolean launch(String value,Launcher launcher){
        try{
            Intent view=new Intent(Intent.ACTION_VIEW,Uri.parse(link(value))).addCategory(Intent.CATEGORY_BROWSABLE);
            launcher.start(Intent.createChooser(view,"냐크로 다운로드 센터 열기"));return true;
        }catch(RuntimeException e){return false;}
    }
    public static void open(Activity a,String value,TextView state){
        if(a.isFinishing()||a.isDestroyed())return;
        String url=link(value);state.setTextIsSelectable(true);state.setText("브라우저 선택창을 여는 중…");
        if(launch(url,a::startActivity)){
            state.setText("다운로드 센터에서 Android 다운로드를 누른 뒤 APK를 열어 업데이트하세요.\n다운로드 주소(길게 눌러 복사):\n"+url);
            Toast.makeText(a,"브라우저를 선택해 다운로드 센터를 여세요.",Toast.LENGTH_LONG).show();
        }else{
            state.setText("브라우저를 열지 못했습니다. 아래 주소를 복사해 브라우저에서 여세요.\n"+url);
            TextView guide=new TextView(a);guide.setText("다운로드 주소를 복사해 Chrome 또는 삼성 인터넷에서 여세요.\n\n"+url);guide.setTextIsSelectable(true);guide.setTextColor(0xffedf2ff);guide.setBackgroundColor(0xff101929);guide.setPadding(24,18,24,18);
            AlertDialog dialog=new AlertDialog.Builder(a).setTitle("다운로드 링크 열기 실패").setView(guide)
                .setPositiveButton("링크 복사",(d,w)->copy(a,url)).setNeutralButton("다시 시도",(d,w)->open(a,url,state)).setNegativeButton("닫기",null).show();
            for(int id:new int[]{-1,-2,-3})UiMotion.button(dialog.getButton(id));
        }
    }
    private static void copy(Context c,String url){
        try{ClipboardManager clipboard=(ClipboardManager)c.getSystemService(Context.CLIPBOARD_SERVICE);if(clipboard==null)throw new IllegalStateException();clipboard.setPrimaryClip(ClipData.newPlainText("냐크로 업데이트",url));Toast.makeText(c,"다운로드 주소를 복사했습니다.",Toast.LENGTH_SHORT).show();}
        catch(RuntimeException e){Toast.makeText(c,"주소를 길게 눌러 직접 복사해 주세요.",Toast.LENGTH_LONG).show();}
    }
    public static void blocked(Activity a){Toast.makeText(a,"열려 있는 안내창을 닫은 뒤 다시 눌러 주세요.",Toast.LENGTH_LONG).show();}
}
