package app.cookietools.cellscope;

import android.graphics.*;
import android.view.View;
import org.json.*;
import java.util.Locale;

final class PairChart extends View {
    private final Scope a;
    private final boolean fft;
    private final Path[] paths={new Path(),new Path()};
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final String left,right;
    private final double lo,hi;

    PairChart(Scope a,JSONObject first,JSONObject second,boolean fft){
        super(a);this.a=a;this.fft=fft;
        String key=fft?"spectrum":"trend";
        JSONArray[] pair={first.optJSONArray(key),second.optJSONArray(key)};
        double min=Double.POSITIVE_INFINITY,max=Double.NEGATIVE_INFINITY,age=1;
        for(JSONArray series:pair)for(int i=0;i<series.length();i++){
            double value=fft?series.optDouble(i):series.optJSONArray(i).optDouble(1);
            if(!fft)age=Math.max(age,series.optJSONArray(i).optDouble(0));
            min=Math.min(min,value);max=Math.max(max,value);
        }
        lo=Math.floor(min-1);hi=Math.ceil(max+1);
        int center=first.optInt("center"),half=a.widths[first.optInt("span")]/2;
        left=fft?a.mhz(center-half)+" MHz":String.format(Locale.US,"−%.1f s",age/1000);
        right=fft?a.mhz(center+half)+" MHz":"Capture · 0 s";
        for(int j=0;j<2;j++){
            JSONArray series=pair[j];
            for(int i=0;i<series.length();i++){
                double t=fft?(i+.5)/series.length():1-series.optJSONArray(i).optDouble(0)/age;
                double value=fft?series.optDouble(i):series.optJSONArray(i).optDouble(1);
                float x=(float)(38+266*t),y=(float)(32+80*(hi-value)/(hi-lo));
                if(i==0)paths[j].moveTo(x,y);else paths[j].lineTo(x,y);
            }
        }
        setBackground(a.shape(a.panel,a.line));
        setContentDescription((fft?"Spectrum":"Trend")+" comparison in dBFS. A solid, B dashed.");
    }
    void label(Canvas c,String s,float x,float y,int color,Paint.Align align){
        p.setColor(color);p.setStyle(Paint.Style.FILL);p.setTextAlign(align);c.drawText(s,x,y,p);
    }
    @Override protected void onDraw(Canvas c){
        c.scale(getWidth()/316f,getHeight()/140f);
        p.setTextSize(12);
        label(c,fft?"SPECTRUM · dBFS":"TREND · dBFS",12,19,a.ink,Paint.Align.LEFT);
        for(int i=0;i<=4;i++){
            p.setColor(a.line);p.setStrokeWidth(1);c.drawLine(38,32+i*20,304,32+i*20,p);
            if(i%2==0)label(c,""+Math.round(hi-(hi-lo)*i/4),34,36+i*20,a.dim,Paint.Align.RIGHT);
        }
        label(c,left,38,131,a.dim,Paint.Align.LEFT);
        label(c,right,304,131,a.dim,Paint.Align.RIGHT);
        for(int j=0;j<2;j++){
            int color=j==0?a.mint():a.gold;
            label(c,j==0?"A":"B",201+j*59,19,color,Paint.Align.LEFT);
            p.setStrokeWidth(1.7f);p.setStyle(Paint.Style.STROKE);
            if(j==1)p.setPathEffect(new DashPathEffect(new float[]{5,3},0));
            c.drawLine(215+j*59,15,244+j*59,15,p);
            c.drawPath(paths[j],p);p.setPathEffect(null);
        }
    }
}
