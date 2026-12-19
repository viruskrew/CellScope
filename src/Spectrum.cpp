#include <jni.h>

// Process whole USB blocks. The tables come from the same Java FFT as the fallback.
// One call per transfer. Nothing is retained between calls or receiver sessions.
extern "C" JNIEXPORT void JNICALL
Java_app_cookietools_cellscope_Spectrum_transform(JNIEnv* env, jclass,
  jbyteArray samples, jint length, jint span, jdoubleArray tables, jintArray reversed,
  jdoubleArray results,jint offset,jint offsetB,jint spanB) {
    const int N=env->GetArrayLength(reversed);
    if(N!=512 && N!=1024 && N!=2048 && N!=4096)return;
    if(length<=0 || length%(2*N) || length>env->GetArrayLength(samples)
       || span<1 || span>N || env->GetArrayLength(tables)<2*N+1
       || env->GetArrayLength(reversed)<N || env->GetArrayLength(results)<2*(N+3)||spanB<0||spanB>N)return;
    alignas(64) double table[8193],out[8198],r[4096],q[4096],p[4096];
    int rev[4096];
    env->GetDoubleArrayRegion(tables,0,2*N+1,table);
    env->GetIntArrayRegion(reversed,0,N,rev);
    const double *c=table+N,*s=c+N/2;
    const double scale=table[2*N];
    const auto *base=static_cast<const jbyte*>(env->GetPrimitiveArrayCritical(samples,nullptr));
    if(!base)return;
    double sums[2]={}, peaks[2]={-1,-1};
    const int bands=spanB?2:1;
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
            int u=rev[i]&(N-1);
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
        for(int band=0;band<bands;band++){
            int size=band?spanB:span, shift=band?offsetB:offset;
            double sum=0;
            for(int i=0;i<size;i++){
                int j=(N+i+shift-size/2)&(N-1);
                p[i]=(r[j]*r[j]+q[j]*q[j])/scale;
                sum+=p[i];
            }
            sums[band]+=sum;
            if(sum>peaks[band]){
                peaks[band]=sum;
                for(int i=0;i<size;i++)out[band*(N+3)+i]=p[i];
            }
        }
    }
    env->ReleasePrimitiveArrayCritical(samples,const_cast<jbyte*>(base),JNI_ABORT);
    for(int band=0;band<bands;band++){
        int base=band*(N+3);
        out[base+N]=sums[band];out[base+N+1]=peaks[band];out[base+N+2]=clipped;
        env->SetDoubleArrayRegion(results,base,band?spanB:span,out+base);
        env->SetDoubleArrayRegion(results,base+N,3,out+base+N);
    }
}
