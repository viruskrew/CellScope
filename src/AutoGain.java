package app.cookietools.cellscope;

/** One controller per RX session, owned exclusively by the USB thread. */
final class AutoGain {
    static final int HIGH=0, MEDIUM=1, STANDARD=2, LOW=3, AUTO=4;
    static final String[] NAMES={"High","Medium","Standard","Low","Auto"};
    static final int[] LNA={32,24,16,8}, VGA={32,20,16,10};
    static int amp(int i) { return i==HIGH ? 1 : 0; }
    static int total(int i) { return 14*amp(i)+LNA[i]+VGA[i]; }
    static int offset(int i) { return total(STANDARD)-total(i); }
    static int preset(int amp,int lna,int vga) {
        for(int i=0;i<AUTO;i++) if(amp(i)==amp && LNA[i]==lna && VGA[i]==vga)return i;
        return -1;
    }
    private int index;
    private long weakSince=-1, holdUntil;
    private int weakPasses;
    private double maximum=-Double.MAX_VALUE;
    private boolean partial;
    AutoGain(int start) { index=start>=0 && start<AUTO ? start : STANDARD; }
    int current(){return index;}
    private void resetWeak(){weakSince=-1;weakPasses=0;}
    private void change(int next,long now,boolean down){
        index=next;
        holdUntil=now+(down?6500:2500);
        resetWeak();
        maximum=-Double.MAX_VALUE;
        partial=down;
    }
    // A clipped visit is discarded and repeated on the same center after settling.
    boolean protect(double raw,boolean clip,long now) {
        if (!clip && raw < -7) return false;
        resetWeak();
        if(index==LOW) return false;
        change(index+1,now,true);
        return true;
    }
    // In scan modes only complete passes count towards stepping up.
    void observe(double raw,boolean endOfPass,long now) {
        maximum=Math.max(maximum,raw);
        if(!endOfPass)return;
        double peak=maximum;
        maximum=-Double.MAX_VALUE;
        if(partial || index==HIGH || now<holdUntil) {
            partial=false;
            resetWeak();
            return;
        }
        int step=total(index-1)-total(index);
        if(peak+step > -22) { resetWeak(); return; }
        if(weakSince<0)weakSince=now;
        weakPasses++;
        if(weakPasses>=2 && now-weakSince>=2500) change(index-1,now,false);
    }
    static void compensate(Spectrum.Frame frame,int preset){
        int correction=offset(preset);
        frame.db+=correction;
        frame.sum*=Math.pow(10.0,correction/10.0);
        for(int i=0;i<frame.bins.length;i++)frame.bins[i]+=correction;
    }
}
