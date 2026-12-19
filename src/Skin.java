package app.cookietools.cellscope;
import android.content.Context;
import android.view.View;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;

final class Skin {
    static final String[] names={"Vector","Orbit","Ember","Crimson","Ghost","Amber","Arctic","Stealth","Matrix","Daylight","Custom"};
    static final int[] accents={0xff46ffcb,0xffc4a4ff,0xffffaa53,0xffff546a,0xffdaf5ff,0xffffd16a,0xff75d5ff,0xffdadfe1,0xff70ff89,0xff00655b,0xff5fffd1};
    static final int[] second={0xff50cbff,0xffff89ce,0xffff6755,0xffffa249,0xff6ebfff,0xffff8234,0xffa6b8ff,0xff94cdbe,0xff0ab284,0xff1646a0,0xff739cff};
    static final int[] bases={0xff030b12,0xff100c20,0xff110f0d,0xff11060c,0xff101720,0xff100c03,0xff061328,0xff000000,0xff010a05,0xffedf3f6,0xff080f15};
    static final int[] panels={0xff0b1c29,0xff211932,0xff241b17,0xff290d1a,0xff1b2632,0xff241b08,0xff102641,0xff0c1012,0xff082014,0xffffffff,0xff132234};
    static final int[] edges={0xff26455a,0xff534374,0xff67422f,0xff752335,0xff475e71,0xff675127,0xff244875,0xff364041,0xff165338,0xff91a9b4,0xff355667};
    static int customAvatar,curve=12;
    static int radius(int i){if(i>=5)return new int[]{4,18,10,1,16,curve}[i-5];return i==0?7:i==1?24:i==4?14:i==3?0:2;}
    static Typeface font(int i){if(i==5||i==8)return Typeface.MONOSPACE;return Typeface.create(i==0?"sans-serif-medium":i==1?"sans-serif":"sans-serif-condensed",i==0?0:1);}
    static GradientDrawable tile(int i,int c,int border,float density){
        GradientDrawable g=new GradientDrawable();
        if(i==1||i==6)g.setColors(new int[]{mix(c,accents[i],.10f),c});
        else g.setColor(c);
        float r=radius(i)*density;
        if(i==2)g.setCornerRadii(new float[]{r,r,7*r,7*r,r,r,7*r,7*r});
        else g.setCornerRadius(r);
        g.setStroke(Math.max(1,Math.round(density)),border);
        return g;
    }
    static int mix(int a,int b,float t){
        return Color.rgb((int)(Color.red(a)*(1-t)+Color.red(b)*t),(int)(Color.green(a)*(1-t)+Color.green(b)*t),(int)(Color.blue(a)*(1-t)+Color.blue(b)*t));
    }
    static class Avatar extends View {
        final int id;
        final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        Avatar(Context c,int i){super(c);id=i;setContentDescription(names[i]+" avatar");}
        void rect(Canvas c,int color,float l,float t,float r,float b,float radius){
            p.setColor(color);c.drawRoundRect(l,t,r,b,radius,radius,p);
        }
        void poly(Canvas c,int color,float... pts){
            Path x=new Path();x.moveTo(pts[0],pts[1]);
            for(int i=2;i<pts.length;i+=2)x.lineTo(pts[i],pts[i+1]);
            x.close();p.setColor(color);c.drawPath(x,p);
        }
        protected void onDraw(Canvas c){
            float size=Math.min(getWidth(),getHeight());
            c.translate((getWidth()-size)/2,(getHeight()-size)/2);c.scale(size/64,size/64);
            int a=accents[id],b=second[id],d=bases[id];
            int style=id==10?customAvatar:id;
            if(style>=5){
                p.setStrokeWidth(4);p.setStyle(Paint.Style.STROKE);p.setColor(a);
                int n=style==5?6:style==6?8:style==7?3:style==8?4:12;
                Path shape=new Path();
                for(int j=0;j<n;j++){double angle=2*Math.PI*j/n;
                    float x=32+(float)Math.sin(angle)*29,y=32-(float)Math.cos(angle)*29;
                    if(j==0)shape.moveTo(x,y);else shape.lineTo(x,y);}
                shape.close();c.drawPath(shape,p);p.setStyle(Paint.Style.FILL);
                for(int j=-2;j<=2;j++){int h=13-Math.abs(j)*4;rect(c,j==0?a:b,30+j*6,32-h,34+j*6,32+h,2);}
                return;
            }
            if(style==0){
                rect(c,b,30,6,34,20,1);rect(c,a,27,3,37,13,5);
                rect(c,b,2,28,62,43,5);rect(c,a,7,17,57,54,10);
                rect(c,d,12,23,52,46,7);
                for(int i:new int[]{19,38})rect(c,a,i,29,i+7,40,3);
                rect(c,b,23,56,41,60,2);
            }else if(style==1){
                poly(c,a,5,7,24,18,40,18,59,7,57,42,44,55,20,55,7,42);
                poly(c,b,10,14,21,23,10,28);poly(c,b,54,14,43,23,54,28);
                rect(c,d,11,25,53,49,12);
                for(int i:new int[]{19,39})rect(c,b,i,31,i+6,40,3);
                poly(c,a,28,40,36,40,32,44);
            }else if(style==3){
                poly(c,a,4,4,23,17,41,17,60,4,54,41,32,61,10,41);
                poly(c,d,8,17,27,28,32,47,37,28,56,17,48,43,32,55,16,43);
                poly(c,b,12,25,25,31,24,36,16,34);poly(c,b,52,25,39,31,40,36,48,34);
            }else if(style==4){
                rect(c,a,9,5,55,57,23);
                poly(c,a,9,28,55,28,55,59,43,51,32,60,21,51,9,59);
                for(int x:new int[]{19,37})rect(c,d,x,21,x+8,36,4);
                rect(c,b,26,40,38,44,2);
            }else{
                poly(c,a,32,3,57,19,54,45,32,61,10,45,7,19);
                poly(c,d,10,21,32,31,54,21,47,43,32,53,17,43);
                poly(c,b,13,28,29,35,25,40,17,37);poly(c,b,51,28,35,35,39,40,47,37);
                poly(c,b,32,5,37,13,32,26,27,13);
            }
        }
    }
}
