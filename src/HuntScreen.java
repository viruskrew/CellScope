package app.cookietools.cellscope;

import android.app.Dialog;
import android.graphics.*;
import android.os.SystemClock;
import android.text.TextUtils;
import android.text.TextPaint;
import android.view.*;
import android.widget.*;
import java.util.*;

/** One overlay per running plan. Back and Home dismiss only the overlay. */
final class HuntScreen extends Dialog {
    final Scope app;
    final LinearLayout root;
    final TextView summary,notice;
    final ListView list;
    final Button[] tabs=new Button[4];
    final Button filter,pace;Button multi;
    final Set<String> stars,pins;
    final Rows rows=new Rows();
    List<Integer> order=Collections.emptyList();
    int sort;
    Button stop,home,capture,bands;
    org.json.JSONObject record;
    boolean stopped;
    long ended;
    void review(){
        stopped=true;ended=now();root.removeCallbacks(tick);
        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        stop.setText("New Hunt");stop.setTextColor(app.mint());home.setText("Home");
        if(record==null)capture.setVisibility(View.GONE);pace.setVisibility(View.GONE);bands.setVisibility(View.GONE);
        refresh(true);
    }
    boolean favorites,touching,scrolling;
    long settle,sorted;
    final Runnable tick=new Runnable(){
        public void run(){
            if(!isShowing()||app.scanner!=HuntScreen.this)return;
            if(stopped)return;refresh(false);
            root.postDelayed(this,180);
        }
    };
    HuntScreen(Scope a){
        super(a,android.R.style.Theme_Material_NoActionBar);
        app=a;
        getWindow().setStatusBarColor(a.bg);
        getWindow().setNavigationBarColor(a.bg);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        stars=a.multi.stars(a);
        pins=new HashSet<>(a.pref().getStringSet("huntPins",Collections.emptySet()));
        sort=a.options.sort?a.pref().getInt("huntSort",3):0;
        root=a.column();root.setBackgroundColor(a.bg);
        root.setPadding(a.dp(6),a.dp(6),a.dp(6),a.dp(7));
        LinearLayout top=a.row();
        top.addView(new Skin.Avatar(a,a.theme),a.dp(38),a.dp(38));
        TextView title=a.text("HUNT SCANNER",17,a.ink);
        title.setTypeface(Skin.font(a.theme));a.put(top,title,2.5f,44);
        filter=a.btn("★ All",()->{favorites=!favorites;refresh(true);});
        if(a.options.stars)a.put(top,filter,1,38);
        bands=a.btn("Bands",a::bandManager);a.put(top,bands,1,38);
        root.addView(top);
        summary=a.text("",12,a.mint());summary.setTypeface(Typeface.MONOSPACE);summary.setSingleLine();summary.setAutoSizeTextTypeUniformWithConfiguration(9,12,1,2);
        root.addView(summary,-1,a.dp(30));
        LinearLayout sorts=a.row();
        String[] names={a.options.mode==0?"Live ↓":a.options.mode==1?"Smart ↓":"Fixed","MHz","Name","Bursts ↓"};
        for(int k=0;k<4;k++){
            int id=k;
            tabs[k]=a.btn(names[k],()->{
                sort=id;a.burstRank=id==3;a.updateTopList();a.controls();a.pref().edit().putInt("huntSort",id).apply();refresh(true);
            });
            tabs[k].setMaxLines(1);a.put(sorts,tabs[k],1,37);
        }
        if(a.options.sort)root.addView(sorts);
        notice=a.text("",12,a.dim);notice.setSingleLine();notice.setAutoSizeTextTypeUniformWithConfiguration(9,12,1,2);
        root.addView(notice,-1,a.dp(31));
        FrameLayout content=new FrameLayout(a);
        list=new ListView(a);
        list.setDivider(null);list.setSelector(android.R.color.transparent);
        list.setAdapter(rows);
        list.setOnScrollListener(new AbsListView.OnScrollListener(){
            public void onScroll(AbsListView v,int first,int count,int total){}
            public void onScrollStateChanged(AbsListView v,int state){
                scrolling=state!=SCROLL_STATE_IDLE;settle=now()+3000;
            }
        });
        TextView empty=a.text("No favorites in this scan\nTap ★ Favs to show all bands",15,a.dim);
        content.addView(list,-1,-1);content.addView(empty,-1,-1);list.setEmptyView(empty);
        root.addView(content,new LinearLayout.LayoutParams(-1,0,1));
        a.gap(root,5);
        LinearLayout tools=a.row();
        pace=a.btn("",()->{
            a.speed=(a.speed+1)%3;a.pref().edit().putInt("huntSpeed",a.speed).apply();
            updatePace();
            a.event("Scan speed · "+HuntStats.SPEED[a.speed]);a.toast(HuntStats.SPEED[a.speed]+" · "+HuntStats.WINDOWS[a.speed]+" ms per band + tuning");
        });
        updatePace();
        if(a.options.speed)a.put(tools,pace,1.2f,42);
        if(a.options.peaks)a.put(tools,a.btn("Reset",this::resetMenu),1.2f,42);
        capture=a.btn("Capture",a::capture);if(a.options.capture)a.put(tools,capture,1,42);
        root.addView(tools);a.gap(root,6);
        LinearLayout nav=a.row();
        stop=a.btn("Stop Hunt",()->{if(stopped){dismiss();a.startPlan(a.plan);}else a.finishHunt();});stop.setTextColor(0xffff9299);
        home=a.btn("Home  ·  Top 3",()->{dismiss();if(a.full)a.expand();});
        home.setTextColor(a.bg);home.setBackground(a.shape(a.mint(),a.mint()));
        a.put(nav,stop,1,47);
        if(a.multi.opt[0]){
            multi=a.btn("",()->a.multi.open(a,true));updateSlots();a.put(nav,multi,1,47);
        }
        a.put(nav,home,1.27f,47);root.addView(nav);
        setContentView(root);
        setOnDismissListener(d->{root.removeCallbacks(tick);if(a.scanner==this)a.scanner=null;});
        refresh(true);
    }
    @Override protected void onStart(){super.onStart();root.post(tick);}
    @Override public boolean dispatchTouchEvent(MotionEvent e){
        int action=e.getActionMasked();
        if(action==MotionEvent.ACTION_DOWN)touching=true;
        if(action==MotionEvent.ACTION_CANCEL||action==MotionEvent.ACTION_UP){
            touching=false;settle=now()+3000;
        }
        return super.dispatchTouchEvent(e);
    }
    long now(){return SystemClock.elapsedRealtime();}
    void updatePace(){pace.setText("↻ "+HuntStats.SPEED[app.speed]);}
    void redraw(){for(int i=0;i<list.getChildCount();i++)((Cell)list.getChildAt(i)).paintState();}
    void refresh(boolean force){
        Scope a=app;
        int count=0;for(long t:a.seen)if(t>0)count++;
        summary.setText(String.format(Locale.US,"● SCAN  %d/%d  ·  %s MHz  ·  %.1f MB/s",count,a.observed.length,a.mhz(a.receiverCenter.get()),a.usbRate));
        if(stopped)summary.setText("STOPPED   ·   "+count+" / "+a.observed.length+" bands   ·   Tap for Live");
        boolean warning=a.options.alerts&&now()<a.alertUntil;
        String info=a.autoGain?"AUTO · "+a.gainTitle():"Tap a band for Live";
        if(a.options.favorites)info+="  ·  ★ only";
        if(a.options.alerts)info+="  ·  Alert "+a.options.threshold+" dBFS";
        if(a.options.autoStop)info+="  ·  Stop "+a.countdown();
        if(!a.options.alerts&&!a.options.autoStop&&!a.options.favorites){
            if(a.options.stars)info+="   ·   ★ Favorite";
            if(a.options.pins)info+="   ·   Pin to top";
        }
        if(sort==3)info=(a.autoGain?"AUTO  ·  ":"")+"Best rise ≥ "+a.huntLog.trigger+" dB   ·   Tap a band for Live";
        else if(stopped)info="Results held   ·   New Hunt clears readings";
        notice.setText(warning?a.alertText:info);
        notice.setTextColor(warning?a.gold:a.dim);
        if(force){
            filter.setText(favorites?"★ Favs":"☆ All");filter.setTextColor(favorites?a.gold:a.ink);
            for(int i=0;i<4;i++){
                tabs[i].setTextColor(i==sort?a.bg:a.dim);
                tabs[i].setBackground(a.shape(i==sort?a.mint():a.panel,i==sort?a.mint():a.line));
            }
        }
        if(force||(!touching&&!scrolling&&now()>settle&&now()-sorted>=900)){
            List<Integer> next=a.huntStats.order(sort,favorites,stars,a.options.pins?pins:Collections.emptySet(),a.bandPeak,a.options.mode);
            if(sort==3)next.sort(a.huntLog::compare);
            if(force||!order.equals(next)){order=next;rows.notifyDataSetChanged();}
            if(force)list.setSelection(0);
            sorted=now();
        }
        redraw();
    }
    void discardRecord(){if(stopped){record=null;capture.setVisibility(View.GONE);}}
    void resetMenu(){
        Scope a=app;
        LinearLayout box=a.sheet("Reset Hunt","Your saved captures stay in Library");
        a.block(box,"Reset peaks","Clear bursts and peaks. Keep current levels and trends.").setOnClickListener(v->{
            a.closeSheet(box);discardRecord();a.huntStats.resetPeaks();a.huntLog=new HuntBursts(a.plan.centers.length,a.huntLog.trigger);a.updateTopList();a.controls();refresh(true);a.event("Hunt peaks reset");redraw();
        });
        a.block(box,"Clear results","Clear levels, trends, bursts and Top 3.").setOnClickListener(v->a.confirm("Clear current Hunt results?",()->{
            a.closeSheet(box);discardRecord();a.resetReadings();refresh(true);
        }));
        a.showSheet(box,"Done",()->{});
    }
    void updateSlots(){
        if(multi!=null)multi.setText("Dual"+(app.options.stars?" "+Math.min(2,stars.size())+"/2":""));
    }
    void toggle(int index,boolean pin){
        Set<String> set=pin?pins:stars;
        String key=app.huntStats.key(index);
        if(!pin&&!set.contains(key)&&set.size()>=2){
            LinearLayout pick=app.sheet("Favorites full","Replace a star or cancel to keep both");
            for(String old:stars){
                LinearLayout row=app.block(pick,app.mhz(Integer.parseInt(old))+" MHz","Replace with "+app.mhz(Integer.parseInt(key))+" MHz");
                row.setOnClickListener(v->{
                    app.closeSheet(pick);
                    if(stars.size()>2){app.toast("Remove extra old favorites first");return;}
                    ArrayList<String> ordered=new ArrayList<>(stars);ordered.set(ordered.indexOf(old),key);
                    stars.clear();stars.addAll(ordered);saveStars();refresh(true);redraw();
                });
            }
            app.showSheet(pick,"Done",()->{});return;
        }
        if(!set.remove(key))set.add(key);
        if(!pin)saveStars();
        app.event((pin?"Pin":"Favorite")+(set.contains(key)?" added":" removed"));
        app.pref().edit().putStringSet(pin?"huntPins":"huntStars",new HashSet<>(set)).apply();
        if(pin||favorites)refresh(true);else redraw();
    }
    void saveStars(){
        app.pref().edit().putString("starOrder",String.join(",",stars)).putStringSet("huntStars",new HashSet<>(stars)).apply();
        updateSlots();
    }
    final class Rows extends BaseAdapter {
        public int getCount(){return order.size();}
        public Integer getItem(int position){return order.get(position);}
        public long getItemId(int position){return app.plan.centers[getItem(position)];}
        public boolean hasStableIds(){return true;}
        public View getView(int position,View reuse,ViewGroup parent){
            Cell cell=reuse==null?new Cell():(Cell)reuse;
            cell.getLayoutParams().height=app.dp(sort==3?130:108);
            cell.index=order.get(position);cell.rank=position+1;cell.paintState();return cell;
        }
    }
    final class Cell extends LinearLayout {
        int index,rank;
        final Chart chart=new Chart();
        final Button star,pin;
        Cell(){
            super(app);
            setOrientation(HORIZONTAL);setGravity(Gravity.CENTER_VERTICAL);
            setLayoutParams(new AbsListView.LayoutParams(-1,app.dp(sort==3?130:108)));
            setPadding(app.dp(3),app.dp(2),app.dp(3),app.dp(4));
            LinearLayout tile=app.row();tile.setBackground(app.shape(app.panel,app.line));
            addView(tile,-1,-1);
            chart.setOnClickListener(v->app.follow(index));
            tile.addView(chart,new LinearLayout.LayoutParams(0,-1,1));
            LinearLayout side=app.column();side.setPadding(0,app.dp(4),app.dp(4),app.dp(4));
            star=app.btn("☆",()->toggle(index,false));star.setTextSize(23);star.setTextColor(app.dim);
            pin=app.btn("Pin",()->toggle(index,true));pin.setTextSize(10);pin.setTextColor(app.dim);
            side.addView(star,-1,app.dp(45));app.gap(side,4);side.addView(pin,-1,app.dp(45));
            if(!app.options.stars)star.setVisibility(GONE);
            if(!app.options.pins)pin.setVisibility(GONE);
            side.setGravity(Gravity.CENTER);
            if(app.options.stars||app.options.pins)tile.addView(side,app.dp(48),-1);
        }
        void paintState(){
            if(index>=app.plan.centers.length)return;
            String k=app.huntStats.key(index);
            boolean fav=stars.contains(k),fixed=pins.contains(k);
            String badge=fav?"★"+(app.multi.opt[0]&&new ArrayList<>(stars).indexOf(k)<2?" "+(char)('A'+new ArrayList<>(stars).indexOf(k)):""):"☆";
            if(!star.getText().toString().equals(badge)){
                star.setTextSize(fav?13:19);star.setText(badge);star.setTextColor(fav?app.gold:app.dim);
            }
            if(!pin.getText().toString().equals(fixed?"Unpin":"Pin")){
                pin.setText(fixed?"Unpin":"Pin");pin.setTextColor(fixed?app.mint():app.dim);
            }
            star.setContentDescription((fav?"Unfavorite ":"Favorite ")+app.plan.names[index]);
            chart.setContentDescription(app.plan.names[index]+" "+app.mhz(app.plan.centers[index])+" MHz, open Live");
            chart.invalidate();
        }
        final class Chart extends View {
            final TextPaint p=new TextPaint(Paint.ANTI_ALIAS_FLAG);
            final Path path=new Path();
            Chart(){super(app);}
            void label(Canvas c,String text,float x,float y,float size,int color,boolean right){
                p.setColor(color);p.setTextSize(size);p.setTextAlign(right?Paint.Align.RIGHT:Paint.Align.LEFT);
                c.drawText(text,x,y,p);
            }
            @Override protected void onDraw(Canvas c){
                Scope a=app;int i=index;
                if(i>=a.plan.centers.length)return;
                c.scale(getWidth()/292f,getHeight()/(sort==3?124f:102f));
                boolean current=!stopped&&a.receiverCenter!=null&&a.receiverCenter.get()==a.plan.centers[i];
                boolean ready=a.seen[i]>0;
                int accent=current?a.mint():Skin.second[a.theme];
                p.setStyle(Paint.Style.FILL);p.setColor(current?a.mint():a.line);
                c.drawRoundRect(3,12,6,90,2,2,p);
                p.setTypeface(Skin.font(a.theme));
                label(c,String.format(Locale.US,"%02d",rank),13,21,12,accent,false);
                p.setTextSize(14);
                String title=TextUtils.ellipsize(a.plan.names[i],p,154,TextUtils.TruncateAt.END).toString();
                label(c,title,40,21,14,a.ink,false);
                String age=ready?String.format(Locale.US,"%.1fs",((stopped?ended:now())-a.seen[i])/1000.0):stopped?"—":"WAIT";
                label(c,current?"● SCAN  "+(ready?age:""):age,285,21,11,current?accent:a.dim,true);
                label(c,a.mhz(a.plan.centers[i])+" MHz",13,46,17,a.ink,false);
                ArrayDeque<Double> h=a.huntStats.history[i];
                double db=h.isEmpty()?-140:h.getLast();
                label(c,ready?a.plot.fmt(db)+" "+a.units():"— dBFS",285,46,17,accent,true);
                int n=(int)Math.round(Math.min(1,Math.max(0,1+db/100))*54);
                for(int j=0;j<54;j++){
                    p.setColor(j<n?Skin.mix(a.mint(),Skin.second[a.theme],j/54f):a.line);
                    c.drawRoundRect(13+5.05f*j,54,16.8f+5.05f*j,64,1,1,p);
                }
                label(c,a.choices[a.plan.spans[i]],13,86,11,a.dim,false);
                if(sort==3){
                    HuntBursts.Hit hit=a.huntLog.hits[i];
                    String line;
                    if(hit.count>0){
                        String time=android.text.format.DateFormat.format("HH:mm:ss",System.currentTimeMillis()-(now()-hit.time)).toString();
                        line="+"+a.plot.fmt(hit.rise)+" dB   ·   "+time+"   ·   "+hit.count+(hit.count==1?" hit":" hits");
                        if(hit.gain>=0)line+="   ·   "+AutoGain.NAMES[hit.gain];
                    }else{
                        Bursts.Band bg=hit.background[a.autoGain?a.rangeIndex()+1:0];
                        line=stopped?"No burst":bg==null||bg.n<3?"Learning "+(bg==null?0:bg.n)+"/3":"Listening";
                    }
                    if(hit.clips>0)line+="   ·   CLIP "+hit.clips;
                    p.setTextSize(12);
                    label(c,TextUtils.ellipsize(line,p,271,TextUtils.TruncateAt.END).toString(),13,114,12,hit.count>0?a.gold:a.dim,false);
                }
                double peak=a.huntStats.peaks[i];
                if(a.options.peaks)label(c,"PK "+(Double.isFinite(peak)?a.plot.fmt(peak):"—"),72,86,11,a.gold,false);
                if(a.options.trend&&h.size()>1){
                    double lo=Collections.min(h)-.5,hi=Collections.max(h)+.5;
                    path.reset();int j=0;double prev=0;
                    for(double sample:h){
                        float x=145+j*78f/(h.size()-1),y=92-(float)((sample-lo)*20/(hi-lo));
                        if(j==0)path.moveTo(x,y);else path.lineTo(x,y);
                        if(j==h.size()-2)prev=sample;j++;
                    }
                    p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.6f);p.setColor(accent);c.drawPath(path,p);
                    p.setStyle(Paint.Style.FILL);
                    label(c,String.format(Locale.US,"%+.1f dB",db-prev),285,86,11,db>=prev?a.mint():a.dim,true);
                }
            }
        }
    }
}
