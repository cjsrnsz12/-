package kr.abyss.helper;
import android.app.*;
import android.content.*;
import android.content.res.AssetFileDescriptor;
import android.content.pm.ServiceInfo;
import android.media.*;
import android.os.*;

/** Explicit media foreground service: window changes do not end the user's BGM. */
public final class ChristmasPlaybackService extends Service {
    private static volatile boolean active,requested;
    private static final String MUTE="kr.abyss.helper.CHRISTMAS_MUTE";
    private final Handler handler=new Handler(Looper.getMainLooper());
    private MediaPlayer player;
    private AudioManager manager;
    private AudioFocusRequest focusRequest;
    private boolean ready,focused;
    private final Runnable tick=new Runnable(){public void run(){
        if(!ChristmasClock.active()||!enabled(ChristmasPlaybackService.this)){stopSelf();return;}
        try{if(ready&&player!=null){
            if(manager.getMode()!=AudioManager.MODE_NORMAL){if(player.isPlaying())player.pause();}
            else if(focused&&!player.isPlaying())player.start();
        }}catch(Exception e){stopSelf();return;}
        handler.postDelayed(this,1000);
    }};
    static SharedPreferences preferences(Context c){return c.getSharedPreferences("christmas_music_v1",0);}
    static boolean enabled(Context c){return preferences(c).getBoolean("enabled",true);}
    public static void begin(Context c){
        if(active||requested||!ChristmasClock.active()||!enabled(c))return;
        requested=true;
        try{c.startForegroundService(new Intent(c,ChristmasPlaybackService.class));}
        catch(Exception e){requested=false;}
    }
    public static void end(Context c){requested=false;try{c.stopService(new Intent(c,ChristmasPlaybackService.class));}catch(Exception ignored){}}
    @Override public void onCreate(){super.onCreate();active=true;requested=false;}
    @Override public int onStartCommand(Intent intent,int flags,int id){
        if(intent!=null&&MUTE.equals(intent.getAction())){preferences(this).edit().putBoolean("enabled",false).commit();stopSelf();return START_NOT_STICKY;}
        if(!ChristmasClock.active()||!enabled(this)){stopSelf();return START_NOT_STICKY;}
        try{
            NotificationManager notifications=(NotificationManager)getSystemService(NOTIFICATION_SERVICE);
            NotificationChannel channel=new NotificationChannel("christmas_music","크리스마스 BGM",NotificationManager.IMPORTANCE_LOW);
            channel.setSound(null,null);notifications.createNotificationChannel(channel);
            PendingIntent mute=PendingIntent.getService(this,9102,new Intent(this,ChristmasPlaybackService.class).setAction(MUTE),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
            Notification.Builder builder=new Notification.Builder(this,"christmas_music").setSmallIcon(android.R.drawable.ic_media_play)
                .setContentTitle("크리스마스 BGM").setContentText("All I Want for Christmas Is You")
                .setOngoing(true).setOnlyAlertOnce(true).setSound(null).setCategory(Notification.CATEGORY_TRANSPORT)
                .addAction(new Notification.Action.Builder(android.R.drawable.ic_media_pause,"음악 끄기",mute).build());
            Intent launch=getPackageManager().getLaunchIntentForPackage(getPackageName());
            if(launch!=null)builder.setContentIntent(PendingIntent.getActivity(this,9103,launch,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE));
            startForeground(9101,builder.build(),ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK);
            if(player==null)prepare();
            handler.removeCallbacks(tick);handler.post(tick);
            return START_STICKY;
        }catch(Exception e){stopSelf();return START_NOT_STICKY;}
    }
    private void prepare() throws Exception {
        manager=(AudioManager)getSystemService(AUDIO_SERVICE);
        AudioAttributes attributes=new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build();
        focusRequest=new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK).setAudioAttributes(attributes)
            .setOnAudioFocusChangeListener(change->{
                if(player==null)return;
                try{
                    if(change==AudioManager.AUDIOFOCUS_GAIN){focused=true;player.setVolume(1f,1f);if(ready&&ChristmasClock.active()&&enabled(this))player.start();}
                    else if(change==AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK||change==AudioManager.AUDIOFOCUS_LOSS){focused=true;player.setVolume(.65f,.65f);}
                    else{focused=false;if(ready&&player.isPlaying())player.pause();}
                }catch(Exception ignored){}
            },handler).build();
        focused=manager.requestAudioFocus(focusRequest)==AudioManager.AUDIOFOCUS_REQUEST_GRANTED;
        if(!focused){stopSelf();return;}
        MediaPlayer created=new MediaPlayer();player=created;created.setAudioAttributes(attributes);
        created.setWakeMode(getApplicationContext(),PowerManager.PARTIAL_WAKE_LOCK);
        try(AssetFileDescriptor asset=getAssets().openFd("christmas_bgm.mp3")){created.setDataSource(asset.getFileDescriptor(),asset.getStartOffset(),asset.getLength());}
        created.setLooping(true);created.setVolume(1f,1f);
        created.setOnPreparedListener(p->{if(player!=p)return;ready=true;if(focused&&ChristmasClock.active()&&enabled(this))p.start();else stopSelf();});
        created.setOnErrorListener((p,what,extra)->{stopSelf();return true;});created.prepareAsync();
    }
    @Override public void onTaskRemoved(Intent root){stopSelf();super.onTaskRemoved(root);}
    @Override public void onDestroy(){
        active=false;requested=false;handler.removeCallbacksAndMessages(null);
        if(player!=null){try{player.release();}catch(Exception ignored){}player=null;}
        if(manager!=null&&focusRequest!=null)try{manager.abandonAudioFocusRequest(focusRequest);}catch(Exception ignored){}
        stopForeground(STOP_FOREGROUND_REMOVE);super.onDestroy();
    }
    @Override public IBinder onBind(Intent intent){return null;}
}
