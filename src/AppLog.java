package app.cookietools.cellscope;

import android.content.SharedPreferences;
import android.widget.*;
import java.text.SimpleDateFormat;
import java.util.*;

final class AppLog {
    static void migrate(Scope a){
        SharedPreferences p=store(a);
        String rows=p.getString("entries","");
        String kept=EventRows.limit(rows,EventRows.MAX);
        if(!rows.equals(kept))p.edit().putString("entries",kept).apply();
    }
    static SharedPreferences store(Scope a){return a.getSharedPreferences("local_events",0);}
    static String stamp(){return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss Z",Locale.US).format(new Date());}
    static void add(Scope a,String message){
        SharedPreferences p=store(a);
        if(!p.getBoolean("enabled",true))return;
        String rows=EventRows.append(p.getString("entries",""),stamp(),message);
        p.edit().putString("entries",rows).apply();
    }
    static void render(Scope a,LinearLayout log,String rows){
        log.removeAllViews();
        String[] entries=rows.isEmpty()?new String[0]:rows.split("\n");
        a.header(log,"LATEST FIRST",entries.length+" / "+EventRows.MAX+" events");
        if(entries.length==0){
            a.gap(log,12);log.addView(a.words("No recorded events yet.",14,a.dim));return;
        }
        String group="";
        for(String entry:entries){
            if(entry.length()<=27)continue;
            String date=entry.substring(0,10),zone=entry.substring(20,25);
            if(!group.equals(date+zone)){
                group=date+zone;
                a.gap(log,6);
                LinearLayout heading=a.row();heading.setBackgroundColor(a.panel);
                heading.setPadding(a.dp(7),a.dp(5),a.dp(7),a.dp(5));
                heading.addView(a.words(date,13,a.ink),new LinearLayout.LayoutParams(0,-2,1));
                heading.addView(a.words("UTC"+zone.substring(0,3)+":"+zone.substring(3),12,a.dim));
                log.addView(heading);a.gap(log,4);
            }
            LinearLayout line=a.row();
            line.setGravity(android.view.Gravity.TOP);
            line.setPadding(a.dp(5),a.dp(4),a.dp(4),a.dp(4));
            TextView time=a.words(entry.substring(11,19),12,a.mint());
            time.setTypeface(android.graphics.Typeface.MONOSPACE);
            time.setPadding(0,a.dp(1),a.dp(12),0);
            line.addView(time);
            String message=entry.substring(27);
            line.addView(a.words(message,13,message.contains("error")?0xffff938b:a.ink),new LinearLayout.LayoutParams(0,-2,1));
            log.addView(line);
        }
    }
    static void show(Scope a){
        SharedPreferences p=store(a);
        LinearLayout box=a.sheet("App log","Local history  ·  Oldest replaced at 100");
        Switch enabled=a.option(box,"Record events","Turning this off keeps existing entries.",p.getBoolean("enabled",true));
        enabled.setOnCheckedChangeListener((v,on)->{
            ((Runnable)v.getTag()).run();
            p.edit().putBoolean("enabled",on).apply();
        });
        LinearLayout actions=a.row();
        Button export=a.btn("Export log",()->{
            String data=p.getString("entries","");
            if(data.isEmpty()){a.toast("No events to export");return;}
            a.chosenData="CellScope · Local time with UTC offset · Latest first\n"+data;
            a.chooseFile(47,"text/plain","CellScope-log-"+System.currentTimeMillis()+".txt");
        });
        Button clear=a.btn("Clear log",()->a.confirm("Erase all app events on this phone? Captures and exported files will stay.",()->{
            p.edit().remove("entries").apply();
        }));
        clear.setTextColor(0xffff938b);
        a.put(actions,export,1,44);a.put(actions,clear,1,44);box.addView(actions);
        a.gap(box,14);
        LinearLayout log=a.column();box.addView(log);
        Runnable refresh=()->{
            String rows=p.getString("entries","");
            export.setEnabled(!rows.isEmpty());clear.setEnabled(!rows.isEmpty());
            export.setAlpha(rows.isEmpty()?.45f:1f);clear.setAlpha(rows.isEmpty()?.45f:1f);
            render(a,log,rows);
        };
        refresh.run();
        a.showSheet(box,"Done",a::settings);
        SharedPreferences.OnSharedPreferenceChangeListener listener=(prefs,key)->{
            if("entries".equals(key))refresh.run();
        };
        p.registerOnSharedPreferenceChangeListener(listener);
        ((android.app.Dialog)box.getTag()).setOnDismissListener(d->p.unregisterOnSharedPreferenceChangeListener(listener));
    }
}
