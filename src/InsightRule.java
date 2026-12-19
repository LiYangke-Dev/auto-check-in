package com.autocheck.app;

final class InsightRule {
 static boolean dark(int stored,boolean systemDark){return stored==3||stored==2||(stored==0&&systemDark);}
 static boolean notifyProgress(int stored){return stored!=2;}
 static boolean newFailure(String title,String detail,boolean ok){
  if(ok||title.endsWith("已停止"))return false;
  TimelineRule.Result r=TimelineRule.result(title,detail,false);
  return r!=TimelineRule.Result.WAIT&&!title.endsWith("等待核对");
 }
 static int destination(int i,int from,int to){
  if(i==from)return to;
  if(i>from&&i<=to)return i-1;
  if(i<from&&i>=to)return i+1;
  return i;
 }
 static int scene(int hour,boolean dynamic,boolean dark){
  if(!dynamic)return dark?3:1;
  return hour<5||hour>=19?3:hour<8?0:hour<17?1:2;
 }
 static boolean canCancel(long end,long next,long requestedEnd,long requestedNext){
  return end>next&&next>0&&end==requestedEnd&&next==requestedNext;
 }
 static boolean seconds(long ms){return ms>0&&ms<=60000;}
 static final String[] causes={"未知","无障碍连接异常","屏幕或锁屏异常","定位未就绪","网络异常","登录状态异常","调度延迟","页面或控件未就绪","提交结果待核对"};
 static final String[] tips={"查看阶段详情，先做不提交试运行","回到任务页复检，仍未连接时手动重开无障碍","检查亮屏、解锁方式和电池优化","核对定位权限、系统定位和目标设置","检查网络连接","打开得力e+ 核验登录","检查精确闹钟与后台限制","检查是否有弹窗或页面变化","先核对得力e+ 记录，避免重复提交"};
 static int cause(String detail){
  String r=Diagnosis.reason(detail);
  if(r.matches(".*(无障碍|服务已断开|服务未连接).*"))return 1;
  if(r.matches(".*(亮屏|锁屏|解锁|键盘|熄灭).*"))return 2;
  if(r.contains("登录"))return 5;
  if(r.contains("网络"))return 4;
  if(r.matches(".*(定位|位置|范围).*"))return 3;
  if(r.matches(".*(错过|没有补执行|过期).*"))return 6;
  if(r.matches(".*(页面|控件|按钮|前台).*"))return 7;
  return 0;
 }
 static int valid(int code){return code>=0&&code<causes.length?code:0;}
 static String advice(int code){return "可能原因 · "+causes[valid(code)]+"\n建议 · "+tips[valid(code)];}
 static boolean bulletin(String id,String title,String body){
  return id.matches("[A-Za-z0-9._-]{1,64}")&&!title.trim().isEmpty()&&title.length()<=60&&!body.trim().isEmpty()&&body.length()<=1500;
 }
 static final class Month {
  int success,first,retries,failed,pending,timed;
  long duration;
  final int[] reasons=new int[causes.length];
  void add(int state,int count,long ms,int reason){
   if(state==1){success++;if(count==1)first++;}
   else if(state==3){failed++;reasons[valid(reason)]++;}
   else {pending++;return;}
   retries+=Math.max(0,count-1);
   if(ms>=0){timed++;duration+=ms;}
  }
  String rate(){return percent(success,success+failed);}
  String average(){return timed==0?"—":String.format(java.util.Locale.CHINA,"%.1f 秒",duration/1000.0/timed);}
 }
 static String percent(int n,int total){return total<=0?"—":Math.round(100.0*n/total)+"%";}
}
