package cn.moss.read;
import android.app.*;
import android.content.*;
import android.os.*;
import android.media.*;
import android.media.session.*;
import android.widget.Toast;
import java.io.*;
import java.nio.file.Files;
import java.util.concurrent.*;

public class Player extends Service {
 static Player live;
 static Runnable listener;
 String book,title;
 int chapter,start,end,minutes;
 long deadline;
 boolean paused,prepared,waiting,done;
 MediaSession session;
 MediaPlayer mp;
 SharedPreferences prefs;
 PowerManager.WakeLock wake;
 Handler handler=new Handler(Looper.getMainLooper());
 ExecutorService worker=Executors.newFixedThreadPool(2);
 volatile int serial;
 MediaPlayer standby;
 boolean ready,linked;
 final Narration.Queue buffer=new Narration.Queue();
 Narration.Part pending,current;
 int cursorChapter,cursorOffset,retries;
 int running;boolean reading,eof,registered,backoff;
 android.net.wifi.WifiManager.WifiLock wifi;
 final Runnable retry=()->{backoff=false;fill();};
 final android.net.ConnectivityManager.NetworkCallback network=new android.net.ConnectivityManager.NetworkCallback(){
 public void onAvailable(android.net.Network n){handler.post(()->{if(!done&&book!=null&&retries>0){handler.removeCallbacks(retry);retry.run();}});}
 };
 AudioManager audio;
 AudioFocusRequest focus;
 final Runnable alarm=()->finish(null);
 final BroadcastReceiver noisy=new BroadcastReceiver(){public void onReceive(Context c,Intent i){pause();}};
 public IBinder onBind(Intent i){return null;}
 public void onCreate(){
 super.onCreate();live=this;prefs=getSharedPreferences("books",0);
 wake=getSystemService(PowerManager.class).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK,"qingjian:reading");wake.setReferenceCounted(false);
 try{
 wifi=getApplicationContext().getSystemService(android.net.wifi.WifiManager.class).createWifiLock(android.net.wifi.WifiManager.WIFI_MODE_FULL_HIGH_PERF,"qingjian:audio");wifi.setReferenceCounted(false);
 }catch(Exception ignored){}
 try{getSystemService(android.net.ConnectivityManager.class).registerDefaultNetworkCallback(network);registered=true;}catch(Exception ignored){}
 audio=getSystemService(AudioManager.class);
 focus=new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN).setAudioAttributes(attrs()).setOnAudioFocusChangeListener(x->{if(x<0)pause();}).build();
 session=new MediaSession(this,"QingJian");
 session.setCallback(new MediaSession.Callback(){
 public void onPlay(){resume();}
 public void onPause(){pause();}
 public void onStop(){finish(null);}
 public void onSkipToNext(){skip(1);}
 public void onSkipToPrevious(){skip(-1);}
 });
 getSystemService(NotificationManager.class).createNotificationChannel(new NotificationChannel("listen","听书播放",NotificationManager.IMPORTANCE_LOW));
 IntentFilter filter=new IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY);
 if(Build.VERSION.SDK_INT>=33)registerReceiver(noisy,filter,Context.RECEIVER_NOT_EXPORTED);else registerReceiver(noisy,filter);
 }
 AudioAttributes attrs(){return new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build();}
 PendingIntent action(String a){return PendingIntent.getService(this,0,new Intent(this,Player.class).setAction(a),PendingIntent.FLAG_IMMUTABLE);}
 float speed(){return prefs.getFloat("rate",1f);}
 void update(){
 if(done||book==null)return;if(deadline!=0&&SystemClock.elapsedRealtime()>=deadline){finish(null);return;}
 String detail=(waiting&&retries>0?"等待网络 · ":"")+"第 "+(chapter+1)+" 节  ·  "+speed()+"×"+(deadline>0?"  ·  "+minutes+" 分钟定时":"");
 PendingIntent open=PendingIntent.getActivity(this,0,new Intent(this,Main.class).setAction("listen").addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP|Intent.FLAG_ACTIVITY_CLEAR_TOP),PendingIntent.FLAG_IMMUTABLE);
 session.setSessionActivity(open);
 session.setMetadata(new MediaMetadata.Builder().putString(MediaMetadata.METADATA_KEY_TITLE,title).putString(MediaMetadata.METADATA_KEY_ARTIST,detail).build());
 session.setPlaybackState(new PlaybackState.Builder().setActions(PlaybackState.ACTION_PLAY|PlaybackState.ACTION_PAUSE|PlaybackState.ACTION_PLAY_PAUSE|PlaybackState.ACTION_STOP|PlaybackState.ACTION_SKIP_TO_PREVIOUS|PlaybackState.ACTION_SKIP_TO_NEXT).setState(paused?PlaybackState.STATE_PAUSED:prepared?PlaybackState.STATE_PLAYING:PlaybackState.STATE_BUFFERING,PlaybackState.PLAYBACK_POSITION_UNKNOWN,paused?0:speed()).build());
 session.setActive(true);
 Notification n=new Notification.Builder(this,"listen").setSmallIcon(getApplicationInfo().icon).setContentTitle(title).setContentText(detail).setContentIntent(open).setVisibility(Notification.VISIBILITY_PUBLIC).setOngoing(true).setOnlyAlertOnce(true)
 .addAction(android.R.drawable.ic_media_previous,"上一节",action("prev"))
 .addAction(paused?android.R.drawable.ic_media_play:android.R.drawable.ic_media_pause,paused?"继续":"暂停",action(paused?"play":"pause"))
 .addAction(android.R.drawable.ic_media_next,"下一节",action("next"))
 .addAction(android.R.drawable.ic_menu_close_clear_cancel,"结束",action("stop"))
 .setStyle(new Notification.MediaStyle().setMediaSession(session.getSessionToken()).setShowActionsInCompactView(0,1,2)).build();
 startForeground(42,n);signal();
 }
 static void signal(){if(listener!=null)listener.run();}
 public int onStartCommand(Intent i,int flags,int sid){
 String a=i==null?"stop":i.getAction();
 if("start".equals(a)){
 book=i.getStringExtra("book");title=prefs.getString("n_"+book,"青简");done=false;paused=false;
 chapter=i.getIntExtra("chapter",0);start=end=i.getIntExtra("offset",0);deadline=0;update();
 if(audio.requestAudioFocus(focus)!=AudioManager.AUDIOFOCUS_REQUEST_GRANTED)finish("暂时无法获取音频焦点");
 else{timer(i.getIntExtra("minutes",0));load(chapter,i.getIntExtra("offset",0));}
 }else if(book==null||"stop".equals(a))finish(null);
 else if("play".equals(a))resume();else if("pause".equals(a))pause();else skip("next".equals(a)?1:-1);
 return START_NOT_STICKY;
 }
 void timer(int m){handler.removeCallbacks(alarm);minutes=m;deadline=m==0?0:SystemClock.elapsedRealtime()+m*60000L;if(m>0)handler.postDelayed(alarm,m*60000L);update();}
 void rate(float r){prefs.edit().putFloat("rate",r).apply();if(prepared&&!paused){applyRate();track();}update();}
 void applyRate(){try{mp.setPlaybackParams(new PlaybackParams().setPitch(1).setSpeed(speed()));}catch(Exception e){Toast.makeText(this,"设备不支持该倍速",0).show();}}
 void pause(){if(paused||done)return;paused=true;if(prepared)mp.pause();handler.removeCallbacks(tick);unlock();update();}
 void resume(){if(!paused||done)return;if(audio.requestAudioFocus(focus)!=AudioManager.AUDIOFOCUS_REQUEST_GRANTED)return;
 if(deadline>0&&deadline<=SystemClock.elapsedRealtime()){finish(null);return;}
 paused=false;lock();if(prepared){mp.start();applyRate();track();}handler.removeCallbacks(retry);retry.run();update();}
 void lock(){if(!paused){wake.acquire(600000);if(running>0&&wifi!=null&&!wifi.isHeld())try{wifi.acquire();}catch(Exception ignored){}}}
 void freeWifi(){if(wifi!=null&&wifi.isHeld())try{wifi.release();}catch(Exception ignored){}}
 void unlock(){freeWifi();if(wake.isHeld())wake.release();}
 final Runnable tick=this::track;
 void track(){
 handler.removeCallbacks(tick);
 if(current==null||mp==null||!prepared||paused)return;
 int ms=mp.getCurrentPosition();
 Narration.Cue line=null;
 for(Narration.Cue c:current.timing.cues){
 if(c.ms>ms&&line!=null){
 handler.postDelayed(tick,Math.max(25,(long)((c.ms-ms)/speed())));break;
 }
 line=c;
 }
 if(line!=null&&(start!=current.offset+line.left||end!=current.offset+line.right)){
 start=current.offset+line.left;end=current.offset+line.right;signal();
 }
 }
 void skip(int delta){int c=chapter+delta;if(c>=0&&c<prefs.getInt("c"+book,0))load(c,0);}
 void clear(){
 serial++;buffer.discard();
 if(mp!=null){mp.release();mp=null;}prepared=false;
 if(standby!=null){standby.release();standby=null;}ready=linked=false;
 handler.removeCallbacks(tick);handler.removeCallbacks(retry);freeWifi();
 current=pending=null;reading=eof=backoff=false;running=retries=0;
 }
 void load(int c,int offset){
 clear();cursorChapter=chapter=c;cursorOffset=start=end=offset;waiting=true;lock();
 saveChapter();update();fill();
 }
 void saveChapter(){prefs.edit().putInt("i"+book,chapter).putInt("y"+book,0).apply();}
 int cached(){return buffer.playable(standby!=null);}
 void fill(){
 if(done||paused||backoff)return;
 int token=serial;
 while(running<2){
 Narration.Part item=buffer.available();
 if(item==null)break;
 synth(item,token);
 }
 if(running==0)freeWifi();
 if(running>=2||reading||eof||!buffer.hasRoom(standby!=null))return;
 reading=true;
 int c=cursorChapter,o=cursorOffset,count=prefs.getInt("c"+book,0);
 File folder=new File(getFilesDir(),book);
 worker.execute(()->{
 if(token!=serial)return;
 try{
 Narration.Part part=Narration.read(folder,count,c,o);
 handler.post(()->{
 if(token!=serial)return;
 reading=false;
 if(part==null)eof=true;
 else{cursorChapter=part.chapter;cursorOffset=part.offset+part.text.length();buffer.addLast(part);}
 pump();fill();
 });
 }catch(Exception ex){handler.post(()->{if(token==serial)finish("章节读取失败");});}
 });
 }
 void synth(Narration.Part part,int token){
 String speaker=Main.codes[prefs.getInt("speaker",0)];
 Edge req=new Edge();part.request=req;running++;lock();
 worker.execute(()->{
 if(token!=serial)return;
 File tmp=null;
 try{
 tmp=File.createTempFile("voice",".mp3",getCacheDir());
 req.synthesize(speaker,part.text,tmp);
 File audio=tmp;
 handler.post(()->{
 if(token!=serial){audio.delete();return;}
 running--;part.request=null;part.file=audio;part.timing=req.timing;
 if(!backoff)retries=0;
 if(running==0)freeWifi();
 pump();fill();if(!waiting)signal();
 });
 }catch(Exception ex){
 boolean local=tmp==null;if(tmp!=null)tmp.delete();
 handler.post(()->{
 if(token!=serial)return;
 running--;part.request=null;
 if(running==0)freeWifi();
 if(local){finish("无法写入音频缓存");return;}
 retries=Math.min(5,retries+1);backoff=true;
 handler.removeCallbacks(retry);
 if(!paused){handler.postDelayed(retry,1000L<<retries);if(waiting){if(running==0)unlock();update();}}
 });
 }
 });
 }
 void pump(){
 if(done||standby!=null)return;
 if(buffer.isEmpty()){if(waiting&&eof)finish("全书已读完");return;}
 if(buffer.peekFirst().file==null)return;
 pending=buffer.removeFirst();File file=pending.file;int token=serial;
 try{
 MediaPlayer m=new MediaPlayer();standby=m;
 if(mp!=null)m.setAudioSessionId(mp.getAudioSessionId());m.setAudioAttributes(attrs());m.setDataSource(file.getPath());
 m.setOnPreparedListener(v->{
 if(token!=serial||standby!=v)return;
 ready=true;
 if(waiting)advance();
 else if(mp!=null){try{mp.setNextMediaPlayer(v);linked=true;}catch(RuntimeException ignored){}signal();}
 });
 m.setOnCompletionListener(v->{
 if(serial!=token||mp!=v)return;
 prepared=false;mp=null;v.release();advance();
 });
 m.setOnErrorListener((v,x,y)->{if(token==serial&&(v==mp||v==standby))finish("音频播放失败");return true;});
 m.prepareAsync();
 }catch(Exception e){finish("音频无法打开");}finally{file.delete();}
 }
 void advance(){
 if(deadline!=0&&SystemClock.elapsedRealtime()>=deadline){finish(null);return;}
 if(!ready){
 waiting=true;pump();if(retries>0&&running==0)unlock();if(!done)update();return;}
 mp=standby;standby=null;ready=false;waiting=false;prepared=true;
 current=pending;pending=null;
 if(chapter!=current.chapter){chapter=current.chapter;saveChapter();}
 start=end=current.offset;lock();
 try{
 if(paused){if(linked&&mp.isPlaying())mp.pause();}
 else{if(!linked||!mp.isPlaying())mp.start();applyRate();}
 linked=false;current.timing.complete(mp.getDuration());track();pump();fill();update();
 }catch(RuntimeException e){finish("播放衔接失败");}
 }
 void finish(String message){
 if(done)return;done=true;handler.removeCallbacks(alarm);clear();unlock();audio.abandonAudioFocusRequest(focus);session.setActive(false);if(live==this)live=null;signal();
 if(message!=null)Toast.makeText(this,message,1).show();stopForeground(STOP_FOREGROUND_REMOVE);stopSelf();
 }
 public void onDestroy(){finish(null);if(registered)getSystemService(android.net.ConnectivityManager.class).unregisterNetworkCallback(network);unregisterReceiver(noisy);session.release();worker.shutdownNow();super.onDestroy();}
}

