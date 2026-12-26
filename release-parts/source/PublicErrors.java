package kr.abyss.helper;

import android.app.*;
import android.content.*;
import android.graphics.Color;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import org.json.*;
import java.io.*;
import java.lang.ref.WeakReference;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.*;
import java.util.concurrent.*;

/** Public archive with explicit per-report consent. Photo inclusion is separately confirmed; settings are never uploaded. */
public final class PublicErrors {
    private static final String URL = "https://tswtbtzprkorggdftauz.supabase.co/functions/v1/nyacro-errors";
    private static final String KEY = "sb_publishable_qGUedoBNgD8uPYFFTzxycQ_Hrf67fVy";
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final ExecutorService IO = Executors.newSingleThreadExecutor();
    private static WeakReference<Activity> activity = new WeakReference<>(null);
    private static AlertDialog prompt;
    private static boolean sending;
    private static SharedPreferences prefs(Context c) { return c.getSharedPreferences("public_error_reports_v1", 0); }
    private static JSONArray records(Context c) {
        try { return new JSONArray(prefs(c).getString("reports", "[]")); }
        catch (Exception e) { return new JSONArray(); }
    }
    static String scrub(String s, int max) {
        if (s == null) return "";
        s = s.replaceAll("(?i)bearer\\s+[A-Za-z0-9._~+/-]+=*", "Bearer [hidden]")
             .replaceAll("(?i)([\"']?(?:token|password|passwd|secret|admin[_-]?key|api[_-]?key|authorization|cookie)[\"']?\\s*[:=]\\s*)[^\\r\\n,;}]+", "$1[hidden]")
             .replaceAll("(?i)(?:[a-z]:\\\\users\\\\|/home/|/Users/)[^\\\\/\\s]+", "[user]")
             .replaceAll("[\\w.+%-]+@[\\w.-]+\\.[A-Za-z]{2,}", "[hidden email]")
             .replaceAll("\\b(?:sb_secret_[A-Za-z0-9_-]+|eyJ[A-Za-z0-9_-]+\\.[A-Za-z0-9_-]+\\.[A-Za-z0-9_-]+)\\b", "[hidden]")
             .replaceAll("[\\p{Cntrl}&&[^\\n\\t]]", "");
        return s.length() <= max ? s : s.substring(s.length() - max);
    }
    static String nickname(String s) {
        s = Normalizer.normalize(s.trim(), Normalizer.Form.NFC);
        int count = s.codePointCount(0, s.length());
        if (count < 1 || count > 20 || s.matches("(?s).*[\\p{C}].*"))
            throw new IllegalArgumentException("닉네임을 1~20자로 입력해 주세요.");
        return s;
    }
    private static String version(Context c) {
        try { return c.getPackageManager().getPackageInfo(c.getPackageName(), 0).versionName; }
        catch (Exception e) { return "1.2.63"; }
    }
    /** Called only when the existing diagnostic recorder stores a real error. */
    public static synchronized void queue(Context context, JSONObject source) {
        try {
            Context c = context.getApplicationContext();
            Evidence.attach(c, source);
            JSONArray old = records(c);
            String reason = scrub(source.optString("stop_reason", "실행 중 오류"), 240);
            long now = System.currentTimeMillis();
            for (int i=0; i<Math.min(5, old.length()); i++) {
                JSONObject item = old.optJSONObject(i);
                if (item != null && reason.equals(item.optString("stop_reason")) && now-item.optLong("queued_at") < 120000) return;
            }
            JSONObject r = new JSONObject();
            String id = source.optString("id");
            try { id = UUID.fromString(id).toString(); } catch (Exception e) { id = UUID.randomUUID().toString(); }
            r.put("id", id).put("platform", c.getResources().getConfiguration().smallestScreenWidthDp>=600 ? "tablet" : "mobile")
             .put("app_version", version(c)).put("stop_reason", reason)
             .put("logs", scrub(source.optString("logs"), 32000)).put("content", scrub(source.optString("content"), 80))
             .put("occurred_at", Long.toString(source.optLong("occurred_at", now)))
             .put("status", "pending").put("queued_at", now);
            if(source.optJSONObject("screenshot")!=null)r.put("screenshot",new JSONObject(source.getJSONObject("screenshot").toString()));
            JSONArray next = new JSONArray().put(r);
            for (int i=0; i<Math.min(19, old.length()); i++) next.put(old.get(i));
            if (!prefs(c).edit().putString("reports", next.toString()).commit()) return;
            MAIN.post(() -> offer(c, true));
        } catch (Exception ignored) { /* Local diagnostics remain available even if public reporting fails. */ }
    }
    public static void attach(Activity a) {
        activity = new WeakReference<>(a);
        MAIN.postDelayed(() -> { if (activity.get()==a && !a.isFinishing()) offer(a, false); }, 500);
    }
    public static void detach(Activity a) {
        if (activity.get()==a) activity.clear();
    }
    private static synchronized void mark(Context c, String id, String state) throws Exception {
        JSONArray all = records(c);
        for (int i=0; i<all.length(); i++) {
            JSONObject r = all.optJSONObject(i);
            if (r!=null && id.equals(r.optString("id"))) r.put("status", state);
        }
        if (!prefs(c).edit().putString("reports", all.toString()).commit()) throw new IOException();
    }
    private static JSONObject pending(Context c) {
        JSONArray all = records(c);
        for (int i=0; i<all.length(); i++) {
            JSONObject r = all.optJSONObject(i);
            if (r!=null && "pending".equals(r.optString("status"))) return r;
        }
        return null;
    }
    private static void notifyPending(Context c) {
        try {
            NotificationManager manager = (NotificationManager)c.getSystemService(Context.NOTIFICATION_SERVICE);
            manager.createNotificationChannel(new NotificationChannel("nyacro_errors", "오류 정보 전송 확인", NotificationManager.IMPORTANCE_DEFAULT));
            Intent intent = c.getPackageManager().getLaunchIntentForPackage(c.getPackageName());
            if (intent==null) return;
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP);
            PendingIntent pi = PendingIntent.getActivity(c, 8203, intent, PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
            manager.notify(8203, new Notification.Builder(c, "nyacro_errors").setSmallIcon(android.R.drawable.stat_notify_error)
                .setContentTitle("오류 정보를 보내시겠습니까?").setContentText("눌러서 공개할 내용과 닉네임을 확인하세요.")
                .setContentIntent(pi).setAutoCancel(true).build());
        } catch (Exception ignored) { }
    }
    private static TextView text(Context c, String value) {
        TextView view = new TextView(c); view.setText(value); view.setTextSize(15); view.setTextColor(0xffedf2ff);
        view.setPadding(12, 10, 12, 10); view.setTextIsSelectable(true); return view;
    }
    private static LinearLayout column(Context c) {
        LinearLayout v = new LinearLayout(c); v.setOrientation(LinearLayout.VERTICAL); v.setPadding(18, 14, 18, 14); v.setBackgroundColor(0xff101929); return v;
    }
    private static void cat(Button button) {
        CatButtons.ensure(button);
    }
    private static Button button(Context c, String title, Runnable action) {
        Button b = new Button(c); b.setText(title); b.setAllCaps(false); cat(b); b.setOnClickListener(v -> action.run()); return b;
    }
    private static void offer(Context fallback, boolean allowOverlay) {
        if (prompt!=null && prompt.isShowing()) return;
        JSONObject report = pending(fallback); if (report==null) return;
        Activity a = activity.get();
        boolean overlay = a==null || a.isFinishing();
        if (overlay && (!allowOverlay || !Settings.canDrawOverlays(fallback))) { notifyPending(fallback); return; }
        Context c = overlay ? new ContextThemeWrapper(fallback, android.R.style.Theme_Material_Dialog_Alert) : a;
        try {
            LinearLayout body = column(c);
            body.addView(text(c, "닉네임과 오류 당시 진행 로그가 공개 오류 보관함에 등록됩니다. 사진 포함을 선택하면 게임 화면도 공개됩니다.\n사진의 채팅·캐릭터 이름을 확인한 뒤 전송해 주세요. 설정 파일은 보내지 않습니다."));
            EditText name = new EditText(c); name.setSingleLine(true); name.setTextColor(Color.WHITE);
            name.setHintTextColor(0xffa0acc0); name.setHint("처음 한 번 닉네임 입력 (1~20자)"); name.setText(prefs(c).getString("nickname", "")); body.addView(name);
            TextView preview = text(c, "오류: "+report.optString("stop_reason")+"\n버전: "+report.optString("app_version")+"\n\n"+report.optString("logs"));
            ScrollView scroll = new ScrollView(c); scroll.addView(preview); body.addView(scroll, new LinearLayout.LayoutParams(-1, Math.round(180*c.getResources().getDisplayMetrics().density)));
            CheckBox includePhoto=new CheckBox(c);includePhoto.setTextColor(Color.WHITE);
            JSONObject photo=report.optJSONObject("screenshot");
            includePhoto.setText("화면 사진도 포함");includePhoto.setChecked(photo!=null);includePhoto.setEnabled(photo!=null);
            if(photo!=null){addPhoto(c,body,photo,120);body.addView(text(c,"오류 직전 게임 화면 · "+new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss",java.util.Locale.ROOT).format(new java.util.Date(photo.optLong("captured_at")))));}
            else body.addView(text(c,"저장된 오류 직전 화면이 없습니다."));
            body.addView(includePhoto);
            TextView status = text(c, "파일 다운로드는 공개 보관함에 등록하지 않습니다. 저장한 ZIP을 ChatGPT에 직접 첨부해 주세요."); body.addView(status);
            ScrollView consentScroll=new ScrollView(c);consentScroll.addView(body);
            AlertDialog dialog = new AlertDialog.Builder(c).setTitle("오류 정보 보내기").setView(consentScroll)
                .setPositiveButton("확인 · 공개 전송", null).setNegativeButton("취소", null).setNeutralButton("파일 다운로드",null).create();
            if (overlay) dialog.getWindow().setType(WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY);
            prompt = dialog; sending = false;
            Runnable cancel = () -> {
                if (sending) return;
                try { mark(c, report.optString("id"), "cancelled"); dialog.dismiss(); }
                catch (Exception e) { status.setText("기록 상태를 저장하지 못했습니다."); }
            };
            dialog.setCanceledOnTouchOutside(false);
            dialog.setOnCancelListener(d -> cancel.run());
            dialog.setOnDismissListener(d -> { prompt=null; MAIN.postDelayed(() -> offer(fallback, false), 300); });
            dialog.show();
            Button yes=dialog.getButton(-1), no=dialog.getButton(-2), download=dialog.getButton(-3); cat(yes); cat(no);cat(download);
            download.setOnClickListener(v->{
                if(sending)return;
                try{
                    String nick=nickname(name.getText().toString());
                    if(!prefs(c).edit().putString("nickname",nick).commit())throw new IOException();
                    JSONObject local=new JSONObject(report.toString()).put("nickname",nick);
                    if(!includePhoto.isChecked())local.remove("screenshot");
                    ErrorDownload.save(c,local);
                }catch(Exception e){name.setError("닉네임을 1~20자로 입력하고 저장 공간을 확인해 주세요.");}
            });
            no.setOnClickListener(v -> cancel.run());
            dialog.setOnKeyListener((d,key,event)-> sending && key==KeyEvent.KEYCODE_BACK);
            yes.setOnClickListener(v -> {
                final String nick;
                try {
                    nick = nickname(name.getText().toString());
                    if (!prefs(c).edit().putString("nickname", nick).commit()) throw new IOException();
                } catch (Exception e) { name.setError("닉네임을 1~20자로 입력하고 저장 공간을 확인해 주세요."); return; }
                final boolean sendPhoto=includePhoto.isChecked();
                includePhoto.setEnabled(false);sending=true;download.setEnabled(false); yes.setEnabled(false); no.setEnabled(false); name.setEnabled(false); status.setText("오류 정보를 보내는 중…");
                IO.execute(() -> {
                    String error=null;
                    try {
                        JSONObject fields = new JSONObject();
                        for (String key:new String[]{"platform","app_version","stop_reason","logs","content","occurred_at"}) fields.put(key, report.opt(key));
                        if(sendPhoto&&photo!=null)fields.put("screenshot",photo);
                        call(new JSONObject().put("consent_screenshot",sendPhoto).put("op","errors_submit").put("report_id", report.getString("id"))
                            .put("nickname",nick).put("consent_public",true).put("report",fields));
                        mark(c,report.getString("id"),"sent");
                    } catch(Exception e) { error="전송하지 못했습니다. 인터넷 연결을 확인하고 다시 시도해 주세요."; }
                    final String failure=error;
                    MAIN.post(() -> {
                        sending=false; if (!dialog.isShowing()) return;
                        if (failure==null) { Toast.makeText(c,"오류 정보를 보냈습니다.",Toast.LENGTH_SHORT).show(); dialog.dismiss(); }
                        else { status.setText(failure);download.setEnabled(true);includePhoto.setEnabled(photo!=null); yes.setEnabled(true); no.setEnabled(true); name.setEnabled(true); }
                    });
                });
            });
        } catch (Exception e) { prompt=null; notifyPending(fallback); }
    }
    static JSONObject call(JSONObject body) throws Exception {
        HttpURLConnection connection = (HttpURLConnection)new URL(URL).openConnection();
        try {
            connection.setConnectTimeout(10000); connection.setReadTimeout(12000); connection.setRequestMethod("POST");
            connection.setRequestProperty("apikey",KEY); connection.setRequestProperty("Content-Type","application/json; charset=utf-8"); connection.setDoOutput(true);
            byte[] bytes=body.toString().getBytes(StandardCharsets.UTF_8);
            try(OutputStream out=connection.getOutputStream()) { out.write(bytes); }
            if(connection.getResponseCode()!=200) throw new IOException();
            ByteArrayOutputStream data=new ByteArrayOutputStream(); byte[] block=new byte[4096];
            try(InputStream in=connection.getInputStream()) {
                int count; while((count=in.read(block))!=-1) { if(data.size()+count>700000) throw new IOException(); data.write(block,0,count); }
            }
            JSONObject result=new JSONObject(new String(data.toByteArray(),StandardCharsets.UTF_8));
            if(!result.optBoolean("ok")) throw new IOException(); return result;
        } finally { connection.disconnect(); }
    }
    /** Invoked by the existing settings button, with no administrator gate. */
    public static void open(Activity a) {
        LinearLayout body=column(a); TextView status=text(a,"불러오는 중…"); body.addView(status);
        body.addView(text(a,"누구나 공개된 오류 기록을 볼 수 있습니다. 닉네임은 사용자가 입력한 이름입니다."));
        LinearLayout rows=column(a); ScrollView scroll=new ScrollView(a); scroll.addView(rows);
        body.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout controls=new LinearLayout(a); body.addView(controls);
        AlertDialog dialog=new AlertDialog.Builder(a).setTitle("오류 보관함").setView(body).setNegativeButton("닫기",null).create();
        dialog.show(); cat(dialog.getButton(-2));
        dialog.getWindow().setLayout(-1,Math.round(a.getResources().getDisplayMetrics().heightPixels*.8f));
        final int[] offset={0},total={0}; final boolean[] busy={false};
        Runnable[] refresh=new Runnable[1];
        refresh[0]=()-> {
            if(busy[0]) return; busy[0]=true; status.setText("불러오는 중…");
            IO.execute(()-> {
                JSONObject result=null;
                try { result=call(new JSONObject().put("op","errors_list").put("offset",offset[0])); } catch(Exception ignored) { }
                final JSONObject response=result;
                MAIN.post(()-> {
                    busy[0]=false; if(!dialog.isShowing()||a.isFinishing()) return;
                    if(response==null) { status.setText("연결하지 못했습니다. 새로고침으로 다시 시도해 주세요."); return; }
                    total[0]=response.optInt("total"); rows.removeAllViews();
                    status.setText(total[0]==0 ? "공개된 오류 기록이 없습니다." : "전체 "+total[0]+"건 · "+(offset[0]/20+1)+"페이지");
                    JSONArray reports=response.optJSONArray("reports"); if(reports==null) return;
                    for(int i=0;i<reports.length();i++) {
                        JSONObject r=reports.optJSONObject(i); if(r==null)continue;
                        rows.addView(button(a,r.optString("nickname")+" · "+r.optString("platform")+" / "+r.optString("app_version")+"\n"+r.optString("stop_reason"),()->detail(a,r.optString("id"))));
                    }
                });
            });
        };
        controls.addView(button(a,"이전",()-> { if(!busy[0]) { offset[0]=Math.max(0,offset[0]-20);refresh[0].run(); } }));
        controls.addView(button(a,"다음",()-> { if(!busy[0]&&offset[0]+20<total[0]) { offset[0]+=20;refresh[0].run(); } }));
        controls.addView(button(a,"새로고침",refresh[0])); refresh[0].run();
    }
    private static void addPhoto(Context c,LinearLayout body,JSONObject photo,int dp) {
        try {
            String encoded=photo.optString("data");if(encoded.length()>174764||!"image/jpeg".equals(photo.optString("mime")))return;
            byte[] bytes=android.util.Base64.decode(encoded,android.util.Base64.DEFAULT);if(bytes.length>131072)return;
            android.graphics.BitmapFactory.Options info=new android.graphics.BitmapFactory.Options();info.inJustDecodeBounds=true;
            android.graphics.BitmapFactory.decodeByteArray(bytes,0,bytes.length,info);
            if(info.outWidth<1||info.outHeight<1||info.outWidth>960||info.outHeight>960)return;
            android.graphics.Bitmap bitmap=android.graphics.BitmapFactory.decodeByteArray(bytes,0,bytes.length);
            if(bitmap==null)return;ImageView view=new ImageView(c);view.setImageBitmap(bitmap);view.setAdjustViewBounds(true);view.setScaleType(ImageView.ScaleType.FIT_CENTER);
            body.addView(view,new LinearLayout.LayoutParams(-1,Math.round(dp*c.getResources().getDisplayMetrics().density)));
        }catch(Exception|OutOfMemoryError ignored){}
    }
    private static void detail(Activity a,String id) {
        IO.execute(()-> {
            JSONObject result=null;
            try { result=call(new JSONObject().put("op","errors_read").put("report_id",id)).getJSONObject("report"); } catch(Exception ignored) { }
            final JSONObject r=result;
            MAIN.post(()-> {
                if(a.isFinishing()||a.isDestroyed())return;
                if(r==null) { Toast.makeText(a,"오류 기록을 불러오지 못했습니다.",Toast.LENGTH_SHORT).show();return; }
                StringBuilder message=new StringBuilder();
                for(String key:new String[]{"nickname","platform","app_version","occurred_at","stop_reason","logs"}) message.append(key).append(": ").append(r.optString(key)).append("\n\n");
                ScrollView scroll=new ScrollView(a); LinearLayout content=column(a); content.addView(text(a,message.toString()));
                if(r.optJSONObject("screenshot")!=null)addPhoto(a,content,r.optJSONObject("screenshot"),480);
                else content.addView(text(a,"이 기록에는 화면 사진이 없습니다."));
                scroll.addView(content);
                AlertDialog d=new AlertDialog.Builder(a).setTitle("오류 상세").setView(scroll).setPositiveButton("닫기",null).setNeutralButton("파일 다운로드",null).show();cat(d.getButton(-1));cat(d.getButton(-3));
                d.getButton(-3).setOnClickListener(v->ErrorDownload.save(a,r));
            });
        });
    }
}
