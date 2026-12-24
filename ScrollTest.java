package cn.moss.read;
class ScrollTest{
 public static void main(String[] args){
 int count=0;
 for(int hz:new int[]{60,90,120,144}){
 for(int base=4;base<=72;base++){
 ScrollSpeed s=new ScrollSpeed();int total=0;
 for(int i=0;i<=hz*10;i++)total+=s.step(1000000000L+i*1000000000L/hz,3,base);
 if(Math.abs(total-30*base)>1)throw new AssertionError();
 count++;
 }
 for(int h:new int[]{720,1200,1600}){
 double v=0,y=0;
 for(int target:new int[]{0,88,176,500,600,100,0}){
 for(int i=0;i<hz*3;i++){
 double dt=i==12?.025:1.0/hz;
 double delta=target-y;v=ScrollSpeed.ease(v,delta,dt,h);
 double step=Math.copySign(Math.min(Math.abs(delta),Math.abs(v*dt)),delta);
 if(Math.abs(step)>h*.017||step*delta<0)throw new AssertionError();
 y+=step;
 }
 if(Math.abs(target-y)>.45)throw new AssertionError();
 count++;
 }
 }
 }
 System.out.println("PASS "+count+" independent scrolling and tracking cases");
 }
}
