package app.cookietools.cellscope;

/** Rolling current in mA. Negative means net discharge. */
final class PowerReadout {
    private final double[] values = new double[6];
    private int next, count;
    private boolean microUnit;
    // Some Samsung builds give mA directly. Only infer this on known devices.
    private final boolean samsung;
    PowerReadout(boolean samsung){this.samsung=samsung;}
    private long lastTime=-1, anchorTime;
    private int anchor;
    double current=Double.NaN;
    boolean estimated;
    boolean sample(long now,int microamps,int charge){
        if(lastTime>=0 && now-lastTime<850)return false;
        if(lastTime<0 || now-lastTime>6000){
            anchorTime=now;anchor=charge;next=count=0;current=Double.NaN;
        }
        lastTime=now;
        if(microamps!=Integer.MIN_VALUE && microamps!=0 && Math.abs((long)microamps)<15000000L){
            if(Math.abs(microamps)>=15000&&!microUnit){microUnit=true;count=next=0;}
            values[next]=samsung&&!microUnit?microamps:microamps/1000.0;
            next=(next+1)%values.length;
            count=Math.min(values.length,count+1);
            double sum=0;
            for(int i=0;i<count;i++)sum+=values[i];
            current=sum/count;estimated=false;
        }else{
            if(!estimated){current=Double.NaN;count=next=0;}
            estimated=true;
            if(charge<=0 || anchor<=0){anchor=charge;anchorTime=now;current=Double.NaN;}
            else if(now-anchorTime>=60000 && charge!=anchor){
                current=(charge-anchor)*3600.0/(now-anchorTime);
                anchorTime=now;anchor=charge;
            }else if(now-anchorTime>120000)current=Double.NaN;
        }
        return true;
    }
    String label(){
        return Double.isNaN(current)?"— mA":(estimated?"≈":"")+(current>0?"+":"")+Math.round(Math.abs(current))+" mA";
    }
}
