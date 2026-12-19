package app.cookietools.cellscope;

import android.graphics.*;
import android.graphics.drawable.Drawable;

/** Small control glyphs inside the matching robot, cat or falcon silhouette. */
final class CommandIcon extends Drawable {
    final int theme,action;
    final Paint pen=new Paint(Paint.ANTI_ALIAS_FLAG);
    final Path path=new Path();
    CommandIcon(int theme,int action,int color,int size){
        this.theme=theme;this.action=action;
        pen.setColor(color);pen.setStrokeCap(theme==1?Paint.Cap.ROUND:Paint.Cap.SQUARE);
        pen.setStrokeJoin(Paint.Join.ROUND);setBounds(0,0,size,size);
    }
    void lines(Canvas c,float... pts){
        path.reset();path.moveTo(pts[0],pts[1]);
        for(int i=2;i<pts.length;i+=2)path.lineTo(pts[i],pts[i+1]);
        c.drawPath(path,pen);
    }
    @Override public void draw(Canvas c){
        int state=c.save();Rect r=getBounds();
        c.translate(r.left,r.top);c.scale(r.width()/32f,r.height()/32f);
        pen.setStyle(Paint.Style.STROKE);pen.setStrokeWidth(1.7f);
        int style=theme==10?Skin.customAvatar:theme;
        if(style==4||style==6||style==9){
            c.drawCircle(16,16,14,pen);
        }else if(style==5){
            lines(c,2,16,8,3,24,3,30,16,24,29,8,29,2,16);
        }else if(style==7){
            c.drawRoundRect(3,4,29,28,7,7,pen);
        }else if(style==8){
            lines(c,9,3,3,3,3,29,9,29);lines(c,23,3,29,3,29,29,23,29);
        }else if(style==0){
            c.drawRoundRect(3,6,29,28,5,5,pen);
            c.drawLine(16,3,16,6,pen);c.drawLine(1,14,1,20,pen);c.drawLine(31,14,31,20,pen);
        }else if(style==1){
            lines(c,4,18,4,3,11,8,21,8,28,3,28,18);
            c.drawArc(4,7,28,29,0,180,false,pen);
        }else{
            lines(c,2,4,16,7,30,4,27,22,16,30,5,22,2,4);
        }
        pen.setStrokeWidth(2.2f);
        switch(action){
         case 0:pen.setStyle(Paint.Style.FILL);lines(c,12,10,23,17,12,24,12,10);break;
         case 1:pen.setStyle(Paint.Style.FILL);c.drawRoundRect(10,11,22,23,2,2,pen);break;
         case 2:lines(c,11,23,11,11,21,11,21,23,16,19,11,23);break;
         case 3:c.drawCircle(15,16,5,pen);c.drawLine(19,20,23,24,pen);break;
         case 4:c.drawArc(10,11,22,23,-125,290,false,pen);lines(c,9,12,14,11,14,15);break;
         case 5:lines(c,10,15,10,11,14,11);lines(c,18,23,22,23,22,19);c.drawLine(11,22,21,12,pen);break;
         case 7:lines(c,11,20,11,14);lines(c,16,23,16,11);lines(c,21,21,21,13);break;
         case 6:lines(c,10,15,14,15,14,11);lines(c,18,23,18,19,22,19);break;
        }
        c.restoreToCount(state);
    }
    public void setAlpha(int a){pen.setAlpha(a);}
    public void setColorFilter(ColorFilter f){pen.setColorFilter(f);}
    public int getOpacity(){return PixelFormat.TRANSLUCENT;}
}
