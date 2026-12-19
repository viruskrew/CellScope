package app.cookietools.cellscope;



final class Spectrum {
    static final int SIZE=192;
    final int N;
    int offset, otherOffset, otherCount;
    Frame other;
    void channels(int center,int first,int second,int span){
        offset=(int)Math.round((first-center)*N/16000.0);
        otherOffset=(int)Math.round((second-center)*N/16000.0);
        otherCount=span*N/16000;
    }
    private final double[] r,q,w;
    private final double[] cos,sin;
    private final double[] power;
    private final int[] reverse;
    private final byte[] tail;
    private int used;
    private double scale;

    private static native void transform(byte[] samples,int size,int count,double[] tables,int[] reverse,double[] result,int offset,int otherOffset,int otherCount);
    static final boolean loaded=load();
    static volatile boolean fast=true;
    static boolean load(){
        try {System.loadLibrary("scope");return true;}catch(UnsatisfiedLinkError e){return false;}
    }
    final double[] tables, result;
    Spectrum(){this(512);}
    Spectrum(int size) {
        if(size!=512 && size!=1024 && size!=2048 && size!=4096)throw new IllegalArgumentException();
        N=size;
        tables=new double[2*N+1]; result=new double[2*(N+3)];
        r=new double[N]; q = new double[N]; w = new double[N];
        cos=new double[N/2]; sin = new double[N/2];
        power=new double[N];
        reverse=new int[N];
        tail=new byte[2*N];

        for (int i=0; i<N; i++) {
            w[i] = .5 - .5*Math.cos(2*Math.PI*i/N);
            scale += N*w[i]*w[i]*128*128;
            reverse[i] = Integer.reverse(i) >>> (32-Integer.numberOfTrailingZeros(N));
        }
        for (int i=0; i<N/2; i++) {
            cos[i] = Math.cos(-2*Math.PI*i/N);
            sin[i] = Math.sin(-2*Math.PI*i/N);
        }
        System.arraycopy(w,0,tables,0,N);
        System.arraycopy(cos,0,tables,N,N/2);
        System.arraycopy(sin,0,tables,N+N/2,N/2);
        tables[2*N]=scale;
    }

    static final class Frame {
        final float[] bins = new float[SIZE];
        double db = -140, sum;
        int blocks;
        boolean clip;
        double average() { return toDb(sum/Math.max(1,blocks)); }
    }

    static int shift(int mode){return mode==3?-10:mode*10;}
    static float display(float db,int mode){
        return Math.max(0,Math.min(1,(95+db+shift(mode))/75f));
    }
    static double toDb(double power) { return 10*Math.log10(Math.max(1e-14,power)); }
    void reset() { used=0; }

    void add(Frame f, byte[] data, int len, int span) {
        int pos=0, count=Math.min(N,Math.max(1,span*N/16000));
        if(fast&&loaded&&used==0&&len>0&&len%(2*N)==0&&len<=data.length){
            result[N+1]=-1;
            transform(data,len,count,tables,reverse,result,offset,otherOffset,other==null?0:otherCount);
            if(result[N+1]>=0){
                merge(f,count,0,len);
                if(other!=null)merge(other,otherCount,N+3,len);
                return;
            }
        }
        if (used>0) {
            int n=Math.min(len,tail.length-used);
            System.arraycopy(data,0,tail,used,n);
            used+=n;
            pos=n;
            if (used<tail.length) return;
            block(f,tail,0,count);
            used=0;
        }
        while (pos+2*N<=len) {
            block(f,data,pos,count);
            pos+=2*N;
        }
        if (pos<len) {
            used=len-pos;
            System.arraycopy(data,pos,tail,0,used);
        }
    }

    private void merge(Frame f,int count,int base,int len){
        f.clip|=result[base+N+2]>0;
        double peak=toDb(result[base+N+1]);
        f.sum+=result[base+N];
        if(f.blocks==0||peak>f.db){
            f.db=peak;
            displayBins(f,count,result,base);
        }
        f.blocks+=len/(2*N);
    }
    private void block(Frame f, byte[] data, int start, int count) {
        int a=0,b=0;
        for (int j=start; j<start+2*N; j+=2) {
            int x=data[j], y=data[j+1];
            a+=x; b+=y;
            if (x>=127 || x<=-128 || y>=127 || y<=-128) f.clip=true;
        }
        double meanI=a/(double)N, meanQ=b/(double)N;
        for (int i=0; i<N; i++) {
            int j=start+2*i, t=reverse[i];
            r[t]=(data[j]-meanI)*w[i];
            q[t]=(data[j+1]-meanQ)*w[i];
        }
        for (int half=1; half<N; half*=2) {
            int stride=N/(2*half);
            for (int j=0; j<half; j++) {
                double x=cos[j*stride], y=sin[j*stride];
                for (int u=j; u<N; u+=2*half) {
                    int v=u+half;
                    double c=x*r[v]-y*q[v], d=x*q[v]+y*r[v];
                    r[v]=r[u]-c; q[v]=q[u]-d;
                    r[u]+=c; q[u]+=d;
                }
            }
        }
        band(f,count,offset);
        if(other!=null){other.clip|=f.clip;band(other,otherCount,otherOffset);}
    }
    private void band(Frame f,int count,int delta){
        double sum=0;
        for (int i=0; i<count; i++) {
            int j=(N+delta+i-count/2)%N;
            double p=(r[j]*r[j]+q[j]*q[j])/scale;
            power[i]=p;
            sum+=p;
        }
        f.sum+=sum;
        f.blocks++;
        double db=toDb(sum);
        if (f.blocks>1 && db<=f.db) return;
        f.db=db;
        displayBins(f,count,power,0);
    }
    private static void displayBins(Frame f,int count,double[] power,int base){
        for (int i=0; i<SIZE; i++) {
            int from=i*count/SIZE, end=Math.max(from+1,(i+1)*count/SIZE);
            double peak=0;
            for (int j=from; j<end; j++) peak=Math.max(peak,power[base+j]);
            f.bins[i]=(float)toDb(peak);
        }
    }
}

