package cn.moss.read;
import android.app.*;
import java.util.concurrent.*;
import org.json.*;
import android.content.*;
import android.net.Uri;
import android.os.*;
import android.widget.*;
import android.view.*;
import android.graphics.*;
import android.graphics.drawable.*;
import java.util.*;
import java.io.*;
import java.nio.file.*;
public class Main extends Activity {
 SharedPreferences p; LinearLayout root;int fg,bg,green,card,muted;
 String id,body;int pos;ScrollView sv;TextView article;boolean fav,playing;volatile int generation;
 int dp(int x){return Math.round(getResources().getDisplayMetrics().density*x);}
 void msg(String s){Toast.makeText(this,s,Toast.LENGTH_LONG).show();}
 public void onCreate(Bundle b){
 super.onCreate(b);p=getSharedPreferences("books",0);
 p.edit().remove("route15").remove("mirror16").apply();
 if(p.contains("line08"))p.edit().remove("line08").apply();
 jobs.execute(()->{try{Session.restore(p,api);}catch(Exception ex){ui(()->msg("无法读取已保存会话，请重新登录"));}ui(()->{restored=true;if(tab==2)settings();});});
 root=new LinearLayout(this);root.setOrientation(1);setContentView(root);
 root.setOnApplyWindowInsetsListener((v,w)->{v.setPadding(dp(16),w.getSystemWindowInsetTop()+dp(12),dp(16),w.getSystemWindowInsetBottom()+dp(10));return w;});
 if("listen".equals(getIntent().getAction())&&Player.live!=null)showPlayer();else go(p.getInt("home",0));
 }
 TextView autoButton,bookLabel;
 boolean rolling;
 int level,loadId;
 LinearLayout speedPanel;
 TextView speedText;
 TextView tune;
 void speedInfo(){speedText.setText("翻页速度   "+level+" dp/s");}
 String upcoming;
 long bottomSince;
 final ScrollSpeed pace=new ScrollSpeed();
 final Choreographer.FrameCallback frames=this::scrollFrame;
 void stopRolling(){
 if(!rolling)return;
 rolling=false;loadId++;upcoming=null;
 Choreographer.getInstance().removeFrameCallback(frames);
 article.setTranslationY(0);sv.setKeepScreenOn(false);autoButton.setText("自动");autoButton.setTextColor(green);autoButton.setBackground(null);
 }
 void preload(){
 int token=++loadId;upcoming=null;
 if(pos+1>=p.getInt("c"+id,0))return;
 File f=new File(dir(id),(pos+1)+".txt");
 images.execute(()->{
 try{String next=new String(Files.readAllBytes(f.toPath()),"UTF-8");
 ui(()->{if(token==loadId)upcoming=next;});}
 catch(IOException e){ui(()->{if(token==loadId){stopRolling();msg("下一节读取失败");}});}
 });
 }
 void beginRolling(){
 if(rolling||active()!=null)return;speedInfo();
 rolling=true;pace.last=bottomSince=0;pace.fraction=0;
 autoButton.setText("暂停");autoButton.setTextColor(card);round(autoButton,green);
 sv.setKeepScreenOn(true);preload();Choreographer.getInstance().postFrameCallback(frames);
 }
 void scrollFrame(long now){
 if(!rolling)return;
 if(!sv.isShown()){stopRolling();return;}
 if(!hasWindowFocus()){
 pace.last=bottomSince=0;Choreographer.getInstance().postFrameCallback(frames);return;
 }
 if(sv.canScrollVertically(1)){
 bottomSince=0;
 float speed=level;
 int dy=pace.step(now,getResources().getDisplayMetrics().density,speed);
 article.setTranslationY(-(float)pace.fraction);
 if(dy>0)sv.scrollBy(0,dy);
 }else{

 if(bottomSince==0)bottomSince=now;
 if(now-bottomSince>1800000000L){
 if(pos+1>=p.getInt("c"+id,0)){stopRolling();save();msg("已到全书末尾");return;}
 if(upcoming!=null){
 body=upcoming;pos++;article.setText(body,TextView.BufferType.SPANNABLE);
 bookLabel.setText(p.getString("n_"+id,"")+"   /   "+(pos+1)+" · "+p.getInt("c"+id,0));
 sv.scrollTo(0,0);save();pace.last=bottomSince=0;preload();
 }
 }
 }
 Choreographer.getInstance().postFrameCallback(frames);
 }
 void createSpeedPanel(){
 level=p.getInt("scrollDp",ScrollSpeed.DP[p.getInt("scrollSpeed",3)]);
 speedPanel=box(root,1,card);speedPanel.setVisibility(View.GONE);
 speedText=label(speedPanel,"",13,muted,null);
 SeekBar slider=new SeekBar(this);slider.setMax(68);slider.setProgress(level-4);
 android.content.res.ColorStateList tint=android.content.res.ColorStateList.valueOf(green);
 slider.setProgressTintList(tint);slider.setThumbTintList(tint);slider.setContentDescription("自动翻页基础速度");
 slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
 public void onProgressChanged(SeekBar v,int n,boolean user){if(user){level=n+4;speedInfo();}}
 public void onStartTrackingTouch(SeekBar v){}
 public void onStopTrackingTouch(SeekBar v){p.edit().putInt("scrollDp",level).apply();}
 });
 speedPanel.addView(slider,-1,dp(42));
 }
 void autoMenu(){
 boolean open=speedPanel.getVisibility()!=View.VISIBLE;
 speedPanel.setVisibility(open?View.VISIBLE:View.GONE);
 if(open){speedInfo();beginRolling();}
 }
 void reset(){stopRolling();
 root.removeAllViews();int mode=p.getInt("theme",0);boolean night=mode==2;
 bg=new int[]{0xfff6f7f3,0xffdcebdc,0xff171e1d}[mode];fg=night?0xffdddcd0:0xff213730;
 green=night?0xff8bd5bb:0xff126453;card=night?0xff27312f:mode==1?0xffc9dfcd:0xffffffff;muted=night?0xffa5b9ae:0xff597068;
 root.setBackgroundColor(bg);getWindow().getDecorView().setBackgroundColor(bg);
 root.setSystemUiVisibility(night?0:View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
 }
 void round(View v,int c){GradientDrawable d=new GradientDrawable();d.setColor(c);d.setCornerRadius(dp(15));v.setBackground(d);}
 LinearLayout box(LinearLayout parent,int direction,int color){
 LinearLayout l=new LinearLayout(this);l.setOrientation(direction);l.setGravity(Gravity.CENTER_VERTICAL);parent.addView(l,-1,-2);
 if(color!=0){round(l,color);l.setPadding(dp(10),dp(9),dp(10),dp(9));((LinearLayout.LayoutParams)l.getLayoutParams()).bottomMargin=dp(10);}return l;}
 TextView label(LinearLayout l,String s,int size,int color,Runnable action){
 TextView v=new TextView(this);v.setText(s);v.setTextSize(size);v.setTextColor(color);v.setPadding(dp(5),dp(6),dp(5),dp(6));
 if(size>=21)v.setTypeface(Typeface.SERIF,1);
 if(action!=null){v.setMinHeight(dp(46));v.setGravity(17);v.setOnClickListener(x->action.run());}
 if(l.getOrientation()==0)l.addView(v,new LinearLayout.LayoutParams(0,-2,1));else l.addView(v,-1,-2);
 return v;}
 void btn(LinearLayout l,String s,Runnable r){label(l,s,15,green,r);}
 ScrollView scroll(){ScrollView s=new ScrollView(this);root.addView(s,new LinearLayout.LayoutParams(-1,0,1));return s;}
 File dir(String k){return new File(getFilesDir(),k);}
 void shelf(){tab=1;
 id=null;markedView=null;shelfPlayer=Player.live;reset();
 LinearLayout top=box(root,0,0);label(top,"书架",27,fg,null);btn(top,"去书城",this::store);
 TextView add=label(top,"＋ 导入",16,bg,()->startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*").addCategory(Intent.CATEGORY_OPENABLE),1));round(add,green);
 LinearLayout tabs=box(root,0,0);btn(tabs,fav?"全部":"● 全部",()->{fav=false;shelf();});btn(tabs,fav?"● 收藏":"收藏",()->{fav=true;shelf();});btn(tabs,"配色",this::theme);
 GridView grid=new GridView(this);grid.setNumColumns(3);grid.setHorizontalSpacing(dp(15));grid.setVerticalSpacing(dp(16));grid.setPadding(dp(2),dp(10),dp(2),dp(20));grid.setClipToPadding(false);grid.setVerticalScrollBarEnabled(false);
 root.addView(grid,new LinearLayout.LayoutParams(-1,0,1));nav();
 ArrayList<String> keys=new ArrayList<>();for(String key:p.getAll().keySet())if(key.startsWith("n_")&&(!fav||p.getBoolean("f"+key.substring(2),false)))keys.add(key.substring(2));
 Collections.sort(keys,(a,b)->Long.compare(p.getLong("t"+b,0),p.getLong("t"+a,0)));
 if(keys.isEmpty()){TextView empty=new TextView(this);empty.setText(fav?"还没有收藏，轻触书名下的星标即可收藏。":"书架还空着\n\n从右上角导入 EPUB、TXT，或去书城挑一本书。");empty.setTextColor(muted);empty.setGravity(17);root.addView(empty,root.indexOfChild(grid),new LinearLayout.LayoutParams(-1,0,1));grid.setVisibility(View.GONE);return;}
 grid.setAdapter(new BaseAdapter(){
 public int getCount(){return keys.size();}
 public Object getItem(int i){return keys.get(i);}
 public long getItemId(int i){return i;}
 public View getView(int i,View old,ViewGroup parent){
 String k=keys.get(i),title=p.getString("n_"+k,"");
 LinearLayout cell=new LinearLayout(Main.this);cell.setOrientation(1);
 FrameLayout frame=new FrameLayout(Main.this);cell.addView(frame,-1,Math.max(dp(118),(int)(grid.getColumnWidth()*1.43f)));
 TextView fallback=new TextView(Main.this);fallback.setText(title);fallback.setTextSize(16);fallback.setTypeface(Typeface.SERIF,1);fallback.setGravity(17);fallback.setPadding(dp(8),dp(6),dp(8),dp(6));fallback.setTextColor(0xffffecd2);fallback.setMaxLines(4);fallback.setEllipsize(android.text.TextUtils.TruncateAt.END);
 frame.setBackgroundColor(new int[]{0xff375953,0xff875342,0xff384e68}[Math.floorMod(k.hashCode(),3)]);frame.addView(fallback,-1,-1);
 ImageView image=new ImageView(Main.this);image.setScaleType(ImageView.ScaleType.CENTER_CROP);frame.addView(image,-1,-1);
 File f=new File(dir(k),"cover.bin");cover(image,f.isFile()?"local:"+k:p.getString("cover_"+k,""));
 TextView t=label(cell,title,14,fg,null);t.setLines(2);t.setEllipsize(android.text.TextUtils.TruncateAt.END);t.setPadding(0,dp(7),0,0);
 boolean star=p.getBoolean("f"+k,false);
 TextView meta=label(cell,(star?"★ ":"☆ ")+(p.getInt("i"+k,0)+1)+" / "+p.getInt("c"+k,1)+" 节",12,star?0xffb4752f:muted,null);
 meta.setSingleLine();meta.setPadding(0,0,0,dp(5));meta.setMinHeight(dp(32));meta.setOnClickListener(v->{p.edit().putBoolean("f"+k,!star).apply();if(fav)shelf();else notifyDataSetChanged();});
 cell.setOnClickListener(v->{id=k;if(active()!=null){showPlayer();return;}read(p.getInt("i"+k,0),p.getInt("y"+k,0));});return cell;
 }});
 }
 protected void onActivityResult(int a,int result,Intent intent){
 super.onActivityResult(a,result,intent);if(result!=RESULT_OK||intent==null)return;
 Uri uri=intent.getData();msg("正在整理章节…");
 new Thread(()->{
 String k=UUID.randomUUID().toString();File folder=dir(k);folder.mkdir();File tmp=new File(folder,"input");
 try{
 String name="未命名";try(android.database.Cursor c=getContentResolver().query(uri,null,null,null,null)){if(c!=null&&c.moveToFirst())name=c.getString(c.getColumnIndexOrThrow("_display_name"));}
 try(InputStream in=getContentResolver().openInputStream(uri);OutputStream out=new FileOutputStream(tmp)){
 byte[] buf=new byte[16384];int n,sum=0;while((n=in.read(buf))!=-1){sum+=n;if(sum>64000000)throw new IOException();out.write(buf,0,n);}}
 Book b=new Book(folder);if(name.toLowerCase(Locale.ROOT).endsWith(".epub"))b.epub(tmp);else if(name.toLowerCase(Locale.ROOT).endsWith(".txt"))b.txt(tmp);else throw new IOException();
 if(b.titles.isEmpty())throw new IOException();
 Files.write(new File(folder,"index").toPath(),b.titles);
 p.edit().putString("n_"+k,name.substring(0,name.lastIndexOf('.'))).putInt("c"+k,b.titles.size()).putLong("t"+k,System.currentTimeMillis()).apply();
 runOnUiThread(()->{if(id==null&&tab==1){fav=false;shelf();}else msg("已加入书架");});
 }catch(Exception e){File[] files=folder.listFiles();if(files!=null)for(File f:files)f.delete();folder.delete();runOnUiThread(()->msg("导入失败，请选择 64 MB 内的纯文本或未加密 EPUB"));}finally{tmp.delete();}
 }).start();}
 void theme(){sheet("阅读配色",new String[]{"暖纸","护眼绿","夜间"},p.getInt("theme",0),3,null,i->{p.edit().putInt("theme",i).apply();if(id==null)go(tab);else read(pos,plainOffset());});}
 int plainOffset(){return Math.max(0,sv.getScrollY()-article.getPaddingTop()+dp(12));}
 void save(){if(id!=null&&sv!=null&&!(Player.live!=null&&id.equals(Player.live.book)&&pos!=Player.live.chapter))p.edit().putInt("i"+id,pos).putInt("y"+id,plainOffset()).putLong("t"+id,System.currentTimeMillis()).apply();}
 void read(int i,int y){tab=1;
 if(i<0||i>=p.getInt("c"+id,0)){msg("已到边界");return;}
 Player currentPlayer=active();if(currentPlayer!=null&&currentPlayer.chapter!=i)currentPlayer.finish(null);pos=i;reset();
 try{body=new String(Files.readAllBytes(new File(dir(id),i+".txt").toPath()),"UTF-8");}catch(Exception e){shelf();msg("章节读取失败");return;}
 LinearLayout bar=box(root,0,0);bar.setPadding(0,dp(5),0,0);btn(bar,"‹ 书架",this::onBackPressed);btn(bar,"配色",this::theme);btn(bar,"字号",()->sheet("正文字号",new String[]{"小","标准","大","特大"},(p.getInt("size",19)-16)/3,4,null,n->{p.edit().putInt("size",16+n*3).apply();read(pos,plainOffset());}));
 listen=label(bar,"朗读",15,green,this::voice); controls=box(root,0,card);controls.setVisibility(View.GONE);
 LinearLayout meta=box(root,0,0);
 bookLabel=label(meta,p.getString("n_"+id,"")+"   /   "+(i+1)+" · "+p.getInt("c"+id,0),13,muted,null);
 bookLabel.setSingleLine();bookLabel.setEllipsize(android.text.TextUtils.TruncateAt.MIDDLE);
 queueLabel=label(meta,"",12,green,null);queueLabel.setLayoutParams(new LinearLayout.LayoutParams(-2,-2));
 sv=new PageScroll();root.addView(sv,new LinearLayout.LayoutParams(-1,0,1));article=new TextView(this);article.setText(body,TextView.BufferType.SPANNABLE);article.setTextColor(fg);article.setTextSize(p.getInt("size",19));article.setLineSpacing(0,1.55f);article.setPadding(dp(6),dp(12),dp(6),dp(18));sv.addView(article);
 ScrollView current=sv;sv.post(()->{if(current==sv){Player live=active();if(live!=null&&live.chapter==pos&&live.start>0&&article.getLayout()!=null)current.scrollTo(0,Math.max(0,article.getLayout().getLineTop(article.getLayout().getLineForOffset(live.start))-current.getHeight()/3+dp(12)));else current.scrollTo(0,y<0?Math.max(0,article.getHeight()-current.getHeight()):y);save();sync();}});
 root.removeView(controls);root.addView(controls);
 createSpeedPanel();LinearLayout foot=box(root,0,card);btn(foot,"上一节",()->read(pos-1,0));btn(foot,"目录",()->{try{String[] names=Files.readAllLines(new File(dir(id),"index").toPath()).toArray(new String[0]);new AlertDialog.Builder(this).setSingleChoiceItems(names,pos,(d,n)->{d.dismiss();read(n,0);}).show();}catch(Exception e){msg("无法读取目录");}});autoButton=label(foot,"自动",15,green,()->{if(rolling)stopRolling();else beginRolling();});tune=label(foot,"调速",15,green,this::autoMenu);btn(foot,"下一节",()->read(pos+1,0));
 }
 static final String[] codes={"zh-CN-XiaoxiaoNeural","zh-CN-YunxiNeural","zh-CN-XiaoyiNeural","zh-CN-YunjianNeural","zh-CN-YunyangNeural","zh-HK-HiuGaaiNeural","zh-TW-HsiaoChenNeural","en-US-AriaNeural","en-US-GuyNeural"};
 static final String[] names={"晓晓   ·   普通话女声","云希   ·   普通话男声","晓伊   ·   普通话女声","云健   ·   普通话男声","云扬   ·   普通话男声","晓佳   ·   粤语女声","晓臻   ·   台湾普通话女声","Aria   ·   美式英语女声","Guy   ·   美式英语男声"};
 Player shelfPlayer;TextView listen,queueLabel;LinearLayout controls;int marked=-1;TextView markedView;
 Player active(){Player r=Player.live;return r!=null&&id!=null&&id.equals(r.book)?r:null;}
 void showPlayer(){Player r=Player.live;if(r!=null){id=r.book;read(r.chapter,0);}else shelf();}
 void openPlayer(Intent i){if("listen".equals(i.getAction()))showPlayer();}
 protected void onNewIntent(Intent i){super.onNewIntent(i);openPlayer(i);}
 protected void onResume(){super.onResume();Player.listener=this::sync;sync();}
 protected void onPause(){if(sv instanceof PageScroll)((PageScroll)sv).halt();stopRolling();Player.listener=null;save();super.onPause();}
 public void onBackPressed(){if(id!=null){save();shelf();}else if(tab==0&&!term.isEmpty()){feed("",0,1);}else super.onBackPressed();}
 ImageButton toggle,miniToggle;
 LinearLayout mini;
 TextView miniTitle;
 Player miniSource,controlSource;
 android.text.style.BackgroundColorSpan mark;
 ImageButton playButton(LinearLayout parent){
 ImageButton v=new ImageButton(this);
 GradientDrawable d=new GradientDrawable();d.setShape(GradientDrawable.OVAL);d.setColor(green);
 v.setBackground(d);v.setColorFilter(card);v.setScaleType(ImageView.ScaleType.FIT_CENTER);v.setPadding(dp(10),dp(10),dp(10),dp(10));
 parent.addView(v,dp(48),dp(48));return v;
 }
 void paintPlay(ImageButton v,Player r){
 v.setContentDescription(r.paused?"继续朗读":"暂停朗读");
 v.setImageResource(r.paused?android.R.drawable.ic_media_play:android.R.drawable.ic_media_pause);
 v.setOnClickListener(x->{if(Player.live==r){if(r.paused)r.resume();else r.pause();}});
 }
 void miniSync(){
 if(mini==null)return;
 Player r=Player.live;mini.setVisibility(r==null?View.GONE:View.VISIBLE);
 if(r==null)return;
 if(miniSource!=r){miniSource=r;miniTitle.setText(r.title);}
 paintPlay(miniToggle,r);
 }
 void sync(){
 if(id==null){miniSync();return;}
 Player r=active();
 if(controls==null||article==null||queueLabel==null)return;
 if(r!=null)stopRolling();
 autoButton.setVisibility(r==null?View.VISIBLE:View.GONE);
 tune.setVisibility(r==null?View.VISIBLE:View.GONE);
 if(r!=null)speedPanel.setVisibility(View.GONE);
 PageScroll page=(PageScroll)sv;
 page.mode(r!=null);
 String cache=r==null?"":(r.cached()==0&&r.retries>0?"等待网络":"已缓存 "+r.cached()+"/"+Narration.LIMIT);
 if(!cache.contentEquals(queueLabel.getText()))queueLabel.setText(cache);
 if(r==null){listen.setText("朗读");controls.setVisibility(View.GONE);
 if(markedView==article&&mark!=null)((android.text.Spannable)article.getText()).removeSpan(mark);
 markedView=null;marked=-1;controlSource=null;return;}
 if(pos!=r.chapter){read(r.chapter,0);return;}
 if(controlSource!=r||controls.getChildCount()==0){
 controlSource=r;listen.setText("音色");controls.setVisibility(View.VISIBLE);controls.removeAllViews();
 btn(controls,"倍速",this::rate);btn(controls,"定时",this::timer);
 toggle=playButton(controls);
 btn(controls,"音色",this::voice);btn(controls,"结束",()->r.finish(null));
 }
 paintPlay(toggle,r);
 ((TextView)controls.getChildAt(0)).setText(r.speed()+"×");
 ((TextView)controls.getChildAt(1)).setText(r.minutes==0?"定时":r.minutes+"分");
 if(r.paused||!r.prepared)page.halt();
 if(r.end<=r.start||r.end>body.length())return;
 if(!r.paused&&r.prepared)page.follow();
 if(markedView==article&&marked==r.start)return;
 markedView=article;marked=r.start;
 android.text.Spannable t=(android.text.Spannable)article.getText();
 if(mark!=null)t.removeSpan(mark);
 mark=new android.text.style.BackgroundColorSpan(p.getInt("theme",0)==2?0xff3b6252:0xfff5d88b);
 t.setSpan(mark,r.start,r.end,33);
 }
 static final String[] rates={"0.75","0.9","1.0","1.1","1.25","1.5","1.75","2.0"};
 void rate(){sheet("朗读倍速",rates,Arrays.asList(rates).indexOf(String.valueOf(p.getFloat("rate",1f))),4,null,n->{Player r=active();if(r!=null)r.rate(Float.parseFloat(rates[n]));});}
 void timer(){Player a=active();if(a==null)return;
 int[] mins={0,5,10,15,30,45,60,90};int chosen=0;for(int i=0;i<mins.length;i++)if(mins[i]==a.minutes)chosen=i;
 sheet(a.minutes==0?"定时关闭":"剩余约 "+Math.max(1,(a.deadline-SystemClock.elapsedRealtime()+59999)/60000)+" 分钟",new String[]{"关闭","5 分","10 分","15 分","30 分","45 分","60 分","90 分"},chosen,4,null,n->{Player r=active();if(r!=null)r.timer(mins[n]);});}
 void voice(){
 if(article.getLayout()==null)return;
 Player r=active();int start=r!=null?r.start:article.getLayout().getLineStart(article.getLayout().getLineForVertical(Math.max(0,sv.getScrollY()-article.getPaddingTop())));
 chooseVoice(start,r);}
 void chooseVoice(int start,Player r){
 String source=id;int section=pos;
 sheet("选择朗读音色",names,p.getInt("speaker",0),2,"点选后开始朗读。文字将分段发送给微软合成。",n->{
 if(!source.equals(id)||section!=pos){msg("章节已变化，请重新选择段落");return;}p.edit().putInt("speaker",n).apply();
 startForegroundService(new Intent(this,Player.class).setAction("start").putExtra("book",id).putExtra("chapter",pos).putExtra("offset",start).putExtra("minutes",r==null||r.minutes==0?0:(int)Math.max(1,(r.deadline-SystemClock.elapsedRealtime()+59999)/60000)));
 });}
 class PageScroll extends ScrollView{
 float x,y;int origin;boolean held;
 boolean touching,tracking,moving;
 long manualUntil,last;
 int shift;
 double location,velocity;
 PageScroll(){super(Main.this);setOverScrollMode(OVER_SCROLL_NEVER);}
 public void computeScroll(){if(!rolling&&!moving)super.computeScroll();}
 void mode(boolean enabled){
 if(enabled==tracking)return;
 tracking=enabled;halt();manualUntil=0;requestLayout();
 }
 protected void onMeasure(int w,int h){
 if(getChildCount()>0){
 View child=getChildAt(0);
 int height=MeasureSpec.getSize(h);
 int top=tracking?height/3:dp(12),bottom=tracking?height-height/3:dp(18);
 shift+=top-child.getPaddingTop();
 child.setPadding(dp(6),top,dp(6),bottom);
 }
 super.onMeasure(w,h);
 }
 protected void onLayout(boolean changed,int l,int t,int r,int b){
 int offset=getScrollY()+shift;shift=0;
 super.onLayout(changed,l,t,r,b);
 if(offset!=getScrollY())scrollTo(0,offset);
 if(tracking)follow();
 }
 void halt(){
 removeCallbacks(rejoin);
 Choreographer.getInstance().removeFrameCallback(frame);
 if(moving&&getChildCount()>0)getChildAt(0).setTranslationY(0);
 moving=false;last=0;velocity=0;
 }
 final Runnable rejoin=this::follow;
 void follow(){
 if(!tracking||moving||touching||sv!=this||Player.listener==null)return;
 Player r=active();if(r==null||r.paused||!r.prepared)return;
 long delay=manualUntil-SystemClock.uptimeMillis();
 removeCallbacks(rejoin);
 if(delay>0){postDelayed(rejoin,delay);return;}
 moving=true;last=0;location=getScrollY();Choreographer.getInstance().postFrameCallback(frame);
 }
 final Choreographer.FrameCallback frame=this::moveFrame;
 void moveFrame(long now){
 Player r=active();
 if(sv!=this||!tracking||touching||r==null||r.paused||!r.prepared||r.chapter!=pos||r.end<=r.start||article.getLayout()==null||!isShown()){halt();return;}
 if(last==0)location=getScrollY();
 android.text.Layout lines=article.getLayout();
 int target=lines.getLineTop(lines.getLineForOffset(r.start));
 double dt=last==0?0:Math.min(.025,(now-last)*1e-9);last=now;
 double delta=target-location;
 if(Math.abs(delta)<.45){scrollTo(0,target);halt();return;}
 velocity=ScrollSpeed.ease(velocity,delta,dt,getHeight());
 location+=Math.copySign(Math.min(Math.abs(delta),Math.abs(velocity*dt)),delta);
 int y=(int)location;scrollTo(0,y);article.setTranslationY((float)(y-location));
 Choreographer.getInstance().postFrameCallback(frame);
 }
 final Runnable press=()->{
 if(sv!=this||article.getLayout()==null||getScrollY()+y>article.getHeight())return;
 int offset=article.getOffsetForPosition(x,y+getScrollY());
 if(offset<0)return;
 held=true;performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
 chooseVoice(Pages.paragraph(body,offset),active());
 };
 public boolean dispatchTouchEvent(MotionEvent e){
 switch(e.getActionMasked()){
 case MotionEvent.ACTION_DOWN:
 stopRolling();manualUntil=SystemClock.uptimeMillis()+3000;touching=true;halt();
 x=e.getX();y=e.getY();origin=getScrollY();held=false;removeCallbacks(press);postDelayed(press,ViewConfiguration.getLongPressTimeout());break;
 case MotionEvent.ACTION_MOVE:
 if(Math.abs(e.getY()-y)>dp(8)||Math.abs(e.getX()-x)>dp(8))removeCallbacks(press);break;
 case MotionEvent.ACTION_CANCEL:touching=false;if(tracking)postDelayed(rejoin,2200);case MotionEvent.ACTION_POINTER_DOWN:removeCallbacks(press);break;
 case MotionEvent.ACTION_UP:
 touching=false;if(tracking){manualUntil=SystemClock.uptimeMillis()+2200;postDelayed(rejoin,2200);}removeCallbacks(press);float delta=e.getY()-y;
 int bottom=Math.max(0,article.getHeight()-getHeight());
 int jump=Pages.boundary(delta,origin,bottom,dp(55),pos,p.getInt("c"+id,0));
 if(!held&&jump!=0&&Math.abs(delta)>Math.abs(e.getX()-x)){
 super.dispatchTouchEvent(e);
 read(pos+jump,jump<0?-1:0);
 return true;}
 break;
 }
 return super.dispatchTouchEvent(e);
 }
 protected void onDetachedFromWindow(){halt();removeCallbacks(press);super.onDetachedFromWindow();}
 }
 TextView text(LinearLayout l,String s,int size,int color){
 TextView v=new TextView(this);v.setText(s);v.setTextColor(color);v.setTextSize(size);v.setPadding(dp(9),dp(7),dp(9),dp(7));l.addView(v,-1,-2);return v;}
 LinearLayout column(){LinearLayout v=new LinearLayout(this);v.setOrientation(1);v.setPadding(dp(10),dp(10),dp(10),dp(10));return v;}
 void ui(Runnable action){runOnUiThread(()->{if(!isFinishing()&&!isDestroyed())action.run();});}
 void error(Exception e){ui(()->state(e instanceof IOException&&e.getMessage()!=null?e.getMessage():"请求失败，请稍后重试",false));}
 void details(JSONObject summary){
 if(busy)return;state("正在获取详情…",true);
 jobs.execute(()->{try{resolveEntry(false);JSONObject b=api.detail(summary);ui(()->{
 if(tab!=0||id!=null){busy=false;return;}state(api.host+"  ·  "+Catalog.value(b,"title"),false);
 ScrollView scroll=new ScrollView(this);LinearLayout panel=column();scroll.addView(panel);
 text(panel,Catalog.value(b,"title"),21,0xff184a3e);
 for(String field:new String[]{"author","publisher","year","language","identifier","extension","filesizeString"}){
 String val=Catalog.value(b,field);if(!val.isEmpty()&&!val.equals("0"))text(panel,val,15,0xff49675c);}
 String desc=Catalog.value(b,"description");text(panel,desc.isEmpty()?"暂无简介":android.text.Html.fromHtml(desc,63).toString().trim(),16,0xff243e35);
 boolean exists=p.contains("z_"+Catalog.value(b,"id"));boolean readable=Catalog.value(b,"extension").matches("(?i)epub|txt");
 new AlertDialog.Builder(this).setView(scroll).setNegativeButton("返回",null).setPositiveButton(exists?"已入架 · 回书架":readable?"下载并加入书架":"查找可读版本",(d,n)->{if(exists){fav=false;shelf();}else if(readable)download(b,null,null);else feed(Catalog.value(b,"title"),0,1);}).show();
 });}catch(Exception e){error(e);}});
 }
 void problem(Exception ex,JSONObject book,String origin,boolean loginFailure){
 busy=false;
 String reason=ex instanceof Auth.Problem?ex.getMessage():ex instanceof java.net.UnknownHostException?"域名解析失败":ex instanceof javax.net.ssl.SSLException?"安全连接失败":ex instanceof InterruptedIOException?"请求超时":ex instanceof org.json.JSONException?"书站响应格式异常":ex instanceof Catalog.Login?"书站未确认当前登录状态":"未获取有效文件或书站连接中断";
 String code=ex instanceof Auth.Problem?((Auth.Problem)ex).type:ex.getClass().getSimpleName();
 if(tab==2)settings();else if(status!=null)status.setText(reason);
 AlertDialog.Builder dialog=new AlertDialog.Builder(this).setTitle(loginFailure?"登录未完成":"下载未完成").setMessage(reason+"\n\n"+origin+"  ·  "+code).setNegativeButton("关闭",null);
 if(loginFailure&&!code.equals("PASSWORD")&&!code.equals("LIMIT"))dialog.setPositiveButton("站内网页登录",(d,n)->webLogin(origin,book));
 dialog.show();
 }
 void webLogin(String origin,JSONObject book){
 if(busy||loading||!Mirror.valid(origin)||!origin.equals(api.host)||!api.cookie.isEmpty()){msg("当前状态已变化，请重新打开登录");return;}
 String base="https://"+origin;
 android.webkit.WebView web=new android.webkit.WebView(this);
 android.webkit.CookieManager jar=android.webkit.CookieManager.getInstance();
 jar.setAcceptThirdPartyCookies(web,false);
 web.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS);
 web.getSettings().setAllowFileAccess(false);web.getSettings().setAllowContentAccess(false);web.getSettings().setJavaScriptEnabled(true);
 web.getSettings().setMixedContentMode(android.webkit.WebSettings.MIXED_CONTENT_NEVER_ALLOW);
 AlertDialog d=new AlertDialog.Builder(this).setTitle(origin).setView(web).setNegativeButton("取消",null).setPositiveButton("已登录，验证账号",null).create();
 web.setWebViewClient(new android.webkit.WebViewClient(){
 volatile String pageHost=origin;
 boolean permitted(Uri u){try{Mirror.target(u.toString());return true;}catch(Exception ex){return false;}}
 public boolean shouldOverrideUrlLoading(android.webkit.WebView v,android.webkit.WebResourceRequest req){
 if(req.isForMainFrame()&&!permitted(req.getUrl())){msg("仅支持 HTTPS 网页");return true;}return false;}
 public void onPageStarted(android.webkit.WebView v,String url,Bitmap icon){
 try{pageHost=Mirror.target(url);d.setTitle(pageHost);}catch(Exception ex){v.stopLoading();}
 }
 public android.webkit.WebResourceResponse shouldInterceptRequest(android.webkit.WebView v,android.webkit.WebResourceRequest req){
 if(!req.isForMainFrame())return null;
 try{String h=Mirror.target(req.getUrl().toString());Mirror.checkPublic(h);
 if("GET".equals(req.getMethod())||h.equals(pageHost))return null;}catch(Exception ignored){}
 return new android.webkit.WebResourceResponse("text/plain","UTF-8",new ByteArrayInputStream(new byte[0]));}
 }); d.setOnDismissListener(x->{web.stopLoading();web.destroy();jar.removeAllCookies(null);});
 d.show();d.getWindow().setLayout(-1,-1);d.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
 d.getButton(-1).setOnClickListener(v->{
 final String actual;
 try{actual=Mirror.target(web.getUrl());}catch(Exception e){msg("请等待登录页面加载");return;}
 String raw=jar.getCookie("https://"+actual+"/");Map<String,String> parts=new HashMap<>();
 if(raw!=null)for(String piece:raw.split(";"))Auth.add(parts,piece);
 String uid=parts.get("remix_userid"),key=parts.get("remix_userkey");
 if(uid==null||key==null||!uid.matches("[1-9][0-9]*")||!key.matches("[a-zA-Z0-9._-]{1,1024}")){msg("尚未收到登录会话，请先在页面中登录");return;}
 d.dismiss();busy=true;jobs.execute(()->{
 try{
 Mirror.checkPublic(actual);
 api.accountHost=actual;api.cookie="remix_userid="+uid+"; remix_userkey="+key;api.verify();
 
 try{Session.save(p,api);p.edit().putString("loginEntry",api.host).apply();}catch(Exception e){ui(()->msg("本次登录有效，但未能保存会话"));}
 ui(()->{busy=false;if(book!=null)download(book,null,null);else{msg("已验证登录");if(tab==2)settings();}});
 }catch(Exception e){ui(()->problem(e,book,actual,true));}
 });
 });
 web.loadUrl(base+"/login");
 }
 void login(JSONObject b){
 if(b!=null)state("此书需要书站授权",false);String origin=api.host;LinearLayout panel=column();
 text(panel,"此镜像由第三方提供。仅向 https://"+origin+" 提交登录信息，请确认域名可信。仅在本机加密保存登录会话，不保存密码。",14,0xff385b50);
 EditText email=new EditText(this),pass=new EditText(this);email.setHint("Z-Library 邮箱");email.setInputType(33);pass.setHint("密码");pass.setInputType(129);pass.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);pass.setSaveEnabled(false);panel.addView(email);panel.addView(pass);
 new AlertDialog.Builder(this).setTitle("登录第三方镜像").setView(panel).setNegativeButton("取消",null).setNeutralButton("网页登录",(d,n)->webLogin(origin,b)).setPositiveButton(b==null?"登录":"登录并下载",(d,n)->{
 String account=email.getText().toString().trim(),password=pass.getText().toString();pass.setText("");
 if(account.isEmpty()||password.isEmpty()){msg("请填写邮箱和密码");return;}if(!origin.equals(api.host)){msg("线路已变化，请重新确认登录域名");return;}download(b,account,password);
 }).show();
 }
 void download(JSONObject b,String email,String password){
 String origin=api.cookie.isEmpty()?api.host:api.accountHost;
 state(email==null?"正在请求下载…":"正在登录书站…",true);
 jobs.execute(()->{try{
 if(email!=null){
 if(!api.host.equals(origin))throw new Auth.Problem("DOMAIN","登录域名已变化，请重新确认");api.login(email,password);
 try{Session.save(p,api);p.edit().putString("loginEntry",api.host).apply();}catch(Exception unable){ui(()->msg("仅本次登录有效，设备未能保存会话"));}
 if(b==null){ui(()->{busy=false;msg("登录成功");if(tab==2)settings();});return;}
 }
 java.net.URL link=api.link(b);ui(()->state("正在下载并整理章节…",true));
 String k=UUID.randomUUID().toString();Book book=api.download(link,Catalog.value(b,"extension").toLowerCase(Locale.ROOT),new File(getFilesDir(),k));
 p.edit().putString("cover_"+k,Catalog.value(b,"cover")).putString("z_"+Catalog.value(b,"id"),k).putString("n_"+k,Catalog.value(b,"title")).putInt("c"+k,book.titles.size()).putLong("t"+k,System.currentTimeMillis()).apply();
 ui(()->{Toast.makeText(this,"已自动加入书架",0).show();busy=false;fav=false;if(id==null&&tab!=2)shelf();});
 }catch(Catalog.Login e){Session.clear(p,api);ui(()->{if(email==null&&tab==0&&id==null)login(b);else problem(e,b,origin,true);});}
 catch(Exception e){boolean loginFailure=email!=null&&api.cookie.isEmpty();ui(()->problem(e,b,origin,loginFailure));}
 });
 }

 int tab,category,page=1,first,topOffset;
 String term="";
 Catalog api=new Catalog();
 ExecutorService jobs=Executors.newSingleThreadExecutor(),images=Executors.newFixedThreadPool(3);
 android.util.LruCache<String,Bitmap> covers=new android.util.LruCache<>(24);
 Set<String> pending=new HashSet<>();
 String[] genres={"热门推荐","排行榜","文学","历史","小说","心理学","哲学","科普","经济","计算机"};
 String[] tabs={"书城","书架","设置"};
 boolean busy,loading;
 JSONArray books;
 TextView status;
 EditText query;
 ListView results;
 void go(int n){if(n==0)store();else if(n==1)shelf();else settings();}
 void nav(){
 mini=box(root,0,card);miniSource=null;miniTitle=label(mini,"",15,fg,this::showPlayer);
 miniTitle.setSingleLine();miniTitle.setEllipsize(android.text.TextUtils.TruncateAt.END);miniTitle.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
 miniToggle=playButton(mini);miniSync();
 View rule=new View(this);rule.setBackgroundColor(0x24788888);root.addView(rule,-1,dp(1));
 LinearLayout bar=box(root,0,0);bar.setPadding(0,dp(5),0,0);
 for(int i=0;i<3;i++){
 int idx=i,c=i==tab?green:muted;
 TextView v=label(bar,tabs[i],13,c,()->{if(tab!=idx)go(idx);else if(idx==0&&results!=null)results.setSelection(0);});
 Drawable icon=getDrawable(getResources().getIdentifier(new String[]{"discover","books","tune"}[i],"drawable",getPackageName())).mutate();
 icon.setTint(c);icon.setBounds(0,0,dp(23),dp(23));v.setCompoundDrawables(null,icon,null,null);v.setCompoundDrawablePadding(dp(3));if(i==tab){round(v,card);v.setTypeface(Typeface.DEFAULT_BOLD);}
 }}
 void state(String s,boolean active){busy=active;if(status!=null)status.setText(s);if(!active&&tab==0&&first>0&&!s.contains(" · "))msg(s);}
  void account(){
 if(busy||loading||!restored){msg("请稍候，正在处理书站请求");return;}
 if(api.cookie.isEmpty()){busy=true;jobs.execute(()->{try{resolveEntry(false);ui(()->{busy=false;if(tab==2)login(null);});}catch(Exception e){ui(()->{busy=false;msg("无法验证入口目标");});}});return;}
 new AlertDialog.Builder(this).setTitle("退出本机登录？").setMessage("将清除 "+api.accountHost+" 的本机会话，书架和阅读进度保留。").setPositiveButton("退出登录",(d,n)->{
 busy=true;jobs.execute(()->{Session.clear(p,api);ui(()->{busy=false;if(tab==2)settings();msg("已退出登录");});});
 }).setNegativeButton("取消",null).show();
 }
 boolean restored;

 volatile long resolvedAt;
 android.net.Network lastNetwork;
 android.net.Network network(){return getSystemService(android.net.ConnectivityManager.class).getActiveNetwork();}
 void resolveEntry(boolean force)throws Exception{
 android.net.Network current=network();
 if(!force&&!api.host.isEmpty()&&Objects.equals(lastNetwork,current)&&SystemClock.elapsedRealtime()-resolvedAt<900000L)return;
 String h=Mirror.find();
 boolean changed=!api.cookie.isEmpty()&&!p.getString("loginEntry",api.accountHost).equals(h);
 if(changed)Session.clear(p,api);
 api.host=h;lastNetwork=current;resolvedAt=SystemClock.elapsedRealtime();
 ui(()->{if(changed)msg("入口已切换域名，请确认新地址后登录");if(tab==2)settings();});
 }
 JSONArray routed(boolean rank,String q,int num,boolean chinese)throws Exception{
 resolveEntry(false);
 try{return rank?api.popular():api.browse(q,num,chinese,16);}
 catch(Exception original){
 String old=api.host;resolveEntry(true);
 if(old.equals(api.host))throw original;
 return rank?api.popular():api.browse(q,num,chinese,16);
 }
 }
 void refreshMirror(){
 if(loading||busy||!restored){msg("请稍后重试");return;}
 busy=true;
 jobs.execute(()->{try{resolveEntry(true);ui(()->{busy=false;msg(Mirror.ENTRY+" → "+api.host+" · 书目正常");books=null;page=1;first=topOffset=0;});}
 catch(Exception e){ui(()->{busy=false;msg("入口跳转或书目验证失败，请检查网络");});}});
 }
 void settings(){
 tab=2;id=null;reset();label(root,"设置",27,fg,null);
 LinearLayout content=new LinearLayout(this);content.setOrientation(1);scroll().addView(content);
 label(content,"Z-Library",14,muted,null);
 LinearLayout accounts=box(content,1,card);
 option(accounts,"书站账号",!restored?"读取中":api.cookie.isEmpty()?"登录":"退出登录",this::account);

 label(accounts,"唯一入口   ·   "+Mirror.ENTRY,13,muted,null);
 label(accounts,"目标站点   ·   "+(api.host.isEmpty()?"尚未解析":api.host),13,muted,null);
 option(accounts,"入口跳转","重新检测",this::refreshMirror);
 label(content,"阅读偏好",14,muted,null);
 LinearLayout look=box(content,1,card);
 option(look,"阅读配色",new String[]{"暖纸","护眼绿","夜间"}[p.getInt("theme",0)],this::theme);
 option(look,"正文字号",p.getInt("size",19)+" sp",()->select("正文字号",new String[]{"小 · 16","标准 · 19","大 · 22","特大 · 25"},i->p.edit().putInt("size",16+3*i).apply()));
 option(look,"启动页面",tabs[p.getInt("home",0)],()->select("启动页面",new String[]{"书城","书架"},i->p.edit().putInt("home",i).apply()));
 label(content,"听书  /  Edge TTS",14,muted,null);
 LinearLayout sound=box(content,1,card);
 option(sound,"默认音色",names[p.getInt("speaker",0)].split(" ")[0],()->select("默认音色",names,i->p.edit().putInt("speaker",i).apply()));

 option(sound,"语速",p.getFloat("rate",1f)+"×",()->select("朗读倍速",rates,i->{float r=Float.parseFloat(rates[i]);if(Player.live!=null)Player.live.rate(r);else p.edit().putFloat("rate",r).apply();}));
 label(content,"书城",14,muted,null);
 option(box(content,1,card),"加载封面",p.getBoolean("art",true)?"开启":"关闭",()->{boolean on=!p.getBoolean("art",true);p.edit().putBoolean("art",on).apply();if(!on)covers.evictAll();settings();});
 label(content,"青简  1.6   ·   Z-Library\n书籍保存在本机。搜索词发送给书站，启用朗读时会将选中文本分段发送给微软。",13,muted,null);
 nav();
 }
 void option(LinearLayout parent,String title,String value,Runnable click){
 LinearLayout r=box(parent,0,0);label(r,title,16,fg,null).setMinHeight(dp(50));label(r,value+"   ›",15,green,null).setGravity(Gravity.END);r.setOnClickListener(v->click.run());}
 void select(String title,String[] values,java.util.function.IntConsumer done){
 int selected=values==names?p.getInt("speaker",0):values==rates?Arrays.asList(rates).indexOf(String.valueOf(p.getFloat("rate",1f))):title.equals("启动页面")?p.getInt("home",0):(p.getInt("size",19)-16)/3;
 sheet(title,values,selected,values==rates?4:2,null,i->{done.accept(i);settings();});
 }
 void sheet(String title,String[] values,int selected,int columns,String hint,java.util.function.IntConsumer pick){
 Dialog dialog=new Dialog(this);dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
 ScrollView scroll=new ScrollView(this);LinearLayout panel=column();scroll.addView(panel);round(scroll,bg);scroll.setClipToOutline(true);
 panel.setPadding(dp(14),dp(12),dp(14),dp(18));
 View grip=new View(this);round(grip,muted);grip.setAlpha(.35f);
 LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(dp(35),dp(4));lp.gravity=Gravity.CENTER_HORIZONTAL;panel.addView(grip,lp);
 LinearLayout heading=box(panel,0,0);label(heading,title,21,fg,null);label(heading,"关闭",14,green,dialog::dismiss).setLayoutParams(new LinearLayout.LayoutParams(dp(60),-2));
 if(hint!=null)label(panel,hint,13,muted,null);
 LinearLayout line=null;
 for(int i=0;i<values.length;i++){
 if(i%columns==0)line=box(panel,0,0);
 int n=i;boolean on=i==selected;
 String value=values==rates?values[i]+"×":values==names?values[i].replace("   ·   ","\n"):values[i];
 TextView cell=label(line,value,values==names?14:15,on?card:fg,()->{dialog.dismiss();pick.accept(n);});
 cell.setMinHeight(dp(values==names?62:48));round(cell,on?green:card);
 cell.setSelected(on);if(on)cell.setTypeface(Typeface.DEFAULT_BOLD);
 ((LinearLayout.LayoutParams)cell.getLayoutParams()).setMargins(dp(3),dp(4),dp(3),dp(4));
 }
 if(values.length%columns!=0)line.addView(new View(this),new LinearLayout.LayoutParams(0,1,columns-values.length%columns));
 dialog.setContentView(scroll);dialog.setCanceledOnTouchOutside(true);
 Window w=dialog.getWindow();w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));w.setGravity(Gravity.BOTTOM);w.setDimAmount(.34f);
 dialog.show();w.setLayout(Math.min(dp(500),root.getWidth()-dp(20)),-2);
 WindowManager.LayoutParams params=w.getAttributes();params.y=dp(12)+root.getPaddingBottom();w.setAttributes(params);
 scroll.setTranslationY(dp(42));scroll.animate().translationY(0).setDuration(180).start();
 }
 void store(){
 id=null;tab=0;reset();
 LinearLayout header=box(root,0,0);label(header,"书城",26,fg,null);TextView brand=label(header,"Z-Library",14,muted,null);brand.setGravity(Gravity.END);
 LinearLayout search=box(root,0,0);round(search,card);search.setPadding(dp(3),dp(3),dp(3),dp(3));
 query=new EditText(this);query.setBackground(null);query.setText(term);query.setTextColor(p.getInt("theme",0)==2?fg:0xff233746);query.setHintTextColor(muted);query.setHint("搜索书名、作者或 ISBN");query.setPadding(dp(16),0,0,0);query.setTextSize(15);query.setSingleLine();query.setImeOptions(3);search.addView(query,new LinearLayout.LayoutParams(0,dp(45),1));
 Runnable submit=()->{getSystemService(android.view.inputmethod.InputMethodManager.class).hideSoftInputFromWindow(query.getWindowToken(),0);feed(query.getText().toString().trim(),0,1);};
 query.setOnEditorActionListener((v,a,e)->{submit.run();return true;});
 TextView find=label(search,"搜索",15,card,submit);round(find,green);find.setLayoutParams(new LinearLayout.LayoutParams(dp(70),dp(44)));
 results=new ListView(this);results.setDivider(null);results.setVerticalScrollBarEnabled(false);
 LinearLayout intro=new LinearLayout(this);intro.setOrientation(1);
 View spacer=new View(this);intro.addView(spacer,-1,dp(13));
 String latest=null;long last=-1;
 for(String key:p.getAll().keySet())if(key.startsWith("n_")&&p.getLong("t"+key.substring(2),0)>last){latest=key.substring(2);last=p.getLong("t"+latest,0);}
 final String recent=latest;
 LinearLayout hero=box(intro,1,0xff234858);GradientDrawable gradient=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{0xff123b37,0xff387862});gradient.setCornerRadius(dp(18));hero.setBackground(gradient);hero.setPadding(dp(16),dp(11),dp(16),dp(12));
 label(hero,recent==null?"青 简    ·    私 人 书 房":"继续阅读     ·     第 "+(p.getInt("i"+recent,0)+1)+" 节",13,0xffbcdddb,null);
 label(hero,recent==null?"翻开你的第一本书":p.getString("n_"+recent,""),21,0xfffff4d9,null).setMaxLines(1);
 label(hero,recent==null?"前往书架导入本地图书    ›":"打开阅读    ›",14,Color.WHITE,null);
 hero.setOnClickListener(v->{if(recent==null)shelf();else{id=recent;if(active()!=null)showPlayer();else read(p.getInt("i"+id,0),p.getInt("y"+id,0));}});
 HorizontalScrollView hs=new HorizontalScrollView(this);hs.setHorizontalScrollBarEnabled(false);intro.addView(hs,-1,-2);LinearLayout row=new LinearLayout(this);hs.addView(row);
 for(int i=0;i<genres.length;i++){int idx=i;boolean active=term.isEmpty()&&category==i;
 TextView chip=label(row,genres[i],16,active?green:muted,()->feed("",idx,1));chip.setLayoutParams(new LinearLayout.LayoutParams(-2,dp(40)));chip.setPadding(dp(10),0,dp(10),0);if(active){round(chip,card);chip.setTypeface(Typeface.DEFAULT_BOLD);chip.post(()->hs.scrollTo(Math.max(0,chip.getLeft()-dp(80)),0));}}
 status=label(intro,"",12,muted,null);status.setOnClickListener(v->{if(!busy&&!loading){if(failed)fetchBooks();else feed(term,category,1);}});
 results.addHeaderView(intro,null,false);results.setAdapter(new ArrayAdapter<String>(this,android.R.layout.simple_list_item_1,new String[0]));root.addView(results,new LinearLayout.LayoutParams(-1,0,1));nav();
 if(books!=null)render();else if(!loading)fetchBooks();else status.setText("正在加载书目…");
 }
 void feed(String q,int cat,int num){
 if(busy){msg("请等待当前操作完成");return;}
 term=q;category=cat;page=num;first=topOffset=0;books=null;loading=false;failed=false;more=false;adapter=null;tail=null;store();
 }
 int requestId;
 boolean more,failed;
 String info="";
 TextView tail; BaseAdapter adapter;
 boolean ranked(){return category==1&&term.isEmpty();}
 void fetchBooks(){
 if(loading||busy)return;
 loading=true;failed=false;int ticket=++requestId,cat=category,num=page;
 boolean chinese=term.isEmpty(),rank=ranked(),cache=chinese&&cat<=1&&num==1;
 String q=chinese?(cat<=1?"":genres[cat]):term;
 if(num==1)status.setText("正在更新书目…");
 if(tail!=null)tail.setText("加载中…");
 jobs.execute(()->{
 File f=new File(getCacheDir(),"feed"+cat+".json");
 if(cache)try{
 byte[] bytes;
 if(!f.exists())throw new FileNotFoundException();bytes=Files.readAllBytes(f.toPath());
 JSONArray snapshot=new JSONArray(new String(bytes,"UTF-8"));
 ui(()->{if(ticket!=requestId||books!=null)return;books=snapshot;restoreCovers(snapshot);more=false;info="本地书目 · 正在刷新";if(tab==0)render();});
 }catch(Exception ignored){}
 try{
 JSONArray data=Catalog.compact(routed(rank,q,num,chinese));
 if(cache&&data.length()==0)throw new IOException("书站返回空列表");
 if(cache)try{Files.write(f.toPath(),data.toString().getBytes("UTF-8"));}catch(Exception ignored){}
 ui(()->{
 if(ticket!=requestId)return;
 loading=false;
 restoreCovers(data);int added=data.length();
 if(num==1)books=data;else added=Catalog.append(books,data);
 more=!rank&&data.length()>=16&&added>0;
 info=(rank?"Z-Library 热门榜":chinese?genres[cat]:"搜索结果")+"  ·  "+books.length()+" 本";
 if(tab==0){if(num==1||adapter==null)render();else{status.setText(info);adapter.notifyDataSetChanged();}}
 });
 }catch(Exception e){ui(()->{
 if(ticket!=requestId)return;loading=false;failed=true;
 String reason=e instanceof java.net.UnknownHostException?"域名解析失败":e instanceof javax.net.ssl.SSLException?"安全连接失败":e instanceof java.net.SocketTimeoutException?"连接超时":e instanceof JSONException?"书站数据格式异常":e instanceof java.net.ConnectException?"网络连接失败":String.valueOf(e.getMessage());
 info=(books!=null&&num==1?"本地书目 · ":"")+api.host+" · "+reason+" · 点此重试";
 if(tab==0){status.setText(info);if(tail!=null)tail.setText("加载失败 · 点击重试");}
 });}
 });
 }
 void restoreCovers(JSONArray data){
 SharedPreferences.Editor edit=p.edit();boolean changed=false;
 for(int i=0;i<data.length();i++){JSONObject item=data.optJSONObject(i);String key=p.getString("z_"+Catalog.value(item,"id"),null),url=Catalog.value(item,"cover");
 if(key!=null&&!url.isEmpty()&&!url.equals(p.getString("cover_"+key,""))){edit.putString("cover_"+key,url);changed=true;}}
 if(changed)edit.apply();
 }
 void render(){
 status.setText(info);
 final JSONArray books=this.books;int restore=first,offset=topOffset;
 results.setOnScrollListener(null);adapter=new BaseAdapter(){
 public int getCount(){return books.length()+1;}
 public Object getItem(int i){return books.optJSONObject(i);}
 public long getItemId(int i){return i;}
 public int getViewTypeCount(){return 2;}
 public int getItemViewType(int i){return i==books.length()?1:0;}
 public View getView(int i,View old,ViewGroup parent){
 if(i==books.length()){
 tail=new TextView(Main.this);tail.setGravity(17);tail.setTextSize(13);tail.setMinHeight(dp(54));tail.setTextColor(muted);
 tail.setText(failed?"加载失败 · 点击重试":loading?"正在更新…":more?"上滑加载更多":i==0?"没有匹配的图书":"已经到底了");
 tail.setOnClickListener(v->{if(failed)fetchBooks();});return tail;}
 JSONObject b=books.optJSONObject(i);
 LinearLayout row=(LinearLayout)old;
 if(row==null){
 row=new LinearLayout(Main.this);row.setGravity(Gravity.CENTER_VERTICAL);row.setPadding(dp(3),dp(10),dp(3),dp(10));
 ImageView img=new ImageView(Main.this);img.setScaleType(ImageView.ScaleType.CENTER_CROP);row.addView(img,dp(66),dp(94));
 LinearLayout desc=box(row,1,0);desc.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));desc.setPadding(dp(10),0,0,0);
 TextView title=label(desc,"",17,fg,null);title.setMaxLines(2);title.setEllipsize(android.text.TextUtils.TruncateAt.END);title.setTypeface(Typeface.DEFAULT_BOLD);
 TextView author=label(desc,"",14,muted,null);author.setSingleLine();author.setPadding(dp(5),0,0,0);
 label(desc,"",12,green,null);
 }
 ImageView img=(ImageView)row.getChildAt(0);img.setBackgroundColor(new int[]{0xffcbdcd8,0xffe8d5b4,0xffc9d7e9}[i%3]);cover(img,Catalog.value(b,"cover"));
 LinearLayout desc=(LinearLayout)row.getChildAt(1);
 ((TextView)desc.getChildAt(0)).setText(Catalog.value(b,"title"));
 ((TextView)desc.getChildAt(1)).setText(Catalog.value(b,"author"));
 TextView meta=(TextView)desc.getChildAt(2);
 meta.setText((ranked()?"热门榜   NO. "+(i+1):Catalog.value(b,"extension").toUpperCase(Locale.ROOT)+"   ·   "+Catalog.value(b,"filesizeString"))+(p.contains("z_"+Catalog.value(b,"id"))?"    已入架":""));
 meta.setTextColor(ranked()&&i<3?0xffc07531:green);
 row.setOnClickListener(v->details(b));return row;
 }};
 results.setAdapter(adapter);results.setSelectionFromTop(restore,offset);
 results.setOnScrollListener(new AbsListView.OnScrollListener(){
 public void onScrollStateChanged(AbsListView v,int state){}
 public void onScroll(AbsListView v,int i,int n,int total){
 if(v!=results||tab!=0||n==0||v.getChildAt(0)==null)return;
 first=i;topOffset=v.getChildAt(0).getTop();
 if(i>0&&i+n>=total-3&&more&&!loading&&!failed&&!busy){page++;fetchBooks();}
 }});
 }
 Map<String,ArrayList<java.lang.ref.WeakReference<ImageView>>> targets=new HashMap<>();
 void cover(ImageView v,String url){
 v.setTag(url);v.setImageDrawable(null);
 boolean local=url.startsWith("local:");
 if(url.isEmpty()||(!local&&!p.getBoolean("art",true)))return;
 Bitmap cached=covers.get(url);if(cached!=null){v.setImageBitmap(cached);return;}
 targets.computeIfAbsent(url,k->new ArrayList<>()).add(new java.lang.ref.WeakReference<>(v));
 if(!pending.add(url))return;
 images.execute(()->{Bitmap bitmap=null;
 try{
 byte[] a;
 if(local)a=Files.readAllBytes(new File(dir(url.substring(6)),"cover.bin").toPath());
 else{
 java.net.URL u=new java.net.URL(url);
 Mirror.checkPublic(Mirror.target(url));
 File image=new File(getCacheDir(),"art-"+UUID.nameUUIDFromBytes(url.getBytes("UTF-8")));
 if(image.exists())a=Files.readAllBytes(image.toPath());else{
 java.net.HttpURLConnection c=Catalog.open(u);c.setReadTimeout(6000);
 try(InputStream in=c.getInputStream()){ByteArrayOutputStream bytes=new ByteArrayOutputStream();Catalog.copy(in,bytes,800000);a=bytes.toByteArray();}finally{c.disconnect();}
 File[] old=getCacheDir().listFiles((d,name)->name.startsWith("art-"));if(old!=null&&old.length>=80){Arrays.sort(old,Comparator.comparingLong(File::lastModified));for(int i=0;i<old.length-76;i++)old[i].delete();}
 Files.write(image.toPath(),a);
 }}
 BitmapFactory.Options o=new BitmapFactory.Options();o.inJustDecodeBounds=true;BitmapFactory.decodeByteArray(a,0,a.length,o);o.inJustDecodeBounds=false;o.inSampleSize=1;while(o.outHeight/o.inSampleSize>440||o.outWidth/o.inSampleSize>320)o.inSampleSize*=2;
 o.inPreferredConfig=Bitmap.Config.RGB_565;bitmap=BitmapFactory.decodeByteArray(a,0,a.length,o);
 }catch(Exception ignored){}finally{Bitmap ready=bitmap;ui(()->{pending.remove(url);ArrayList<java.lang.ref.WeakReference<ImageView>> refs=targets.remove(url);if(ready!=null&&(local||p.getBoolean("art",true))){covers.put(url,ready);for(java.lang.ref.WeakReference<ImageView> ref:refs){ImageView view=ref.get();if(view!=null&&url.equals(view.getTag()))view.setImageBitmap(ready);}}});}
 });
 }
 protected void onDestroy(){jobs.shutdownNow();images.shutdownNow();super.onDestroy();}
}






