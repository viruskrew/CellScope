package app.cookietools.cellscope;
import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.hardware.usb.*;
import android.media.*;
import android.os.*;
import android.view.*;
import android.widget.*;


import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;

public class Scope extends Activity {

 static final int[] DEFAULT_SCAN={718000,837000,847000,857000,890000,905000,1725000,1747000,1770000,1950000,2535000};
 int bg=0xff030912,panel=0xff091827,line=0xff203952,ink=0xffeffaff,dim=0xff9db5c1,gold=0xffffc879;
 int theme; volatile boolean running=false,huntMode=false,soundOn=false;

 TextView status,mode; Button run,huntBtn; Button[] rangeBtns=new Button[5]; Rank[] topBtns=new Rank[3]; Plot plot;
 ToneGenerator tone; long lastBeep=0;
 int[] topFreqs={0,0,0}; double[] topDbs={-999,-999,-999};
 double[] bandPeak;
 long[] seen;
 long resetTime;
 double usbRate;
 int activeWidth(){return huntMode?bandWidth:width;}
 String usb=""; int dp(float v){return Math.round(v*getResources().getDisplayMetrics().density);}
 int mint(){return Skin.accents[theme];}
 GradientDrawable shape(int c,int border){return Skin.tile(theme,c,border,getResources().getDisplayMetrics().density);}
 TextView text(String s,int size,int color){TextView v=new TextView(this);v.setText(s);v.setTextSize(size*(studio==null?1:studio.font()));v.setTextColor(color);v.setGravity(17);return v;}
 LinearLayout row(){LinearLayout r=new LinearLayout(this);r.setGravity(17);return r;}
 void put(LinearLayout r,View v,float weight,int height){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,dp(height),weight);p.setMargins(dp(3),0,dp(3),0);r.addView(v,p);}
 Button btn(String s,Runnable f){Button b=new Button(this);b.setAllCaps(theme!=1);b.setTypeface(Skin.font(theme));b.setTextSize(12);b.setMaxLines(2);b.setAutoSizeTextTypeUniformWithConfiguration(9,13,1,2);b.setPadding(0,0,0,0);b.setText(s);b.setStateListAnimator(null);b.setTextColor(ink);b.setBackground(shape(panel,line));b.setOnClickListener(v->f.run());return b;}
 int strength=1,sensitivity=1,errors;
 String lastError="None";
 void menuItem(LinearLayout box,String name,String description,Runnable run){
  LinearLayout b=block(box,name,description);b.addView(text("›",22,mint()),dp(24),dp(32));
  b.setOnClickListener(v->{closeSheet(box);fromSettings=true;try{run.run();}finally{fromSettings=false;}});
 }
 Options33 options;
 MultiSetup multi;
 MultiScreen multiScreen;
 MultiCycle cycle,retryCycle;
 int originalSpeed;
 void beginMulti(HuntPlan target,int count,boolean strongest,int pace){
  if(pending)return;
  if(count!=2||target.centers.length<2||!strongest&&!MultiCycle.valid(target.centers,2)){toast("Choose two distinct centers");return;}
  if(device==null){toast("Connect HackRF One");return;}
  stop();originalSpeed=speed;speed=pace;
  cycle=new MultiCycle(target.centers.length,count,strongest,multi.opt[2]);
  startPlan(target);
 }
 void endMulti(){
  if(multiScreen!=null){multiScreen.dismiss();multiScreen=null;}
  if(cycle!=null){speed=originalSpeed;cycle=null;clearTop();}
 }
 Button captureButton;
 final Runnable limitSession=()->{
  if(running&&options.autoStop){event("Auto Stop reached");finishHunt();toast("Auto Stop · session complete");}
 };
 String alertText="";
 long alertUntil;
 long remaining(){return Math.max(0,started+Options33.TIMES[options.time]*1000L-SystemClock.elapsedRealtime());}
 void scheduleEnd(){
  polling.removeCallbacks(limitSession);
  if(running&&options.autoStop)polling.postDelayed(limitSession,remaining());
 }
 void prepareSession(){
  huntStats.rules.above.clear();alertUntil=0;alertText="";scheduleEnd();
 }
 void checkAlert(double db){
  if(!options.alerts||!running||!huntStats.rules.crossing(freq,db,options.threshold))return;
  alertUntil=SystemClock.elapsedRealtime()+2400;
  alertText="ALERT  "+mhz(freq)+" MHz  ·  "+plot.fmt(db)+" dBFS";
  if(scanner==null)toast(alertText);
 }
 void applySessionOptions(boolean changed){
  if(changed){resumePlan=false;if(huntMode)stop();indexBands();}
  prepareSession();layout();
 }
 HuntPlan selection(){
  if(!options.favorites)return new HuntPlan(bands);
  Set<String> starred=pref().getStringSet("huntStars",Collections.emptySet());
  ArrayList<Band> targets=new ArrayList<>();
  for(Band b:bands)if(ScanRules.enabled(b.on,b.k,true,starred))targets.add(b);
  return new HuntPlan(targets);
 }
 void event(String message){AppLog.add(this,message);}
 Updates updates;
 void settings(){
  LinearLayout box=sheet("Settings","CellScope "+updates.version());
  studio.search(box);menuItem(box,"Field tools","Precision Finder, bursts, spectrum, maps and RF Lab",field::tools);
  menuItem(box,"Appearance & layout",full?"Zoom dashboard":"Live dashboard",this::appearance);
  menuItem(box,"Performance & audio",Studio.PERF[field.mode()]+"  ·  Live speed, FFT, history, sound and Dual",field::options);
  menuItem(box,"Signal & display","Auto-save, peak hold and timer",this::displayOptions);
  menuItem(box,"Sound & vibration","Intensity, response and test",this::feedback);
  menuItem(box,"Hunt & tools",Options33.MODES[options.mode]+"  ·  "+(options.favorites?"Favorites only":"Selected bands"),()->options.show(this));
  menuItem(box,"Dual",multi.opt[0]?"Two meters  ·  "+HuntStats.SPEED[multi.speed]:"Off",()->multi.settings(this));
  menuItem(box,"Band manager",selection().centers.length+" in next Hunt",this::bandManager);
  menuItem(box,"USB & connection",usb,this::diagnostics);
  menuItem(box,"Battery & performance",lean()?"Saver on · RF only":saver?"Saver on · Waterfall hidden":board().size[3]==0?"Saver off · Waterfall hidden in Edit":"Saver off · Saved layout",this::batteryOptions);
  menuItem(box,"Pictures & exports","Manage saved PNG, CSV, JSON and TXT files",()->new FileShelf(this).open());
  menuItem(box,"App log",(AppLog.store(this).getBoolean("enabled",true)?"On":"Off")+"  ·  View, export or clear events",()->AppLog.show(this));
  menuItem(box,"Profiles & backup","Save, load, export or import",this::profiles);
  menuItem(box,"Software update",Updates.MODES[updates.mode()]+"  ·  v"+updates.version(),()->updates.open(true));
  menuItem(box,"About & guide","Using CellScope",this::info);
  Button reset=showSheet(box,"Reset settings",()->confirm("Restore all factory settings? This removes custom bands, layouts and local profiles. Exported files and images are kept.",()->{
   stop();event("Settings reset");pref().edit().clear().apply();recreate();
  }));
  reset.setTextColor(0xffff938b);reset.setBackground(shape(panel,0xff9f5553));
 }
 void appearance(){
  LinearLayout box=sheet("Appearance","Home and Zoom have separate layouts");
  menuItem(box,"Theme Studio",Skin.names[theme],this::themes);
  menuItem(box,"Edit layout","Drag a card to move it or its corner to resize",()->{
   if(lean()){batteryOptions();return;}
   if(locked){toast("Turn off Layout lock first");return;}
   editing=true;layout();
  });
  Switch lock=option(box,"Layout lock","Prevent moving cards by touch",locked);
  Switch focus=option(box,"Zoom mode","Show the Zoom dashboard",full);
  Switch dim=option(box,"Night mode","Dim this app only",night);
  showSheet(box,"Apply",()->{
   locked=lock.isChecked();night=dim.isChecked();full=focus.isChecked();editing=false;
   pref().edit().putBoolean("locked",locked).putBoolean("night",night).putBoolean("full",full).apply();layout();
  });
 }
 void displayOptions(){
  LinearLayout box=sheet("Signal & display","Live measurements");
  Switch auto=option(box,"Auto-save config","Remember tuning, gain, scale and card layouts. Other settings save independently.",autosave);
  header(box,"STARTUP GAIN","Next launch");
  int[] preferred=chips(box,new String[]{"Remember","Auto","High","Medium","Standard","Low"},3,pref().getInt("startupGain",0));
  block(box,"Auto gain","Reduces overload, then raises gain after sustained weak input. ≈dBFS estimates the level at Standard gain.");
  Switch peak=option(box,"Peak hold","Show a gold marker for the session peak",peakHold);
  Switch time=option(box,"Session timer","Show elapsed time next to Library",timer);
  showSheet(box,"Apply",()->{
   autosave=auto.isChecked();peakHold=peak.isChecked();timer=time.isChecked();
   pref().edit().putInt("startupGain",preferred[0]).putBoolean("auto",autosave).putBoolean("peak",peakHold).putBoolean("timer",timer).apply();
   saveRF();saveDeck();layout();
  });
 }
 void applyPower(boolean enabled,boolean only){
  saver=enabled;rfOnly=only;field.applyRate();
  if(saver)editing=false;
  if(vibPaused()&&motor!=null)motor.cancel();
  pref().edit().putBoolean("rfOnly",rfOnly).putBoolean("pauseVib",pauseVib)
    .putBoolean("battery",battery).putBoolean("saver",saver).apply();
 }
 void batteryOptions(){
  LinearLayout box=sheet("Battery & performance","Live power and display preferences");
  Switch bat=option(box,"Battery monitor","Charge, temperature and current. Always visible in Zoom.",battery);
  Switch eco=option(box,"Battery saver","Right = ON. Stops Waterfall and slows Live updates to 200 ms. Left = OFF. Restores your layout and previous speed. Brightness stays unchanged.",saver);
  Switch only=option(box,"RF only in Battery saver","Also hide Trend and Spectrum. Hunt results and saved readings stay available.",rfOnly);
  Switch quiet=option(box,"Pause vibration in Battery saver","Keep your chosen intensity and restore pulses when Battery saver is off.",pauseVib);
  TextView state=text("",13,mint());box.addView(state,-1,dp(44));
  Runnable describe=()->state.setText(eco.isChecked()?(only.isChecked()?"ON  ·  RF only":"ON  ·  Eco  ·  Waterfall off"):
    "OFF  ·  "+Studio.PERF[PowerMode.normal(studio.get("performance",6))]+(board().size[3]==0?"  ·  Waterfall hidden in Edit":huntMode?"  ·  Paused during scan":"  ·  Waterfall enabled"));
  for(Switch sw:new Switch[]{eco,only})sw.setOnCheckedChangeListener((v,on)->{((Runnable)sw.getTag()).run();describe.run();});
  describe.run();
  block(box,"Phone   "+meter.label(),"Net battery current over recent samples. + means charging. Includes the whole phone and USB accessories.");
  block(box,Spectrum.loaded?"Accelerated FFT":"Java FFT",String.format(Locale.US,"%.1f MB/s processed. Stop reception to reduce power use.",running?usbRate:0));
  showSheet(box,"Apply",()->{
   battery=bat.isChecked();pauseVib=quiet.isChecked();
   applyPower(eco.isChecked(),only.isChecked());
   layout();
  });
 }
 void feedback(){
  LinearLayout box=sheet("Sound & vibration","Rate follows the signal level");
  Switch audio=option(box,"Sound","Use media volume",soundOn);
  Switch vib=option(box,"Vibration",vibPaused()?"Paused by Battery saver. Test pulses still work.":"Faster pulses for stronger signals",vibration);
  header(box,"INTENSITY","Pulse strength");
  int[] amp=chips(box,new String[]{"Light","Medium","Strong"},3,strength);
  gap(box,10);header(box,"SENSITIVITY","Response");
  int[] sense=chips(box,new String[]{"Low","Normal","High"},3,sensitivity);
  gap(box,10);Button test=btn("Test vibration",()->pulse(120,amp[0]));box.addView(test,-1,dp(44));
  if(motor==null||!motor.hasVibrator()){vib.setChecked(false);vib.setEnabled(false);((View)vib.getParent()).setEnabled(false);test.setEnabled(false);}
  showSheet(box,"Apply",()->{
   vibration=vib.isChecked();soundOn=audio.isChecked();strength=amp[0];sensitivity=sense[0];
   pref().edit().putBoolean("vib",vibration).putBoolean("soundOn",soundOn).putInt("strength",strength).putInt("sensitivity",sensitivity).apply();
   if(!vibration&&motor!=null)motor.cancel();
  });
 }
 void pulse(int ms,int amp){
  if(motor!=null&&motor.hasVibrator()){
   int amplitude=motor.hasAmplitudeControl()?new int[]{65,150,255}[amp]:VibrationEffect.DEFAULT_AMPLITUDE;
   motor.vibrate(VibrationEffect.createOneShot(ms*(amp+2)/3,amplitude));
  }
 }
 void diagnostics(){
  refresh();LinearLayout box=sheet("USB diagnostics",usb);
  Switch re=option(box,"Auto reconnect","Resume an interrupted session when HackRF returns while the app is open",reconnect);
  TextView stats=words("",14,ink);stats.setMinLines(8+Math.min(10,observed.length));stats.setPadding(dp(12),dp(12),dp(12),dp(12));stats.setBackground(shape(panel,line));box.addView(stats);
  stats.post(new Runnable(){public void run(){
   if(!stats.isAttachedToWindow())return;
   stats.setText(String.format(Locale.US,"%s\nUSB permission   %s\nProcessed   %.1f MB/s\nSession   %s\nErrors since launch   %d\nLast error   %s",usb,device==null?"—":manager.hasPermission(device)?"Granted":"Pending",running?usbRate:0,duration(),errors,lastError)+(autoGain?"\nAUTO · "+gainTitle()+" · "+gainChanges+" changes\nInput "+plot.fmt(inputPeak)+" dBFS · Standard ref.":"")+"\nWaterfall   "+(plot.waterActive?(running&&!frozen?"Live":"Idle"):"Paused")+" · "+plot.rows+" rows\n\n"+audit());
   stats.postDelayed(this,900);
  }});
  gap(box,10);box.addView(words("Hunt skips transition buffers. Throughput is not a lost-sample counter.",12,dim));
  showSheet(box,"Apply",()->{reconnect=re.isChecked();if(!reconnect)resumeUSB=false;pref().edit().putBoolean("reconnect",reconnect).apply();});
 }
 boolean resumeUSB,resumeHunt,disconnected;
 long failedAt=-10000;
 boolean failedHunt;
 final Runnable reconnectTask=this::resumeIfConnected; void resumeIfConnected(){
  if(!resumeUSB||!visible||!hasWindowFocus()||running||pending||device==null||!reconnect)return;
  boolean h=resumeHunt;resumeUSB=false;resumeHunt=false;
  if(h&&retryCycle!=null){MultiCycle previous=retryCycle;retryCycle=null;beginMulti(plan,previous.count,previous.strongest,multi.speed);}
  else if(h&&SCAN_KHZ.length>0)startPlan(plan);else start();
 };
 void checkReconnect(){
  if(resumeUSB&&visible&&device!=null&&!running&&!pending&&hasWindowFocus()){
   polling.removeCallbacks(reconnectTask);
   polling.postDelayed(reconnectTask,350);
  }
 }
 @Override public void onNewIntent(Intent intent){super.onNewIntent(intent);refresh();}

 final BroadcastReceiver cable=new BroadcastReceiver(){public void onReceive(Context c,Intent i){refresh();}};
 void refresh(){
  UsbDevice previous=device;device=null;
  for(UsbDevice d:manager.getDeviceList().values())if(HackRf.supported(d)){device=d;break;}
  if((previous==null)!=(device==null))event(device==null?"HackRF disconnected":"HackRF detected");
  if(previous!=null&&device==null){
   boolean lost=SystemClock.elapsedRealtime()-failedAt<5000;
   if(!lost)retryCycle=cycle;disconnected=true;resumeUSB=reconnect&&(running||pending||resumeUSB||lost);resumeHunt=huntMode||(lost&&failedHunt);
   android.util.Log.i("CellScope","Detached. Resume requested="+resumeUSB);
   error=null;pending=false;retry=false;lastError="HackRF disconnected";errors++;
   if(running||huntMode)stop();else controls();
   toast("HackRF disconnected");
  }
  if(previous==null&&device!=null){
   error=null;if(disconnected)toast("HackRF connected");disconnected=false;
  }
  usb=device==null?(disconnected?"HackRF disconnected":"Connect HackRF One"):pending?"Allow USB access":manager.hasPermission(device)?"HackRF connected":"HackRF detected";
  status.setText(device==null?usb:error!=null?error:running&&usbRate>0?String.format(Locale.US,"RX · %.1f MB/s%s",usbRate,usbRate<(huntMode?24:30)?" · LOW":""):usb);
  status.setTextColor(error!=null||disconnected?gold:mint());
  if(clockView!=null)clockView.setText(running&&options.autoStop?"−"+countdown():duration());
  checkReconnect();
 }


 Dashboard normal,focus;
 volatile boolean frozen;
 boolean editing,locked,screenLock,peakHold=true,night,timer,reconnect=true;
 long started,elapsed;
 TextView clockView;
 Button freezeBtn;
 ScrollView deck;
 LinearLayout stack,main;
 View[] views=new View[5];
 Dashboard board(){return full?focus:normal;}
 void saveDeck(){
  if(autosave)pref().edit().putString("normal",normal.toString()).putString("focus",focus.toString()).apply();
 }
 void redraw(){for(int i=0;i<4;i++)if(views[i]!=null&&(i!=3||!huntMode))views[i].invalidate();}
 class Corner extends View {
  final int id,unit;
  final FrameLayout frame;
  final Paint paint=new Paint(3);
  float down;int initial,scrollStart,prev;
  boolean pressed;
  Corner(FrameLayout frame,int id,int unit){
   super(Scope.this);this.frame=frame;this.id=id;this.unit=unit;
   setContentDescription("Drag to resize "+Dashboard.labels[id]);
  }
  protected void onDraw(Canvas c){
   float x=getWidth()-dp(6),y=getHeight()-dp(5);
   paint.setColor(pressed?gold:mint());paint.setStrokeWidth(dp(1.6f));paint.setStrokeCap(Paint.Cap.ROUND);
   for(int i=0;i<3;i++){
    float d=dp(4+4*i);c.drawLine(x-d,y,x,y-d,paint);
   }
  }
  public boolean onTouchEvent(MotionEvent e){
   switch(e.getActionMasked()){
    case MotionEvent.ACTION_DOWN:
     getParent().requestDisallowInterceptTouchEvent(true);
     down=e.getRawY();initial=frame.getHeight();scrollStart=deck.getScrollY();
     prev=board().percent[id];pressed=true;invalidate();break;
    case MotionEvent.ACTION_MOVE:
     int[] loc=new int[2];deck.getLocationOnScreen(loc);
     if(e.getRawY()>loc[1]+deck.getHeight()-dp(12))deck.scrollBy(0,dp(5));
     int px=initial+Math.round(e.getRawY()-down)+deck.getScrollY()-scrollStart;
     board().percent[id]=Math.max(70,Math.min(220,Math.round(100f*px/unit)));
     updateHeight(frame,id,unit*board().percent[id]/100);
     break;
    case MotionEvent.ACTION_CANCEL:case MotionEvent.ACTION_UP:
     pressed=false;invalidate();getParent().requestDisallowInterceptTouchEvent(false);
     if(e.getActionMasked()==MotionEvent.ACTION_CANCEL){board().percent[id]=prev;updateHeight(frame,id,initial);}
     else saveDeck();
   }
   return true;
  }
 }
 void updateHeight(FrameLayout frame,int id,int height){
  frame.getLayoutParams().height=height;
  if(id==4)for(Rank r:topBtns)r.getLayoutParams().height=Math.max(1,height-dp(8));
  frame.requestLayout();
 }
 void rebuild(){
  if(deck==null)return;
  plot.syncWaterfall();
  int scroll=deck.getScrollY();stack.removeAllViews();
  if(ranks.getParent()!=null)((ViewGroup)ranks.getParent()).removeView(ranks);
  boolean rankSpace=huntMode||topFreqs[0]>0;
  boolean compact=rankSpace&&board().size[4]!=0||huntMode;
  int[] base={full?347:209,full?117:100,85,120,76};
  int available=deck.getHeight();
  float fit=available==0?1:Math.min(1.25f,Math.max(.72f,(available-dp(1))/(float)dp((full?464:514)+(compact?76:0))));
  if(huntMode&&!editing){
   Button browse=btn("●  Hunt active   ·   "+SCAN_KHZ.length+(SCAN_KHZ.length==1?" band":" bands")+"     View all  ›",this::showScanner);
   browse.setTextColor(mint());browse.setBackground(shape(Skin.mix(panel,mint(),.07f),mint()));
   browse.setTag(-1);stack.addView(browse,-1,dp(40));
   int total=0;
   for(int id:new int[]{0,2,4})if(board().visible(id,saver,true,rfOnly))total+=base[id]*board().percent[id]/100;
   if(available>0)fit=Math.max(.65f,Math.min(1.4f,(available-dp(43))/(float)dp(Math.max(1,total))));
  }
  Arrays.fill(views,null);
  for(int id:board().order){
   if(huntMode&&!editing&&(id==1||id==3))continue;
   if(id==3&&saver||lean()&&(id==1||id==2))continue;
   if(id==4&&!rankSpace&&!editing)continue;
   boolean shown=board().visible(id,saver,huntMode,rfOnly);
   if(!shown&&!editing)continue;
   LinearLayout item=column();item.setTag(id);stack.addView(item);
   if(!shown){
    item.addView(btn("Show "+Dashboard.labels[id],()->{board().resize(id,2);saveDeck();rebuild();}),-1,dp(42));continue;
   }
   FrameLayout frame=new FrameLayout(this);
   int unit=Math.max(1,dp(base[id]*fit*new float[]{1,.88f,1.15f}[studio.get("size",2)]));
   int h=unit*board().percent[id]/100;
   item.addView(frame,-1,h);
   View face;
   if(id==4){
    face=ranks;
    for(Rank rank:topBtns)rank.getLayoutParams().height=Math.max(dp(32),h-dp(8));

   }else{
    face=new View(this){protected void onDraw(Canvas c){plot.drawCard(c,id,getWidth(),getHeight());}};
    face.setContentDescription(Dashboard.labels[id]);face.setOnClickListener(v->field.expand(id));views[id]=face;
   }
   frame.addView(face,new FrameLayout.LayoutParams(-1,-1));
   if(!locked&&!lean()){
    if(editing){
     FrameLayout.LayoutParams params=(FrameLayout.LayoutParams)face.getLayoutParams();
     params.rightMargin=dp(35);face.setLayoutParams(params);
     View overlay=new View(this);frame.addView(overlay,new FrameLayout.LayoutParams(-1,-1));
     drag(overlay,item,id,true);
     Button hide=btn("×",()->{
      if(id==0&&board().size[1]+board().size[2]==0&&(saver||board().size[3]==0)){toast("Show another Live card first");return;}
     if(id==4&&huntMode){toast("Stop Hunt before hiding results");return;}
      if(!board().resize(id,0)){toast("Keep at least one card");return;}
      saveDeck();rebuild();
     });hide.setContentDescription("Hide "+Dashboard.labels[id]);hide.setTextSize(18);
     frame.addView(hide,new FrameLayout.LayoutParams(dp(30),dp(30),Gravity.TOP|Gravity.END));
    }else if(id!=4)drag(face,item,id,false);
    frame.addView(new Corner(frame,id,unit),new FrameLayout.LayoutParams(dp(30),dp(26),Gravity.BOTTOM|Gravity.END));
   }
  }
  deck.post(()->deck.scrollTo(0,scroll));
 }


 void drag(View handle,View item,int id,boolean instant){
  handle.setOnTouchListener(new View.OnTouchListener(){
   boolean moving;float down;int before;
   void begin(){
    moving=true;before=deck.getScrollY();item.setElevation(dp(12));item.setBackground(shape(panel,mint()));
    handle.getParent().requestDisallowInterceptTouchEvent(true);
    handle.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
   }
   final Runnable trigger=this::begin;
   public boolean onTouch(View v,MotionEvent e){
    switch(e.getActionMasked()){
     case MotionEvent.ACTION_DOWN:
      down=e.getRawY();if(instant)begin();else v.postDelayed(trigger,430);break;
     case MotionEvent.ACTION_MOVE:
      if(!moving){if(Math.abs(e.getRawY()-down)>dp(10))v.removeCallbacks(trigger);break;}
      int[] loc=new int[2];deck.getLocationOnScreen(loc);
      if(e.getRawY()<loc[1]+dp(35))deck.scrollBy(0,-dp(9));
      if(e.getRawY()>loc[1]+deck.getHeight()-dp(35))deck.scrollBy(0,dp(9));
      item.setTranslationY(e.getRawY()-down+deck.getScrollY()-before);break;
     case MotionEvent.ACTION_UP:case MotionEvent.ACTION_CANCEL:
      v.removeCallbacks(trigger);
      if(moving){
       moving=false;item.setElevation(0);item.setBackground(null);
       float dy=item.getTranslationY();item.setTranslationY(0);
       v.getParent().requestDisallowInterceptTouchEvent(false);
       if(e.getActionMasked()==MotionEvent.ACTION_UP){
        float y=item.getTop()+item.getHeight()/2f+dy;
        int target=board().position(id);
        for(int j=0;j<stack.getChildCount();j++){
         View x=stack.getChildAt(j);
         if(y>=x.getTop()&&y<x.getBottom()||j==0&&y<0||j==stack.getChildCount()-1&&y>=x.getBottom())
          target=board().position((int)x.getTag());
        }
        if(target!=board().position(id)){board().move(id,target);saveDeck();rebuild();}
        else if(!instant&&!editing&&Math.abs(dy)<dp(10)){editing=true;layout();}
       }
      }else if(!instant&&e.getActionMasked()==MotionEvent.ACTION_UP&&Math.abs(e.getRawY()-down)<dp(10))v.performClick();
    }
    return true;
   }
  });
 }
 void actions(LinearLayout root){
  LinearLayout strip=row();strip.setPadding(0,dp(2),0,dp(4));
  if(editing){
   put(strip,btn("Done",()->{editing=false;saveDeck();layout();}),1,38);
   put(strip,btn("Reset layout",()->confirm("Restore this layout?",()->{if(full)focus=new Dashboard(true);else normal=new Dashboard(false);saveDeck();rebuild();})),1.45f,38);

  }else{
   put(strip,btn(lean()?"RF only":locked?"Fixed":"Edit",()->{if(lean()){batteryOptions();return;}if(locked){toast("Unlock in Settings › Appearance");return;}editing=true;layout();}),1,35);
   freezeBtn=btn(frozen?"Resume":"Freeze",()->{
    if(!running||huntMode||!plot.valid){toast("Start Live to freeze the chart");return;}
    frozen=!frozen;updateMode();
   });put(strip,freezeBtn,1.22f,35);
   captureButton=btn("Capture",this::capture);put(strip,captureButton,1.26f,35);
   put(strip,btn("Library",this::library),1.18f,35);
   clockView=text(duration(),11,ink);if(timer||options.autoStop)put(strip,clockView,1.24f,35);
  }
  root.addView(strip);
 }
 String countdown(){long sec=(remaining()+999)/1000;return String.format(Locale.US,"%02d:%02d",sec/60,sec%60);}
 String duration(){
  long t=(running?SystemClock.elapsedRealtime()-started:elapsed)/1000;
  return String.format(Locale.US,"%02d:%02d",t/60,t%60);
 }
 void attachDeck(LinearLayout root){
  deck=new ScrollView(this);stack=column();deck.addView(stack);
  if(lean()){deck.setFillViewport(true);stack.setGravity(Gravity.CENTER_VERTICAL);}
  root.addView(deck,new LinearLayout.LayoutParams(-1,0,1));
  deck.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->{if(v==deck&&b-t!=ob-ot)rebuild();});
  rebuild();actions(root);
 }
 void screenGuard(){
  if(!screenLock)return;
  FrameLayout shield=new FrameLayout(this);shield.setClickable(true);
  Button unlock=btn("Hold to unlock",()->toast("Keep holding to unlock"));
  unlock.setTextColor(mint());unlock.setOnLongClickListener(v->{screenLock=false;layout();return true;});
  FrameLayout.LayoutParams params=new FrameLayout.LayoutParams(-1,dp(58),Gravity.BOTTOM);params.bottomMargin=dp(5);
  shield.addView(unlock,params);addContentView(shield,new ViewGroup.LayoutParams(-1,-1));
 }
 void brightness(){
  WindowManager.LayoutParams p=getWindow().getAttributes();
  p.screenBrightness=night?.08f:-1;getWindow().setAttributes(p);
 }

 SharedPreferences pref(){return getPreferences(0);}
 void toast(String s){Toast.makeText(this,s,Toast.LENGTH_SHORT).show();}
 void confirm(String msg,Runnable yes){
  AlertDialog confirmation=new AlertDialog.Builder(this).setTitle("Are you sure?").setMessage(msg)
   .setNegativeButton("Cancel",null).setPositiveButton("Confirm",(d,w)->yes.run()).show();
  confirmation.getWindow().setBackgroundDrawable(shape(panel,line));
  confirmation.getButton(-1).setTextColor(gold);confirmation.getButton(-2).setTextColor(mint());
 }
 String[] flags={"auto","battery","full","soundOn","vib","night","timer","reconnect","peak","locked"};
 String[] numbers={"freq","width","ampOn","lna","gain","zoom","theme","strength","sensitivity"};
 int[] limits={6000000,9,1,5,31,3,10,2,2};
 String snapshot(){
  try{
   org.json.JSONObject o=new org.json.JSONObject();o.put("format","CellScope3");o.put("studio4",studio.json());o.put("smartGain",autoGain);o.put("startupGain",pref().getInt("startupGain",0));o.put("options33",options.save());o.put("multi34",multi.save());o.put("starOrder",pref().getString("starOrder",""));o.put("huntSpeed",speed);o.put("huntSort",pref().getInt("huntSort",3));
   for(String key:new String[]{"huntStars","huntPins"})o.put(key,new org.json.JSONArray(pref().getStringSet(key,Collections.emptySet())));o.put("saver",saver);o.put("rfOnly",rfOnly);o.put("pauseVib",pauseVib);
   boolean[] f={autosave,battery,full,soundOn,vibration,night,timer,reconnect,peakHold,locked};
   int[] n={huntMode?manualFreq:freq,width,ampOn,lna,gain,zoom,theme,strength,sensitivity};
   for(int i=0;i<flags.length;i++)o.put(flags[i],f[i]);
   for(int i=0;i<numbers.length;i++)o.put(numbers[i],n[i]);
   o.put("bands",packBands(bands));o.put("normal",normal.toString());o.put("focus",focus.toString());
   return o.toString();
  }catch(Exception e){throw new IllegalStateException(e);}
 }
 void restore(String data){
  try{
   org.json.JSONObject o=new org.json.JSONObject(data);
   if(!"CellScope3".equals(o.getString("format")))throw new Exception();
   SharedPreferences.Editor e=pref().edit();
   e.putString("studio4",o.has("studio4")?o.getJSONObject("studio4").toString():"{}");
   e.putString("multi34",new MultiSetup(o.optString("multi34","{}")).save()).putString("starOrder",o.optString("starOrder",""));
   e.putBoolean("smartGain",o.optBoolean("smartGain")).putInt("startupGain",Math.max(0,Math.min(5,o.optInt("startupGain"))));
   e.putString("options33",new Options33(o.optString("options33","{}")).save());
   e.putInt("huntSpeed",Math.max(0,Math.min(2,o.optInt("huntSpeed",1))));
   e.putInt("huntSort",Math.max(0,Math.min(3,o.optInt("huntSort",0))));
   for(String key:new String[]{"huntStars","huntPins"}){
    org.json.JSONArray ids=o.optJSONArray(key);Set<String> saved=new HashSet<>();
    if(ids!=null)for(int i=0;i<ids.length();i++){
     int k=ids.getInt(i);if(k<1000||k>6000000)throw new IllegalArgumentException();
     saved.add(Integer.toString(k));
    }
    e.putStringSet(key,saved);
   }
   e.putBoolean("saver",o.optBoolean("saver",false));e.putBoolean("rfOnly",o.optBoolean("rfOnly",false));e.putBoolean("pauseVib",o.optBoolean("pauseVib",false));for(String key:flags)e.putBoolean(key,o.getBoolean(key));
   for(int i=0;i<numbers.length;i++){
    int x=o.getInt(numbers[i]);if(x<(i==0?1000:0)||x>limits[i])throw new Exception();
    e.putInt(numbers[i],x);
   }
   for(String key:new String[]{"normal","focus"})e.putString(key,Dashboard.parse(o.getString(key)).toString());
   e.putString("bands",packBands(unpack(o.getString("bands"))));
   stop();e.apply();recreate();
  }catch(Exception e){toast("Invalid CellScope profile. Nothing changed.");}
 }
 void profiles(){
  LinearLayout box=sheet("Profiles & backup","Save the current setup, even with Auto-save off");
  EditText name=input("New profile name","",32);box.addView(name,-1,dp(45));gap(box,6);
  LinearLayout files=row();
  Button export=btn("Export JSON",()->exportNow());
  Button load=btn("Import JSON",()->chooseFile(43,"application/json",null));
  put(files,export,1,42);put(files,load,1,42);box.addView(files);gap(box,14);
  for(String key:new TreeSet<>(pref().getAll().keySet()))if(key.startsWith("profile.")){
   LinearLayout row=block(box,key.substring(8),"Tap to load");
   row.setOnClickListener(v->confirm("Load this profile and stop reception?",()->{closeSheet(box);restore(pref().getString(key,""));}));
   row.addView(btn("Delete",()->confirm("Delete this profile?",()->{pref().edit().remove(key).apply();event("Profile deleted");row.setVisibility(View.GONE);})),dp(70),dp(38));
  }
  Button store=showSheet(box,"Save profile",()->{
   String k="profile."+name.getText().toString().trim();
   Runnable save=()->{pref().edit().putString(k,snapshot()).apply();event("Profile saved");toast("Profile saved");};
   if(pref().contains(k))confirm("Replace the existing profile?",save);else save.run();
  });
  Runnable check=()->{boolean ok=!name.getText().toString().trim().isEmpty();store.setEnabled(ok);store.setAlpha(ok?1:.4f);};
  watch(name,check);check.run();
  export.setOnClickListener(v->{closeSheet(box);exportNow();});
  load.setOnClickListener(v->{closeSheet(box);chooseFile(43,"application/json",null);});
 }
 void closeSheet(LinearLayout box){((Dialog)box.getTag()).dismiss();}
 void exportNow(){chosenData=snapshot();chooseFile(42,"application/json","CellScope-config.json");}
 String chosenData;
 Bitmap shot;
 void chooseFile(int id,String mime,String title){
  Intent i=new Intent(title==null?Intent.ACTION_OPEN_DOCUMENT:Intent.ACTION_CREATE_DOCUMENT);
  i.addCategory(Intent.CATEGORY_OPENABLE);i.setType(mime);
  if(id==FileShelf.PICK){
   i.addFlags(FileShelf.GRANTS);
   i.putExtra(Intent.EXTRA_MIME_TYPES,new String[]{"image/png","application/json","text/*","application/octet-stream"});
  }if(title!=null)i.putExtra(Intent.EXTRA_TITLE,title);
  try{startActivityForResult(i,id);}catch(ActivityNotFoundException e){toast("No document picker installed");}
 }
 boolean writing;
 String captureDate(long time){
  return new java.text.SimpleDateFormat("dd MMM yyyy  ·  HH:mm:ss",Locale.US).format(new Date(time));
 }
 java.io.File captureDir(){return new java.io.File(getFilesDir(),"sessions");}
 org.json.JSONObject captureRecord(long time)throws Exception{
   org.json.JSONObject record;
   record=new org.json.JSONObject(snapshot());
   record.put("multi",multiScreen!=null);
   record.put("time",time).put("center",freq).put("span",activeWidth()).put("hunt",huntMode)
    .put("elapsed",duration()).put("db",plot.db).put("avg",plot.avg).put("peak",plot.peak)
    .put("clip",plot.clipped).put("phone",batteryText).put("power",battery||full?meter.label():"");
   if(plot.trace.marked())record.put("mark",plot.trace.reference);
   org.json.JSONArray history=new org.json.JSONArray();
   for(int i=plot.trace.count-1;i>=0;i--){
    int k=plot.trace.index(i);
    history.put(new org.json.JSONArray().put(plot.trace.times[plot.trace.index(0)]-plot.trace.times[k]).put(plot.trace.values[k]));
   }
   record.put("trend",history);
   if(!huntMode){
    org.json.JSONArray spectrum=new org.json.JSONArray();
    for(float bin:plot.bins)spectrum.put((double)bin);
    record.put("spectrum",spectrum);
   }
   org.json.JSONArray scanned=new org.json.JSONArray();
   if(huntMode)for(int slot=0;slot<(multiScreen==null?SCAN_KHZ.length:multiScreen.slots.length);slot++){
    int i=multiScreen==null?slot:multiScreen.slots[slot];
    org.json.JSONArray row=new org.json.JSONArray().put(SCAN_KHZ[i]).put(scanWidth[i]);
    if(seen[i]>0&&bandPeak[i]>-140)row.put(bandPeak[i]);
    if(row.length()==2)row.put(org.json.JSONObject.NULL);
    row.put(plan.names[i]);
    if(Double.isFinite(huntStats.peaks[i]))row.put(huntStats.peaks[i]);else row.put(org.json.JSONObject.NULL);
    row.put(new org.json.JSONArray(huntStats.history[i]));
    if(multiScreen!=null){
     if(Double.isFinite(multiScreen.marks[i]))row.put(multiScreen.marks[i]);else row.put(org.json.JSONObject.NULL);
     row.put(multiScreen.clips[i]);if(multiScreen.clips[i])record.put("clip",true);
    }
    if(multiScreen==null&&huntLog!=null){
     HuntBursts.Hit hit=huntLog.hits[i];
     if(hit.count>0)row.put(new org.json.JSONObject().put("rise",hit.rise).put("count",hit.count)
      .put("at",time-(SystemClock.elapsedRealtime()-hit.time)).put("raw",hit.peak)
      .put("gain",hit.gain<0?"Manual":AutoGain.NAMES[hit.gain]));
    }
    scanned.put(row);
   }
   record.put("selected",scanned).put("huntSpeed",speed);
   return record;
 }
 void capture(){
  if(writing){toast("Saving capture…");return;}
  boolean held=scanner!=null&&scanner.stopped&&scanner.record!=null;
  if(!plot.valid&&!held){toast("Start a measurement first");return;}
  long time=System.currentTimeMillis();
  final org.json.JSONObject record;
  try{
   record=held?new org.json.JSONObject(scanner.record.toString()).put("time",time):captureRecord(time);
  }catch(Exception e){toast("Could not read this frame");return;}
  View surface=multiScreen!=null?multiScreen.root:scanner==null?main:scanner.root;
  Bitmap image=Bitmap.createBitmap(surface.getWidth(),surface.getHeight(),Bitmap.Config.ARGB_8888);
  surface.draw(new Canvas(image));String name="CellScope-"+time+".png";
  writing=true;
  new Thread(()->{
   java.io.File folder=captureDir();folder.mkdirs();
   java.io.File png=new java.io.File(folder,time+".png"),meta=new java.io.File(folder,time+".json");
   try{
    try(java.io.OutputStream out=new java.io.FileOutputStream(png)){
     if(!image.compress(Bitmap.CompressFormat.PNG,100,out))throw new java.io.IOException();
    }
    try(java.io.OutputStream out=new java.io.FileOutputStream(meta)){
     out.write(record.toString().getBytes("UTF-8"));
    }
   }catch(Exception ex){
    png.delete();meta.delete();runOnUiThread(()->{writing=false;toast("Save failed. Check storage.");});return;
   }
   runOnUiThread(()->event(record.optBoolean("multi")?"Dual capture saved":record.optBoolean("hunt")?"Hunt capture saved":"Live capture saved"));
   if(Build.VERSION.SDK_INT<29){
    runOnUiThread(()->{writing=false;shot=image;chooseFile(44,"image/png",name);});return;
   }
   android.net.Uri uri=null;
   try{
    ContentValues values=new ContentValues();values.put("_display_name",name);values.put("mime_type","image/png");
    values.put("relative_path","Pictures/CellScope");values.put("is_pending",1);
    uri=getContentResolver().insert(android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI,values);
    try(java.io.OutputStream out=getContentResolver().openOutputStream(uri);java.io.InputStream in=new java.io.FileInputStream(png)){
     byte[] buffer=new byte[65536];int n;while((n=in.read(buffer))!=-1)out.write(buffer,0,n);
    }
    values.clear();values.put("is_pending",0);getContentResolver().update(uri,values,null,null);
    runOnUiThread(()->{writing=false;toast("Saved to Library and Pictures/CellScope");});
   }catch(Exception ex){
    if(uri!=null)try{getContentResolver().delete(uri,null,null);}catch(Exception ignored){}
    runOnUiThread(()->{writing=false;toast("Saved in Library only");});
   }
  },"Capture-save").start();
 }
 boolean eraseCapture(java.io.File meta){
  if(!meta.delete()){toast("Could not remove capture");return false;}
  java.io.File image=new java.io.File(captureDir(),meta.getName().replace(".json",".png"));
  if(image.exists()&&!image.delete())toast("Private preview could not be removed");
  event("Library record deleted");return true;
 }
 void removeRecord(LinearLayout box,java.io.File meta,org.json.JSONObject record){
  confirm("Delete this "+CaptureTools.kind(record)+" capture from "+captureDate(record.optLong("time"))+"?"+(record.optBoolean("multi")?"\n"+multiCenters(record):"")+"\nPictures and exports stay.",()->{
   if(eraseCapture(meta)){closeSheet(box);library();}
  });
 }
 void library(){
  if(writing){toast("Finishing capture…");return;}
  LinearLayout box=sheet("Capture library","Saved readings and receiver settings");
  Button older=btn("Open older PNG",()->{closeSheet(box);chooseFile(45,"image/png",null);});
  box.addView(older,-1,dp(40));gap(box,10);
  java.io.File[] files=captureDir().listFiles((dir,name)->name.endsWith(".json"));
  if(files==null||files.length==0)block(box,"No saved measurements","Tap Capture during Live or Hunt. Older screenshots remain in Pictures/CellScope.");
  else{
   Arrays.sort(files,Collections.reverseOrder());
   for(java.io.File f:files)try{
    String raw=new String(java.nio.file.Files.readAllBytes(f.toPath()),"UTF-8");
    org.json.JSONObject o=new org.json.JSONObject(raw);
    long time=o.getLong("time");
    LinearLayout item=o.optBoolean("multi")?block(box,CaptureTools.label(o)+"  ·  "+HuntStats.SPEED[o.optInt("huntSpeed",0)],captureDate(time)+"\n"+multiCenters(o)):block(box,CaptureTools.label(o)+"  ·  "+mhz(o.getInt("center"))+" MHz",
      captureDate(time)+"\n"+plot.fmt(o.getDouble("db"))+" dBFS   /   "+choices[o.getInt("span")]);
    Button remove=btn("Delete",()->removeRecord(box,f,o));remove.setTextColor(0xffff938b);
    item.addView(remove,dp(67),dp(38));
    item.setOnClickListener(v->{closeSheet(box);preview(o,f);});
   }catch(Exception ignore){block(box,"Unreadable capture",f.getName());}
  }
  showSheet(box,"Done",()->{});
 }
 String multiCenters(org.json.JSONObject o){
  org.json.JSONArray records=o.optJSONArray("selected");
  StringBuilder result=new StringBuilder();
  for(int i=0;i<records.length();i++){
   if(i!=0)result.append(" / ");
   result.append(mhz(records.optJSONArray(i).optInt(0)));
  }
  return result+" MHz";
 }
 void preview(org.json.JSONObject o,java.io.File meta){
  long time=o.optLong("time");boolean scan=o.optBoolean("hunt");
  java.io.File png=new java.io.File(captureDir(),time+".png");
  LinearLayout box=sheet(o.optString("label","").isEmpty()?(o.optBoolean("multi")?CaptureTools.label(o)+" capture":scan?"Hunt capture":"Live capture"):CaptureTools.label(o),captureDate(time));
  new CaptureTools(this).actions(box,o,meta);
  ImageView photo=new ImageView(this);photo.setScaleType(ImageView.ScaleType.FIT_CENTER);
  photo.setImageBitmap(BitmapFactory.decodeFile(png.getPath()));
  photo.setOnClickListener(v->{Dialog large=new Dialog(this);large.requestWindowFeature(1);
   ImageView img=new ImageView(this);img.setImageBitmap(BitmapFactory.decodeFile(png.getPath()));
   img.setOnClickListener(x->large.dismiss());large.setContentView(img);large.show();large.getWindow().setLayout(-1,-1);});
  box.addView(photo,-1,dp(210));gap(box,9);
  if(o.optBoolean("smartGain"))block(box,"AUTO  ·  ≈dBFS","Estimated at Standard gain. Hardware settings show the final visit.");
  if(o.optBoolean("multi"))block(box,multiCenters(o),"LNA "+o.optInt("lna")*8+"   VGA "+o.optInt("gain")*2+"   AMP "+(o.optInt("ampOn")==1?"on":"off")+"   ·   "+o.optString("elapsed"));
  else block(box,mhz(o.optInt("center"))+" MHz  /  "+choices[o.optInt("span")],
   "Level "+plot.fmt(o.optDouble("db"))+"   AVG "+plot.fmt(o.optDouble("avg"))+"   Peak "+plot.fmt(o.optDouble("peak"))+" dBFS"+
   (o.optBoolean("clip")?"\nClipping detected":"")+"\nLNA "+o.optInt("lna")*8+"   VGA "+o.optInt("gain")*2+"   AMP "+(o.optInt("ampOn")==1?"on":"off")+
   "\nSession "+o.optString("elapsed")+(o.has("mark")?"   Mark "+plot.fmt(o.optDouble("mark"))+" dBFS":""));
  String[] scales={"0","+10","+20","−10"};
  if(!o.optBoolean("multi"))block(box,"Spectrum scale   "+scales[o.optInt("zoom")]+" dB",o.optString("phone")+"    "+o.optString("power","— mA"));
  if(scan){
   org.json.JSONArray selected=o.optJSONArray("selected");StringBuilder detail=new StringBuilder();
   for(int i=0;i<selected.length();i++){
    org.json.JSONArray row=selected.optJSONArray(i);
    if(o.optBoolean("multi")){
     org.json.JSONArray values=row.optJSONArray(5);
     double sum=0;
     if(values!=null)for(int j=0;j<values.length();j++)sum+=Math.pow(10,values.optDouble(j)/10);
     String average=values!=null&&values.length()>0?plot.fmt(10*Math.log10(sum/values.length())):"—";
     block(box,(char)('A'+i)+"  ·  "+mhz(row.optInt(0))+" MHz / "+choices[row.optInt(1)],
       "Level "+plot.fmt(row.optDouble(2))+"   AVG "+average+"   PK "+plot.fmt(row.optDouble(4))+" dBFS"+
       (row.isNull(6)?"":"\nMark "+plot.fmt(row.optDouble(6))+" dBFS")+(row.optBoolean(7)?"   CLIP":""));
     continue;
    }
    org.json.JSONObject hit=row.optJSONObject(6);
    if(hit!=null)detail.append("Burst +").append(plot.fmt(hit.optDouble("rise"))).append(" dB  ·  ")
     .append(android.text.format.DateFormat.format("HH:mm:ss",hit.optLong("at"))).append("  ·  ")
     .append(hit.optString("gain")).append("  ×").append(hit.optInt("count")).append("\n");
    if(row.length()>3)detail.append(row.optString(3)).append("\n");
    detail.append(mhz(row.optInt(0))).append(" MHz  /  ").append(choices[row.optInt(1)]).append("   ").append(!row.isNull(2)?plot.fmt(row.optDouble(2))+" dBFS":"—").append(!row.isNull(4)?"  ·  Peak "+plot.fmt(row.optDouble(4)):"").append("\n");
   }
   if(!o.optBoolean("multi"))block(box,"Hunt selection  ·  "+HuntStats.SPEED[o.optInt("huntSpeed",1)],detail.toString().trim());
  }else{
   org.json.JSONArray a=o.optJSONArray("trend");
   if(a!=null&&a.length()>1){
    box.addView(new SavedTrend(this,a,mint(),ink,line),-1,dp(112));
    double lo=Double.MAX_VALUE,hi=-Double.MAX_VALUE;
    for(int i=0;i<a.length();i++){double val=a.optJSONArray(i).optDouble(1);lo=Math.min(lo,val);hi=Math.max(hi,val);}
    block(box,"Trend  ·  "+a.length()+" samples",plot.fmt(lo)+" to "+plot.fmt(hi)+" dBFS over "+plot.fmt(a.optJSONArray(0).optLong(0)/1000.0)+" s");
   }
  }
  box.addView(words("Resume starts a new measurement with the saved RF setup. Your current band library stays intact.",12,dim));
  gap(box,8);Button remove=btn("Remove from library",()->removeRecord(box,meta,o));box.addView(remove,-1,dp(38));
  if(o.optBoolean("multi")&&o.optJSONArray("selected").length()!=2){
   box.addView(words("Archived scan. Open Dual to choose two centers for a new session.",12,dim));
   showSheet(box,"Done",this::library);return;
  }
  Button resume=showSheet(box,o.optBoolean("multi")?"Resume Dual":scan?"Resume Hunt":"Resume Live",()->{
   if(o.optBoolean("multi")&&!multi.opt[0]){toast("Enable Dual in Settings");return;}
   if(device==null){toast("Connect HackRF before resuming");return;}
   resumePlan=false;stop();clearTop();plot.reset();freq=o.optInt("center");width=o.optInt("span");ampOn=o.optInt("ampOn");
   autoGain=o.optBoolean("smartGain");lna=o.optInt("lna");gain=o.optInt("gain");zoom=o.optInt("zoom");
   if(scan){
    ArrayList<Band> saved=new ArrayList<>();org.json.JSONArray selected=o.optJSONArray("selected");
    for(int i=0;i<selected.length();i++){
     org.json.JSONArray row=selected.optJSONArray(i);saved.add(new Band(row.optString(3,"Capture"),row.optInt(0),row.optInt(1),true));
    }
    freq=o.optInt("freq");width=o.optInt("width");
    if(o.optBoolean("multi"))beginMulti(new HuntPlan(saved),saved.size(),false,o.optInt("huntSpeed",0));
    else{speed=o.optInt("huntSpeed",1);startPlan(new HuntPlan(saved));}
   }else start();
  });
  Dialog previewDialog=(Dialog)resume.getTag();
  previewDialog.setOnCancelListener(d->library());
 }

 final PowerReadout meter=new PowerReadout("samsung".equalsIgnoreCase(Build.MANUFACTURER));
 volatile boolean saver;
 boolean rfOnly,pauseVib;
 boolean vibPaused(){return saver&&pauseVib;}
 boolean lean(){return saver&&rfOnly;}
 boolean fromSettings;
 HuntPlan plan;
 HuntStats huntStats;
 HuntScreen scanner;
 HuntBursts huntLog;
 boolean burstRank;
 void finishHunt(){
  if(!running||!huntMode||cycle!=null){stop();return;}
  if(scanner==null)showScanner();
  HuntScreen result=scanner;
  if(result!=null&&options.capture&&plot.valid)try{result.record=captureRecord(System.currentTimeMillis());}
  catch(Exception e){toast("Unable to hold capture");}
  scanner=null;
  stop();
  scanner=result;
  if(result!=null)result.review();
 }
 void huntSample(int i,int preset,long now,double db,boolean clip){
  if(huntLog.hits[i].sample(preset,now,db,clip,huntLog.trigger)&&burstRank){
   if(vibration&&!vibPaused()&&now-lastPulse>800){pulse(40,strength);lastPulse=now;}
   if(soundOn&&tone!=null&&now-lastBeep>800){try{field.audio(db);}catch(Exception ignored){}lastBeep=now;}
  }
 }
 boolean heldBurst(int i){return burstRank&&huntLog!=null&&i<huntLog.hits.length&&huntLog.hits[i].count>0;}
 boolean resumePlan,openScanner;
 volatile int speed=1;
 AtomicInteger receiverCenter;
 void showScanner(){
  if(scanner!=null||!running||!huntMode)return;
  scanner=new HuntScreen(this);scanner.show();
 }
 void closeScanner(){if(scanner!=null){scanner.dismiss();scanner=null;}}
 void follow(int i){
  int target=SCAN_KHZ[i],span=scanWidth[i];
  resumePlan=true;
  stop();
  if(full)expand();
  freq=target;width=span;clearTop();saveRF();plot.reset();controls();
  start();
 }

 int[] observed;
 void sampleBattery(){
  if(!battery&&!full&&(cycle==null||!multi.opt[6]))return;
  BatteryManager b=(BatteryManager)getSystemService(BATTERY_SERVICE);
  if(b==null)return;
  int ua=b.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW);
  int charge=b.getIntProperty(BatteryManager.BATTERY_PROPERTY_CHARGE_COUNTER);
  if(meter.sample(SystemClock.elapsedRealtime(),ua,charge)){
   if(power!=null)power.setText(batteryText+"\n"+(saver?"ECO · ":"")+meter.label());

  }
 }
 boolean lastMulti;
 String audit(){
  if(observed==null||observed.length==0)return "No Hunt data yet";
  StringBuilder s=new StringBuilder();int count=0;
  for(int i=0;i<observed.length;i++){
   if(observed[i]>0)count++;
   s.append("\n").append(mhz(SCAN_KHZ[i])).append(" MHz   ·   ").append(choices[scanWidth[i]]).append("   × ").append(observed[i]);
  }
  return (huntMode?"Hunt   ":count==0?"Selected   ":lastMulti?"Last Dual   ":"Last Hunt   ")+count+" / "+observed.length+" measured"+s;
 }
 void zoomControls(LinearLayout root){
  LinearLayout quick=row();
  Button snd=btn(soundOn?"Sound on":"Sound off",()->{
   soundOn=!soundOn;pref().edit().putBoolean("soundOn",soundOn).apply();layout();
  });
  snd.setTextColor(soundOn?mint():dim);put(quick,snd,1,36);
  Button vibe=btn(vibPaused()?"Vib paused":vibration?new String[]{"Vib · Light","Vib · Med","Vib · Strong"}[strength]:"Vib off",this::quickVibe);
  vibe.setTextColor(vibration?mint():dim);put(quick,vibe,1.08f,36);
  put(quick,btn("Lock",()->{screenLock=true;toast("Hold Unlock to resume touch controls");layout();}),.75f,36);
  quick.setPadding(0,dp(3),0,dp(2));root.addView(quick);
 }
 void quickVibe(){
  if(vibPaused()){
   confirm("Allow vibration in Battery saver and choose a level?",()->{
    pauseVib=false;pref().edit().putBoolean("pauseVib",false).apply();layout();quickVibe();
   });
   return;
  }
  if(motor==null||!motor.hasVibrator()){toast("No vibration motor available");return;}
  LinearLayout box=sheet("Vibration","Select a level to use it immediately");
  String[] names={"Off","Light","Medium","Strong"};
  for(int i=0;i<names.length;i++){
   int choice=i;
   Button b=btn(names[i],()->{
    vibration=choice>0;if(vibration)strength=choice-1;
    pref().edit().putBoolean("vib",vibration).putInt("strength",strength).apply();
    if(vibration)pulse(100,strength);else motor.cancel();
    closeSheet(box);layout();
   });
   if(i==(vibration?strength+1:0)){b.setBackground(shape(mint(),mint()));b.setTextColor(bg);}
   box.addView(b,-1,dp(44));gap(box,6);
  }
  showSheet(box,"More options",this::feedback);
 }


 Room pendingPlan;
 protected void onActivityResult(int id,int code,Intent data){
  super.onActivityResult(id,code,data);
  Room receiver=pendingPlan;if(id==55)pendingPlan=null;
  if(code!=RESULT_OK||data==null||data.getData()==null){shot=null;chosenData=null;return;}
  try{
   if(id==FileShelf.PICK){new FileShelf(this).picked(data.getData());return;}
   if(id==45||id==55){
    android.net.Uri uri=data.getData();
    BitmapFactory.Options opts=new BitmapFactory.Options();opts.inJustDecodeBounds=true;
    try(java.io.InputStream in=getContentResolver().openInputStream(uri)){BitmapFactory.decodeStream(in,null,opts);}
    if(opts.outWidth<1||opts.outHeight<1)throw new java.io.IOException();
    opts.inJustDecodeBounds=false;opts.inSampleSize=1;
    while(Math.max(opts.outWidth,opts.outHeight)/opts.inSampleSize>2600)opts.inSampleSize*=2;
    try(java.io.InputStream in=getContentResolver().openInputStream(uri)){
     Bitmap png=BitmapFactory.decodeStream(in,null,opts);
     if(png==null)throw new java.io.IOException();
     if(id==55){if(receiver!=null)receiver.importPlan(png);return;}
     Dialog old=new Dialog(this);old.requestWindowFeature(Window.FEATURE_NO_TITLE);
     LinearLayout content=column();content.setBackgroundColor(bg);content.setPadding(dp(12),dp(12),dp(12),dp(12));
     content.addView(text("PNG only · No saved RF settings",13,mint()));
     ImageView image=new ImageView(this);image.setImageBitmap(png);
     content.addView(image,new LinearLayout.LayoutParams(-1,0,1));
     content.addView(btn("Back to Library",()->{old.dismiss();library();}),-1,dp(44));
     old.setContentView(content);old.show();old.getWindow().setLayout(-1,-1);
    }
   }else if(id==43){
    try(java.io.InputStream in=getContentResolver().openInputStream(data.getData())){
     java.io.ByteArrayOutputStream bytes=new java.io.ByteArrayOutputStream();byte[] buf=new byte[4096];int n;
     while((n=in.read(buf))!=-1){if(bytes.size()+n>131072)throw new java.io.IOException();bytes.write(buf,0,n);}
     String json=bytes.toString("UTF-8");confirm("Import these settings and replace the current setup?",()->restore(json));
    }
   }else if(id==54){
    android.graphics.pdf.PdfDocument doc=new android.graphics.pdf.PdfDocument();
    try(java.io.OutputStream out=getContentResolver().openOutputStream(data.getData(),"wt")){
     android.graphics.pdf.PdfDocument.Page page=doc.startPage(new android.graphics.pdf.PdfDocument.PageInfo.Builder(shot.getWidth(),shot.getHeight(),1).create());
     page.getCanvas().drawBitmap(shot,0,0,null);doc.finishPage(page);doc.writeTo(out);
    }finally{doc.close();}
    toast("PDF saved");
   }else if(id==42||id==44||id==46||id==47){
    try(java.io.OutputStream out=getContentResolver().openOutputStream(data.getData(),"wt")){
     if(id==42||id==46||id==47)out.write(chosenData.getBytes("UTF-8"));else shot.compress(Bitmap.CompressFormat.PNG,100,out);
    }
    if(id!=47)event(id==46?"CSV exported":id==42?"Configuration exported":"Image exported");
    toast("Saved");FileShelf.remember(this,data);
   }
  }catch(Exception e){toast("Could not read or write the file");}
  finally{shot=null;chosenData=null;}
 }

 static class Band implements HuntPlan.Entry {
  public boolean enabled(){return on;}
  public int center(){return k;}
  public int span(){return w;}
  public String title(){return name;}
  String name;int k,w;boolean on;
  Band(String name,int k,int w,boolean on){
   this.name=name.trim();this.k=k;this.w=w;this.on=on;
   if(this.name.length()<1||this.name.length()>60||k<1000||k>6000000||w<0||w>9)throw new IllegalArgumentException();
  }
 }
 ArrayList<Band> bands;
 int[] SCAN_KHZ={},scanWidth={};
 int bandWidth=8;
 ArrayList<Band> defaults(){
  ArrayList<Band> list=new ArrayList<>();
  for(int i=1;i<presetFreqs.length;i++){
   boolean on=false;for(int k:DEFAULT_SCAN)if(k==presetFreqs[i])on=true;
   list.add(new Band(presetNames[i].split(" [(]")[0],presetFreqs[i],8,on));
  }
  return list;
 }
 String packBands(List<Band> list){
  org.json.JSONArray a=new org.json.JSONArray();
  for(Band b:list)a.put(new org.json.JSONArray().put(b.name).put(b.k).put(b.w).put(b.on));
  return a.toString();
 }
 ArrayList<Band> unpack(String s){
  try{
   org.json.JSONArray a=new org.json.JSONArray(s);
   if(a.length()>128)throw new Exception();
   HashSet<Integer> used=new HashSet<>();ArrayList<Band> list=new ArrayList<>();
   for(int i=0;i<a.length();i++){
    org.json.JSONArray x=a.getJSONArray(i);
    Band b=new Band(x.getString(0),x.getInt(1),x.getInt(2),x.getBoolean(3));
    if(!used.add(b.k))throw new Exception();
    list.add(b);
   }
   return list;
  }catch(Exception e){throw new IllegalArgumentException(e);}
 }
 void indexBands(){installPlan(selection());}
 void installPlan(HuntPlan next){
  resumePlan=false;burstRank=false;huntLog=null;huntStats=new HuntStats(next);
  plan=next;SCAN_KHZ=next.centers;scanWidth=next.spans;
  int n=SCAN_KHZ.length;observed=new int[n];bandPeak=new double[n];seen=new long[n];clearTop();
 }
 void bandManager(){
  ArrayList<Band> draft=unpack(packBands(bands));
  LinearLayout box=sheet("Band manager","Tap a name to edit • Switch on for Hunt");
  LinearLayout list=column(),tools=row();TextView count=words("",13,mint());
  ScrollView view=new ScrollView(this);view.addView(list);
  Runnable render=()->{
   list.removeAllViews();
   Runnable total=()->{int n=0;for(Band b:draft)if(b.on)n++;count.setText(n+" / "+draft.size()+" selected for Hunt");};
   for(Band b:draft){
    Switch toggle=option(list,b.name,mhz(b.k)+" MHz   /   "+choices[b.w],b.on);
    LinearLayout item=(LinearLayout)toggle.getParent();
    item.setOnClickListener(v->bandEditor(draft,b,()->((Runnable)list.getTag()).run()));
    toggle.setOnCheckedChangeListener((v,checked)->{b.on=checked;((Runnable)v.getTag()).run();total.run();});
   }
   total.run();
  };
  list.setTag(render);
  put(tools,btn("+ Add",()->bandEditor(draft,null,()->{render.run();view.post(()->view.fullScroll(View.FOCUS_DOWN));})),1,40);
  put(tools,btn("All",()->{for(Band b:draft)b.on=true;render.run();}),1,40);
  put(tools,btn("None",()->{for(Band b:draft)b.on=false;render.run();}),1,40);
  box.addView(tools);gap(box,9);box.addView(count);gap(box,7);
  box.addView(view,-1,Math.min(dp(338),(int)(getResources().getDisplayMetrics().heightPixels*.42)));
  gap(box,8);box.addView(btn("Restore default bands",()->confirm("Replace this list with the original bands?",()->{draft.clear();draft.addAll(defaults());render.run();})),-1,dp(40));
  render.run();
  showSheet(box,"Apply",()->{
   boolean again=running&&huntMode;boolean reopen=scanner!=null;if(again)stop();
   bands=draft;indexBands();pref().edit().putString("bands",packBands(bands)).apply();
   controls();if(again&&SCAN_KHZ.length>0){startHunt();if(!reopen)closeScanner();}
  });
 }
 EditText input(String hint,String value,int limit){
  EditText e=new EditText(this);e.setSingleLine();e.setSelectAllOnFocus(true);
  e.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(limit)});
  e.setTextColor(ink);e.setHintTextColor(dim);e.setHint(hint);e.setText(value);e.setTextSize(16);
  e.setPadding(dp(10),0,dp(10),0);e.setBackground(shape(panel,line));return e;
 }
 void bandEditor(ArrayList<Band> draft,Band original,Runnable render){
  if(original==null&&draft.size()>=128){toast("Maximum 128 bands");return;}
  LinearLayout box=sheet(original==null?"Add band":"Edit band","Use a unique center frequency");
  EditText name=input("Band name",original==null?"":original.name,60);
  EditText center=input("MHz",original==null?"":mhz(original.k),64);
  center.setInputType(8194);
  box.addView(name,-1,dp(46));gap(box,8);box.addView(center,-1,dp(46));gap(box,10);
  header(box,"SPAN","MHz");
  int[] w=chips(box,new String[]{"0.25","0.5","1","2","4","6","8","10","12","16*"},5,original==null?8:original.w);
  Switch hunt=option(box,"Use in Hunt","Include in the next scan",original==null||original.on);
  TextView err=words("",12,gold);box.addView(err);
  Button delete=btn("Delete band",()->{});if(original!=null)box.addView(delete,-1,dp(40));
  Button ok=showSheet(box,"Save",()->{
   Band b=new Band(name.getText().toString(),Tuning.parse(center.getText().toString()),w[0],hunt.isChecked());
   if(original==null)draft.add(b);else draft.set(draft.indexOf(original),b);render.run();
  });
  Dialog dlg=(Dialog)ok.getTag();
  delete.setOnClickListener(v->confirm("Delete this band from the list?",()->{draft.remove(original);dlg.dismiss();render.run();}));
  Runnable validate=()->{
   int k=Tuning.parse(center.getText().toString());
   String msg=k<0?"Enter 1–6000 MHz":name.getText().toString().trim().isEmpty()?"Enter a name":"";
   for(Band b:draft)if(b!=original&&b.k==k)msg="Frequency already in use";
   err.setText(msg);ok.setEnabled(msg.isEmpty());ok.setAlpha(ok.isEnabled()?1:.35f);
  };
  watch(name,validate);watch(center,validate);validate.run();
 }
 void watch(EditText e,Runnable run){
  e.addTextChangedListener(new android.text.TextWatcher(){
   public void beforeTextChanged(CharSequence s,int start,int count,int after){}
   public void onTextChanged(CharSequence s,int start,int before,int count){}
   public void afterTextChanged(android.text.Editable s){run.run();}
  });
 }

 UsbManager manager;UsbDevice device;String error;Thread worker;boolean pending,visible;long generation;
 String action;
 BroadcastReceiver permission=new BroadcastReceiver(){public void onReceive(Context c,Intent i){
   if(!pending)return;pending=false;refresh();if(device!=null&&manager.hasPermission(device)){if(visible)start();else retry=true;}else {huntMode=false;endMulti();error="USB permission denied";controls();}
 }};
 boolean retry;
 void maybeBeep(double db){
  boolean audio=cycle==null?soundOn:multi.opt[8],buzz=cycle==null?vibration:multi.opt[9];
  if((!audio&&!buzz)||!running)return;
  double base=autoGain?-69:-85+(ampOn*14+lna*8+gain*2)*0.5;
  double delta=plot.trace.marked()?db-plot.trace.reference+16:db-base;
  if(delta<=0)return;
  long interval=(long)Math.max(85,820*Math.exp(-delta/19));
  long now=SystemClock.elapsedRealtime();
  if(buzz&&!vibPaused()&&now-lastPulse>=Math.max(150,interval*(1.42-.42*sensitivity))){pulse(28,strength);lastPulse=now;}
  if(audio&&tone!=null&&now-lastBeep>=interval){
   lastBeep=now;
   try{field.audio(db);}catch(Exception ignored){}
  }
 }
 boolean autoGain;
 int gainChanges;
 double inputPeak;
 int rangeIndex(){return AutoGain.preset(ampOn,lna*8,gain*2);}
 String gainTitle(){int i=rangeIndex();return i<0?"Custom":AutoGain.NAMES[i];}
 String units(){return autoGain?"≈dBFS":"dBFS";}
 void applyPreset(int p){ampOn=AutoGain.amp(p);lna=AutoGain.LNA[p]/8;gain=AutoGain.VGA[p]/2;}
 void gainRow(LinearLayout row,Button[] keys){
  for(int i:new int[]{4,0,1,2,3}){
   Button b=keys[i]=btn(AutoGain.NAMES[i],()->setRange(i));
   b.setAutoSizeTextTypeUniformWithConfiguration(8,12,1,2);
   put(row,b,i==2?1.32f:i==1?1.12f:1,38);
  }
  paintGain(keys);
 }
 void paintGain(Button[] keys){
  int active=rangeIndex();
  for(int i=0;i<keys.length;i++){
   Button b=keys[i];if(b==null)continue;
   boolean selected=autoGain?i==4:i==active;
   boolean live=autoGain&&i==active;
   b.setEnabled(!pending);
   b.setTextColor(selected?bg:live?mint():ink);
   b.setBackground(shape(selected?mint():live?Skin.mix(panel,mint(),.16f):panel,selected||live?mint():line));
   b.setContentDescription(AutoGain.NAMES[i]+(selected?" selected":live?" active":""));
  }
 }
 void setRange(int r){
  boolean automatic=r==AutoGain.AUTO;
  if(autoGain==automatic&&(automatic||r==rangeIndex()))return;
  autoGain=automatic;
  if(!automatic)applyPreset(r);else if(rangeIndex()<0)applyPreset(AutoGain.STANDARD);
  clearTop();plot.reset();
  saveRF();
  if(running&&cycle!=null){
   MultiCycle old=cycle;int pace=speed;
   int focusSlot=multiScreen.focus;
   beginMulti(plan,old.count,old.strongest,pace);
   if(multiScreen!=null&&!old.strongest&&focusSlot>=0)multiScreen.zoom(focusSlot);
   return;
  }
  if(running){boolean wasHunt=huntMode;stop();huntMode=wasHunt;start();}
  else controls();
 }
 void selectTop(int idx,int held){
  int f=held>0?held:topFreqs[idx];
  if(f<=0)return;
  for(int i=0;i<SCAN_KHZ.length;i++)if(f==SCAN_KHZ[i]&&!heldBurst(i)&&SystemClock.elapsedRealtime()-seen[i]>=huntStats.expiry(speed)){updateTopList();controls();return;}
  for(int i=0;i<SCAN_KHZ.length;i++)if(SCAN_KHZ[i]==f){follow(i);return;}
 }
 void clearTop(){
  resetTime=SystemClock.elapsedRealtime();Arrays.fill(seen,0);Arrays.fill(bandPeak,-999);
  for(int i=0;i<3;i++){topFreqs[i]=0;topDbs[i]=-999;}
 }
 void updateTopList(){
  long now=SystemClock.elapsedRealtime();
  for(int i=0;i<seen.length;i++)if(now-seen[i]>=huntStats.expiry(speed))bandPeak[i]=-999;
  Integer[] order=new Integer[SCAN_KHZ.length];
  for(int i=0;i<SCAN_KHZ.length;i++)order[i]=i;
  Arrays.sort(order,(a,b)->heldBurst(a)||heldBurst(b)?huntLog.compare(a,b):Double.compare(bandPeak[b],bandPeak[a]));
  for(int i=0;i<3;i++){
   if(i>=order.length){topFreqs[i]=0;topDbs[i]=-999;continue;}
   int idx=order[i];
   if(heldBurst(idx)){topFreqs[i]=SCAN_KHZ[idx];topDbs[i]=huntLog.hits[idx].rise;}
   else if(bandPeak[idx]>-140){topFreqs[i]=SCAN_KHZ[idx];topDbs[i]=bandPeak[idx];}
   else{topFreqs[i]=0;topDbs[i]=-999;}
  }
 }
 void startHunt(){
  if(running&&huntMode){showScanner();return;}
  HuntPlan next=resumePlan?plan:selection();
  if(next.centers.length==0&&options.favorites){
   toast("No enabled favorites. Turn off Hunt favorites only to star bands.");options.show(this);return;
  }
  startPlan(next);
 }
 void startPlan(HuntPlan next){
  if(next.centers.length==0){toast("Select at least one band for Hunt");bandManager();return;}
  if(running||scanner!=null)stop();
  installPlan(next);
  bandWidth=scanWidth[0];
  manualFreq=freq;openScanner=true;
  clearTop();
  huntMode=true;
  start();
 }
 void start(){
  if(running||pending)return;resumeUSB=false;failedAt=-10000;error=null;refresh();if(device==null){openScanner=false;huntMode=false;endMulti();controls();toast("Connect HackRF One");return;}
  if(!manager.hasPermission(device)){
   pending=true;controls();
   manager.requestPermission(device,PendingIntent.getBroadcast(this,0,new Intent(action).setPackage(getPackageName()),PendingIntent.FLAG_IMMUTABLE));return;
  }
  burstRank=huntMode&&cycle==null&&options.sort&&pref().getInt("huntSort",3)==3;
  if(huntMode&&cycle==null)huntLog=new HuntBursts(plan.centers.length,Bursts.LIMIT[studio.get("burstLimit",3)]);
  if(huntMode){lastMulti=cycle!=null;Arrays.fill(observed,0);huntStats=new HuntStats(plan);clearTop();}
  final UsbDevice d=device;long id=++generation;running=true;brightness();frozen=false;started=SystemClock.elapsedRealtime();prepareSession();getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);usbRate=0;plot.reset();controls();
  event(cycle!=null?"Dual started · "+cycle.count+" slots · "+HuntStats.SPEED[speed]:huntMode?"Hunt started · "+plan.centers.length+" bands · "+HuntStats.SPEED[speed]:"Live started · "+mhz(freq)+" MHz / "+choices[width]);
  final Thread old=worker;
  final boolean doHunt=huntMode;final MultiCycle schedule=cycle;retryCycle=null;
  final HuntPlan sessionPlan=plan;final int[] centers=sessionPlan.centers, spans=sessionPlan.spans;
  gainChanges=0;inputPeak=Double.NaN;
  if(autoGain&&rangeIndex()<0)applyPreset(AutoGain.STANDARD);
  final AutoGain agc=autoGain?new AutoGain(rangeIndex()):null;
  final int mid=schedule!=null&&!schedule.strongest?Survey.center(centers[0],widths[spans[0]],centers[1],widths[spans[1]]):-1;
  final boolean parallel=field.parallel=mid>=0&&studio.get("pair",2)!=2;
  if(schedule!=null&&!parallel&&studio.get("pair",2)==1){toast("Parallel needs a fixed pair within 12 MHz including spans");stop();return;}
  final int size=field.fft=field.resolution();
  field.reset();
  final int startCenter=parallel?mid:doHunt?centers[0]:freq,span=widths[activeWidth()],ampFlag=ampOn,lnaDb=lna*8,vgaDb=gain*2;
  final Bursts detector=bursts=doHunt&&schedule==null?null:
    new Bursts(doHunt?centers:new int[]{startCenter},doHunt&&!parallel,autoGain,studio.get("burstLimit",3),studio.get("equalHop",1)==0);
  if(schedule!=null)detector.select(schedule.slots);
  final AtomicInteger desiredFreq=new AtomicInteger(startCenter);
  final AtomicInteger activeFreq=receiverCenter=new AtomicInteger(startCenter);
  worker=new Thread(()->{
   Spectrum fft=new Spectrum(size);
   if(parallel)fft.channels(mid,centers[0],centers[1],widths[spans[1]]);
   try{if(old!=null)old.join();if(Thread.currentThread().isInterrupted())return;HackRf.receive(manager,d,startCenter,ampFlag,lnaDb,vgaDb,desiredFreq,activeFreq,agc,new HackRf.Receiver(){
    int idx=0;
    long start=0,report=0,bytes=0;
    Spectrum.Frame window=new Spectrum.Frame();
    public void accept(byte[] data,int len){
     long now=SystemClock.elapsedRealtime();
     if(report==0)report=now;
     bytes+=len;
     if(now-report>=2000){
      double rate=bytes/1000.0/(now-report);
      android.util.Log.i("CellScope","RX MB/s="+rate+" hunt="+doHunt);
      runOnUiThread(()->{if(id==generation)usbRate=rate;});
      bytes=0;report=now;
     }
     if(doHunt&&!parallel&&activeFreq.get()!=centers[idx])throw new IllegalStateException("Receiver center mismatch");
     if(start==0)start=now;
     if(parallel&&fft.other==null)fft.other=new Spectrum.Frame();
     fft.add(window,data,len,doHunt?widths[spans[idx]]:span);
     int beforeProtection=agc==null?-1:agc.current();
     if(agc!=null && agc.protect(parallel?Math.max(window.db,fft.other.db):window.db,window.clip,now)){
      android.util.Log.i("CellScope",window.clip?"AUTO protection: clipping":"AUTO protection: low headroom");
      if(doHunt&&schedule==null){
       final int protectedBand=idx,previousGain=beforeProtection;
       final double level=window.db;final boolean overloaded=window.clip;
       final long begun=start;
       runOnUiThread(()->{
        if(id!=generation||begun<resetTime)return;
        huntSample(protectedBand,previousGain,now,level,overloaded);updateTopList();controls();
       });
      }
      // Restart a partial ranking pass. Never choose a winning pair across presets.
      if(doHunt && (schedule==null || schedule.scanning)){
       if(schedule!=null)schedule.pos=0;
       idx=0;
       desiredFreq.set(centers[0]);
      }
      fft.reset();fft.other=null;window=new Spectrum.Frame();start=0;
      return;
     }
     if(window.blocks==0||now-start<(doHunt?HuntStats.WINDOWS[speed]:field.period()))return;
     final Spectrum.Frame frame=window,second=fft.other;fft.other=null;
     final int band=idx;
     final int applied=agc==null?-1:agc.current();
     final double raw=parallel?Math.max(frame.db,second.db):frame.db;
     boolean repeat=false;
     if(detector!=null && (schedule==null?!frozen:!schedule.scanning)){
      detector.add(band,start,now,frame.db+(applied<0?0:AutoGain.offset(applied)),frame.clip,applied);
      if(parallel)detector.add(1,start,now,second.db+(applied<0?0:AutoGain.offset(applied)),second.clip,applied);
      else if(schedule!=null)repeat=detector.hold(band,now);
     }
     if(agc!=null){
      boolean complete=parallel||!doHunt || (schedule==null ? band==centers.length-1 :
         schedule.pos+1==(schedule.scanning?centers.length:schedule.count));
      agc.observe(raw,complete&&!repeat,now);
      AutoGain.compensate(frame,applied);if(parallel)AutoGain.compensate(second,applied);
      if(agc.current()!=applied)fft.reset();
     }
     final long stamp=start;
     window=new Spectrum.Frame();
     start=0;
     if(doHunt&&!parallel){
      if(!repeat)idx=schedule==null?sessionPlan.next(idx):schedule.next(frame.db,now);
      if(schedule!=null)detector.select(schedule.slots);
      fft.reset();
      desiredFreq.set(centers[idx]);
     }
     final int[] picked=schedule==null?null:schedule.slots;
     final boolean sweeping=schedule!=null&&schedule.scanning;
     runOnUiThread(()->{
      if(id!=generation||stamp<resetTime)return;
      inputPeak=raw;
      if(applied>=0 && applied!=rangeIndex()){
       applyPreset(applied);gainChanges++;
       if(doHunt){
        Arrays.fill(seen,0);Arrays.fill(bandPeak,-999);
        Arrays.fill(topFreqs,0);Arrays.fill(topDbs,-999);
        huntStats=new HuntStats(sessionPlan);
       }else if(!frozen){
        plot.gainBoundary();
       }else plot.pendingBoundary=true;
       controls();
       if(multiScreen!=null)paintGain(multiScreen.gainKeys);
      }
      if(doHunt){
       if(parallel){
        for(int i=0;i<2;i++){
         Spectrum.Frame value=i==0?frame:second;
         observed[i]++;freq=centers[i];bandWidth=spans[i];bandPeak[i]=value.db;
         huntStats.add(i,value.db);seen[i]=now;field.dual[i]=value.bins;
         if(multiScreen!=null)multiScreen.frame(picked,false,i,value.clip);
         checkAlert(value.db);
        }
        plot.update(frame.db>=second.db?frame:second);return;
       }
       if(schedule!=null&&picked!=null)for(int n=0;n<2;n++)if(picked[n]==band)field.dual[n]=frame.bins;
       observed[band]++;freq=centers[band];bandWidth=spans[band];
       bandPeak[band]=frame.db;huntStats.add(band,frame.db);
       seen[band]=now;
       if(schedule!=null){
        if(multiScreen!=null)multiScreen.frame(picked,sweeping,band,frame.clip);
        checkAlert(frame.db);plot.update(frame);return;
       }
       huntSample(band,applied,now,raw,frame.clip);
       if(band==centers.length-1)huntStats.rules.complete(bandPeak);
       updateTopList();
       plot.reset();
       controls();
      }
      checkAlert(frame.db);
      if(!frozen)plot.update(frame);
      updateMode();
     });
    }
   });}catch(Exception ex){runOnUiThread(()->{if(id==generation){event("USB reception error");errors++;lastError=ex.toString();error="USB error · Retry";failedAt=SystemClock.elapsedRealtime();failedHunt=doHunt;retryCycle=schedule;android.util.Log.w("CellScope",ex.toString());stop();}});}
  },"RF-USB");worker.start();
  if(cycle!=null){multiScreen=new MultiScreen(this);multiScreen.show();}else if(huntMode&&openScanner)showScanner();
  openScanner=false;
 }
 void stop(){field.labRunning=false;field.learn=null;if(field.speech!=null)field.speech.stop();if(running)event((cycle!=null?"Dual":huntMode?"Hunt":"Live")+" stopped · "+duration());polling.removeCallbacks(limitSession);alertUntil=0;endMulti();closeScanner();if(running)elapsed=SystemClock.elapsedRealtime()-started;frozen=false;getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);if(huntMode){plot.reset();freq=manualFreq;}generation++;running=false;brightness();huntMode=false;if(worker!=null)worker.interrupt();controls();}
 void updateMode(){
  if(burstButton!=null){
   int hits=bursts==null?0:bursts.total();
   String name=hits==0?"Bursts":"Bursts "+hits;
   if(!name.contentEquals(burstButton.getText()))burstButton.setText(name);
  }
  if(captureButton!=null)captureButton.setVisibility(huntMode&&!options.capture?View.GONE:View.VISIBLE);
  if(freezeBtn!=null)freezeBtn.setVisibility(huntMode?View.GONE:View.VISIBLE);
  if(freezeBtn!=null)freezeBtn.setText(frozen?"Resume":"Freeze");
  mode.setText(running&&options.alerts&&SystemClock.elapsedRealtime()<alertUntil?"ALERT":frozen?"FROZEN":!running?(pending?"USB":"STOPPED"):plot.valid&&plot.clipped?"CLIPPING":huntMode?"HUNT "+mhz(freq):plot.signal.strong?"STRONG":plot.valid?"RF LIVE":"STARTING");
 }
 void controls(){
  tune.setText((autoGain?"AUTO · "+gainTitle()+"  ":"Tune  ")+mhz(freq)+" MHz  /  "+choices[activeWidth()]+"  /  "+(ampOn!=0?"AMP+ ":"")+"LNA "+lna*8+" · VGA "+gain*2);tune.setTextColor(mint());tune.setEnabled(!pending);
  paintGain(rangeBtns);
  for(Rank rank:topBtns)rank.sync();
  if(deck!=null&&(lastHunt!=huntMode||lastResults!=(topFreqs[0]>0))){lastHunt=huntMode;lastResults=topFreqs[0]>0;rebuild();}
  run.setBackground(shape(mint(),mint()));run.setTextColor(bg);run.setText(running?"Stop":pending?"Allow USB":"Start");run.setEnabled(!pending);glyph(run,running?1:0,bg);
  String caption=huntMode?"Hunt active":resumePlan?"Resume Hunt":"Hunt";
  if(!caption.equals(huntBtn.getText().toString())){
   huntBtn.setText(caption);huntBtn.setTextSize(huntMode||resumePlan?9:11);
   huntBtn.setBackground(shape(huntMode?Skin.mix(panel,mint(),.12f):panel,huntMode?mint():line));
  }
  huntBtn.setEnabled(!pending);huntBtn.setTextColor(huntMode?mint():ink);
  updateMode();refresh();redraw();
 }
 int manualFreq=847000;
 int freq=847000,width=8,ampOn=0,lna=3,gain=10,zoom=0;
 int[] widths={250,500,1000,2000,4000,6000,8000,10000,12000,16000};
 String[] choices={"250 kHz","500 kHz","1 MHz","2 MHz","4 MHz","6 MHz","8 MHz","10 MHz","12 MHz","16 MHz*"};
 String[] presetNames={
  "Custom (Manual)",
  "FM Radio (100 MHz)",
  "4G 700 Uplink (718 MHz)",
  "4G 700 Downlink (773 MHz)",
  "4G 800 Downlink (806 MHz)",
  "4G 800 Uplink · Low (837 MHz)",
  "4G 800 Uplink · Mid (847 MHz)",
  "4G 800 Uplink · High (857 MHz)",
  "GSM 900 Uplink · Low (890 MHz)",
  "GSM 900 Uplink · High (905 MHz)",
  "4G 1800 Uplink · Low (1725 MHz)",
  "4G 1800 Uplink · Mid (1747 MHz)",
  "4G 1800 Uplink · High (1770 MHz)",
  "4G 1800 Downlink (1842 MHz)",
  "4G 2100 Uplink (1950 MHz)",
  "4G 2100 Downlink (2140 MHz)",
  "Wi-Fi 2.4 GHz (2437 MHz)",
  "4G 2600 Uplink (2535 MHz)",
  "4G 2600 Downlink (2655 MHz)",
  "5G 3500 MHz (3500 MHz)",
  "Wi-Fi 5 GHz (5180 MHz)"
 };
 int[] presetFreqs={
  0,100000,718000,773000,806000,837000,847000,857000,890000,905000,
  1725000,1747000,1770000,1842000,1950000,2140000,2437000,2535000,2655000,3500000,5180000
 };
 Button tune;
 String mhz(int k){return String.format(Locale.US,"%.3f",k/1000.0).replaceAll("0+$","").replaceAll("[.]$","");}
 String range(){int h=widths[activeWidth()]/2;return mhz(Math.max(0,freq-h))+" – "+mhz(freq+h)+" MHz";}
 void header(LinearLayout box,String title,String value){
  LinearLayout r=row();
  TextView t=words(title,12,dim);t.setTypeface(Skin.font(theme));
  r.addView(t,new LinearLayout.LayoutParams(0,-2,1));
  r.addView(text(value,12,mint()));box.addView(r);gap(box,5);
 }
 int[] chips(LinearLayout box,String[] labels,int columns,int initial){
  return chips(box,labels,columns,initial,null);
 }
 int[] chips(LinearLayout box,String[] labels,int columns,int initial,Button[] keys){
  int[] selected={initial};Button[] buttons=new Button[labels.length];
  Runnable paint=()->{
   for(int i=0;i<buttons.length;i++){
    boolean active=selected[0]==i;
    buttons[i].setTextColor(active?bg:ink);
    buttons[i].setBackground(shape(active?mint():panel,active?mint():line));
   }
  };
  LinearLayout rr=null;
  for(int i=0;i<labels.length;i++){
   if(i%columns==0){rr=row();box.addView(rr);gap(box,4);}
   int index=i;
   Button b=buttons[i]=btn(labels[i],()->{selected[0]=index;paint.run();});
   b.setAllCaps(false);b.setTextSize(12);put(rr,b,1,36);
  }
  if(keys!=null)System.arraycopy(buttons,0,keys,0,buttons.length);
  paint.run();return selected;
 }
 SeekBar gainSlider(LinearLayout box,String label,int max,int step,int value){
  LinearLayout rr=row();TextView n=text(value*step+" dB",13,mint());
  rr.addView(words(label,13,ink),dp(36),dp(42));
  SeekBar slider=new SeekBar(this);slider.setMax(max);slider.setProgress(value);
  slider.setContentDescription(label+" gain");
  slider.setThumbTintList(android.content.res.ColorStateList.valueOf(mint()));
  slider.setProgressTintList(android.content.res.ColorStateList.valueOf(mint()));
  slider.setProgressBackgroundTintList(android.content.res.ColorStateList.valueOf(line));
  slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
   public void onProgressChanged(SeekBar b,int x,boolean user){n.setText(x*step+" dB");}
   public void onStartTrackingTouch(SeekBar b){}
   public void onStopTrackingTouch(SeekBar b){}
  });
  put(rr,slider,1,42);rr.addView(n,dp(54),dp(42));box.addView(rr);return slider;
 }
 void presets(EditText field,Button[] spanKeys){
  LinearLayout box=sheet("Band presets","Choose a center frequency");
  Dialog list=new Dialog(this);list.requestWindowFeature(Window.FEATURE_NO_TITLE);
  for(Band band:bands){
   Button b=btn(band.name+" · "+mhz(band.k)+" MHz",()->{spanKeys[band.w].performClick();field.setText(mhz(band.k));field.selectAll();list.dismiss();});
   b.setAllCaps(false);b.setTextSize(14);box.addView(b,-1,dp(44));gap(box,5);
  }
  ScrollView scroll=new ScrollView(this);scroll.addView(box);list.setContentView(scroll);
  list.getWindow().setBackgroundDrawable(shape(bg,line));list.show();
  list.getWindow().setLayout(Math.min(dp(455),getResources().getDisplayMetrics().widthPixels-dp(40)),(int)(getResources().getDisplayMetrics().heightPixels*.72));
 }
 void edit(){
  LinearLayout box=sheet("Tune",autosave?"Auto-save on   /   1–6000 MHz":"Session only   /   1–6000 MHz");
  box.setFocusableInTouchMode(true);box.requestFocus();
  EditText field=new EditText(this);
  field.setSingleLine();field.setInputType(8194);field.setSelectAllOnFocus(true);
  field.setGravity(Gravity.CENTER);field.setPadding(0,0,0,0);field.setTextColor(mint());
  field.setTypeface(Typeface.MONOSPACE,Typeface.BOLD);field.setTextSize(21);
  field.setContentDescription("Center frequency in MHz");field.setText(mhz(huntMode?manualFreq:freq));
  field.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_DONE);
  Button[] spanKeys=new Button[10];Button preset=btn("",()->presets(field,spanKeys));preset.setAllCaps(false);preset.setTextSize(14);
  LinearLayout picker=row();put(picker,preset,3,42);put(picker,btn("Bands",()->{closeSheet(box);bandManager();}),1,42);box.addView(picker);gap(box,8);
  LinearLayout center=row();
  for(int step:new int[]{-1,1}){
   if(step==1){
    LinearLayout cell=column();
    cell.addView(field,dp(158),dp(45));cell.setGravity(Gravity.CENTER);
    center.addView(cell,dp(178),dp(49));
   }
   Button b=btn(step<0?"−":"+ ",()->{
    int k=Tuning.parse(field.getText().toString());
    if(k!=-1)field.setText(mhz(Math.max(1000,Math.min(6000000,k+step*1000))));
   });
   b.setTextSize(20);b.setContentDescription(step<0?"Minus 1 MHz":"Plus 1 MHz");
   center.addView(b,dp(43),dp(41));
  }
  box.addView(center);
  TextView hint=text("",12,dim);box.addView(hint,-1,dp(27));gap(box,7);
  header(box,"SPAN","MHz");
  int[] span=chips(box,new String[]{"0.25","0.5","1","2","4","6","8","10","12","16*"},5,width,spanKeys);
  box.addView(words("* 16 MHz extends beyond the 12 MHz filter.",11,dim));gap(box,12);
  Switch smart=option(box,"Auto gain","Turn off for manual LNA, VGA and preamp.",autoGain);
  Switch pre=option(box,"RF preamp","+14 dB",ampOn==1);
  SeekBar l=gainSlider(box,"LNA",5,8,lna);
  SeekBar g=gainSlider(box,"VGA",31,2,gain);
  Runnable enableGain=()->{boolean m=!smart.isChecked();pre.setEnabled(m);l.setEnabled(m);g.setEnabled(m);};
  smart.setOnCheckedChangeListener((v,b)->{((Runnable)smart.getTag()).run();enableGain.run();});
  enableGain.run();
  gap(box,8);header(box,"SPECTRUM SCALE","Graph + waterfall only");
  int[] scale=chips(box,new String[]{"0 dB","+10 dB","+20 dB","−10 dB"},4,zoom);
  Button ok=showSheet(box,"Apply",()->{
   int k=Tuning.parse(field.getText().toString());if(k==-1)return;
   int amp=pre.isChecked()?1:0;
   boolean changed=huntMode||freq!=k||width!=span[0]||autoGain!=smart.isChecked()||(!smart.isChecked()&&(ampOn!=amp||lna!=l.getProgress()||gain!=g.getProgress()));
   boolean resume=running;
   if(changed){stop();clearTop();}
   freq=k;width=span[0];autoGain=smart.isChecked();
   if(!autoGain){ampOn=amp;lna=l.getProgress();gain=g.getProgress();}else if(rangeIndex()<0)applyPreset(2);
   zoom=scale[0];saveRF();
   if(changed)plot.reset();else plot.repaintWaterfall();
   controls();if(changed&&resume)start();
  });
  Runnable validate=()->{
   int k=Tuning.parse(field.getText().toString());
   String name="Custom frequency";
   for(Band band:bands)if(k==band.k)name=band.name;
   preset.setText(name+"   ▾");
   boolean valid=k!=-1;int color=valid?mint():0xffff786c;
   field.setBackground(shape(panel,color));field.setTextColor(color);
   hint.setTextColor(valid?dim:color);
   hint.setText(valid?"MHz    /    ±1 MHz steps":"Use 1–6000 MHz, up to 3 decimals");
   ok.setEnabled(valid);ok.setAlpha(valid?1f:.32f);
  };
  field.addTextChangedListener(new android.text.TextWatcher(){
   public void beforeTextChanged(CharSequence s,int start,int count,int after){}
   public void onTextChanged(CharSequence s,int start,int before,int count){}
   public void afterTextChanged(android.text.Editable s){validate.run();}
  });
  validate.run();
 }


 boolean autosave,vibration,battery,full;
 TextView power;
 Vibrator motor;
 long lastPulse;
 String batteryText="";
 final BroadcastReceiver batteryReceiver=new BroadcastReceiver(){
  public void onReceive(Context c,Intent i){
   int level=i.getIntExtra(BatteryManager.EXTRA_LEVEL,-1);
   int scale=i.getIntExtra(BatteryManager.EXTRA_SCALE,100);
   int temp=i.getIntExtra(BatteryManager.EXTRA_TEMPERATURE,Integer.MIN_VALUE);
   field.hot=temp>=400||(level>=0&&scale>0&&level*100<=scale*20);
   batteryText="Phone · "+(level>=0&&scale>0?Math.round(level*100f/scale)+"%":"—")+
     (temp==Integer.MIN_VALUE?"":String.format(Locale.US,"  %.1f°C",temp/10f));
   if(power!=null)power.setText(batteryText+"\n"+(saver?"ECO · ":"")+meter.label());
  }
 };
 void saveRF(){
  if(autosave)getPreferences(0).edit().putBoolean("smartGain",autoGain).putInt("freq",huntMode?manualFreq:freq).putInt("width",width)
    .putInt("ampOn",ampOn).putInt("lna",lna).putInt("gain",gain).putInt("zoom",zoom).apply();
 }
 void immersive(){
  getWindow().getDecorView().setSystemUiVisibility(full?(View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY|View.SYSTEM_UI_FLAG_HIDE_NAVIGATION|
    View.SYSTEM_UI_FLAG_FULLSCREEN|View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN|View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION|
    View.SYSTEM_UI_FLAG_LAYOUT_STABLE):View.SYSTEM_UI_FLAG_VISIBLE);
 }
 public void onWindowFocusChanged(boolean hasFocus){
  super.onWindowFocusChanged(hasFocus);
  if(hasFocus){immersive();palette();checkReconnect();}
 }
 void palette(){
  bg=Skin.bases[theme];panel=Skin.panels[theme];line=Skin.edges[theme];
  ink=Color.luminance(bg)>.4f?0xff0b2034:0xffeffaff;dim=Skin.mix(ink,line,.37f);gold=theme==9?0xff944100:theme==2?0xffffdd80:0xffffbc66;
  getWindow().setStatusBarColor(bg);getWindow().setNavigationBarColor(bg);
  int flags=View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
  View decor=getWindow().getDecorView();
  decor.setSystemUiVisibility(theme==9?decor.getSystemUiVisibility()|flags:decor.getSystemUiVisibility()&~flags);
 }
 LinearLayout column(){
  LinearLayout v=new LinearLayout(this);v.setOrientation(1);return v;
 }
 TextView words(String value,int size,int color){
  TextView v=text(value,size,color);v.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
  v.setLineSpacing(dp(2),1);return v;
 }
 void gap(LinearLayout box,int n){box.addView(new View(this),-1,dp(n));}
 LinearLayout sheet(String title,String hint){
  LinearLayout box=column();box.setPadding(dp(17),dp(18),dp(17),dp(12));
  box.setTag(title);
  LinearLayout head=row();
  head.addView(new Skin.Avatar(this,theme),dp(46),dp(46));
  LinearLayout labels=column();labels.setPadding(dp(12),0,0,0);
  TextView t=words(title,22,ink);t.setTypeface(Skin.font(theme));
  labels.addView(t);labels.addView(words(hint,12,mint()));
  head.addView(labels,new LinearLayout.LayoutParams(0,-2,1));box.addView(head);
  gap(box,16);return box;
 }
 Button showSheet(LinearLayout box,String action,Runnable accept){
  Object section=box.getTag();
  Dialog dlg=new Dialog(this);dlg.requestWindowFeature(Window.FEATURE_NO_TITLE);
  LinearLayout outer=column();ScrollView scroll=new ScrollView(this);scroll.addView(box);
  outer.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
  LinearLayout foot=row();foot.setPadding(dp(13),dp(8),dp(13),dp(14));
  put(foot,btn(action.equals("GitHub ↗")||action.equals("Reset settings")?"Close":"Cancel",dlg::dismiss),1,46);
  boolean back=fromSettings&&(action.equals("Apply")||action.equals("Save profile"));
  Button ok=btn(action,()->{dlg.dismiss();accept.run();if(action.equals("Apply"))event(section+" · Apply");if(back&&!isFinishing()&&!isDestroyed())settings();});ok.setBackground(shape(mint(),mint()));ok.setTextColor(bg);
  if(action.equals("Done"))foot.removeAllViews();
  put(foot,ok,1.3f,46);outer.addView(foot);
  dlg.setContentView(outer);dlg.getWindow().setBackgroundDrawable(shape(bg,line));
  dlg.show();
  int size=View.MeasureSpec.makeMeasureSpec(Math.min(dp(480),getResources().getDisplayMetrics().widthPixels-dp(26)),View.MeasureSpec.EXACTLY);
  box.measure(size,View.MeasureSpec.UNSPECIFIED);
  dlg.getWindow().setLayout(View.MeasureSpec.getSize(size),Math.min(box.getMeasuredHeight()+dp(74),(int)(getResources().getDisplayMetrics().heightPixels*.86)));
  box.setTag(dlg);ok.setTag(dlg);return ok;
 }
 LinearLayout block(LinearLayout box,String title,String desc){
  LinearLayout item=row();item.setPadding(dp(13),dp(11),dp(12),dp(11));
  item.setBackground(shape(panel,line));
  LinearLayout descs=column();
  TextView t=words(title,15,ink);t.setTypeface(Skin.font(theme));descs.addView(t);
  descs.addView(words(desc,12,dim));
  item.addView(descs,new LinearLayout.LayoutParams(0,-2,1));box.addView(item);gap(box,6);return item;
 }
 Switch option(LinearLayout box,String label,String hint,boolean initial){
  LinearLayout item=block(box,label,hint);
  Switch sw=new Switch(this);sw.setChecked(initial);sw.setContentDescription(label);
  Runnable tint=()->{sw.setThumbTintList(android.content.res.ColorStateList.valueOf(sw.isChecked()?mint():dim));
   sw.setTrackTintList(android.content.res.ColorStateList.valueOf(sw.isChecked()?Skin.mix(panel,mint(),.4f):line));};
  sw.setTag(tint);sw.setOnCheckedChangeListener((a,b)->tint.run());tint.run();
  item.addView(sw);item.setOnClickListener(v->sw.toggle());return sw;
 }
 void themes(){studio.themes();}
 Studio studio;
 Bursts bursts;
 Button burstButton;
 Field field;
 @Override public void onConfigurationChanged(android.content.res.Configuration cfg){
  super.onConfigurationChanged(cfg);
  if(studio!=null && main!=null)main.post(()->{if(!isFinishing())layout();});
 }
 void info(){
  LinearLayout box=sheet("CellScope "+updates.version(),"HackRF One  ·  Field guide");
  block(box,"CellScope  ·  Receive only","Explore RF activity with HackRF One. Hunt finds active bands. Live and Precision Finder help compare signal levels as you move. No device identification or distance estimate.");
  studio.guideSearch(box);LinearLayout nav=column();box.addView(nav);gap(box,8);
  LinearLayout[] lines={row(),row()};nav.addView(lines[0]);gap(nav,5);nav.addView(lines[1]);
  ScrollView scroll=new ScrollView(this);LinearLayout content=column();scroll.addView(content);
  box.addView(scroll,-1,Math.min(dp(308),(int)(getResources().getDisplayMetrics().heightPixels*.35)));
  Button[] tabs=new Button[Guide.tabs.length];
  java.util.function.IntConsumer open=index->{
   for(int i=0;i<tabs.length;i++){
    tabs[i].setTextColor(i==index?bg:ink);
    tabs[i].setBackground(shape(i==index?mint():panel,i==index?mint():line));
   }
   content.removeAllViews();
   int n=0;
   for(String[] page:Guide.pages[index]){
    LinearLayout item=block(content,page[0],page[1]);
    LinearLayout labels=(LinearLayout)item.getChildAt(0);
    TextView title=(TextView)labels.getChildAt(0);title.setTextColor(mint());
    title.setText(String.format(Locale.US,"%02d   %s",++n,page[0]));
    TextView body=(TextView)labels.getChildAt(1);body.setTextSize(13);body.setTextColor(ink);
    body.setPadding(0,dp(4),0,0);
   }
   scroll.scrollTo(0,0);
  };
  for(int i=0;i<tabs.length;i++){int index=i;tabs[i]=btn(Guide.tabs[i],()->open.accept(index));tabs[i].setAllCaps(false);tabs[i].setTextSize(13);put(lines[i/4],tabs[i],1,38);}
  open.accept(0);gap(box,5);
  box.addView(btn("Software update   ·   v"+updates.version(),()->{closeSheet(box);updates.open(false);}),-1,dp(42));
  gap(box,5);
  LinearLayout credit=row();
  credit.setBackground(shape(panel,line));credit.setPadding(dp(5),dp(4),dp(8),dp(4));
  ImageView author=new ImageView(this);
  author.setImageResource(getResources().getIdentifier("viruskrew","drawable",getPackageName()));
  author.setContentDescription("AcidCooKie logo");
  credit.addView(author,dp(74),dp(74));
  LinearLayout by=column();by.setPadding(dp(13),0,0,0);
  TextView name=words("Coded by AcidCooKie",15,ink);name.setTypeface(Skin.font(theme));
  by.addView(name);by.addView(words("github.com/viruskrew",13,mint()));
  credit.addView(by,new LinearLayout.LayoutParams(0,-2,1));
  box.addView(credit,-1,dp(82));


  showSheet(box,"GitHub ↗",()->{
   try{startActivity(new Intent(Intent.ACTION_VIEW,android.net.Uri.parse("https://github.com/viruskrew")));}
   catch(ActivityNotFoundException ex){Toast.makeText(this,"No browser available",Toast.LENGTH_SHORT).show();}
  });
 }

 void resetReadings(){
  if(huntLog!=null)huntLog=new HuntBursts(plan.centers.length,huntLog.trigger);
  field.reset();frozen=false;Arrays.fill(observed,0);huntStats=new HuntStats(plan);clearTop();
  if(bursts!=null)bursts.clear(resetTime);
  plot.reset();controls();
  event(huntMode?"Hunt results cleared":"Readings reset");
 }
 void mark(){
  if(!running||huntMode||!plot.valid||frozen){
   Toast.makeText(this,"Tap Start before marking a level",Toast.LENGTH_SHORT).show();
   return;
  }
  event("Reference marked");plot.trace.mark();redraw();Toast.makeText(this,"Level marked · Hold Mark to clear",Toast.LENGTH_SHORT).show();
 }

 public void onCreate(Bundle b){
  super.onCreate(b);action=getPackageName()+".USB";AppLog.migrate(this);event("CellScope opened");
  SharedPreferences prefs=getPreferences(0);freq=prefs.getInt("freq",847000);ampOn=prefs.getInt("ampOn",0);lna=Math.min(5,Math.max(0,prefs.getInt("lna",3)));gain=Math.min(31,Math.max(0,prefs.getInt("gain",10)));width=Math.min(widths.length-1,Math.max(0,prefs.getInt("width",8)));zoom=Math.max(0,Math.min(3,prefs.getInt("zoom",0)));
  soundOn=prefs.getBoolean("soundOn",false);
  multi=new MultiSetup(prefs.getString("multi34","{}"));
  options=new Options33(prefs.getString("options33","{}"));
  speed=Math.min(2,Math.max(0,prefs.getInt("huntSpeed",1)));
  studio=new Studio(this);field=new Field(this);theme=Math.min(10,Math.max(0,prefs.getInt("theme",0)));
  autosave=prefs.getBoolean("auto",true);battery=prefs.getBoolean("battery",false);
  full=prefs.getBoolean("full",false);vibration=prefs.getBoolean("vib",false);
  motor=(Vibrator)getSystemService(VIBRATOR_SERVICE);
  registerReceiver(batteryReceiver,new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
  try{tone=new ToneGenerator(AudioManager.STREAM_MUSIC,85);}catch(Exception ignored){}
  saver=prefs.getBoolean("saver",false);rfOnly=prefs.getBoolean("rfOnly",false);pauseVib=prefs.getBoolean("pauseVib",false);night=prefs.getBoolean("night",false);timer=prefs.getBoolean("timer",false);peakHold=prefs.getBoolean("peak",true);
  field.applyRate();
  locked=prefs.getBoolean("locked",false);reconnect=prefs.getBoolean("reconnect",true);
  autoGain=prefs.getBoolean("smartGain",false);
  int startup=prefs.getInt("startupGain",0);
  if(startup==1)autoGain=true;
  else if(startup>=2&&startup<=5){autoGain=false;applyPreset(startup-2);}
  if(autoGain&&rangeIndex()<0)applyPreset(AutoGain.STANDARD);
  strength=prefs.getInt("strength",1);sensitivity=prefs.getInt("sensitivity",1);
  normal=Dashboard.parse(prefs.getString("normal",new Dashboard(false).toString()));
  focus=Dashboard.parse(prefs.getString("focus",new Dashboard(true).toString()));
  bands=unpack(prefs.getString("bands",packBands(defaults())));indexBands();
  manager=(UsbManager)getSystemService(USB_SERVICE);
  if(Build.VERSION.SDK_INT>=33)registerReceiver(permission,new IntentFilter(action),RECEIVER_NOT_EXPORTED);
  else registerReceiver(permission,new IntentFilter(action));
  IntentFilter connections=new IntentFilter(UsbManager.ACTION_USB_DEVICE_ATTACHED);
  connections.addAction(UsbManager.ACTION_USB_DEVICE_DETACHED);
  if(Build.VERSION.SDK_INT>=33)registerReceiver(cable,connections,RECEIVER_NOT_EXPORTED);else registerReceiver(cable,connections);
  updates=new Updates(this);
  layout();
  updates.start();
 }
 boolean lastHunt,lastResults; LinearLayout ranks;
 class Rank extends View {
  final int index;
  final Paint pen=new Paint(Paint.ANTI_ALIAS_FLAG);
  int held;
  Rank(int i){
   super(Scope.this);index=i;setOnClickListener(v->{selectTop(index,held);held=0;});
   setOnTouchListener((v,e)->{if(e.getAction()==MotionEvent.ACTION_DOWN)held=topFreqs[index];if(e.getAction()==MotionEvent.ACTION_CANCEL)held=0;return false;});
  }
  void sync(){
   int f=topFreqs[index];setEnabled(f>0&&!pending);
   setContentDescription("Rank "+(index+1)+(f==0?", empty":", "+mhz(f)+" MHz, "+Math.round(topDbs[index])+" dBFS"));
   setBackground(shape(panel,f>0&&freq==f&&!huntMode?mint():line));invalidate();
  }
  void word(Canvas c,String s,float x,float y,int color,float size,boolean right){
   pen.setTextSize(size);pen.setColor(color);pen.setTypeface(Skin.font(theme));
   pen.setTextAlign(right?Paint.Align.RIGHT:Paint.Align.LEFT);c.drawText(s,x,y,pen);
  }
  protected void onDraw(Canvas c){
   c.scale(getWidth()/112f,getHeight()/65f);
   int f=topFreqs[index];int accent=index==0?mint():index==1?Skin.second[theme]:gold;
   pen.setColor(Skin.mix(panel,accent,.16f));float rad=theme==1?9:3;
   c.drawRoundRect(8,6,31,24,rad,rad,pen);
   word(c,"0"+(index+1),13,19,accent,11,false);
   word(c,f>0?mhz(f)+" MHz":"— MHz",104,20,f>0?ink:dim,13,true);
   word(c,f>0?String.format(Locale.US,"%.1f",topDbs[index]):huntMode?"Scanning":"Waiting",9,43,f>0?ink:dim,f>0?17:12,false);
   boolean hit=false;for(int i=0;i<SCAN_KHZ.length;i++)if(f==SCAN_KHZ[i]&&heldBurst(i))hit=true;
   if(f>0)word(c,hit?"rise dB":units(),103,42,dim,10,true);
   int n=theme==2?12:19;
   for(int j=0;j<n;j++){
    pen.setColor(f>0&&j<(100+topDbs[index])*n/100?accent:line);
    float dx=96f/n;
    c.drawRoundRect(8+j*dx,51,8+(j+1)*dx-1,56,rad/3,rad/3,pen);
   }
  }
 }
 void glyph(Button button,int kind,int color){
  if(button.getTag()!=null&&button.getTag().equals(kind))return;
  button.setTag(kind);button.setAllCaps(theme!=1);button.setTextSize(11);
  button.setGravity(Gravity.CENTER);button.setPadding(0,dp(5),0,dp(4));
  button.setCompoundDrawablePadding(dp(1));
  button.setCompoundDrawables(null,new CommandIcon(theme,kind,color,dp(25)),null,null);
 }
 void expand(){
  full=!full;getPreferences(0).edit().putBoolean("full",full).apply();
  layout();
 }
 void layout(){
  immersive();palette();brightness();
  LinearLayout root=main=column();root.setBackgroundColor(bg);
  root.setPadding(dp(4),dp(full?16:4),dp(4),dp(7));
  LinearLayout head=row();ImageView logo=new ImageView(this);logo.setImageDrawable(getApplicationInfo().loadIcon(getPackageManager()));logo.setContentDescription("CellScope guide");logo.setOnClickListener(v->info());head.addView(logo,dp(36),dp(36));
  TextView title=text(theme==1?"CellScope":"CELLSCOPE",theme==0?16:17,mint());title.setMaxLines(1);title.setAutoSizeTextTypeUniformWithConfiguration(9,16,1,2);title.setTypeface(Skin.font(theme));
  put(head,title,2.05f,44);
  put(head,btn("Theme",this::themes),1.28f,38);
  put(head,btn("Settings",this::settings),1.6f,38);
  Button tools=btn("Tools",field::tools);tools.setBackground(shape(Skin.mix(panel,mint(),.10f),mint()));tools.setTextColor(mint());put(head,tools,1.25f,38);root.addView(head);
  LinearLayout bar=row();status=text("",battery||full?10:12,dim);status.setGravity(19);status.setOnClickListener(v->diagnostics());put(bar,status,2,31);
  power=text(batteryText,11,ink);power.setMaxLines(2);power.setOnClickListener(v->batteryOptions());
  if(battery||full){put(bar,power,2.45f,39);power.setText(batteryText+"\n"+(saver?"ECO · ":"")+meter.label());}
  mode=text("",11,gold);mode.setBackground(shape(panel,line));put(bar,mode,1.3f,24);root.addView(bar);
  tune=btn("",this::edit);tune.setAutoSizeTextTypeUniformWithConfiguration(9,12,1,2);
  if(!full)root.addView(tune,-1,dp(37));
  LinearLayout rr=row();rr.setPadding(0,dp(4),0,dp(1));
  gainRow(rr,rangeBtns);
  root.addView(rr);if(full)zoomControls(root);
  if(!full){
   LinearLayout shortcuts=row();shortcuts.setPadding(0,dp(3),0,dp(2));
   for(int i=0;i<4;i++){
    int k=i;Button b=btn(new String[]{"Finder","Spectrum +","Baseline","Bursts"}[i],()->{
     if(k==0)field.finder();else if(k==1)field.expand(2);else if(k==2)field.baseline();else field.burstView();
    });
    if(i==3){burstButton=b;b.setMaxLines(1);}
    b.setAllCaps(false);b.setTextColor(i==0?mint():Skin.second[theme]);
    b.setBackground(shape(Skin.mix(panel,mint(),.045f),line));put(shortcuts,b,1,34);
   }
   if(getResources().getConfiguration().screenHeightDp>=580)root.addView(shortcuts);
  }
  if(plot==null)plot=new Plot();
  else if(plot.getParent()!=null)((ViewGroup)plot.getParent()).removeView(plot);
  plot.syncWaterfall();plot.repaintWaterfall();plot.mono=theme==0?Typeface.MONOSPACE:Skin.font(theme);

  ranks=row();ranks.setPadding(0,dp(2),0,dp(6));
  for(int i=0;i<3;i++){topBtns[i]=new Rank(i);put(ranks,topBtns[i],1,65);}
  attachDeck(root);
  LinearLayout foot=row();run=btn("",()->{if(running)finishHunt();else{huntMode=false;start();}});
  huntBtn=btn("Hunt",this::startHunt);
  put(foot,run,1.08f,56);Button markBtn=btn("Mark",this::mark);
  markBtn.setContentDescription("Mark level. Hold to clear.");
  markBtn.setOnLongClickListener(v->{
   boolean marked=plot.trace.marked();plot.trace.unmark();redraw();
   Toast.makeText(this,marked?"Mark cleared":"Tap Mark during Live to set a level",Toast.LENGTH_SHORT).show();return true;
  });
  glyph(markBtn,2,mint());glyph(huntBtn,3,mint());
  put(foot,huntBtn,1,56);
  if(multi.opt[0]){
   Button track=btn("Dual",()->multi.open(this,huntMode));glyph(track,7,mint());put(foot,track,1,56);
  }
  put(foot,markBtn,1,56);
  Button reset=btn("Reset",this::resetReadings);
  Button expandBtn=btn(full?"Exit":"Zoom",this::expand);
  glyph(reset,4,Skin.second[theme]);glyph(expandBtn,full?6:5,Skin.second[theme]);
  expandBtn.setContentDescription(full?"Exit Zoom":"Zoom");
  put(foot,reset,1,56);put(foot,expandBtn,1,56);
  studio.sort(foot);root.addView(foot);setContentView(root);controls();screenGuard();
 }
 final Handler polling=new Handler(Looper.getMainLooper());
 public void onResume(){super.onResume();visible=true;updates.resume();refresh();polling.removeCallbacks(plot);polling.post(plot);if(retry){retry=false;start();}}


 public void onPause(){visible=false;polling.removeCallbacks(plot);if(!pending){refresh();stop();}super.onPause();}
 public void onDestroy(){field.close();polling.removeCallbacksAndMessages(null);unregisterReceiver(cable);unregisterReceiver(permission);unregisterReceiver(batteryReceiver);if(tone!=null){try{tone.release();}catch(Exception ignored){}}super.onDestroy();}
 class Plot extends View implements Runnable{
  Paint p=new Paint(3);Bitmap map=Bitmap.createBitmap(192,96,Bitmap.Config.ARGB_8888);float[] bins=new float[192];int[] pixels=new int[192*96];float level;double peak,db,avg;boolean valid,clipped;
  Plot(){super(Scope.this);reset();setContentDescription("RF level, spectrum and waterfall");}
  final SignalState signal=new SignalState();
  boolean pendingBoundary;
  void gainBoundary(){
   // Keep the estimated reference, but never turn an AGC step into a motion arrow.
   double saved=trace.reference;
   trace.clear();trace.reference=saved;
   signal.clear();pendingBoundary=false;
  }
  void reset(){if(!huntMode&&field!=null)field.reset();pendingBoundary=false;signal.clear();trace.clear();rows=0;if(waterActive){Arrays.fill(pixels,panel);map.eraseColor(panel);}peak=-150;avg=-140;level=0;valid=false;Arrays.fill(bins,-140);redraw();}
  float display(float v){return Spectrum.display(v,zoom);}
  final float[][] history=new float[96][192];
  int rows=0;
  boolean waterActive;
  void syncWaterfall(){
   boolean enabled=board().waterfallActive(saver,huntMode);
   if(enabled==waterActive)return;
   waterActive=enabled;rows=0;
   if(enabled){Arrays.fill(pixels,panel);map.eraseColor(panel);}
  }
  void colorRow(int row){
   for(int i=0;i<192;i++){
    float v=display(history[row][i]);
    pixels[row*192+i]=v<.55f?Skin.mix(panel,Skin.second[theme],v/.55f):Skin.mix(Skin.second[theme],mint(),(v-.55f)/.45f);
   }
  }
  void repaintWaterfall(){
   if(!waterActive)return;
   Arrays.fill(pixels,panel);
   for(int i=0;i<rows;i++)colorRow(i);
   map.setPixels(pixels,0,192,0,0,192,96);redraw();
  }
  void update(Spectrum.Frame f){
   if(pendingBoundary)gainBoundary();
   double raw=f.db;
       valid=true;clipped=f.clip;db=raw;avg=f.average();peak=Math.max(peak,raw);
    level=(float)Math.min(1,Math.max(0,1+db/100));bins=f.bins;
    if(!huntMode){long now=SystemClock.elapsedRealtime();trace.add(now,db);signal.update(trace.smooth,clipped,now);field.frame(f);}
    if(!(huntMode&&cycle==null&&burstRank)&&(huntMode||field.live.anchor<0||field.live.found))maybeBeep(huntMode?db:field.live.anchor>=0?field.live.level:trace.smooth);
    if(!waterActive){redraw();return;}
    float[] next=history[95];
    System.arraycopy(history,0,history,1,95);
    history[0]=next;System.arraycopy(bins,0,next,0,192);
    rows=Math.min(rows+1,96);
    System.arraycopy(pixels,0,pixels,192,192*95);
    colorRow(0);
    map.setPixels(pixels,0,192,0,0,192,96);redraw();
  }
  public void run(){sampleBattery();if(!huntMode&&topFreqs[0]!=0){updateTopList();controls();}else refresh();polling.postDelayed(this,900);}
  float textRatio=1;
  void label(Canvas c,String s,float x,float y,float size,int col,Paint.Align align,Typeface face){p.setStyle(Paint.Style.FILL);p.setTypeface(face);p.setColor(col);p.setTextAlign(align);p.setTextSize(size);c.save();c.scale(1,textRatio,x,y);c.drawText(s,x,y,p);c.restore();}
  void center(Canvas c,String s,float y,float size,int col){label(c,s,180,y,size,col,Paint.Align.CENTER,Typeface.MONOSPACE);}
  void segment(Canvas c,float x,float y,float u,float v,int color,float width){p.setColor(color);p.setStrokeWidth(width);c.drawLine(x,y,u,v,p);}
  final Trace trace=new Trace();
  Typeface mono=Typeface.MONOSPACE;
  final Path path=new Path();
  void panelBox(Canvas c,float a,float b){
   p.setStyle(Paint.Style.FILL);p.setColor(panel);
   c.drawRoundRect(3,a,357,b,Skin.radius(theme),Skin.radius(theme),p);
   p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1);p.setColor(line);
   c.drawRoundRect(3,a,357,b,Skin.radius(theme),Skin.radius(theme),p);
   segment(c,15,a,45,a,mint(),2);
  }
  void left(Canvas c,String s,float x,float y,float size,int color){
   label(c,s,x,y,size,color,Paint.Align.LEFT,mono);
  }
  void right(Canvas c,String s,float x,float y,float size,int color){
   label(c,s,x,y,size,color,Paint.Align.RIGHT,mono);
  }
  String fmt(double x){return String.format(Locale.US,"%.1f",x);}
  float fraction(double x){return (float)Math.max(0,Math.min(1,(x+100)/100));}
  void grid(Canvas c,int top,int height){
   for(int i=0;i<=8;i++)segment(c,16+41*i,top,16+41*i,top+height,line,.65f);
   for(int i=0;i<=4;i++)segment(c,16,top+height*i/4f,344,top+height*i/4f,line,.65f);
  }
  void stroke(Canvas c,int color,float width){
   p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(width);p.setColor(color);c.drawPath(path,p);
  }
  void dial(Canvas c,float x,float y,float radius,int ice){
   int accent=valid&&clipped?gold:mint();
   c.save();c.translate(x,y);c.scale(radius/100f,radius/100f);
   p.setStyle(Paint.Style.FILL);
   p.setShader(new RadialGradient(0,0,78,new int[]{Skin.mix(panel,accent,.08f),panel,Skin.mix(panel,accent,.045f)},null,Shader.TileMode.CLAMP));
   c.drawCircle(0,0,76,p);p.setShader(null);
   p.setStyle(Paint.Style.STROKE);p.setColor(Skin.mix(line,accent,.2f));p.setStrokeWidth(1);
   c.drawCircle(0,0,76,p);
   if(theme==1||theme==4||theme==6||theme==9){
    p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeWidth(theme==1?13:7);
    p.setColor(line);c.drawArc(-93,-93,93,93,135,270,false,p);
    p.setColor(accent);if(valid)c.drawArc(-93,-93,93,93,135,270*level,false,p);
    p.setStrokeCap(Paint.Cap.BUTT);
   }
   int ticks=theme==2?40:theme==3?50:theme==5?36:theme==8?90:theme==7?48:70;
   for(int i=0;i<=ticks;i++){
    double a=Math.toRadians(135+i*270.0/ticks);
    float dx=(float)Math.cos(a),dy=(float)Math.sin(a);
    boolean lit=valid&&level>0&&i<=level*ticks;
    if(theme!=1&&theme!=4&&theme!=6&&theme!=9)
     segment(c,dx*86,dy*86,dx*100,dy*100,lit?(i>.92*ticks?gold:accent):line,theme==2?7:theme==3?5.8f:4.1f);
    if(i%(ticks/10)==0)segment(c,dx*79,dy*79,dx*83,dy*83,lit?accent:dim,1.7f);
   }
   if(valid&&peakHold&&peak>-150){
    double a=Math.toRadians(135+270*fraction(peak));
    float dx=(float)Math.cos(a),dy=(float)Math.sin(a);
    p.setStyle(Paint.Style.FILL);p.setColor(gold);c.drawCircle(dx*105,dy*105,2.6f,p);
   }
   c.restore();
  }
  void focusMeter(Canvas c,int ice,float extra){
   float y=146-extra*.12f,radius=Math.min(137,108+extra*.61f);
   left(c,valid&&clipped?"CLIPPING":signal.strong?"STRONG SIGNAL":autoGain?"AUTO · "+gainTitle():"RF LEVEL",16,25-extra,12,valid&&clipped?gold:mint());
   right(c,mhz(freq)+" MHz",344,25-extra,14,ink);
   dial(c,180,y,radius,ice);
   String state=huntMode?"SCAN":frozen?"FROZEN":!running?"HOLD":valid?"LIVE":"READY";
   center(c,state,y-radius*.42f,13,mint());
   label(c,valid?fmt(db):"—",180,y+10,valid&&db<=-100?37:45,ink,Paint.Align.CENTER,Typeface.DEFAULT_BOLD);
   center(c,units(),y+31,13,dim);
   center(c,valid&&!huntMode?trace.direction():"",y+radius*.53f,13,ice);
   left(c,"−100",180-radius*.83f,y+radius*.83f,11,dim);
   right(c,"0",180+radius*.8f,y+radius*.83f,11,dim);
   float b=258+extra*.87f;
   double smooth=huntMode?db:trace.smooth;
   left(c,"AVG "+(valid?fmt(avg):"—"),16,b-11,12,dim);
   if(peakHold)right(c,"PEAK "+(valid&&peak>-150?fmt(peak):"—"),344,b-11,12,gold);
   for(int i=0;i<54;i++){
    p.setStyle(Paint.Style.FILL);p.setColor(valid&&i<fraction(smooth)*54?(i>48?gold:i>29?ice:mint()):line);
    c.drawRoundRect(18+6*i,theme==2?b+15-i*.28f:b,22+6*i,b+24,theme==1?2:0,theme==1?2:0,p);
   }
   if(peakHold&&valid&&peak>-150){float x=18+324*fraction(peak);segment(c,x,b-4,x,b+27,gold,2);}
   if(trace.marked()){float x=18+324*fraction(trace.reference);segment(c,x,b-4,x,b+27,Color.WHITE,2);}
   left(c,trace.marked()?"MARK "+fmt(trace.reference)+" "+units():huntMode?"BAND SCAN":"CHANGE",17,b+51,13,dim);
   double delta=smooth-trace.reference;
   right(c,trace.marked()?String.format(Locale.US,autoGain?"≈%+.1f dB":"%+.1f dB",Math.abs(delta)<.05?0:delta):huntMode?"HUNT":running?"Tap Mark":"—",340,b+51,15,mint());
  }

  void drawCard(Canvas c,int card,int width,int height){
   if(width==0||height==0)return;
   int ice=Skin.second[theme];
   boolean live=valid&&!huntMode;
   double filtered=live?trace.smooth:db;
   boolean tall=card==0&&(full||height>.737f*width);
   int top=new int[]{0,207,306,394}[card],h=new int[]{tall?337:207,99,92,85}[card];
   float sx=width/360f,sy=height/(float)h; textRatio=card==0?1:Math.min(1.16f,sx/sy);
   if(card==3){
    c.scale(sx,sx);textRatio=1;
    float bottom=height/sx-3;
    panelBox(c,3,bottom);
    float headerY=Math.min(20,bottom*.33f);
    left(c,"WATERFALL",12,headerY,11,ice);
    right(c,huntMode?"PAUSED":"NEWEST AT TOP",348,headerY,10,dim);
    if(!huntMode)c.drawBitmap(map,null,new RectF(10,headerY+6,350,bottom-7),null);
    else center(c,"Tap a result for live view",bottom*.66f,11,dim);
    return;
   }
   if(card==0){
    p.setStyle(Paint.Style.FILL);p.setColor(panel);
    float radius=dp(Skin.radius(theme));
    c.drawRoundRect(dp(3),dp(3),width-dp(3),height-dp(3),radius,radius,p);
    p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(dp(1));p.setColor(line);
    c.drawRoundRect(dp(3),dp(3),width-dp(3),height-dp(3),radius,radius,p);
    segment(c,dp(16),dp(3),dp(42),dp(3),mint(),dp(2));
    float scale=Math.min(sx,sy);
    c.translate((width-360*scale)/2,(height-h*scale)/2);c.scale(scale,scale);
    if(tall){focusMeter(c,ice,Math.max(0,(height/scale-337)/2));return;}
   }else c.scale(sx,sy);
   c.translate(0,-top);
   if(card==0){



   left(c,valid&&clipped?"! CLIPPING":signal.strong?"STRONG SIGNAL":autoGain?"AUTO · "+gainTitle():"RF LEVEL",16,26,12,signal.strong||clipped&&valid?gold:mint());
   right(c,mhz(freq)+" MHz",344,26,13,ink);
   float cx=83,cy=107;
   dial(c,cx,cy,68,ice);
   label(c,valid?fmt(db):"—",cx,cy+6,valid&&db<=-100?21:26,ink,Paint.Align.CENTER,Typeface.DEFAULT_BOLD);
   label(c,units(),cx,cy+23,11,dim,Paint.Align.CENTER,mono);
   label(c,huntMode?"SCAN":frozen?"FROZEN":running?"LIVE":"HOLD",cx,cy-16,10,mint(),Paint.Align.CENTER,mono);
   left(c,"-100",18,168,10,dim);right(c,"0",143,168,10,dim);
   left(c,huntMode?"BAND":live?trace.direction():"SIGNAL",161,58,12,ice);
   right(c,valid?fmt(filtered):"—",344,58,16,ink);
   float bar=valid?fraction(filtered):0;
   for(int i=0;i<36;i++){
    p.setStyle(Paint.Style.FILL);
    p.setColor(i<36*bar?(i>30?gold:i>19?ice:mint()):line);
    c.drawRoundRect(161+i*5.1f,theme==2?90-i*.6f:70,165+i*5.1f,95,theme==1?2:0,theme==1?2:0,p);
   }
   if(peakHold&&valid&&peak>-150){float px=161+182*fraction(peak);segment(c,px,66,px,99,gold,2);}
   if(trace.marked()){
    float x=161+182*fraction(trace.reference);
    segment(c,x,66,x,99,Color.WHITE,2);
   }
   left(c,"-100",161,109,9,dim);right(c,"0 dBFS",344,109,9,dim);
   left(c,"AVG",161,133,11,dim);right(c,valid?fmt(avg):"—",239,133,13,ink);
   if(peakHold){left(c,"PEAK",255,133,11,dim);right(c,valid&&peak>-150?fmt(peak):"—",344,133,13,ink);}
   left(c,"CHANGE",161,160,12,dim);
   right(c,trace.marked()?String.format(Locale.US,autoGain?"≈%+.1f dB":"%+.1f dB",Math.abs(filtered-trace.reference)<.05?0.0:filtered-trace.reference):huntMode?"—":running?"Tap Mark":"—",344,160,14,mint());
   segment(c,16,175,344,175,line,1);
   left(c,huntMode?"BAND SCAN":!trace.ready?"STABILITY  —":trace.spread>4?"VARIABLE":"STABLE",16,193,11,valid&&clipped?gold:ice);
   right(c,trace.marked()?"MARK "+fmt(trace.reference)+" "+units():huntMode?SCAN_KHZ.length+(SCAN_KHZ.length==1?" BAND":" BANDS"):"MARK  —",344,193,11,dim);
   }else if(card==1){
   panelBox(c,211,301);
   left(c,"TREND",16,230,11,mint());
   right(c,huntMode?"PAUSED":"30 s   /   NOW",344,230,11,dim);
   grid(c,240,50);
   if(live){
    double lo=trace.smooth-5,hi=trace.smooth+5;
    for(int j=0;j<trace.count;j++){
     double v=trace.values[trace.index(j)];
     lo=Math.min(lo,v-1);hi=Math.max(hi,v+1);
    }
    path.reset();
    for(int j=trace.count-1;j>=0;j--){
     int k=trace.index(j);
     float x=344-(trace.times[trace.index(0)]-trace.times[k])*328f/30000;
     float y=290-(float)((trace.values[k]-lo)*50/(hi-lo));
     if(j==trace.count-1)path.moveTo(x,y);else path.lineTo(x,y);
     if(j==0){p.setColor(ice);p.setStyle(Paint.Style.FILL);c.drawCircle(x,y,3,p);}
    }
    stroke(c,ice,1.8f);
   }else center(c,huntMode?"Select a band to track its level":"Press Start to record a trend",269,11,dim);
   }else if(card==2){
   panelBox(c,310,396);
   left(c,"SPECTRUM   "+String.format(Locale.US,"%+d dB",Spectrum.shift(zoom)),16,330,11,mint());right(c,range(),344,330,11,ink);
   grid(c,339,53);
   path.reset();
   for(int i=0;i<192;i++){
    float x=16+i*328f/191,y=392-display(bins[i])*53;
    if(i==0)path.moveTo(x,y);else path.lineTo(x,y);
   }
   stroke(c,mint(),1.4f);
   path.lineTo(344,392);path.lineTo(16,392);path.close();
   p.setStyle(Paint.Style.FILL);p.setColor((mint()&0xffffff)|0x24000000);c.drawPath(path,p);
   }
  }
 }
}
