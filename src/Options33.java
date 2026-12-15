package app.cookietools.cellscope;

import android.widget.*;
import android.view.*;
import org.json.JSONObject;

final class Options33 {
    static final String[] MODES={"Live","Smart","Fixed"};
    static final int[] TIMES={30,60,300,600,900,1800};
    static final String[] DURATION={"30 sec","1 min","5 min","10 min","15 min","30 min"};
    int mode=1,threshold=-25,time=2;
    boolean stars=true,pins=true,trend=true,peaks=true,speed=true,capture=true,sort=true;
    boolean favorites,alerts,autoStop;
    boolean compare=true,rename=true,csv=true;
    Options33(String raw){
        try{
            JSONObject o=new JSONObject(raw);
            mode=Math.max(0,Math.min(2,o.optInt("mode",1)));
            threshold=Math.max(-100,Math.min(0,o.optInt("threshold",-25)));
            time=Math.max(0,Math.min(TIMES.length-1,o.optInt("time",2)));
            stars=o.optBoolean("stars",true);pins=o.optBoolean("pins",true);
            trend=o.optBoolean("trend",true);peaks=o.optBoolean("peaks",true);
            speed=o.optBoolean("speed",true);capture=o.optBoolean("capture",true);
            sort=o.optBoolean("sort",true);favorites=stars&&o.optBoolean("favorites");
            alerts=o.optBoolean("alerts");autoStop=o.optBoolean("stop");
            compare=o.optBoolean("compare",true);rename=o.optBoolean("rename",true);csv=o.optBoolean("csv",true);
        }catch(org.json.JSONException ignored){}
    }
    String save(){
        try{
            return new JSONObject().put("mode",mode).put("threshold",threshold).put("time",time)
                .put("stars",stars).put("pins",pins).put("trend",trend).put("peaks",peaks)
                .put("speed",speed).put("capture",capture).put("sort",sort).put("favorites",favorites)
                .put("alerts",alerts).put("stop",autoStop).put("compare",compare)
                .put("rename",rename).put("csv",csv).toString();
        }catch(org.json.JSONException impossible){throw new IllegalStateException(impossible);}
    }
    void show(Scope a){
        LinearLayout box=a.sheet("Hunt & tools","Choose what appears in the scanner");
        a.header(box,"RANKING","Top 3 stays live");
        int[] modeChoice=a.chips(box,MODES,3,mode);
        box.addView(a.words("Smart moves a band up after a 3 dB lead on two full passes. Fixed keeps band order. Touch pauses automatic moves for 3 seconds.",12,a.dim));
        a.gap(box,10);
        Switch sorts=a.option(box,"Sorting controls","Show ranking, frequency and name tabs",sort);
        Switch marks=a.option(box,"Favorites","Show stars and the favorites filter",stars);
        Switch only=a.option(box,"Hunt favorites only","Scan only starred bands enabled in Bands. Applies to new scans.",favorites);
        Runnable sync=()->{
            only.setEnabled(marks.isChecked());
            ((View)only.getParent()).setVisibility(marks.isChecked()?View.VISIBLE:View.GONE);
        };
        marks.setOnCheckedChangeListener((v,x)->{((Runnable)v.getTag()).run();sync.run();});sync.run();
        Switch pinned=a.option(box,"Pin","Keep pinned rows above sorted results",pins);
        Switch chart=a.option(box,"Mini trend","Show the last 24 visits and change in dB",trend);
        Switch max=a.option(box,"Peaks","Show PK and the Hunt reset menu",peaks);
        Switch pace=a.option(box,"Speed control","Hide to keep your last scan speed",speed);
        Switch shot=a.option(box,"Hunt capture","Show Capture during Hunt",capture);
        a.header(box,"SESSION","Live and Hunt");
        Switch alert=a.option(box,"Signal alert","Warn once on crossing. Rearms 3 dB below the threshold.",alerts);
        TextView value=a.words("",14,a.mint());
        SeekBar level=new SeekBar(a);level.setMax(100);level.setProgress(threshold+100);
        Runnable update=()->value.setText("Alert at "+(level.getProgress()-100)+" dBFS");
        level.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onProgressChanged(SeekBar bar,int progress,boolean user){update.run();}
            public void onStartTrackingTouch(SeekBar bar){}
            public void onStopTrackingTouch(SeekBar bar){}
        });
        update.run();box.addView(value);box.addView(level,-1,a.dp(42));
        Switch stop=a.option(box,"Auto Stop","Stop reception after the chosen session time",autoStop);
        int[] duration=a.chips(box,DURATION,3,time);
        a.gap(box,10);a.header(box,"LIBRARY","Saved records");
        Switch cmp=a.option(box,"Compare","Compare two saved Live or Hunt records",compare);
        Switch name=a.option(box,"Rename","Give saved measurements a name",rename);
        Switch export=a.option(box,"Export CSV","Save readings through the Android file picker",csv);
        a.showSheet(box,"Apply",()->{
            boolean oldFilter=favorites;
            if(mode!=modeChoice[0])a.pref().edit().putInt("huntSort",0).apply();
            mode=modeChoice[0];stars=marks.isChecked();favorites=stars&&only.isChecked();
            pins=pinned.isChecked();trend=chart.isChecked();peaks=max.isChecked();
            sort=sorts.isChecked();speed=pace.isChecked();capture=shot.isChecked();
            alerts=alert.isChecked();threshold=level.getProgress()-100;
            autoStop=stop.isChecked();time=duration[0];compare=cmp.isChecked();
            rename=name.isChecked();csv=export.isChecked();
            a.pref().edit().putString("options33",save()).apply();
            a.applySessionOptions(oldFilter!=favorites);
        });
    }
}
