package app.cookietools.cellscope;

import java.util.*;

final class HuntStats {
    static final int[] WINDOWS={120,220,450};
    static final String[] SPEED={"Fast","Normal","Accurate"};
    final HuntPlan plan;
    final ScanRules rules;
    final double[] peaks;
    final ArrayDeque<Double>[] history;
    @SuppressWarnings("unchecked")
    HuntStats(HuntPlan plan){
        this.plan=plan;rules=new ScanRules(plan.centers.length);
        peaks=new double[plan.centers.length];
        history=new ArrayDeque[peaks.length];
        for(int i=0;i<history.length;i++)history[i]=new ArrayDeque<>();
        resetPeaks();
    }
    void resetPeaks(){Arrays.fill(peaks,Double.NEGATIVE_INFINITY);}
    void add(int i,double db){
        peaks[i]=Math.max(peaks[i],db);
        if(history[i].size()==24)history[i].removeFirst();
        history[i].addLast(db);
    }
    long expiry(int speed){return Math.max(plan.lifetime(),(WINDOWS[speed]+180L)*peaks.length);}
    List<Integer> order(int sort,boolean onlyStars,Set<String> stars,Set<String> pins,double[] levels){
        return order(sort,onlyStars,stars,pins,levels,ScanRules.LIVE);
    }
    List<Integer> order(int sort,boolean onlyStars,Set<String> stars,Set<String> pins,double[] levels,int mode){
        int[] position=new int[peaks.length];
        for(int i=0;i<position.length;i++)position[rules.rank[i]]=i;
        List<Integer> indices=new ArrayList<>();
        for(int i=0;i<peaks.length;i++)if(!onlyStars||stars.contains(key(i)))indices.add(i);
        indices.sort((a,b)->{
            int result=Boolean.compare(pins.contains(key(b)),pins.contains(key(a)));
            if(result==0&&sort==0){
                if(mode==ScanRules.LIVE)result=Double.compare(levels[b],levels[a]);
                else if(mode==ScanRules.SMART)result=Integer.compare(position[a],position[b]);
                else result=Integer.compare(a,b);
            }
            if(result==0&&sort==2)result=plan.names[a].compareToIgnoreCase(plan.names[b]);
            return result==0?Integer.compare(plan.centers[a],plan.centers[b]):result;
        });
        return indices;
    }
    String key(int i){return Integer.toString(plan.centers[i]);}
}
