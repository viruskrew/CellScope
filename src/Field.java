package app.cookietools.cellscope;
import android.app.*;
import android.media.*;
import android.speech.tts.TextToSpeech;
import android.graphics.*;
import android.os.SystemClock;
import android.view.*;
import android.widget.*;
import org.json.*;
import java.util.*;

final class Field {
 final Scope a;
 final Studio s;
 final Survey live=new Survey();
 final float[][] dual=new float[2][192];
 boolean parallel;volatile boolean hot;
 int fft=512;
 String key="";
 long lastSpeak;
 volatile int cadence=100;
 TextToSpeech speech;
 boolean voiceReady;
 Dialog modal;
 Field(Scope owner){a=owner;s=a.studio;live.radius=1<<Math.max(0,Math.min(3,s.data.optInt("radiusBins",1)));applyRate();}
 int mode(){return PowerMode.selected(a.saver,a.rfOnly,s.get("performance",6));}
 void applyRate(){cadence=PowerMode.interval(mode());}
 String fmt(double d){return String.format(Locale.US,"%.1f",d);}
 String signed(double d){return String.format(Locale.US,"%+.1f dB",d);}
 double offset(int i){
  int count=Math.max(1,a.widths[a.width]*fft/16000);
  int from=i*count/192,end=Math.max(from+1,(i+1)*count/192);
  return ((from+end-1)*.5-count/2)*16000.0/fft;
 }
 String hz(int i){return String.format(Locale.US,"%.4f MHz",(a.freq+offset(i))/1000.0);}
 int gain(){return a.ampOn*14+a.lna*8+a.gain*2;}
 String setup(){return a.freq+"-"+a.width+"-"+fft+"-"+(a.autoGain?"auto":a.ampOn+"-"+a.lna+"-"+a.gain);}
 int period(){
  return cadence<0?(hot?200:100):cadence;
 }
 int resolution(){
  int size=512<<s.get("fft",3);return size;
 }
 void close(){if(speech!=null){speech.stop();speech.shutdown();speech=null;}voiceReady=false;}
 void audio(double db){
  if(a.tone==null)return;
  int mode=s.get("audio",4);
  if(mode==4)return;
  if(mode==3){
   long now=SystemClock.elapsedRealtime();
   if(speech==null){
    speech=new TextToSpeech(a,status->{if(speech!=null&&status==TextToSpeech.SUCCESS)voiceReady=speech.setLanguage(Locale.US)>=0;});
   }else if(voiceReady&&now-lastSpeak>4000){
    lastSpeak=now;speech.speak(Math.round(db)+" decibels",TextToSpeech.QUEUE_FLUSH,null,"level");
   }
  }else{
   int note=mode==0?ToneGenerator.TONE_PROP_BEEP:mode==2?ToneGenerator.TONE_PROP_BEEP2:
      new int[]{ToneGenerator.TONE_DTMF_1,ToneGenerator.TONE_DTMF_5,ToneGenerator.TONE_DTMF_9,ToneGenerator.TONE_DTMF_D}[(int)Math.max(0,Math.min(3,(db+90)/20))];
   a.tone.startTone(note,mode==2?130:55);
  }
 }
 void reset(){live.reset();key=setup();learn=null;compare=null;labCount=0;labRunning=false;}
 void frame(Spectrum.Frame f){
  if(!key.equals(setup()))reset();
  long now=SystemClock.elapsedRealtime();
  live.add(f,now,gain(),Studio.SECONDS[s.get("seconds",3)]);
  Survey.Sample sample=live.history.getLast();
  sample.lna=a.lna*8;sample.vga=a.gain*2;sample.amp=a.ampOn;
  if(!f.clip && learn!=null){
   learn.add(f.bins);
   if(now-learnAt>=60000 && learn.count>=100)saveBaseline();
  }
  if(labRunning){
   labCount++;if(f.clip)clips++;else{
    sum+=f.db;max=Math.max(max,f.db);separation+=f.bins[live.peak]-live.noise;
   }
   if(labCount>=30)finishTrial();
  }
 }
 void burstView(){
  if(a.huntMode&&a.cycle==null){a.toast("Use Live or Dual for bursts");return;}
  new BurstPanel(this).show();
 }
 void tools(){
  LinearLayout b=a.sheet("Field tools","CellScope 4.1   /   "+(a.running?"Receiving":"Standby"));
  link(b,"Precision Finder","Follow level, quality and walk points",this::finder);
  link(b,"Spectrum Pro","Track a peak, zoom or compare markers",()->expand(2));
  link(b,"Burst Finder","Short peaks, timestamps and Smart HOP",this::burstView);
  link(b,"RF History","Review or save the last "+Studio.SECONDS[s.get("seconds",3)]+" s",this::history);
  link(b,"Smart Baseline","Learn and compare a fixed environment",this::baseline);
  link(b,"Room map","Measure points and export your floor plan",()->new Room(this).open());
  link(b,"RF Lab","Quick calibration and antenna A/B",this::lab);
  link(b,"Performance & audio","FFT, feedback and Dual strategy",this::options);
  link(b,"Navigation","Reorder bottom shortcuts",s::navigation);
  link(b,"Guide","Search all instructions",a::info);
  a.showSheet(b,"Done",()->{});
 }
 void link(LinearLayout b,String title,String note,Runnable action){
  LinearLayout tile=a.block(b,title,note);tile.addView(a.text("›",24,a.mint()),a.dp(28),a.dp(36));
  tile.setOnClickListener(v->{a.closeSheet(b);action.run();});
 }
 void options(){
  LinearLayout b=a.sheet("Field settings","Changes to FFT or Dual apply on next Start");
  int[] n=s.choice(b,"FFT",new String[]{"512","1024","2048","4096"},s.get("fft",3));
  int[] perf=s.choice(b,"PERFORMANCE",Studio.PERF,mode());
  a.block(b,"Live refresh • target interval","Normal 100 ms  ·  Fast 70 ms  ·  Turbo 40 ms  ·  Extreme 20 ms. Faster modes use more power. Try FFT 512 or 1024 first. Hunt and Dual have separate timing.");
  int[] hist=s.choice(b,"HISTORY",new String[]{"15 s","30 s","60 s","120 s"},s.get("seconds",3));
  int[] audio=s.choice(b,"SOUND STYLE",Studio.SOUND,s.get("audio",4));
  int[] pair=s.choice(b,"DUAL RX",Studio.DUAL,s.get("pair",2));
  Switch micro=a.option(b,"Dual spectrum","Replace mini trend with latest spectrum",s.get("mini",1)==1);
  Switch trail=a.option(b,"Persistence","Show fading peaks in Spectrum Pro",s.get("trail",1)==0);
  a.block(b,"Auto & saving power","Auto changes from 100 to 200 ms at 40°C or 20% battery. Eco hides the waterfall. RF only keeps the meter. Both target 200 ms.");
  a.block(b,"History & feedback","History keeps recent Live frames in memory. Sound style needs Sound enabled. Dual Auto uses parallel reception when both spans fit inside 12 MHz. Otherwise it hops.");
  a.showSheet(b,"Apply",()->{
   s.set("fft",n[0]);s.set("seconds",hist[0]);s.set("audio",audio[0]);s.set("pair",pair[0]);s.set("mini",micro.isChecked()?1:0);s.set("trail",trail.isChecked()?0:1);
   if(micro.isChecked()&&a.multi.opt[4]){a.multi.opt[4]=false;a.multi.persist(a);}
   if(audio[0]!=3)close();
   if(!PowerMode.saves(perf[0]))s.set("performance",perf[0]);
   a.applyPower(PowerMode.saves(perf[0]),PowerMode.saves(perf[0])?perf[0]==PowerMode.RF_ONLY:a.rfOnly);
   a.layout();
  });
 }
 boolean single(){
  if(a.huntMode||a.pending){a.toast("Stop the scan and start Live first");return false;}
  return true;
 }
 boolean ready(){return a.running&&!a.frozen&&!a.huntMode&&live.latest>0&&SystemClock.elapsedRealtime()-live.latest<1500;}
 LinearLayout screen(String title){
  Dialog d=modal=new Dialog(a,android.R.style.Theme_Material_NoActionBar);
  d.getWindow().setStatusBarColor(a.bg);d.getWindow().setNavigationBarColor(a.bg);
  LinearLayout root=a.column();root.setBackgroundColor(a.bg);root.setPadding(a.dp(10),a.dp(7),a.dp(10),a.dp(10));
  LinearLayout head=a.row();head.addView(new Skin.Avatar(a,a.theme),a.dp(35),a.dp(35));
  a.put(head,a.words("  "+title,18,a.mint()),3,45);a.put(head,a.btn("Close",d::dismiss),1,40);
  root.addView(head);a.gap(root,6);d.setContentView(root);d.show();
  d.getWindow().setLayout(-1,-1);
  d.setOnDismissListener(z->{if(modal==d)modal=null;});
  return root;
 }
 void liveText(TextView t,java.util.function.Supplier<String> text){
  t.post(new Runnable(){public void run(){
   if(!t.isAttachedToWindow())return;
   t.setText(text.get());t.postDelayed(this,220);
  }});
 }
 void row(LinearLayout box,String[] names,Runnable... tasks){
  LinearLayout r=a.row();box.addView(r);a.gap(box,4);
  for(int i=0;i<names.length;i++)a.put(r,a.btn(names[i],tasks[i]),1,44);
 }
 void finder(){
  if(!single())return;
  LinearLayout root=screen("Precision Finder");Dialog d=modal;
  TextView status=a.text("",15,a.ink);root.addView(status,-1,a.dp(54));
  View meter=new View(a){
   protected void onDraw(Canvas c){
    if(getHeight()<a.dp(100)){c.drawText(live.found?fmt(live.level)+" dBFS":"Waiting",10,getHeight()/2,pen(a.mint(),22));}
    else{
     float u=Math.min(getWidth()/350f,getHeight()/268f);
     c.translate(getWidth()/2f,getHeight()/2f);c.scale(u,u);
     Paint dial=pen(a.line,12);dial.setStyle(Paint.Style.STROKE);dial.setStrokeWidth(9);dial.setStrokeCap(Paint.Cap.ROUND);
     c.drawArc(-100,-106,100,94,135,270,false,dial);
     dial.setStrokeWidth(2);
     for(int j=0;j<=54;j++){
      double rad=Math.toRadians(135+5*j);float x=(float)Math.cos(rad),y=(float)Math.sin(rad);
      dial.setColor(live.found&&j<=54*a.plot.fraction(live.level)?a.mint():a.line);
      c.drawLine(x*109,y*109-6,x*(j%6==0?120:114),y*(j%6==0?120:114)-6,dial);
     }
     dial.setStrokeWidth(9);
     boolean ok=ready()&&live.found;
     if(ok){dial.setColor(a.mint());c.drawArc(-100,-106,100,94,135,270*a.plot.fraction(live.level),false,dial);}
     dial.setStyle(Paint.Style.FILL);dial.setTextAlign(Paint.Align.CENTER);dial.setTextSize(42);dial.setColor(a.ink);
     c.drawText(ok?fmt(live.level):"—",0,6,dial);dial.setTextSize(15);c.drawText(a.units(),0,32,dial);
     Paint p=pen(a.ink,16);p.setTextAlign(Paint.Align.CENTER);
     c.drawText(live.anchor<0?"FULL SPAN":"TRACK  "+hz(live.target),0,126,p);
    }postInvalidateDelayed(period());
   }
  };
  root.addView(meter,new LinearLayout.LayoutParams(-1,0,1));
  BurstWalk burstWalk=new BurstWalk(this);
  root.addView(burstWalk,-1,a.dp(a.getResources().getConfiguration().screenHeightDp<480?56:98));
  a.gap(root,5);
  TextView details=a.text("",14,a.ink);details.setBackground(a.shape(a.panel,a.line));root.addView(details,-1,a.dp(78));
  View walkChart=new View(a){
   final Paint paint=pen(a.dim,a.dp(10));
   protected void onDraw(Canvas c){
    float h=getHeight(),w=getWidth();
    paint.setColor(a.panel);c.drawRoundRect(0,0,w,h,a.dp(10),a.dp(10),paint);
    paint.setColor(a.dim);c.drawText("WALK    /    30 s",a.dp(10),a.dp(16),paint);
    Trace tr=live.walk;
    if(live.bestAt>0){
     float yy=h-(h-a.dp(21))*a.plot.fraction(live.best);
     paint.setColor(a.gold);c.drawLine(0,yy,w,yy,paint);
    }
    paint.setColor(a.mint());paint.setStrokeWidth(a.dp(1.5f));
    float px=0,py=0;
    for(int i=tr.count-1;i>=0;i--){
     int j=tr.index(i);float x=w*(1-(live.latest-tr.times[j])/30000f),y=h-(h-a.dp(21))*a.plot.fraction(tr.values[j]);
     if(i<tr.count-1)c.drawLine(px,py,x,y,paint);px=x;py=y;
    }
    postInvalidateDelayed(170);
   }
  };
  root.addView(walkChart,-1,a.dp(a.getResources().getConfiguration().screenHeightDp<480?0:84));a.gap(root,5);
  liveText(status,()->!ready()?"Start Live • unfreeze to measure":live.clipped?"CLIPPING  /  reduce gain":!live.found?"Target lost • listening":(live.anchor>=0?fmt(live.level)+" dBFS   ·   ":"")+live.walk.direction()+"   /   "+live.quality());
  liveText(details,()->live.bestAt==0?"No usable samples yet":"Start "+fmt(live.start)+"   •   "+(live.found?signed(live.level-live.start):"Waiting")+"\nBest "+fmt(live.best)+" dBFS   ·   "+(live.latest-live.bestAt)/1000+" s ago\n"+(live.stops.isEmpty()?"Add a named point as you walk":live.stops.get(live.stops.size()-1)));
  row(root,new String[]{"Add point","Points","Reset walk"},()->{
   if(!ready()||!live.found){a.toast("Wait for a valid reading");return;}
   String reading=fmt(live.level)+" dBFS  ·  "+(live.latest-a.started)/1000+" s";
   LinearLayout b=a.sheet("Walk point",reading);EditText name=a.input("Room or location","Point "+(live.stops.size()+1),32);b.addView(name,-1,a.dp(44));
   a.showSheet(b,"Save",()->live.stops.add(name.getText()+"   "+reading));
  },()->{
   LinearLayout b=a.sheet("Walk points","Current walk • strongest measured point is a reference only");
   for(String point:live.stops)a.block(b,point,"");a.showSheet(b,"Done",()->{});
  },()->{live.clearWalk();burstWalk.begin();});
  Button start=a.btn("",()->{if(a.running)a.stop();else a.start();});
  LinearLayout bar=a.row();root.addView(bar);a.put(bar,start,1,44);
  liveText(start,()->a.running?"Stop":"Start");
  a.put(bar,a.btn("Spectrum",()->{d.dismiss();expand(2);}),1,44);
  a.put(bar,a.btn("Release",()->live.lock(-1)),1,44);
  a.put(bar,a.btn("Zoom",()->{d.dismiss();if(!a.full)a.expand();}),1,44);
 }
 Paint pen(int color,float size){Paint p=new Paint(3);p.setColor(color);p.setTextSize(size);p.setTypeface(Skin.font(a.theme));return p;}
 void expand(int id){
  if(id!=2){
   LinearLayout box=screen(Dashboard.labels[id]);
   View graph=new View(a){protected void onDraw(Canvas c){a.plot.drawCard(c,id,getWidth(),getHeight());postInvalidateDelayed(period());}};
   box.addView(graph,new LinearLayout.LayoutParams(-1,0,1));return;
  }
  if(!single())return;
  LinearLayout b=screen("Spectrum Pro");Dialog d=modal;
  TextView info=a.text("",13,a.ink);b.addView(info,-1,a.dp(56));
  Chart chart=new Chart(null);b.addView(chart,new LinearLayout.LayoutParams(-1,0,1));
  liveText(info,()->live.history.isEmpty()?"Start Live for spectrum data":chart.summary());
  row(b,new String[]{"Peak","A / B","Track","Tune"},()->{chart.left=0;chart.range=192;chart.cursor=chart.strongest();},()->{
    if(chart.cursor<0)return;
    if(chart.mark>=0)chart.mark=-1;else chart.mark=chart.cursor;
  },()->{
   if(chart.cursor<0||!ready()){a.toast("Start Live and tap a peak");return;}
   live.lock(chart.cursor);d.dismiss();finder();
  },()->{
   if(chart.cursor<0){a.toast("Tap a peak first");return;}
   int center=(int)Math.round(a.freq+offset(chart.cursor));
   if(center<1000||center>6000000){a.toast("Outside tuning range");return;}
   boolean running=a.running;d.dismiss();a.stop();a.manualFreq=a.freq=center;a.plot.reset();reset();a.saveRF();a.controls();if(running)a.start();
  });
  Button type=a.btn("Live",()->{});String[] types={"Live","Average","Peak hold","Persistence"};
  type.setOnClickListener(v->{chart.type=(chart.type+1)%4;type.setText(types[chart.type]);});
  LinearLayout bar=a.row();b.addView(bar);a.put(bar,type,1,43);
  Button run=a.btn("",()->{if(a.running)a.stop();else a.start();});a.put(bar,run,1,43);
  liveText(run,()->a.running?"Stop":"Start");
  a.put(bar,a.btn("Clear peaks",()->{live.clearPeaks();a.plot.peak=-150;chart.cursor=chart.mark=-1;
   a.redraw();chart.invalidate();a.toast("Meter and spectrum peaks cleared");}),1,43);
  Button width=a.btn("± "+live.radius+" bins",()->{});
  width.setOnClickListener(v->{live.radius=live.radius==2?4:live.radius==4?8:live.radius==8?1:2;s.set("radiusBins",Integer.numberOfTrailingZeros(live.radius));width.setText("± "+live.radius+" bins");if(live.anchor>=0)live.lock(live.anchor);});
  a.put(bar,width,1,43);
 }
 class Chart extends View {
  int cursor=-1,mark=-1,type;
  float left=0,range=192;
  final Path path=new Path();final Paint paint=pen(a.ink,12);
  Survey.Sample sample;
  final ScaleGestureDetector detector;
  Chart(Survey.Sample entry){super(a);sample=entry;
   detector=new ScaleGestureDetector(a,new ScaleGestureDetector.SimpleOnScaleGestureListener(){
    public boolean onScale(ScaleGestureDetector g){
     float anchor=g.getFocusX()/Math.max(1,getWidth()),next=Math.max(12,Math.min(192,range/g.getScaleFactor()));
     left=Math.max(0,Math.min(192-next,left+anchor*(range-next)));range=next;return true;
    }});
  }
  float x(float bin){return (bin+.5f-left)*getWidth()/range;}
  float y(float db){return getHeight()*(.9f-.8f*a.plot.display(db));}
  int strongest(){return Survey.max(values(),0,191);}
  String summary(){
   if(type>=2&&!live.hasPeak)return "Peaks cleared • waiting for a new frame";
   int k=cursor<0?strongest():cursor;
   float[] vals=values();
   return (cursor<0?(type==0?"Live peak ":"Peak "):"Cursor ")+hz(k)+"   "+fmt(vals[k])+" "+a.units()+"\n"+
     (mark<0?"Median "+fmt(live.noise)+"   ·   FFT "+fft+"   ·   Pinch to zoom":"Δ "+fmt(offset(k)-offset(mark))+" kHz   /   "+signed(vals[k]-vals[mark]));
  }
  float[] values(){return sample!=null?sample.y:type==1?live.average:type==2?live.peaks:type==3?live.trail:a.plot.bins;}
  public boolean onTouchEvent(MotionEvent e){
   detector.onTouchEvent(e);
   if(e.getPointerCount()==1 && (e.getAction()==0||e.getAction()==2))cursor=Math.min(191,Math.max(0,(int)(left+range*e.getX()/getWidth())));
   return true;
  }
  void curve(Canvas c,float[] vals,int color){
   path.reset();for(int i=0;i<192;i++){if(i==0)path.moveTo(x(i),y(vals[i]));else path.lineTo(x(i),y(vals[i]));}
   paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(a.dp(1.5f));paint.setColor(color);c.drawPath(path,paint);
  }
  protected void onDraw(Canvas c){
   int w=getWidth(),h=getHeight();c.drawColor(a.panel);
   paint.setColor(a.line);paint.setStrokeWidth(1);
   for(int i=1;i<8;i++){c.drawLine(w*i/8f,0,w*i/8f,h,paint);c.drawLine(0,h*i/8f,w,h*i/8f,paint);}
   if(sample==null&&type==0&&s.get("trail",1)==0)curve(c,live.trail,Skin.mix(a.panel,Skin.second[a.theme],.68f));
   if(sample==null&&compare!=null){
    float[] base=new float[192];for(int i=0;i<192;i++)base[i]=(float)compare.mean[i];curve(c,base,a.gold);
   }
   if(type<2||live.hasPeak)curve(c,values(),a.mint());
   paint.setStyle(Paint.Style.FILL);paint.setTextSize(a.dp(11));paint.setColor(a.dim);
   c.drawText(hz((int)left),10,h-10,paint);paint.setTextAlign(Paint.Align.RIGHT);c.drawText(hz((int)(left+range-1)),w-10,h-10,paint);paint.setTextAlign(Paint.Align.LEFT);
   for(int k:new int[]{mark,cursor})if(k>=0){paint.setColor(k==mark?a.gold:a.ink);c.drawLine(x(k),0,x(k),h,paint);}
   if(sample==null)postInvalidateDelayed(period());
  }
 }
 void history(){
  if(live.history.isEmpty()){a.toast("Start Live to collect history");return;}
  Survey.Sample[] frames=live.history.toArray(new Survey.Sample[0]);
  LinearLayout root=screen("RF History");int last=frames.length-1;
  TextView label=a.text("",14,a.ink);root.addView(label,-1,a.dp(48));
  Chart chart=new Chart(frames[last]);root.addView(chart,new LinearLayout.LayoutParams(-1,0,2));
  SeekBar bar=new SeekBar(a);bar.setMax(last);bar.setProgress(last);
  View water=new View(a){
   final Bitmap waterfall=Bitmap.createBitmap(192,64,Bitmap.Config.ARGB_8888);
   final int[] pixels=new int[192*64];
   protected void onDraw(Canvas c){
    int k=bar.getProgress(),len=Math.min(64,k+1);
    for(int j=0;j<len;j++)for(int i=0;i<192;i++){
     float v=a.plot.display(frames[k-j].y[i]);
     pixels[j*192+i]=v<.55f?Skin.mix(a.panel,Skin.second[a.theme],v/.55f):Skin.mix(Skin.second[a.theme],a.mint(),(v-.55f)/.45f);
    }
    waterfall.setPixels(pixels,0,192,0,0,192,len);
    c.drawBitmap(waterfall,new Rect(0,0,192,len),new Rect(0,0,getWidth(),getHeight()),null);
   }
  };
  if(!a.saver)root.addView(water,new LinearLayout.LayoutParams(-1,0,1));root.addView(bar,-1,a.dp(44));
  Runnable seek=()->{Survey.Sample f=frames[bar.getProgress()];chart.sample=f;water.invalidate();
   label.setText(fmt((f.time-frames[last].time)/1000.)+" s    /    "+fmt(f.db)+" "+a.units()+(f.clipped?"   CLIP":"")+"\n"+a.mhz(a.freq)+" MHz   LNA "+f.lna+"   VGA "+f.vga+"   AMP "+(f.amp==1?"on":"off"));};
  bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
   public void onProgressChanged(SeekBar v,int i,boolean user){seek.run();}
   public void onStartTrackingTouch(SeekBar v){}public void onStopTrackingTouch(SeekBar v){}
  });seek.run();
  final boolean[] playing={false};
  Runnable play=new Runnable(){public void run(){
   if(!bar.isAttachedToWindow()||!playing[0])return;
   int k=bar.getProgress();if(k>=last){playing[0]=false;return;}
   bar.setProgress(k+1);bar.postDelayed(this,Math.min(500,frames[k+1].time-frames[k].time));
  }};
  row(root,new String[]{"◀","Play / pause","▶"},()->bar.setProgress(bar.getProgress()-1),()->{
   if(bar.getProgress()==last)bar.setProgress(0);playing[0]=!playing[0];bar.removeCallbacks(play);if(playing[0])bar.post(play);
  },()->bar.setProgress(bar.getProgress()+1));
  row(root,new String[]{"Strongest","Save CSV"},()->{
   playing[0]=false;bar.removeCallbacks(play);int best=-1;
   for(int i=0;i<=last;i++)if(!frames[i].clipped&&(best<0||frames[i].db>frames[best].db))best=i;
   if(best<0)a.toast("All frames clipped");else bar.setProgress(best);
  },()->{
   StringBuilder csv=new StringBuilder("relative_ms,center_kHz,span_kHz,level_dBFS,nominal_gain_dB,clipped,lna_dB,vga_dB,amp,auto_reference,fft");
   for(int i=0;i<192;i++)csv.append(",bin").append(i);
   for(Survey.Sample f:frames){
    csv.append("\n").append(f.time-frames[last].time).append(",").append(a.freq).append(",").append(a.widths[a.width]).append(",").append(f.db).append(",").append(f.gain).append(",").append(f.clipped).append(",").append(f.lna).append(",").append(f.vga).append(",").append(f.amp).append(",").append(a.autoGain).append(",").append(fft);
    for(float x:f.y)csv.append(",").append(Math.round(x*10)/10.);
   }
   a.chosenData=csv.toString();a.chooseFile(46,"text/csv","CellScope-history.csv");
  });
 }
 Survey.Baseline learn,compare;
 long learnAt;
 String baselineName;
 android.content.SharedPreferences records(){return a.getSharedPreferences("surveys4",0);}
 void saveBaseline(){
  try{
   JSONObject o=new JSONObject().put("setup",key).put("samples",learn.count).put("mean",new JSONArray(learn.mean)).put("variance",new JSONArray(learn.variance));
   records().edit().putString("ref:"+baselineName,o.toString()).apply();compare=learn;a.toast("Baseline saved");
  }catch(Exception ex){a.toast("Baseline could not be saved");}
  learn=null;
 }
 void baseline(){
  if(!single())return;
  LinearLayout b=a.sheet("Smart Baseline","Use fixed gain • keep receiver and antenna still");
  TextView t=a.words("",15,a.mint());b.addView(t,-1,a.dp(72));
  liveText(t,()->{
   if(learn!=null)return "Learning "+baselineName+"   ·   "+Math.min(60,(SystemClock.elapsedRealtime()-learnAt)/1000)+" / 60 s\n"+learn.count+" valid frames";
   if(compare==null)return "Start Live, then learn a reference or open a matching one.";
   if(!ready()||live.clipped)return "Waiting for clean Live measurements";
   int i=compare.change(live.average);
   return baselineName+"  /  "+(i<0?"No significant rise":"Largest rise\n"+hz(i)+"   "+signed(live.average[i]-compare.mean[i]));
  });
  EditText name=a.input("Location name","",32);b.addView(name,-1,a.dp(44));a.gap(b,7);
  row(b,new String[]{"Learn 60 s","Cancel / clear"},()->{
   if(!ready()||a.autoGain){a.toast("Start Live with fixed gain first");return;}
   String label=name.getText().toString().trim();
   if(label.isEmpty()){name.setError("Enter a name");return;}
   if(records().contains("ref:"+label)){name.setError("Choose another name");return;}
   baselineName=label;learn=new Survey.Baseline();compare=null;learnAt=SystemClock.elapsedRealtime();
  },()->{learn=null;compare=null;});
  for(String id:new TreeSet<>(records().getAll().keySet()))if(id.startsWith("ref:")){
   try{
    JSONObject o=new JSONObject(records().getString(id,""));String saved=o.getString("setup");
    LinearLayout r=a.block(b,id.substring(4),saved+"   ·   "+o.getInt("samples")+" frames");
    r.addView(a.btn("Load",()->{
     if(!ready()||!setup().equals(saved)){a.toast("Match center, span, FFT and gain in Live");return;}
     try{
      Survey.Baseline ref=new Survey.Baseline();ref.count=o.getInt("samples");
      for(int i=0;i<192;i++){ref.mean[i]=o.getJSONArray("mean").getDouble(i);ref.variance[i]=o.getJSONArray("variance").getDouble(i);}
      learn=null;compare=ref;baselineName=id.substring(4);
     }catch(Exception ex){a.toast("Invalid baseline");}
    }),a.dp(57),a.dp(44));
    r.addView(a.btn("×",()->a.confirm("Delete "+id.substring(4)+"?",()->{records().edit().remove(id).apply();compare=null;a.closeSheet(b);baseline();})),a.dp(35),a.dp(44));
   }catch(Exception ignored){}
  }
  link(b,"Inspect spectrum","Gold trace shows the loaded reference",()->expand(2));a.showSheet(b,"Done",()->{});
 }
 boolean labRunning;
 int labCount,clips,trial,suggestion=-1;
 double sum,max,separation;
 String trialKey="";
 final double[] levels={Double.NaN,Double.NaN};
 void finishTrial(){
  labRunning=false;
  int clean=labCount-clips;
  double mean=clean>0?sum/clean:Double.NaN;
  suggestion=-1;
  if(trial==2){
   double ceiling=clips>0?-1:max;
   int g=gain();
   for(int i=0;i<=3;i++)if(ceiling+AutoGain.total(i)-g<=-14){suggestion=i;break;}
   if(clips>0)suggestion=3;
  }else levels[trial]=clean==labCount?mean:Double.NaN;
  String result=(trial==2?"Check":trial==0?"A":"B")+"   ·   "+(clips>0?"Clipping "+clips+"/30":fmt(mean)+" dBFS   ·   contrast "+fmt(separation/clean)+" dB");
  String history=records().getString("lab","");history=android.text.format.DateFormat.format("dd MMM HH:mm",System.currentTimeMillis())+"  "+a.mhz(a.freq)+" MHz   "+a.gainTitle()+"\n"+result+"\n"+history;
  records().edit().putString("lab",history.substring(0,Math.min(2400,history.length()))).apply();
 }
 void lab(){
  if(!single())return;
  LinearLayout b=a.sheet("RF Lab","Fixed gain • 30 frames per test • use a steady source");
  TextView reading=a.words("",14,a.mint());b.addView(reading,-1,a.dp(92));
  liveText(reading,()->{
   if(labRunning)return "Collecting   "+labCount+" / 30";
   if(!trialKey.equals(setup()))return "Start Live at a fixed gain. Keep the same settings for both antennas.";
   return "A "+score(0)+"   /   B "+score(1)+"\n"+(Double.isFinite(levels[0]+levels[1])?"B − A   "+signed(levels[1]-levels[0]):"Stop RX before changing antennas")+"\n"+(suggestion>=0?"Suggested   "+AutoGain.NAMES[suggestion]:"Check clipping in History");
  });
  row(b,new String[]{"Measure A","Measure B","Calibrate"},()->trial(0),()->trial(1),()->trial(2));
  row(b,new String[]{"Use suggestion","History"},()->{
   if(labRunning||suggestion<0||!trialKey.equals(setup())){a.toast("Run Calibrate first");return;}
   a.closeSheet(b);a.setRange(suggestion);suggestion=-1;
  },()->{
   LinearLayout h=a.sheet("RF Lab history","Latest trials • average display levels");
   h.addView(a.words(records().getString("lab","No trials"),14,a.ink));
   h.addView(a.btn("Clear history",()->a.confirm("Clear RF Lab history?",()->{records().edit().remove("lab").apply();a.closeSheet(h);})));
   a.showSheet(h,"Done",()->{});
  });
  a.block(b,"Repeatable measurements","Use the same frequency, gain, orientation and location. Calibration estimates a preset for 14 dB of headroom using the peak observed here. Verify it again after changing gain.");
  link(b,"Profiles","Save or restore a receiver setup",a::profiles);a.showSheet(b,"Done",()->{});
 }
 String score(int i){return Double.isNaN(levels[i])?"—":fmt(levels[i])+" dBFS";}
 void trial(int index){
  if(!ready()||a.autoGain||labRunning){a.toast("Use fixed gain during Live and finish any active trial");return;}
  if(!trialKey.equals(setup()))Arrays.fill(levels,Double.NaN);
  trialKey=setup();trial=index;labCount=clips=0;sum=separation=0;max=-150;suggestion=-1;labRunning=true;
 }
}
