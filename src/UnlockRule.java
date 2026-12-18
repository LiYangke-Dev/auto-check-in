package com.autocheck.app;
final class UnlockRule {
 // 上滑路径偏左，减少与屏幕下方中央指纹区域重叠。
 static int swipeX(int width){return width*3/10;}
 // 只存相对位置、手势样式和耗时。旧版没有记录时使用默认路径。
 static final int[] PATHS={30,70,24,76,36,64};
 static final class Routes {
  final boolean[] blocked=new boolean[PATHS.length];
  final int width,height;
  Routes(int width,int height){this.width=width;this.height=height;}
  void avoid(int left,int top,int right,int bottom){
   if(right<=left||top>=bottom||top>height*89/100||bottom<height*60/100)return;
   int margin=width/32;
   for(int i=0;i<PATHS.length;i++){
    int x=width*PATHS[i]/100;
    if(x>=left-margin&&x<=right+margin)blocked[i]=true;
   }
  }
  int choose(int preferred,int previous){
   if(width<=0||height<=width)return 0;
   int best=0;
   for(int i=0;i<PATHS.length;i++){
    int p=PATHS[i];
    if(blocked[i]||previous!=0&&(previous<50)==(p<50))continue;
    if(p==preferred)return p;
    if(best==0)best=p;
   }
   return best;
  }
 }
 static final class Learned {
  final int percent,style,delay;
  Learned(int percent,int style,int delay){this.percent=percent;this.style=style;this.delay=delay;}
  String encode(String layout){return layout+"|"+percent+"|"+style+"|"+delay;}
  static Learned read(String saved,String layout){
   if(saved==null||!saved.startsWith(layout+"|"))return null;
   String[] parts=saved.substring(layout.length()+1).split("[|]",-1);
   if(parts.length!=3)return null;
   try{
    int x=Integer.parseInt(parts[0]),s=Integer.parseInt(parts[1]),d=Integer.parseInt(parts[2]);
    for(int p:PATHS)if(x==p&&s>=1&&s<=3&&d>=0&&d<PATTERN_WAIT_MS)return new Learned(x,s,d);
   }catch(NumberFormatException ignored){}
   return null;
  }
 }
 static int retryAfter(Learned learned){
  return learned==null?2200:Math.max(1800,Math.min(4300,learned.delay+700));
 }
 static boolean retrySwipe(boolean automatic,int attempt,boolean first,boolean second,long gap){
  return automatic&&attempt==0&&first&&second&&gap>=200&&gap<=800;
 }
 static final long PATTERN_WAIT_MS=5000;
 static final long HOME_WAIT_MS=5000;
 static final class HomeSamples {
  private long last=-1;
  boolean sample(long elapsed,boolean visible){
   boolean ready=visible&&elapsed>=600&&elapsed<HOME_WAIT_MS;
   boolean stable=ready&&last>=0&&elapsed>last&&elapsed-last<=800;
   last=ready?elapsed:-1;
   return stable;
  }
 }
 static boolean settled(long elapsed,boolean locked,boolean screenOn,boolean systemWindow){
  return elapsed>=600&&elapsed<HOME_WAIT_MS&&locked&&screenOn&&systemWindow;
 }
 enum LockState { LOCKED, OPEN, UNSTABLE }
 static final class LockSamples {
  private LockState last;
  LockState sample(boolean keyguard,boolean device){
   LockState current=state(keyguard,device);
   LockState result=current==last?current:LockState.UNSTABLE;
   last=current;
   return result;
  }
 }
 static LockState state(boolean keyguard,boolean device){
  if(keyguard!=device)return LockState.UNSTABLE;
  return device?LockState.LOCKED:LockState.OPEN;
 }
 static boolean patternInTime(long elapsed){return elapsed>=0&&elapsed<PATTERN_WAIT_MS;}
 static String pattern(String input){
  if(input==null||!input.matches("[1-9]{4,9}"))throw new IllegalArgumentException("图案需输入 4–9 个点位编号");
  boolean[] used=new boolean[10];StringBuilder out=new StringBuilder();int prev=0;
  for(char ch:input.toCharArray()){
   int next=ch-'0';
   if(used[next])throw new IllegalArgumentException("图案点不能重复");
   if(prev!=0){
    int a=(prev-1)%3,b=(prev-1)/3,x=(next-1)%3,y=(next-1)/3;
    if((a+x)%2==0&&(b+y)%2==0){
     int mid=(a+x)/2+3*((b+y)/2)+1;
     if(mid!=prev&&mid!=next&&!used[mid]){out.append(mid);used[mid]=true;}
    }
   }
   out.append(next);used[next]=true;prev=next;
  }
  return out.toString();
 }
 static float[] grid(String s){
  if(s==null||s.trim().isEmpty())return null;
  String[] parts=s.trim().split("[,， ]+");
  if(parts.length!=4)throw new IllegalArgumentException("请输入四个百分比，用逗号隔开");
  float[] a=new float[4];
  for(int i=0;i<4;i++){a[i]=Float.parseFloat(parts[i]);if(Float.isNaN(a[i])||a[i]<1||a[i]>99)throw new IllegalArgumentException("百分比需在 1–99 之间");}
  if(a[2]-a[0]<15||a[3]-a[1]<10)throw new IllegalArgumentException("请确认左上与右下点的顺序和间距");
  return a;
 }
}
