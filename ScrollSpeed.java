package cn.moss.read;
final class ScrollSpeed {
 static final int[] DP={6,9,12,16,21,27,35,46};
 static double ease(double velocity,double delta,double dt,int height){
 double cap=Math.max(1,height)*.65;
 double desired=Math.max(-cap,Math.min(cap,delta*5));
 if(velocity*delta<0)velocity=0;
 return velocity+(desired-velocity)*(1-Math.exp(-18*dt));
 }
 long last;
 double fraction;
 float velocity;
 int step(long now,float density,float speed){
 long dt=last==0?0:Math.min(20000000L,Math.max(0,now-last));
 if(last==0)velocity=speed;
 last=now;
 float seconds=dt*1e-9f;
 velocity+=(speed-velocity)*Math.min(1,seconds*2.4f);
 fraction+=dt*1e-9*density*velocity;
 int pixels=(int)(fraction+1e-8);fraction-=pixels;return pixels;
 }
}
