package app.cookietools.cellscope;

final class Trace {
    final double[] values = new double[1501];
    final long[] times = new long[1501];
    int count, next;
    double smooth, reference, trend, spread;
    boolean ready;

    Trace() { clear(); }
    void clear() {
        count=next=0;
        reference=Double.NaN;
        ready=false;
        trend=spread=0;
    }
    boolean marked() { return !Double.isNaN(reference); }
    void unmark(){ reference=Double.NaN; }
    void mark() { if(count>0) reference=smooth; }
    int index(int age) { return (next-1-age+values.length)%values.length; }
    void add(long now,double value) {
        smooth=count==0?value:smooth+.32*(value-smooth);
        values[next]=smooth;
        times[next]=now;
        next=(next+1)%values.length;
        count=Math.min(count+1,values.length);
        while(count>1 && now-times[index(count-1)]>30000)count--;
        double high=smooth,low=smooth;
        ready=false;
        for(int i=0;i<count;i++){
            int k=index(i);
            long elapsed=now-times[k];
            if(elapsed>2000) break;
            high=Math.max(high,values[k]);
            low=Math.min(low,values[k]);
            if(!ready && elapsed>=1000){
                trend=smooth-values[k];
                ready=true;
            }
        }
        spread=high-low;
    }
    String direction(){
        if(!ready)return "SAMPLING";
        return trend>1?"↑ RISING":trend< -1?"↓ FALLING":"→ STEADY";
    }
}
