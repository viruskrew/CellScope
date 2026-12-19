package app.cookietools.cellscope;

import android.widget.*;
import android.view.*;
import android.text.*;
import java.util.*;
import org.json.*;

final class MultiSetup {
    static final String[] SOURCES={"Strongest","Favorites","Band list","Custom","Last session","From Hunt"};
    static final String[] LABEL={"Enable Dual","Remember selection","Auto Switch","Strongest highlight","Mini trend","AVG and peak","Phone info","Session timer","Sound","Vibration","Independent Mark","Capture Dual","Tap to Focus","Gain controls"};
    static final String[] HELP={"Show Dual beside Hunt and in the scanner.","Save recent slots locally. Off forgets them.","Strongest only. Repeat the full sweep every 30 seconds.","Accent the strongest measured slot.","Plot up to 24 visits instead of Dual spectrum.","Average recent power and keep the session high.","Charge, temperature and current.","Show elapsed reception time.","Use the Dual sound switch independently.","Use the selected vibration strength.","Mark one slot or all slots.","Store all slots together in Library.","Tap a meter to expand it while the other keeps scanning.","Show High, Medium, Standard and Low for all slots."};
    static final boolean[] DEFAULT={true,true,false,true,false,true,true,false,false,false,true,true,true,true};
    final boolean[] opt=DEFAULT.clone();
    int speed;
    String last="[]";
    MultiSetup(String raw){
        try{
            JSONObject o=new JSONObject(raw);
            speed=Math.max(0,Math.min(2,o.optInt("speed")));
            for(int i=0;i<opt.length;i++)opt[i]=o.optBoolean("flag"+i,opt[i]);
            if(opt[1])last=o.optString("last","[]");
        }catch(Exception ignored){}
    }
    String save(){
        try{
            JSONObject o=new JSONObject().put("speed",speed).put("last",opt[1]?last:"[]");
            for(int i=0;i<opt.length;i++)o.put("flag"+i,opt[i]);return o.toString();
        }catch(Exception e){return "{}";}
    }
    void persist(Scope a){a.pref().edit().putString("multi34",save()).apply();}
    void settings(Scope a){
        LinearLayout box=a.sheet("Dual","Monitor a pair in parallel or alternate visits");
        Switch[] sw=new Switch[opt.length];
        sw[0]=a.option(box,LABEL[0],HELP[0],opt[0]);
        a.header(box,"SCAN SPEED","Per frequency");
        int[] speedChoice=a.chips(box,HuntStats.SPEED,3,speed);
        for(int i=1;i<opt.length;i++)sw[i]=a.option(box,LABEL[i],HELP[i],opt[i]);
        a.showSheet(box,"Apply",()->{
            for(int i=0;i<opt.length;i++)opt[i]=sw[i].isChecked();
            if(opt[4])a.studio.set("mini",0);
            speed=speedChoice[0];if(!opt[1])last="[]";
            persist(a);a.layout();
        });
    }
    LinkedHashSet<String> stars(Scope a){
        Set<String> raw=a.pref().getStringSet("huntStars",Collections.emptySet());
        LinkedHashSet<String> ordered=new LinkedHashSet<>();
        for(String key:a.pref().getString("starOrder","").split(","))if(raw.contains(key))ordered.add(key);
        for(Scope.Band b:a.bands)if(raw.contains(""+b.k))ordered.add(""+b.k);
        ordered.removeIf(k->{for(Scope.Band b:a.bands)if(k.equals(""+b.k)&&b.on)return false;return true;});
        return ordered;
    }
    void open(Scope a,boolean fromHunt){new Picker(a,fromHunt);}
    class Picker {
        final Scope a;
        final LinearLayout box,body;
        final TextView hint;
        final Button go;
        final ArrayList<Scope.Band> chosen=new ArrayList<>(),pool=new ArrayList<>();
        final ArrayList<Button> sources=new ArrayList<>();
        static final int count=2;
        int source;boolean manual;
        final EditText[] fields=new EditText[2];
        Picker(Scope a,boolean hunt){
            this.a=a;
            int total=stars(a).size();
            source=a.options.stars&&total>0?1:hunt?5:0;
            box=a.sheet("Dual","Choose frequencies A and B");
            for(int i=0;i<2;i++){
                fields[i]=a.input("MHz","",8);
                fields[i].setInputType(InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_FLAG_DECIMAL);
                fields[i].addTextChangedListener(new TextWatcher(){
                    public void beforeTextChanged(CharSequence s,int start,int c,int after){}
                    public void onTextChanged(CharSequence s,int start,int before,int c){}
                    public void afterTextChanged(Editable s){if(source==3)validate();}
                });
            }
            LinearLayout r=null;a.header(box,"SOURCE",HuntStats.SPEED[speed]);
            for(int i=0;i<(hunt?6:5);i++){
                if(i%3==0){r=a.row();box.addView(r);a.gap(box,4);}
                int k=i;Button b=a.btn(SOURCES[i],()->{source=k;manual=false;chosen.clear();render();});if(k==1&&!a.options.stars)b.setVisibility(View.GONE);b.setAllCaps(false);sources.add(b);a.put(r,b,1,38);
            }
            hint=a.words("",13,a.mint());box.addView(hint);a.gap(box,6);
            body=a.column();box.addView(body);
            go=a.showSheet(box,"Start Dual",()->{
                if(!validate())return;
                ArrayList<Scope.Band> use=source==0?pool:chosen;
                a.beginMulti(new HuntPlan(use),count,source==0,speed);
            });
            ((android.app.Dialog)box.getTag()).getWindow().setLayout(a.getResources().getDisplayMetrics().widthPixels-a.dp(26),(int)(a.getResources().getDisplayMetrics().heightPixels*.86));
            render();
        }
        void paint(Button b,boolean active){
            b.setBackground(a.shape(active?a.mint():a.panel,active?a.mint():a.line));b.setTextColor(active?a.bg:a.ink);
        }
        void render(){
            body.removeAllViews();pool.clear();
            for(int i=0;i<sources.size();i++)paint(sources.get(i),source==i);
            if(source==3){
                for(int i=0;i<count;i++){
                    LinearLayout r=a.row();r.addView(a.text(""+(char)('A'+i),15,a.mint()),a.dp(40),-2);
                    EditText field=fields[i];if(field.getParent()!=null)((ViewGroup)field.getParent()).removeView(field);
                    a.put(r,field,1,46);r.addView(a.text("MHz",13,a.dim),a.dp(50),-2);
                    body.addView(r);a.gap(body,5);
                }
                body.addView(a.words("1–6000 MHz · Tune span "+a.choices[a.width],12,a.dim));
            }else{
                if(source==0||source==5){
                    HuntPlan p=source==5?a.plan:a.selection();
                    for(int i=0;i<p.centers.length;i++)pool.add(new Scope.Band(p.names[i],p.centers[i],p.spans[i],true));
                }else if(source==4){
                    chosen.clear();
                    try{pool.addAll(a.unpack(last));}catch(Exception ignored){}
                    if(pool.size()==count)chosen.addAll(pool);else pool.clear();
                }else{
                    if(source==1){
                        for(String key:stars(a))for(Scope.Band b:a.bands)if(key.equals(""+b.k))
                            pool.add(new Scope.Band(b.name,b.k,b.w,true));
                        if(chosen.isEmpty()&&!manual)chosen.addAll(pool.subList(0,Math.min(count,pool.size())));
                    }else for(Scope.Band b:a.bands)pool.add(new Scope.Band(b.name,b.k,b.w,true));
                }
                if(source==1&&pool.size()<2){
                    Button choose=a.btn(a.huntMode?"Back to Hunt":"Open Hunt",()->{a.closeSheet(box);a.startHunt();});
                    body.addView(choose,-1,a.dp(42));a.gap(body,6);
                }
                for(Scope.Band b:pool){
                    LinearLayout item=a.block(body,a.mhz(b.k)+" MHz",b.name+" · "+a.choices[b.w]);
                    if(source==0||source==4)continue;
                    int pos=-1;for(int j=0;j<chosen.size();j++)if(chosen.get(j).k==b.k)pos=j;
                    int slot=pos;
                    TextView tag=a.text(pos<0?"+":""+(char)('A'+pos),18,pos<0?a.dim:a.mint());
                    item.addView(tag,a.dp(32),-2);
                    if(pos>=0)item.setBackground(a.shape(Skin.mix(a.panel,a.mint(),.08f),a.mint()));
                    item.setOnClickListener(v->{
                        manual=true;if(slot>=0)chosen.remove(slot);
                        else if(chosen.size()<count)chosen.add(b);
                        else {a.toast("Deselect a slot to replace it");return;}
                        render();
                    });
                }
            }
            validate();
        }
        boolean validate(){
            if(source==3){
                chosen.clear();
                for(int i=0;i<count;i++){
                    int k=Tuning.parse(fields[i].getText().toString());
                    if(k>0)chosen.add(new Scope.Band("Custom",k,a.width,true));
                }
            }
            int[] k=new int[chosen.size()];for(int i=0;i<k.length;i++)k[i]=chosen.get(i).k;
            boolean ok=source==0?pool.size()>=count:MultiCycle.valid(k,count);
            String text=chosen.size()+" / "+count+" chosen · Tap a band to toggle";
            if(source==0)text=ok?"Sweep "+pool.size()+" Hunt bands, then track the top "+count+(opt[2]?". Rescan every 30 s.":". Fixed until Stop."):"Enable at least "+count+" eligible bands for Hunt.";
            if(source==1&&pool.size()<count)text="Need "+count+" enabled favorites. Star bands in Hunt or use Band list.";
            if(source==3)text=ok?"Ready · Custom centers":"Enter "+count+" different valid frequencies.";
            if(source==4)text=ok?"Resume the saved centers.":!opt[1]?"Enable Remember selection in Settings.":pool.isEmpty()?"No saved selection yet.":"Save a new pair first.";
            if(ok){
                boolean parallel=source!=0 && Survey.center(k[0],a.widths[chosen.get(0).w],k[1],a.widths[chosen.get(1).w])>=0;
                int mode=a.studio.get("pair",2);
                if(!parallel&&mode==1){ok=false;text="Parallel requires a fixed pair within 12 MHz, including both spans. Choose Auto in Field settings.";}
                else text=(parallel&&mode!=2?"PAR · same samples":"HOP · alternating")+"   /   "+text;
            }
            hint.setText(text);hint.setTextColor(ok?a.mint():a.gold);
            go.setEnabled(ok);go.setAlpha(ok?1f:.4f);return ok;
        }
    }
}
