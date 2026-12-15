package com.autocheck.app;
class WindowRule {
 static boolean includes(int now,int from,int to){
  if(now<0||now>=1440||from<0||to<0||from>=1440||to>=1440||from==to)return false;
  return from<to?now>=from&&now<to:now>=from||now<to;
 }
 static boolean ring(boolean enabled,int mode,boolean success,boolean cancelled,boolean inside){
  return enabled&&mode==0&&!success&&!cancelled&&inside;
 }
}