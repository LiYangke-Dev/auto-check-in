package com.autocheck.app;
import android.content.Context;
import android.location.LocationManager;

public class MockLifecycleTest {
 static void awaitStop()throws Exception{
  for(int i=0;i<100&&MockLocation.running();i++)Thread.sleep(20);
  assert !MockLocation.running();
 }
 static void expectFailure(Context c){
  try{MockLocation.start(c);throw new AssertionError("expected rejection");}
  catch(Exception expected){assert !MockLocation.running();}
 }
 public static void main(String[] args)throws Exception{
  for(int api=28;api<=37;api++){
   android.os.Build.VERSION.SDK_INT=api;
   Context c=new Context();
   LocationManager m=c.manager;
   MockLocation.saveTarget(c,0,0);
   m.active.add("gps");m.active.add("network");
   c.ops.allowed=false;
   expectFailure(c);
   assert m.active.size()==2;
   c.ops.allowed=true;
   MockLocation.start(c);
   assert m.modern==(api>=31)&&MockLocation.pending(c)&&m.active.size()==2;
   assert !MockLocation.clearTarget(c)&&MockLocation.hasTarget(c);
   MockLocation.stop();MockLocation.stop();
   assert m.active.isEmpty()&&!MockLocation.pending(c);
   if(api==28||api==35){
    java.util.concurrent.CountDownLatch ended=new java.util.concurrent.CountDownLatch(1);
    MockLocation.startManual(c,ended::countDown);
    Thread.sleep(230);
    assert MockLocation.manual()&&MockLocation.running()&&m.active.size()==2;
    assert !MockLocation.acquireTask(c)&&MockLocation.manual();
    try{MockLocation.start(c,new MockLocation.Limit(40,()->false));throw new AssertionError();}
    catch(Exception expected){assert MockLocation.manual();}
    MockLocation.stopManual();
    assert ended.await(2,java.util.concurrent.TimeUnit.SECONDS);
    assert !MockLocation.manual()&&!MockLocation.pending(c)&&m.active.isEmpty();
    assert MockLocation.acquireTask(c);
    MockLocation.stopManual();
    assert MockLocation.running()&&!MockLocation.manual();
    MockLocation.stop();
    MockLocation.startManual(c,()->{});
    m.failInject=true;awaitStop();m.failInject=false;
    assert !MockLocation.manual()&&!MockLocation.pending(c)&&m.active.isEmpty();
    MockLocation.Limit limit=new MockLocation.Limit(40,()->false);
    MockLocation.start(c,limit);awaitStop();
    assert limit.expired&&m.active.isEmpty()&&!MockLocation.pending(c);
    MockLocation.Limit cancelled=new MockLocation.Limit(30000,()->true);
    MockLocation.start(c,cancelled);awaitStop();
    assert !cancelled.expired&&m.active.isEmpty()&&!MockLocation.pending(c);
   }
   m.failSecond=true;expectFailure(c);m.failSecond=false;
   assert m.active.isEmpty()&&!MockLocation.pending(c);
   m.failInject=true;expectFailure(c);m.failInject=false;
   assert m.active.isEmpty();
   MockLocation.start(c);c.ops.allowed=false;awaitStop();
   assert MockLocation.pending(c)&&m.active.size()==2;
   MockLocation.recoverPending(c);assert MockLocation.pending(c);
   c.ops.allowed=true;m.failRemoval=true;
   MockLocation.recoverPending(c);assert MockLocation.pending(c);
   m.failRemoval=false;MockLocation.recoverPending(c);
   assert m.active.isEmpty()&&!MockLocation.pending(c);
   MockLocation.start(c);m.failInject=true;awaitStop();
   assert m.active.isEmpty()&&!MockLocation.pending(c);
   assert MockLocation.clearTarget(c)&&!MockLocation.hasTarget(c);
  }
  System.out.println("Mock lifecycle passed using JVM doubles only");
 }
}
