package app.cookietools.cellscope;

import android.widget.*;
import android.app.Dialog;
import org.json.*;
import java.io.*;
import java.util.*;
import java.nio.charset.StandardCharsets;

final class CaptureTools {
    private final Scope a;
    CaptureTools(Scope a){this.a=a;}
    static String kind(JSONObject o){
        if(o.optBoolean("multi"))return o.optJSONArray("selected").length()==2?"Dual":"Archived scan";
        return o.optBoolean("hunt")?"Hunt":"Live";
    }
    static String label(JSONObject o){
        String name=o.optString("label","").trim();
        return name.isEmpty()?kind(o):name;
    }
    void actions(LinearLayout box,JSONObject record,File file){
        Options33 flags=a.options;
        if(!flags.rename&&!flags.csv&&!flags.compare)return;
        LinearLayout row=a.row();
        if(flags.rename)a.put(row,a.btn("Rename",()->rename(box,record,file)),1,42);
        if(flags.compare)a.put(row,a.btn("Compare",()->choose(box,record,file)),1,42);
        if(flags.csv)a.put(row,a.btn("Export CSV",()->{
            a.chosenData=csv(record);
            a.chooseFile(46,"text/csv","CellScope-"+record.optLong("time")+".csv");
        }),1.15f,42);
        box.addView(row);a.gap(box,8);
    }
    void rename(LinearLayout origin,JSONObject o,File file){
        LinearLayout box=a.sheet("Rename capture","Blank restores the original title");
        EditText name=a.input("Measurement name",o.optString("label",""),48);
        box.addView(name,-1,a.dp(46));
        a.showSheet(box,"Save",()->{
            android.util.AtomicFile dest=new android.util.AtomicFile(file);
            FileOutputStream out=null;
            try{
                JSONObject updated=new JSONObject(o.toString());
                updated.put("label",name.getText().toString().trim());
                out=dest.startWrite();out.write(updated.toString().getBytes(StandardCharsets.UTF_8));
                dest.finishWrite(out);a.event("Capture renamed");
                a.closeSheet(origin);a.preview(updated,file);
            }catch(Exception e){if(out!=null)dest.failWrite(out);a.toast("Rename failed");}
        });
    }
    void choose(LinearLayout origin,JSONObject first,File file){
        LinearLayout box=a.sheet("Compare with",label(first)+"  ·  "+a.captureDate(first.optLong("time")));
        File[] files=a.captureDir().listFiles((dir,name)->name.endsWith(".json"));
        int count=0;
        if(files!=null){
            Arrays.sort(files,Collections.reverseOrder());
            for(File f:files){
                if(f.equals(file))continue;
                try{
                    JSONObject other=new JSONObject(new String(java.nio.file.Files.readAllBytes(f.toPath()),StandardCharsets.UTF_8));
                    if(first.optBoolean("hunt")!=other.optBoolean("hunt"))continue;
                    count++;
                    LinearLayout item=a.block(box,label(other)+" · "+(other.optBoolean("multi")?a.multiCenters(other):a.mhz(other.getInt("center"))+" MHz"),a.captureDate(other.getLong("time")));
                    item.setOnClickListener(v->{a.closeSheet(box);compare(origin,first,file,other,f);});
                }catch(Exception ignored){}
            }
        }
        if(count==0)a.block(box,"One more capture needed","Save a second "+(first.optBoolean("hunt")?"Hunt":"Live")+" measurement.");
        a.showSheet(box,"Done",()->{});
    }
    String delta(double x,double y){
        return String.format(Locale.US,"%.1f → %.1f dBFS     %+.1f dB",x,y,y-x);
    }
    void compare(LinearLayout origin,JSONObject x,File first,JSONObject y,File second){
        a.event(kind(x)+" comparison opened");
        LinearLayout box=a.sheet("Compare","Change from A to B");
        for(JSONObject o:new JSONObject[]{x,y}){
            a.block(box,(o==x?"A  ·  ":"B  ·  ")+label(o),a.captureDate(o.optLong("time"))+"\n"+
                (o.optBoolean("multi")?a.multiCenters(o):a.mhz(o.optInt("center"))+" MHz  /  "+a.choices[o.optInt("span")])+"  ·  LNA "+8*o.optInt("lna")+"  VGA "+2*o.optInt("gain")+"  AMP "+(o.optInt("ampOn")==1?"on":"off"));
        }
        boolean hunt=x.optBoolean("hunt");
        boolean caution=false;
        if(x.optBoolean("smartGain")||y.optBoolean("smartGain"))a.block(box,"AUTO reference","Auto levels are estimates at Standard gain. Compare with Standard or Auto.");
        for(String k:new String[]{"lna","gain","ampOn"})caution|=x.optInt(k)!=y.optInt(k);
        if(hunt)caution|=x.optInt("huntSpeed",1)!=y.optInt("huntSpeed",1);
        else caution|=x.optInt("center")!=y.optInt("center")||x.optInt("span")!=y.optInt("span");
        if(caution||x.optBoolean("clip")||y.optBoolean("clip"))
            box.addView(a.words("Different settings or clipping. Treat changes as approximate.",13,a.gold));
        if(!hunt){
            JSONArray ta=x.optJSONArray("trend"),tb=y.optJSONArray("trend");
            if(ta!=null&&tb!=null&&ta.length()>1&&tb.length()>1){
                box.addView(new PairChart(a,x,y,false),-1,a.dp(140));a.gap(box,6);
            }else box.addView(a.words("Trend needs two readings in each capture.",12,a.dim));
            JSONArray sa=x.optJSONArray("spectrum"),sb=y.optJSONArray("spectrum");
            if(sa==null||sb==null||sa.length()!=192||sb.length()!=192)
                box.addView(a.words("Spectrum unavailable. Save two new Live captures.",12,a.dim));
            else if(x.optInt("center")!=y.optInt("center")||x.optInt("span")!=y.optInt("span"))
                box.addView(a.words("Spectrum needs the same center and span.",12,a.dim));
            else{
                box.addView(new PairChart(a,x,y,true),-1,a.dp(140));a.gap(box,6);
            }
            String[] keys={"db","avg","peak"},labels={"Level","Average","Peak"};
            for(int i=0;i<keys.length;i++)a.block(box,labels[i],delta(x.optDouble(keys[i]),y.optDouble(keys[i])));
        }else{
            JSONArray left=x.optJSONArray("selected"),right=y.optJSONArray("selected");
            int matched=0;
            for(int i=0;i<left.length();i++){
                JSONArray l=left.optJSONArray(i);
                for(int j=0;j<right.length();j++){
                    JSONArray r=right.optJSONArray(j);
                    if(l.optInt(0)!=r.optInt(0)||l.optInt(1)!=r.optInt(1)||l.isNull(2)||r.isNull(2))continue;
                    matched++;
                    LinearLayout card=a.block(box,a.mhz(l.optInt(0))+" MHz  /  "+a.choices[l.optInt(1)],delta(l.optDouble(2),r.optDouble(2)));
                    LinearLayout body=(LinearLayout)card.getChildAt(0);
                    for(int n=0;n<2;n++){
                        int color=n==0?a.mint():a.gold;
                        float fraction=(float)Math.max(0,Math.min(1,1+(n==0?l:r).optDouble(2)/100));
                        LinearLayout bar=a.row();
                        bar.addView(a.words(n==0?"A":"B",11,color),a.dp(19),-2);
                        LinearLayout track=a.row();track.setGravity(android.view.Gravity.START);track.setBackgroundColor(a.line);track.setWeightSum(1);
                        android.view.View fill=new android.view.View(a);fill.setBackgroundColor(color);
                        track.addView(fill,new LinearLayout.LayoutParams(0,-1,fraction));
                        bar.setGravity(android.view.Gravity.CENTER_VERTICAL);
                        bar.addView(track,new LinearLayout.LayoutParams(0,a.dp(5),1));body.addView(bar);
                    }
                    break;
                }
            }
            box.addView(a.words(matched+" matching readings. Both center and span must match.",13,a.dim));
        }
        LinearLayout remove=a.row();
        for(int i=0;i<2;i++){
            String id=i==0?"A":"B";File target=i==0?first:second;
            String date=a.captureDate((i==0?x:y).optLong("time"));
            Button button=a.btn("Delete "+id,()->a.confirm("Delete "+id+" · "+kind(id.equals("A")?x:y)+" ("+date+") from Library? The other record, Pictures and exports stay.",()->{
                if(a.eraseCapture(target)){a.closeSheet(box);a.closeSheet(origin);a.library();}
            }));
            button.setTextColor(0xffff938b);a.put(remove,button,1,42);
        }
        a.gap(box,8);box.addView(remove);
        a.showSheet(box,"Done",()->{});
    }
    static String number(double value){return Double.isFinite(value)?String.format(Locale.US,"%.4f",value):"";}
    static String csv(JSONObject o){
        StringBuilder s=new StringBuilder("name,time_ms,mode,center_kHz,span_kHz,lna_dB,vga_dB,amp,band,level_dBFS,average_dBFS,peak_dBFS,age_ms,smoothed_dBFS\r\n");
        int[] widths={250,500,1000,2000,4000,6000,8000,10000,12000,16000};
        if(o.optBoolean("smartGain")){
            String header=s.toString().replace("_dBFS","_estimated_standard_dBFS").replace("lna_dB,vga_dB,amp,","last_lna_dB,last_vga_dB,last_amp,");
            s=new StringBuilder(header);
        }
        boolean hunt=o.optBoolean("hunt");
        String common=ScanRules.csvField(label(o))+","+o.optLong("time")+","+kind(o)+",";
        String gain=","+8*o.optInt("lna")+","+2*o.optInt("gain")+","+o.optInt("ampOn")+",";
        if(hunt){
            JSONArray bands=o.optJSONArray("selected");
            for(int i=0;i<bands.length();i++){
                JSONArray b=bands.optJSONArray(i);
                s.append(common).append(b.optInt(0)).append(',').append(widths[b.optInt(1)]).append(gain)
                  .append(ScanRules.csvField(b.optString(3,""))).append(',').append(number(b.optDouble(2)))
                  .append(",,").append(number(b.optDouble(4))).append(",,\r\n");
            }
        }else{
            String start=common+o.optInt("center")+","+widths[o.optInt("span")]+gain+",";
            s.append(start).append(number(o.optDouble("db"))).append(',').append(number(o.optDouble("avg")))
             .append(',').append(number(o.optDouble("peak"))).append(",,\r\n");
            JSONArray trace=o.optJSONArray("trend");
            if(trace!=null)for(int i=0;i<trace.length();i++){
                JSONArray pair=trace.optJSONArray(i);
                s.append(start).append(",,,").append(pair.optLong(0)).append(',').append(number(pair.optDouble(1))).append("\r\n");
            }
        }
        return s.toString();
    }
}
