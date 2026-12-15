package com.autocheck.app;
public class BackgroundGuideTest {
 public static void main(String[] args){
  for(String brand:new String[]{"vivo","iQOO","OPPO","realme","oneplus","Xiaomi","Redmi","POCO","huawei","HONOR","samsung","unknown"}){
   String plain=BackgroundGuide.compatibility("",brand);
   assert !plain.matches("(?is).*(vivo|iqoo|oppo|realme|一加|小米|redmi|poco|华为|荣耀|三星).*");
   assert !plain.isEmpty()&&BackgroundGuide.forDevice("",brand).endsWith(plain);
  }
  assert BackgroundGuide.compatibility("vivo","").contains("关联启动");
  assert BackgroundGuide.compatibility("realme","").contains("应用启动管理");
  String vivo=BackgroundGuide.timeout("vivo","VIVO");
  assert vivo.contains("连续确认三次")&&!vivo.contains("后台弹出界面");
  assert Diagnosis.summary("原因 · "+vivo).trim().equals("未稳定进入前台");
  assert BackgroundGuide.forDevice("BBK","iQOO").contains("后台弹出界面");
  String guide=BackgroundGuide.forDevice("vivo","vivo");
  assert guide.contains("关联启动")&&guide.contains("得力e+")&&guide.contains("自启动");
  assert !guide.contains("后台高耗电");
  String unseen=BackgroundGuide.timeout("vivo","VIVO",false);
  assert unseen.contains("没有出现得力e+窗口")&&unseen.contains("关联启动")&&unseen.contains("未稳定进入前台");
  assert !unseen.contains("请检查网络及");
  String seen=BackgroundGuide.timeout("vivo","VIVO",true);
  assert !seen.contains("网络")&&seen.contains("未稳定进入前台");
  assert BackgroundGuide.timeout("vivo","VIVO").equals(seen);
  assert BackgroundGuide.forDevice("OPPO","realme").contains("后台活动");
  assert BackgroundGuide.forDevice("Xiaomi","Redmi").contains("自启动");
  assert BackgroundGuide.forDevice("HONOR","HONOR").contains("手动管理");
  assert BackgroundGuide.forDevice("HONOR","HONOR").contains("关联启动");
  assert BackgroundGuide.forDevice("samsung","samsung").contains("后台运行");
  assert !BackgroundGuide.forDevice("Unknown","ExampleDevice").contains("ExampleDevice");
 }
}
