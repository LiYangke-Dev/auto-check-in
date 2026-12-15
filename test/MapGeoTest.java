package com.autocheck.app;

public class MapGeoTest {
 static void check(boolean ok){if(!ok)throw new AssertionError();}
 static void near(double actual,double expected,double tol){if(Math.abs(actual-expected)>tol)throw new AssertionError(actual+" != "+expected);}
 static void nearPoint(double[] p,double lat,double lng,double tol){
  check(p!=null&&p.length==2);
  near(p[0],lat,tol);near(p[1],lng,tol);
 }
 static void samePoint(double[] p,double lat,double lng){
  check(p!=null&&p.length==2);
  check(Double.doubleToLongBits(p[0])==Double.doubleToLongBits(lat)||(Double.isNaN(lat)&&Double.isNaN(p[0])));
  check(Double.doubleToLongBits(p[1])==Double.doubleToLongBits(lng)||(Double.isNaN(lng)&&Double.isNaN(p[1])));
 }
 static boolean finitePoint(double[] p){return p!=null&&p.length==2&&!Double.isNaN(p[0])&&!Double.isNaN(p[1])&&!Double.isInfinite(p[0])&&!Double.isInfinite(p[1]);}
 static double meters(double lat1,double lng1,double lat2,double lng2){
  double r=6371000.0;
  double p1=lat1*Math.PI/180.0,p2=lat2*Math.PI/180.0;
  double dp=(lat2-lat1)*Math.PI/180.0,dl=(lng2-lng1)*Math.PI/180.0;
  double a=Math.sin(dp/2)*Math.sin(dp/2)+Math.cos(p1)*Math.cos(p2)*Math.sin(dl/2)*Math.sin(dl/2);
  return 2*r*Math.asin(Math.min(1.0,Math.sqrt(a)));
 }
 public static void main(String[] args){
  // External reference sample for the standard GCJ-02 algorithm (the well-known
  // eviltransform wgs2gcj example for Shanghai): WGS (31.1774276, 121.5272106)
  // -> GCJ (31.17530398364597, 121.531541859215).
  nearPoint(MapGeo.wgsToGcj(31.1774276,121.5272106),31.17530398364597,121.531541859215,1e-9);
  // The same reference inverted back.
  nearPoint(MapGeo.gcjToWgs(31.17530398364597,121.531541859215),31.1774276,121.5272106,1e-9);

  // China points spanning north/south/east/west (plus cities near the edge of the offset box).
  double[][] points={
   {39.9042,116.4074},   // Beijing
   {31.230416,121.473701}, // Shanghai
   {23.1291,113.2644},   // Guangzhou
   {22.5431,114.0579},   // Shenzhen
   {30.2741,120.1551},   // Hangzhou
   {30.5728,104.0668},   // Chengdu
   {29.5630,106.5516},   // Chongqing
   {34.3416,108.9398},   // Xi'an
   {45.8038,126.5350},   // Harbin
   {43.8171,125.3235},   // Changchun
   {25.0389,102.7183},   // Kunming
   {43.8256,87.6168},    // Urumqi
   {29.6520,91.1721},    // Lhasa
   {18.2528,109.5119},   // Sanya
   {36.0671,120.3826},   // Qingdao
   {41.8057,123.4315},   // Shenyang
   {28.6820,115.8579},   // Nanchang
   {26.0745,119.2965}    // Fuzhou
  };
  for(double[] p:points){
   double[] gcj=MapGeo.wgsToGcj(p[0],p[1]);
   check(finitePoint(gcj));
   check(Math.abs(gcj[0]-p[0])>1e-6||Math.abs(gcj[1]-p[1])>1e-6); // inside China it must move
   double[] wgs=MapGeo.gcjToWgs(gcj[0],gcj[1]);
   check(finitePoint(wgs));
   // Round trips must stay well inside the 1e-7 degree requirement.
   check(Math.abs(wgs[0]-p[0])<=1e-7&&Math.abs(wgs[1]-p[1])<=1e-7);
   // The inverse direction too: treat the same input as a GCJ point, then go back.
   double[] asGcj=MapGeo.gcjToWgs(p[0],p[1]);
   double[] backGcj=MapGeo.wgsToGcj(asGcj[0],asGcj[1]);
   check(finitePoint(backGcj));
   check(Math.abs(backGcj[0]-p[0])<=1e-7&&Math.abs(backGcj[1]-p[1])<=1e-7);
   // The offset is a few hundred metres, never kilometres, in China.
   double shift=meters(p[0],p[1],gcj[0],gcj[1]);
   check(shift>50.0&&shift<1500.0);
  }

  // Grid sweep across the GCJ box: both round-trip directions must stay far below 1e-7 deg.
  double worst=0.0;
  for(double lat=2.0;lat<=55.0;lat+=1.0){
   for(double lng=73.0;lng<=137.0;lng+=1.0){
    double[] gcj=MapGeo.wgsToGcj(lat,lng);
    double[] wgs=MapGeo.gcjToWgs(gcj[0],gcj[1]);
    worst=Math.max(worst,Math.max(Math.abs(wgs[0]-lat),Math.abs(wgs[1]-lng)));
    double[] w=MapGeo.gcjToWgs(lat,lng);
    double[] g=MapGeo.wgsToGcj(w[0],w[1]);
    worst=Math.max(worst,Math.max(Math.abs(g[0]-lat),Math.abs(g[1]-lng)));
   }
  }
  check(worst<=1e-7);

  // Known direction and magnitude: Beijing moves north-east by ~+0.0014 lat / +0.0062 lng.
  double[] bj=MapGeo.wgsToGcj(39.9042,116.4074);
  nearPoint(bj,39.905603343,116.413642254,1e-8);
  check(bj[0]>39.9042&&bj[1]>116.4074);
  check(bj[0]-39.9042>0.001&&bj[0]-39.9042<0.002);
  check(bj[1]-116.4074>0.005&&bj[1]-116.4074<0.008);
  check(meters(39.9042,116.4074,bj[0],bj[1])>400.0&&meters(39.9042,116.4074,bj[0],bj[1])<700.0);
  // Shanghai moves south-east by ~-0.0019 lat / +0.0045 lng (a few hundred metres).
  double[] sh=MapGeo.wgsToGcj(31.230416,121.473701);
  check(sh[0]<31.230416&&sh[1]>121.473701);
  check(meters(31.230416,121.473701,sh[0],sh[1])>300.0&&meters(31.230416,121.473701,sh[0],sh[1])<700.0);

  // Outside China the coordinates must not change at all, in either direction.
  // outOfChina is the conventional coarse rectangle (lng 72.004..137.8347,
  // lat 0.8293..55.8271); places such as Singapore fall inside that rectangle and are
  // therefore shifted by the standard algorithm, so they are intentionally not listed here.
  double[][] outside={
   {35.6762,139.6503},   // Tokyo
   {40.7128,-74.0060},   // New York
   {51.5074,-0.1278},    // London
   {-33.8688,151.2093},  // Sydney
   {55.8272,105.0},      // just north of the GCJ box
   {0.8292,105.0},       // just south of the GCJ box
   {30.0,72.003},        // just west of the GCJ box
   {30.0,137.8348}       // just east of the GCJ box
  };
  for(double[] p:outside){
   samePoint(MapGeo.wgsToGcj(p[0],p[1]),p[0],p[1]);
   samePoint(MapGeo.gcjToWgs(p[0],p[1]),p[0],p[1]);
  }

  // Points on the box edges are inside (the check uses strict < and >): they must convert
  // without crashing. Round-trip accuracy is only asserted away from the box edge, because
  // the conventional outOfChina rectangle is discontinuous: a point shifted across the edge
  // is treated as outside on the way back (a known property of the standard algorithm).
  double[][] edges={
   {55.8271,105.0},{0.8293,105.0},{30.0,72.004},{30.0,137.8347}
  };
  for(double[] p:edges){
   double[] gcj=MapGeo.wgsToGcj(p[0],p[1]);
   check(finitePoint(gcj));
   double[] back=MapGeo.gcjToWgs(gcj[0],gcj[1]);
   check(finitePoint(back));
  }

  // Degenerate / invalid input must never throw, and returns a fresh two-element array.
  double[][] invalid={
   {Double.NaN,116.4074},{116.4074,Double.NaN},{Double.NaN,Double.NaN},
   {Double.POSITIVE_INFINITY,116.4074},{116.4074,Double.NEGATIVE_INFINITY},
   {Double.NEGATIVE_INFINITY,Double.POSITIVE_INFINITY},
   {90.0,180.0},{-90.0,-180.0},{0.0,0.0},{180.0,360.0},{95.0,200.0},
   {Double.MAX_VALUE,0.0},{0.0,-Double.MAX_VALUE}
  };
  for(double[] p:invalid){
   double[] a=MapGeo.wgsToGcj(p[0],p[1]);
   double[] b=MapGeo.gcjToWgs(p[0],p[1]);
   check(a!=null&&a.length==2);
   check(b!=null&&b.length==2);
   // All of these are either non-finite or outside China, so they must come back unchanged.
   samePoint(a,p[0],p[1]);
   samePoint(b,p[0],p[1]);
   // Repeated calls are independent arrays (no shared mutable state).
   check(a!=b);
  }
  System.out.println("MapGeo GCJ-02 forward/inverse round trips, offsets, out-of-China and invalid inputs passed");
 }
}
