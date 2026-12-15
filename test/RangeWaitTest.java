package com.autocheck.app;

public class RangeWaitTest {
 public static void main(String[] args){
  for(String t:new String[]{"我的位置（超出打卡范围）","不在打卡位置内","当前不在打卡范围内","我的位置\n超出打卡范围"})
   assert t.matches(SafetyRule.OUTSIDE);
  for(String t:new String[]{"已在打卡范围内","正在获取当前位置","重新定位"})assert !t.matches(SafetyRule.OUTSIDE);
  assert "正在获取当前位置".matches(SafetyRule.LOCATING);
  SafetyRule.RangeWait r=new SafetyRule.RangeWait(100);
  assert !r.outside(100,true,false);
  assert !r.outside(2000,true,false);
  assert !r.outside(4100,true,true);
  assert !r.outside(4300,true,false);
  assert !r.outside(8500,true,false);
  assert !r.outside(8800,false,false);
  assert !r.outside(9300,true,false);
  assert !r.outside(9600,true,false);
  assert !r.outside(13299,true,false);
  assert r.outside(13300,true,false);
  assert !r.expired(18099)&&r.expired(18100);
  assert Diagnosis.summary("原因 · 超出打卡范围，已停止，未提交 私密目标").trim().equals("超出打卡范围");
 }
}
