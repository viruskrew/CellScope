package app.cookietools.cellscope;

import android.app.Dialog;
import android.graphics.*;
import android.os.SystemClock;
import android.view.*;
import android.widget.*;
import java.util.*;

final class MultiScreen extends Dialog {
    final Scope a;
    final LinearLayout root;
    final TextView info,phone;
    final Gauge[] gauges;
    final double[] marks;final boolean[] clips;
    final boolean[] flags;
    final Button[] gainKeys=new Button[5];
    Button burst;
    Button lock;final Button sound,vib,shot,mark;
    int[] slots;
    boolean scanning,locked;
    int focus=-1;
    long now;
    final Runnable tick=new Runnable(){
        public void run(){
            if(!isShowing()||a.multiScreen!=MultiScreen.this)return;
            refresh();root.postDelayed(this,200);
        }
    };
    MultiScreen(Scope a){
        super(a,android.R.style.Theme_Material_NoActionBar);this.a=a;
        flags=a.multi.opt;slots=a.cycle.slots;scanning=a.cycle.scanning;
        clips=new boolean[a.SCAN_KHZ.length];marks=new double[a.SCAN_KHZ.length];Arrays.fill(marks,Double.NaN);
        gauges=new Gauge[a.cycle.count];
        getWindow().setStatusBarColor(a.bg);getWindow().setNavigationBarColor(a.bg);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        root=a.column();root.setBackgroundColor(a.bg);root.setPadding(a.dp(8),a.dp(6),a.dp(8),a.dp(8));
        LinearLayout top=a.row();top.addView(new Skin.Avatar(a,a.theme),a.dp(36),a.dp(36));
        TextView title=a.text("DUAL  /  RF",17,a.ink);title.setTypeface(Skin.font(a.theme));
        a.put(top,title,1.45f,41);
        burst=a.btn("Bursts",a.field::burstView);burst.setTextColor(a.mint());a.put(top,burst,1,39);
        lock=a.btn("Lock",()->{if(locked){a.toast("Hold Unlock");return;}locked=true;lock.setText("Unlock");a.toast("Hold Unlock to release");});
        lock.setOnLongClickListener(v->{locked=false;lock.setText("Lock");return true;});
        a.put(top,lock,1,39);root.addView(top);
        info=a.text("",12,a.mint());info.setMaxLines(1);info.setAutoSizeTextTypeUniformWithConfiguration(8,12,1,2);root.addView(info,-1,a.dp(26));
        phone=a.text("",12,a.dim);if(flags[6])root.addView(phone,-1,a.dp(22));
        if(flags[13]){
            LinearLayout gain=a.row();
            a.gainRow(gain,gainKeys);
            root.addView(gain);
        }
        for(int i=0;i<gauges.length;i++){
            Gauge gauge=gauges[i]=new Gauge(i);
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,0,1);lp.setMargins(0,a.dp(4),0,a.dp(4));root.addView(gauge,lp);
        }
        LinearLayout row=a.row();
        sound=a.btn("",()->toggle(8));vib=a.btn("",()->toggle(9));paintFeedback();
        a.put(row,sound,1,40);a.put(row,vib,1,40);
        shot=a.btn("Capture",()->{if(ready())a.capture();else a.toast("Wait for all slots");});
        if(flags[11])a.put(row,shot,1,40);
        root.addView(row);a.gap(root,6);
        row=a.row();
        Button stop=a.btn("Stop",a::stop);stop.setTextColor(0xffff938b);a.put(row,stop,1,45);
        mark=a.btn("Mark all",()->{
            if(!ready()){a.toast("Wait for all slots");return;}
            for(int i:slots)marks[i]=a.bandPeak[i];a.event("Dual marked all");refresh();
        });
        mark.setOnLongClickListener(v->{Arrays.fill(marks,Double.NaN);refresh();return true;});
        a.put(row,mark,1.25f,45);
        a.put(row,a.btn("Reset",()->{if(scanning)return;Arrays.fill(marks,Double.NaN);a.resetReadings();refresh();}),1,45);
        a.put(row,a.btn("Exit",a::stop),1,45);root.addView(row);
        setContentView(root);setOnDismissListener(d->root.removeCallbacks(tick));
        if(slots!=null)remember();refresh();
    }
    void toggle(int which){flags[which]=!flags[which];a.multi.persist(a);paintFeedback();}
    void paintFeedback(){
        sound.setText(flags[8]?"Sound on":"Sound off");sound.setTextColor(flags[8]?a.mint():a.dim);
        vib.setText(flags[9]?(a.vibPaused()?"Vib paused":"Vib on"):"Vib off");vib.setTextColor(flags[9]?a.mint():a.dim);
    }
    @Override protected void onStart(){super.onStart();root.post(tick);}
    @Override public void onBackPressed(){if(!locked){if(focus>=0)zoom(-1);else a.stop();}}
    @Override public boolean dispatchTouchEvent(MotionEvent e){
        if(locked){
            int[] xy=new int[2];lock.getLocationOnScreen(xy);
            if(e.getRawX()<xy[0]||e.getRawY()<xy[1]||e.getRawX()>xy[0]+lock.getWidth()||e.getRawY()>xy[1]+lock.getHeight())return true;
        }
        return super.dispatchTouchEvent(e);
    }
    void zoom(int index){
        focus=index;
        for(int i=0;i<gauges.length;i++)gauges[i].setVisibility(focus<0||focus==i?View.VISIBLE:View.GONE);
        refresh();
    }
    boolean ready(){
        if(slots==null||scanning)return false;
        for(int i:slots)if(a.seen[i]==0)return false;
        return true;
    }
    void remember(){
        ArrayList<Scope.Band> saved=new ArrayList<>();
        for(int i:slots)saved.add(new Scope.Band(a.plan.names[i],a.SCAN_KHZ[i],a.scanWidth[i],true));
        if(flags[1]){a.multi.last=a.packBands(saved);a.multi.persist(a);}
        a.event("Dual tracking · "+saved.size()+" centers");
    }
    void frame(int[] selected,boolean sweep,int band,boolean clip){
        clips[band]=clip;
        scanning=sweep;
        if(selected!=slots){
            slots=selected;
            if(focus>=0)zoom(-1);
            remember();
        }
        refresh();
    }
    int best(){
        int k=-1;if(slots!=null)for(int i:slots)if(a.seen[i]>0&&(k<0||a.bandPeak[i]>a.bandPeak[k]))k=i;
        return k;
    }
    void refresh(){
        now=SystemClock.elapsedRealtime();
        String status=scanning?"SWEEP  "+a.mhz(a.freq)+" MHz":focus>=0?"FOCUS "+(char)('A'+focus)+"  ·  Tap to return":(a.cycle.auto?"AUTO":"FIXED")+"  ·  "+HuntStats.SPEED[a.speed];
        if(a.options.autoStop)status+="  ·  Stop "+a.countdown();else if(flags[7])status+="  ·  "+a.duration();
        Bursts tracker=a.bursts;
        if(tracker!=null)synchronized(tracker){
            int hits=tracker.total();
            burst.setText(hits==0?"Bursts":"Bursts "+hits);
            if(!scanning&&tracker.hop&&tracker.smart)status=(tracker.preferred<0?"1:1":a.mhz(tracker.centers[tracker.preferred])+" ×"+tracker.weight)+"  ·  "+status;
        }
        status=(a.field.parallel?"PAR  ·  ":"HOP  ·  ")+status;
        info.setText(a.autoGain?"AGC "+a.gainTitle()+"  ·  "+status:status);
        phone.setText(a.batteryText+"  ·  "+a.meter.label());
        shot.setAlpha(ready()?1f:.42f);mark.setAlpha(ready()?1f:.42f);
        for(Gauge g:gauges)g.invalidate();
    }
    final class Gauge extends View {
        final int slot;
        final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        final RectF r=new RectF();
        final Path path=new Path();
        Gauge(int n){
            super(a);slot=n;setContentDescription("Slot "+(char)('A'+n));
            if(flags[12])setOnClickListener(v->{if(slots!=null)zoom(focus==slot?-1:slot);});
            setOnLongClickListener(v->{
                if(flags[10]&&ready()){
                    int i=slots[slot];marks[i]=Double.isNaN(marks[i])?a.bandPeak[i]:Double.NaN;
                    a.toast("Slot "+(char)('A'+slot)+(Double.isNaN(marks[i])?" cleared":" marked"));a.event("Dual mark · "+(char)('A'+slot));invalidate();
                }return true;
            });
        }
        void word(Canvas c,String text,float x,float y,int size,int color,Paint.Align align){
            p.setStyle(Paint.Style.FILL);p.setTextAlign(align);p.setTextSize(size);p.setColor(color);p.setTypeface(Typeface.MONOSPACE);c.drawText(text,x,y,p);
        }
        void arc(Canvas c,float cx,float cy,float radius,float end,int color,float width){
            r.set(cx-radius,cy-radius,cx+radius,cy+radius);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(width);p.setColor(color);c.drawArc(r,140,end,false,p);
        }
        @Override protected void onDraw(Canvas c){
            float unit=getWidth()/344f;c.scale(unit,unit);float h=getHeight()/unit;
            int i=slots==null?-1:slots[slot];boolean valid=i>=0&&a.seen[i]>0;
            boolean high=valid&&flags[3]&&best()==i;
            int accent=slot==0?a.mint():Skin.second[a.theme];
            float radius=a.theme==1?18:8;
            r.set(1,1,343,h-1);p.setColor(high?Skin.mix(a.panel,accent,.055f):a.panel);p.setStyle(Paint.Style.FILL);c.drawRoundRect(r,radius,radius,p);
            p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(high?1.6f:1);p.setColor(high?accent:a.line);c.drawRoundRect(r,radius,radius,p);
            if(i<0){word(c,"SELECTING TOP "+gauges.length,172,h/2,14,a.dim,Paint.Align.CENTER);return;}
            double db=a.bandPeak[i];
            word(c,(char)('A'+slot)+"  "+a.mhz(a.SCAN_KHZ[i])+" MHz",14,24,16,accent,Paint.Align.LEFT);
            String state=!valid?"WAIT":String.format(Locale.US,"%.1fs",Math.max(0,now-a.seen[i])/1000.);
            word(c,(valid&&clips[i]?"CLIP  ":high?"TOP  ":"")+state,330,24,12,valid&&clips[i]?0xffff938b:high?accent:a.dim,Paint.Align.RIGHT);
            if(valid&&a.bursts!=null&&h>175)synchronized(a.bursts){
                Bursts.Band channel=a.bursts.bands[i];
                if(channel.total>0){
                    long age=(now-channel.events.peek().at)/1000;
                    word(c,channel.total+" bursts   "+Math.max(0,age)+"s ago",330,44,11,accent,Paint.Align.RIGHT);
                }
            }
            boolean big=focus>=0&&h>365;
            float y=big?h*.35f:h*.51f,x=big?172:76;
            float rad=big?103:Math.max(23,Math.min(55,(h-66)*.47f));
            float value=valid?(float)Math.max(0,Math.min(1,1+db/100)):0;
            arc(c,x,y,rad,260,a.line,5);arc(c,x,y,rad,260*value,accent,5);
            for(int n=0;n<=40;n++)arcTick(c,x,y,rad,n,n<=value*40&&valid?accent:a.line);
            word(c,valid?a.plot.fmt(db):"—",x,y+4,big?40:rad<39?16:21,a.ink,Paint.Align.CENTER);
            word(c,a.units(),x,y+(big?32:19),11,a.dim,Paint.Align.CENTER);
            float start=big?25:151,base=big?h*.68f:y-13;
            word(c,a.choices[a.scanWidth[i]],start,base-11,12,a.dim,Paint.Align.LEFT);
            for(int n=0;n<34;n++){
                float xx=start+(321-start)*n/34;
                p.setColor(valid&&n<value*34?accent:a.line);c.drawRect(xx,base,xx+(321-start)/34-1,base+14,p);
            }
            if(flags[5]&&valid){
                double sum=0;for(double level:a.huntStats.history[i])sum+=Math.pow(10,level/10);
                word(c,"AVG "+a.plot.fmt(10*Math.log10(sum/a.huntStats.history[i].size()))+"  PK "+a.plot.fmt(a.huntStats.peaks[i]),start,base+33,12,a.ink,Paint.Align.LEFT);
            }
            if(valid&&!Double.isNaN(marks[i]))word(c,String.format(Locale.US,"Δ %+.1f dB",db-marks[i]),15,h-12,12,a.gold,Paint.Align.LEFT);
            else word(c,flags[10]?"Hold to mark":"RF LEVEL",15,h-12,11,a.dim,Paint.Align.LEFT);
            if(valid&&!a.lean()&&a.studio.get("mini",1)==1){
                path.reset();float[] trace=a.field.dual[slot];
                for(int j=0;j<trace.length;j++){
                    float height=Math.max(8,Math.min(72,h-base-55));
                    float px=150+j*.94f,py=h-10-height*Spectrum.display(trace[j],a.zoom);
                    if(j==0)path.moveTo(px,py);else path.lineTo(px,py);
                }
                p.setColor(accent);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.25f);c.drawPath(path,p);
            }else if(flags[4]&&valid&&!a.lean()){
                int k=0;path.reset();
                for(double z:a.huntStats.history[i]){
                    float tx=151+k++*7.5f,ty=h-9-(float)Math.max(0,Math.min(22,11+(z-db)*1.3));
                    if(k==1)path.moveTo(tx,ty);else path.lineTo(tx,ty);
                }
                p.setColor(accent);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.4f);c.drawPath(path,p);
            }else word(c,"× "+a.observed[i],328,h-12,11,a.dim,Paint.Align.RIGHT);
        }
        void arcTick(Canvas c,float x,float y,float rad,int n,int color){
            double angle=Math.toRadians(140+n*6.5);float dx=(float)Math.cos(angle),dy=(float)Math.sin(angle);
            float b=rad+(n%5==0?10:7);p.setColor(color);p.setStrokeWidth(1.3f);
            c.drawLine(x+dx*(rad+4),y+dy*(rad+4),x+dx*b,y+dy*b,p);
        }
    }
}
