package app.cookietools.cellscope;

import android.content.Context;
import android.graphics.*;
import android.view.*;
import org.json.JSONArray;
import java.util.Locale;

/** Review the actual smoothed samples from a capture without a connected receiver. */
final class SavedTrend extends View {
    final double[] levels, ages;
    final int accent, text, grid;
    final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    final Path path=new Path();
    double min=Double.POSITIVE_INFINITY,max=Double.NEGATIVE_INFINITY;
    int cursor;
    SavedTrend(Context context,JSONArray history,int accent,int text,int grid){
        super(context);
        this.accent=accent;this.text=text;this.grid=grid;
        cursor=history.length()-1;
        levels=new double[history.length()];ages=new double[levels.length];
        for(int i=0;i<levels.length;i++){
            JSONArray v=history.optJSONArray(i);
            levels[i]=v.optDouble(1);ages[i]=v.optDouble(0)/1000.0;
            min=Math.min(min,levels[i]);max=Math.max(max,levels[i]);
        }
        min-=.5;max+=.5;
        setContentDescription("Captured trend. Drag across the chart to read a level.");
    }
    float x(int i){return 10+(float)(ages[0]-ages[i])*300/(float)Math.max(.001,ages[0]);}
    float y(int i){return 29+60*(float)((max-levels[i])/(max-min));}
    @Override protected void onDraw(Canvas c){
        c.scale(getWidth()/320f,getHeight()/112f);
        paint.setStyle(Paint.Style.FILL);paint.setTextSize(12);paint.setColor(text);
        paint.setTextAlign(Paint.Align.LEFT);c.drawText("SAVED TREND",10,17,paint);
        paint.setTextAlign(Paint.Align.RIGHT);paint.setColor(accent);
        c.drawText(String.format(Locale.US,"−%.1f s   %.1f dBFS",ages[cursor],levels[cursor]),310,17,paint);
        paint.setColor(grid);paint.setStrokeWidth(1);
        for(int i=0;i<5;i++)c.drawLine(10,29+i*15,310,29+i*15,paint);
        path.reset();path.moveTo(x(0),y(0));
        for(int i=1;i<levels.length;i++)path.lineTo(x(i),y(i));
        paint.setColor(accent);paint.setStrokeWidth(1.6f);paint.setStyle(Paint.Style.STROKE);
        c.drawPath(path,paint);paint.setStyle(Paint.Style.FILL);
        c.drawLine(x(cursor),29,x(cursor),89,paint);
        c.drawCircle(x(cursor),y(cursor),3.5f,paint);
        paint.setTextSize(11);paint.setColor(text);paint.setTextAlign(Paint.Align.CENTER);
        c.drawText("Drag to inspect a saved reading",160,106,paint);
    }
    @Override public boolean onTouchEvent(MotionEvent e){
        if(e.getActionMasked()==MotionEvent.ACTION_DOWN)getParent().requestDisallowInterceptTouchEvent(true);
        if(e.getActionMasked()==MotionEvent.ACTION_UP||e.getActionMasked()==MotionEvent.ACTION_CANCEL)
            getParent().requestDisallowInterceptTouchEvent(false);
        float where=e.getX()*320f/getWidth();
        for(int i=0;i<levels.length;i++)if(Math.abs(x(i)-where)<Math.abs(x(cursor)-where))cursor=i;
        invalidate();return true;
    }
}
