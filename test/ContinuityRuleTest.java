package com.autocheck.app;
import static com.autocheck.app.ContinuityRule.*;
public class ContinuityRuleTest {
 public static void main(String[] args){
  assert !lost(0,0,0,false);
  assert lost(100,80,0,false);
  assert !lost(100,100,0,false)&&!lost(100,90,110,false)&&!lost(100,0,0,true);
  assert interrupted(100,120,150,0,0);
  assert !interrupted(100,120,150,110,0)&&!interrupted(100,120,150,0,120);
  assert !interrupted(100,90,150,0,0)&&!interrupted(100,180,150,0,0);
  long due=EARLY+100;
  assert schedule(1,due)&&!schedule(100,due)&&!schedule(1,Long.MAX_VALUE);
  assert check(100,due,due,true)&&!check(99,due,due,true);
  assert !check(101,due,due,false)&&!check(101,due,due+1,true)&&!check(due,due,due,true);
 }
}
