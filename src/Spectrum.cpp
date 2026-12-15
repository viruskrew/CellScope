#include <jni.h>

// Process whole USB blocks. The tables come from the same Java FFT as the fallback.
// One call per transfer. Nothing is retained between calls or receiver sessions.
extern "C" JNIEXPORT void JNICALL
Java_app_cookietools_cellscope_Spectrum_transform(JNIEnv* env, jclass,
  jbyteArray samples, jint length, jint span, jdoubleArray tables, jintArray reversed,
  jdoubleArray results) {
    constexpr int N=512;
    if(length<=0 || length%1024 || length>env->GetArrayLength(samples)
       || span<1 || span>N || env->GetArrayLength(tables)<2*N+1
       || env->GetArrayLength(reversed)<N || env->GetArrayLength(results)<N+3)return;
    alignas(64) double table[2*N+1],out[N+3]={},r[N],q[N],p[N];
    int rev[N];
    env->GetDoubleArrayRegion(tables,0,2*N+1,table);
    env->GetIntArrayRegion(reversed,0,N,rev);
    const double *c=table+N,*s=c+N/2;
    const double scale=table[2*N];
    const auto *base=static_cast<const jbyte*>(env->GetPrimitiveArrayCritical(samples,nullptr));
    if(!base)return;
    double sumBlocks=0, peak=-1;
    int clipped=0;
    for(int k=0;k<length;k+=2*N){
        const auto *d=base+k;
        int a=0,b=0;
        for(int i=0;i<N;i++){
            int x=d[2*i],y=d[2*i+1];
            a+=x;b+=y;
            clipped|=(x>=127)|(x<=-128)|(y>=127)|(y<=-128);
        }
        double mx=a/double(N),my=b/double(N);
        for(int i=0;i<N;i++){
            int u=rev[i]&511;
            r[u]=(d[2*i]-mx)*table[i];q[u]=(d[2*i+1]-my)*table[i];
        }
        for(int h=1;h<N;h*=2){
            int stride=N/(2*h);
            for(int i=0;i<N;i+=2*h){
                for(int j=0;j<h;j++){
                    int u=i+j,v=u+h;
                    double x=c[j*stride],y=s[j*stride];
                    double tr=x*r[v]-y*q[v],ti=x*q[v]+y*r[v];
                    r[v]=r[u]-tr;q[v]=q[u]-ti;
                    r[u]+=tr;q[u]+=ti;
                }
            }
        }
        double sum=0;
        for(int i=0;i<span;i++){
            int j=(N+i-span/2)&511;
            p[i]=(r[j]*r[j]+q[j]*q[j])/scale;
            sum+=p[i];
        }
        sumBlocks+=sum;
        if(sum>peak){
            peak=sum;
            for(int i=0;i<span;i++)out[i]=p[i];
        }
    }
    env->ReleasePrimitiveArrayCritical(samples,const_cast<jbyte*>(base),JNI_ABORT);
    out[N]=sumBlocks;out[N+1]=peak;out[N+2]=clipped;
    env->SetDoubleArrayRegion(results,0,N+3,out);
}
