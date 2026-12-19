package com.autocheck.app;

public class InsightRuleTest {
 public static void main(String[] args){
  // Stored theme, progress and four-field timeline rows from builds through 43.
  assert !InsightRule.dark(0,false)&&InsightRule.dark(0,true);
  assert !InsightRule.dark(1,true)&&InsightRule.dark(2,false)&&InsightRule.dark(3,false);
  assert InsightRule.notifyProgress(0)&&InsightRule.notifyProgress(1)&&!InsightRule.notifyProgress(2);
  String old="12/18 08:00 · 第 1 次 · ";
  assert !InsightRule.newFailure(old+"等待重试","",false);
  assert !InsightRule.newFailure(old+"等待核对","",false);
  assert InsightRule.newFailure(old+"到期未确认成功","已发出过提交请求",false);
  assert !InsightRule.newFailure(old+"完成","",true);
  for(int a=0;a<10;a++)for(int b=0;b<10;b++){
   java.util.List<String> expected=new java.util.ArrayList<>();
   String[] ordered=new String[10];
   for(int i=0;i<10;i++){
    String row="uid-"+i+" next-"+(100+i)+" skip-"+(50+i);
    expected.add(row);ordered[InsightRule.destination(i,a,b)]=row;
   }
   expected.add(b,expected.remove(a));assert expected.equals(java.util.Arrays.asList(ordered));
  }
  for(int h=0;h<24;h++){
   assert InsightRule.scene(h,true,false)==(h<5?3:h<8?0:h<17?1:h<19?2:3);
   assert InsightRule.scene(h,false,true)==3;
   assert InsightRule.scene(h,false,false)==1;
  }
  assert InsightRule.seconds(60000)&&!InsightRule.seconds(60001)&&!InsightRule.seconds(0);
  assert InsightRule.canCancel(80,50,80,50);
  assert !InsightRule.canCancel(80,50,80,40)&&!InsightRule.canCancel(90,50,80,50);
  assert !InsightRule.canCancel(80,80,80,80);
  assert InsightRule.cause("原因 · 未确认亮屏\n已清理")==2;
  assert InsightRule.cause("原因 · 定位未就绪")==3;
  assert !InsightRule.advice(999).contains("999");
  InsightRule.Month m=new InsightRule.Month();
  assert m.rate().equals("—")&&m.average().equals("—");
  m.add(1,1,1000,0);m.add(1,3,3000,0);m.add(3,0,-1,6);m.add(2,3,500,0);m.add(4,1,10,0);
  assert m.success==2&&m.first==1&&m.retries==2&&m.pending==2&&m.failed==1;
  assert m.rate().equals("67%")&&m.average().equals("2.0 秒")&&m.reasons[6]==1;
  assert InsightRule.bulletin("release-1","标题","信息");
  assert !InsightRule.bulletin("../danger","标题","信息")&&!InsightRule.bulletin("ok"," ","信息");
 }
}
