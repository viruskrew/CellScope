package app.cookietools.cellscope;

final class SignalState {
    long since=-1;
    boolean strong;
    void clear(){since=-1;strong=false;}
    void update(double level,boolean clip,long now){
        if(clip || level < -23){clear();return;}
        if(level >= -20){
            if(since<0)since=now;
            if(now-since>=600)strong=true;
        }else if(!strong)since=-1;
    }
}
